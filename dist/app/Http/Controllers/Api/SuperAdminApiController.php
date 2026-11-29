<?php

namespace App\Http\Controllers\Api;

use App\AuditLog;
use App\Comment;
use App\Group;
use App\GroupAdmin;
use App\GroupMember;
use App\Http\Controllers\Controller;
use App\Message;
use App\ModerationAction;
use App\Page;
use App\PageAdmin;
use App\Permission;
use App\Post;
use App\Report;
use App\Role;
use App\Services\AuditService;
use App\Services\PlatformSettingService;
use App\Services\RbacService;
use App\User;
use App\UserRole;
use Illuminate\Http\Request;

class SuperAdminApiController extends Controller
{
    public function overview(Request $request)
    {
        $totalUsers = User::count();
        $activeUsers24h = User::where('last_seen_at', '>=', now()->subDay())->count();
        $onlineNow = User::where('last_seen_at', '>=', now()->subMinutes(2))->count();
        $newUsers7d = User::where('created_at', '>=', now()->subDays(7))->count();
        $bannedOrRestricted = User::whereIn('account_status', ['disabled', 'suspended', 'banned'])->count();

        $totalPosts = Post::count();
        $totalComments = Comment::count();
        $totalMessages = Message::count();
        $totalPages = Page::count();
        $totalGroups = Group::count();
        $openReports = Report::whereIn('status', ['new', 'in_review'])->count();
        $reportedPosts = Report::where('target_type', 'post')->whereIn('status', ['new', 'in_review'])->count();

        // Batch 7-day growth in 4 grouped queries instead of 28 sequential remote round-trips
        $since = now()->subDays(6)->startOfDay();
        $userByDay = User::where('created_at', '>=', $since)
            ->selectRaw('DATE(created_at) as d, COUNT(*) as c')->groupBy('d')->pluck('c', 'd')->all();
        $postByDay = Post::where('created_at', '>=', $since)
            ->selectRaw('DATE(created_at) as d, COUNT(*) as c')->groupBy('d')->pluck('c', 'd')->all();
        $commentByDay = Comment::where('created_at', '>=', $since)
            ->selectRaw('DATE(created_at) as d, COUNT(*) as c')->groupBy('d')->pluck('c', 'd')->all();
        $reportByDay = Report::where('created_at', '>=', $since)
            ->selectRaw('DATE(created_at) as d, COUNT(*) as c')->groupBy('d')->pluck('c', 'd')->all();

        $growth = [];
        for ($i = 6; $i >= 0; $i--) {
            $day = now()->subDays($i)->startOfDay();
            $dKey = $day->format('Y-m-d');
            $growth[] = [
                'date' => $dKey,
                'label' => $day->format('d/m'),
                'users' => isset($userByDay[$dKey]) ? (int) $userByDay[$dKey] : 0,
                'posts' => isset($postByDay[$dKey]) ? (int) $postByDay[$dKey] : 0,
                'comments' => isset($commentByDay[$dKey]) ? (int) $commentByDay[$dKey] : 0,
                'reports' => isset($reportByDay[$dKey]) ? (int) $reportByDay[$dKey] : 0,
            ];
        }

        $recentAudit = AuditLog::with('actor.userRoles.role')
            ->orderBy('created_at', 'desc')
            ->limit(15)
            ->get()
            ->map(function (AuditLog $log) {
                return self::serializeAudit($log);
            })->values();

        $metrics = [
            'total_users' => $totalUsers,
            'active_users_24h' => $activeUsers24h,
            'online_now' => $onlineNow,
            'online_users' => $onlineNow,
            'new_users_7d' => $newUsers7d,
            'banned_accounts' => $bannedOrRestricted,
            'total_posts' => $totalPosts,
            'total_comments' => $totalComments,
            'total_messages' => $totalMessages,
            'total_pages' => $totalPages,
            'total_groups' => $totalGroups,
            'open_reports' => $openReports,
            'reported_posts' => $reportedPosts,
        ];

        return response()->json([
            'open_super_admin_unlocked' => false,
            'metrics' => $metrics,
            'kpis' => $metrics,
            'growth_chart' => $growth,
            'recent_audit' => $recentAudit,
        ]);
    }

