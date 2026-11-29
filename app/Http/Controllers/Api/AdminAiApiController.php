<?php

namespace App\Http\Controllers\Api;

use App\Comment;
use App\Group;
use App\GroupAdmin;
use App\GroupMember;
use App\Http\Controllers\Controller;
use App\ModerationAction;
use App\Page;
use App\PagePost;
use App\Post;
use App\Report;
use App\Services\AuditService;
use App\Services\OpenRouterAiService;
use App\Services\PlatformSettingService;
use App\Services\SocialSerializer;
use Illuminate\Http\Request;
use Illuminate\Support\Facades\DB;
use Illuminate\Support\Str;

class AdminAiApiController extends Controller
{
    public function status(Request $request)
    {
        $settings = PlatformSettingService::all();

        $pages = Page::orderBy('name')->limit(100)->get(['id', 'name']);
        $groups = Group::orderBy('name')->limit(100)->get(['id', 'name', 'privacy']);

        $recentAiActions = ModerationAction::with('actor')
            ->whereIn('action_type', ['auto_ai_block', 'auto_ai_hide', 'auto_ai_report', 'ai_batch_hide'])
            ->orderBy('created_at', 'desc')
            ->limit(20)
            ->get()
            ->map(function (ModerationAction $ma) {
                return [
                    'id' => (int) $ma->id,
                    'target_type' => $ma->target_type,
                    'target_id' => (int) $ma->target_id,
                    'action_type' => $ma->action_type,
                    'reason' => $ma->reason,
                    'notes' => $ma->notes,
                    'created_at' => $ma->created_at ? $ma->created_at->toIso8601String() : null,
                ];
            })->values();

        $hasKey = OpenRouterAiService::isConfigured();
        $forceRefresh = $request->boolean('refresh', false);
        $liveCatalog = OpenRouterAiService::fetchLiveFreeModels($forceRefresh);
        $activeModel = OpenRouterAiService::activeModel();
        $modEnabled = (bool) ($settings['ai_moderation_enabled'] ?? true);
        $modAction = $settings['ai_moderation_action'] ?? 'block';
        $strictness = $settings['ai_strictness'] ?? 'medium';

        return response()->json([
            'has_api_key' => $hasKey,
            'key_configured' => $hasKey,
            'masked_key' => OpenRouterAiService::maskedKey(),
            'selected_model' => $activeModel,
            'active_model' => $activeModel,
            'last_working_model' => OpenRouterAiService::getLastWorkingModel() ?: null,
            'live_source' => $liveCatalog['source'] ?? 'live_cache',
            'total_live_free' => $liveCatalog['total_live_free'] ?? count($liveCatalog['models'] ?? []),
            'dead_models_count' => $liveCatalog['dead_models_count'] ?? 0,
            'moderation_enabled' => $modEnabled,
            'moderation_action' => $modAction,
            'strictness' => $strictness,
            'free_models' => $liveCatalog['models'] ?? OpenRouterAiService::availableFreeModels(),
            'settings' => [
                'ai_moderation_enabled' => $modEnabled,
                'ai_moderation_action' => $modAction,
                'ai_strictness' => $strictness,
                'ai_openrouter_model' => $activeModel,
                'block_banned_words' => (bool) ($settings['block_banned_words'] ?? true),
                'banned_words' => $settings['banned_words'] ?? '',
            ],
            'pages' => $pages,
            'groups' => $groups,
            'recent_ai_actions' => $recentAiActions,
        ]);
    }

