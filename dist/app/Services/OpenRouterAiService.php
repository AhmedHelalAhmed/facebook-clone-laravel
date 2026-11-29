<?php

namespace App\Services;

use App\PlatformSetting;
use Illuminate\Support\Facades\Cache;

class OpenRouterAiService
{
    private const LIVE_MODELS_SETTING_KEY = 'ai_live_free_models_json';
    private const DEAD_MODELS_SETTING_KEY = 'ai_dead_models_json';
    private const LAST_WORKING_SETTING_KEY = 'ai_last_working_model';
    private const LIVE_CACHE_TTL_SEC = 600;     // 10 minutes fresh catalog TTL
    private const DEAD_COOLDOWN_SEC = 900;      // 15 minutes cooldown for a broken/rate-limited model

    /**
     * Static emergency fallback seed list (used only if https://openrouter.ai/api/v1/models is unreachable).
     */
    public static function fallbackSeedFreeModels(): array
    {
        return [
            ['id' => 'openrouter/free', 'label' => '🔄 OpenRouter Auto-Free Live Router (توجيه تلقائي حي للنموذج الشغال)'],
            ['id' => 'meta-llama/llama-3.3-70b-instruct:free', 'label' => 'Meta Llama 3.3 70B Instruct (Free)'],
            ['id' => 'mistralai/mistral-small-3.1-24b-instruct:free', 'label' => 'Mistral Small 3.1 24B Instruct (Free)'],
            ['id' => 'google/gemma-3-27b-it:free', 'label' => 'Google Gemma 3 27B IT (Free)'],
            ['id' => 'google/gemma-3-12b-it:free', 'label' => 'Google Gemma 3 12B IT (Free)'],
            ['id' => 'qwen/qwen-2.5-72b-instruct:free', 'label' => 'Qwen 2.5 72B Instruct (Free)'],
            ['id' => 'nousresearch/hermes-3-llama-3.1-405b:free', 'label' => 'Nous Hermes 3 Llama 3.1 405B (Free)'],
            ['id' => 'nvidia/llama-3.1-nemotron-nano-8b-v1:free', 'label' => 'NVIDIA Nemotron Nano 8B (Free)'],
            ['id' => 'deepseek/deepseek-chat:free', 'label' => 'DeepSeek Chat (Free)'],
        ];
    }

    /**
     * Return the best available free models (live-fetched from OpenRouter API + health-sorted).
     */
    public static function availableFreeModels(bool $forceRefresh = false): array
    {
        $live = self::fetchLiveFreeModels($forceRefresh);
        return !empty($live['models']) ? $live['models'] : self::fallbackSeedFreeModels();
    }

    /**
     * Live, direct fetch of currently active FREE text models from https://openrouter.ai/api/v1/models.
     */
    public static function fetchLiveFreeModels(bool $forceRefresh = false): array
    {
        $deadMap = self::getDeadModelsMap();
        $lastWorking = self::getInternalSetting(self::LAST_WORKING_SETTING_KEY, '');

        if (!$forceRefresh) {
            $cachedRaw = self::getInternalSetting(self::LIVE_MODELS_SETTING_KEY, '');
            if ($cachedRaw !== '') {
                $cached = json_decode($cachedRaw, true);
                if (
                    is_array($cached)
                    && !empty($cached['fetched_ts'])
                    && (time() - (int) $cached['fetched_ts']) < self::LIVE_CACHE_TTL_SEC
                    && !empty($cached['raw_models'])
                ) {
                    $ranked = self::rankAndDecorateModels($cached['raw_models'], $deadMap, $lastWorking);
                    return [
                        'ok' => true,
                        'source' => 'live_cache',
                        'fetched_at' => date('c', (int) $cached['fetched_ts']),
                        'last_working_model' => $lastWorking ?: null,
                        'dead_models_count' => count($deadMap),
                        'total_live_free' => count($ranked),
                        'models' => $ranked,
                    ];
                }
            }
        }

        $modelsUrl = 'https://openrouter.ai/api/v1/models';
        $headers = ['Accept: application/json'];
        $apiKey = self::resolveApiKey();
        if ($apiKey !== '') {
            $headers[] = 'Authorization: Bearer ' . $apiKey;
        }

        $http = self::getJson($modelsUrl, $headers, 12);
        if ($http['status'] >= 200 && $http['status'] < 300 && !empty($http['body'])) {
            $decoded = json_decode($http['body'], true);
            $dataList = $decoded['data'] ?? [];
            if (is_array($dataList) && !empty($dataList)) {
                $extracted = self::extractFreeTextModelsFromCatalog($dataList);
                if (!empty($extracted)) {
                    self::setInternalSetting(self::LIVE_MODELS_SETTING_KEY, json_encode([
                        'fetched_ts' => time(),
                        'raw_models' => $extracted,
                    ], JSON_UNESCAPED_UNICODE));

                    $ranked = self::rankAndDecorateModels($extracted, $deadMap, $lastWorking);
                    return [
                        'ok' => true,
                        'source' => 'openrouter_live_api',
                        'fetched_at' => date('c'),
                        'last_working_model' => $lastWorking ?: null,
                        'dead_models_count' => count($deadMap),
                        'total_live_free' => count($ranked),
                        'models' => $ranked,
                    ];
                }
            }
        }

        // Fallback if OpenRouter catalog endpoint timed out
        $fallback = self::rankAndDecorateModels(self::fallbackSeedFreeModels(), $deadMap, $lastWorking);
        return [
            'ok' => false,
            'source' => 'fallback_seed',
            'error' => $http['error'] ?: ('HTTP ' . $http['status']),
            'fetched_at' => date('c'),
            'last_working_model' => $lastWorking ?: null,
            'dead_models_count' => count($deadMap),
            'total_live_free' => count($fallback),
            'models' => $fallback,
        ];
    }

