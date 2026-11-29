<?php

namespace App\Http\Controllers\Auth;

use App\Http\Controllers\Controller;
use App\Providers\RouteServiceProvider;
use App\Services\PlatformSettingService;
use App\Services\RbacService;
use App\User;
use Illuminate\Foundation\Auth\RegistersUsers;
use Illuminate\Support\Facades\Hash;
use Illuminate\Support\Facades\Validator;

class RegisterController extends Controller
{
    use RegistersUsers;

    protected $redirectTo = RouteServiceProvider::HOME;

    public function __construct()
    {
        $this->middleware('guest');
    }

    protected function validator(array $data)
    {
        if (isset($data['email']) && is_string($data['email'])) {
            $data['email'] = mb_strtolower(trim($data['email']));
        }

        return Validator::make($data, [
            'name' => [
                'required',
                'string',
                'max:255',
                function ($attribute, $value, $fail) {
                    if (!PlatformSettingService::getBool('registration_enabled', true)) {
                        $fail('Les nouvelles inscriptions sont temporairement désactivées par l’administration.');
                    }
                },
            ],
            'email' => [
                'required',
                'string',
                'email',
                'max:255',
                function ($attribute, $value, $fail) {
                    $exists = User::whereRaw('LOWER(email) = ?', [mb_strtolower(trim((string) $value))])->exists();
                    if ($exists) {
                        $fail(trans('validation.unique', ['attribute' => $attribute]));
                    }
                },
            ],
            'password' => ['required', 'string', 'min:8', 'confirmed'],
            'profession' => ['nullable', 'string', 'in:' . implode(',', \App\Services\MedicalAiService::validProfessionSlugs())],
            'medical_specialty' => ['nullable', 'string', 'max:80'],
        ]);
    }

    protected function create(array $data)
    {
        $locale = isset($data['locale']) && in_array($data['locale'], ['fr', 'ar', 'en'], true)
            ? $data['locale']
            : 'fr';

        $defaultVis = PlatformSettingService::get('default_post_visibility', 'public');
        $profession = isset($data['profession']) && in_array($data['profession'], \App\Services\MedicalAiService::validProfessionSlugs(), true)
            ? $data['profession']
            : 'other';
        $medSpec = ($profession === 'doctor' && !empty($data['medical_specialty']) && in_array($data['medical_specialty'], \App\Services\MedicalAiService::validSpecialtySlugs(), true))
            ? $data['medical_specialty']
            : ($profession === 'doctor' ? 'medecine_generale' : null);

        $user = User::create([
            'name' => trim($data['name']),
            'email' => mb_strtolower(trim($data['email'])),
            'password' => Hash::make($data['password']),
            'profession' => $profession,
            'medical_specialty' => $medSpec,
            'locale' => $locale,
            'dark_mode' => !empty($data['dark_mode']),
            'account_status' => 'active',
            'default_post_visibility' => in_array($defaultVis, ['public', 'friends'], true) ? $defaultVis : 'public',
            'last_seen_at' => now(),
        ]);

        RbacService::ensureUserDefaultRole($user);

        return $user;
    }
}
