<?php

namespace App\Http\Controllers\Api;

use App\Comment;
use App\Group;
use App\GroupAdmin;
use App\GroupBan;
use App\GroupMember;
use App\Http\Controllers\Controller;
use App\Post;
use App\Report;
use App\Services\AuditService;
use App\Services\NotificationService;
use App\Services\RbacService;
use App\Services\SocialSerializer;
use App\User;
use Illuminate\Http\Request;

class GroupManageApiController extends Controller
{
    private function loadAuthorizedGroup(Request $request, $groupId, string $capability = 'view'): Group
    {
        $group = Group::with('owner')->withCount([
            'members as approved_members_count' => function ($q) {
                $q->where('status', 'approved');
            },
        ])->findOrFail($groupId);

        if (!RbacService::canManageGroup($request->user(), $group, $capability)) {
            abort(403, 'Forbidden: insufficient Group management permissions.');
        }

        return $group;
    }

    public function overview(Request $request, $groupId)
    {
        $viewer = $request->user();
        $group = $this->loadAuthorizedGroup($request, $groupId, 'view');

        $postIds = Post::where('group_id', $group->id)->pluck('id')->all();
        $approvedPostsCount = Post::where('group_id', $group->id)->where('moderation_status', 'approved')->count();
        $pendingPostsCount = Post::where('group_id', $group->id)->where('moderation_status', 'pending')->count();
        $commentsCount = empty($postIds) ? 0 : Comment::whereIn('post_id', $postIds)->count();
        $pendingRequestsCount = GroupMember::where('group_id', $group->id)->where('status', 'pending')->count();
        $openReportsCount = Report::where('group_id', $group->id)->whereIn('status', ['new', 'in_review'])->count();

        $daily = [];
        for ($i = 6; $i >= 0; $i--) {
            $dayStart = now()->subDays($i)->startOfDay();
            $dayEnd = now()->subDays($i)->endOfDay();
            $daily[] = [
                'date' => $dayStart->format('Y-m-d'),
                'members' => GroupMember::where('group_id', $group->id)->where('status', 'approved')->whereBetween('created_at', [$dayStart, $dayEnd])->count(),
                'posts' => Post::where('group_id', $group->id)->whereBetween('created_at', [$dayStart, $dayEnd])->count(),
            ];
        }

        return response()->json([
            'group' => SocialSerializer::group($group, $viewer),
            'stats' => [
                'members' => (int) $group->approved_members_count,
                'posts' => $approvedPostsCount,
                'pending_posts' => $pendingPostsCount,
                'comments' => $commentsCount,
                'join_requests' => $pendingRequestsCount,
                'open_reports' => $openReportsCount,
            ],
            'daily_activity' => $daily,
        ]);
    }

    public function members(Request $request, $groupId)
    {
        $viewer = $request->user();
        $group = $this->loadAuthorizedGroup($request, $groupId, 'view');
        $q = trim((string) $request->query('q', ''));

        $membersQuery = GroupMember::with('user')
            ->where('group_id', $group->id)
            ->where('status', 'approved');

        if ($q !== '') {
            $like = '%' . mb_strtolower($q) . '%';
            $membersQuery->whereHas('user', function ($sub) use ($like) {
                $sub->whereRaw('LOWER(name) LIKE ?', [$like]);
            });
        }

        $members = $membersQuery->orderBy('created_at', 'asc')
            ->limit(150)
            ->get()
            ->map(function (GroupMember $m) {
                return [
                    'id' => (int) $m->id,
                    'role' => $m->role,
                    'user' => $m->user ? $m->user->toSummaryArray() : null,
                    'joined_at' => $m->created_at ? $m->created_at->toIso8601String() : null,
                ];
            })->values();

        $pendingRequests = GroupMember::with('user')
            ->where('group_id', $group->id)
            ->where('status', 'pending')
            ->orderBy('created_at', 'desc')
            ->get()
            ->map(function (GroupMember $m) {
                return [
                    'id' => (int) $m->id,
                    'user' => $m->user ? $m->user->toSummaryArray() : null,
                    'requested_at' => $m->created_at ? $m->created_at->toIso8601String() : null,
                ];
            })->values();

        $bans = GroupBan::with('user')
            ->where('group_id', $group->id)
            ->orderBy('created_at', 'desc')
            ->get()
            ->map(function (GroupBan $gb) {
                return [
                    'id' => (int) $gb->id,
                    'user' => $gb->user ? $gb->user->toSummaryArray() : null,
                    'reason' => $gb->reason,
                    'banned_at' => $gb->created_at ? $gb->created_at->toIso8601String() : null,
                ];
            })->values();

        return response()->json([
            'group' => SocialSerializer::group($group, $viewer),
            'members' => $members,
            'pending_requests' => $pendingRequests,
            'bans' => $bans,
        ]);
    }

