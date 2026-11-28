<?php

namespace App\Http\Controllers\Api;

use App\Group;
use App\GroupMember;
use App\Http\Controllers\Controller;
use App\Post;
use App\PostLike;
use App\Services\MediaService;
use App\Services\NotificationService;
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

    private function isGroupAdmin(Group $group, int $userId): bool
    {
        if ((int) $group->owner_id === $userId) {
            return true;
        }
        return GroupMember::where('group_id', $group->id)
            ->where('user_id', $userId)
            ->where('status', 'approved')
            ->whereIn('role', ['owner', 'admin'])
            ->exists();
    }

    public function index(Request $request)
    {
        $viewer = $request->user();

        $groups = Group::with('owner')
            ->withCount([
                'members as approved_members_count' => function ($q) {
                    $q->where('status', 'approved');
                },
            ])
            ->orderBy('created_at', 'desc')
            ->limit(60)
            ->get();

        $memberships = GroupMember::where('user_id', $viewer->id)
            ->get()
            ->keyBy('group_id');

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

            return $created;
        });

        $group->load('owner');

        return response()->json([
            'group' => SocialSerializer::group($group, $viewer),
        ], 201);
    }

    public function show(Request $request, $idOrSlug)
    {
        $viewer = $request->user();
        $query = Group::with('owner')->withCount([
            'members as approved_members_count' => function ($q) {
                $q->where('status', 'approved');
            },
        ]);

        $group = is_numeric($idOrSlug)
            ? $query->where('id', (int) $idOrSlug)->firstOrFail()
            : $query->where('slug', $idOrSlug)->firstOrFail();

        $membership = GroupMember::where('group_id', $group->id)
            ->where('user_id', $viewer->id)
            ->first();

        $serializedGroup = SocialSerializer::group($group, $viewer, $membership);
        $canViewPosts = ($group->privacy === 'public') || ($serializedGroup['membership_status'] === 'approved');

        $posts = collect([]);
        $likedPostIds = [];
        if ($canViewPosts) {
            $posts = Post::with(['user', 'page', 'group', 'sharedPost.user'])
                ->withCount(['likes', 'comments', 'shares'])
                ->where('group_id', $group->id)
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
            'posts' => $posts->map(function (Post $p) use ($viewer, $likedPostIds) {
                return SocialSerializer::post($p, $viewer, $likedPostIds);
            })->values(),
            'members' => $members,
            'pending_requests' => $pendingRequests,
        ]);
    }

    public function update(Request $request, $groupId)
    {
        $viewer = $request->user();
        $group = Group::findOrFail($groupId);

        if (!$this->isGroupAdmin($group, (int) $viewer->id)) {
            return response()->json(['message' => 'Forbidden'], 403);
        }

        $validated = $request->validate([
            'name' => 'sometimes|required|string|max:140',
            'privacy' => 'sometimes|required|in:public,private',
            'description' => 'nullable|string|max:2000',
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

        if ((int) $group->owner_id !== (int) $viewer->id) {
            return response()->json(['message' => 'Only the group owner can delete this group.'], 403);
        }

        $group->delete();
        return response()->json(['deleted' => true]);
    }

    public function join(Request $request, $groupId)
    {
        $viewer = $request->user();
        $group = Group::findOrFail($groupId);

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
            return response()->json(['message' => 'Group owner cannot leave; delete the group instead.'], 422);
        }

        GroupMember::where('group_id', $group->id)
            ->where('user_id', $viewer->id)
            ->delete();

        return response()->json([
            'membership_status' => 'none',
            'members_count' => GroupMember::where('group_id', $group->id)->where('status', 'approved')->count(),
        ]);
    }

    public function respondMemberRequest(Request $request, $groupId, $memberUserId)
    {
        $viewer = $request->user();
        $group = Group::findOrFail($groupId);

        if (!$this->isGroupAdmin($group, (int) $viewer->id)) {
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

        $member->delete();
        return response()->json(['status' => 'rejected']);
    }

    public function manageMember(Request $request, $groupId, $memberUserId)
    {
        $viewer = $request->user();
        $group = Group::findOrFail($groupId);

        if (!$this->isGroupAdmin($group, (int) $viewer->id)) {
            return response()->json(['message' => 'Forbidden'], 403);
        }

        $targetId = (int) $memberUserId;
        if ($targetId === (int) $group->owner_id) {
            return response()->json(['message' => 'Cannot modify group owner.'], 422);
        }

        $validated = $request->validate([
            'action' => 'required|in:make_admin,make_member,remove',
        ]);

        $member = GroupMember::where('group_id', $group->id)
            ->where('user_id', $targetId)
            ->firstOrFail();

        if ($validated['action'] === 'remove') {
            $member->delete();
            return response()->json(['removed' => true]);
        }

        if ((int) $group->owner_id !== (int) $viewer->id) {
            return response()->json(['message' => 'Only group owner can change admin roles.'], 403);
        }

        $member->role = $validated['action'] === 'make_admin' ? 'admin' : 'member';
        $member->save();

        return response()->json(['role' => $member->role]);
    }
}
