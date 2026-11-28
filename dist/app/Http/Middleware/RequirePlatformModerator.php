<?php

namespace App\Http\Middleware;

use App\Services\RbacService;
use Closure;

class RequirePlatformModerator
{
    public function handle($request, Closure $next)
    {
        $user = $request->user();
        if (!$user) {
            return response()->json(['message' => 'Unauthenticated'], 401);
        }

        RbacService::ensureBootstrapped();

        if (!$user->isPlatformModerator()) {
            return response()->json(['message' => 'Forbidden: Platform Moderator permission required.'], 403);
        }

        return $next($request);
    }
}
