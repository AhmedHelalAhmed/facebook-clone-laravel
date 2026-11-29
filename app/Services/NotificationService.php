<?php

namespace App\Services;

use App\AppNotification;

class NotificationService
{
    public static function notify(
        int $recipientUserId,
        ?int $actorUserId,
        string $type,
        ?string $targetType = null,
        ?int $targetId = null,
        array $data = []
    ): ?AppNotification {
        if ($actorUserId !== null && $recipientUserId === $actorUserId) {
            return null;
        }

        return AppNotification::create([
            'user_id' => $recipientUserId,
            'actor_id' => $actorUserId,
            'type' => $type,
            'target_type' => $targetType,
            'target_id' => $targetId,
            'data' => !empty($data) ? json_encode($data, JSON_UNESCAPED_UNICODE) : null,
        ]);
    }
}