    public function users(Request $request)
    {
        $q = trim((string) $request->query('q', ''));
        $status = (string) $request->query('status', '');
        $role = (string) $request->query('role', '');
        $sort = (string) $request->query('sort', 'newest');
        $perPage = min(50, max(10, (int) $request->query('per_page', 20)));

        $query = User::withCount(['posts', 'friendships']);

        if ($q !== '') {
            $like = '%' . mb_strtolower($q) . '%';
            $query->where(function ($sub) use ($like) {
                $sub->whereRaw('LOWER(name) LIKE ?', [$like])
                    ->orWhereRaw('LOWER(email) LIKE ?', [$like]);
            });
        }

        if ($status !== '') {
            $query->where('account_status', $status);
        }

        if (in_array($role, ['super_admin', 'platform_moderator'], true)) {
            $roleRow = Role::where('slug', $role)->first();
            if ($roleRow) {
                $ids = UserRole::where('role_id', $roleRow->id)->where('scope_type', 'platform')->pluck('user_id')->all();
                $query->whereIn('id', empty($ids) ? [0] : $ids);
            }
        }

        if ($sort === 'oldest') {
            $query->orderBy('created_at', 'asc');
        } elseif ($sort === 'name') {
            $query->orderBy('name', 'asc');
        } else {
            $query->orderBy('created_at', 'desc');
        }

        $paginator = $query->paginate($perPage);

        $items = collect($paginator->items())->map(function (User $u) {
            return array_merge($u->toSummaryArray(), [
                'email' => $u->email,
                'ban_reason' => $u->ban_reason,
                'posts_count' => (int) $u->posts_count,
                'friends_count' => (int) $u->friendships_count,
            ]);
        })->values();

        return response()->json([
            'users' => $items,
            'pagination' => [
                'current_page' => $paginator->currentPage(),
                'last_page' => $paginator->lastPage(),
                'total' => $paginator->total(),
            ],
        ]);
    }

    public function userActivity(Request $request, $userId)
    {
        $target = User::withCount(['posts', 'friendships'])->findOrFail($userId);

        $recentPosts = Post::where('user_id', $target->id)
            ->orderBy('created_at', 'desc')
            ->limit(15)
            ->get(['id', 'body', 'visibility', 'moderation_status', 'created_at']);

        $recentComments = Comment::where('user_id', $target->id)
            ->orderBy('created_at', 'desc')
            ->limit(15)
            ->get(['id', 'post_id', 'body', 'is_hidden', 'created_at']);

        $auditHistory = AuditLog::with('actor')
            ->where(function ($q) use ($target) {
                $q->where('actor_id', $target->id)
                    ->orWhere(function ($sub) use ($target) {
                        $sub->where('target_type', 'user')->where('target_id', $target->id);
                    });
            })
            ->orderBy('created_at', 'desc')
            ->limit(25)
            ->get()
            ->map(function (AuditLog $a) {
                return self::serializeAudit($a);
            })->values();

        return response()->json([
            'user' => array_merge($target->toSummaryArray(), ['email' => $target->email, 'ban_reason' => $target->ban_reason]),
            'recent_posts' => $recentPosts,
            'recent_comments' => $recentComments,
            'audit_history' => $auditHistory,
        ]);
    }