    /**
     * Parse OpenRouter /api/v1/models catalog and keep only active, 100% free text-generation models.
     */
    private static function extractFreeTextModelsFromCatalog(array $catalog): array
    {
        $free = [];
        $seen = [];

        foreach ($catalog as $m) {
            if (!is_array($m)) {
                continue;
            }
            $id = trim((string) ($m['id'] ?? ''));
            if ($id === '' || isset($seen[$id])) {
                continue;
            }

            // Exclude non-chat / specialized non-text models
            $idLower = strtolower($id);
            foreach (['embed', 'whisper', 'tts', 'moderation', 'llama-guard', 'safeguard', 'flux', 'stable-diffusion', 'dall-e'] as $skipKw) {
                if (strpos($idLower, $skipKw) !== false) {
                    continue 2;
                }
            }

            // Check pricing: prompt == 0 and completion == 0 and request == 0
            $pricing = $m['pricing'] ?? [];
            $hasPromptPrice = isset($pricing['prompt']) && is_numeric($pricing['prompt']);
            $hasCompPrice = isset($pricing['completion']) && is_numeric($pricing['completion']);
            $promptCost = $hasPromptPrice ? (float) $pricing['prompt'] : -1.0;
            $compCost = $hasCompPrice ? (float) $pricing['completion'] : -1.0;
            $reqCost = (isset($pricing['request']) && is_numeric($pricing['request'])) ? (float) $pricing['request'] : 0.0;
            $imgCost = (isset($pricing['image']) && is_numeric($pricing['image'])) ? (float) $pricing['image'] : 0.0;

            $isFree = ($id === 'openrouter/free')
                || ($promptCost === 0.0 && $compCost === 0.0 && $reqCost === 0.0 && $imgCost >= 0.0);

            if (!$isFree) {
                continue;
            }

            // Verify text output modality if declared
            $arch = $m['architecture'] ?? [];
            if (!empty($arch['output_modalities']) && is_array($arch['output_modalities'])) {
                $outMods = array_map('strtolower', $arch['output_modalities']);
                if (!in_array('text', $outMods, true)) {
                    continue;
                }
            } elseif (!empty($arch['modality']) && is_string($arch['modality'])) {
                if (strpos(strtolower($arch['modality']), '->text') === false && strpos(strtolower($arch['modality']), 'text') === false) {
                    continue;
                }
            }

            $contextLen = (int) ($m['context_length'] ?? ($m['top_provider']['context_length'] ?? 0));
            if ($id !== 'openrouter/free' && $contextLen > 0 && $contextLen < 4000) {
                continue;
            }

            $name = trim((string) ($m['name'] ?? $id));
            $created = (int) ($m['created'] ?? 0);

            $seen[$id] = true;
            $free[] = [
                'id' => $id,
                'name' => $name,
                'context_length' => $contextLen,
                'created' => $created,
            ];
        }

        return $free;
    }

    /**
     * Rank live models so working & reliable instruction models come first, and dead/cooldown models drop to bottom.
     */
    private static function rankAndDecorateModels(array $rawModels, array $deadMap, string $lastWorking): array
    {
        $hasAutoRouter = false;
        foreach ($rawModels as $rm) {
            if (($rm['id'] ?? '') === 'openrouter/free') {
                $hasAutoRouter = true;
                break;
            }
        }
        if (!$hasAutoRouter) {
            array_unshift($rawModels, [
                'id' => 'openrouter/free',
                'name' => 'OpenRouter Auto-Free Live Router',
                'context_length' => 128000,
                'created' => time(),
            ]);
        }

        $scored = [];
        foreach ($rawModels as $m) {
            $id = (string) ($m['id'] ?? '');
            if ($id === '') {
                continue;
            }
            $baseName = trim((string) ($m['name'] ?? ($m['label'] ?? $id)));
            // Strip duplicate "(free)" suffixes for cleaner labels
            $cleanName = preg_replace('/\s*\(free\)\s*$/i', '', $baseName);
            $ctx = (int) ($m['context_length'] ?? 0);
            $isDead = isset($deadMap[$id]);
            $isLastWorking = ($lastWorking !== '' && $id === $lastWorking && !$isDead);

            $score = 100;
            $idLow = strtolower($id);

            if ($isLastWorking) {
                $score += 20000;
            }
            if ($id === 'openrouter/free') {
                $score += 12000;
            }

            // Boost fast, multilingual-strong instruction models (AR / FR / EN)
            $boosts = [
                'llama-3.3-70b' => 2400,
                'qwen-2.5-72b' => 2300,
                'qwen3-235b' => 2250,
                'qwen3-32b' => 2200,
                'qwen3-30b' => 2180,
                'qwen3-14b' => 2100,
                'mistral-small-3' => 2150,
                'mistral-nemo' => 1950,
                'gemma-3-27b' => 2050,
                'gemma-3-12b' => 1900,
                'deepseek-chat' => 2000,
                'deepseek-v3' => 2000,
                'hermes-3' => 1850,
                'llama-3.1-405b' => 1850,
                'llama-3.1-70b' => 1800,
                'nemotron' => 1750,
                'glm-4' => 1700,
                'phi-4' => 1650,
                'command-r' => 1650,
                'qwen' => 1400,
                'llama-3' => 1350,
                'mistral' => 1300,
                'gemma' => 1250,
            ];
            foreach ($boosts as $needle => $pts) {
                if (strpos($idLow, $needle) !== false) {
                    $score += $pts;
                    break;
                }
            }

            // Pure heavy reasoning models are slower & consume tokens in <think>, keep available but after fast instruct models
            if (strpos($idLow, 'deepseek-r1') !== false || strpos($idLow, ':thinking') !== false || strpos($idLow, 'qwq') !== false) {
                $score -= 450;
            }
            // Very tiny models (< 4B) are less accurate for French medical synthesis
            if (preg_match('/\b(1b|1\.5b|2b|3b)\b/i', $idLow)) {
                $score -= 400;
            }

            $score += min(350, intdiv(max(0, $ctx), 1000));

            if ($isDead) {
                $score -= 50000;
            }

            $ctxBadge = $ctx >= 1000 ? (' · ' . round($ctx / 1024) . 'K') : '';
            if ($id === 'openrouter/free') {
                $prefix = $isLastWorking ? '🟢 ' : '🔄 ';
                $label = $prefix . 'OpenRouter Auto-Free Live Router (توجيه تلقائي للنموذج الشغال)';
            } elseif ($isLastWorking) {
                $label = '🟢 [شغّال تم التحقق] ' . $cleanName . ' (Free' . $ctxBadge . ')';
            } elseif ($isDead) {
                $label = '⚠️ [متوقف مؤقتاً] ' . $cleanName . ' (Free)';
            } else {
                $label = '⚡ ' . $cleanName . ' (Free' . $ctxBadge . ')';
            }

            $scored[] = [
                'id' => $id,
                'label' => $label,
                'name' => $cleanName,
                'context_length' => $ctx,
                'status' => $isDead ? 'cooldown' : ($isLastWorking ? 'verified_working' : 'live'),
                'last_error' => $isDead ? ($deadMap[$id]['reason'] ?? null) : null,
                '_score' => $score,
            ];
        }

        usort($scored, function (array $a, array $b) {
            return $b['_score'] <=> $a['_score'];
        });

        foreach ($scored as &$item) {
            unset($item['_score']);
        }
        unset($item);

        return array_values($scored);
    }

