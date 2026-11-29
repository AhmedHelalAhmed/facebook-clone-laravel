<?php

namespace App\Http\Controllers\Api;

use App\Group;
use App\GroupMember;
use App\Http\Controllers\Controller;
use App\MedicalPost;
use App\Page;
use App\PageAdmin;
use App\PagePost;
use App\Post;
use App\Services\AuditService;
use App\Services\MedicalAiService;
use App\Services\OpenRouterAiService;
use App\Services\RbacService;
use Illuminate\Http\Request;
use Illuminate\Support\Facades\DB;

class MedicalApiController extends Controller
{
    private function resolveViewer(Request $request)
    {
        return $request->user('api') ?: $request->user();
    }

    private function ensureDoctor($user)
    {
        if (!$user || !$user->isDoctor()) {
            return response()->json([
                'message' => 'هذه الخدمة مخصصة حصرياً للأطباء المسجلين — Ce service de publication médicale IA est exclusivement réservé aux médecins.',
            ], 403);
        }
        return null;
    }

    /**
     * Public metadata: professions, 20 medical specialties with live DB counts, trusted sources, and doctor publishing targets.
     */
    public function meta(Request $request)
    {
        $viewer = $this->resolveViewer($request);

        $countsBySpec = MedicalPost::select('specialty', DB::raw('COUNT(*) as c'))
            ->groupBy('specialty')
            ->pluck('c', 'specialty')
            ->all();

        $totalPosts = array_sum(array_map('intval', $countsBySpec));

        $specialties = array_map(function (array $sp) use ($countsBySpec) {
            $sp['posts_count'] = (int) ($countsBySpec[$sp['slug']] ?? 0);
            return $sp;
        }, MedicalAiService::specialties());

        $publishTargets = ['pages' => [], 'groups' => []];
        if ($viewer && $viewer->isDoctor()) {
            $adminPageIds = PageAdmin::where('user_id', $viewer->id)->pluck('page_id')->all();
            $publishTargets['pages'] = Page::where('owner_id', $viewer->id)
                ->orWhereIn('id', empty($adminPageIds) ? [0] : $adminPageIds)
                ->whereRaw("COALESCE(status, 'active') = 'active'")
                ->orderBy('name')
                ->limit(60)
                ->get(['id', 'name'])
                ->values();

            $memberGroupIds = GroupMember::where('user_id', $viewer->id)
                ->where('status', 'approved')
                ->pluck('group_id')
                ->all();
            $publishTargets['groups'] = Group::where('owner_id', $viewer->id)
                ->orWhereIn('id', empty($memberGroupIds) ? [0] : $memberGroupIds)
                ->whereRaw("COALESCE(status, 'active') = 'active'")
                ->orderBy('name')
                ->limit(60)
                ->get(['id', 'name', 'privacy'])
                ->values();
        }

        return response()->json([
            'professions' => MedicalAiService::professions(),
            'specialties' => $specialties,
            'total_medical_posts' => $totalPosts,
            'trusted_sources' => MedicalAiService::trustedSources(),
            'free_models' => OpenRouterAiService::availableFreeModels(),
            'ai_configured' => OpenRouterAiService::isConfigured(),
            'can_publish_medical' => (bool) ($viewer && $viewer->isDoctor()),
            'publish_targets' => $publishTargets,
        ]);
    }

    /**
     * Public listing of French AI medical publications classified by specialty (Guest-accessible!).
     */
    public function index(Request $request)
    {
        $specialty = trim((string) $request->query('specialty', ''));
        $q = trim((string) $request->query('q', ''));
        $doctorId = (int) $request->query('doctor_id', 0);

        $query = MedicalPost::with(['doctor.userRoles.role']);

        if ($specialty !== '' && $specialty !== 'all') {
            $query->where('specialty', $specialty);
        }
        if ($doctorId > 0) {
            $query->where('doctor_id', $doctorId);
        }
        if ($q !== '') {
            $needle = '%' . mb_strtolower($q) . '%';
            $query->where(function ($sub) use ($needle) {
                $sub->whereRaw('LOWER(title_fr) LIKE ?', [$needle])
                    ->orWhereRaw('LOWER(summary_fr) LIKE ?', [$needle])
                    ->orWhereRaw("LOWER(COALESCE(original_title, '')) LIKE ?", [$needle])
                    ->orWhereRaw("LOWER(COALESCE(source_name, '')) LIKE ?", [$needle]);
            });
        }

        $items = $query->orderBy('created_at', 'desc')
            ->orderBy('id', 'desc')
            ->limit(60)
            ->get()
            ->map(function (MedicalPost $mp) {
                return MedicalAiService::serialize($mp);
            })
            ->values();

        $countsBySpec = MedicalPost::select('specialty', DB::raw('COUNT(*) as c'))
            ->groupBy('specialty')
            ->pluck('c', 'specialty')
            ->all();

        return response()->json([
            'medical_posts' => $items,
            'specialty_counts' => $countsBySpec,
            'total_count' => array_sum(array_map('intval', $countsBySpec)),
        ]);
    }

