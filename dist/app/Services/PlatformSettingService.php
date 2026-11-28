<?php

namespace App\Services;

use App\PlatformSetting;

class PlatformSettingService
{
    public static function defaults(): array
    {
        return [
            'site_name' => ['value' => 'SETIFBOOK', 'group' => 'general'],
            'site_description' => ['value' => 'Plateforme sociale communautaire SETIFBOOK', 'group' => 'general'],
            'registration_enabled' => ['value' => '1', 'group' => 'registration'],
            'default_post_visibility' => ['value' => 'public', 'group' => 'privacy'],
            'allow_friend_requests_global' => ['value' => '1', 'group' => 'privacy'],
            'notifications_enabled' => ['value' => '1', 'group' => 'notifications'],
            'max_post_length' => ['value' => '5000', 'group' => 'content'],
            'block_banned_words' => ['value' => '1', 'group' => 'moderation'],
            'banned_words' => ['value' => '', 'group' => 'moderation'],
        ];
    }

    public static function all(): array
    {
        $defaults = self::defaults();
        $stored = PlatformSetting::all()->keyBy('key');

        $result = [];
        foreach ($defaults as $key => $meta) {
            $result[$key] = $stored->has($key) ? (string) $stored->get($key)->value : $meta['value'];
        }
        foreach ($stored as $key => $row) {
            if (!array_key_exists($key, $result)) {
                $result[$key] = (string) $row->value;
            }
        }
        return $result;
    }

    public static function get(string $key, ?string $default = null): ?string
    {
        $row = PlatformSetting::where('key', $key)->first();
        if ($row) {
            return (string) $row->value;
        }
        $defaults = self::defaults();
        return $defaults[$key]['value'] ?? $default;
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
            if (!is_string($key) || $key === '') {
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
