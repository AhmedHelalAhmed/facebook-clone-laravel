@extends('layouts.app')

@section('content')
<div class="min-h-screen flex flex-col justify-between">
    <div class="h-1.5 w-full algeria-ribbon"></div>
    <auth-top-bar cta-href="{{ route('register') }}" cta-key="auth_create_account"></auth-top-bar>

    <div class="flex-1 flex items-center justify-center px-4 py-10">
        <div class="max-w-5xl w-full grid grid-cols-1 md:grid-cols-2 gap-8 items-center">
            <!-- Sétif & Algeria Heritage Hero -->
            <div class="p-7 rounded-3xl bg-white/95 dark:bg-slate-900/95 border border-blue-200 dark:border-slate-800 shadow-lg space-y-5">
                <div class="flex items-center justify-between gap-3">
                    <img src="{{ asset('images/setifbook-logo.svg') }}" alt="SETIFBOOK" class="h-14 dark:brightness-125">
                    <span class="px-3 py-1 rounded-full text-xs font-extrabold bg-blue-50 dark:bg-slate-800 text-blue-700 dark:text-blue-300 border border-blue-200 dark:border-slate-700">
                        🇩🇿 سطيف 19 · الجزائر
                    </span>
                </div>

                <h1 class="text-2xl md:text-3xl font-extrabold text-slate-900 dark:text-white leading-snug">
                    <span>@{{ $t('auth_welcome') }}</span> <span class="text-blue-600">SETIFBOOK</span>
                </h1>

                <p class="text-slate-600 dark:text-slate-300 text-sm md:text-base leading-relaxed">
                    @{{ $t('auth_hero_desc') }}
                </p>

                <div class="grid grid-cols-3 gap-2.5 text-center">
                    <div class="p-3 rounded-2xl bg-blue-50/80 dark:bg-slate-800 border border-blue-200 dark:border-slate-700">
                        <div class="text-blue-700 dark:text-blue-300 font-extrabold text-xs">@{{ $t('auth_pill_fast') }}</div>
                    </div>
                    <div class="p-3 rounded-2xl bg-blue-50/80 dark:bg-slate-800 border border-blue-200 dark:border-slate-700">
                        <div class="text-blue-700 dark:text-blue-300 font-extrabold text-xs">@{{ $t('auth_pill_friends') }}</div>
                    </div>
                    <div class="p-3 rounded-2xl bg-blue-50/80 dark:bg-slate-800 border border-blue-200 dark:border-slate-700">
                        <div class="text-blue-700 dark:text-blue-300 font-extrabold text-xs">@{{ $t('auth_pill_msg') }}</div>
                    </div>
                </div>

                <!-- Android Lite App Download & Auto-Bind Card -->
                <div class="p-3.5 rounded-2xl bg-slate-900 text-white border border-blue-700 flex flex-wrap items-center justify-between gap-2 text-xs shadow-sm">
                    <div>
                        <p class="font-extrabold text-emerald-300">📱 تطبيق الأندرويد SETIFBOOK Lite (APK)</p>
                        <p class="text-slate-300 text-[11px]">نسخة خفيفة وسريعة تضم كل الخدمات والمسنجر</p>
                    </div>
                    <div class="flex items-center gap-1.5">
                        <a href="/download/setifbook-lite.apk" class="px-3 py-1.5 rounded-xl bg-emerald-600 hover:bg-emerald-500 text-white font-extrabold transition">
                            ⬇️ تحميل APK
                        </a>
                        <a href="setifbook://connect?url={{ urlencode(url('/')) }}" class="px-2.5 py-1.5 rounded-xl bg-slate-800 hover:bg-slate-700 border border-slate-600 text-amber-300 font-extrabold transition">
                            ⚡ فتح بالتطبيق
                        </a>
                    </div>
                </div>

                <!-- Developer Credit Card -->
                <div class="p-3.5 rounded-2xl bg-gradient-to-r from-blue-50 to-amber-50/60 dark:from-slate-800 dark:to-slate-800/80 border border-blue-200 dark:border-slate-700 flex flex-wrap items-center justify-between gap-2 text-xs">
                    <div>
                        <p class="font-extrabold text-slate-900 dark:text-white">👨‍💻 تطوير: د. محمد سعودي — Dr Saoudi Mohamed</p>
                        <p class="text-slate-500 dark:text-slate-400 font-semibold">المنصة الاجتماعية الجزائرية — سطيف</p>
                    </div>
                    <a href="tel:+213657348908" dir="ltr" class="px-3 py-1.5 rounded-xl bg-blue-600 text-white font-extrabold hover:bg-blue-700 transition">
                        📞 +213 657 34 89 08
                    </a>
                </div>
            </div>

            <!-- Login Card -->
            <div class="sb-card overflow-hidden">
                <div class="bg-gradient-to-r from-blue-600 via-blue-700 to-blue-800 px-6 py-4 flex items-center justify-between">
                    <h2 class="text-white font-extrabold text-lg">@{{ $t('auth_signin_title') }}</h2>
                    <span class="text-white/90 text-xs font-bold">🇩🇿 DZ · 19</span>
                </div>

                <div class="p-6 md:p-8">
                    <form method="POST" action="{{ route('login') }}" class="space-y-5">
                        @csrf
                        <input type="hidden" name="locale" :value="$store.state.locale">

                        @if ($errors->any())
                            <div class="p-3.5 rounded-xl bg-red-50 dark:bg-red-900/40 border border-red-300 dark:border-red-700 text-red-700 dark:text-red-200 text-xs font-bold" role="alert">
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
                                <input class="w-4 h-4 text-blue-600 border border-blue-400 rounded"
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
                            <div class="pt-4 border-t border-slate-200 dark:border-slate-800 text-center space-y-2.5">
                                <p class="text-sm text-slate-600 dark:text-slate-400">@{{ $t('auth_new_here') }}</p>
                                <a href="{{ route('register') }}" class="sb-btn-outline w-full">
                                    @{{ $t('auth_create_account') }}
                                </a>
                                <div class="grid grid-cols-1 sm:grid-cols-2 gap-2 pt-1">
                                    <a href="/" class="px-3 py-2 rounded-xl bg-slate-100 dark:bg-slate-800 border border-slate-300 dark:border-slate-700 text-xs font-extrabold text-slate-800 dark:text-slate-100 hover:border-emerald-500 transition">
                                        👁️ تصفح الموقع كزائر
                                    </a>
                                    <a href="/medical" class="px-3 py-2 rounded-xl bg-emerald-50 dark:bg-slate-800 border border-emerald-300 dark:border-slate-700 text-xs font-extrabold text-emerald-800 dark:text-emerald-300 hover:bg-emerald-100 transition">
                                        🩺 الفضاء الطبي (للزوار)
                                    </a>
                                </div>
                            </div>
                        @endif
                    </form>
                </div>
            </div>
        </div>
    </div>

    <footer class="py-4 px-4 text-center text-xs font-bold text-slate-600 dark:text-slate-400 border-t border-slate-200 dark:border-slate-800 bg-white/80 dark:bg-slate-900/80">
        SETIFBOOK &copy; {{ date('Y') }} &mdash; تطوير د. محمد سعودي | Dr Saoudi Mohamed &middot; <a href="tel:+213657348908" dir="ltr" class="text-blue-700 dark:text-blue-400 hover:underline">+213657348908</a>
    </footer>
</div>
@endsection
