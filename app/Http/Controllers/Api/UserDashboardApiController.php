<?php

namespace App\Http\Controllers\Api;

use App\Comment;
use App\FriendRequest;
use App\Friendship;
use App\Group;
use App\GroupAdmin;
use App\GroupMember;
use App\Http\Controllers\Controller;
use App\Page;
use App\PageAdmin;
use App\PageFollower;
use App\Post;
use App\PostLike;
use App\Report;
use App\SavedPost;
use App\Services\AuditService;
use App\Services\RbacService;
use App\Services\SocialSerializer;
use App\User;
use App\UserBlock;
use Illuminate\Http\Request;
use Illuminate\Support\Facades\Hash;

class UserDashboardApiController extends Controller
{
    public function overview(Request $request)
    {
        $user = $request->user();

        $myPostsCount = Post::where('user_id', $user->id)->count();
        $savedPostsCount = SavedPost::where('user_id', $user->id)->count();
        $friendsCount = Friendship::where('user_id', $user->id)->count();
        $myCommentsCount = Comment::where('user_id', $user->id)->count();
        $myLikesGivenCount = PostLike::where('user_id', $user->id)->count();
        $myReportsCount = Report::where('reporter_id', $user->id)->count();
        $blockedCount = UserBlock::where('blocker_id', $user->id)->count();

        // Managed & followed pages
        $adminPageIds = PageAdmin::where('user_id', $user->id)->pluck('page_id')->all();
        $managedPages = Page::withCount(['followers', 'posts'])
            ->where('owner_id', $user->id)
            ->orWhereIn('id', empty($adminPageIds) ? [0] : $adminPageIds)
            ->orderBy('created_at', 'desc')
            ->get()
            ->map(function (Page $p) use ($user) {
                return SocialSerializer::page($p, $user);
            })->values();

        $followedPageIds = PageFollower::where('user_id', $user->id)->pluck('page_id')->all();
        $followedPages = empty($followedPageIds) ? [] : Page::withCount(['followers', 'posts'])
            ->whereIn('id', $followedPageIds)
            ->orderBy('name')
            ->get()
            ->map(function (Page $p) use ($user, $followedPageIds) {
                return SocialSerializer::page($p, $user, array_map('intval', $followedPageIds));
            })->values();

        // Owned & joined groups
        $memberGroupIds = GroupMember::where('user_id', $user->id)->where('status', 'approved')->pluck('group_id')->all();
        $extraAdminGroupIds = GroupAdmin::where('user_id', $user->id)->pluck('group_id')->all();
        $allGroupIds = array_values(array_unique(array_merge($memberGroupIds, $extraAdminGroupIds)));

        $myGroups = empty($allGroupIds) ? [] : Group::withCount([
            'members as approved_members_count' => function ($q) {
                $q->where('status', 'approved');
            },
        ])
            ->whereIn('id', $allGroupIds)
            ->orderBy('created_at', 'desc')
            ->get()
            ->map(function (Group $g) use ($user) {
                $pendingJoinCount = RbacService::canManageGroup($user, $g, 'requests')
                    ? GroupMember::where('group_id', $g->id)->where('status', 'pending')->count()
                    : 0;
                return array_merge(SocialSerializer::group($g, $user), [
                    'pending_requests_count' => $pendingJoinCount,
                ]);
            })->values();

        return response()->json([
            'stats' => [
                'posts' => $myPostsCount,
                'saved_posts' => $savedPostsCount,
                'friends' => $friendsCount,
                'comments' => $myCommentsCount,
                'likes_given' => $myLikesGivenCount,
                'reports' => $myReportsCount,
                'blocked_users' => $blockedCount,
            ],
            'managed_pages' => $managedPages,
            'followed_pages' => $followedPages,
            'my_groups' => $myGroups,
        ]);
    }

