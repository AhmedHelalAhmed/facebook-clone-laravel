<?php

namespace App\Http\Controllers\Api;

use App\Conversation;
use App\ConversationMember;
use App\Http\Controllers\Controller;
use App\Message;
use App\Services\MediaService;
use App\Services\NotificationService;
use App\User;
use Illuminate\Http\Request;
use Illuminate\Support\Facades\DB;

class MessengerApiController extends Controller
{
    private function formatMessage(Message $m): array
    {
        return [
            'id' => (int) $m->id,
            'conversation_id' => (int) $m->conversation_id,
            'sender_id' => (int) $m->sender_id,
            'sender' => $m->relationLoaded('sender') && $m->sender ? $m->sender->toSummaryArray() : null,
            'body' => $m->body,
            'image' => $m->image,
            'is_read' => $m->read_at !== null,
            'read_at' => $m->read_at ? $m->read_at->toIso8601String() : null,
            'created_at' => $m->created_at ? $m->created_at->toIso8601String() : null,
        ];
    }

    private function formatConversation(Conversation $conv, User $viewer): ?array
    {
        $myMember = $conv->members->firstWhere('user_id', $viewer->id);
        if (!$myMember) {
            return null;
        }

        $partnerMember = $conv->members->first(function ($m) use ($viewer) {
            return (int) $m->user_id !== (int) $viewer->id;
        });

        $partner = $partnerMember && $partnerMember->user ? $partnerMember->user : null;
        if (!$partner) {
            return null;
        }

        $lastMsg = Message::where('conversation_id', $conv->id)
            ->orderBy('created_at', 'desc')
            ->orderBy('id', 'desc')
            ->first();

        $unreadCount = Message::where('conversation_id', $conv->id)
            ->where('sender_id', '!=', $viewer->id)
            ->whereNull('read_at')
            ->count();

        return [
            'id' => (int) $conv->id,
            'partner' => $partner->toSummaryArray(),
            'last_message' => $lastMsg ? $this->formatMessage($lastMsg) : null,
            'unread_count' => $unreadCount,
            'last_message_at' => $conv->last_message_at ? $conv->last_message_at->toIso8601String() : ($conv->updated_at ? $conv->updated_at->toIso8601String() : null),
        ];
    }

    public function conversations(Request $request)
    {
        $viewer = $request->user();

        $friendIds = $viewer->friendIds();
        $onlineFriends = empty($friendIds) ? [] : User::with('userRoles.role')
            ->whereIn('id', $friendIds)
            ->where('last_seen_at', '>=', now()->subMinutes(2))
            ->limit(30)
            ->get()
            ->map(function (User $u) {
                return $u->toSummaryArray();
            })
            ->values();

        $convIds = ConversationMember::where('user_id', $viewer->id)
            ->whereNull('deleted_at')
            ->pluck('conversation_id')
            ->all();

        if (empty($convIds)) {
            return response()->json([
                'conversations' => [],
                'online_friends' => $onlineFriends,
            ]);
        }

        $convs = Conversation::with(['members.user.userRoles.role'])
            ->whereIn('id', $convIds)
            ->orderBy('last_message_at', 'desc')
            ->orderBy('id', 'desc')
            ->get();

        // Batch unread counts & latest message IDs across all conversations in 2 fast queries
        $unreadByConv = Message::whereIn('conversation_id', $convIds)
            ->where('sender_id', '!=', $viewer->id)
            ->whereNull('read_at')
            ->selectRaw('conversation_id, COUNT(*) as c')
            ->groupBy('conversation_id')
            ->pluck('c', 'conversation_id')
            ->all();

        $lastIds = Message::whereIn('conversation_id', $convIds)
            ->selectRaw('MAX(id) as max_id')
            ->groupBy('conversation_id')
            ->pluck('max_id')
            ->all();

        $lastMessagesMap = empty($lastIds) ? collect() : Message::whereIn('id', $lastIds)
            ->get()
            ->keyBy('conversation_id');

        $formatted = [];
        foreach ($convs as $conv) {
            $myMember = $conv->members->firstWhere('user_id', $viewer->id);
            if (!$myMember) continue;

            $partnerMember = $conv->members->first(function ($m) use ($viewer) {
                return (int) $m->user_id !== (int) $viewer->id;
            });
            $partner = ($partnerMember && $partnerMember->user) ? $partnerMember->user : null;
            if (!$partner) continue;

            $lastMsg = $lastMessagesMap->get($conv->id);
            $formatted[] = [
                'id' => (int) $conv->id,
                'partner' => $partner->toSummaryArray(),
                'last_message' => $lastMsg ? $this->formatMessage($lastMsg) : null,
                'unread_count' => isset($unreadByConv[$conv->id]) ? (int) $unreadByConv[$conv->id] : 0,
                'last_message_at' => $conv->last_message_at ? $conv->last_message_at->toIso8601String() : ($conv->updated_at ? $conv->updated_at->toIso8601String() : null),
            ];
        }

        return response()->json([
            'conversations' => $formatted,
            'online_friends' => $onlineFriends,
        ]);
    }