    public function userAction(Request $request, $userId)
    {
        $actor = $request->user();
        $target = User::findOrFail($userId);

        $validated = $request->validate([
            'action' => 'required|in:activate,disable,suspend,ban,reset_status,set_role,update_info,delete',
            'reason' => 'nullable|string|max:500',
            'days' => 'nullable|integer|min:1|max:365',
            'role' => 'nullable|in:regular_user,platform_moderator,super_admin',
            'name' => 'nullable|string|max:120',
            'bio' => 'nullable|string|max:500',
        ]);

        $action = $validated['action'];

        if (((int) $target->id === (int) $actor->id || RbacService::isFirstCreatedUser((int) $target->id))
            && in_array($action, ['disable', 'suspend', 'ban', 'delete'], true)) {
            return response()->json(['message' => 'Cannot disable, ban, or delete the founder Super Admin account.'], 422);
        }

        if ($action === 'delete') {
            $oldSnapshot = ['name' => $target->name, 'email' => $target->email];
            $target->delete();
            AuditService::log($actor->id, 'admin.user_deleted', 'user', (int) $userId, 'platform', $oldSnapshot, null, $validated['reason'] ?? null, $request);
            return response()->json(['deleted' => true]);
        }

        if ($action === 'set_role') {
            $newRole = $validated['role'] ?? 'regular_user';
            if ($newRole === 'super_admin' && !RbacService::isFirstCreatedUser((int) $target->id)) {
                return response()->json(['message' => 'Super Admin role is exclusively reserved for the first created account.'], 422);
            }
            if (RbacService::isFirstCreatedUser((int) $target->id) && $newRole !== 'super_admin') {
                return response()->json(['message' => 'Cannot remove Super Admin from the first created account.'], 422);
            }
            $oldRoles = $target->platformRoles();
            RbacService::setPlatformRole($target, $newRole, $actor->id);
            AuditService::log($actor->id, 'admin.user_role_changed', 'user', $target->id, 'platform', ['roles' => $oldRoles], ['role' => $newRole], $validated['reason'] ?? null, $request);
        } elseif ($action === 'update_info') {
            $old = ['name' => $target->name, 'bio' => $target->bio];
            if (!empty($validated['name'])) {
                $target->name = trim($validated['name']);
            }
            if ($request->exists('bio')) {
                $target->bio = $validated['bio'];
            }
            $target->save();
            AuditService::log($actor->id, 'admin.user_info_updated', 'user', $target->id, 'platform', $old, ['name' => $target->name, 'bio' => $target->bio], $validated['reason'] ?? null, $request);
        } else {
            $oldStatus = $target->account_status;
            if (in_array($action, ['activate', 'reset_status'], true)) {
                $target->account_status = 'active';
                $target->suspended_until = null;
                $target->ban_reason = null;
            } elseif ($action === 'disable') {
                $target->account_status = 'disabled';
                $target->ban_reason = $validated['reason'] ?? 'Account disabled by administrator.';
            } elseif ($action === 'suspend') {
                $days = (int) ($validated['days'] ?? 7);
                $target->account_status = 'suspended';
                $target->suspended_until = now()->addDays($days);
                $target->ban_reason = $validated['reason'] ?? "Suspended for {$days} days.";
            } elseif ($action === 'ban') {
                $target->account_status = 'banned';
                $target->ban_reason = $validated['reason'] ?? 'Permanently banned for policy violation.';
            }
            $target->save();

            AuditService::log($actor->id, 'admin.user_' . $action, 'user', $target->id, 'platform', ['status' => $oldStatus], ['status' => $target->account_status], $validated['reason'] ?? null, $request);
            AuditService::recordModeration($actor->id, 'user', $target->id, $action, 'platform', null, $validated['reason'] ?? null);
        }

        return response()->json([
            'user' => array_merge($target->fresh()->toSummaryArray(), ['email' => $target->email, 'ban_reason' => $target->ban_reason]),
        ]);
    }

