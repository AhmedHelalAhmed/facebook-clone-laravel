<?php

namespace App\Http\Controllers\Api;

use App\Comment;
use App\Http\Controllers\Controller;
use App\Page;
use App\PageAdmin;
use App\PageBlockedUser;
use App\PageFollower;
use App\PagePost;
use App\Post;
use App\PostLike;
use App\Report;
use App\Services\AuditService;
use App\Services\RbacService;
use App\Services\SocialSerializer;
use App\User;
use Illuminate\Http\Request;

class PageManageApiController extends Controller
{
    private function loadAuthorizedPage(Request $request, $pageId, string $capability = 'view'): Page
    {
        $page = Page::with('owner')->withCount(['followers', 'posts'])->findOrFail($pageId);
        if (!RbacService::canManagePage($request->user(), $page, $capability)) {
            abort(403, 'Forbidden: insufficient Page management permissions.');
        }
        return $page;
    }

    public function overview(Request $request, $pageId)
    {
        $viewer = $request->user();
        $page = $this->loadAuthorizedPage($request, $pageId, 'view');

        $postIds = Post::where('page_id', $page->id)->pluck('id')->all();
        $totalLikes = empty($postIds) ? 0 : PostLike::whereIn('post_id', $postIds)->count();
        $totalComments = empty($postIds) ? 0 : Comment::whereIn('post_id', $postIds)->count();
        $newFollowers7d = PageFollower::where('page_id', $page->id)
            ->where('created_at', '>=', now()->subDays(7))
            ->count();
        $openReports = Report::where('page_id', $page->id)->whereIn('status', ['new', 'in_review'])->count();

        // 7-day follower growth & post activity series
        $daily = [];
        for ($i = 6; $i >= 0; $i--) {
            $dayStart = now()->subDays($i)->startOfDay();
            $dayEnd = now()->subDays($i)->endOfDay();
            $daily[] = [
                'date' => $dayStart->format('Y-m-d'),
                'followers' => PageFollower::where('page_id', $page->id)->whereBetween('created_at', [$dayStart, $dayEnd])->count(),
                'posts' => Post::where('page_id', $page->id)->whereBetween('created_at', [$dayStart, $dayEnd])->count(),
            ];
        }

        return response()->json([
            'page' => SocialSerializer::page($page, $viewer),
            'stats' => [
                'followers' => (int) $page->followers_count,
                'new_followers_7d' => $newFollowers7d,
                'posts' => (int) $page->posts_count,
                'total_likes' => $totalLikes,
                'total_comments' => $totalComments,
                'total_interactions' => $totalLikes + $totalComments,
                'open_reports' => $openReports,
            ],
            'daily_activity' => $daily,
        ]);
    }

    public function posts(Request $request, $pageId)
    {
        $viewer = $request->user();
        $page = $this->loadAuthorizedPage($request, $pageId, 'view');

        $posts = Post::with(['user', 'page'])
            ->withCount(['likes', 'comments', 'shares'])
            ->where('page_id', $page->id)
            ->orderBy('is_pinned', 'desc')
            ->orderBy('created_at', 'desc')
            ->limit(60)
            ->get();

        $postIds = $posts->pluck('id')->all();
        $recentComments = empty($postIds) ? [] : Comment::with(['user'])
            ->whereIn('post_id', $postIds)
            ->orderBy('created_at', 'desc')
            ->limit(50)
            ->get()
            ->map(function (Comment $c) {
                return [
                    'id' => (int) $c->id,
                    'post_id' => (int) $c->post_id,
                    'body' => $c->body,
                    'is_hidden' => (bool) $c->is_hidden,
                    'author' => $c->user ? $c->user->toSummaryArray() : null,
                    'created_at' => $c->created_at ? $c->created_at->toIso8601String() : null,
                ];
            })->values();

        return response()->json([
            'page' => SocialSerializer::page($page, $viewer),
            'posts' => $posts->map(function (Post $p) use ($viewer) {
                return SocialSerializer::post($p, $viewer);
            })->values(),
            'recent_comments' => $recentComments,
        ]);
    }

    public function togglePin(Request $request, $pageId, $postId)
    {
        $viewer = $request->user();
        $page = $this->loadAuthorizedPage($request, $pageId, 'publish');

        $post = Post::where('id', $postId)->where('page_id', $page->id)->firstOrFail();
        $post->is_pinned = !$post->is_pinned;
        $post->save();

        PagePost::updateOrCreate(
            ['page_id' => $page->id, 'post_id' => $post->id],
            ['posted_by_user_id' => $post->user_id, 'is_pinned' => $post->is_pinned]
        );

        AuditService::log($viewer->id, 'page.post_pin_toggled', 'post', $post->id, 'page', null, ['is_pinned' => $post->is_pinned], null, $request);

        return response()->json(['is_pinned' => (bool) $post->is_pinned]);
    }

    public function moderateComment(Request $request, $pageId, $commentId)
    {
        $viewer = $request->user();
        $page = $this->loadAuthorizedPage($request, $pageId, 'moderate');

        $validated = $request->validate([
            'action' => 'required|in:hide,unhide,delete',
        ]);

        $comment = Comment::with('post')->findOrFail($commentId);
        if (!$comment->post || (int) $comment->post->page_id !== (int) $page->id) {
            return response()->json(['message' => 'Comment does not belong to this Page.'], 403);
        }

        if ($validated['action'] === 'delete') {
            $comment->delete();
            AuditService::recordModeration($viewer->id, 'comment', (int) $commentId, 'delete', 'page');
            return response()->json(['deleted' => true]);
        }

        $comment->is_hidden = $validated['action'] === 'hide';
        $comment->save();

        AuditService::recordModeration($viewer->id, 'comment', (int) $comment->id, $validated['action'], 'page');

        return response()->json(['is_hidden' => (bool) $comment->is_hidden]);
    }

