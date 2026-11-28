<?php

namespace App\Http\Controllers\Api;

use App\Group;
use App\GroupMember;
use App\Http\Controllers\Controller;
use App\Page;
use App\PageFollower;
use App\Post;
use App\PostLike;
use App\Services\SocialSerializer;
use App\User;
use Illuminate\Http\Request;

class SearchApiController extends Controller
{
    public function search(Request $request)
    {
        $viewer = $request->user();
        $q = trim((string) $request->query('q', ''));

        if ($q === '') {
            return response()->json([
                'users' => [],
                'pages' => [],
                'groups' => [],
                'posts' => [],
            ]);
        }

        $needle = '%' . mb_strtolower($q) . '%';

        // 1. Users
        $users = User::whereRaw('LOWER(name) LIKE ?', [$needle])
            ->orWhereRaw('LOWER(COALESCE(bio, \'\')) LIKE ?', [$needle])
            ->orWhereRaw('LOWER(COALESCE(location, \'\')) LIKE ?', [$needle])
            ->orderBy('name')
            ->limit(20)
            ->get()
            ->map(function (User $u) use ($viewer) {
                $arr = $u->toSummaryArray();
                $arr['friendship'] = SocialSerializer::friendshipState($viewer, (int) $u->id);
                return $arr;
            })
            ->values();

        // 2. Pages
        $followedPageIds = PageFollower::where('user_id', $viewer->id)
            ->pluck('page_id')
            ->map(function ($id) {
                return (int) $id;
            })
            ->all();

        $pages = Page::with('owner')
            ->withCount(['followers', 'posts'])
            ->where(function ($sub) use ($needle) {
                $sub->whereRaw('LOWER(name) LIKE ?', [$needle])
                    ->orWhereRaw('LOWER(COALESCE(description, \'\')) LIKE ?', [$needle])
                    ->orWhereRaw('LOWER(COALESCE(category, \'\')) LIKE ?', [$needle]);
            })
            ->orderBy('name')
            ->limit(20)
            ->get()
            ->map(function (Page $p) use ($viewer, $followedPageIds) {
                return SocialSerializer::page($p, $viewer, $followedPageIds);
            })
            ->values();

        // 3. Groups
        $memberships = GroupMember::where('user_id', $viewer->id)->get()->keyBy('group_id');
        $groups = Group::with('owner')
            ->withCount([
                'members as approved_members_count' => function ($sub) {
                    $sub->where('status', 'approved');
                },
            ])
            ->where(function ($sub) use ($needle) {
                $sub->whereRaw('LOWER(name) LIKE ?', [$needle])
                    ->orWhereRaw('LOWER(COALESCE(description, \'\')) LIKE ?', [$needle]);
            })
            ->orderBy('name')
            ->limit(20)
            ->get()
            ->map(function (Group $g) use ($viewer, $memberships) {
                return SocialSerializer::group($g, $viewer, $memberships->get($g->id));
            })
            ->values();

        // 4. Posts (respecting visibility & private group membership)
        $friendIds = $viewer->friendIds();
        $approvedGroupIds = GroupMember::where('user_id', $viewer->id)
            ->where('status', 'approved')
            ->pluck('group_id')
            ->all();
        $publicGroupIds = Group::where('privacy', 'public')->pluck('id')->all();
        $visibleGroupIds = array_values(array_unique(array_merge($approvedGroupIds, $publicGroupIds)));

        $posts = Post::with(['user', 'page', 'group', 'sharedPost.user'])
            ->withCount(['likes', 'comments', 'shares'])
            ->whereRaw('LOWER(body) LIKE ?', [$needle])
            ->where(function ($sub) use ($viewer, $friendIds, $visibleGroupIds) {
                $sub->where('user_id', $viewer->id)
                    ->orWhere(function ($s) {
                        $s->whereNull('group_id')->where('visibility', 'public');
                    });

                if (!empty($friendIds)) {
                    $sub->orWhere(function ($s) use ($friendIds) {
                        $s->whereNull('group_id')->whereIn('user_id', $friendIds);
                    });
                }

                if (!empty($visibleGroupIds)) {
                    $sub->orWhereIn('group_id', $visibleGroupIds);
                }
            })
            ->orderBy('created_at', 'desc')
            ->limit(25)
            ->get();

        $likedPostIds = $posts->isEmpty() ? [] : PostLike::where('user_id', $viewer->id)
            ->whereIn('post_id', $posts->pluck('id')->all())
            ->pluck('post_id')
            ->map(function ($id) {
                return (int) $id;
            })
            ->all();

        return response()->json([
            'users' => $users,
            'pages' => $pages,
            'groups' => $groups,
            'posts' => $posts->map(function (Post $p) use ($viewer, $likedPostIds) {
                return SocialSerializer::post($p, $viewer, $likedPostIds);
            })->values(),
        ]);
    }
}