    /**
     * Live probe OpenRouter free models right now, skip stopped ones, and auto-activate the first working model!
     */
    public static function probeAndSelectWorkingModel(?string $preferredModel = null, int $maxProbes = 8, ?int $actorId = null): array
    {
        $apiKey = self::resolveApiKey();
        if ($apiKey === '') {
            return [
                'ok' => false,
                'error' => 'مفتاح OPENROUTER_API_KEY غير مضاف بعد في متغيرات البيئة على Render.',
                'free_models' => self::availableFreeModels(false),
            ];
        }

        // 1. Force a fresh live pull from https://openrouter.ai/api/v1/models
        $liveCatalog = self::fetchLiveFreeModels(true);
        $models = $liveCatalog['models'] ?? [];

        // 2. Build ordered probe candidates (healthy live models first!)
        $candidates = [];
        if ($preferredModel && trim($preferredModel) !== '' && trim($preferredModel) !== 'openrouter/free') {
            $candidates[] = trim($preferredModel);
        }
        $lastW = self::getInternalSetting(self::LAST_WORKING_SETTING_KEY, '');
        if ($lastW !== '') {
            $candidates[] = $lastW;
        }
        foreach ($models as $m) {
            if (($m['status'] ?? '') !== 'cooldown' && ($m['id'] ?? '') !== '') {
                $candidates[] = $m['id'];
            }
        }
        // Always include openrouter/free as well
        $candidates[] = 'openrouter/free';
        $candidates = array_slice(array_values(array_unique($candidates)), 0, max(2, min(12, $maxProbes)));

        $endpoint = config('services.openrouter.endpoint') ?: 'https://openrouter.ai/api/v1/chat/completions';
        $probeLog = [];

        foreach ($candidates as $modelId) {
            $single = self::attemptSingleModel(
                $endpoint,
                $apiKey,
                $modelId,
                [
                    ['role' => 'user', 'content' => 'أجب بكلمة واحدة فقط: جاهز'],
                ],
                0.2,
                160,
                15
            );

            if ($single['ok']) {
                $actualModel = $single['resolved_model'] ?: $modelId;
                // Record both the requested ID (e.g. openrouter/free or specific slug) and resolved ID as healthy
                self::markModelWorking($modelId);
                if ($actualModel !== $modelId && strpos($actualModel, ':free') !== false) {
                    self::markModelWorking($actualModel);
                }

                // Auto-update active platform model to the verified working model!
                $saveModelId = ($modelId === 'openrouter/free' && strpos($actualModel, ':free') !== false)
                    ? $actualModel
                    : $modelId;
                PlatformSettingService::updateMany(['ai_openrouter_model' => $saveModelId], $actorId);

                $probeLog[] = [
                    'model' => $modelId,
                    'resolved_model' => $actualModel,
                    'ok' => true,
                ];

                $refreshed = self::fetchLiveFreeModels(false);
                return [
                    'ok' => true,
                    'working_model' => $saveModelId,
                    'resolved_model' => $actualModel,
                    'reply' => trim($single['content']),
                    'probed_count' => count($probeLog),
                    'probe_log' => $probeLog,
                    'total_live_free' => $refreshed['total_live_free'] ?? count($refreshed['models'] ?? []),
                    'free_models' => $refreshed['models'] ?? [],
                ];
            }

            $errMsg = $single['error'] ?? ('HTTP ' . ($single['status'] ?? 0));
            $probeLog[] = [
                'model' => $modelId,
                'ok' => false,
                'status' => $single['status'] ?? 0,
                'error' => $errMsg,
            ];

            // True invalid API key -> stop probing immediately
            if (($single['status'] ?? 0) === 401) {
                break;
            }

            self::markModelDead($modelId, $errMsg);
        }

        $refreshed = self::fetchLiveFreeModels(false);
        $lastErr = !empty($probeLog) ? ($probeLog[count($probeLog) - 1]['error'] ?? 'Unknown error') : 'No models available';

        return [
            'ok' => false,
            'error' => self::humanizeOpenRouterError($lastErr, $probeLog),
            'probed_count' => count($probeLog),
            'probe_log' => $probeLog,
            'free_models' => $refreshed['models'] ?? [],
        ];
    }

    public static function resolveApiKey(): string
    {
        $candidates = [
            config('services.openrouter.key'),
            getenv('OPENROUTER_API_KEY'),
            $_ENV['OPENROUTER_API_KEY'] ?? null,
            $_SERVER['OPENROUTER_API_KEY'] ?? null,
            getenv('OPENROUTER_KEY'),
            getenv('AI_API_KEY'),
        ];

        foreach ($candidates as $val) {
            if (is_string($val) && trim($val) !== '') {
                return trim($val);
            }
        }
        return '';
    }

    public static function isConfigured(): bool
    {
        return self::resolveApiKey() !== '';
    }

    public static function maskedKey(): ?string
    {
        $key = self::resolveApiKey();
        if ($key === '') {
            return null;
        }
        if (strlen($key) <= 10) {
            return substr($key, 0, 3) . '••••';
        }
        return substr($key, 0, 8) . '••••••••' . substr($key, -4);
    }

    public static function activeModel(?string $override = null): string
    {
        $deadMap = self::getDeadModelsMap();

        if ($override && trim($override) !== '') {
            $ov = trim($override);
            if (!isset($deadMap[$ov])) {
                return $ov;
            }
        }

        $fromSetting = trim((string) PlatformSettingService::get('ai_openrouter_model', ''));
        if ($fromSetting !== '' && !isset($deadMap[$fromSetting])) {
            return $fromSetting;
        }

        $lastWorking = self::getInternalSetting(self::LAST_WORKING_SETTING_KEY, '');
        if ($lastWorking !== '' && !isset($deadMap[$lastWorking])) {
            return $lastWorking;
        }

        $fromEnv = getenv('OPENROUTER_MODEL') ?: config('services.openrouter.model');
        if ($fromEnv && trim($fromEnv) !== '' && !isset($deadMap[trim($fromEnv)])) {
            return trim($fromEnv);
        }

        return 'openrouter/free';
    }

    /**
     * Normalize Arabic/Latin text to catch obfuscated profanity (e.g. tatweel, harakat, separators).
     */
    public static function normalizeForLexicon(string $text): string
    {
        $lower = mb_strtolower($text, 'UTF-8');
        $clean = preg_replace('/[\x{0640}\x{064B}-\x{065F}\x{0670}]/u', '', $lower);
        $clean = str_replace(['أ', 'إ', 'آ'], 'ا', $clean);
        return $clean;
    }