    /**
     * Live fetch & active health probe of working OpenRouter free models (auto-heals when models stop working).
     */
    public function fetchLiveModels(Request $request)
    {
        $actor = $request->user();
        if ($request->boolean('reset_cooldown', false)) {
            OpenRouterAiService::clearDeadModels();
        }

        $probe = $request->boolean('probe', true);
        if ($probe && OpenRouterAiService::isConfigured()) {
            $res = OpenRouterAiService::probeAndSelectWorkingModel(
                $request->input('preferred_model'),
                (int) $request->input('max_probes', 8),
                $actor ? (int) $actor->id : null
            );
            return response()->json($res, !empty($res['ok']) ? 200 : 422);
        }

        $live = OpenRouterAiService::fetchLiveFreeModels(true);
        return response()->json([
            'ok' => true,
            'working_model' => OpenRouterAiService::activeModel(),
            'last_working_model' => OpenRouterAiService::getLastWorkingModel() ?: null,
            'live_source' => $live['source'] ?? 'openrouter_live_api',
            'total_live_free' => $live['total_live_free'] ?? count($live['models'] ?? []),
            'free_models' => $live['models'] ?? [],
        ]);
    }

    public function testModerationOrConnection(Request $request)
    {
        $validated = $request->validate([
            'mode' => 'nullable|in:ping,moderate',
            'text' => 'nullable|string|max:3000',
            'model' => 'nullable|string|max:160',
        ]);

        $sample = trim((string) ($validated['text'] ?? ''));
        $mode = $validated['mode'] ?? ($sample !== '' ? 'moderate' : 'ping');

        if ($mode === 'ping') {
            $actor = $request->user();
            $probe = OpenRouterAiService::probeAndSelectWorkingModel(
                $validated['model'] ?? null,
                8,
                $actor ? (int) $actor->id : null
            );

            return response()->json([
                'ok' => (bool) ($probe['ok'] ?? false),
                'model' => $probe['working_model'] ?? ($probe['resolved_model'] ?? null),
                'resolved_model' => $probe['resolved_model'] ?? null,
                'reply' => $probe['reply'] ?? null,
                'probed_count' => $probe['probed_count'] ?? 1,
                'probe_log' => $probe['probe_log'] ?? [],
                'free_models' => $probe['free_models'] ?? [],
                'error' => $probe['error'] ?? null,
            ], !empty($probe['ok']) ? 200 : 422);
        }

        if ($sample === '') {
            return response()->json(['message' => 'يرجى إدخال نص لاختبار الفحص الذكي.'], 422);
        }

        $result = OpenRouterAiService::inspectContent($sample, 'post', true);
        return response()->json([
            'inspection' => $result,
            'result' => $result,
        ]);
    }

    public function scanExistingContent(Request $request)
    {
        $actor = $request->user();
        $limit = min(50, max(5, (int) $request->input('limit', 25)));

        $posts = Post::whereRaw("COALESCE(moderation_status, 'approved') = 'approved'")
            ->whereNotNull('body')
            ->orderBy('created_at', 'desc')
            ->limit($limit)
            ->get();

        $comments = Comment::where('is_hidden', false)
            ->orderBy('created_at', 'desc')
            ->limit($limit)
            ->get();

        $flaggedPosts = 0;
        $flaggedComments = 0;
        $findings = [];

        foreach ($posts as $post) {
            $check = OpenRouterAiService::inspectContent($post->body, 'post');
            if (!empty($check['flagged'])) {
                $post->moderation_status = 'hidden';
                $post->save();
                $flaggedPosts++;

                Report::create([
                    'reporter_id' => $actor->id,
                    'target_type' => 'post',
                    'target_id' => $post->id,
                    'page_id' => $post->page_id,
                    'group_id' => $post->group_id,
                    'reason' => 'AI Auto-Scan: ' . ($check['reason'] ?: 'Prohibited content'),
                    'details' => 'Categories: ' . implode(', ', $check['categories'] ?? []),
                    'status' => 'new',
                ]);

                AuditService::recordModeration($actor->id, 'post', $post->id, 'ai_batch_hide', 'platform', null, $check['reason'] ?? null);
                $findings[] = ['type' => 'post', 'id' => (int) $post->id, 'excerpt' => mb_substr($post->body, 0, 90), 'reason' => $check['reason']];
            }
        }

        foreach ($comments as $comment) {
            $check = OpenRouterAiService::inspectContent($comment->body, 'comment');
            if (!empty($check['flagged'])) {
                $comment->is_hidden = true;
                $comment->save();
                $flaggedComments++;

                Report::create([
                    'reporter_id' => $actor->id,
                    'target_type' => 'comment',
                    'target_id' => $comment->id,
                    'reason' => 'AI Auto-Scan: ' . ($check['reason'] ?: 'Profanity / Prohibited comment'),
                    'status' => 'new',
                ]);

                AuditService::recordModeration($actor->id, 'comment', $comment->id, 'ai_batch_hide', 'platform', null, $check['reason'] ?? null);
                $findings[] = ['type' => 'comment', 'id' => (int) $comment->id, 'excerpt' => mb_substr($comment->body, 0, 90), 'reason' => $check['reason']];
            }
        }

        AuditService::log($actor->id, 'admin.ai_batch_scan', 'content', null, 'platform', null, [
            'scanned_posts' => $posts->count(),
            'scanned_comments' => $comments->count(),
            'flagged_posts' => $flaggedPosts,
            'flagged_comments' => $flaggedComments,
        ], null, $request);

        return response()->json([
            'scanned_posts' => $posts->count(),
            'scanned_comments' => $comments->count(),
            'flagged_posts' => $flaggedPosts,
            'flagged_comments' => $flaggedComments,
            'findings' => $findings,
        ]);
    }

