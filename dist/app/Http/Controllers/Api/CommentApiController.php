<?php

namespace App\Http\Controllers\Api;

use App\Comment;
use App\CommentLike;
use App\Http\Controllers\Controller;
use App\PageBlockedUser;
use App\Post;
use App\Services\NotificationService;
use App\Services\PlatformSettingService;
use App\Services\RbacService;
use App\Services\SocialSerializer;
use Illuminate\Http\Request;

class CommentApiController extends Controller
{
    public function index(Request $request, $postId)
    {
        $viewer = $request->user();
        $post = Post::with(['group', 'page'])->findOrFail($postId);

        if (!PostApiController::canViewPost($post, $viewer)) {
            return response()->json(['message' => 'Forbidden'], 403);
        }

        $canSeeHidden = $viewer->isPlatformModerator()
            || ($post->page && RbacService::canManagePage($viewer, $post->page, 'moderate'))
            || ($post->group && RbacService::canManageGroup($viewer, $post->group, 'posts'));

        $commentsQuery = Comment::with([
            'user',
            'replies' => function ($q) use ($canSeeHidden, $viewer) {
                $q->with('user')->withCount('likes')->orderBy('created_at', 'asc')->orderBy('id', 'asc');
                if (!$canSeeHidden) {
                    $q->where(function ($sub) use ($viewer) {
                        $sub->where('is_hidden', false)->orWhere('user_id', $viewer->id);
                    });
                }
            },
        ])
            ->withCount('likes')
            ->where('post_id', $post->id)
            ->whereNull('parent_id')
            ->orderBy('created_at', 'asc')
            ->orderBy('id', 'asc');

        if (!$canSeeHidden) {
            $commentsQuery->where(function ($sub) use ($viewer) {
                $sub->where('is_hidden', false)->orWhere('user_id', $viewer->id);
            });
        }

        $comments = $commentsQuery->get();

        $allCommentIds = [];
        foreach ($comments as $c) {
            $allCommentIds[] = (int) $c->id;
            foreach ($c->replies as $r) {
                $allCommentIds[] = (int) $r->id;
            }
        }

        $likedCommentIds = empty($allCommentIds) ? [] : CommentLike::where('user_id', $viewer->id)
            ->whereIn('comment_id', $allCommentIds)
            ->pluck('comment_id')
            ->map('intval')
            ->all();

        return response()->json([
            'comments' => $comments->map(function (Comment $c) use ($viewer, $likedCommentIds, $post) {
                return SocialSerializer::comment($c, $viewer, $likedCommentIds, (int) $post->user_id);
            })->values(),
            'comments_count' => Comment::where('post_id', $post->id)->where('is_hidden', false)->count(),
            'comments_locked' => (bool) $post->comments_locked,
        ]);
    }

    public function store(Request $request, $postId)
    {
        $viewer = $request->user();
        $post = Post::with(['page', 'group'])->findOrFail($postId);

        if (!PostApiController::canViewPost($post, $viewer)) {
            return response()->json(['message' => 'Forbidden'], 403);
        }

        if ($post->comments_locked && !$viewer->isPlatformModerator() && !($post->group && RbacService::canManageGroup($viewer, $post->group, 'posts'))) {
            return response()->json(['message' => 'Comments are locked on this post.'], 403);
        }

        if ($post->page_id && PageBlockedUser::where('page_id', $post->page_id)->where('user_id', $viewer->id)->exists()) {
            return response()->json(['message' => 'You are blocked from commenting on this Page.'], 403);
        }

        $validated = $request->validate([
            'body' => 'required|string|max:2000',
            'parent_id' => 'nullable|integer|exists:comments,id',
        ]);

        $body = trim($validated['body']);
        $bannedTerm = PlatformSettingService::matchedBannedWord($body);
        if ($bannedTerm !== null && PlatformSettingService::getBool('block_banned_words', true)) {
            return response()->json(['message' => "Comment contains a restricted term: {$bannedTerm}"], 422);
        }

        $aiCheck = PlatformSettingService::getBool('ai_moderation_enabled', true)
            ? \App\Services\OpenRouterAiService::inspectContent($body, 'comment')
            : ['flagged' => false];

        $aiAction = PlatformSettingService::get('ai_moderation_action', 'block');
        if (!empty($aiCheck['flagged']) && $aiAction === 'block') {
            \App\Services\AuditService::recordModeration($viewer->id, 'comment', 0, 'auto_ai_block', 'platform', null, $aiCheck['reason'] ?? 'AI blocked comment');
            return response()->json([
                'message' => '🛡️ نظام الحماية الذكي: ' . ($aiCheck['reason'] ?: 'تم منع التعليق لاحتوائه على كلام بذيء أو محتوى محظور.'),
            ], 422);
        }

        $parentId = null;
        $parentComment = null;
        if (!empty($validated['parent_id'])) {
            $parentComment = Comment::where('id', $validated['parent_id'])
                ->where('post_id', $post->id)
                ->firstOrFail();
            $parentId = $parentComment->parent_id ?: $parentComment->id;
        }

        $autoHidden = !empty($aiCheck['flagged']) && $aiAction === 'hide_and_report';

        $comment = Comment::create([
            'post_id' => $post->id,
            'user_id' => $viewer->id,
            'parent_id' => $parentId,
            'body' => $body,
            'is_hidden' => $autoHidden,
        ]);

        if (!empty($aiCheck['flagged']) && in_array($aiAction, ['hide_and_report', 'report_only'], true)) {
            \App\Report::create([
                'reporter_id' => $viewer->id,
                'target_type' => 'comment',
                'target_id' => $comment->id,
                'page_id' => $post->page_id,
                'group_id' => $post->group_id,
                'reason' => 'AI Auto-Moderation: ' . ($aiCheck['reason'] ?? 'Flagged comment'),
                'status' => 'new',
            ]);
            \App\Services\AuditService::recordModeration(
                $viewer->id,
                'comment',
                $comment->id,
                $autoHidden ? 'auto_ai_hide' : 'auto_ai_report',
                'platform',
                null,
                $aiCheck['reason'] ?? null
            );
        }

        if ($parentComment) {
            NotificationService::notify(
                (int) $parentComment->user_id,
                (int) $viewer->id,
                'comment_reply',
                'post',
                (int) $post->id,
                [
                    'post_id' => (int) $post->id,
                    'comment_id' => (int) $comment->id,
                    'excerpt' => mb_substr($comment->body, 0, 80),
                ]
            );
        }

        if (!$parentComment || (int) $parentComment->user_id !== (int) $post->user_id) {
            $notifType = $post->page_id
                ? 'page_post_interaction'
                : ($post->group_id ? 'group_post_interaction' : 'post_comment');

            NotificationService::notify(
                (int) $post->user_id,
                (int) $viewer->id,
                $notifType,
                'post',
                (int) $post->id,
                [
                    'post_id' => (int) $post->id,
                    'comment_id' => (int) $comment->id,
                    'page_id' => $post->page_id ? (int) $post->page_id : null,
                    'group_id' => $post->group_id ? (int) $post->group_id : null,
                    'action' => 'comment',
                    'excerpt' => mb_substr($comment->body, 0, 80),
                ]
            );
        }

        $comment->load(['user', 'replies']);
        $comment->loadCount('likes');

        return response()->json([
            'comment' => SocialSerializer::comment($comment, $viewer, [], (int) $post->user_id),
            'comments_count' => Comment::where('post_id', $post->id)->where('is_hidden', false)->count(),
        ], 201);
    }

