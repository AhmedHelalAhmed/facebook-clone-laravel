<?php

namespace App\Http\Middleware;

use App\Services\RbacService;
use Closure;

class RequireSuperAdmin
{
    public function handle($request, Closure $next)
    {
        $user = $request->user();
        if (!$user) {
            return response()->json(['message' => 'Unauthenticated'], 401);
        }

        RbacService::ensureUserDefaultRole($user);

        if (!$user->isSuperAdmin()) {
            return response()->json(['message' => 'Forbidden: Super Admin permission required.'], 403);
        }

        return $next($request);
    }
}