    public function updateSecurity(Request $request)
    {
        $user = $request->user();

        $validated = $request->validate([
            'current_password' => 'required|string',
            'email' => 'nullable|email|max:190',
            'new_password' => 'nullable|string|min:8|confirmed',
        ]);

        if (!Hash::check($validated['current_password'], $user->password)) {
            return response()->json(['message' => 'Current password is incorrect.'], 422);
        }

        $changes = [];

        if (!empty($validated['email'])) {
            $newEmail = mb_strtolower(trim($validated['email']));
            if ($newEmail !== mb_strtolower($user->email)) {
                $exists = User::whereRaw('LOWER(email) = ?', [$newEmail])
                    ->where('id', '!=', $user->id)
                    ->exists();
                if ($exists) {
                    return response()->json(['message' => 'This email address is already in use.'], 422);
                }
                $oldEmail = $user->email;
                $user->email = $newEmail;
                $changes['email'] = ['from' => $oldEmail, 'to' => $newEmail];
            }
        }

        if (!empty($validated['new_password'])) {
            $user->password = Hash::make($validated['new_password']);
            $changes['password'] = 'updated';
        }

        $user->save();

        if (!empty($changes)) {
            AuditService::log($user->id, 'user.security_updated', 'user', $user->id, 'user', null, $changes, null, $request);
        }

        return response()->json([
            'updated' => true,
            'user' => array_merge($user->toSummaryArray(), ['email' => $user->email]),
        ]);
    }

    public function content(Request $request)
    {
        $user = $request->user();

        $myPosts = Post::with(['user', 'page', 'group', 'sharedPost.user'])
            ->withCount(['likes', 'comments', 'shares'])
            ->where('user_id', $user->id)
            ->orderBy('created_at', 'desc')
            ->limit(60)
            ->get();

        $savedPostIds = SavedPost::where('user_id', $user->id)
            ->orderBy('created_at', 'desc')
            ->pluck('post_id')
            ->map('intval')
            ->all();

        $savedPosts = empty($savedPostIds) ? collect([]) : Post::with(['user', 'page', 'group', 'sharedPost.user'])
            ->withCount(['likes', 'comments', 'shares'])
            ->whereIn('id', $savedPostIds)
            ->orderBy('created_at', 'desc')
            ->get();

        $allIds = array_values(array_unique(array_merge($myPosts->pluck('id')->all(), $savedPostIds)));
        $likedIds = empty($allIds) ? [] : PostLike::where('user_id', $user->id)
            ->whereIn('post_id', $allIds)->pluck('post_id')->map('intval')->all();

        $myComments = Comment::with(['post.user'])
            ->where('user_id', $user->id)
            ->orderBy('created_at', 'desc')
            ->limit(60)
            ->get()
            ->map(function (Comment $c) {
                return [
                    'id' => (int) $c->id,
                    'post_id' => (int) $c->post_id,
                    'body' => $c->body,
                    'post_excerpt' => $c->post ? mb_substr($c->post->body ?: '[Media Post]', 0, 100) : '[Deleted Post]',
                    'created_at' => $c->created_at ? $c->created_at->toIso8601String() : null,
                ];
            })->values();

        return response()->json([
            'my_posts' => $myPosts->map(function (Post $p) use ($user, $likedIds, $savedPostIds) {
                return SocialSerializer::post($p, $user, $likedIds, $savedPostIds);
            })->values(),
            'saved_posts' => $savedPosts->map(function (Post $p) use ($user, $likedIds, $savedPostIds) {
                return SocialSerializer::post($p, $user, $likedIds, $savedPostIds);
            })->values(),
            'media_posts' => $myPosts->filter(function (Post $p) {
                return (bool) ($p->resolvedImage() || $p->media_video);
            })->map(function (Post $p) use ($user, $likedIds, $savedPostIds) {
                return SocialSerializer::post($p, $user, $likedIds, $savedPostIds);
            })->values(),
            'my_comments' => $myComments,
        ]);
    }

