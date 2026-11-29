@extends('layouts.app')

@section('content')
<div class="min-h-screen flex flex-col justify-between bg-gradient-to-br from-blue-50 via-white to-blue-100 dark:from-slate-900 dark:via-slate-900 dark:to-slate-900 border-t-4 border-blue-600">
    <auth-top-bar cta-href="{{ route('login') }}" cta-key="auth_login_btn"></auth-top-bar>

    <div class="flex-1 flex flex-col justify-center items-center px-4 py-10">
        <div class="max-w-md w-full sb-card overflow-hidden">
            <div class="bg-gradient-to-r from-blue-600 to-blue-700 px-6 py-4 border-b-2 border-blue-700">
                <h2 class="text-white font-extrabold text-lg">@{{ $t('auth_reset_title') }}</h2>
            </div>

            <div class="p-6">
                <form method="POST" action="{{ route('password.update') }}" class="space-y-4">
                    @csrf
                    <input type="hidden" name="locale" :value="$store.state.locale">
                    <input type="hidden" name="token" value="{{ $token }}">

                    <div>
                        <label for="email" class="block text-sm font-bold mb-1">@{{ $t('auth_email') }}</label>
                        <input id="email" type="email" name="email" value="{{ $email ?? old('email') }}" required autocomplete="email" autofocus
                               class="sb-input @error('email') border-red-500 @enderror">
                        @error('email')
                            <p class="mt-1 text-xs font-semibold text-red-600" role="alert">{{ $message }}</p>
                        @enderror
                    </div>

                    <div>
                        <label for="password" class="block text-sm font-bold mb-1">@{{ $t('auth_password') }}</label>
                        <input id="password" type="password" name="password" required autocomplete="new-password"
                               class="sb-input @error('password') border-red-500 @enderror">
                        @error('password')
                            <p class="mt-1 text-xs font-semibold text-red-600" role="alert">{{ $message }}</p>
                        @enderror
                    </div>

                    <div>
                        <label for="password-confirm" class="block text-sm font-bold mb-1">@{{ $t('auth_confirm_password') }}</label>
                        <input id="password-confirm" type="password" name="password_confirmation" required autocomplete="new-password"
                               class="sb-input">
                    </div>

                    <button type="submit" class="sb-btn-primary w-full">
                        @{{ $t('auth_reset_title') }}
                    </button>
                </form>
            </div>
        </div>
    </div>

    <footer class="py-4 text-center text-xs font-semibold text-blue-800/70 dark:text-slate-400 border-t-2 border-blue-200 dark:border-slate-800 bg-white/70 dark:bg-slate-900/70">
        SETIFBOOK &copy; {{ date('Y') }} &mdash; @{{ $t('auth_footer') }}
    </footer>
</div>
@endsection