    /**
     * Built-in fast multilingual profanity & severe prohibited terms check (Arabic, Darija, FR, EN) + custom banned_words.
     */
    public static function checkLocalLexicon(string $text): ?array
    {
        if (trim($text) === '') {
            return null;
        }

        $customMatch = PlatformSettingService::matchedBannedWord($text);
        if ($customMatch !== null) {
            return [
                'flagged' => true,
                'source' => 'banned_words',
                'categories' => ['banned_word'],
                'severity' => 'high',
                'reason' => "يحتوي النص على كلمة محظورة إدارياً ({$customMatch})",
            ];
        }

        $normalized = self::normalizeForLexicon($text);

        $wordPatterns = [
            'قحبة', 'قحاب', 'شرموطة', 'شراميط', 'منيوك', 'نيك', 'زبي', 'طبون', 'زبور', 'لوطي', 'عاهر', 'عاهرة',
            'ديوث', 'قواد', 'ولد القحبة', 'نعل بوك', 'ينعل بوك', 'ينعل ربك', 'نعل دينك', 'ينعل دينك', 'سب الدين',
            'زامل', 'نقش', 'طحان', 'عطاي', 'تفو عليك', 'يا كلب', 'يا حمار', 'انت حمار', 'حقير', 'خنزير',
            'connard', 'connasse', 'salope', 'enculé', 'encule', 'fils de pute', 'fdp', 'ntm', 'nique ta mere',
            'nique ta mère', 'batard', 'bâtard', 'pétasse', 'petasse', 'va te faire foutre',
            'fuck', 'fucking', 'motherfucker', 'bitch', 'asshole', 'whore', 'slut', 'dickhead', 'bastard',
            'nigger', 'faggot', 'kill yourself', 'child porn',
        ];

        foreach ($wordPatterns as $bad) {
            $needle = trim(self::normalizeForLexicon($bad));
            if ($needle !== '' && preg_match('/(^|[^\p{L}\p{N}])' . preg_quote($needle, '/') . '([^\p{L}\p{N}]|$)/u', $normalized)) {
                return [
                    'flagged' => true,
                    'source' => 'profanity_lexicon',
                    'categories' => ['profanity'],
                    'severity' => 'high',
                    'reason' => 'تم رصد ألفاظ بذيئة أو مسيئة مخالفة لمعايير مجتمع SETIFBOOK.',
                ];
            }
        }

        return null;
    }

    /**
     * Hybrid AI + Local Content Inspection for automatic moderation of posts & comments.
     */
    public static function inspectContent(?string $text, string $contentType = 'post', bool $forceAi = false): array
    {
        $text = trim((string) $text);
        if ($text === '') {
            return [
                'flagged' => false,
                'source' => 'none',
                'categories' => [],
                'severity' => 'none',
                'reason' => '',
            ];
        }

        $localHit = self::checkLocalLexicon($text);
        if ($localHit !== null) {
            return $localHit;
        }

        $aiEnabled = $forceAi || PlatformSettingService::getBool('ai_moderation_enabled', true);
        if (!$aiEnabled || !self::isConfigured()) {
            return [
                'flagged' => false,
                'source' => 'local_clean',
                'categories' => [],
                'severity' => 'none',
                'reason' => '',
            ];
        }

        $strictness = PlatformSettingService::get('ai_strictness', 'medium');

        $systemPrompt = "You are the automated AI Trust & Safety moderator for SETIFBOOK (an Algerian community social network in Sétif). "
            . "Analyze the user's {$contentType} (which may be in Arabic, Algerian Darija, French, Tamazight transliteration, or English). "
            . "Strictness level: {$strictness}. "
            . "Flag content ONLY if it contains: profanity/vulgarity/insults (كلام بذيء أو سب وشتم), blasphemy, hate speech, threats/violence, explicit sexual content, illegal drugs/weapons, or fraud/scam links. "
            . "Normal friendly discussion, sports rivalry (e.g. ES Sétif), news, opinions, or everyday greetings MUST NOT be flagged. "
            . "Respond ONLY with valid JSON: {\"flagged\": boolean, \"categories\": [\"profanity\"|\"hate_speech\"|\"harassment\"|\"sexual\"|\"violence_illegal\"|\"scam\"], \"severity\": \"none\"|\"low\"|\"medium\"|\"high\", \"reason\": \"short explanation in Arabic\"}";

        $resp = self::chatCompletion([
            ['role' => 'system', 'content' => $systemPrompt],
            ['role' => 'user', 'content' => mb_substr($text, 0, 2500)],
        ], null, 0.1, 450, 16);

        if (!$resp['ok']) {
            return [
                'flagged' => false,
                'source' => 'ai_unavailable_fallback',
                'categories' => [],
                'severity' => 'none',
                'reason' => '',
                'ai_error' => $resp['error'] ?? null,
            ];
        }

        $parsed = self::extractJsonObject($resp['content']);
        if (!is_array($parsed)) {
            return [
                'flagged' => false,
                'source' => 'ai_unparsed',
                'categories' => [],
                'severity' => 'none',
                'reason' => '',
            ];
        }

        $flagged = !empty($parsed['flagged']);
        if ($strictness === 'low' && ($parsed['severity'] ?? '') === 'low') {
            $flagged = false;
        }

        return [
            'flagged' => $flagged,
            'source' => 'openrouter_ai',
            'model' => $resp['model'] ?? self::activeModel(),
            'categories' => isset($parsed['categories']) && is_array($parsed['categories']) ? array_values($parsed['categories']) : [],
            'severity' => (string) ($parsed['severity'] ?? ($flagged ? 'medium' : 'none')),
            'reason' => (string) ($parsed['reason'] ?? ($flagged ? 'محتوى مخالف تم رصده بواسطة الذكاء الاصطناعي' : 'محتوى سليم وآمن')),
        ];
    }

