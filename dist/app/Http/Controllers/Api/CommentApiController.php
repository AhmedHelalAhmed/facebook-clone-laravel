<?php

namespace App\Http\Controllers\Api;

use App\Comment;
use App\CommentLike;
use App\Http\Controllers\Controller;
use App\Post;
use App\Services\NotificationService;
use App\Services\SocialSerializer;
use Illuminate\Http\Request;

class CommentApiController extends Controller
{
    public function index(Request $request, $postId)
    {
        $viewer = $request->user();
        $post = Post::with(['group'])->findOrFail($postId);

        if (!PostApiController::canViewPost($post, $viewer)) {
            return response()->json(['message' => 'Forbidden'], 403);
        }

        $comments = Comment::with([
            'user',
            'replies' => function ($q) {
                $q->with('user')->withCount('likes')->orderBy('created_at', 'asc')->orderBy('id', 'asc');
            },
        ])
            ->withCount('likes')
            ->where('post_id', $post->id)
            ->whereNull('parent_id')
            ->orderBy('created_at', 'asc')
            ->orderBy('id', 'asc')
            ->get();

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
            ->map(function ($id) {
                return (int) $id;
            })
            ->all();

        return response()->json([
            'comments' => $comments->map(function (Comment $c) use ($viewer, $likedCommentIds, $post) {
                return SocialSerializer::comment($c, $viewer, $likedCommentIds, (int) $post->user_id);
            })->values(),
            'comments_count' => Comment::where('post_id', $post->id)->count(),
        ]);
    }

    public function store(Request $request, $postId)
    {
        $viewer = $request->user();
        $post = Post::with(['page', 'group'])->findOrFail($postId);

        if (!PostApiController::canViewPost($post, $viewer)) {
            return response()->json(['message' => 'Forbidden'], 403);
        }

        $validated = $request->validate([
            'body' => 'required|string|max:2000',
            'parent_id' => 'nullable|integer|exists:comments,id',
        ]);

        $parentId = null;
        $parentComment = null;
        if (!empty($validated['parent_id'])) {
            $parentComment = Comment::where('id', $validated['parent_id'])
                ->where('post_id', $post->id)
                ->firstOrFail();
            // Keep replies nested cleanly under top-level thread comment
            $parentId = $parentComment->parent_id ?: $parentComment->id;
        }

        $comment = Comment::create([
            'post_id' => $post->id,
            'user_id' => $viewer->id,
            'parent_id' => $parentId,
            'body' => trim($validated['body']),
        ]);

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
            'comments_count' => Comment::where('post_id', $post->id)->count(),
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
        $comment = Comment::with('post')->findOrFail($commentId);

        $isPostOwner = $comment->post && ((int) $comment->post->user_id === (int) $viewer->id);
        if ((int) $comment->user_id !== (int) $viewer->id && !$isPostOwner) {
            return response()->json(['message' => 'Forbidden'], 403);
        }

        $postId = (int) $comment->post_id;
        $comment->delete();

        return response()->json([
            'deleted' => true,
            'comments_count' => Comment::where('post_id', $postId)->count(),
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
