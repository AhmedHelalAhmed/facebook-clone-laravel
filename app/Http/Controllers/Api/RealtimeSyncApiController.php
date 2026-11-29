<?php

namespace App\Http\Controllers\Api;

use App\AppNotification;
use App\ConversationMember;
use App\FriendRequest;
use App\Http\Controllers\Controller;
use App\Message;
use App\Services\SocialSerializer;
use App\User;
use Illuminate\Http\Request;

class RealtimeSyncApiController extends Controller
{
    public function sync(Request $request)
    {
        $viewer = $request->user();

        $pendingFriendRequests = FriendRequest::where('receiver_id', $viewer->id)
            ->where('status', 'pending')
            ->count();

        $unreadNotifications = AppNotification::where('user_id', $viewer->id)
            ->whereNull('read_at')
            ->count();

        $activeConvIds = ConversationMember::where('user_id', $viewer->id)
            ->whereNull('deleted_at')
            ->pluck('conversation_id')
            ->all();

        $unreadMessages = empty($activeConvIds) ? 0 : Message::whereIn('conversation_id', $activeConvIds)
            ->where('sender_id', '!=', $viewer->id)
            ->whereNull('read_at')
            ->count();

        $sinceNotifId = (int) $request->query('since_notification_id', 0);
        $newNotifications = [];
        if ($sinceNotifId > 0) {
            $newNotifications = AppNotification::with('actor')
                ->where('user_id', $viewer->id)
                ->where('id', '>', $sinceNotifId)
                ->orderBy('id', 'asc')
                ->limit(20)
                ->get()
                ->map(function (AppNotification $n) {
                    return SocialSerializer::notification($n);
                })
                ->values();
        }

        // Active conversation real-time delta
        $activeConvId = (int) $request->query('active_conversation_id', 0);
        $sinceMsgId = (int) $request->query('since_message_id', 0);
        $newMessages = [];
        $readMessageIds = [];
        $partnerOnline = null;

        if ($activeConvId > 0 && in_array($activeConvId, array_map('intval', $activeConvIds), true)) {
            Message::where('conversation_id', $activeConvId)
                ->where('sender_id', '!=', $viewer->id)
                ->whereNull('read_at')
                ->update(['read_at' => now()]);

            $newMessages = Message::with('sender')
                ->where('conversation_id', $activeConvId)
                ->where('id', '>', $sinceMsgId)
                ->orderBy('id', 'asc')
                ->get()
                ->map(function (Message $m) {
                    return [
                        'id' => (int) $m->id,
                        'conversation_id' => (int) $m->conversation_id,
                        'sender_id' => (int) $m->sender_id,
                        'sender' => $m->sender ? $m->sender->toSummaryArray() : null,
                        'body' => $m->body,
                        'image' => $m->image,
                        'is_read' => $m->read_at !== null,
                        'read_at' => $m->read_at ? $m->read_at->toIso8601String() : null,
                        'created_at' => $m->created_at ? $m->created_at->toIso8601String() : null,
                    ];
                })
                ->values();

            $readMessageIds = Message::where('conversation_id', $activeConvId)
                ->where('sender_id', $viewer->id)
                ->whereNotNull('read_at')
                ->pluck('id')
                ->map(function ($id) {
                    return (int) $id;
                })
                ->all();

            $partnerId = ConversationMember::where('conversation_id', $activeConvId)
                ->where('user_id', '!=', $viewer->id)
                ->value('user_id');

            if ($partnerId) {
                $partner = User::find($partnerId);
                $partnerOnline = $partner ? $partner->isOnline() : false;
            }
        }

        // Online friends list for sidebar presence
        $friendIds = $viewer->friendIds();
        $onlineFriends = empty($friendIds) ? [] : User::whereIn('id', $friendIds)
            ->orderBy('name')
            ->limit(30)
            ->get()
            ->map(function (User $u) {
                return $u->toSummaryArray();
            })
            ->values();

        return response()->json([
            'counts' => [
                'pending_friend_requests' => $pendingFriendRequests,
                'unread_notifications' => $unreadNotifications,
                'unread_messages' => $unreadMessages,
            ],
            'new_notifications' => $newNotifications,
            'active_conversation' => [
                'new_messages' => $newMessages,
                'read_message_ids' => $readMessageIds,
                'partner_online' => $partnerOnline,
            ],
            'friends_presence' => $onlineFriends,
        ]);
    }
}