    /**
     * Generate 1 or N social posts on a topic/prompt via OpenRouter free models.
     */
    public static function generatePosts(string $topic, int $count = 1, string $language = 'ar', string $tone = 'engaging', ?string $model = null): array
    {
        $count = max(1, min(10, $count));
        $langDesc = self::describeLanguage($language);

        $system = "You are a creative social media community content writer for SETIFBOOK (المنصة الاجتماعية لسطيف والجزائر). "
            . "Write authentic, engaging, natural social media posts without fake links or markdown code blocks. "
            . "Language: {$langDesc}. Tone: {$tone}. "
            . "Return ONLY a valid JSON object of the exact shape: "
            . "{\"posts\": [{\"body\": \"post text with tasteful emojis and hashtags\"}]} containing exactly {$count} distinct posts.";

        $userMsg = "الموضوع / البرومبت المطلوب:\n{$topic}\n\nقم بتوليد {$count} منشور(ات) متميزة وغير مكررة بصيغة JSON فقط.";

        $resp = self::chatCompletion([
            ['role' => 'system', 'content' => $system],
            ['role' => 'user', 'content' => $userMsg],
        ], $model, 0.75, 2400, 42);

        if (!$resp['ok']) {
            return $resp;
        }

        $parsed = self::extractJsonObject($resp['content']);
        $posts = [];

        if (is_array($parsed) && isset($parsed['posts']) && is_array($parsed['posts'])) {
            foreach ($parsed['posts'] as $item) {
                $body = is_string($item) ? trim($item) : trim((string) ($item['body'] ?? $item['content'] ?? ''));
                if ($body !== '') {
                    $posts[] = ['body' => $body];
                }
            }
        } elseif (trim($resp['content']) !== '') {
            $cleanPlain = trim(self::stripReasoningTags($resp['content']));
            if ($cleanPlain !== '') {
                $posts[] = ['body' => $cleanPlain];
            }
        }

        if (empty($posts)) {
            return [
                'ok' => false,
                'error' => 'لم يتمكن النموذج من تنسيق المنشورات المولدة. اضغط (🔄 جلب حي للنماذج الشغالة) لاختيار نموذج بديل.',
            ];
        }

        return [
            'ok' => true,
            'model' => $resp['model'],
            'failover_used' => !empty($resp['failover_used']),
            'posts' => array_slice($posts, 0, $count),
        ];
    }

    /**
     * Generate 1..5 Groups (with optional starter posts for each group) from a topic/prompt.
     */
    public static function generateGroups(string $topic, int $count = 1, string $privacy = 'public', int $postsPerGroup = 2, string $language = 'ar', ?string $model = null): array
    {
        $count = max(1, min(5, $count));
        $postsPerGroup = max(0, min(5, $postsPerGroup));
        $langDesc = self::describeLanguage($language);

        $system = "You are a community architect for SETIFBOOK (منصة سطيف والجزائر الاجتماعية). "
            . "Design vibrant community groups based on the admin's topic/prompt. "
            . "Language: {$langDesc}. "
            . "Return ONLY valid JSON of the exact shape: "
            . "{\"groups\": [{\"name\": \"Group Title (max 90 chars)\", \"description\": \"Compelling group description & rules (2-4 sentences)\", \"starter_posts\": [\"welcome/discussion post 1\", \"post 2\"]}]} "
            . "with exactly {$count} group(s), and {$postsPerGroup} starter_posts per group.";

        $userMsg = "الموضوع / البرومبت لإنشاء المجموعات:\n{$topic}\n\nقم بتوليد {$count} مجموعة (جروب) مع {$postsPerGroup} منشورات تفاعلية لكل مجموعة بصيغة JSON فقط.";

        $resp = self::chatCompletion([
            ['role' => 'system', 'content' => $system],
            ['role' => 'user', 'content' => $userMsg],
        ], $model, 0.75, 2600, 42);

        if (!$resp['ok']) {
            return $resp;
        }

        $parsed = self::extractJsonObject($resp['content']);
        $groups = [];

        if (is_array($parsed) && isset($parsed['groups']) && is_array($parsed['groups'])) {
            foreach ($parsed['groups'] as $g) {
                $name = trim((string) ($g['name'] ?? ''));
                if ($name === '') {
                    continue;
                }
                $starter = [];
                if (!empty($g['starter_posts']) && is_array($g['starter_posts'])) {
                    foreach ($g['starter_posts'] as $sp) {
                        $txt = is_string($sp) ? trim($sp) : trim((string) ($sp['body'] ?? ''));
                        if ($txt !== '') {
                            $starter[] = $txt;
                        }
                    }
                }
                $groups[] = [
                    'name' => mb_substr($name, 0, 130),
                    'description' => mb_substr(trim((string) ($g['description'] ?? '')), 0, 1800),
                    'privacy' => in_array($privacy, ['public', 'private'], true) ? $privacy : 'public',
                    'starter_posts' => array_slice($starter, 0, $postsPerGroup),
                ];
            }
        }

        if (empty($groups)) {
            return [
                'ok' => false,
                'error' => 'تعذر استخراج بيانات الجروب من استجابة النموذج. يرجى المحاولة مرة أخرى.',
            ];
        }

        return [
            'ok' => true,
            'model' => $resp['model'],
            'failover_used' => !empty($resp['failover_used']),
            'groups' => array_slice($groups, 0, $count),
        ];
    }

    private static function describeLanguage(string $lang): string
    {
        if ($lang === 'darija_setif' || $lang === 'dz') {
            return 'Warm Algerian / Sétifois Darija mixed naturally with clear Arabic (دارجة جزائرية سطايفية راقية ومفهومة ممزوجة بالعربية)';
        }
        if ($lang === 'fr') {
            return 'French (Français naturel et engageant)';
        }
        if ($lang === 'en') {
            return 'English';
        }
        return 'Modern clear Arabic (اللغة العربية الفصحى السلسة والجذابة)';
    }

