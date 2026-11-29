<?php

namespace App\Http\Controllers\Api;

use App\FriendRequest;
use App\Friendship;
use App\Http\Controllers\Controller;
use App\Services\NotificationService;
use App\User;
use Illuminate\Http\Request;
use Illuminate\Support\Facades\DB;

class FriendshipApiController extends Controller
{
    public function index(Request $request)
    {
        $viewer = $request->user();
        $friendIds = $viewer->friendIds();

        $friends = empty($friendIds) ? collect([]) : User::whereIn('id', $friendIds)
            ->orderBy('name')
            ->get()
            ->map(function (User $u) {
                return $u->toSummaryArray();
            })
            ->values();

        $incoming = FriendRequest::with('sender')
            ->where('receiver_id', $viewer->id)
            ->where('status', 'pending')
            ->orderBy('created_at', 'desc')
            ->get()
            ->map(function (FriendRequest $fr) {
                return [
                    'id' => (int) $fr->id,
                    'user' => $fr->sender ? $fr->sender->toSummaryArray() : null,
                    'created_at' => $fr->created_at ? $fr->created_at->toIso8601String() : null,
                ];
            })
            ->values();

        $outgoing = FriendRequest::with('receiver')
            ->where('sender_id', $viewer->id)
            ->where('status', 'pending')
            ->orderBy('created_at', 'desc')
            ->get()
            ->map(function (FriendRequest $fr) {
                return [
                    'id' => (int) $fr->id,
                    'user' => $fr->receiver ? $fr->receiver->toSummaryArray() : null,
                    'created_at' => $fr->created_at ? $fr->created_at->toIso8601String() : null,
                ];
            })
            ->values();

        $excludedIds = array_unique(array_merge(
            [$viewer->id],
            $friendIds,
            $viewer->blockedAllIds(),
            FriendRequest::where('sender_id', $viewer->id)->where('status', 'pending')->pluck('receiver_id')->all(),
            FriendRequest::where('receiver_id', $viewer->id)->where('status', 'pending')->pluck('sender_id')->all()
        ));

        $suggestions = User::whereNotIn('id', $excludedIds)
            ->where('account_status', 'active')
            ->orderBy('created_at', 'desc')
            ->limit(20)
            ->get()
            ->map(function (User $u) {
                return $u->toSummaryArray();
            })
            ->values();

        return response()->json([
            'friends' => $friends,
            'incoming_requests' => $incoming,
            'outgoing_requests' => $outgoing,
            'suggestions' => $suggestions,
        ]);
    }

    public function sendRequest(Request $request)
    {
        $viewer = $request->user();
        if (!$request->exists('user_id') && $request->exists('receiver_id')) {
            $request->merge(['user_id' => $request->input('receiver_id')]);
        }
        $data = $request->validate([
            'user_id' => 'required|integer|exists:users,id',
        ]);

        $targetId = (int) $data['user_id'];
        if ($targetId === (int) $viewer->id) {
            return response()->json(['message' => 'Cannot friend yourself.'], 422);
        }

        if ($viewer->hasBlockedRelationshipWith($targetId)) {
            return response()->json(['message' => 'Cannot send a friend request to this user.'], 403);
        }

        if (!\App\Services\PlatformSettingService::get('allow_friend_requests_global', true)) {
            return response()->json(['message' => 'Friend requests are currently disabled on the platform.'], 403);
        }

        $targetUser = User::findOrFail($targetId);
        if (isset($targetUser->allow_friend_requests) && !$targetUser->allow_friend_requests) {
            return response()->json(['message' => 'This user has disabled incoming friend requests.'], 403);
        }

        if (Friendship::where('user_id', $viewer->id)->where('friend_id', $targetId)->exists()) {
            return response()->json(['status' => 'friends']);
        }

        // Check if target already sent a pending request to viewer -> auto-accept
        $reverse = FriendRequest::where('sender_id', $targetId)
            ->where('receiver_id', $viewer->id)
            ->where('status', 'pending')
            ->first();

        if ($reverse) {
            DB::transaction(function () use ($viewer, $targetId, $reverse) {
                $reverse->update(['status' => 'accepted']);
                Friendship::firstOrCreate(['user_id' => $viewer->id, 'friend_id' => $targetId]);
                Friendship::firstOrCreate(['user_id' => $targetId, 'friend_id' => $viewer->id]);
            });

            NotificationService::notify($targetId, (int) $viewer->id, 'friend_accepted', 'user', (int) $viewer->id);
            return response()->json(['status' => 'friends', 'request_id' => null]);
        }

        $fr = FriendRequest::updateOrCreate(
            ['sender_id' => $viewer->id, 'receiver_id' => $targetId],
            ['status' => 'pending']
        );

        NotificationService::notify($targetId, (int) $viewer->id, 'friend_request', 'friend_request', (int) $fr->id);

        return response()->json([
            'status' => 'outgoing_pending',
            'request_id' => (int) $fr->id,
        ], 201);
    }

    public function respondRequest(Request $request, $requestId)
    {
        $viewer = $request->user();
        $data = $request->validate([
            'action' => 'required|in:accept,reject',
        ]);

        $fr = FriendRequest::where('id', $requestId)
            ->where('receiver_id', $viewer->id)
            ->where('status', 'pending')
            ->firstOrFail();

        if ($data['action'] === 'accept') {
            DB::transaction(function () use ($fr, $viewer) {
                $fr->update(['status' => 'accepted']);
                Friendship::firstOrCreate(['user_id' => $viewer->id, 'friend_id' => $fr->sender_id]);
                Friendship::firstOrCreate(['user_id' => $fr->sender_id, 'friend_id' => $viewer->id]);
            });

            NotificationService::notify((int) $fr->sender_id, (int) $viewer->id, 'friend_accepted', 'user', (int) $viewer->id);

            return response()->json(['status' => 'friends']);
        }

        $fr->delete();
        return response()->json(['status' => 'none']);
    }

    public function acceptRequest(Request $request, $requestId)
    {
        $request->merge(['action' => 'accept']);
        return $this->respondRequest($request, $requestId);
    }

    public function cancelRequest(Request $request, $requestId)
    {
        $viewer = $request->user();
        $fr = FriendRequest::where('id', $requestId)
            ->where('sender_id', $viewer->id)
            ->firstOrFail();

        $fr->delete();
        return response()->json(['status' => 'none']);
    }

    public function unfriend(Request $request, $friendUserId)
    {
        $viewer = $request->user();
        $targetId = (int) $friendUserId;

        DB::transaction(function () use ($viewer, $targetId) {
            Friendship::where('user_id', $viewer->id)->where('friend_id', $targetId)->delete();
            Friendship::where('user_id', $targetId)->where('friend_id', $viewer->id)->delete();
            FriendRequest::where(function ($q) use ($viewer, $targetId) {
                $q->where('sender_id', $viewer->id)->where('receiver_id', $targetId);
            })->orWhere(function ($q) use ($viewer, $targetId) {
                $q->where('sender_id', $targetId)->where('receiver_id', $viewer->id);
            })->delete();
        });

        return response()->json(['status' => 'none']);
    }
}
