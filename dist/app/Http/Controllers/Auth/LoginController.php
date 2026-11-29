<?php

namespace App\Http\Controllers\Auth;

use App\Http\Controllers\Controller;
use App\Providers\RouteServiceProvider;
use App\Services\RbacService;
use App\User;
use Illuminate\Foundation\Auth\AuthenticatesUsers;
use Illuminate\Http\Request;
use Illuminate\Support\Facades\Hash;
use Illuminate\Validation\ValidationException;

class LoginController extends Controller
{
    use AuthenticatesUsers;

    protected $redirectTo = RouteServiceProvider::HOME;

    public function __construct()
    {
        $this->middleware('guest')->except('logout');
    }

    protected function attemptLogin(Request $request)
    {
        $email = mb_strtolower(trim((string) $request->input($this->username(), '')));
        $password = (string) $request->input('password', '');

        if ($email === '' || $password === '') {
            return false;
        }

        $user = User::whereRaw('LOWER(email) = ?', [$email])->first();
        if (!$user || !Hash::check($password, $user->password)) {
            return false;
        }

        if ($user->isRestricted()) {
            throw ValidationException::withMessages([
                $this->username() => [
                    'Compte ' . $user->effectiveStatus() . ($user->ban_reason ? ' : ' . $user->ban_reason : '.'),
                ],
            ]);
        }

        RbacService::ensureUserDefaultRole($user);
        $this->guard()->login($user, $request->filled('remember'));
        return true;
    }
}