    public function generatePosts(Request $request)
    {
        $actor = $request->user();

        $validated = $request->validate([
            'topic' => 'required|string|max:2000',
            'count' => 'required|integer|min:1|max:10',
            'language' => 'required|in:ar,dz,darija_setif,fr,en',
            'tone' => 'nullable|string|max:200',
            'length' => 'nullable|in:short,medium,detailed',
            'include_hashtags' => 'nullable|boolean',
            'model' => 'nullable|string|max:160',
            'publish_immediately' => 'nullable|boolean',
            'publish_now' => 'nullable|boolean',
            'target_type' => 'nullable|in:personal,page,group',
            'visibility' => 'nullable|in:public,friends',
            'page_id' => 'nullable|integer|exists:pages,id',
            'group_id' => 'nullable|integer|exists:groups,id',
        ]);

        $lang = $validated['language'] === 'dz' ? 'darija_setif' : $validated['language'];
        $topicWithHints = $validated['topic'];
        if (!empty($validated['length'])) {
            $lenMap = ['short' => 'قصير ومختصر', 'medium' => 'متوسط الطول', 'detailed' => 'مفصل وغني بالمعلومات'];
            $topicWithHints .= "\n(الطول المطلوب: " . ($lenMap[$validated['length']] ?? 'متوسط') . ")";
        }
        if (isset($validated['include_hashtags']) && !$validated['include_hashtags']) {
            $topicWithHints .= "\n(بدون وسوم هاشتاغ #)";
        }

        $gen = OpenRouterAiService::generatePosts(
            $topicWithHints,
            (int) $validated['count'],
            $lang,
            $validated['tone'] ?? 'engaging',
            $validated['model'] ?? null
        );

        if (!$gen['ok']) {
            return response()->json(['message' => $gen['error']], 422);
        }

        $draftBodies = [];
        foreach ($gen['posts'] as $pItem) {
            $txt = is_array($pItem) ? trim((string) ($pItem['body'] ?? '')) : trim((string) $pItem);
            if ($txt !== '') {
                $draftBodies[] = $txt;
            }
        }

        $targetType = $validated['target_type'] ?? (!empty($validated['page_id']) ? 'page' : (!empty($validated['group_id']) ? 'group' : 'personal'));
        $resolvedPageId = ($targetType === 'page' && !empty($validated['page_id'])) ? (int) $validated['page_id'] : null;
        $resolvedGroupId = ($targetType === 'group' && !empty($validated['group_id'])) ? (int) $validated['group_id'] : null;
        $visibility = $validated['visibility'] ?? 'public';

        $publishNow = !empty($validated['publish_immediately']) || !empty($validated['publish_now']);
        $publishedPosts = [];
        if ($publishNow) {
            $publishedPosts = $this->persistGeneratedPosts(
                $actor,
                $draftBodies,
                $resolvedPageId,
                $resolvedGroupId,
                $visibility
            );

            AuditService::log($actor->id, 'admin.ai_posts_published', 'post', null, 'platform', null, [
                'count' => count($publishedPosts),
                'model' => $gen['model'],
                'target_type' => $targetType,
                'page_id' => $resolvedPageId,
                'group_id' => $resolvedGroupId,
            ], mb_substr($validated['topic'], 0, 140), $request);
        }

        return response()->json([
            'model' => $gen['model'],
            'drafts' => $draftBodies,
            'published' => $publishedPosts,
            'published_count' => count($publishedPosts),
        ]);
    }

