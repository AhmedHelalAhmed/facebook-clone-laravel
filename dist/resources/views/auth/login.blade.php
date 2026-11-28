@extends('layouts.app')

@section('content')
<div class="min-h-screen flex flex-col justify-between bg-gradient-to-br from-blue-50 via-white to-blue-100 dark:from-slate-900 dark:via-slate-900 dark:to-slate-900 border-t-4 border-blue-600">
    <auth-top-bar cta-href="{{ route('register') }}" cta-key="auth_create_account"></auth-top-bar>

    <div class="flex-1 flex items-center justify-center px-4 py-10">
        <div class="max-w-5xl w-full grid grid-cols-1 md:grid-cols-2 gap-8 items-center">
            <!-- Hero Branding -->
            <div class="p-6 rounded-2xl bg-white/90 dark:bg-slate-900/90 border-2 border-blue-400 dark:border-blue-700 shadow-sm">
                <img src="{{ asset('images/setifbook-logo.svg') }}" alt="SETIFBOOK" class="h-14 mb-5 dark:brightness-110">
                <h1 class="text-2xl md:text-3xl font-extrabold text-slate-900 dark:text-white leading-snug mb-3">
                    <span>@{{ $t('auth_welcome') }}</span> <span class="text-blue-600">SETIFBOOK</span>
                </h1>
                <p class="text-slate-600 dark:text-slate-300 text-base leading-relaxed mb-6">
                    @{{ $t('auth_hero_desc') }}
                </p>
                <div class="grid grid-cols-3 gap-3 text-center">
                    <div class="p-3 rounded-xl bg-blue-50 dark:bg-slate-800 border-2 border-blue-300 dark:border-blue-700">
                        <div class="text-blue-600 dark:text-blue-400 font-extrabold text-xs md:text-sm">@{{ $t('auth_pill_fast') }}</div>
                    </div>
                    <div class="p-3 rounded-xl bg-blue-50 dark:bg-slate-800 border-2 border-blue-300 dark:border-blue-700">
                        <div class="text-blue-600 dark:text-blue-400 font-extrabold text-xs md:text-sm">@{{ $t('auth_pill_friends') }}</div>
                    </div>
                    <div class="p-3 rounded-xl bg-blue-50 dark:bg-slate-800 border-2 border-blue-300 dark:border-blue-700">
                        <div class="text-blue-600 dark:text-blue-400 font-extrabold text-xs md:text-sm">@{{ $t('auth_pill_msg') }}</div>
                    </div>
                </div>
            </div>

            <!-- Login Card -->
            <div class="sb-card overflow-hidden">
                <div class="bg-gradient-to-r from-blue-600 to-blue-700 px-6 py-4 border-b-2 border-blue-700 flex items-center justify-between">
                    <h2 class="text-white font-extrabold text-lg">@{{ $t('auth_signin_title') }}</h2>
                </div>

                <div class="p-6 md:p-8">
                    <form method="POST" action="{{ route('login') }}" class="space-y-5">
                        @csrf
                        <input type="hidden" name="locale" :value="$store.state.locale">

                        @if ($errors->any())
                            <div class="p-3.5 rounded-xl bg-red-50 dark:bg-red-900/40 border-2 border-red-400 dark:border-red-700 text-red-700 dark:text-red-200 text-xs font-bold" role="alert">
                                {{ $errors->first() }}
                            </div>
                        @endif

                        <div>
                            <label for="email" class="block text-sm font-bold mb-1.5">
                                @{{ $t('auth_email') }}
                            </label>
                            <input id="email" type="email" name="email" value="{{ old('email') }}" required autocomplete="email" autofocus
                                   placeholder="email@setifbook.com"
                                   class="sb-input @error('email') border-red-500 @enderror">
                            @error('email')
                                <p class="mt-1.5 text-xs font-semibold text-red-600" role="alert">{{ $message }}</p>
                            @enderror
                        </div>

                        <div>
                            <label for="password" class="block text-sm font-bold mb-1.5">
                                @{{ $t('auth_password') }}
                            </label>
                            <input id="password" type="password" name="password" required autocomplete="current-password"
                                   placeholder="••••••••"
                                   class="sb-input @error('password') border-red-500 @enderror">
                            @error('password')
                                <p class="mt-1.5 text-xs font-semibold text-red-600" role="alert">{{ $message }}</p>
                            @enderror
                        </div>

                        <div class="flex items-center justify-between gap-2 text-sm">
                            <label for="remember" class="inline-flex items-center gap-2 cursor-pointer select-none font-semibold">
                                <input class="w-4 h-4 text-blue-600 border-2 border-blue-400 rounded"
                                       type="checkbox" name="remember" id="remember" {{ old('remember') ? 'checked' : '' }}>
                                <span>@{{ $t('auth_remember') }}</span>
                            </label>

                            @if (Route::has('password.request'))
                                <a class="font-bold text-blue-600 dark:text-blue-400 hover:underline" href="{{ route('password.request') }}">
                                    @{{ $t('auth_forgot') }}
                                </a>
                            @endif
                        </div>

                        <button type="submit" class="sb-btn-primary w-full text-base py-3">
                            @{{ $t('auth_login_btn') }}
                        </button>

                        @if (Route::has('register'))
                            <div class="pt-4 border-t-2 border-blue-100 dark:border-slate-800 text-center">
                                <p class="text-sm text-slate-600 dark:text-slate-400 mb-3">@{{ $t('auth_new_here') }}</p>
                                <a href="{{ route('register') }}" class="sb-btn-outline w-full">
                                    @{{ $t('auth_create_account') }}
                                </a>
                            </div>
                        @endif
                    </form>
                </div>
            </div>
        </div>
    </div>

    <footer class="py-4 text-center text-xs font-semibold text-blue-800/70 dark:text-slate-400 border-t-2 border-blue-200 dark:border-slate-800 bg-white/70 dark:bg-slate-900/70">
        SETIFBOOK &copy; {{ date('Y') }} &mdash; @{{ $t('auth_footer') }}
    </footer>
</div>
@endsection