    public function content(Request $request)
    {
        $type = (string) $request->query('type', 'posts'); // posts, comments, media
        $status = (string) $request->query('status', '');
        $q = trim((string) $request->query('q', ''));
        $perPage = min(50, max(10, (int) $request->query('per_page', 20)));

        if ($type === 'comments') {
            $cQuery = Comment::with(['user', 'post']);
            if ($q !== '') {
                $cQuery->whereRaw('LOWER(body) LIKE ?', ['%' . mb_strtolower($q) . '%']);
            }
            if ($status === 'hidden') {
                $cQuery->where('is_hidden', true);
            } elseif ($status === 'visible') {
                $cQuery->where('is_hidden', false);
            }
            $paginator = $cQuery->orderBy('created_at', 'desc')->paginate($perPage);
            $items = collect($paginator->items())->map(function (Comment $c) {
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
                'items' => $items,
                'pagination' => [
                    'current_page' => $paginator->currentPage(),
                    'last_page' => $paginator->lastPage(),
                    'total' => $paginator->total(),
                ],
            ]);
        }

        $pQuery = Post::with(['user', 'page', 'group'])->withCount(['likes', 'comments']);
        if ($type === 'media') {
            $pQuery->where(function ($sub) {
                $sub->whereNotNull('media_image')->orWhereNotNull('image')->orWhereNotNull('media_video');
            });
        }
        if ($status !== '') {
            $pQuery->where('moderation_status', $status);
        }
        if ($q !== '') {
            $pQuery->whereRaw('LOWER(body) LIKE ?', ['%' . mb_strtolower($q) . '%']);
        }

        $paginator = $pQuery->orderBy('created_at', 'desc')->paginate($perPage);
        $items = collect($paginator->items())->map(function (Post $p) {
            return [
                'id' => (int) $p->id,
                'body' => $p->body,
                'image' => $p->resolvedImage(),
                'video' => $p->media_video,
                'visibility' => $p->visibility ?: 'public',
                'moderation_status' => $p->moderation_status ?: 'approved',
                'author' => $p->user ? $p->user->toSummaryArray() : null,
                'page' => $p->page ? ['id' => (int) $p->page->id, 'name' => $p->page->name] : null,
                'group' => $p->group ? ['id' => (int) $p->group->id, 'name' => $p->group->name] : null,
                'likes_count' => (int) $p->likes_count,
                'comments_count' => (int) $p->comments_count,
                'created_at' => $p->created_at ? $p->created_at->toIso8601String() : null,
            ];
        })->values();

        $recentActions = ModerationAction::with('actor')
            ->orderBy('created_at', 'desc')
            ->limit(20)
            ->get()
            ->map(function (ModerationAction $ma) {
                return [
                    'id' => (int) $ma->id,
                    'actor' => $ma->actor ? $ma->actor->name : null,
                    'target_type' => $ma->target_type,
                    'target_id' => (int) $ma->target_id,
                    'action_type' => $ma->action_type,
                    'scope' => $ma->scope,
                    'reason' => $ma->reason,
                    'notes' => $ma->notes,
                    'created_at' => $ma->created_at ? $ma->created_at->toIso8601String() : null,
                ];
            })->values();

        return response()->json([
            'items' => $items,
            'moderation_log' => $recentActions,
            'pagination' => [
                'current_page' => $paginator->currentPage(),
                'last_page' => $paginator->lastPage(),
                'total' => $paginator->total(),
            ],
        ]);
    }

    public function contentAction(Request $request)
    {
        $actor = $request->user();

        $validated = $request->validate([
            'target_type' => 'required|in:post,comment',
            'target_id' => 'required|integer|min:1',
            'action' => 'required|in:approve,hide,suspend,unhide,delete',
            'reason' => 'nullable|string|max:500',
        ]);

        $targetId = (int) $validated['target_id'];
        $action = $validated['action'];

        if ($validated['target_type'] === 'post') {
            $post = Post::findOrFail($targetId);
            if ($action === 'delete') {
                $post->delete();
            } else {
                $post->moderation_status = in_array($action, ['approve', 'unhide'], true)
                    ? 'approved'
                    : ($action === 'suspend' ? 'suspended' : 'hidden');
                $post->save();
            }
        } else {
            $comment = Comment::findOrFail($targetId);
            if ($action === 'delete') {
                $comment->delete();
            } else {
                $comment->is_hidden = in_array($action, ['hide', 'suspend'], true);
                $comment->save();
            }
        }

        AuditService::recordModeration($actor->id, $validated['target_type'], $targetId, $action, 'platform', null, $validated['reason'] ?? null);
        AuditService::log($actor->id, 'admin.content_' . $action, $validated['target_type'], $targetId, 'platform', null, null, $validated['reason'] ?? null, $request);

        return response()->json(['ok' => true]);
    }

