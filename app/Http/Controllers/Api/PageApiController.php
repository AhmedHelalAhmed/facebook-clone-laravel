<?php

namespace App\Http\Controllers\Api;

use App\Http\Controllers\Controller;
use App\Page;
use App\PageFollower;
use App\Post;
use App\PostLike;
use App\Services\MediaService;
use App\Services\NotificationService;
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
        $viewer = $request->user();
        $followedIds = PageFollower::where('user_id', $viewer->id)
            ->pluck('page_id')
            ->map(function ($id) {
                return (int) $id;
            })
            ->all();

        $pages = Page::with('owner')
            ->withCount(['followers', 'posts'])
            ->orderBy('created_at', 'desc')
            ->limit(60)
            ->get();

        $serialized = $pages->map(function (Page $p) use ($viewer, $followedIds) {
            return SocialSerializer::page($p, $viewer, $followedIds);
        })->values();

        return response()->json([
            'pages' => $serialized,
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
        ]);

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
        $viewer = $request->user();

        $query = Page::with('owner')->withCount(['followers', 'posts']);
        $page = is_numeric($idOrSlug)
            ? $query->where('id', (int) $idOrSlug)->firstOrFail()
            : $query->where('slug', $idOrSlug)->firstOrFail();

        $posts = Post::with(['user', 'page', 'group', 'sharedPost.user'])
            ->withCount(['likes', 'comments', 'shares'])
            ->where('page_id', $page->id)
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

        return response()->json([
            'page' => SocialSerializer::page($page, $viewer),
            'posts' => $posts->map(function (Post $p) use ($viewer, $likedPostIds) {
                return SocialSerializer::post($p, $viewer, $likedPostIds);
            })->values(),
        ]);
    }

    public function update(Request $request, $pageId)
    {
        $viewer = $request->user();
        $page = Page::findOrFail($pageId);

        if ((int) $page->owner_id !== (int) $viewer->id) {
            return response()->json(['message' => 'Forbidden'], 403);
        }

        $validated = $request->validate([
            'name' => 'sometimes|required|string|max:140',
            'category' => 'nullable|string|max:80',
            'description' => 'nullable|string|max:2000',
        ]);

        if (isset($validated['name'])) {
            $page->name = trim($validated['name']);
        }
        if ($request->exists('category')) {
            $page->category = $validated['category'];
        }
        if ($request->exists('description')) {
            $page->description = $validated['description'];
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

        if ((int) $page->owner_id !== (int) $viewer->id) {
            return response()->json(['message' => 'Forbidden'], 403);
        }

        $page->delete();
        return response()->json(['deleted' => true]);
    }

    public function toggleFollow(Request $request, $pageId)
    {
        $viewer = $request->user();
        $page = Page::findOrFail($pageId);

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
