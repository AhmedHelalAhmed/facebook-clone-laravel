<?php

namespace App\Http\Controllers;

use Illuminate\Http\Request;

class AppController extends Controller
{
    public function index()
    {
        return view('home');
    }

    public function downloadApk()
    {
        $candidates = [
            base_path('download/setifbook-lite.apk'),
            base_path('dist/download/setifbook-lite.apk'),
            public_path('download/setifbook-lite.apk'),
        ];

        foreach ($candidates as $path) {
            if (is_file($path)) {
                return response()->download($path, 'setifbook-lite.apk', [
                    'Content-Type' => 'application/vnd.android.package-archive',
                    'Cache-Control' => 'no-cache, must-revalidate',
                ]);
            }
        }

        abort(404, 'SETIFBOOK Lite APK not found.');
    }

    public function pingLite(Request $request)
    {
        return response()->json([
            'app' => 'SETIFBOOK',
            'lite' => true,
            'version' => '1.0.0',
            'url' => url('/'),
        ], 200, [
            'Access-Control-Allow-Origin' => '*',
            'Access-Control-Allow-Methods' => 'GET, OPTIONS',
        ]);
    }
}