    public function pages(Request $request)
    {
        $q = trim((string) $request->query('q', ''));
        $status = (string) $request->query('status', '');

        $query = Page::with(['owner', 'admins.user'])->withCount(['followers', 'posts']);
        if ($q !== '') {
            $query->whereRaw('LOWER(name) LIKE ?', ['%' . mb_strtolower($q) . '%']);
        }
        if ($status !== '') {
            $query->where('status', $status);
        }

        $pages = $query->orderBy('created_at', 'desc')->limit(100)->get()->map(function (Page $p) {
            return [
                'id' => (int) $p->id,
                'name' => $p->name,
                'slug' => $p->slug,
                'category' => $p->category,
                'status' => $p->status ?: 'active',
                'avatar' => $p->avatar,
                'owner' => $p->owner ? $p->owner->toSummaryArray() : null,
                'followers_count' => (int) $p->followers_count,
                'posts_count' => (int) $p->posts_count,
                'reports_count' => Report::where('page_id', $p->id)->whereIn('status', ['new', 'in_review'])->count(),
                'admins' => $p->admins->map(function (PageAdmin $pa) {
                    return [
                        'id' => (int) $pa->id,
                        'role' => $pa->role,
                        'user' => $pa->user ? $pa->user->toSummaryArray() : null,
                    ];
                })->values(),
                'created_at' => $p->created_at ? $p->created_at->toIso8601String() : null,
            ];
        })->values();

        return response()->json(['pages' => $pages]);
    }

    public function pageAction(Request $request, $pageId)
    {
        $actor = $request->user();
        $page = Page::findOrFail($pageId);

        $validated = $request->validate([
            'action' => 'required|in:activate,disable,delete,assign_admin,remove_admin',
            'user_identifier' => 'nullable|string|max:190',
            'role' => 'nullable|in:admin,editor,moderator',
            'reason' => 'nullable|string|max:500',
        ]);

        if ($validated['action'] === 'delete') {
            $name = $page->name;
            $page->delete();
            AuditService::log($actor->id, 'admin.page_deleted', 'page', (int) $pageId, 'platform', ['name' => $name], null, $validated['reason'] ?? null, $request);
            return response()->json(['deleted' => true]);
        }

        if ($validated['action'] === 'activate' || $validated['action'] === 'disable') {
            $old = $page->status;
            $page->status = $validated['action'] === 'activate' ? 'active' : 'disabled';
            $page->save();
            AuditService::log($actor->id, 'admin.page_' . $validated['action'], 'page', $page->id, 'platform', ['status' => $old], ['status' => $page->status], $validated['reason'] ?? null, $request);
            return response()->json(['status' => $page->status]);
        }

        $ident = trim((string) ($validated['user_identifier'] ?? ''));
        $targetUser = is_numeric($ident)
            ? User::find((int) $ident)
            : User::whereRaw('LOWER(email) = ?', [mb_strtolower($ident)])->orWhereRaw('LOWER(name) = ?', [mb_strtolower($ident)])->first();

        if (!$targetUser) {
            return response()->json(['message' => 'User not found.'], 404);
        }

        if ($validated['action'] === 'assign_admin') {
            PageAdmin::updateOrCreate(
                ['page_id' => $page->id, 'user_id' => $targetUser->id],
                ['role' => $validated['role'] ?? 'admin', 'assigned_by' => $actor->id]
            );
            AuditService::log($actor->id, 'admin.page_admin_assigned', 'page', $page->id, 'platform', null, ['user_id' => $targetUser->id, 'role' => $validated['role'] ?? 'admin'], null, $request);
        } else {
            PageAdmin::where('page_id', $page->id)->where('user_id', $targetUser->id)->where('role', '!=', 'owner')->delete();
            AuditService::log($actor->id, 'admin.page_admin_removed', 'page', $page->id, 'platform', ['user_id' => $targetUser->id], null, null, $request);
        }

        return response()->json(['ok' => true]);
    }