    public function update(Request $request, $commentId)
    {
        $viewer = $request->user();
        $comment = Comment::with('post')->findOrFail($commentId);

        if ((int) $comment->user_id !== (int) $viewer->id) {
            return response()->json(['message' => 'Forbidden'], 403);
        }

        $validated = $request->validate([
            'body' => 'required|string|max:2000',
        ]);

        $comment->body = trim($validated['body']);
        $comment->edited_at = now();
        $comment->save();

        $comment->load(['user', 'replies.user']);
        $comment->loadCount('likes');

        $liked = CommentLike::where('comment_id', $comment->id)->where('user_id', $viewer->id)->exists();

        return response()->json([
            'comment' => SocialSerializer::comment(
                $comment,
                $viewer,
                $liked ? [(int) $comment->id] : [],
                $comment->post ? (int) $comment->post->user_id : 0
            ),
        ]);
    }

    public function destroy(Request $request, $commentId)
    {
        $viewer = $request->user();
        $comment = Comment::with(['post.page', 'post.group'])->findOrFail($commentId);

        $isPostOwner = $comment->post && ((int) $comment->post->user_id === (int) $viewer->id);
        $canModeratePage = $comment->post && $comment->post->page && RbacService::canManagePage($viewer, $comment->post->page, 'moderate');
        $canModerateGroup = $comment->post && $comment->post->group && RbacService::canManageGroup($viewer, $comment->post->group, 'posts');

        if ((int) $comment->user_id !== (int) $viewer->id && !$isPostOwner && !$canModeratePage && !$canModerateGroup && !$viewer->isPlatformModerator()) {
            return response()->json(['message' => 'Forbidden'], 403);
        }

        $postId = (int) $comment->post_id;
        $comment->delete();

        return response()->json([
            'deleted' => true,
            'comments_count' => Comment::where('post_id', $postId)->where('is_hidden', false)->count(),
        ]);
    }

    public function toggleLike(Request $request, $commentId)
    {
        $viewer = $request->user();
        $comment = Comment::with('post.group')->findOrFail($commentId);

        if ($comment->post && !PostApiController::canViewPost($comment->post, $viewer)) {
            return response()->json(['message' => 'Forbidden'], 403);
        }

        $existing = CommentLike::where('comment_id', $comment->id)
            ->where('user_id', $viewer->id)
            ->first();

        if ($existing) {
            $existing->delete();
            $liked = false;
        } else {
            CommentLike::create([
                'comment_id' => $comment->id,
                'user_id' => $viewer->id,
            ]);
            $liked = true;

            NotificationService::notify(
                (int) $comment->user_id,
                (int) $viewer->id,
                'comment_like',
                'post',
                (int) $comment->post_id,
                ['post_id' => (int) $comment->post_id, 'comment_id' => (int) $comment->id]
            );
        }

        return response()->json([
            'liked_by_me' => $liked,
            'likes_count' => CommentLike::where('comment_id', $comment->id)->count(),
        ]);
    }
}
