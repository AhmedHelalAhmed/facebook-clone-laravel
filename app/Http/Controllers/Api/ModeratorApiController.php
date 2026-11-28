<?php

namespace App\Http\Controllers\Api;

use App\Comment;
use App\Http\Controllers\Controller;
use App\ModerationAction;
use App\Post;
use App\Report;
use App\Services\AuditService;
use Illuminate\Http\Request;

class ModeratorApiController extends Controller
{
    public function overview(Request $request)
    {
        $newReports = Report::where('status', 'new')->count();
        $inReviewReports = Report::where('status', 'in_review')->count();
        $resolvedToday = Report::where('status', 'resolved')->where('reviewed_at', '>=', now()->startOfDay())->count();
        $hiddenPosts = Post::whereIn('moderation_status', ['hidden', 'suspended'])->count();
        $hiddenComments = Comment::where('is_hidden', true)->count();

        $openCases = Report::with(['reporter'])
            ->whereIn('status', ['new', 'in_review'])
            ->orderBy('created_at', 'desc')
            ->limit(15)
            ->get()
            ->map(function (Report $r) {
                return ReportApiController::serializeReport($r, true);
            })->values();

        $recentActions = ModerationAction::with('actor')
            ->orderBy('created_at', 'desc')
            ->limit(15)
            ->get()
            ->map(function (ModerationAction $ma) {
                return [
                    'id' => (int) $ma->id,
                    'actor' => $ma->actor ? $ma->actor->name : null,
                    'target_type' => $ma->target_type,
                    'target_id' => (int) $ma->target_id,
                    'action_type' => $ma->action_type,
                    'reason' => $ma->reason,
                    'notes' => $ma->notes,
                    'created_at' => $ma->created_at ? $ma->created_at->toIso8601String() : null,
                ];
            })->values();

        return response()->json([
            'metrics' => [
                'new_reports' => $newReports,
                'in_review_reports' => $inReviewReports,
                'resolved_today' => $resolvedToday,
                'hidden_posts' => $hiddenPosts,
                'hidden_comments' => $hiddenComments,
            ],
            'open_cases' => $openCases,
            'recent_actions' => $recentActions,
        ]);
    }

    public function reports(Request $request)
    {
        $status = (string) $request->query('status', '');
        $query = Report::with(['reporter', 'reviewer']);
        if ($status !== '') {
            $query->where('status', $status);
        }

        $reports = $query->orderBy('created_at', 'desc')->limit(80)->get()->map(function (Report $r) {
            return ReportApiController::serializeReport($r, true);
        })->values();

        return response()->json(['reports' => $reports]);
    }

    public function handleReport(Request $request, $reportId)
    {
        $actor = $request->user();
        $report = Report::findOrFail($reportId);

        $validated = $request->validate([
            'status' => 'required|in:in_review,resolved,rejected',
            'admin_notes' => 'nullable|string|max:2000',
            'resolution' => 'nullable|string|max:1000',
            'content_action' => 'nullable|in:none,hide,suspend_review,unhide',
        ]);

        $report->status = $validated['status'];
        if ($request->exists('admin_notes')) {
            $report->admin_notes = $validated['admin_notes'];
        }
        if ($request->exists('resolution')) {
            $report->resolution = $validated['resolution'];
        }
        $report->reviewed_by = $actor->id;
        $report->reviewed_at = now();
        $report->save();

        $cAction = $validated['content_action'] ?? 'none';
        if ($cAction !== 'none') {
            if ($report->target_type === 'post') {
                $post = Post::find($report->target_id);
                if ($post) {
                    $post->moderation_status = $cAction === 'unhide'
                        ? 'approved'
                        : ($cAction === 'suspend_review' ? 'suspended' : 'hidden');
                    $post->save();
                }
            } elseif ($report->target_type === 'comment') {
                $comment = Comment::find($report->target_id);
                if ($comment) {
                    $comment->is_hidden = $cAction !== 'unhide';
                    $comment->save();
                }
            }

            AuditService::recordModeration(
                $actor->id,
                $report->target_type,
                (int) $report->target_id,
                $cAction,
                'platform',
                (int) $report->id,
                $report->reason,
                $report->admin_notes
            );
        }

        AuditService::log($actor->id, 'moderator.report_handled', 'report', $report->id, 'platform', null, [
            'status' => $report->status,
            'content_action' => $cAction,
        ], $report->admin_notes, $request);

        $report->load(['reporter', 'reviewer']);
        return response()->json(['report' => ReportApiController::serializeReport($report, true)]);
    }

    public function content(Request $request)
    {
        $type = (string) $request->query('type', 'posts'); // posts, comments
        $status = (string) $request->query('status', '');

        if ($type === 'comments') {
            $cQuery = Comment::with(['user', 'post']);
            if ($status === 'hidden') {
                $cQuery->where('is_hidden', true);
            }
            $items = $cQuery->orderBy('created_at', 'desc')->limit(60)->get()->map(function (Comment $c) {
                return [
                    'id' => (int) $c->id,
                    'post_id' => (int) $c->post_id,
                    'body' => $c->body,
                    'is_hidden' => (bool) $c->is_hidden,
                    'author' => $c->user ? $c->user->toSummaryArray() : null,
                    'created_at' => $c->created_at ? $c->created_at->toIso8601String() : null,
                ];
            })->values();
            return response()->json(['items' => $items]);
        }

        $pQuery = Post::with(['user', 'page', 'group']);
        if ($status !== '') {
            $pQuery->where('moderation_status', $status);
        }

        $items = $pQuery->orderBy('created_at', 'desc')->limit(60)->get()->map(function (Post $p) {
            return [
                'id' => (int) $p->id,
                'body' => $p->body,
                'image' => $p->resolvedImage(),
                'video' => $p->media_video,
                'moderation_status' => $p->moderation_status ?: 'approved',
                'author' => $p->user ? $p->user->toSummaryArray() : null,
                'created_at' => $p->created_at ? $p->created_at->toIso8601String() : null,
            ];
        })->values();

        return response()->json(['items' => $items]);
    }

    public function moderateContent(Request $request)
    {
        $actor = $request->user();

        $validated = $request->validate([
            'target_type' => 'required|in:post,comment',
            'target_id' => 'required|integer|min:1',
            'action' => 'required|in:hide,suspend_review,unhide',
            'notes' => 'nullable|string|max:1000',
        ]);

        $id = (int) $validated['target_id'];
        $action = $validated['action'];

        if ($validated['target_type'] === 'post') {
            $post = Post::findOrFail($id);
            $post->moderation_status = $action === 'unhide'
                ? 'approved'
                : ($action === 'suspend_review' ? 'suspended' : 'hidden');
            $post->save();
        } else {
            $comment = Comment::findOrFail($id);
            $comment->is_hidden = $action !== 'unhide';
            $comment->save();
        }

        AuditService::recordModeration($actor->id, $validated['target_type'], $id, $action, 'platform', null, null, $validated['notes'] ?? null);
        AuditService::log($actor->id, 'moderator.content_' . $action, $validated['target_type'], $id, 'platform', null, null, $validated['notes'] ?? null, $request);

        return response()->json(['ok' => true]);
    }
}
