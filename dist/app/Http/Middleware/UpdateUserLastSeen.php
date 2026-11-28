<?php

namespace App\Http\Middleware;

use Closure;

class UpdateUserLastSeen
{
    public function handle($request, Closure $next)
    {
        $user = $request->user();
        if ($user) {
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