    public function groups(Request $request)
    {
        $q = trim((string) $request->query('q', ''));
        $status = (string) $request->query('status', '');
        $privacy = (string) $request->query('privacy', '');

        $query = Group::with('owner')->withCount([
            'members as approved_members_count' => function ($sub) {
                $sub->where('status', 'approved');
            },
            'posts',
        ]);

        if ($q !== '') {
            $query->whereRaw('LOWER(name) LIKE ?', ['%' . mb_strtolower($q) . '%']);
        }
        if ($status !== '') {
            $query->where('status', $status);
        }
        if ($privacy !== '') {
            $query->where('privacy', $privacy);
        }

        $groups = $query->orderBy('created_at', 'desc')->limit(100)->get()->map(function (Group $g) {
            return [
                'id' => (int) $g->id,
                'name' => $g->name,
                'slug' => $g->slug,
                'privacy' => $g->privacy ?: 'public',
                'status' => $g->status ?: 'active',
                'avatar' => $g->avatar,
                'owner' => $g->owner ? $g->owner->toSummaryArray() : null,
                'members_count' => (int) $g->approved_members_count,
                'posts_count' => (int) $g->posts_count,
                'reports_count' => Report::where('group_id', $g->id)->whereIn('status', ['new', 'in_review'])->count(),
                'created_at' => $g->created_at ? $g->created_at->toIso8601String() : null,
            ];
        })->values();

        return response()->json(['groups' => $groups]);
    }

    public function groupAction(Request $request, $groupId)
    {
        $actor = $request->user();
        $group = Group::findOrFail($groupId);

        $validated = $request->validate([
            'action' => 'required|in:activate,disable,delete,transfer_owner',
            'user_identifier' => 'nullable|string|max:190',
            'reason' => 'nullable|string|max:500',
        ]);

        if ($validated['action'] === 'delete') {
            $name = $group->name;
            $group->delete();
            AuditService::log($actor->id, 'admin.group_deleted', 'group', (int) $groupId, 'platform', ['name' => $name], null, $validated['reason'] ?? null, $request);
            return response()->json(['deleted' => true]);
        }

        if ($validated['action'] === 'activate' || $validated['action'] === 'disable') {
            $old = $group->status;
            $group->status = $validated['action'] === 'activate' ? 'active' : 'disabled';
            $group->save();
            AuditService::log($actor->id, 'admin.group_' . $validated['action'], 'group', $group->id, 'platform', ['status' => $old], ['status' => $group->status], $validated['reason'] ?? null, $request);
            return response()->json(['status' => $group->status]);
        }

        $ident = trim((string) ($validated['user_identifier'] ?? ''));
        $newOwner = is_numeric($ident)
            ? User::find((int) $ident)
            : User::whereRaw('LOWER(email) = ?', [mb_strtolower($ident)])->orWhereRaw('LOWER(name) = ?', [mb_strtolower($ident)])->first();

        if (!$newOwner) {
            return response()->json(['message' => 'Target owner user not found.'], 404);
        }

        $oldOwner = $group->owner_id;
        GroupMember::updateOrCreate(['group_id' => $group->id, 'user_id' => $newOwner->id], ['role' => 'owner', 'status' => 'approved']);
        GroupAdmin::updateOrCreate(['group_id' => $group->id, 'user_id' => $newOwner->id], ['role' => 'owner', 'assigned_by' => $actor->id]);
        $group->owner_id = $newOwner->id;
        $group->save();

        AuditService::log($actor->id, 'admin.group_owner_changed', 'group', $group->id, 'platform', ['owner_id' => $oldOwner], ['owner_id' => $newOwner->id], $validated['reason'] ?? null, $request);
        return response()->json(['owner_id' => $newOwner->id]);
    }

