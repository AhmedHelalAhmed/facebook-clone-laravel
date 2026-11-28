<?php

namespace App\Services;

class OpenRouterAiService
{
    public static function availableFreeModels(): array
    {
        return [
            ['id' => 'openrouter/free', 'label' => 'OpenRouter Auto-Free Router (موصى به — مجاني تلقائي)'],
            ['id' => 'meta-llama/llama-3.3-70b-instruct:free', 'label' => 'Meta Llama 3.3 70B Instruct (Free)'],
            ['id' => 'google/gemma-3-27b-it:free', 'label' => 'Google Gemma 3 27B IT (Free)'],
            ['id' => 'mistralai/mistral-small-3.1-24b-instruct:free', 'label' => 'Mistral Small 3.1 24B (Free)'],
            ['id' => 'qwen/qwen3-235b-a22b:free', 'label' => 'Qwen 3 235B A22B (Free)'],
            ['id' => 'deepseek/deepseek-chat-v3-0324:free', 'label' => 'DeepSeek Chat V3 (Free)'],
        ];
    }

    public static function resolveApiKey(): string
    {
        $candidates = [
            config('services.openrouter.key'),
            getenv('OPENROUTER_API_KEY'),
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
        if ($override && trim($override) !== '') {
            return trim($override);
        }
        $fromSetting = PlatformSettingService::get('ai_openrouter_model', '');
        if ($fromSetting && trim($fromSetting) !== '') {
            return trim($fromSetting);
        }
        $fromEnv = getenv('OPENROUTER_MODEL') ?: config('services.openrouter.model');
        return ($fromEnv && trim($fromEnv) !== '') ? trim($fromEnv) : 'openrouter/free';
    }

    /**
     * Normalize Arabic/Latin text to catch obfuscated profanity (e.g. tatweel, harakat, separators).
     */
    public static function normalizeForLexicon(string $text): string
    {
        $lower = mb_strtolower($text, 'UTF-8');
        // Strip Arabic tatweel & tashkeel
        $clean = preg_replace('/[\x{0640}\x{064B}-\x{065F}\x{0670}]/u', '', $lower);
        // Normalize Alef variants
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

        // 1. Custom admin banned_words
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

        // 2. Built-in multilingual explicit profanity / severe abuse patterns
        $normalized = self::normalizeForLexicon($text);

        $wordPatterns = [
            // Arabic & Algerian Darija profanity / insults / blasphemy
            'قحبة', 'قحاب', 'شرموطة', 'شراميط', 'منيوك', 'نيك', 'زبي', 'طبون', 'زبور', 'لوطي', 'عاهر', 'عاهرة',
            'ديوث', 'قواد', 'ولد القحبة', 'نعل بوك', 'ينعل بوك', 'ينعل ربك', 'نعل دينك', 'ينعل دينك', 'سب الدين',
            'زامل', 'نقش', 'طحان', 'عطاي', 'تفو عليك', 'يا كلب', 'يا حمار', 'انت حمار', 'حقير', 'خنزير',
            // French profanity / insults
            'connard', 'connasse', 'salope', 'enculé', 'encule', 'fils de pute', 'fdp', 'ntm', 'nique ta mere',
            'nique ta mère', 'batard', 'bâtard', 'pétasse', 'petasse', 'va te faire foutre',
            // English profanity / slurs / severe harm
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

        // Fast local lexicon & banned_words check first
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
        ], null, 0.1, 350, 14);

        if (!$resp['ok']) {
            // Fail-open on transient network error so normal community posting is not broken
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
        ], $model, 0.75, 2400, 45);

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
        } elseif ($count === 1 && trim($resp['content']) !== '') {
            $posts[] = ['body' => trim(self::stripReasoningTags($resp['content']))];
        }

        if (empty($posts)) {
            return [
                'ok' => false,
                'error' => 'لم يتمكن النموذج من تنسيق المنشورات المولدة. جرب إعادة المحاولة أو اختيار نموذج مجاني آخر.',
            ];
        }

        return [
            'ok' => true,
            'model' => $resp['model'],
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
        ], $model, 0.75, 2600, 45);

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
            'groups' => array_slice($groups, 0, $count),
        ];
    }

    private static function describeLanguage(string $lang): string
    {
        if ($lang === 'darija_setif') {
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
     * Call OpenRouter Chat Completions API with automatic free-model fallback.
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

        $primary = self::activeModel($preferredModel);
        $modelsToTry = array_values(array_unique([
            $primary,
            'openrouter/free',
            'google/gemma-3-27b-it:free',
            'meta-llama/llama-3.3-70b-instruct:free',
        ]));

        $endpoint = config('services.openrouter.endpoint') ?: 'https://openrouter.ai/api/v1/chat/completions';
        $lastError = 'Unknown OpenRouter error';

        foreach ($modelsToTry as $candidateModel) {
            $payload = json_encode([
                'model' => $candidateModel,
                'messages' => $messages,
                'temperature' => $temperature,
                'max_tokens' => $maxTokens,
            ], JSON_UNESCAPED_UNICODE);

            $http = self::postJson($endpoint, $payload, [
                'Authorization: Bearer ' . $apiKey,
                'Content-Type: application/json',
                'HTTP-Referer: ' . (config('app.url') ?: 'https://setifbook.onrender.com'),
                'X-Title: SETIFBOOK',
            ], $timeoutSec);

            if ($http['status'] >= 200 && $http['status'] < 300 && !empty($http['body'])) {
                $decoded = json_decode($http['body'], true);
                $content = $decoded['choices'][0]['message']['content'] ?? null;
                if (is_string($content) && trim($content) !== '') {
                    return [
                        'ok' => true,
                        'model' => $decoded['model'] ?? $candidateModel,
                        'content' => $content,
                    ];
                }
            }

            if (!empty($http['body'])) {
                $errJson = json_decode($http['body'], true);
                $lastError = $errJson['error']['message'] ?? ('HTTP ' . $http['status']);
            } else {
                $lastError = $http['error'] ?: ('HTTP ' . $http['status']);
            }

            // If 401 Unauthorized (invalid API key), stop retrying immediately
            if ($http['status'] === 401 || $http['status'] === 403) {
                break;
            }
        }

        return [
            'ok' => false,
            'error' => 'OpenRouter: ' . $lastError,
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
