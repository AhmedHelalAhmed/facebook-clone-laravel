<?php

namespace App\Http\Controllers\Api;

use App\Group;
use App\GroupMember;
use App\GroupPost;
use App\Http\Controllers\Controller;
use App\Page;
use App\PageFollower;
use App\Post;
use App\PostLike;
use App\Services\MediaService;
use App\Services\NotificationService;
use App\Services\SocialSerializer;
use App\User;
use Illuminate\Http\Request;
use Illuminate\Support\Facades\DB;

class PostApiController extends Controller
{
    public static function canViewPost(Post $post, User $viewer): bool
    {
        if ((int) $post->user_id === (int) $viewer->id) {
            return true;
        }

        if ($post->group_id) {
            $group = $post->relationLoaded('group') ? $post->group : Group::find($post->group_id);
            if (!$group) {
                return false;
            }
            if ($group->privacy === 'public') {
                return true;
            }
            return ((int) $group->owner_id === (int) $viewer->id) || GroupMember::where('group_id', $group->id)
                ->where('user_id', $viewer->id)
                ->where('status', 'approved')
                ->exists();
        }

        if ($post->page_id) {
            return true;
        }

        if (($post->visibility ?: 'public') === 'public') {
            return true;
        }

        return in_array((int) $post->user_id, $viewer->friendIds(), true);
    }

    public function feed(Request $request)
    {
        $viewer = $request->user();
        $friendIds = $viewer->friendIds();
        $followedPageIds = PageFollower::where('user_id', $viewer->id)->pluck('page_id')->all();
        $ownedPageIds = Page::where('owner_id', $viewer->id)->pluck('id')->all();
        $pageIds = array_values(array_unique(array_merge($followedPageIds, $ownedPageIds)));

        $approvedGroupIds = GroupMember::where('user_id', $viewer->id)
            ->where('status', 'approved')
            ->pluck('group_id')
            ->all();
        $ownedGroupIds = Group::where('owner_id', $viewer->id)->pluck('id')->all();
        $groupIds = array_values(array_unique(array_merge($approvedGroupIds, $ownedGroupIds)));

        $query = Post::with(['user', 'page', 'group', 'sharedPost.user', 'sharedPost.page', 'sharedPost.group'])
            ->withCount(['likes', 'comments', 'shares'])
            ->where(function ($q) use ($viewer, $friendIds, $pageIds, $groupIds) {
                // 1. Own non-private-group posts
                $q->where(function ($sub) use ($viewer) {
                    $sub->where('user_id', $viewer->id)->whereNull('group_id');
                });

                // 2. Public standalone posts & public page posts
                $q->orWhere(function ($sub) {
                    $sub->whereNull('group_id')->where('visibility', 'public');
                });

                // 3. Friends' posts (public or friends visibility)
                if (!empty($friendIds)) {
                    $q->orWhere(function ($sub) use ($friendIds) {
                        $sub->whereNull('group_id')->whereIn('user_id', $friendIds);
                    });
                }

                // 4. Followed/owned Pages posts
                if (!empty($pageIds)) {
                    $q->orWhereIn('page_id', $pageIds);
                }

                // 5. Joined/owned Groups posts
                if (!empty($groupIds)) {
                    $q->orWhereIn('group_id', $groupIds);
                }
            })
            ->orderBy('created_at', 'desc')
            ->orderBy('id', 'desc')
            ->limit(60);

        $posts = $query->get();

        $likedPostIds = $posts->isEmpty() ? [] : PostLike::where('user_id', $viewer->id)
            ->whereIn('post_id', $posts->pluck('id')->all())
            ->pluck('post_id')
            ->map(function ($id) {
                return (int) $id;
            })
            ->all();

        return response()->json([
            'posts' => $posts->map(function (Post $p) use ($viewer, $likedPostIds) {
                return SocialSerializer::post($p, $viewer, $likedPostIds);
            })->values(),
        ]);
    }

