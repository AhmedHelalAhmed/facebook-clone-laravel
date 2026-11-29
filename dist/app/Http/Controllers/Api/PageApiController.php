<?php

namespace App\Http\Controllers\Api;

use App\Http\Controllers\Controller;
use App\Page;
use App\PageAdmin;
use App\PageBlockedUser;
use App\PageFollower;
use App\Post;
use App\PostLike;
use App\SavedPost;
use App\Services\MediaService;
use App\Services\NotificationService;
use App\Services\RbacService;
use App\Services\SocialSerializer;
use Illuminate\Http\Request;
use Illuminate\Support\Str;

class PageApiController extends Controller
{
    private function uniqueSlug(string $name): string
    {
        $base = Str::slug($name);
        if ($base === '') {
            $base = 'page';
        }
        $slug = $base;
        $i = 1;
        while (Page::where('slug', $slug)->exists()) {
            $slug = $base . '-' . $i++;
        }
        return $slug;
    }

    public function index(Request $request)
    {
        $viewer = $request->user('api') ?: $request->user();
        $q = trim((string) $request->query('q', ''));
        $followedIds = $viewer ? PageFollower::where('user_id', $viewer->id)
            ->pluck('page_id')->map('intval')->all() : [];
        $managedIds = $viewer ? PageAdmin::where('user_id', $viewer->id)->pluck('page_id')->all() : [];

        $query = Page::with('owner')
            ->withCount(['followers', 'posts'])
            ->where(function ($sub) use ($viewer, $managedIds) {
                $sub->whereRaw("COALESCE(status, 'active') = 'active'");
                if ($viewer) {
                    $sub->orWhere('owner_id', $viewer->id);
                    if (!empty($managedIds)) {
                        $sub->orWhereIn('id', $managedIds);
                    }
                }
            });

        if ($q !== '') {
            $needle = '%' . mb_strtolower($q) . '%';
            $query->where(function ($sub) use ($needle) {
                $sub->whereRaw('LOWER(name) LIKE ?', [$needle])
                    ->orWhereRaw("LOWER(COALESCE(description, '')) LIKE ?", [$needle])
                    ->orWhereRaw("LOWER(COALESCE(category, '')) LIKE ?", [$needle]);
            });
        }

        $pages = $query->orderBy('created_at', 'desc')
            ->limit(60)
            ->get();

        return response()->json([
            'pages' => $pages->map(function (Page $p) use ($viewer, $followedIds) {
                return SocialSerializer::page($p, $viewer, $followedIds);
            })->values(),
        ]);
    }

    public function store(Request $request)
    {
        $viewer = $request->user();
        $validated = $request->validate([
            'name' => 'required|string|max:140',
            'category' => 'nullable|string|max:80',
            'description' => 'nullable|string|max:2000',
        ]);

        $avatar = MediaService::resolveImageInput($request, 'avatar');
        $cover = MediaService::resolveImageInput($request, 'cover');

        $page = Page::create([
            'owner_id' => $viewer->id,
            'name' => trim($validated['name']),
            'slug' => $this->uniqueSlug($validated['name']),
            'category' => $validated['category'] ?? null,
            'description' => $validated['description'] ?? null,
            'avatar' => $avatar,
            'cover' => $cover,
            'status' => 'active',
        ]);

        PageAdmin::firstOrCreate(
            ['page_id' => $page->id, 'user_id' => $viewer->id],
            ['role' => 'owner', 'assigned_by' => $viewer->id]
        );

        PageFollower::firstOrCreate([
            'page_id' => $page->id,
            'user_id' => $viewer->id,
        ]);

        $page->load('owner');
        $page->loadCount(['followers', 'posts']);

        return response()->json([
            'page' => SocialSerializer::page($page, $viewer, [(int) $page->id]),
        ], 201);
    }

    public function show(Request $request, $idOrSlug)
    {
        $viewer = $request->user('api') ?: $request->user();

        $query = Page::with('owner')->withCount(['followers', 'posts']);
        $page = is_numeric($idOrSlug)
            ? $query->where('id', (int) $idOrSlug)->firstOrFail()
            : $query->where('slug', $idOrSlug)->firstOrFail();

        if (($page->status ?: 'active') !== 'active' && !RbacService::canManagePage($viewer, $page, 'view')) {
            return response()->json(['message' => 'This Page is currently unavailable.'], 403);
        }

        $posts = Post::with(['user.userRoles.role', 'page', 'group', 'sharedPost.user.userRoles.role'])
            ->withCount(['likes', 'comments', 'shares'])
            ->where('page_id', $page->id)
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

        return response()->json([
            'page' => SocialSerializer::page($page, $viewer),
            'posts' => $posts->map(function (Post $p) use ($viewer, $likedPostIds, $savedPostIds) {
                return SocialSerializer::post($p, $viewer, $likedPostIds, $savedPostIds);
            })->values(),
        ]);
    }

    public function update(Request $request, $pageId)
    {
        $viewer = $request->user();
        $page = Page::findOrFail($pageId);

        if (!RbacService::canManagePage($viewer, $page, 'settings')) {
            return response()->json(['message' => 'Forbidden'], 403);
        }

        $validated = $request->validate([
            'name' => 'sometimes|required|string|max:140',
            'category' => 'nullable|string|max:80',
            'description' => 'nullable|string|max:2000',
            'contact_email' => 'nullable|email|max:190',
            'contact_phone' => 'nullable|string|max:60',
            'website' => 'nullable|string|max:190',
            'status' => 'nullable|in:active,unpublished',
        ]);

        foreach (['name', 'category', 'description', 'contact_email', 'contact_phone', 'website', 'status'] as $field) {
            if ($request->exists($field)) {
                $page->{$field} = isset($validated[$field]) ? trim((string) $validated[$field]) : null;
            }
        }

        $avatar = MediaService::resolveImageInput($request, 'avatar');
        if ($avatar !== null) {
            $page->avatar = $avatar;
        }
        $cover = MediaService::resolveImageInput($request, 'cover');
        if ($cover !== null) {
            $page->cover = $cover;
        }

        $page->save();
        $page->load('owner');
        $page->loadCount(['followers', 'posts']);

        return response()->json([
            'page' => SocialSerializer::page($page, $viewer),
        ]);
    }

    public function destroy(Request $request, $pageId)
    {
        $viewer = $request->user();
        $page = Page::findOrFail($pageId);

        if ((int) $page->owner_id !== (int) $viewer->id && !$viewer->isSuperAdmin()) {
            return response()->json(['message' => 'Only the Page Owner can delete this Page.'], 403);
        }

        $page->delete();
        return response()->json(['deleted' => true]);
    }

    public function toggleFollow(Request $request, $pageId)
    {
        $viewer = $request->user();
        $page = Page::findOrFail($pageId);

        if (PageBlockedUser::where('page_id', $page->id)->where('user_id', $viewer->id)->exists()) {
            return response()->json(['message' => 'You are blocked from following this Page.'], 403);
        }

        $existing = PageFollower::where('page_id', $page->id)
            ->where('user_id', $viewer->id)
            ->first();

        if ($existing) {
            $existing->delete();
            $following = false;
        } else {
            PageFollower::create([
                'page_id' => $page->id,
                'user_id' => $viewer->id,
            ]);
            $following = true;

            NotificationService::notify(
                (int) $page->owner_id,
                (int) $viewer->id,
                'page_follow',
                'page',
                (int) $page->id,
                ['page_id' => (int) $page->id, 'page_name' => $page->name]
            );
        }

        return response()->json([
            'is_following' => $following,
            'followers_count' => PageFollower::where('page_id', $page->id)->count(),
        ]);
    }
}