    public function openDirect(Request $request)
    {
        $viewer = $request->user();
        $data = $request->validate([
            'user_id' => 'required|integer|exists:users,id',
        ]);

        $partnerId = (int) $data['user_id'];
        if ($partnerId === (int) $viewer->id) {
            return response()->json(['message' => 'Cannot message yourself.'], 422);
        }

        if ($viewer->hasBlockedRelationshipWith($partnerId)) {
            return response()->json(['message' => 'Messaging is unavailable because a block is active.'], 403);
        }

        $partnerUser = User::findOrFail($partnerId);
        if (($partnerUser->allow_messages === 'friends' || $partnerUser->allow_messages === false) && !in_array($partnerId, $viewer->friendIds(), true)) {
            return response()->json(['message' => 'This user only accepts messages from friends.'], 403);
        }

        // Find existing direct conversation containing both users
        $myConvIds = ConversationMember::where('user_id', $viewer->id)->pluck('conversation_id')->all();
        $sharedConvId = empty($myConvIds) ? null : ConversationMember::whereIn('conversation_id', $myConvIds)
            ->where('user_id', $partnerId)
            ->value('conversation_id');

        $conv = DB::transaction(function () use ($sharedConvId, $viewer, $partnerId) {
            if ($sharedConvId) {
                $existing = Conversation::findOrFail($sharedConvId);
                ConversationMember::where('conversation_id', $existing->id)
                    ->where('user_id', $viewer->id)
                    ->update(['deleted_at' => null, 'last_read_at' => now()]);
                return $existing;
            }

            $created = Conversation::create([
                'type' => 'direct',
                'last_message_at' => now(),
            ]);

            ConversationMember::create([
                'conversation_id' => $created->id,
                'user_id' => $viewer->id,
                'last_read_at' => now(),
            ]);

            ConversationMember::create([
                'conversation_id' => $created->id,
                'user_id' => $partnerId,
            ]);

            return $created;
        });

        Message::where('conversation_id', $conv->id)
            ->where('sender_id', '!=', $viewer->id)
            ->whereNull('read_at')
            ->update(['read_at' => now()]);

        $conv->load('members.user');
        $messages = Message::with('sender')
            ->where('conversation_id', $conv->id)
            ->orderBy('created_at', 'asc')
            ->orderBy('id', 'asc')
            ->limit(100)
            ->get()
            ->map(function (Message $m) {
                return $this->formatMessage($m);
            })
            ->values();

        return response()->json([
            'conversation' => $this->formatConversation($conv, $viewer),
            'messages' => $messages,
        ]);
    }

    public function messages(Request $request, $conversationId)
    {
        $viewer = $request->user();
        $member = ConversationMember::where('conversation_id', $conversationId)
            ->where('user_id', $viewer->id)
            ->firstOrFail();

        Message::where('conversation_id', $conversationId)
            ->where('sender_id', '!=', $viewer->id)
            ->whereNull('read_at')
            ->update(['read_at' => now()]);

        $member->last_read_at = now();
        $member->save();

        $conv = Conversation::with('members.user')->findOrFail($conversationId);

        $messages = Message::with('sender')
            ->where('conversation_id', $conversationId)
            ->orderBy('created_at', 'asc')
            ->orderBy('id', 'asc')
            ->limit(150)
            ->get()
            ->map(function (Message $m) {
                return $this->formatMessage($m);
            })
            ->values();

        return response()->json([
            'conversation' => $this->formatConversation($conv, $viewer),
            'messages' => $messages,
        ]);
    }

    public function sendMessage(Request $request, $conversationId)
    {
        $viewer = $request->user();
        $member = ConversationMember::where('conversation_id', $conversationId)
            ->where('user_id', $viewer->id)
            ->firstOrFail();

        $validated = $request->validate([
            'body' => 'nullable|string|max:4000',
        ]);

        $image = MediaService::resolveImageInput($request, 'image');
        $body = isset($validated['body']) ? trim($validated['body']) : '';

        if ($body === '' && !$image) {
            return response()->json(['message' => 'Message cannot be empty.'], 422);
        }

        $conv = Conversation::findOrFail($conversationId);

        $partnerId = ConversationMember::where('conversation_id', $conv->id)
            ->where('user_id', '!=', $viewer->id)
            ->value('user_id');

        if ($partnerId && $viewer->hasBlockedRelationshipWith((int) $partnerId)) {
            return response()->json(['message' => 'Cannot send messages due to an active block.'], 403);
        }

        $message = DB::transaction(function () use ($conv, $viewer, $member, $body, $image) {
            $msg = Message::create([
                'conversation_id' => $conv->id,
                'sender_id' => $viewer->id,
                'body' => $body !== '' ? $body : null,
                'image' => $image,
            ]);

            $conv->last_message_at = now();
            $conv->save();

            // Unhide conversation for all participants
            ConversationMember::where('conversation_id', $conv->id)
                ->update(['deleted_at' => null]);

            $member->last_read_at = now();
            $member->save();

            return $msg;
        });

        $recipientIds = ConversationMember::where('conversation_id', $conv->id)
            ->where('user_id', '!=', $viewer->id)
            ->pluck('user_id')
            ->all();

        foreach ($recipientIds as $recipientId) {
            NotificationService::notify(
                (int) $recipientId,
                (int) $viewer->id,
                'new_message',
                'conversation',
                (int) $conv->id,
                [
                    'conversation_id' => (int) $conv->id,
                    'excerpt' => $body !== '' ? mb_substr($body, 0, 80) : '📷 Photo',
                ]
            );
        }

        $message->load('sender');

        return response()->json([
            'message' => $this->formatMessage($message),
        ], 201);
    }

    public function deleteConversation(Request $request, $conversationId)
    {
        $viewer = $request->user();
        $member = ConversationMember::where('conversation_id', $conversationId)
            ->where('user_id', $viewer->id)
            ->firstOrFail();

        Message::where('conversation_id', $conversationId)
            ->where('sender_id', '!=', $viewer->id)
            ->whereNull('read_at')
            ->update(['read_at' => now()]);

        $member->deleted_at = now();
        $member->save();

        return response()->json(['deleted' => true]);
    }
}
