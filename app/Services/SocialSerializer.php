<?php

namespace App\Services;

use App\AppNotification;
use App\Comment;
use App\FriendRequest;
use App\Friendship;
use App\Group;
use App\GroupMember;
use App\Page;
use App\Post;
use App\SavedPost;
use App\User;
use App\UserBlock;

class SocialSerializer
{
    public static function friendshipState(?User $viewer, int $targetUserId): array
    {
        if (!$viewer) {
            return ['status' => 'guest', 'request_id' => null, 'is_blocked' => false];
        }
        if ((int) $viewer->id === $targetUserId) {
            return ['status' => 'self', 'request_id' => null, 'is_blocked' => false];
        }

        $isBlockedByMe = UserBlock::where('blocker_id', $viewer->id)
            ->where('blocked_id', $targetUserId)
            ->exists();

        if ($isBlockedByMe) {
            return ['status' => 'blocked_by_me', 'request_id' => null, 'is_blocked' => true];
        }

        $blockedMe = UserBlock::where('blocker_id', $targetUserId)
            ->where('blocked_id', $viewer->id)
            ->exists();

        if ($blockedMe) {
            return ['status' => 'blocked_me', 'request_id' => null, 'is_blocked' => true];
        }

        $isFriend = Friendship::where('user_id', $viewer->id)
            ->where('friend_id', $targetUserId)
            ->exists();

        if ($isFriend) {
            return ['status' => 'friends', 'request_id' => null, 'is_blocked' => false];
        }

        $outgoing = FriendRequest::where('sender_id', $viewer->id)
            ->where('receiver_id', $targetUserId)
            ->where('status', 'pending')
            ->first();

        if ($outgoing) {
            return ['status' => 'outgoing_pending', 'request_id' => (int) $outgoing->id, 'is_blocked' => false];
        }

        $incoming = FriendRequest::where('sender_id', $targetUserId)
            ->where('receiver_id', $viewer->id)
            ->where('status', 'pending')
            ->first();

        if ($incoming) {
            return ['status' => 'incoming_pending', 'request_id' => (int) $incoming->id, 'is_blocked' => false];
        }

        return ['status' => 'none', 'request_id' => null, 'is_blocked' => false];
    }

    public static function post(Post $post, ?User $viewer = null, array $likedPostIds = null, array $savedPostIds = null): array
    {
        $likedByMe = !$viewer ? false : ($likedPostIds !== null
            ? in_array((int) $post->id, $likedPostIds, true)
            : $post->likes()->where('user_id', $viewer->id)->exists());

        $savedByMe = !$viewer ? false : ($savedPostIds !== null
            ? in_array((int) $post->id, $savedPostIds, true)
            : SavedPost::where('user_id', $viewer->id)->where('post_id', $post->id)->exists());

        $canEdit = $viewer ? ((int) $post->user_id === (int) $viewer->id) : false;
        $canDelete = $viewer ? ($canEdit || $viewer->isPlatformModerator()) : false;

        if ($post->page_id) {
            $page = $post->relationLoaded('page') ? $post->page : Page::find($post->page_id);
            if ($page && RbacService::canManagePage($viewer, $page, 'publish')) {
                $canEdit = true;
                $canDelete = true;
            }
        }
        if ($post->group_id) {
            $group = $post->relationLoaded('group') ? $post->group : Group::find($post->group_id);
            if ($group && RbacService::canManageGroup($viewer, $group, 'posts')) {
                $canDelete = true;
            }
        }

        $shared = null;
        if ($post->shared_post_id) {
            $orig = $post->relationLoaded('sharedPost') ? $post->sharedPost : Post::with(['user', 'page', 'group'])->find($post->shared_post_id);
            if ($orig && ($orig->moderation_status ?: 'approved') === 'approved') {
                $shared = [
                    'id' => (int) $orig->id,
                    'body' => $orig->body,
                    'image' => $orig->resolvedImage(),
                    'video' => $orig->media_video,
                    'created_at' => $orig->created_at ? $orig->created_at->toIso8601String() : null,
                    'author' => $orig->user ? $orig->user->toSummaryArray() : null,
                    'page' => $orig->page ? [
                        'id' => (int) $orig->page->id,
                        'name' => $orig->page->name,
                        'avatar' => $orig->page->avatar,
                    ] : null,
                    'group' => $orig->group ? [
                        'id' => (int) $orig->group->id,
                        'name' => $orig->group->name,
                    ] : null,
                ];
            }
        }

        return [
            'id' => (int) $post->id,
            'body' => (string) ($post->body ?? ''),
            'image' => $post->resolvedImage(),
            'video' => $post->media_video,
            'visibility' => $post->visibility ?: 'public',
            'moderation_status' => $post->moderation_status ?: 'approved',
            'is_pinned' => (bool) $post->is_pinned,
            'comments_locked' => (bool) $post->comments_locked,
            'shared_post_id' => $post->shared_post_id ? (int) $post->shared_post_id : null,
            'shared_post' => $shared,
            'author' => $post->user ? $post->user->toSummaryArray() : null,
            'page' => $post->page ? [
                'id' => (int) $post->page->id,
                'name' => $post->page->name,
                'slug' => $post->page->slug,
                'avatar' => $post->page->avatar,
                'owner_id' => (int) $post->page->owner_id,
            ] : null,
            'group' => $post->group ? [
                'id' => (int) $post->group->id,
                'name' => $post->group->name,
                'slug' => $post->group->slug,
                'privacy' => $post->group->privacy,
                'avatar' => $post->group->avatar,
            ] : null,
            'likes_count' => isset($post->likes_count) ? (int) $post->likes_count : $post->likes()->count(),
            'comments_count' => isset($post->comments_count) ? (int) $post->comments_count : $post->comments()->where('is_hidden', false)->count(),
            'shares_count' => isset($post->shares_count) ? (int) $post->shares_count : $post->shares()->count(),
            'liked_by_me' => $likedByMe,
            'saved_by_me' => $savedByMe,
            'can_edit' => $canEdit,
            'can_delete' => $canDelete,
            'edited_at' => $post->edited_at ? $post->edited_at->toIso8601String() : null,
            'created_at' => $post->created_at ? $post->created_at->toIso8601String() : null,
        ];
    }