    public function activity(Request $request)
    {
        $user = $request->user();

        $likes = PostLike::with(['post.user'])
            ->where('user_id', $user->id)
            ->orderBy('created_at', 'desc')
            ->limit(40)
            ->get()
            ->map(function (PostLike $pl) {
                return [
                    'id' => (int) $pl->id,
                    'post_id' => (int) $pl->post_id,
                    'post_excerpt' => $pl->post ? mb_substr($pl->post->body ?: '[Media Post]', 0, 100) : '[Deleted]',
                    'post_author' => $pl->post && $pl->post->user ? $pl->post->user->name : null,
                    'created_at' => $pl->created_at ? $pl->created_at->toIso8601String() : null,
                ];
            })->values();

        $comments = Comment::with(['post.user'])
            ->where('user_id', $user->id)
            ->orderBy('created_at', 'desc')
            ->limit(40)
            ->get()
            ->map(function (Comment $c) {
                return [
                    'id' => (int) $c->id,
                    'post_id' => (int) $c->post_id,
                    'body' => $c->body,
                    'post_author' => $c->post && $c->post->user ? $c->post->user->name : null,
                    'created_at' => $c->created_at ? $c->created_at->toIso8601String() : null,
                ];
            })->values();

        $shares = Post::with(['sharedPost.user'])
            ->where('user_id', $user->id)
            ->whereNotNull('shared_post_id')
            ->orderBy('created_at', 'desc')
            ->limit(40)
            ->get()
            ->map(function (Post $p) {
                return [
                    'id' => (int) $p->id,
                    'body' => $p->body,
                    'original_excerpt' => $p->sharedPost ? mb_substr($p->sharedPost->body ?: '[Media Post]', 0, 100) : '[Deleted]',
                    'created_at' => $p->created_at ? $p->created_at->toIso8601String() : null,
                ];
            })->values();

        $incomingRequests = FriendRequest::with('sender')
            ->where('receiver_id', $user->id)
            ->where('status', 'pending')
            ->orderBy('created_at', 'desc')
            ->get()
            ->map(function (FriendRequest $fr) {
                return [
                    'id' => (int) $fr->id,
                    'user' => $fr->sender ? $fr->sender->toSummaryArray() : null,
                    'created_at' => $fr->created_at ? $fr->created_at->toIso8601String() : null,
                ];
            })->values();

        $outgoingRequests = FriendRequest::with('receiver')
            ->where('sender_id', $user->id)
            ->where('status', 'pending')
            ->orderBy('created_at', 'desc')
            ->get()
            ->map(function (FriendRequest $fr) {
                return [
                    'id' => (int) $fr->id,
                    'user' => $fr->receiver ? $fr->receiver->toSummaryArray() : null,
                    'created_at' => $fr->created_at ? $fr->created_at->toIso8601String() : null,
                ];
            })->values();

        $reports = Report::with('reviewer')
            ->where('reporter_id', $user->id)
            ->orderBy('created_at', 'desc')
            ->limit(50)
            ->get()
            ->map(function (Report $r) {
                return ReportApiController::serializeReport($r, false);
            })->values();

        return response()->json([
            'likes' => $likes,
            'comments' => $comments,
            'shares' => $shares,
            'incoming_requests' => $incomingRequests,
            'outgoing_requests' => $outgoingRequests,
            'reports' => $reports,
        ]);
    }

    public function blocks(Request $request)
    {
        $user = $request->user();
        $blocks = UserBlock::with('blockedUser')
            ->where('blocker_id', $user->id)
            ->orderBy('created_at', 'desc')
            ->get()
            ->map(function (UserBlock $ub) {
                return [
                    'id' => (int) $ub->id,
                    'user' => $ub->blockedUser ? $ub->blockedUser->toSummaryArray() : null,
                    'blocked_at' => $ub->created_at ? $ub->created_at->toIso8601String() : null,
                ];
            })->values();

        return response()->json(['blocks' => $blocks]);
    }

    public function blockUser(Request $request, $targetUserId)
    {
        $user = $request->user();
        $target = User::findOrFail($targetUserId);

        if ((int) $target->id === (int) $user->id) {
            return response()->json(['message' => 'Cannot block yourself.'], 422);
        }

        UserBlock::firstOrCreate([
            'blocker_id' => $user->id,
            'blocked_id' => $target->id,
        ]);

        // Sever friendship & pending requests automatically
        Friendship::where(function ($q) use ($user, $target) {
            $q->where('user_id', $user->id)->where('friend_id', $target->id);
        })->orWhere(function ($q) use ($user, $target) {
            $q->where('user_id', $target->id)->where('friend_id', $user->id);
        })->delete();

        FriendRequest::where(function ($q) use ($user, $target) {
            $q->where('sender_id', $user->id)->where('receiver_id', $target->id);
        })->orWhere(function ($q) use ($user, $target) {
            $q->where('sender_id', $target->id)->where('receiver_id', $user->id);
        })->delete();

        return response()->json(['blocked' => true]);
    }

    public function unblockUser(Request $request, $targetUserId)
    {
        $user = $request->user();
        UserBlock::where('blocker_id', $user->id)
            ->where('blocked_id', (int) $targetUserId)
            ->delete();

        return response()->json(['blocked' => false]);
    }
}