    public function publishDraftPosts(Request $request)
    {
        $actor = $request->user();

        $validated = $request->validate([
            'bodies' => 'nullable|array|max:15',
            'bodies.*' => 'nullable|string|max:5000',
            'posts' => 'nullable|array|max:15',
            'posts.*.body' => 'nullable|string|max:5000',
            'target_type' => 'nullable|in:personal,page,group',
            'visibility' => 'nullable|in:public,friends',
            'page_id' => 'nullable|integer|exists:pages,id',
            'group_id' => 'nullable|integer|exists:groups,id',
        ]);

        $items = !empty($validated['bodies']) ? $validated['bodies'] : ($validated['posts'] ?? []);
        if (empty($items)) {
            return response()->json(['message' => 'لا توجد مسودات لنشرها.'], 422);
        }

        $targetType = $validated['target_type'] ?? (!empty($validated['page_id']) ? 'page' : (!empty($validated['group_id']) ? 'group' : 'personal'));
        $resolvedPageId = ($targetType === 'page' && !empty($validated['page_id'])) ? (int) $validated['page_id'] : null;
        $resolvedGroupId = ($targetType === 'group' && !empty($validated['group_id'])) ? (int) $validated['group_id'] : null;

        $published = $this->persistGeneratedPosts(
            $actor,
            $items,
            $resolvedPageId,
            $resolvedGroupId,
            $validated['visibility'] ?? 'public'
        );

        AuditService::log($actor->id, 'admin.ai_drafts_published', 'post', null, 'platform', null, [
            'count' => count($published),
        ], null, $request);

        return response()->json([
            'published' => $published,
            'published_count' => count($published),
        ], 201);
    }

    public function generateGroups(Request $request)
    {
        $actor = $request->user();

        $validated = $request->validate([
            'topic' => 'required|string|max:2000',
            'count' => 'required|integer|min:1|max:5',
            'privacy' => 'required|in:public,private',
            'posts_per_group' => 'required|integer|min:0|max:5',
            'language' => 'required|in:ar,dz,darija_setif,fr,en',
            'model' => 'nullable|string|max:160',
            'create_immediately' => 'nullable|boolean',
            'create_now' => 'nullable|boolean',
        ]);

        $lang = $validated['language'] === 'dz' ? 'darija_setif' : $validated['language'];

        $gen = OpenRouterAiService::generateGroups(
            $validated['topic'],
            (int) $validated['count'],
            $validated['privacy'],
            (int) $validated['posts_per_group'],
            $lang,
            $validated['model'] ?? null
        );

        if (!$gen['ok']) {
            return response()->json(['message' => $gen['error']], 422);
        }

        $createNow = !empty($validated['create_immediately']) || !empty($validated['create_now']);
        $createdGroups = [];
        if ($createNow) {
            $createdGroups = $this->persistGeneratedGroups($actor, $gen['groups'], $validated['privacy']);

            AuditService::log($actor->id, 'admin.ai_groups_created', 'group', null, 'platform', null, [
                'count' => count($createdGroups),
                'model' => $gen['model'],
            ], mb_substr($validated['topic'], 0, 140), $request);
        }

        return response()->json([
            'model' => $gen['model'],
            'draft_groups' => $gen['groups'],
            'created_groups' => $createdGroups,
            'created_count' => count($createdGroups),
        ]);
    }