    public function followers(Request $request, $pageId)
    {
        $viewer = $request->user();
        $page = $this->loadAuthorizedPage($request, $pageId, 'view');
        $q = trim((string) $request->query('q', ''));

        $followersQuery = PageFollower::with('user')->where('page_id', $page->id);
        if ($q !== '') {
            $like = '%' . mb_strtolower($q) . '%';
            $followersQuery->whereHas('user', function ($sub) use ($like) {
                $sub->whereRaw('LOWER(name) LIKE ?', [$like]);
            });
        }

        $followers = $followersQuery->orderBy('created_at', 'desc')
            ->limit(100)
            ->get()
            ->map(function (PageFollower $pf) {
                return [
                    'id' => (int) $pf->id,
                    'user' => $pf->user ? $pf->user->toSummaryArray() : null,
                    'followed_at' => $pf->created_at ? $pf->created_at->toIso8601String() : null,
                ];
            })->values();

        $blocked = PageBlockedUser::with('user')
            ->where('page_id', $page->id)
            ->orderBy('created_at', 'desc')
            ->get()
            ->map(function (PageBlockedUser $pb) {
                return [
                    'id' => (int) $pb->id,
                    'user' => $pb->user ? $pb->user->toSummaryArray() : null,
                    'reason' => $pb->reason,
                    'blocked_at' => $pb->created_at ? $pb->created_at->toIso8601String() : null,
                ];
            })->values();

        return response()->json([
            'page' => SocialSerializer::page($page, $viewer),
            'followers' => $followers,
            'blocked_users' => $blocked,
        ]);
    }

    public function blockFollower(Request $request, $pageId, $userId)
    {
        $viewer = $request->user();
        $page = $this->loadAuthorizedPage($request, $pageId, 'followers');

        $targetId = (int) $userId;
        if ($targetId === (int) $page->owner_id) {
            return response()->json(['message' => 'Cannot block Page owner.'], 422);
        }

        PageFollower::where('page_id', $page->id)->where('user_id', $targetId)->delete();
        PageBlockedUser::updateOrCreate(
            ['page_id' => $page->id, 'user_id' => $targetId],
            ['blocked_by' => $viewer->id, 'reason' => $request->input('reason')]
        );

        AuditService::log($viewer->id, 'page.follower_blocked', 'user', $targetId, 'page', null, ['page_id' => $page->id], null, $request);

        return response()->json(['blocked' => true]);
    }

    public function unblockFollower(Request $request, $pageId, $userId)
    {
        $page = $this->loadAuthorizedPage($request, $pageId, 'followers');
        PageBlockedUser::where('page_id', $page->id)->where('user_id', (int) $userId)->delete();
        return response()->json(['blocked' => false]);
    }

    public function roles(Request $request, $pageId)
    {
        $viewer = $request->user();
        $page = $this->loadAuthorizedPage($request, $pageId, 'view');

        $admins = PageAdmin::with('user')
            ->where('page_id', $page->id)
            ->orderBy('created_at', 'asc')
            ->get()
            ->map(function (PageAdmin $pa) {
                return [
                    'id' => (int) $pa->id,
                    'role' => $pa->role,
                    'permissions' => $pa->permissions ?: [],
                    'user' => $pa->user ? $pa->user->toSummaryArray() : null,
                    'created_at' => $pa->created_at ? $pa->created_at->toIso8601String() : null,
                ];
            })->values();

        return response()->json([
            'page' => SocialSerializer::page($page, $viewer),
            'admins' => $admins,
        ]);
    }

    public function assignRole(Request $request, $pageId)
    {
        $viewer = $request->user();
        $page = $this->loadAuthorizedPage($request, $pageId, 'roles');

        $validated = $request->validate([
            'user_identifier' => 'required|string|max:190', // user ID, email, or exact name
            'role' => 'required|in:admin,editor,moderator',
        ]);

        $ident = trim($validated['user_identifier']);
        $target = is_numeric($ident)
            ? User::find((int) $ident)
            : User::whereRaw('LOWER(email) = ?', [mb_strtolower($ident)])
                ->orWhereRaw('LOWER(name) = ?', [mb_strtolower($ident)])
                ->first();

        if (!$target) {
            return response()->json(['message' => 'User not found.'], 404);
        }

        if ((int) $target->id === (int) $page->owner_id) {
            return response()->json(['message' => 'This user is already the Page Owner.'], 422);
        }

        PageAdmin::updateOrCreate(
            ['page_id' => $page->id, 'user_id' => $target->id],
            ['role' => $validated['role'], 'assigned_by' => $viewer->id]
        );

        AuditService::log($viewer->id, 'page.role_assigned', 'user', $target->id, 'page', null, [
            'page_id' => $page->id,
            'role' => $validated['role'],
        ], null, $request);

        return response()->json(['assigned' => true]);
    }

    public function removeRole(Request $request, $pageId, $userId)
    {
        $viewer = $request->user();
        $page = $this->loadAuthorizedPage($request, $pageId, 'roles');

        if ((int) $userId === (int) $page->owner_id) {
            return response()->json(['message' => 'Cannot remove the Page Owner.'], 422);
        }

        PageAdmin::where('page_id', $page->id)->where('user_id', (int) $userId)->delete();
        AuditService::log($viewer->id, 'page.role_removed', 'user', (int) $userId, 'page', null, ['page_id' => $page->id], null, $request);

        return response()->json(['removed' => true]);
    }
}
