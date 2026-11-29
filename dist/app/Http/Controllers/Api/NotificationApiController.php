<?php

namespace App\Http\Controllers\Api;

use App\AppNotification;
use App\Http\Controllers\Controller;
use App\Services\SocialSerializer;
use Illuminate\Http\Request;

class NotificationApiController extends Controller
{
    public function index(Request $request)
    {
        $viewer = $request->user();

        $notifications = AppNotification::with('actor')
            ->where('user_id', $viewer->id)
            ->orderBy('created_at', 'desc')
            ->orderBy('id', 'desc')
            ->limit(50)
            ->get();

        $unreadCount = AppNotification::where('user_id', $viewer->id)
            ->whereNull('read_at')
            ->count();

        return response()->json([
            'notifications' => $notifications->map(function (AppNotification $n) {
                return SocialSerializer::notification($n);
            })->values(),
            'unread_count' => $unreadCount,
        ]);
    }

    public function markRead(Request $request, $notificationId)
    {
        $viewer = $request->user();
        $notif = AppNotification::where('id', $notificationId)
            ->where('user_id', $viewer->id)
            ->firstOrFail();

        if (!$notif->read_at) {
            $notif->read_at = now();
            $notif->save();
        }

        return response()->json([
            'unread_count' => AppNotification::where('user_id', $viewer->id)->whereNull('read_at')->count(),
        ]);
    }

    public function markAllRead(Request $request)
    {
        $viewer = $request->user();
        AppNotification::where('user_id', $viewer->id)
            ->whereNull('read_at')
            ->update(['read_at' => now()]);

        return response()->json(['unread_count' => 0]);
    }
}
