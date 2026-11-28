<?php

namespace App\Http\Controllers\Api;

use App\Comment;
use App\Group;
use App\Http\Controllers\Controller;
use App\Page;
use App\Post;
use App\Report;
use App\User;
use Illuminate\Http\Request;

class ReportApiController extends Controller
{
    public function store(Request $request)
    {
        $viewer = $request->user();

        $validated = $request->validate([
            'target_type' => 'required|in:post,comment,user,page,group',
            'target_id' => 'required|integer|min:1',
            'reason' => 'required|string|max:160',
            'details' => 'nullable|string|max:2000',
        ]);

        $type = $validated['target_type'];
        $targetId = (int) $validated['target_id'];
        $pageId = null;
        $groupId = null;

        if ($type === 'post') {
            $post = Post::findOrFail($targetId);
            $pageId = $post->page_id;
            $groupId = $post->group_id;
        } elseif ($type === 'comment') {
            $comment = Comment::with('post')->findOrFail($targetId);
            if ($comment->post) {
                $pageId = $comment->post->page_id;
                $groupId = $comment->post->group_id;
            }
        } elseif ($type === 'user') {
            User::findOrFail($targetId);
            if ($targetId === (int) $viewer->id) {
                return response()->json(['message' => 'Cannot report your own account.'], 422);
            }
        } elseif ($type === 'page') {
            $page = Page::findOrFail($targetId);
            $pageId = $page->id;
        } elseif ($type === 'group') {
            $group = Group::findOrFail($targetId);
            $groupId = $group->id;
        }

        $report = Report::create([
            'reporter_id' => $viewer->id,
            'target_type' => $type,
            'target_id' => $targetId,
            'page_id' => $pageId,
            'group_id' => $groupId,
            'reason' => trim($validated['reason']),
            'details' => isset($validated['details']) ? trim($validated['details']) : null,
            'status' => 'new',
        ]);

        return response()->json([
            'report' => self::serializeReport($report),
        ], 201);
    }

    public function mine(Request $request)
    {
        $viewer = $request->user();
        $reports = Report::with('reviewer')
            ->where('reporter_id', $viewer->id)
            ->orderBy('created_at', 'desc')
            ->limit(100)
            ->get();

        return response()->json([
            'reports' => $reports->map(function (Report $r) {
                return self::serializeReport($r, false);
            })->values(),
        ]);
    }

    public static function serializeReport(Report $r, bool $includeAdminNotes = true): array
    {
        $targetSummary = self::resolveTargetSummary($r->target_type, (int) $r->target_id);

        return [
            'id' => (int) $r->id,
            'target_type' => $r->target_type,
            'target_id' => (int) $r->target_id,
            'target_summary' => $targetSummary,
            'page_id' => $r->page_id ? (int) $r->page_id : null,
            'group_id' => $r->group_id ? (int) $r->group_id : null,
            'reason' => $r->reason,
            'details' => $r->details,
            'status' => $r->status ?: 'new',
            'admin_notes' => $includeAdminNotes ? $r->admin_notes : null,
            'resolution' => $r->resolution,
            'reporter' => $r->relationLoaded('reporter') && $r->reporter ? $r->reporter->toSummaryArray() : null,
            'reviewer' => $r->relationLoaded('reviewer') && $r->reviewer ? $r->reviewer->toSummaryArray() : null,
            'reviewed_at' => $r->reviewed_at ? $r->reviewed_at->toIso8601String() : null,
            'created_at' => $r->created_at ? $r->created_at->toIso8601String() : null,
        ];
    }

    public static function resolveTargetSummary(string $type, int $id): array
    {
        if ($type === 'post') {
            $p = Post::with('user')->find($id);
            return $p ? [
                'exists' => true,
                'title' => mb_substr($p->body ?: '[Media Post #' . $p->id . ']', 0, 120),
                'image' => $p->resolvedImage(),
                'video' => $p->media_video,
                'moderation_status' => $p->moderation_status ?: 'approved',
                'owner_name' => $p->user ? $p->user->name : null,
            ] : ['exists' => false, 'title' => 'Deleted Post #' . $id];
        }
        if ($type === 'comment') {
            $c = Comment::with('user')->find($id);
            return $c ? [
                'exists' => true,
                'title' => mb_substr($c->body, 0, 120),
                'is_hidden' => (bool) $c->is_hidden,
                'post_id' => (int) $c->post_id,
                'owner_name' => $c->user ? $c->user->name : null,
            ] : ['exists' => false, 'title' => 'Deleted Comment #' . $id];
        }
        if ($type === 'user') {
            $u = User::find($id);
            return $u ? [
                'exists' => true,
                'title' => $u->name,
                'status' => $u->effectiveStatus(),
            ] : ['exists' => false, 'title' => 'Deleted User #' . $id];
        }
        if ($type === 'page') {
            $pg = Page::find($id);
            return $pg ? [
                'exists' => true,
                'title' => $pg->name,
                'status' => $pg->status ?: 'active',
            ] : ['exists' => false, 'title' => 'Deleted Page #' . $id];
        }
        if ($type === 'group') {
            $gr = Group::find($id);
            return $gr ? [
                'exists' => true,
                'title' => $gr->name,
                'status' => $gr->status ?: 'active',
            ] : ['exists' => false, 'title' => 'Deleted Group #' . $id];
        }
        return ['exists' => false, 'title' => $type . ' #' . $id];
    }
}