    /**
     * Self-healing OpenRouter Chat Completions call:
     * 1) Skips known broken/rate-limited models via live circuit-breaker.
     * 2) Automatically tries live-fetched free models from https://openrouter.ai/api/v1/models.
     * 3) If cached candidates fail, performs an on-the-spot fresh live catalog pull from OpenRouter and retries newly discovered working models!
     * 4) Automatically saves the working model so subsequent requests succeed on the first shot.
     */
    public static function chatCompletion(array $messages, ?string $preferredModel = null, float $temperature = 0.7, int $maxTokens = 1500, int $timeoutSec = 35): array
    {
        $apiKey = self::resolveApiKey();
        if ($apiKey === '') {
            return [
                'ok' => false,
                'error' => 'مفتاح OPENROUTER_API_KEY غير مضاف بعد في متغيرات البيئة (Render Environment Variables).',
            ];
        }

        $endpoint = config('services.openrouter.endpoint') ?: 'https://openrouter.ai/api/v1/chat/completions';
        $deadMap = self::getDeadModelsMap();
        $lastWorking = self::getInternalSetting(self::LAST_WORKING_SETTING_KEY, '');

        // Build initial candidate list from active setting + last verified working + live catalog
        $candidates = [];
        $explicitRequested = ($preferredModel && trim($preferredModel) !== '') ? trim($preferredModel) : '';
        if ($explicitRequested !== '' && !isset($deadMap[$explicitRequested])) {
            $candidates[] = $explicitRequested;
        }
        if ($lastWorking !== '' && !isset($deadMap[$lastWorking])) {
            $candidates[] = $lastWorking;
        }
        $configured = trim((string) PlatformSettingService::get('ai_openrouter_model', ''));
        if ($configured !== '' && !isset($deadMap[$configured])) {
            $candidates[] = $configured;
        }

        $liveList = self::fetchLiveFreeModels(false);
        foreach (($liveList['models'] ?? []) as $m) {
            if (($m['status'] ?? '') !== 'cooldown' && !empty($m['id'])) {
                $candidates[] = $m['id'];
            }
            if (count($candidates) >= 9) {
                break;
            }
        }
        $candidates[] = 'openrouter/free';
        $candidates = array_slice(array_values(array_unique($candidates)), 0, 7);

        $attemptErrors = [];
        $triedSet = [];

        // Pass 1: Try ranked candidates; Pass 2 (only if all Pass 1 failed): Force fresh live fetch from OpenRouter /api/v1/models!
        for ($pass = 1; $pass <= 2; $pass++) {
            if ($pass === 2) {
                $freshLive = self::fetchLiveFreeModels(true);
                $candidates = [];
                foreach (($freshLive['models'] ?? []) as $fm) {
                    $fid = $fm['id'] ?? '';
                    if ($fid !== '' && !isset($triedSet[$fid]) && ($fm['status'] ?? '') !== 'cooldown') {
                        $candidates[] = $fid;
                    }
                    if (count($candidates) >= 4) {
                        break;
                    }
                }
                if (empty($candidates)) {
                    break;
                }
            }

            foreach ($candidates as $candidateModel) {
                if (isset($triedSet[$candidateModel])) {
                    continue;
                }
                $triedSet[$candidateModel] = true;

                // Keep per-attempt timeout bounded so multi-model failover stays well within client 75s budget
                $perModelTimeout = count($triedSet) === 1 ? min($timeoutSec, 24) : min($timeoutSec, 18);

                $single = self::attemptSingleModel(
                    $endpoint,
                    $apiKey,
                    $candidateModel,
                    $messages,
                    $temperature,
                    $maxTokens,
                    $perModelTimeout
                );

                if ($single['ok']) {
                    $resolvedModel = $single['resolved_model'] ?: $candidateModel;
                    self::markModelWorking($candidateModel);
                    if ($resolvedModel !== $candidateModel && strpos($resolvedModel, ':free') !== false) {
                        self::markModelWorking($resolvedModel);
                    }

                    $failoverUsed = count($triedSet) > 1 || ($explicitRequested !== '' && $candidateModel !== $explicitRequested);
                    if ($failoverUsed) {
                        $autoHealModel = ($candidateModel === 'openrouter/free' && strpos($resolvedModel, ':free') !== false)
                            ? $resolvedModel
                            : $candidateModel;
                        // Auto-heal saved model when previous default stopped working
                        PlatformSettingService::updateMany(['ai_openrouter_model' => $autoHealModel]);
                    }

                    return [
                        'ok' => true,
                        'model' => $resolvedModel,
                        'requested_model' => $candidateModel,
                        'failover_used' => $failoverUsed,
                        'content' => $single['content'],
                    ];
                }

                $errMsg = $single['error'] ?? ('HTTP ' . ($single['status'] ?? 0));
                $attemptErrors[] = [
                    'model' => $candidateModel,
                    'status' => $single['status'] ?? 0,
                    'error' => $errMsg,
                ];

                // ONLY stop early on HTTP 401 (Invalid / revoked OpenRouter API key)
                if (($single['status'] ?? 0) === 401) {
                    return [
                        'ok' => false,
                        'error' => self::humanizeOpenRouterError($errMsg, $attemptErrors),
                    ];
                }

                // Mark broken / rate-limited / 404 / 403 / 503 model in cooldown so next calls skip it immediately
                self::markModelDead($candidateModel, $errMsg);
            }
        }

        $lastErr = !empty($attemptErrors) ? ($attemptErrors[count($attemptErrors) - 1]['error'] ?? 'Unknown error') : 'Unknown OpenRouter error';
        return [
            'ok' => false,
            'error' => self::humanizeOpenRouterError($lastErr, $attemptErrors),
            'attempted_models' => $attemptErrors,
        ];
    }

    /**
     * Execute one completion attempt against a single OpenRouter model, automatically handling:
     * - Gemma / no-system-instruction models (merges system prompt into user message)
     * - Reasoning models (allocates token headroom & extracts content blocks cleanly)
     * - OpenRouter sub-provider fallbacks (`allow_fallbacks: true`)
     */
    private static function attemptSingleModel(
        string $endpoint,
        string $apiKey,
        string $modelId,
        array $messages,
        float $temperature,
        int $maxTokens,
        int $timeoutSec
    ): array {
        $idLower = strtolower($modelId);

        // Proactively merge system role for Gemma models (Google AI Studio rejects system/developer role on Gemma)
        $preparedMessages = (strpos($idLower, 'gemma') !== false)
            ? self::mergeSystemIntoUserMessages($messages)
            : $messages;

        // Reasoning models need extra token budget so <think> doesn't consume all output tokens
        $effectiveMaxTokens = $maxTokens;
        if (
            $effectiveMaxTokens < 500
            && (strpos($idLower, 'r1') !== false || strpos($idLower, 'thinking') !== false || strpos($idLower, 'qwq') !== false || strpos($idLower, 'qwen3') !== false)
        ) {
            $effectiveMaxTokens = 650;
        }

        $resp = self::sendCompletionHttp($endpoint, $apiKey, $modelId, $preparedMessages, $temperature, $effectiveMaxTokens, $timeoutSec);

        // If a non-Gemma model rejected `role: system` with 400 ("Developer instruction is not enabled" / "system role"), retry immediately with merged messages!
        if (
            !$resp['ok']
            && ($resp['status'] ?? 0) === 400
            && strpos($idLower, 'gemma') === false
            && preg_match('/system|developer instruction|role/i', (string) ($resp['error'] ?? ''))
        ) {
            $merged = self::mergeSystemIntoUserMessages($messages);
            if ($merged !== $preparedMessages) {
                $resp = self::sendCompletionHttp($endpoint, $apiKey, $modelId, $merged, $temperature, $effectiveMaxTokens, $timeoutSec);
            }
        }

        return $resp;
    }