    public function reports(Request $request)
    {
        $status = (string) $request->query('status', '');
        $targetType = (string) $request->query('target_type', '');
        $perPage = min(50, max(10, (int) $request->query('per_page', 20)));

        $query = Report::with(['reporter', 'reviewer']);
        if ($status !== '') {
            $query->where('status', $status);
        }
        if ($targetType !== '') {
            $query->where('target_type', $targetType);
        }

        $paginator = $query->orderBy('created_at', 'desc')->paginate($perPage);
        $items = collect($paginator->items())->map(function (Report $r) {
            return ReportApiController::serializeReport($r, true);
        })->values();

        return response()->json([
            'reports' => $items,
            'pagination' => [
                'current_page' => $paginator->currentPage(),
                'last_page' => $paginator->lastPage(),
                'total' => $paginator->total(),
            ],
        ]);
    }

    public function resolveReport(Request $request, $reportId)
    {
        $actor = $request->user();
        $report = Report::findOrFail($reportId);

        if (!$request->exists('status') && $request->exists('action')) {
            $act = (string) $request->input('action');
            if ($act === 'dismiss') {
                $request->merge(['status' => 'rejected', 'target_action' => 'none']);
            } else {
                $request->merge(['status' => 'resolved', 'target_action' => $act]);
            }
        }

        $validated = $request->validate([
            'status' => 'required|in:new,in_review,resolved,rejected',
            'admin_notes' => 'nullable|string|max:2000',
            'resolution' => 'nullable|string|max:1000',
            'target_action' => 'nullable|in:none,hide_target,delete_target,ban_user,disable_target',
        ]);

        $report->status = $validated['status'];
        if ($request->exists('admin_notes')) {
            $report->admin_notes = $validated['admin_notes'];
        }
        if ($request->exists('resolution')) {
            $report->resolution = $validated['resolution'];
        }
        $report->reviewed_by = $actor->id;
        $report->reviewed_at = now();
        $report->save();

        $tAction = $validated['target_action'] ?? 'none';
        if ($tAction !== 'none') {
            $this->applyReportTargetAction($actor->id, $report, $tAction);
        }

        AuditService::log($actor->id, 'admin.report_updated', 'report', $report->id, 'platform', null, [
            'status' => $report->status,
            'target_action' => $tAction,
        ], $report->resolution, $request);

        $report->load(['reporter', 'reviewer']);
        return response()->json(['report' => ReportApiController::serializeReport($report, true)]);
    }

    private function applyReportTargetAction(int $actorId, Report $report, string $tAction): void
    {
        $type = $report->target_type;
        $id = (int) $report->target_id;

        if ($type === 'post') {
            $post = Post::find($id);
            if ($post) {
                if ($tAction === 'delete_target') {
                    $post->delete();
                } elseif ($tAction === 'hide_target') {
                    $post->moderation_status = 'hidden';
                    $post->save();
                }
            }
        } elseif ($type === 'comment') {
            $comment = Comment::find($id);
            if ($comment) {
                if ($tAction === 'delete_target') {
                    $comment->delete();
                } elseif ($tAction === 'hide_target') {
                    $comment->is_hidden = true;
                    $comment->save();
                }
            }
        } elseif ($type === 'user' && $tAction === 'ban_user' && $id !== $actorId) {
            $u = User::find($id);
            if ($u && !$u->isSuperAdmin()) {
                $u->account_status = 'banned';
                $u->ban_reason = $report->resolution ?: 'Banned following report #' . $report->id;
                $u->save();
            }
        } elseif ($type === 'page' && $tAction === 'disable_target') {
            Page::where('id', $id)->update(['status' => 'disabled']);
        } elseif ($type === 'group' && $tAction === 'disable_target') {
            Group::where('id', $id)->update(['status' => 'disabled']);
        }

        AuditService::recordModeration($actorId, $type, $id, $tAction, 'platform', (int) $report->id, $report->reason, $report->admin_notes);
    }