    public function createDraftGroups(Request $request)
    {
        $actor = $request->user();

        $validated = $request->validate([
            'privacy' => 'nullable|in:public,private',
            'groups' => 'required|array|min:1|max:5',
            'groups.*.name' => 'required|string|max:140',
            'groups.*.description' => 'nullable|string|max:2000',
            'groups.*.privacy' => 'nullable|in:public,private',
            'groups.*.starter_posts' => 'nullable|array|max:6',
        ]);

        $defaultPrivacy = $validated['privacy'] ?? 'public';
        $created = $this->persistGeneratedGroups($actor, $validated['groups'], $defaultPrivacy);

        AuditService::log($actor->id, 'admin.ai_draft_groups_created', 'group', null, 'platform', null, [
            'count' => count($created),
        ], null, $request);

        return response()->json([
            'created_groups' => $created,
            'created_count' => count($created),
        ], 201);
    }

    private function persistGeneratedPosts($actor, array $items, ?int $pageId, ?int $groupId, string $visibility = 'public'): array
    {
        $vis = in_array($visibility, ['public', 'friends'], true) ? $visibility : 'public';
        $created = [];
        foreach ($items as $item) {
            $body = is_array($item) ? trim((string) ($item['body'] ?? '')) : trim((string) $item);
            if ($body === '') {
                continue;
            }
            $post = Post::create([
                'user_id' => $actor->id,
                'page_id' => $pageId ?: null,
                'group_id' => $pageId ? null : ($groupId ?: null),
                'body' => $body,
                'visibility' => ($pageId || $groupId) ? 'public' : $vis,
                'moderation_status' => 'approved',
            ]);

            if ($pageId) {
                PagePost::firstOrCreate(
                    ['page_id' => $pageId, 'post_id' => $post->id],
                    ['posted_by_user_id' => $actor->id, 'is_pinned' => false]
                );
            }

            $post->load(['user', 'page', 'group']);
            $post->loadCount(['likes', 'comments', 'shares']);
            $created[] = SocialSerializer::post($post, $actor);
        }
        return $created;
    }

    private function persistGeneratedGroups($actor, array $groupSpecs, string $defaultPrivacy = 'public'): array
    {
        $created = [];
        foreach ($groupSpecs as $spec) {
            $name = trim((string) ($spec['name'] ?? ''));
            if ($name === '') {
                continue;
            }

            $group = DB::transaction(function () use ($actor, $spec, $name, $defaultPrivacy) {
                $base = Str::slug($name) ?: 'setif-group';
                $slug = $base;
                $i = 1;
                while (Group::where('slug', $slug)->exists()) {
                    $slug = $base . '-' . $i++;
                }

                $priv = $spec['privacy'] ?? $defaultPrivacy;
                $grp = Group::create([
                    'owner_id' => $actor->id,
                    'name' => $name,
                    'slug' => $slug,
                    'privacy' => in_array($priv, ['public', 'private'], true) ? $priv : 'public',
                    'status' => 'active',
                    'require_post_approval' => false,
                    'description' => $spec['description'] ?? null,
                ]);

                GroupMember::create([
                    'group_id' => $grp->id,
                    'user_id' => $actor->id,
                    'role' => 'owner',
                    'status' => 'approved',
                ]);

                GroupAdmin::create([
                    'group_id' => $grp->id,
                    'user_id' => $actor->id,
                    'role' => 'owner',
                    'assigned_by' => $actor->id,
                ]);

                if (!empty($spec['starter_posts']) && is_array($spec['starter_posts'])) {
                    foreach ($spec['starter_posts'] as $spBody) {
                        $txt = trim((string) $spBody);
                        if ($txt !== '') {
                            Post::create([
                                'user_id' => $actor->id,
                                'group_id' => $grp->id,
                                'body' => $txt,
                                'visibility' => 'public',
                                'moderation_status' => 'approved',
                            ]);
                        }
                    }
                }

                return $grp;
            });

            $group->load('owner');
            $created[] = SocialSerializer::group($group, $actor);
        }

        return $created;
    }
}
