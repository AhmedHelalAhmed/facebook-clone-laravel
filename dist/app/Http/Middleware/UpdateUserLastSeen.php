<?php

namespace App\Http\Middleware;

use App\Services\RbacService;
use Closure;
use Illuminate\Support\Facades\Auth;

class UpdateUserLastSeen
{
    public function handle($request, Closure $next)
    {
        $user = $request->user();

        $reqLocale = $request->input('locale') ?: ($user ? $user->locale : null);
        if ($reqLocale && in_array($reqLocale, ['fr', 'ar', 'en'], true)) {
            app()->setLocale($reqLocale);
        }

        if ($user) {
            RbacService::ensureBootstrapped();

            if ($user->isRestricted()) {
                if ($request->expectsJson() || $request->is('api/*')) {
                    return response()->json([
                        'message' => 'Account restricted (' . $user->effectiveStatus() . '). ' . ($user->ban_reason ?: ''),
                        'account_status' => $user->effectiveStatus(),
                    ], 403);
                }

                if (!$request->is('logout')) {
                    Auth::guard('web')->logout();
                    $request->session()->invalidate();
                    return redirect()->route('login')->withErrors([
                        'email' => 'Account ' . $user->effectiveStatus() . ($user->ban_reason ? ': ' . $user->ban_reason : '.'),
                    ]);
                }
            }

            if (!$user->last_seen_at || $user->last_seen_at->lt(now()->subSeconds(30))) {
                $user->timestamps = false;
                $user->last_seen_at = now();
                $user->save();
                $user->timestamps = true;
            }
        }

        return $next($request);
    }
}
