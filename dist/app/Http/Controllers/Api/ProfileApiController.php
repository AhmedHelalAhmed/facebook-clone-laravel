<?php

namespace App\Http\Controllers\Api;

use App\AppNotification;
use App\ConversationMember;
use App\FriendRequest;
use App\Friendship;
use App\Group;
use App\GroupAdmin;
use App\GroupMember;
use App\Http\Controllers\Controller;
use App\Message;
use App\Page;
use App\PageAdmin;
use App\Post;
use App\PostLike;
use App\Report;
use App\SavedPost;
use App\Services\MediaService;
use App\Services\RbacService;
use App\Services\SocialSerializer;
use App\User;
use App\UserBlock;
use Illuminate\Http\Request;

class ProfileApiController extends Controller
{
    public function me(Request $request)
    {
        $user = $request->user();
        RbacService::ensureUserDefaultRole($user);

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

        // Pages user owns OR administers
        $adminPageIds = PageAdmin::where('user_id', $user->id)->pluck('page_id')->all();
        $ownedPages = Page::where('owner_id', $user->id)
            ->orWhereIn('id', empty($adminPageIds) ? [0] : $adminPageIds)
            ->orderBy('name')
            ->get(['id', 'owner_id', 'name', 'slug', 'avatar', 'status'])
            ->map(function (Page $p) use ($user) {
                return [
                    'id' => (int) $p->id,
                    'name' => $p->name,
                    'slug' => $p->slug,
                    'avatar' => $p->avatar,
                    'status' => $p->status ?: 'active',
                    'role' => RbacService::pageRole($user, $p),
                ];
            })
            ->values();

        // Groups user belongs to + role
        $approvedGroupIds = GroupMember::where('user_id', $user->id)
            ->where('status', 'approved')
            ->pluck('group_id')
            ->all();
        $extraAdminGroupIds = GroupAdmin::where('user_id', $user->id)->pluck('group_id')->all();
        $allGroupIds = array_values(array_unique(array_merge($approvedGroupIds, $extraAdminGroupIds)));

        $joinedGroups = empty($allGroupIds) ? [] : Group::whereIn('id', $allGroupIds)
            ->orderBy('name')
            ->get(['id', 'owner_id', 'name', 'slug', 'avatar', 'privacy', 'status'])
            ->map(function (Group $g) use ($user) {
                $role = RbacService::groupRole($user, $g);
                return [
                    'id' => (int) $g->id,
                    'name' => $g->name,
                    'slug' => $g->slug,
                    'avatar' => $g->avatar,
                    'privacy' => $g->privacy,
                    'status' => $g->status ?: 'active',
                    'role' => $role,
                    'can_manage' => in_array($role, ['owner', 'admin', 'moderator'], true) || $user->isSuperAdmin(),
                ];
            })
            ->values();

        $openReportsCount = $user->isPlatformModerator()
            ? Report::whereIn('status', ['new', 'in_review'])->count()
            : 0;

        return response()->json([
            'user' => array_merge($user->toSummaryArray(), [
                'email' => $user->email,
            ]),
            'counts' => [
                'pending_friend_requests' => $pendingFriendRequests,
                'unread_notifications' => $unreadNotifications,
                'unread_messages' => $unreadMessages,
                'friends' => Friendship::where('user_id', $user->id)->count(),
                'open_reports' => $openReportsCount,
            ],
            'owned_pages' => $ownedPages,
            'joined_groups' => $joinedGroups,
            'open_super_admin_unlocked' => RbacService::isOpenSuperAdminUnlocked(),
        ]);
    }

    public function show(Request $request, $userId)
    {
        $viewer = $request->user('api') ?: $request->user();
        $target = User::findOrFail($userId);

        if ($viewer) {
            $blockedMe = UserBlock::where('blocker_id', $target->id)
                ->where('blocked_id', $viewer->id)
                ->exists();
            if ($blockedMe && !$viewer->isPlatformModerator()) {
                return response()->json(['message' => 'This profile is unavailable.'], 403);
            }
        }

        $friendship = SocialSerializer::friendshipState($viewer, (int) $target->id);
        $canSeeFriendsPosts = $viewer && (((int) $viewer->id === (int) $target->id) || ($friendship['status'] === 'friends') || $viewer->isPlatformModerator());

        $postsQuery = Post::with(['user.userRoles.role', 'page', 'group', 'sharedPost.user.userRoles.role', 'sharedPost.page', 'sharedPost.group'])
            ->withCount(['likes', 'comments', 'shares'])
            ->where('user_id', $target->id)
            ->whereNull('page_id')
            ->whereNull('group_id')
            ->where('moderation_status', 'approved');

        if (!$canSeeFriendsPosts) {
            $postsQuery->where('visibility', 'public');
        }

        $posts = $postsQuery
            ->orderBy('created_at', 'desc')
            ->orderBy('id', 'desc')
            ->limit(50)
            ->get();

        $postIds = $posts->pluck('id')->all();
        $likedPostIds = (!$viewer || empty($postIds)) ? [] : PostLike::where('user_id', $viewer->id)
            ->whereIn('post_id', $postIds)
            ->pluck('post_id')->map('intval')->all();
        $savedPostIds = (!$viewer || empty($postIds)) ? [] : SavedPost::where('user_id', $viewer->id)
            ->whereIn('post_id', $postIds)
            ->pluck('post_id')->map('intval')->all();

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
            'posts' => $posts->map(function (Post $p) use ($viewer, $likedPostIds, $savedPostIds) {
                return SocialSerializer::post($p, $viewer, $likedPostIds, $savedPostIds);
            })->values(),
        ]);
    }

    public function update(Request $request)
    {
        $user = $request->user();

        if ($request->exists('allow_messages')) {
            $rawAllow = $request->input('allow_messages');
            if (is_bool($rawAllow) || $rawAllow === 0 || $rawAllow === 1 || $rawAllow === '0' || $rawAllow === '1') {
                $request->merge(['allow_messages' => ((bool) $rawAllow) ? 'everyone' : 'friends']);
            }
        }

        $validated = $request->validate([
            'name' => 'sometimes|required|string|max:120',
            'bio' => 'nullable|string|max:500',
            'location' => 'nullable|string|max:120',
            'website' => 'nullable|string|max:190',
            'profession' => 'nullable|string|in:' . implode(',', \App\Services\MedicalAiService::validProfessionSlugs()),
            'medical_specialty' => 'nullable|string|max:80',
            'locale' => 'nullable|in:fr,ar,en',
            'dark_mode' => 'nullable|boolean',
            'default_post_visibility' => 'nullable|in:public,friends',
            'allow_friend_requests' => 'nullable|boolean',
            'allow_messages' => 'nullable|in:everyone,friends',
            'email_notifications' => 'nullable|boolean',
        ]);

        foreach (['name', 'bio', 'location', 'website', 'profession', 'medical_specialty', 'locale', 'default_post_visibility', 'allow_messages'] as $field) {
            if ($request->exists($field) && isset($validated[$field])) {
                $user->{$field} = $validated[$field];
            } elseif ($request->exists($field) && in_array($field, ['bio', 'location', 'website', 'medical_specialty'], true)) {
                $user->{$field} = null;
            }
        }
        if (($user->profession ?: 'other') === 'doctor' && empty($user->medical_specialty)) {
            $user->medical_specialty = 'medecine_generale';
        }

        foreach (['dark_mode', 'allow_friend_requests', 'email_notifications'] as $boolField) {
            if ($request->exists($boolField)) {
                $user->{$boolField} = (bool) $request->input($boolField);
            }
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