    public function settings(Request $request)
    {
        RbacService::ensureBootstrapped();

        $roles = Role::with('permissions')->orderBy('id')->get()->map(function (Role $r) {
            return [
                'id' => (int) $r->id,
                'slug' => $r->slug,
                'name' => $r->name,
                'scope' => $r->scope,
                'description' => $r->description,
                'permissions' => $r->permissions->pluck('slug')->values(),
            ];
        })->values();

        $permissions = Permission::orderBy('scope')->orderBy('slug')->get(['id', 'slug', 'name', 'scope']);

        $auditLogs = AuditLog::with('actor')
            ->orderBy('created_at', 'desc')
            ->limit(60)
            ->get()
            ->map(function (AuditLog $log) {
                return self::serializeAudit($log);
            })->values();

        return response()->json([
            'settings' => PlatformSettingService::all(),
            'roles' => $roles,
            'permissions' => $permissions,
            'audit_logs' => $auditLogs,
        ]);
    }

    public function updateUserStatus(Request $request, $userId)
    {
        $status = (string) $request->input('status', $request->input('account_status', 'active'));
        $map = [
            'active' => 'activate',
            'suspended' => 'suspend',
            'banned' => 'ban',
            'disabled' => 'disable',
        ];
        $request->merge(['action' => $map[$status] ?? 'activate']);
        return $this->userAction($request, $userId);
    }

    public function updateSettings(Request $request)
    {
        $actor = $request->user();
        $oldSettings = PlatformSettingService::all();

        $allowedKeys = [
            'site_name',
            'site_description',
            'registration_enabled',
            'default_post_visibility',
            'allow_friend_requests_global',
            'notifications_enabled',
            'max_post_length',
            'block_banned_words',
            'banned_words',
            'ai_moderation_enabled',
            'ai_moderation_action',
            'ai_strictness',
            'ai_openrouter_model',
        ];

        $payload = [];
        foreach ($allowedKeys as $key) {
            if ($request->exists($key)) {
                $payload[$key] = $request->input($key);
            }
        }
        if ($request->exists('ai_selected_model') && !isset($payload['ai_openrouter_model'])) {
            $payload['ai_openrouter_model'] = $request->input('ai_selected_model');
        }

        $updated = PlatformSettingService::updateMany($payload, $actor->id);

        AuditService::log($actor->id, 'admin.settings_updated', 'platform_settings', null, 'platform', $oldSettings, $updated, null, $request);

        return response()->json(['settings' => $updated]);
    }

    public function lockSuperAdminForever(Request $request)
    {
        $actor = $request->user();

        if (!RbacService::isOpenSuperAdminUnlocked()) {
            return response()->json([
                'locked' => true,
                'already_locked' => true,
                'message' => 'Open Super Admin mode is already permanently locked.',
            ]);
        }

        RbacService::lockSuperAdminForever($actor);

        AuditService::log(
            $actor->id,
            'admin.open_super_admin_locked_forever',
            'user',
            $actor->id,
            'platform',
            ['open_super_admin_locked_forever' => false],
            ['open_super_admin_locked_forever' => true, 'sole_super_admin_user_id' => $actor->id],
            'Owner permanently locked Super Admin auto-grant forever.',
            $request
        );

        return response()->json([
            'locked' => true,
            'open_super_admin_unlocked' => false,
        ]);
    }

    public static function serializeAudit(AuditLog $log): array
    {
        return [
            'id' => (int) $log->id,
            'actor' => $log->actor ? ['id' => (int) $log->actor->id, 'name' => $log->actor->name] : null,
            'action' => $log->action,
            'target_type' => $log->target_type,
            'target_id' => $log->target_id ? (int) $log->target_id : null,
            'scope' => $log->scope,
            'old_values' => $log->old_values,
            'new_values' => $log->new_values,
            'reason' => $log->reason,
            'ip_address' => $log->ip_address,
            'created_at' => $log->created_at ? $log->created_at->toIso8601String() : null,
        ];
    }
}