    public function show(Request $request, $postId)
    {
        $viewer = $request->user();
        $post = Post::with(['user', 'page', 'group', 'sharedPost.user', 'sharedPost.page', 'sharedPost.group'])
            ->withCount(['likes', 'comments', 'shares'])
            ->findOrFail($postId);

        if (!self::canViewPost($post, $viewer)) {
            return response()->json(['message' => 'Forbidden'], 403);
        }

        return response()->json([
            'post' => SocialSerializer::post($post, $viewer),
        ]);
    }

    public function store(Request $request)
    {
        $viewer = $request->user();

        $validated = $request->validate([
            'body' => 'nullable|string|max:5000',
            'visibility' => 'nullable|in:public,friends',
            'page_id' => 'nullable|integer|exists:pages,id',
            'group_id' => 'nullable|integer|exists:groups,id',
        ]);

        $image = MediaService::resolveImageInput($request, 'image');
        $video = MediaService::resolveVideoInput($request, 'video');
        $body = isset($validated['body']) ? trim($validated['body']) : '';

        if ($body === '' && !$image && !$video) {
            return response()->json(['message' => 'Post must include text, image, or video.'], 422);
        }

        $pageId = !empty($validated['page_id']) ? (int) $validated['page_id'] : null;
        $groupId = !empty($validated['group_id']) ? (int) $validated['group_id'] : null;

        if ($pageId) {
            $page = Page::findOrFail($pageId);
            if ((int) $page->owner_id !== (int) $viewer->id) {
                return response()->json(['message' => 'Only the page owner can publish as this page.'], 403);
            }
        }

        $group = null;
        if ($groupId) {
            $group = Group::findOrFail($groupId);
            $isMember = ((int) $group->owner_id === (int) $viewer->id) || GroupMember::where('group_id', $group->id)
                ->where('user_id', $viewer->id)
                ->where('status', 'approved')
                ->exists();
            if (!$isMember) {
                return response()->json(['message' => 'You must be an approved member to post in this group.'], 403);
            }
        }

        $post = DB::transaction(function () use ($viewer, $body, $image, $video, $validated, $pageId, $groupId) {
            $created = Post::create([
                'user_id' => $viewer->id,
                'body' => $body,
                'media_image' => $image,
                'media_video' => $video,
                'visibility' => $pageId ? 'public' : ($validated['visibility'] ?? 'public'),
                'page_id' => $pageId,
                'group_id' => $groupId,
            ]);

            if ($groupId) {
                GroupPost::create([
                    'group_id' => $groupId,
                    'post_id' => $created->id,
                    'user_id' => $viewer->id,
                ]);
            }

            return $created;
        });

        if ($group && (int) $group->owner_id !== (int) $viewer->id) {
            NotificationService::notify(
                (int) $group->owner_id,
                (int) $viewer->id,
                'group_post_interaction',
                'group',
                (int) $group->id,
                ['post_id' => (int) $post->id, 'group_name' => $group->name, 'action' => 'new_post']
            );
        }

        $post->load(['user', 'page', 'group', 'sharedPost.user']);
        $post->loadCount(['likes', 'comments', 'shares']);

        return response()->json([
            'post' => SocialSerializer::post($post, $viewer, []),
        ], 201);
    }

    public function update(Request $request, $postId)
    {
        $viewer = $request->user();
        $post = Post::findOrFail($postId);

        if ((int) $post->user_id !== (int) $viewer->id) {
            return response()->json(['message' => 'Forbidden'], 403);
        }

        $validated = $request->validate([
            'body' => 'nullable|string|max:5000',
            'visibility' => 'nullable|in:public,friends',
        ]);

        if ($request->exists('body')) {
            $post->body = trim((string) ($validated['body'] ?? ''));
        }
        if (!empty($validated['visibility']) && !$post->page_id) {
            $post->visibility = $validated['visibility'];
        }

        if ($request->boolean('remove_image')) {
            $post->media_image = null;
            $post->image = null;
        } else {
            $img = MediaService::resolveImageInput($request, 'image');
            if ($img !== null) {
                $post->media_image = $img;
            }
        }

        if ($request->boolean('remove_video')) {
            $post->media_video = null;
        } else {
            $vid = MediaService::resolveVideoInput($request, 'video');
            if ($vid !== null) {
                $post->media_video = $vid;
            }
        }

        if ($post->body === '' && !$post->resolvedImage() && !$post->media_video && !$post->shared_post_id) {
            return response()->json(['message' => 'Post cannot be empty.'], 422);
        }

        $post->edited_at = now();
        $post->save();

        $post->load(['user', 'page', 'group', 'sharedPost.user', 'sharedPost.page', 'sharedPost.group']);
        $post->loadCount(['likes', 'comments', 'shares']);

        return response()->json([
            'post' => SocialSerializer::post($post, $viewer),
        ]);
    }

