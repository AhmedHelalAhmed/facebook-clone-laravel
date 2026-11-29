<?php

namespace App\Services;

use App\AuditLog;
use App\ModerationAction;
use Illuminate\Http\Request;

class AuditService
{
    public static function log(
        ?int $actorId,
        string $action,
        string $targetType,
        ?int $targetId = null,
        string $scope = 'platform',
        ?array $oldValues = null,
        ?array $newValues = null,
        ?string $reason = null,
        ?Request $request = null
    ): AuditLog {
        $ip = null;
        if ($request) {
            $ip = $request->ip();
        } elseif (app()->bound('request')) {
            $ip = request()->ip();
        }

        return AuditLog::create([
            'actor_id' => $actorId,
            'action' => $action,
            'target_type' => $targetType,
            'target_id' => $targetId,
            'scope' => $scope,
            'old_values' => $oldValues,
            'new_values' => $newValues,
            'reason' => $reason,
            'ip_address' => $ip ? substr($ip, 0, 64) : null,
        ]);
    }

    public static function recordModeration(
        int $actorId,
        string $targetType,
        int $targetId,
        string $actionType,
        string $scope = 'platform',
        ?int $reportId = null,
        ?string $reason = null,
        ?string $notes = null
    ): ModerationAction {
        return ModerationAction::create([
            'actor_id' => $actorId,
            'report_id' => $reportId,
            'target_type' => $targetType,
            'target_id' => $targetId,
            'scope' => $scope,
            'action_type' => $actionType,
            'reason' => $reason,
            'notes' => $notes,
        ]);
    }
}
