<?php

namespace App\Http\Controllers\Api;

use App\Group;
use App\GroupBan;
use App\GroupMember;
use App\GroupPost;
use App\Http\Controllers\Controller;
use App\Page;
use App\PageAdmin;
use App\PageBlockedUser;
use App\PageFollower;
use App\PagePost;
use App\Post;
use App\PostLike;
use App\SavedPost;
use App\Services\MediaService;
use App\Services\NotificationService;
use App\Services\PlatformSettingService;
use App\Services\RbacService;
use App\Services\SocialSerializer;
use App\User;
use Illuminate\Http\Request;
use Illuminate\Support\Facades\DB;

class PostApiController extends Controller
{
    public static function canViewPost(Post $post, ?User $viewer = null): bool
    {
        if (!$viewer) {
            if (($post->moderation_status ?: 'approved') !== 'approved') {
                return false;
            }
            if ($post->group_id) {
                $group = $post->relationLoaded('group') ? $post->group : Group::find($post->group_id);
                return $group && ($group->status ?: 'active') === 'active' && ($group->privacy ?: 'public') === 'public';
            }
            if ($post->page_id) {
                $page = $post->relationLoaded('page') ? $post->page : Page::find($post->page_id);
                return $page && ($page->status ?: 'active') === 'active';
            }
            return ($post->visibility ?: 'public') === 'public';
        }

        if ($viewer->isPlatformModerator()) {
            return true;
        }

        if (($post->moderation_status ?: 'approved') !== 'approved') {
            if ((int) $post->user_id === (int) $viewer->id) {
                return true;
            }
            if ($post->group_id) {
                $g = Group::find($post->group_id);
                if ($g && RbacService::canManageGroup($viewer, $g, 'posts')) {
                    return true;
                }
            }
            return false;
        }

        if (in_array((int) $post->user_id, $viewer->blockedAndBlockerIds(), true)) {
            return false;
        }

        if ((int) $post->user_id === (int) $viewer->id) {
            return true;
        }

        if ($post->group_id) {
            $group = $post->relationLoaded('group') ? $post->group : Group::find($post->group_id);
            if (!$group || ($group->status ?: 'active') !== 'active') {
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
            $page = $post->relationLoaded('page') ? $post->page : Page::find($post->page_id);
            if (!$page) {
                return false;
            }
            if (($page->status ?: 'active') !== 'active' && !RbacService::canManagePage($viewer, $page, 'view')) {
                return false;
            }
            return true;
        }

        if (($post->visibility ?: 'public') === 'public') {
            return true;
        }

        return in_array((int) $post->user_id, $viewer->friendIds(), true);
    }

    public function feed(Request $request)
    {
        $viewer = $request->user('api') ?: $request->user();

        if (!$viewer) {
            $publicGroupIds = Group::where('privacy', 'public')
                ->whereRaw("COALESCE(status, 'active') = 'active'")
                ->pluck('id')
                ->all();
            $publicPageIds = Page::whereRaw("COALESCE(status, 'active') = 'active'")
                ->pluck('id')
                ->all();

            $posts = Post::with(['user.userRoles.role', 'page', 'group', 'sharedPost.user.userRoles.role', 'sharedPost.page', 'sharedPost.group'])
                ->withCount(['likes', 'comments', 'shares'])
                ->where('moderation_status', 'approved')
                ->where(function ($q) use ($publicPageIds, $publicGroupIds) {
                    $q->where(function ($sub) {
                        $sub->whereNull('group_id')->whereNull('page_id')->where('visibility', 'public');
                    });
                    if (!empty($publicPageIds)) {
                        $q->orWhereIn('page_id', $publicPageIds);
                    }
                    if (!empty($publicGroupIds)) {
                        $q->orWhereIn('group_id', $publicGroupIds);
                    }
                })
                ->orderBy('created_at', 'desc')
                ->orderBy('id', 'desc')
                ->limit(60)
                ->get();

            return response()->json([
                'posts' => $posts->map(function (Post $p) {
                    return SocialSerializer::post($p, null, [], []);
                })->values(),
            ]);
        }

        $blockedIds = $viewer->blockedAndBlockerIds();
        $friendIds = array_values(array_diff($viewer->friendIds(), $blockedIds));

        $followedPageIds = PageFollower::where('user_id', $viewer->id)->pluck('page_id')->all();
        $ownedPageIds = Page::where('owner_id', $viewer->id)->pluck('id')->all();
        $adminPageIds = PageAdmin::where('user_id', $viewer->id)->pluck('page_id')->all();
        $activePageIds = Page::whereIn('id', array_unique(array_merge($followedPageIds, $ownedPageIds, $adminPageIds)) ?: [0])
            ->where('status', 'active')
            ->pluck('id')
            ->all();

        $approvedGroupIds = GroupMember::where('user_id', $viewer->id)
            ->where('status', 'approved')
            ->pluck('group_id')
            ->all();
        $ownedGroupIds = Group::where('owner_id', $viewer->id)->pluck('id')->all();
        $activeGroupIds = Group::whereIn('id', array_unique(array_merge($approvedGroupIds, $ownedGroupIds)) ?: [0])
            ->where('status', 'active')
            ->pluck('id')
            ->all();

        $query = Post::with(['user.userRoles.role', 'page', 'group', 'sharedPost.user.userRoles.role', 'sharedPost.page', 'sharedPost.group'])
            ->withCount(['likes', 'comments', 'shares'])
            ->where('moderation_status', 'approved');

        if (!empty($blockedIds)) {
            $query->whereNotIn('user_id', $blockedIds);
        }

        $query->where(function ($q) use ($viewer, $friendIds, $activePageIds, $activeGroupIds) {
            $q->where(function ($sub) use ($viewer) {
                $sub->where('user_id', $viewer->id)->whereNull('group_id');
            });

            $q->orWhere(function ($sub) {
                $sub->whereNull('group_id')
                    ->whereNull('page_id')
                    ->where('visibility', 'public');
            });

            if (!empty($friendIds)) {
                $q->orWhere(function ($sub) use ($friendIds) {
                    $sub->whereNull('group_id')->whereIn('user_id', $friendIds);
                });
            }

            if (!empty($activePageIds)) {
                $q->orWhereIn('page_id', $activePageIds);
            }

            if (!empty($activeGroupIds)) {
                $q->orWhereIn('group_id', $activeGroupIds);
            }
        });

        $posts = $query->orderBy('created_at', 'desc')
            ->orderBy('id', 'desc')
            ->limit(60)
            ->get();

        $postIds = $posts->pluck('id')->all();
        $likedPostIds = empty($postIds) ? [] : PostLike::where('user_id', $viewer->id)
            ->whereIn('post_id', $postIds)->pluck('post_id')->map('intval')->all();
        $savedPostIds = empty($postIds) ? [] : SavedPost::where('user_id', $viewer->id)
            ->whereIn('post_id', $postIds)->pluck('post_id')->map('intval')->all();

        return response()->json([
            'posts' => $posts->map(function (Post $p) use ($viewer, $likedPostIds, $savedPostIds) {
                return SocialSerializer::post($p, $viewer, $likedPostIds, $savedPostIds);
            })->values(),
        ]);
    }

    public function savedPosts(Request $request)
    {
        $viewer = $request->user();
        $savedIds = SavedPost::where('user_id', $viewer->id)
            ->orderBy('created_at', 'desc')
            ->pluck('post_id')
            ->map('intval')
            ->all();

        if (empty($savedIds)) {
            return response()->json(['posts' => []]);
        }

        $posts = Post::with(['user.userRoles.role', 'page', 'group', 'sharedPost.user.userRoles.role', 'sharedPost.page', 'sharedPost.group'])
            ->withCount(['likes', 'comments', 'shares'])
            ->whereIn('id', $savedIds)
            ->where('moderation_status', 'approved')
            ->orderBy('created_at', 'desc')
            ->get();

        $likedPostIds = PostLike::where('user_id', $viewer->id)
            ->whereIn('post_id', $savedIds)
            ->pluck('post_id')
            ->map('intval')
            ->all();

        return response()->json([
            'posts' => $posts->map(function (Post $p) use ($viewer, $likedPostIds, $savedIds) {
                return SocialSerializer::post($p, $viewer, $likedPostIds, $savedIds);
            })->values(),
        ]);
    }

    public function show(Request $request, $postId)
    {
        $viewer = $request->user('api') ?: $request->user();
        $post = Post::with(['user.userRoles.role', 'page', 'group', 'sharedPost.user.userRoles.role', 'sharedPost.page', 'sharedPost.group'])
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

        $bannedTerm = PlatformSettingService::matchedBannedWord($body);
        if ($bannedTerm !== null && PlatformSettingService::getBool('block_banned_words', true)) {
            return response()->json(['message' => "Content contains a restricted term: {$bannedTerm}"], 422);
        }

        // Automatic AI & Multilingual Profanity Moderation
        $aiCheck = ($body !== '' && PlatformSettingService::getBool('ai_moderation_enabled', true))
            ? \App\Services\OpenRouterAiService::inspectContent($body, 'post')
            : ['flagged' => false];

        $aiAction = PlatformSettingService::get('ai_moderation_action', 'block');
        if (!empty($aiCheck['flagged']) && $aiAction === 'block') {
            \App\Services\AuditService::recordModeration($viewer->id, 'post', 0, 'auto_ai_block', 'platform', null, $aiCheck['reason'] ?? 'AI blocked post');
            return response()->json([
                'message' => '🛡️ نظام الحماية الذكي: ' . ($aiCheck['reason'] ?: 'تم منع النشر لاحتوائه على كلام بذيء أو محتوى محظور.'),
            ], 422);
        }

        $pageId = !empty($validated['page_id']) ? (int) $validated['page_id'] : null;
        $groupId = !empty($validated['group_id']) ? (int) $validated['group_id'] : null;

        if ($pageId) {
            $page = Page::findOrFail($pageId);
            if (($page->status ?: 'active') === 'disabled' && !$viewer->isSuperAdmin()) {
                return response()->json(['message' => 'This Page is disabled by platform administration.'], 403);
            }
            if (!RbacService::canManagePage($viewer, $page, 'publish')) {
                return response()->json(['message' => 'You do not have permission to publish as this Page.'], 403);
            }
        }

        $group = null;
        $moderationStatus = 'approved';

        if ($groupId) {
            $group = Group::findOrFail($groupId);
            if (($group->status ?: 'active') === 'disabled' && !$viewer->isSuperAdmin()) {
                return response()->json(['message' => 'This Group is disabled by platform administration.'], 403);
            }
            if (GroupBan::where('group_id', $group->id)->where('user_id', $viewer->id)->exists()) {
                return response()->json(['message' => 'You are banned from this group.'], 403);
            }
            $isMember = ((int) $group->owner_id === (int) $viewer->id)
                || GroupMember::where('group_id', $group->id)->where('user_id', $viewer->id)->where('status', 'approved')->exists()
                || RbacService::canManageGroup($viewer, $group, 'posts');

            if (!$isMember) {
                return response()->json(['message' => 'You must be an approved member to post in this group.'], 403);
            }

            if ($group->require_post_approval && !RbacService::canManageGroup($viewer, $group, 'posts')) {
                $moderationStatus = 'pending';
            }
        }

        if (!empty($aiCheck['flagged']) && $aiAction === 'hide_and_report') {
            $moderationStatus = 'hidden';
        }

        $defaultVis = $viewer->default_post_visibility ?: 'public';

        $post = DB::transaction(function () use ($viewer, $body, $image, $video, $validated, $pageId, $groupId, $moderationStatus, $defaultVis) {
            $created = Post::create([
                'user_id' => $viewer->id,
                'body' => $body,
                'media_image' => $image,
                'media_video' => $video,
                'visibility' => $pageId ? 'public' : ($validated['visibility'] ?? $defaultVis),
                'moderation_status' => $moderationStatus,
                'page_id' => $pageId,
                'group_id' => $groupId,
            ]);

            if ($pageId) {
                PagePost::create([
                    'page_id' => $pageId,
                    'post_id' => $created->id,
                    'posted_by_user_id' => $viewer->id,
                    'is_pinned' => false,
                ]);
            }

            if ($groupId) {
                GroupPost::create([
                    'group_id' => $groupId,
                    'post_id' => $created->id,
                    'user_id' => $viewer->id,
                ]);
            }

            return $created;
        });

        if (!empty($aiCheck['flagged']) && in_array($aiAction, ['hide_and_report', 'report_only'], true)) {
            \App\Report::create([
                'reporter_id' => $viewer->id,
                'target_type' => 'post',
                'target_id' => $post->id,
                'page_id' => $pageId,
                'group_id' => $groupId,
                'reason' => 'AI Auto-Moderation: ' . ($aiCheck['reason'] ?? 'Flagged content'),
                'details' => 'Categories: ' . implode(', ', $aiCheck['categories'] ?? []),
                'status' => 'new',
            ]);
            \App\Services\AuditService::recordModeration(
                $viewer->id,
                'post',
                $post->id,
                $aiAction === 'hide_and_report' ? 'auto_ai_hide' : 'auto_ai_report',
                'platform',
                null,
                $aiCheck['reason'] ?? null
            );
        }

        if ($group && (int) $group->owner_id !== (int) $viewer->id) {
            NotificationService::notify(
                (int) $group->owner_id,
                (int) $viewer->id,
                'group_post_interaction',
                'group',
                (int) $group->id,
                ['post_id' => (int) $post->id, 'group_name' => $group->name, 'action' => $moderationStatus === 'pending' ? 'pending_post' : 'new_post']
            );
        }

        $post->load(['user', 'page', 'group', 'sharedPost.user']);
        $post->loadCount(['likes', 'comments', 'shares']);

        return response()->json([
            'post' => SocialSerializer::post($post, $viewer, [], []),
            'pending_approval' => $moderationStatus === 'pending',
        ], 201);
    }

    public function update(Request $request, $postId)
    {
        $viewer = $request->user();
        $post = Post::with(['page', 'group'])->findOrFail($postId);

        $serialized = SocialSerializer::post($post, $viewer);
        if (!$serialized['can_edit'] && !$viewer->isPlatformModerator()) {
            return response()->json(['message' => 'Forbidden'], 403);
        }

        $validated = $request->validate([
            'body' => 'nullable|string|max:5000',
            'visibility' => 'nullable|in:public,friends',
        ]);

        if ($request->exists('body')) {
            $newBody = trim((string) ($validated['body'] ?? ''));
            $bannedTerm = PlatformSettingService::matchedBannedWord($newBody);
            if ($bannedTerm !== null && PlatformSettingService::getBool('block_banned_words', true)) {
                return response()->json(['message' => "Content contains a restricted term: {$bannedTerm}"], 422);
            }
            $post->body = $newBody;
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

        if ($post->page_id && PageBlockedUser::where('page_id', $post->page_id)->where('user_id', $viewer->id)->exists()) {
            return response()->json(['message' => 'You are blocked from interacting with this Page.'], 403);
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

    public function toggleSave(Request $request, $postId)
    {
        $viewer = $request->user();
        $post = Post::findOrFail($postId);

        if (!self::canViewPost($post, $viewer)) {
            return response()->json(['message' => 'Forbidden'], 403);
        }

        $existing = SavedPost::where('user_id', $viewer->id)->where('post_id', $post->id)->first();
        if ($existing) {
            $existing->delete();
            $saved = false;
        } else {
            SavedPost::create(['user_id' => $viewer->id, 'post_id' => $post->id]);
            $saved = true;
        }

        return response()->json(['saved_by_me' => $saved]);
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
            'moderation_status' => 'approved',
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
            'post' => SocialSerializer::post($sharedPost, $viewer, [], []),
            'original_shares_count' => Post::where('shared_post_id', $rootPostId)->count(),
        ], 201);
    }
}