    public function inviteMember(Request $request, $groupId)
    {
        $viewer = $request->user();
        $group = $this->loadAuthorizedGroup($request, $groupId, 'members');

        $validated = $request->validate([
            'user_identifier' => 'required|string|max:190',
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

        GroupBan::where('group_id', $group->id)->where('user_id', $target->id)->delete();

        GroupMember::updateOrCreate(
            ['group_id' => $group->id, 'user_id' => $target->id],
            ['role' => 'member', 'status' => 'approved']
        );

        NotificationService::notify(
            (int) $target->id,
            (int) $viewer->id,
            'group_join_approved',
            'group',
            (int) $group->id,
            ['group_id' => (int) $group->id, 'group_name' => $group->name]
        );

        return response()->json(['invited' => true]);
    }

    public function unbanMember(Request $request, $groupId, $userId)
    {
        $group = $this->loadAuthorizedGroup($request, $groupId, 'members');
        GroupBan::where('group_id', $group->id)->where('user_id', (int) $userId)->delete();
        return response()->json(['unbanned' => true]);
    }

    public function posts(Request $request, $groupId)
    {
        $viewer = $request->user();
        $group = $this->loadAuthorizedGroup($request, $groupId, 'posts');

        $pendingPosts = Post::with(['user', 'group'])
            ->withCount(['likes', 'comments', 'shares'])
            ->where('group_id', $group->id)
            ->where('moderation_status', 'pending')
            ->orderBy('created_at', 'desc')
            ->get()
            ->map(function (Post $p) use ($viewer) {
                return SocialSerializer::post($p, $viewer);
            })->values();

        $approvedPosts = Post::with(['user', 'group'])
            ->withCount(['likes', 'comments', 'shares'])
            ->where('group_id', $group->id)
            ->where('moderation_status', 'approved')
            ->orderBy('is_pinned', 'desc')
            ->orderBy('created_at', 'desc')
            ->limit(50)
            ->get()
            ->map(function (Post $p) use ($viewer) {
                return SocialSerializer::post($p, $viewer);
            })->values();

        $reports = Report::with(['reporter'])
            ->where('group_id', $group->id)
            ->orderBy('created_at', 'desc')
            ->limit(40)
            ->get()
            ->map(function (Report $r) {
                return ReportApiController::serializeReport($r);
            })->values();

        return response()->json([
            'group' => SocialSerializer::group($group, $viewer),
            'pending_posts' => $pendingPosts,
            'approved_posts' => $approvedPosts,
            'reports' => $reports,
        ]);
    }

    public function moderatePost(Request $request, $groupId, $postId)
    {
        $viewer = $request->user();
        $group = $this->loadAuthorizedGroup($request, $groupId, 'posts');

        $validated = $request->validate([
            'action' => 'required|in:approve,hide,delete,toggle_pin,toggle_lock_comments',
        ]);

        $post = Post::where('id', $postId)->where('group_id', $group->id)->firstOrFail();

        if ($validated['action'] === 'delete') {
            $post->delete();
            AuditService::recordModeration($viewer->id, 'post', (int) $postId, 'delete', 'group');
            return response()->json(['deleted' => true]);
        }

        if ($validated['action'] === 'approve') {
            $post->moderation_status = 'approved';
        } elseif ($validated['action'] === 'hide') {
            $post->moderation_status = 'hidden';
        } elseif ($validated['action'] === 'toggle_pin') {
            $post->is_pinned = !$post->is_pinned;
        } elseif ($validated['action'] === 'toggle_lock_comments') {
            $post->comments_locked = !$post->comments_locked;
        }

        $post->save();
        AuditService::recordModeration($viewer->id, 'post', (int) $post->id, $validated['action'], 'group');

        return response()->json([
            'moderation_status' => $post->moderation_status,
            'is_pinned' => (bool) $post->is_pinned,
            'comments_locked' => (bool) $post->comments_locked,
        ]);
    }

    public function resolveGroupReport(Request $request, $groupId, $reportId)
    {
        $viewer = $request->user();
        $group = $this->loadAuthorizedGroup($request, $groupId, 'posts');

        $validated = $request->validate([
            'status' => 'required|in:in_review,resolved,rejected',
            'notes' => 'nullable|string|max:1000',
        ]);

        $report = Report::where('id', $reportId)->where('group_id', $group->id)->firstOrFail();
        $report->status = $validated['status'];
        $report->admin_notes = $validated['notes'] ?? $report->admin_notes;
        $report->reviewed_by = $viewer->id;
        $report->reviewed_at = now();
        $report->save();

        return response()->json(['report' => ReportApiController::serializeReport($report)]);
    }

    public function transferOwnership(Request $request, $groupId)
    {
        $viewer = $request->user();
        $group = Group::findOrFail($groupId);

        if ((int) $group->owner_id !== (int) $viewer->id && !$viewer->isSuperAdmin()) {
            return response()->json(['message' => 'Only the Group Owner can transfer ownership.'], 403);
        }

        $validated = $request->validate([
            'new_owner_id' => 'required|integer|exists:users,id',
        ]);

        $newOwnerId = (int) $validated['new_owner_id'];
        $oldOwnerId = (int) $group->owner_id;

        GroupMember::updateOrCreate(
            ['group_id' => $group->id, 'user_id' => $newOwnerId],
            ['role' => 'owner', 'status' => 'approved']
        );
        GroupAdmin::updateOrCreate(
            ['group_id' => $group->id, 'user_id' => $newOwnerId],
            ['role' => 'owner', 'assigned_by' => $viewer->id]
        );

        if ($oldOwnerId !== $newOwnerId) {
            GroupMember::where('group_id', $group->id)->where('user_id', $oldOwnerId)->update(['role' => 'admin']);
            GroupAdmin::where('group_id', $group->id)->where('user_id', $oldOwnerId)->update(['role' => 'admin']);
        }

        $group->owner_id = $newOwnerId;
        $group->save();

        AuditService::log($viewer->id, 'group.ownership_transferred', 'group', $group->id, 'group', ['owner_id' => $oldOwnerId], ['owner_id' => $newOwnerId], null, $request);

        return response()->json(['owner_id' => $newOwnerId]);
    }
}
