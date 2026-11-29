<?php

namespace App\Services;

use App\PlatformSetting;
use Illuminate\Support\Facades\Cache;

class PlatformSettingService
{
    private static $memo = null;

    public static function defaults(): array
    {
        return [
            'site_name' => ['value' => 'SETIFBOOK', 'group' => 'general'],
            'site_description' => ['value' => 'المنصة الاجتماعية السطايفية الجزائرية — SETIFBOOK', 'group' => 'general'],
            'registration_enabled' => ['value' => '1', 'group' => 'registration'],
            'default_post_visibility' => ['value' => 'public', 'group' => 'privacy'],
            'allow_friend_requests_global' => ['value' => '1', 'group' => 'privacy'],
            'notifications_enabled' => ['value' => '1', 'group' => 'notifications'],
            'max_post_length' => ['value' => '5000', 'group' => 'content'],
            'block_banned_words' => ['value' => '1', 'group' => 'moderation'],
            'banned_words' => ['value' => '', 'group' => 'moderation'],
            // Super Admin is strictly restricted to the first created account forever
            'open_super_admin_locked_forever' => ['value' => '1', 'group' => 'security'],
            // OpenRouter AI Moderation & Generation Settings
            'ai_moderation_enabled' => ['value' => '1', 'group' => 'ai'],
            'ai_moderation_action' => ['value' => 'block', 'group' => 'ai'],
            'ai_strictness' => ['value' => 'medium', 'group' => 'ai'],
            'ai_openrouter_model' => ['value' => 'openrouter/free', 'group' => 'ai'],
        ];
    }

    private static function rawMap(): array
    {
        if (self::$memo !== null) {
            return self::$memo;
        }

        self::$memo = Cache::remember('platform_settings_raw_v4', 300, function () {
            $defaults = self::defaults();
            $map = [];
            foreach ($defaults as $k => $meta) {
                $map[$k] = (string) $meta['value'];
            }
            try {
                $rows = PlatformSetting::where('group', '!=', 'internal_keys')->get(['key', 'value']);
                foreach ($rows as $row) {
                    $map[$row->key] = (string) $row->value;
                }
            } catch (\Throwable $e) {}
            // Always keep open_super_admin_locked_forever = '1'
            $map['open_super_admin_locked_forever'] = '1';
            return $map;
        });

        return self::$memo;
    }

    public static function clearCache(): void
    {
        self::$memo = null;
        Cache::forget('platform_settings_raw_v4');
    }

    public static function all(): array
    {
        $result = self::rawMap();

        foreach (['registration_enabled', 'allow_friend_requests_global', 'notifications_enabled', 'block_banned_words', 'open_super_admin_locked_forever', 'ai_moderation_enabled'] as $bKey) {
            if (array_key_exists($bKey, $result)) {
                $result[$bKey] = in_array(strtolower((string) $result[$bKey]), ['1', 'true', 'yes', 'on'], true);
            }
        }
        if (isset($result['max_post_length'])) {
            $result['max_post_length'] = (int) $result['max_post_length'];
        }

        return $result;
    }

    public static function get(string $key, $default = null)
    {
        $map = self::rawMap();
        return array_key_exists($key, $map) ? $map[$key] : $default;
    }

    public static function getBool(string $key, bool $default = true): bool
    {
        $val = self::get($key, $default ? '1' : '0');
        return in_array(strtolower((string) $val), ['1', 'true', 'yes', 'on'], true);
    }

    public static function updateMany(array $values, ?int $updatedBy = null): array
    {
        $defaults = self::defaults();
        foreach ($values as $key => $val) {
            if (!is_string($key) || $key === '' || strpos($key, 'passport_oauth_') === 0) {
                continue;
            }
            if ($key === 'open_super_admin_locked_forever') {
                continue;
            }

            $group = $defaults[$key]['group'] ?? 'general';
            $strVal = is_bool($val) ? ($val ? '1' : '0') : (is_scalar($val) ? (string) $val : json_encode($val));

            PlatformSetting::updateOrCreate(
                ['key' => $key],
                [
                    'value' => $strVal,
                    'group' => $group,
                    'updated_by' => $updatedBy,
                ]
            );
        }
        self::clearCache();
        return self::all();
    }

    public static function matchedBannedWord(?string $text): ?string
    {
        if (!$text || trim($text) === '') {
            return null;
        }
        $raw = (string) self::get('banned_words', '');
        if (trim($raw) === '') {
            return null;
        }

        $words = preg_split('/[\r\n,;]+/', $raw);
        $lowerText = mb_strtolower($text);

        foreach ($words as $w) {
            $term = mb_strtolower(trim($w));
            if ($term !== '' && mb_strpos($lowerText, $term) !== false) {
                return $term;
            }
        }
        return null;
    }
}
