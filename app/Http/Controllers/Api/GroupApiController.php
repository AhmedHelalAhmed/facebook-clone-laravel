<?php

namespace App\Http\Controllers\Api;

use App\Group;
use App\GroupAdmin;
use App\GroupBan;
use App\GroupJoinRequest;
use App\GroupMember;
use App\Http\Controllers\Controller;
use App\Post;
use App\PostLike;
use App\SavedPost;
use App\Services\MediaService;
use App\Services\NotificationService;
use App\Services\RbacService;
use App\Services\SocialSerializer;
use Illuminate\Http\Request;
use Illuminate\Support\Facades\DB;
use Illuminate\Support\Str;

class GroupApiController extends Controller
{
    private function uniqueSlug(string $name): string
    {
        $base = Str::slug($name);
        if ($base === '') {
            $base = 'group';
        }
        $slug = $base;
        $i = 1;
        while (Group::where('slug', $slug)->exists()) {
            $slug = $base . '-' . $i++;
        }
        return $slug;
    }

    public function index(Request $request)
    {
        $viewer = $request->user('api') ?: $request->user();
        $q = trim((string) $request->query('q', ''));
        $query = Group::with('owner')
            ->withCount([
                'members as approved_members_count' => function ($sub) {
                    $sub->where('status', 'approved');
                },
            ])
            ->where(function ($sub) use ($viewer) {
                $sub->whereRaw("COALESCE(status, 'active') = 'active'");
                if ($viewer) {
                    $sub->orWhere('owner_id', $viewer->id);
                }
            });

        if ($q !== '') {
            $needle = '%' . mb_strtolower($q) . '%';
            $query->where(function ($sub) use ($needle) {
                $sub->whereRaw('LOWER(name) LIKE ?', [$needle])
                    ->orWhereRaw("LOWER(COALESCE(description, '')) LIKE ?", [$needle]);
            });
        }

        $groups = $query->orderBy('created_at', 'desc')
            ->limit(60)
            ->get();

        $memberships = $viewer ? GroupMember::where('user_id', $viewer->id)
            ->get()
            ->keyBy('group_id') : collect([]);

        return response()->json([
            'groups' => $groups->map(function (Group $g) use ($viewer, $memberships) {
                return SocialSerializer::group($g, $viewer, $memberships->get($g->id));
            })->values(),
        ]);
    }

    public function store(Request $request)
    {
        $viewer = $request->user();
        $validated = $request->validate([
            'name' => 'required|string|max:140',
            'privacy' => 'required|in:public,private',
            'description' => 'nullable|string|max:2000',
        ]);

        $avatar = MediaService::resolveImageInput($request, 'avatar');
        $cover = MediaService::resolveImageInput($request, 'cover');

        $group = DB::transaction(function () use ($viewer, $validated, $avatar, $cover) {
            $created = Group::create([
                'owner_id' => $viewer->id,
                'name' => trim($validated['name']),
                'slug' => $this->uniqueSlug($validated['name']),
                'privacy' => $validated['privacy'],
                'status' => 'active',
                'require_post_approval' => false,
                'description' => $validated['description'] ?? null,
                'avatar' => $avatar,
                'cover' => $cover,
            ]);

            GroupMember::create([
                'group_id' => $created->id,
                'user_id' => $viewer->id,
                'role' => 'owner',
                'status' => 'approved',
            ]);

            GroupAdmin::create([
                'group_id' => $created->id,
                'user_id' => $viewer->id,
                'role' => 'owner',
                'assigned_by' => $viewer->id,
            ]);

            return $created;
        });

        $group->load('owner');

        return response()->json([
            'group' => SocialSerializer::group($group, $viewer),
        ], 201);
    }