    private static function sendCompletionHttp(
        string $endpoint,
        string $apiKey,
        string $modelId,
        array $messages,
        float $temperature,
        int $maxTokens,
        int $timeoutSec
    ): array {
        $bodyArr = [
            'model' => $modelId,
            'messages' => $messages,
            'temperature' => $temperature,
            'max_tokens' => $maxTokens,
            'provider' => [
                'allow_fallbacks' => true,
            ],
        ];

        $payload = json_encode($bodyArr, JSON_UNESCAPED_UNICODE);
        $http = self::postJson($endpoint, $payload, [
            'Authorization: Bearer ' . $apiKey,
            'Content-Type: application/json',
            'HTTP-Referer: ' . (config('app.url') ?: 'https://algeriabook.onrender.com'),
            'X-Title: SETIFBOOK',
        ], $timeoutSec);

        if ($http['status'] >= 200 && $http['status'] < 300 && !empty($http['body'])) {
            $decoded = json_decode($http['body'], true);

            // OpenRouter sometimes embeds an upstream error inside a 200 payload
            if (!empty($decoded['error']['message'])) {
                return [
                    'ok' => false,
                    'status' => (int) ($decoded['error']['code'] ?? 502),
                    'error' => (string) $decoded['error']['message'],
                ];
            }

            $msgObj = $decoded['choices'][0]['message'] ?? [];
            $content = self::extractMessageText($msgObj);

            if ($content !== '') {
                return [
                    'ok' => true,
                    'status' => $http['status'],
                    'resolved_model' => (string) ($decoded['model'] ?? $modelId),
                    'content' => $content,
                ];
            }

            return [
                'ok' => false,
                'status' => $http['status'],
                'error' => 'Empty model completion response',
            ];
        }

        $errMsg = '';
        if (!empty($http['body'])) {
            $errJson = json_decode($http['body'], true);
            $rawErr = $errJson['error']['message'] ?? '';
            $metaRaw = $errJson['error']['metadata']['raw'] ?? '';
            $errMsg = trim($rawErr . ($metaRaw && is_string($metaRaw) ? (' — ' . mb_substr($metaRaw, 0, 140)) : ''));
        }
        if ($errMsg === '') {
            $errMsg = $http['error'] ?: ('HTTP ' . $http['status']);
        }

        return [
            'ok' => false,
            'status' => $http['status'],
            'error' => $errMsg,
        ];
    }

    /**
     * Extract text cleanly whether OpenRouter returns a string, structured content blocks, or reasoning fallback.
     */
    private static function extractMessageText(array $msgObj): string
    {
        $rawContent = $msgObj['content'] ?? null;
        $text = '';

        if (is_string($rawContent)) {
            $text = trim(self::stripReasoningTags($rawContent));
        } elseif (is_array($rawContent)) {
            $parts = [];
            foreach ($rawContent as $part) {
                if (is_string($part)) {
                    $parts[] = $part;
                } elseif (is_array($part) && isset($part['text']) && is_string($part['text'])) {
                    $parts[] = $part['text'];
                }
            }
            $text = trim(self::stripReasoningTags(implode("\n", $parts)));
        }

        // Fallback if a reasoning model put a JSON object inside `reasoning` while leaving `content` empty
        if ($text === '' && !empty($msgObj['reasoning']) && is_string($msgObj['reasoning'])) {
            $maybeJson = self::extractJsonObject($msgObj['reasoning']);
            if (is_array($maybeJson)) {
                $text = json_encode($maybeJson, JSON_UNESCAPED_UNICODE);
            }
        }

        return $text;
    }

    /**
     * Fold `role: system` messages into the first `role: user` message for models that forbid system instructions.
     */
    public static function mergeSystemIntoUserMessages(array $messages): array
    {
        $sysParts = [];
        $others = [];

        foreach ($messages as $m) {
            if (($m['role'] ?? '') === 'system') {
                $c = trim((string) ($m['content'] ?? ''));
                if ($c !== '') {
                    $sysParts[] = $c;
                }
            } else {
                $others[] = $m;
            }
        }

        if (empty($sysParts)) {
            return $messages;
        }

        $sysHeader = implode("\n\n", $sysParts);
        if (!empty($others) && ($others[0]['role'] ?? '') === 'user') {
            $others[0]['content'] = $sysHeader . "\n\n---\n\n" . ($others[0]['content'] ?? '');
            return $others;
        }

        array_unshift($others, ['role' => 'user', 'content' => $sysHeader]);
        return $others;
    }

    /**
     * Translate cryptic OpenRouter errors into clear actionable Arabic/French/English guidance.
     */
    private static function humanizeOpenRouterError(string $lastError, array $attemptLog = []): string
    {
        $combined = $lastError;
        foreach ($attemptLog as $row) {
            $combined .= ' | ' . ($row['error'] ?? '');
        }

        if (stripos($combined, 'User not found') !== false || stripos($combined, 'Invalid API key') !== false || stripos($combined, 'No auth credentials') !== false) {
            return 'مفتاح OPENROUTER_API_KEY غير صالح أو منتهي الصلاحية في إعدادات Render. يرجى التحقق من المفتاح.';
        }

        $allDataPolicy = !empty($attemptLog);
        foreach ($attemptLog as $row) {
            if (stripos((string) ($row['error'] ?? ''), 'data policy') === false && stripos((string) ($row['error'] ?? ''), 'settings/privacy') === false) {
                $allDataPolicy = false;
                break;
            }
        }
        if ($allDataPolicy || (stripos($lastError, 'data policy') !== false && count($attemptLog) <= 1)) {
            return 'يرجى تفعيل استخدام النماذج المجانية في حسابك على OpenRouter عبر الرابط: https://openrouter.ai/settings/privacy (فعّل خيار Enable free endpoints ثم أعد المحاولة).';
        }

        return 'OpenRouter (' . count($attemptLog) . ' نماذج مجربة): ' . $lastError;
    }

    // ==================== CIRCUIT BREAKER & PERSISTENT INTERNAL STATE ====================