    public static function comment(Comment $comment, User $viewer, array $likedCommentIds = [], int $postOwnerId = 0): array
    {
        $isOwner = (int) $comment->user_id === (int) $viewer->id;
        $canDelete = $isOwner || ((int) $viewer->id === $postOwnerId) || $viewer->isPlatformModerator();

        $replies = [];
        if ($comment->relationLoaded('replies')) {
            foreach ($comment->replies as $reply) {
                if (!$reply->is_hidden || $viewer->isPlatformModerator() || (int) $reply->user_id === (int) $viewer->id) {
                    $replies[] = self::comment($reply, $viewer, $likedCommentIds, $postOwnerId);
                }
            }
        }

        return [
            'id' => (int) $comment->id,
            'post_id' => (int) $comment->post_id,
            'parent_id' => $comment->parent_id ? (int) $comment->parent_id : null,
            'body' => $comment->body,
            'is_hidden' => (bool) $comment->is_hidden,
            'author' => $comment->user ? $comment->user->toSummaryArray() : null,
            'likes_count' => isset($comment->likes_count) ? (int) $comment->likes_count : $comment->likes()->count(),
            'liked_by_me' => in_array((int) $comment->id, $likedCommentIds, true),
            'can_edit' => $isOwner,
            'can_delete' => $canDelete,
            'edited_at' => $comment->edited_at ? $comment->edited_at->toIso8601String() : null,
            'created_at' => $comment->created_at ? $comment->created_at->toIso8601String() : null,
            'replies' => $replies,
        ];
    }

    public static function page(Page $page, ?User $viewer = null, ?array $followedPageIds = null): array
    {
        $isFollowing = !$viewer ? false : ($followedPageIds !== null
            ? in_array((int) $page->id, $followedPageIds, true)
            : $page->followers()->where('user_id', $viewer->id)->exists());

        $myRole = RbacService::pageRole($viewer, $page);

        return [
            'id' => (int) $page->id,
            'owner_id' => (int) $page->owner_id,
            'owner' => $page->relationLoaded('owner') && $page->owner ? $page->owner->toSummaryArray() : null,
            'name' => $page->name,
            'slug' => $page->slug,
            'category' => $page->category,
            'description' => $page->description,
            'avatar' => $page->avatar,
            'cover' => $page->cover,
            'status' => $page->status ?: 'active',
            'contact_email' => $page->contact_email,
            'contact_phone' => $page->contact_phone,
            'website' => $page->website,
            'followers_count' => isset($page->followers_count) ? (int) $page->followers_count : $page->followers()->count(),
            'posts_count' => isset($page->posts_count) ? (int) $page->posts_count : $page->posts()->count(),
            'is_following' => $isFollowing,
            'is_owner' => $viewer ? ((int) $page->owner_id === (int) $viewer->id) : false,
            'my_role' => $myRole,
            'can_manage' => RbacService::canManagePage($viewer, $page, 'view'),
            'can_publish' => RbacService::canManagePage($viewer, $page, 'publish'),
            'created_at' => $page->created_at ? $page->created_at->toIso8601String() : null,
        ];
    }

    public static function group(Group $group, ?User $viewer = null, ?GroupMember $membership = null): array
    {
        if ($viewer && $membership === null) {
            $membership = GroupMember::where('group_id', $group->id)
                ->where('user_id', $viewer->id)
                ->first();
        }

        $isOwner = $viewer ? ((int) $group->owner_id === (int) $viewer->id) : false;
        $myRole = RbacService::groupRole($viewer, $group);
        $memberStatus = $isOwner ? 'approved' : ($membership ? $membership->status : null);
        $canManage = RbacService::canManageGroup($viewer, $group, 'view');

        $approvedCount = isset($group->approved_members_count)
            ? (int) $group->approved_members_count
            : GroupMember::where('group_id', $group->id)->where('status', 'approved')->count();

        return [
            'id' => (int) $group->id,
            'owner_id' => (int) $group->owner_id,
            'owner' => $group->relationLoaded('owner') && $group->owner ? $group->owner->toSummaryArray() : null,
            'name' => $group->name,
            'slug' => $group->slug,
            'privacy' => $group->privacy ?: 'public',
            'status' => $group->status ?: 'active',
            'require_post_approval' => (bool) $group->require_post_approval,
            'description' => $group->description,
            'avatar' => $group->avatar,
            'cover' => $group->cover,
            'members_count' => $approvedCount,
            'membership_status' => $memberStatus,
            'membership_role' => $myRole,
            'is_owner' => $isOwner,
            'is_admin' => $canManage,
            'can_manage' => $canManage,
            'created_at' => $group->created_at ? $group->created_at->toIso8601String() : null,
        ];
    }

    public static function notification(AppNotification $n): array
    {
        return [
            'id' => (int) $n->id,
            'type' => $n->type,
            'target_type' => $n->target_type,
            'target_id' => $n->target_id ? (int) $n->target_id : null,
            'data' => $n->decodedData(),
            'actor' => $n->actor ? $n->actor->toSummaryArray() : null,
            'is_read' => $n->read_at !== null,
            'read_at' => $n->read_at ? $n->read_at->toIso8601String() : null,
            'created_at' => $n->created_at ? $n->created_at->toIso8601String() : null,
        ];
    }
}