    public function show(Request $request, $idOrSlug)
    {
        $viewer = $request->user('api') ?: $request->user();
        $query = Group::with('owner')->withCount([
            'members as approved_members_count' => function ($q) {
                $q->where('status', 'approved');
            },
        ]);

        $group = is_numeric($idOrSlug)
            ? $query->where('id', (int) $idOrSlug)->firstOrFail()
            : $query->where('slug', $idOrSlug)->firstOrFail();

        if (($group->status ?: 'active') !== 'active' && !RbacService::canManageGroup($viewer, $group, 'view')) {
            return response()->json(['message' => 'This Group is currently disabled.'], 403);
        }

        $membership = $viewer ? GroupMember::where('group_id', $group->id)
            ->where('user_id', $viewer->id)
            ->first() : null;

        $serializedGroup = SocialSerializer::group($group, $viewer, $membership);
        $canViewPosts = ($group->privacy === 'public') || ($serializedGroup['membership_status'] === 'approved') || ($viewer && $viewer->isPlatformModerator());

        $posts = collect([]);
        $likedPostIds = [];
        $savedPostIds = [];
        if ($canViewPosts) {
            $posts = Post::with(['user.userRoles.role', 'page', 'group', 'sharedPost.user.userRoles.role'])
                ->withCount(['likes', 'comments', 'shares'])
                ->where('group_id', $group->id)
                ->where('moderation_status', 'approved')
                ->orderBy('is_pinned', 'desc')
                ->orderBy('created_at', 'desc')
                ->orderBy('id', 'desc')
                ->limit(50)
                ->get();

            $postIds = $posts->pluck('id')->all();
            $likedPostIds = (!$viewer || empty($postIds)) ? [] : PostLike::where('user_id', $viewer->id)
                ->whereIn('post_id', $postIds)->pluck('post_id')->map('intval')->all();
            $savedPostIds = (!$viewer || empty($postIds)) ? [] : SavedPost::where('user_id', $viewer->id)
                ->whereIn('post_id', $postIds)->pluck('post_id')->map('intval')->all();
        }

        $members = GroupMember::with('user')
            ->where('group_id', $group->id)
            ->where('status', 'approved')
            ->orderBy('created_at', 'asc')
            ->get()
            ->map(function (GroupMember $m) {
                return [
                    'id' => (int) $m->id,
                    'role' => $m->role,
                    'user' => $m->user ? $m->user->toSummaryArray() : null,
                    'joined_at' => $m->created_at ? $m->created_at->toIso8601String() : null,
                ];
            })
            ->values();

        $pendingRequests = [];
        if ($serializedGroup['is_admin']) {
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
                })
                ->values();
        }

        return response()->json([
            'group' => $serializedGroup,
            'can_view_posts' => $canViewPosts,
            'posts' => $posts->map(function (Post $p) use ($viewer, $likedPostIds, $savedPostIds) {
                return SocialSerializer::post($p, $viewer, $likedPostIds, $savedPostIds);
            })->values(),
            'members' => $members,
            'pending_requests' => $pendingRequests,
        ]);
    }

    public function update(Request $request, $groupId)
    {
        $viewer = $request->user();
        $group = Group::findOrFail($groupId);

        if (!RbacService::canManageGroup($viewer, $group, 'settings')) {
            return response()->json(['message' => 'Forbidden'], 403);
        }

        $validated = $request->validate([
            'name' => 'sometimes|required|string|max:140',
            'privacy' => 'sometimes|required|in:public,private',
            'description' => 'nullable|string|max:2000',
            'require_post_approval' => 'nullable|boolean',
        ]);

        if (isset($validated['name'])) {
            $group->name = trim($validated['name']);
        }
        if (isset($validated['privacy'])) {
            $group->privacy = $validated['privacy'];
        }
        if ($request->exists('description')) {
            $group->description = $validated['description'];
        }
        if ($request->exists('require_post_approval')) {
            $group->require_post_approval = (bool) $request->input('require_post_approval');
        }

        $avatar = MediaService::resolveImageInput($request, 'avatar');
        if ($avatar !== null) {
            $group->avatar = $avatar;
        }
        $cover = MediaService::resolveImageInput($request, 'cover');
        if ($cover !== null) {
            $group->cover = $cover;
        }

        $group->save();
        $group->load('owner');

        return response()->json([
            'group' => SocialSerializer::group($group, $viewer),
        ]);
    }

    public function destroy(Request $request, $groupId)
    {
        $viewer = $request->user();
        $group = Group::findOrFail($groupId);

        if ((int) $group->owner_id !== (int) $viewer->id && !$viewer->isSuperAdmin()) {
            return response()->json(['message' => 'Only the group owner can delete this group.'], 403);
        }

        $group->delete();
        return response()->json(['deleted' => true]);
    }

    public function join(Request $request, $groupId)
    {
        $viewer = $request->user();
        $group = Group::findOrFail($groupId);

        if (GroupBan::where('group_id', $group->id)->where('user_id', $viewer->id)->exists()) {
            return response()->json(['message' => 'You are banned from joining this group.'], 403);
        }

        $existing = GroupMember::where('group_id', $group->id)
            ->where('user_id', $viewer->id)
            ->first();

        if ($existing) {
            return response()->json([
                'membership_status' => $existing->status,
                'members_count' => GroupMember::where('group_id', $group->id)->where('status', 'approved')->count(),
            ]);
        }

        $status = $group->privacy === 'private' ? 'pending' : 'approved';

        GroupMember::create([
            'group_id' => $group->id,
            'user_id' => $viewer->id,
            'role' => 'member',
            'status' => $status,
        ]);

        if ($status === 'pending') {
            GroupJoinRequest::updateOrCreate(
                ['group_id' => $group->id, 'user_id' => $viewer->id],
                ['status' => 'pending']
            );
        }

        NotificationService::notify(
            (int) $group->owner_id,
            (int) $viewer->id,
            $status === 'pending' ? 'group_join_request' : 'group_member_joined',
            'group',
            (int) $group->id,
            ['group_id' => (int) $group->id, 'group_name' => $group->name]
        );

        return response()->json([
            'membership_status' => $status,
            'members_count' => GroupMember::where('group_id', $group->id)->where('status', 'approved')->count(),
        ], 201);
    }

    public function leave(Request $request, $groupId)
    {
        $viewer = $request->user();
        $group = Group::findOrFail($groupId);

        if ((int) $group->owner_id === (int) $viewer->id) {
            return response()->json(['message' => 'Group owner cannot leave; delete or transfer ownership instead.'], 422);
        }

        GroupMember::where('group_id', $group->id)->where('user_id', $viewer->id)->delete();
        GroupAdmin::where('group_id', $group->id)->where('user_id', $viewer->id)->delete();
        GroupJoinRequest::where('group_id', $group->id)->where('user_id', $viewer->id)->delete();

        return response()->json([
            'membership_status' => 'none',
            'members_count' => GroupMember::where('group_id', $group->id)->where('status', 'approved')->count(),
        ]);
    }

    public function respondMemberRequestAction(Request $request, $groupId, $memberUserId, $action)
    {
        $mapped = $action === 'accept' ? 'approve' : $action;
        $request->merge(['action' => $mapped]);
        return $this->respondMemberRequest($request, $groupId, $memberUserId);
    }

    public function respondMemberRequest(Request $request, $groupId, $memberUserId)
    {
        $viewer = $request->user();
        $group = Group::findOrFail($groupId);

        if (!RbacService::canManageGroup($viewer, $group, 'requests')) {
            return response()->json(['message' => 'Forbidden'], 403);
        }

        $validated = $request->validate([
            'action' => 'required|in:approve,reject',
        ]);

        $member = GroupMember::where('group_id', $group->id)
            ->where('status', 'pending')
            ->where(function ($q) use ($memberUserId) {
                $q->where('user_id', (int) $memberUserId)
                    ->orWhere('id', (int) $memberUserId);
            })
            ->firstOrFail();

        if ($validated['action'] === 'approve') {
            $member->status = 'approved';
            $member->save();

            GroupJoinRequest::where('group_id', $group->id)
                ->where('user_id', $member->user_id)
                ->update(['status' => 'approved', 'reviewed_by' => $viewer->id]);

            NotificationService::notify(
                (int) $member->user_id,
                (int) $viewer->id,
                'group_join_approved',
                'group',
                (int) $group->id,
                ['group_id' => (int) $group->id, 'group_name' => $group->name]
            );

            return response()->json(['status' => 'approved']);
        }

        GroupJoinRequest::where('group_id', $group->id)
            ->where('user_id', $member->user_id)
            ->update(['status' => 'rejected', 'reviewed_by' => $viewer->id]);
        $member->delete();
        return response()->json(['status' => 'rejected']);
    }

    public function manageMember(Request $request, $groupId, $memberUserId)
    {
        $viewer = $request->user();
        $group = Group::findOrFail($groupId);

        if (!RbacService::canManageGroup($viewer, $group, 'members')) {
            return response()->json(['message' => 'Forbidden'], 403);
        }

        $targetId = (int) $memberUserId;
        if ($targetId === (int) $group->owner_id) {
            return response()->json(['message' => 'Cannot modify group owner.'], 422);
        }

        $validated = $request->validate([
            'action' => 'required|in:make_admin,make_moderator,make_member,remove,ban',
        ]);

        $member = GroupMember::where('group_id', $group->id)
            ->where('user_id', $targetId)
            ->first();

        if ($validated['action'] === 'remove') {
            if ($member) {
                $member->delete();
            }
            GroupAdmin::where('group_id', $group->id)->where('user_id', $targetId)->delete();
            return response()->json(['removed' => true]);
        }

        if ($validated['action'] === 'ban') {
            if ($member) {
                $member->delete();
            }
            GroupAdmin::where('group_id', $group->id)->where('user_id', $targetId)->delete();
            GroupBan::updateOrCreate(
                ['group_id' => $group->id, 'user_id' => $targetId],
                ['banned_by' => $viewer->id, 'reason' => $request->input('reason')]
            );
            return response()->json(['banned' => true]);
        }

        if (!RbacService::canManageGroup($viewer, $group, 'roles')) {
            return response()->json(['message' => 'Forbidden'], 403);
        }

        $newRole = $validated['action'] === 'make_admin'
            ? 'admin'
            : ($validated['action'] === 'make_moderator' ? 'moderator' : 'member');

        if ($member) {
            $member->role = $newRole;
            $member->save();
        }

        if (in_array($newRole, ['admin', 'moderator'], true)) {
            GroupAdmin::updateOrCreate(
                ['group_id' => $group->id, 'user_id' => $targetId],
                ['role' => $newRole, 'assigned_by' => $viewer->id]
            );
        } else {
            GroupAdmin::where('group_id', $group->id)->where('user_id', $targetId)->delete();
        }

        return response()->json(['role' => $newRole]);
    }
}
