<?php

namespace App\Http\Controllers\Api;

use App\Http\Controllers\Controller;
use App\Services\PlatformSettingService;
use App\Services\RbacService;
use App\User;
use Illuminate\Http\Request;
use Illuminate\Support\Facades\DB;
use Illuminate\Support\Facades\Hash;
use Laravel\Passport\ClientRepository;

class MobileAuthApiController extends Controller
{
    private function ensurePersonalAccessClient(): void
    {
        if (DB::table('oauth_personal_access_clients')->count() === 0) {
            $clients = new ClientRepository();
            $clients->createPersonalAccessClient(
                null,
                'SETIFBOOK Personal Access Client',
                config('app.url', 'http://localhost')
            );
        }
    }

    private function buildUserPayload(User $user): array
    {
        RbacService::ensureUserDefaultRole($user);
        $user->last_seen_at = now();
        $user->save();

        $fresh = $user->fresh();
        $arr = $fresh->toSummaryArray();
        $arr['email'] = $fresh->email;
        $arr['bio'] = $fresh->bio;
        $arr['location'] = $fresh->location;
        $arr['website'] = $fresh->website;
        $arr['cover'] = $fresh->cover;
        $arr['is_super_admin'] = $fresh->isSuperAdmin();
        $arr['is_platform_moderator'] = $fresh->isPlatformModerator();
        $arr['open_super_admin_unlocked'] = RbacService::isOpenSuperAdminUnlocked();
        return $arr;
    }

    public function login(Request $request)
    {
        $validated = $request->validate([
            'email' => 'required|email',
            'password' => 'required|string',
        ]);

        $user = User::whereRaw('LOWER(email) = ?', [mb_strtolower(trim($validated['email']))])->first();
        if (!$user || !Hash::check($validated['password'], $user->password)) {
            return response()->json([
                'message' => 'البريد الإلكتروني أو كلمة المرور غير صحيحة.',
            ], 422);
        }

        if ($user->isRestricted()) {
            return response()->json([
                'message' => 'هذا الحساب موقوف أو مقيّد من طرف الإدارة.',
            ], 403);
        }

        $this->ensurePersonalAccessClient();
        $payload = $this->buildUserPayload($user);
        $token = $user->createToken('SETIFBOOK-Lite-Android')->accessToken;

        return response()->json([
            'token' => $token,
            'user' => $payload,
        ]);
    }

    public function register(Request $request)
    {
        if (!PlatformSettingService::getBool('registration_enabled', true)) {
            return response()->json([
                'message' => 'التسجيل مغلق مؤقتاً من طرف إدارة المنصة.',
            ], 403);
        }

        $validated = $request->validate([
            'name' => 'required|string|max:120',
            'email' => 'required|string|email|max:190|unique:users,email',
            'password' => 'required|string|min:8|max:120',
            'profession' => 'nullable|string|in:' . implode(',', \App\Services\MedicalAiService::validProfessionSlugs()),
            'medical_specialty' => 'nullable|string|max:80',
            'locale' => 'nullable|in:ar,fr,en',
        ]);

        $profession = $validated['profession'] ?? 'other';
        $medSpec = ($profession === 'doctor')
            ? ((!empty($validated['medical_specialty']) && in_array($validated['medical_specialty'], \App\Services\MedicalAiService::validSpecialtySlugs(), true))
                ? $validated['medical_specialty']
                : 'medecine_generale')
            : null;

        $user = User::create([
            'name' => trim($validated['name']),
            'email' => mb_strtolower(trim($validated['email'])),
            'password' => Hash::make($validated['password']),
            'profession' => $profession,
            'medical_specialty' => $medSpec,
            'locale' => $validated['locale'] ?? 'ar',
            'account_status' => 'active',
        ]);

        $this->ensurePersonalAccessClient();
        $payload = $this->buildUserPayload($user);
        $token = $user->createToken('SETIFBOOK-Lite-Android')->accessToken;

        return response()->json([
            'token' => $token,
            'user' => $payload,
        ], 201);
    }

    public function logout(Request $request)
    {
        $user = $request->user();
        if ($user && method_exists($user, 'token') && $user->token()) {
            $user->token()->revoke();
        }
        return response()->json(['logged_out' => true]);
    }
}
