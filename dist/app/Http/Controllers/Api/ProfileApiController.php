<?php

namespace App\Http\Controllers\Api;

use App\AppNotification;
use App\ConversationMember;
use App\FriendRequest;
use App\Friendship;
use App\Group;
use App\GroupMember;
use App\Http\Controllers\Controller;
use App\Message;
use App\Page;
use App\Post;
use App\PostLike;
use App\Services\MediaService;
use App\Services\SocialSerializer;
use App\User;
use Illuminate\Http\Request;

class ProfileApiController extends Controller
{
    public function me(Request $request)
    {
        $user = $request->user();

        $pendingFriendRequests = FriendRequest::where('receiver_id', $user->id)
            ->where('status', 'pending')
            ->count();

        $unreadNotifications = AppNotification::where('user_id', $user->id)
            ->whereNull('read_at')
            ->count();

        $activeConvIds = ConversationMember::where('user_id', $user->id)
            ->whereNull('deleted_at')
            ->pluck('conversation_id')
            ->all();

        $unreadMessages = empty($activeConvIds) ? 0 : Message::whereIn('conversation_id', $activeConvIds)
            ->where('sender_id', '!=', $user->id)
            ->whereNull('read_at')
            ->count();

        $ownedPages = Page::where('owner_id', $user->id)
            ->orderBy('name')
            ->get(['id', 'name', 'slug', 'avatar']);

        $approvedGroupIds = GroupMember::where('user_id', $user->id)
            ->where('status', 'approved')
            ->pluck('group_id')
            ->all();

        $joinedGroups = empty($approvedGroupIds) ? [] : Group::whereIn('id', $approvedGroupIds)
            ->orderBy('name')
            ->get(['id', 'name', 'slug', 'avatar', 'privacy']);

        return response()->json([
            'user' => array_merge($user->toSummaryArray(), [
                'email' => $user->email,
            ]),
            'counts' => [
                'pending_friend_requests' => $pendingFriendRequests,
                'unread_notifications' => $unreadNotifications,
                'unread_messages' => $unreadMessages,
                'friends' => Friendship::where('user_id', $user->id)->count(),
            ],
            'owned_pages' => $ownedPages,
            'joined_groups' => $joinedGroups,
        ]);
    }

    public function show(Request $request, $userId)
    {
        $viewer = $request->user();
        $target = User::findOrFail($userId);

        $friendship = SocialSerializer::friendshipState($viewer, (int) $target->id);
        $canSeeFriendsPosts = ((int) $viewer->id === (int) $target->id) || ($friendship['status'] === 'friends');

        $postsQuery = Post::with(['user', 'page', 'group', 'sharedPost.user', 'sharedPost.page', 'sharedPost.group'])
            ->withCount(['likes', 'comments', 'shares'])
            ->where('user_id', $target->id)
            ->whereNull('page_id')
            ->whereNull('group_id');

        if (!$canSeeFriendsPosts) {
            $postsQuery->where('visibility', 'public');
        }

        $posts = $postsQuery
            ->orderBy('created_at', 'desc')
            ->orderBy('id', 'desc')
            ->limit(50)
            ->get();

        $likedPostIds = $posts->isEmpty() ? [] : PostLike::where('user_id', $viewer->id)
            ->whereIn('post_id', $posts->pluck('id')->all())
            ->pluck('post_id')
            ->map(function ($id) {
                return (int) $id;
            })
            ->all();

        $friendIds = $target->friendIds();
        $friends = empty($friendIds) ? [] : User::whereIn('id', $friendIds)
            ->orderBy('name')
            ->limit(24)
            ->get()
            ->map(function (User $u) {
                return $u->toSummaryArray();
            })
            ->values();

        return response()->json([
            'user' => $target->toSummaryArray(),
            'friendship' => $friendship,
            'friends_count' => count($friendIds),
            'friends' => $friends,
            'posts' => $posts->map(function (Post $p) use ($viewer, $likedPostIds) {
                return SocialSerializer::post($p, $viewer, $likedPostIds);
            })->values(),
        ]);
    }

    public function update(Request $request)
    {
        $user = $request->user();

        $validated = $request->validate([
            'name' => 'sometimes|required|string|max:120',
            'bio' => 'nullable|string|max:500',
            'location' => 'nullable|string|max:120',
            'website' => 'nullable|string|max:190',
            'locale' => 'nullable|in:fr,ar,en',
            'dark_mode' => 'nullable|boolean',
        ]);

        foreach (['name', 'bio', 'location', 'website', 'locale'] as $field) {
            if ($request->exists($field)) {
                $user->{$field} = $validated[$field] ?? null;
            }
        }

        if ($request->exists('dark_mode')) {
            $user->dark_mode = (bool) $request->input('dark_mode');
        }

        if ($request->boolean('remove_avatar')) {
            $user->avatar = null;
        } else {
            $avatar = MediaService::resolveImageInput($request, 'avatar');
            if ($avatar !== null) {
                $user->avatar = $avatar;
            }
        }

        if ($request->boolean('remove_cover')) {
            $user->cover = null;
        } else {
            $cover = MediaService::resolveImageInput($request, 'cover');
            if ($cover !== null) {
                $user->cover = $cover;
            }
        }

        $user->save();

        return response()->json([
            'user' => array_merge($user->toSummaryArray(), [
                'email' => $user->email,
            ]),
        ]);
    }
}