    public function destroy(Request $request, $postId)
    {
        $viewer = $request->user();
        $post = Post::with(['page', 'group'])->findOrFail($postId);

        $serialized = SocialSerializer::post($post, $viewer);
        if (!$serialized['can_delete']) {
            return response()->json(['message' => 'Forbidden'], 403);
        }

        $post->delete();
        return response()->json(['deleted' => true]);
    }

    public function toggleLike(Request $request, $postId)
    {
        $viewer = $request->user();
        $post = Post::with(['page', 'group'])->findOrFail($postId);

        if (!self::canViewPost($post, $viewer)) {
            return response()->json(['message' => 'Forbidden'], 403);
        }

        $existing = PostLike::where('post_id', $post->id)
            ->where('user_id', $viewer->id)
            ->first();

        if ($existing) {
            $existing->delete();
            $liked = false;
        } else {
            PostLike::create([
                'post_id' => $post->id,
                'user_id' => $viewer->id,
            ]);
            $liked = true;

            $notifType = $post->page_id
                ? 'page_post_interaction'
                : ($post->group_id ? 'group_post_interaction' : 'post_like');

            NotificationService::notify(
                (int) $post->user_id,
                (int) $viewer->id,
                $notifType,
                'post',
                (int) $post->id,
                [
                    'post_id' => (int) $post->id,
                    'page_id' => $post->page_id ? (int) $post->page_id : null,
                    'group_id' => $post->group_id ? (int) $post->group_id : null,
                    'action' => 'like',
                ]
            );
        }

        return response()->json([
            'liked_by_me' => $liked,
            'likes_count' => PostLike::where('post_id', $post->id)->count(),
        ]);
    }

    public function share(Request $request, $postId)
    {
        $viewer = $request->user();
        $target = Post::with(['user', 'page', 'group'])->findOrFail($postId);

        if (!self::canViewPost($target, $viewer)) {
            return response()->json(['message' => 'Forbidden'], 403);
        }

        if ($target->group_id && $target->group && $target->group->privacy === 'private') {
            return response()->json(['message' => 'Cannot share posts from private groups.'], 422);
        }

        $validated = $request->validate([
            'body' => 'nullable|string|max:2000',
            'visibility' => 'nullable|in:public,friends',
        ]);

        $rootPostId = $target->shared_post_id ?: $target->id;

        $sharedPost = Post::create([
            'user_id' => $viewer->id,
            'body' => trim((string) ($validated['body'] ?? '')),
            'visibility' => $validated['visibility'] ?? 'public',
            'shared_post_id' => $rootPostId,
        ]);

        NotificationService::notify(
            (int) $target->user_id,
            (int) $viewer->id,
            'post_share',
            'post',
            (int) $sharedPost->id,
            ['post_id' => (int) $sharedPost->id, 'original_post_id' => (int) $rootPostId]
        );

        $sharedPost->load(['user', 'page', 'group', 'sharedPost.user', 'sharedPost.page', 'sharedPost.group']);
        $sharedPost->loadCount(['likes', 'comments', 'shares']);

        return response()->json([
            'post' => SocialSerializer::post($sharedPost, $viewer, []),
            'original_shares_count' => Post::where('shared_post_id', $rootPostId)->count(),
        ], 201);
    }
}
