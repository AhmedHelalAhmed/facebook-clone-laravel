<?php

namespace App\Http\Middleware;

use Closure;
use Fideloper\Proxy\TrustProxies as Middleware;
use Illuminate\Http\Request;

class TrustProxies extends Middleware
{
    /**
     * The trusted proxies for this application.
     *
     * @var array|string
     */
    protected $proxies = '*';

    /**
     * The headers that should be used to detect proxies.
     *
     * @var int
     */
    protected $headers = Request::HEADER_X_FORWARDED_ALL;

    public function handle($request, Closure $next)
    {
        if (!$request->headers->has('Authorization')) {
            $fallback = $request->headers->get('X-Authorization')
                ?: $request->server('REDIRECT_HTTP_AUTHORIZATION')
                ?: $request->server('HTTP_AUTHORIZATION');
            if ($fallback) {
                $request->headers->set('Authorization', $fallback);
            }
        }

        return parent::handle($request, $next);
    }
}