    /**
     * Public single medical publication view (Guest-accessible!).
     */
    public function show(Request $request, $id)
    {
        $mp = MedicalPost::with(['doctor.userRoles.role'])->findOrFail($id);
        MedicalPost::where('id', $mp->id)->increment('views_count');
        $mp->views_count = (int) $mp->views_count + 1;

        return response()->json([
            'medical_post' => MedicalAiService::serialize($mp),
        ]);
    }

    /**
     * Doctor-ONLY: Fetch from trusted medical sources (PubMed, EuropePMC, WHO, Trusted URL, or pasted study in ANY language)
     * and translate/synthesize into French via OpenRouter AI. Optionally publish immediately.
     */
    public function fetchAndTranslate(Request $request)
    {
        $doctor = $request->user();
        if ($deny = $this->ensureDoctor($doctor)) {
            return $deny;
        }

        $validated = $request->validate([
            'specialty' => 'required|string|in:' . implode(',', MedicalAiService::validSpecialtySlugs()),
            'source' => 'nullable|in:pubmed,europepmc,who,custom_url,raw_text',
            'query' => 'nullable|string|max:500',
            'source_url' => 'nullable|url|max:600',
            'raw_title' => 'nullable|string|max:450',
            'raw_text' => 'nullable|string|max:8000',
            'source_name' => 'nullable|string|max:190',
            'count' => 'nullable|integer|min:1|max:3',
            'model' => 'nullable|string|max:160',
            'publish_now' => 'nullable|boolean',
            'also_post_to_feed' => 'nullable|boolean',
            'target_type' => 'nullable|in:personal,page,group,portal_only',
            'page_id' => 'nullable|integer|exists:pages,id',
            'group_id' => 'nullable|integer|exists:groups,id',
        ]);

        $sourceId = $validated['source'] ?? 'pubmed';
        $count = (int) ($validated['count'] ?? 1);
        $rawArticles = [];

        if ($sourceId === 'raw_text' || (!empty($validated['raw_text']) && trim($validated['raw_text']) !== '')) {
            $txt = trim((string) ($validated['raw_text'] ?? ''));
            if (mb_strlen($txt) < 20) {
                return response()->json(['message' => 'يرجى إدخال نص أو ملخص علمي كافٍ للترجمة الطبية إلى الفرنسية.'], 422);
            }
            if (!empty($validated['source_url']) && !MedicalAiService::isTrustedMedicalUrl($validated['source_url'])) {
                return response()->json(['message' => 'الرابط المرفق ليس ضمن المواقع الطبية الموثوقة المعتمدة.'], 422);
            }
            $rawArticles[] = [
                'title' => trim((string) ($validated['raw_title'] ?? 'Étude médicale internationale')),
                'abstract' => $txt,
                'source_name' => trim((string) ($validated['source_name'] ?? 'Publication médicale vérifiée')),
                'source_url' => $validated['source_url'] ?? null,
                'journal' => null,
                'authors' => null,
                'doi' => null,
                'published_date' => date('Y'),
                'original_language' => 'auto',
            ];
        } else {
            $fetched = MedicalAiService::fetchFromTrustedSource(
                $sourceId,
                $validated['specialty'],
                (string) ($validated['query'] ?? ''),
                $count,
                (string) ($validated['source_url'] ?? '')
            );
            if (!$fetched['ok']) {
                return response()->json(['message' => $fetched['error']], 422);
            }
            $rawArticles = $fetched['articles'];
        }

        $drafts = [];
        $lastError = null;
        foreach ($rawArticles as $raw) {
            $tr = MedicalAiService::translateAndSynthesizeToFrench(
                $raw,
                $validated['specialty'],
                $validated['model'] ?? null
            );
            if (!$tr['ok']) {
                $lastError = $tr['error'] ?? 'AI error';
                continue;
            }
            $drafts[] = [
                'specialty' => $tr['specialty'],
                'title_fr' => $tr['title_fr'],
                'summary_fr' => $tr['summary_fr'],
                'key_points_fr' => $tr['key_points_fr'],
                'original_title' => $raw['title'] ?? null,
                'original_language' => $tr['original_language'] ?? ($raw['original_language'] ?? 'en'),
                'source_name' => $raw['source_name'] ?? 'PubMed / NIH',
                'source_url' => $raw['source_url'] ?? null,
                'journal' => $raw['journal'] ?? null,
                'authors' => $raw['authors'] ?? null,
                'doi' => $raw['doi'] ?? null,
                'published_at_source' => $raw['published_date'] ?? null,
                'ai_model' => $tr['model'] ?? null,
            ];
        }

        if (empty($drafts)) {
            return response()->json([
                'message' => $lastError ?: 'تعذر إتمام الترجمة الطبية الذكية إلى الفرنسية. تأكد من إعداد OPENROUTER_API_KEY.',
            ], 422);
        }

        $published = [];
        if (!empty($validated['publish_now'])) {
            $targetType = $validated['target_type'] ?? 'personal';
            if (isset($validated['also_post_to_feed']) && !$validated['also_post_to_feed']) {
                $targetType = 'portal_only';
            }
            foreach ($drafts as $d) {
                $mp = $this->persistMedicalPost(
                    $doctor,
                    $d,
                    $targetType,
                    isset($validated['page_id']) ? (int) $validated['page_id'] : null,
                    isset($validated['group_id']) ? (int) $validated['group_id'] : null
                );
                $published[] = MedicalAiService::serialize($mp);
            }
        }

        return response()->json([
            'drafts' => $drafts,
            'published' => $published,
            'published_count' => count($published),
        ]);
    }