    public static function getDeadModelsMap(): array
    {
        $raw = self::getInternalSetting(self::DEAD_MODELS_SETTING_KEY, '');
        if ($raw === '') {
            return [];
        }
        $decoded = json_decode($raw, true);
        if (!is_array($decoded)) {
            return [];
        }

        $now = time();
        $activeDead = [];
        $changed = false;
        foreach ($decoded as $modelId => $info) {
            $ts = (int) ($info['ts'] ?? 0);
            if (($now - $ts) < self::DEAD_COOLDOWN_SEC) {
                $activeDead[$modelId] = $info;
            } else {
                $changed = true;
            }
        }

        if ($changed) {
            self::setInternalSetting(self::DEAD_MODELS_SETTING_KEY, json_encode($activeDead, JSON_UNESCAPED_UNICODE));
        }

        return $activeDead;
    }

    public static function markModelDead(string $modelId, string $reason = ''): void
    {
        $modelId = trim($modelId);
        // Never permanently block the dynamic openrouter/free router for long — give it at most 2 min cooldown
        if ($modelId === '' || $modelId === 'openrouter/free') {
            return;
        }
        $map = self::getDeadModelsMap();
        $map[$modelId] = [
            'ts' => time(),
            'reason' => mb_substr($reason, 0, 180),
        ];
        self::setInternalSetting(self::DEAD_MODELS_SETTING_KEY, json_encode($map, JSON_UNESCAPED_UNICODE));
    }

    public static function markModelWorking(string $modelId): void
    {
        $modelId = trim($modelId);
        if ($modelId === '') {
            return;
        }
        $map = self::getDeadModelsMap();
        if (isset($map[$modelId])) {
            unset($map[$modelId]);
            self::setInternalSetting(self::DEAD_MODELS_SETTING_KEY, json_encode($map, JSON_UNESCAPED_UNICODE));
        }
        self::setInternalSetting(self::LAST_WORKING_SETTING_KEY, $modelId);
    }

    public static function clearDeadModels(): void
    {
        self::setInternalSetting(self::DEAD_MODELS_SETTING_KEY, '{}');
    }

    public static function getLastWorkingModel(): string
    {
        return self::getInternalSetting(self::LAST_WORKING_SETTING_KEY, '');
    }

    private static function getInternalSetting(string $key, string $default = ''): string
    {
        $memKey = 'or_internal_' . $key;
        $cached = Cache::get($memKey);
        if (is_string($cached)) {
            return $cached;
        }
        try {
            $row = PlatformSetting::where('key', $key)->first(['value']);
            if ($row && is_string($row->value)) {
                Cache::put($memKey, $row->value, 180);
                return $row->value;
            }
        } catch (\Throwable $e) {}
        return $default;
    }

    private static function setInternalSetting(string $key, string $value): void
    {
        $memKey = 'or_internal_' . $key;
        Cache::put($memKey, $value, 180);
        try {
            PlatformSetting::updateOrCreate(
                ['key' => $key],
                [
                    'value' => $value,
                    'group' => 'internal_keys',
                ]
            );
        } catch (\Throwable $e) {}
    }

    private static function getJson(string $url, array $headers, int $timeoutSec): array
    {
        if (function_exists('curl_init')) {
            $ch = curl_init($url);
            curl_setopt_array($ch, [
                CURLOPT_HTTPGET => true,
                CURLOPT_HTTPHEADER => $headers,
                CURLOPT_RETURNTRANSFER => true,
                CURLOPT_FOLLOWLOCATION => true,
                CURLOPT_TIMEOUT => $timeoutSec,
                CURLOPT_CONNECTTIMEOUT => 8,
            ]);
            $body = curl_exec($ch);
            $status = (int) curl_getinfo($ch, CURLINFO_HTTP_CODE);
            $err = curl_error($ch);
            curl_close($ch);

            return [
                'status' => $status,
                'body' => is_string($body) ? $body : '',
                'error' => $err ?: null,
            ];
        }

        $ctx = stream_context_create([
            'http' => [
                'method' => 'GET',
                'header' => implode("\r\n", $headers),
                'timeout' => $timeoutSec,
                'ignore_errors' => true,
            ],
        ]);
        $body = @file_get_contents($url, false, $ctx);
        $status = 0;
        if (isset($http_response_header[0]) && preg_match('/\s(\d{3})\s/', $http_response_header[0], $m)) {
            $status = (int) $m[1];
        }
        return [
            'status' => $status,
            'body' => is_string($body) ? $body : '',
            'error' => $body === false ? 'Stream GET failed' : null,
        ];
    }

    private static function postJson(string $url, string $jsonBody, array $headers, int $timeoutSec): array
    {
        if (function_exists('curl_init')) {
            $ch = curl_init($url);
            curl_setopt_array($ch, [
                CURLOPT_POST => true,
                CURLOPT_POSTFIELDS => $jsonBody,
                CURLOPT_HTTPHEADER => $headers,
                CURLOPT_RETURNTRANSFER => true,
                CURLOPT_TIMEOUT => $timeoutSec,
                CURLOPT_CONNECTTIMEOUT => 10,
            ]);
            $body = curl_exec($ch);
            $status = (int) curl_getinfo($ch, CURLINFO_HTTP_CODE);
            $err = curl_error($ch);
            curl_close($ch);

            return [
                'status' => $status,
                'body' => is_string($body) ? $body : '',
                'error' => $err ?: null,
            ];
        }

        $ctx = stream_context_create([
            'http' => [
                'method' => 'POST',
                'header' => implode("\r\n", $headers),
                'content' => $jsonBody,
                'timeout' => $timeoutSec,
                'ignore_errors' => true,
            ],
        ]);
        $body = @file_get_contents($url, false, $ctx);
        $status = 0;
        if (isset($http_response_header[0]) && preg_match('/\s(\d{3})\s/', $http_response_header[0], $m)) {
            $status = (int) $m[1];
        }
        return [
            'status' => $status,
            'body' => is_string($body) ? $body : '',
            'error' => $body === false ? 'Stream request failed' : null,
        ];
    }

    public static function stripReasoningTags(string $raw): string
    {
        $clean = preg_replace('/<think>.*?<\/think>/is', '', $raw);
        $clean = preg_replace('/^```(?:json)?\s*|\s*```$/m', '', trim($clean));
        return trim($clean);
    }

    public static function extractJsonObject(string $raw): ?array
    {
        $clean = self::stripReasoningTags($raw);
        $direct = json_decode($clean, true);
        if (is_array($direct)) {
            return $direct;
        }

        $firstBrace = strpos($clean, '{');
        $lastBrace = strrpos($clean, '}');
        if ($firstBrace !== false && $lastBrace !== false && $lastBrace > $firstBrace) {
            $slice = substr($clean, $firstBrace, $lastBrace - $firstBrace + 1);
            $parsed = json_decode($slice, true);
            if (is_array($parsed)) {
                return $parsed;
            }
        }
        return null;
    }
}
