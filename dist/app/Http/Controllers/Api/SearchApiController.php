<?php

namespace App\Http\Controllers\Api;

use App\Group;
use App\GroupMember;
use App\Http\Controllers\Controller;
use App\Page;
use App\PageFollower;
use App\Post;
use App\PostLike;
use App\SavedPost;
use App\Services\SocialSerializer;
use App\User;
use Illuminate\Http\Request;

class SearchApiController extends Controller
{
    public function search(Request $request)
    {
        $viewer = $request->user('api') ?: $request->user();
        $q = trim((string) $request->query('q', ''));
        $blockedIds = $viewer ? $viewer->blockedAllIds() : [];

        $followedPageIds = $viewer ? PageFollower::where('user_id', $viewer->id)
            ->pluck('page_id')
            ->map('intval')
            ->all() : [];

        $memberships = $viewer ? GroupMember::where('user_id', $viewer->id)->get()->keyBy('group_id') : collect([]);

        // When query is empty (discovery mode): return active Pages & Groups so user can browse/join/follow immediately
        if ($q === '') {
            $discoverPages = Page::with('owner')
                ->withCount(['followers', 'posts'])
                ->whereRaw("COALESCE(status, 'active') = 'active'")
                ->orderBy('created_at', 'desc')
                ->limit(30)
                ->get()
                ->map(function (Page $p) use ($viewer, $followedPageIds) {
                    return SocialSerializer::page($p, $viewer, $followedPageIds);
                })
                ->values();

            $discoverGroups = Group::with('owner')
                ->withCount([
                    'members as approved_members_count' => function ($sub) {
                        $sub->where('status', 'approved');
                    },
                ])
                ->whereRaw("COALESCE(status, 'active') = 'active'")
                ->orderBy('created_at', 'desc')
                ->limit(30)
                ->get()
                ->map(function (Group $g) use ($viewer, $memberships) {
                    return SocialSerializer::group($g, $viewer, $memberships->get($g->id));
                })
                ->values();

            return response()->json([
                'users' => [],
                'pages' => $discoverPages,
                'groups' => $discoverGroups,
                'posts' => [],
            ]);
        }

        $needle = '%' . mb_strtolower($q) . '%';

        // 1. Users
        $usersQuery = User::whereRaw("COALESCE(account_status, 'active') = 'active'")
            ->where(function ($sub) use ($needle) {
                $sub->whereRaw('LOWER(name) LIKE ?', [$needle])
                    ->orWhereRaw("LOWER(COALESCE(bio, '')) LIKE ?", [$needle])
                    ->orWhereRaw("LOWER(COALESCE(location, '')) LIKE ?", [$needle]);
            });
        if (!empty($blockedIds)) {
            $usersQuery->whereNotIn('id', $blockedIds);
        }
        $users = $usersQuery->orderBy('name')
            ->limit(24)
            ->get()
            ->map(function (User $u) use ($viewer) {
                $arr = $u->toSummaryArray();
                $arr['friendship'] = SocialSerializer::friendshipState($viewer, (int) $u->id);
                return $arr;
            })
            ->values();

        // 2. Pages
        $pages = Page::with('owner')
            ->withCount(['followers', 'posts'])
            ->whereRaw("COALESCE(status, 'active') = 'active'")
            ->where(function ($sub) use ($needle) {
                $sub->whereRaw('LOWER(name) LIKE ?', [$needle])
                    ->orWhereRaw("LOWER(COALESCE(description, '')) LIKE ?", [$needle])
                    ->orWhereRaw("LOWER(COALESCE(category, '')) LIKE ?", [$needle]);
            })
            ->orderBy('name')
            ->limit(30)
            ->get()
            ->map(function (Page $p) use ($viewer, $followedPageIds) {
                return SocialSerializer::page($p, $viewer, $followedPageIds);
            })
            ->values();

        // 3. Groups
        $groups = Group::with('owner')
            ->withCount([
                'members as approved_members_count' => function ($sub) {
                    $sub->where('status', 'approved');
                },
            ])
            ->whereRaw("COALESCE(status, 'active') = 'active'")
            ->where(function ($sub) use ($needle) {
                $sub->whereRaw('LOWER(name) LIKE ?', [$needle])
                    ->orWhereRaw("LOWER(COALESCE(description, '')) LIKE ?", [$needle]);
            })
            ->orderBy('name')
            ->limit(30)
            ->get()
            ->map(function (Group $g) use ($viewer, $memberships) {
                return SocialSerializer::group($g, $viewer, $memberships->get($g->id));
            })
            ->values();

        // 4. Posts
        $friendIds = $viewer ? $viewer->friendIds() : [];
        $approvedGroupIds = $viewer ? GroupMember::where('user_id', $viewer->id)
            ->where('status', 'approved')
            ->pluck('group_id')
            ->all() : [];
        $publicGroupIds = Group::where('privacy', 'public')
            ->whereRaw("COALESCE(status, 'active') = 'active'")
            ->pluck('id')
            ->all();
        $visibleGroupIds = array_values(array_unique(array_merge($approvedGroupIds, $publicGroupIds)));

        $postsQuery = Post::with(['user.userRoles.role', 'page', 'group', 'sharedPost.user.userRoles.role'])
            ->withCount(['likes', 'comments', 'shares'])
            ->whereRaw("COALESCE(moderation_status, 'approved') = 'approved'")
            ->whereRaw('LOWER(body) LIKE ?', [$needle]);
        if (!empty($blockedIds)) {
            $postsQuery->whereNotIn('user_id', $blockedIds);
        }
        $posts = $postsQuery->where(function ($sub) use ($viewer, $friendIds, $visibleGroupIds) {
            $sub->where(function ($s) {
                $s->whereNull('group_id')->where('visibility', 'public');
            });

            if ($viewer) {
                $sub->orWhere('user_id', $viewer->id);
            }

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

        $postIds = $posts->pluck('id')->all();
        $likedPostIds = (!$viewer || empty($postIds)) ? [] : PostLike::where('user_id', $viewer->id)
            ->whereIn('post_id', $postIds)->pluck('post_id')->map('intval')->all();
        $savedPostIds = (!$viewer || empty($postIds)) ? [] : SavedPost::where('user_id', $viewer->id)
            ->whereIn('post_id', $postIds)->pluck('post_id')->map('intval')->all();

        return response()->json([
            'users' => $users,
            'pages' => $pages,
            'groups' => $groups,
            'posts' => $posts->map(function (Post $p) use ($viewer, $likedPostIds, $savedPostIds) {
                return SocialSerializer::post($p, $viewer, $likedPostIds, $savedPostIds);
            })->values(),
        ]);
    }
}