    /**
     * Doctor-ONLY: Save & publish reviewed French medical articles into medical_posts (by specialty) + feed.
     */
    public function store(Request $request)
    {
        $doctor = $request->user();
        if ($deny = $this->ensureDoctor($doctor)) {
            return $deny;
        }

        $validated = $request->validate([
            'drafts' => 'nullable|array|max:10',
            'specialty' => 'nullable|string|in:' . implode(',', MedicalAiService::validSpecialtySlugs()),
            'title_fr' => 'nullable|string|max:450',
            'summary_fr' => 'nullable|string|max:12000',
            'key_points_fr' => 'nullable|array|max:8',
            'original_title' => 'nullable|string|max:500',
            'original_language' => 'nullable|string|max:40',
            'source_name' => 'nullable|string|max:190',
            'source_url' => 'nullable|string|max:600',
            'journal' => 'nullable|string|max:255',
            'authors' => 'nullable|string|max:400',
            'doi' => 'nullable|string|max:160',
            'published_at_source' => 'nullable|string|max:80',
            'ai_model' => 'nullable|string|max:160',
            'target_type' => 'nullable|in:personal,page,group,portal_only',
            'page_id' => 'nullable|integer|exists:pages,id',
            'group_id' => 'nullable|integer|exists:groups,id',
        ]);

        $items = !empty($validated['drafts']) ? $validated['drafts'] : [$validated];
        $targetType = $validated['target_type'] ?? 'personal';
        $pageId = isset($validated['page_id']) ? (int) $validated['page_id'] : null;
        $groupId = isset($validated['group_id']) ? (int) $validated['group_id'] : null;

        $created = [];
        foreach ($items as $item) {
            $titleFr = trim((string) ($item['title_fr'] ?? ''));
            $summaryFr = trim((string) ($item['summary_fr'] ?? ''));
            if ($titleFr === '' || $summaryFr === '') {
                continue;
            }
            $spec = (string) ($item['specialty'] ?? ($validated['specialty'] ?? ($doctor->medical_specialty ?: 'medecine_generale')));
            if (!in_array($spec, MedicalAiService::validSpecialtySlugs(), true)) {
                $spec = 'medecine_generale';
            }
            $item['specialty'] = $spec;

            $mp = $this->persistMedicalPost($doctor, $item, $targetType, $pageId, $groupId);
            $created[] = MedicalAiService::serialize($mp);
        }

        if (empty($created)) {
            return response()->json(['message' => 'يرجى توفير عنوان وملخص المقال الطبي بالفرنسية.'], 422);
        }

        AuditService::log($doctor->id, 'medical.ai_post_published', 'medical_post', $created[0]['id'] ?? null, 'platform', null, [
            'count' => count($created),
            'target_type' => $targetType,
        ], null, $request);

        return response()->json([
            'published' => $created,
            'published_count' => count($created),
        ], 201);
    }

    public function destroy(Request $request, $id)
    {
        $user = $request->user();
        $mp = MedicalPost::findOrFail($id);

        if ((int) $mp->doctor_id !== (int) $user->id && !$user->isSuperAdmin()) {
            return response()->json(['message' => 'Forbidden'], 403);
        }

        if ($mp->post_id) {
            Post::where('id', $mp->post_id)->delete();
        }
        $mp->delete();

        return response()->json(['deleted' => true]);
    }

    private function persistMedicalPost($doctor, array $data, string $targetType, ?int $pageId, ?int $groupId): MedicalPost
    {
        return DB::transaction(function () use ($doctor, $data, $targetType, $pageId, $groupId) {
            $kps = !empty($data['key_points_fr']) && is_array($data['key_points_fr'])
                ? json_encode(array_values($data['key_points_fr']), JSON_UNESCAPED_UNICODE)
                : null;

            $mp = MedicalPost::create([
                'doctor_id' => $doctor->id,
                'specialty' => $data['specialty'] ?? 'medecine_generale',
                'title_fr' => mb_substr(trim((string) $data['title_fr']), 0, 440),
                'summary_fr' => trim((string) $data['summary_fr']),
                'key_points_fr' => $kps,
                'original_title' => isset($data['original_title']) ? mb_substr(trim((string) $data['original_title']), 0, 490) : null,
                'original_language' => isset($data['original_language']) ? mb_substr(trim((string) $data['original_language']), 0, 35) : 'en',
                'source_name' => mb_substr(trim((string) ($data['source_name'] ?? 'PubMed / NIH')), 0, 185),
                'source_url' => isset($data['source_url']) ? mb_substr(trim((string) $data['source_url']), 0, 590) : null,
                'journal' => isset($data['journal']) ? mb_substr(trim((string) $data['journal']), 0, 250) : null,
                'authors' => isset($data['authors']) ? mb_substr(trim((string) $data['authors']), 0, 390) : null,
                'doi' => isset($data['doi']) ? mb_substr(trim((string) $data['doi']), 0, 155) : null,
                'published_at_source' => isset($data['published_at_source']) ? mb_substr(trim((string) $data['published_at_source']), 0, 75) : null,
                'ai_model' => $data['ai_model'] ?? null,
            ]);

            if ($targetType !== 'portal_only') {
                $validPageId = null;
                $validGroupId = null;

                if ($targetType === 'page' && $pageId) {
                    $page = Page::find($pageId);
                    if ($page && RbacService::canManagePage($doctor, $page, 'publish')) {
                        $validPageId = $page->id;
                    }
                } elseif ($targetType === 'group' && $groupId) {
                    $group = Group::find($groupId);
                    if ($group && (((int) $group->owner_id === (int) $doctor->id) || GroupMember::where('group_id', $group->id)->where('user_id', $doctor->id)->where('status', 'approved')->exists())) {
                        $validGroupId = $group->id;
                    }
                }

                $socialPost = Post::create([
                    'user_id' => $doctor->id,
                    'page_id' => $validPageId,
                    'group_id' => $validGroupId,
                    'body' => MedicalAiService::formatSocialPostBody($mp),
                    'visibility' => 'public',
                    'moderation_status' => 'approved',
                ]);

                if ($validPageId) {
                    PagePost::firstOrCreate(['page_id' => $validPageId, 'post_id' => $socialPost->id]);
                }

                $mp->post_id = $socialPost->id;
                $mp->save();
            }

            $mp->load('doctor.userRoles.role');
            return $mp;
        });
    }
}
