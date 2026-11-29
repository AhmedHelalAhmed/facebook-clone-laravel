@extends('layouts.app')

@section('content')
<div class="min-h-screen flex flex-col justify-between">
    <div class="h-1.5 w-full algeria-ribbon"></div>
    <auth-top-bar cta-href="{{ route('login') }}" cta-key="auth_login_btn"></auth-top-bar>

    <div class="flex-1 flex items-center justify-center px-4 py-10">
        <div class="max-w-lg w-full sb-card overflow-hidden">
            <div class="bg-gradient-to-r from-blue-600 via-blue-700 to-blue-800 px-6 py-4 flex items-center justify-between gap-3">
                <div>
                    <h2 class="text-white font-extrabold text-xl">@{{ $t('auth_signup_title') }}</h2>
                    <p class="text-blue-100 text-xs mt-0.5">@{{ $t('auth_signup_sub') }}</p>
                </div>
                <img src="{{ asset('favicon.svg') }}" alt="SETIFBOOK" class="w-10 h-10 rounded-xl border border-white/40 shadow shrink-0">
            </div>

            <div class="p-6 md:p-8">
                <form method="POST" action="{{ route('register') }}" class="space-y-4">
                    @csrf
                    <input type="hidden" name="locale" :value="$store.state.locale">
                    <input type="hidden" name="dark_mode" :value="$store.state.darkMode ? 1 : 0">

                    <div>
                        <label for="name" class="block text-sm font-bold mb-1">
                            @{{ $t('full_name') }}
                        </label>
                        <input id="name" type="text" name="name" value="{{ old('name') }}" required autocomplete="name" autofocus
                               class="sb-input @error('name') border-red-500 @enderror">
                        @error('name')
                            <p class="mt-1 text-xs font-semibold text-red-600" role="alert">{{ $message }}</p>
                        @enderror
                    </div>

                    <div>
                        <label for="email" class="block text-sm font-bold mb-1">
                            @{{ $t('auth_email') }}
                        </label>
                        <input id="email" type="email" name="email" value="{{ old('email') }}" required autocomplete="email"
                               placeholder="email@setifbook.com"
                               class="sb-input @error('email') border-red-500 @enderror">
                        @error('email')
                            <p class="mt-1 text-xs font-semibold text-red-600" role="alert">{{ $message }}</p>
                        @enderror
                    </div>

                    <div>
                        <label for="profession" class="block text-sm font-bold mb-1">
                            🩺 المهنة / Profession
                        </label>
                        <select id="profession" name="profession" class="sb-input text-sm" onchange="document.getElementById('med-spec-wrap').style.display = this.value === 'doctor' ? 'block' : 'none';">
                            @foreach (\App\Services\MedicalAiService::professions() as $prof)
                                <option value="{{ $prof['slug'] }}" {{ old('profession', 'other') === $prof['slug'] ? 'selected' : '' }}>
                                    {{ $prof['icon'] }} {{ $prof['label_ar'] }} — {{ $prof['label_fr'] }}
                                </option>
                            @endforeach
                        </select>
                        <p class="mt-1 text-[11px] font-bold text-emerald-700 dark:text-emerald-400">
                            ℹ️ خدمة النشر الطبي بالذكاء الاصطناعي والترجمة للفرنسية تُمنح حصرياً لحاملي مهنة «طبيب / Médecin».
                        </p>
                    </div>

                    <div id="med-spec-wrap" style="display: {{ old('profession') === 'doctor' ? 'block' : 'none' }};">
                        <label for="medical_specialty" class="block text-sm font-bold mb-1">
                            🔬 الاختصاص الطبي / Spécialité médicale
                        </label>
                        <select id="medical_specialty" name="medical_specialty" class="sb-input text-sm">
                            @foreach (\App\Services\MedicalAiService::specialties() as $sp)
                                <option value="{{ $sp['slug'] }}" {{ old('medical_specialty', 'medecine_generale') === $sp['slug'] ? 'selected' : '' }}>
                                    {{ $sp['icon'] }} {{ $sp['label_fr'] }} — {{ $sp['label_ar'] }}
                                </option>
                            @endforeach
                        </select>
                    </div>

                    <div class="grid grid-cols-1 sm:grid-cols-2 gap-4">
                        <div>
                            <label for="password" class="block text-sm font-bold mb-1">
                                @{{ $t('auth_password') }}
                            </label>
                            <input id="password" type="password" name="password" required autocomplete="new-password"
                                   placeholder="8+"
                                   class="sb-input @error('password') border-red-500 @enderror">
                            @error('password')
                                <p class="mt-1 text-xs font-semibold text-red-600" role="alert">{{ $message }}</p>
                            @enderror
                        </div>

                        <div>
                            <label for="password-confirm" class="block text-sm font-bold mb-1">
                                @{{ $t('auth_confirm_password') }}
                            </label>
                            <input id="password-confirm" type="password" name="password_confirmation" required autocomplete="new-password"
                                   placeholder="8+"
                                   class="sb-input">
                        </div>
                    </div>

                    <div class="pt-2">
                        <button type="submit" class="sb-btn-primary w-full text-base py-3">
                            @{{ $t('auth_signup_btn') }}
                        </button>
                    </div>

                    <div class="pt-4 border-t border-slate-200 dark:border-slate-800 text-center text-sm text-slate-600 dark:text-slate-400 space-y-3">
                        <div>
                            <span>@{{ $t('auth_have_account') }}</span>
                            <a href="{{ route('login') }}" class="font-extrabold text-blue-600 dark:text-blue-400 hover:underline mx-1">
                                @{{ $t('auth_login_btn') }}
                            </a>
                        </div>
                        <div class="grid grid-cols-1 sm:grid-cols-2 gap-2 pt-1">
                            <a href="/" class="px-3 py-2 rounded-xl bg-slate-100 dark:bg-slate-800 border border-slate-300 dark:border-slate-700 text-xs font-extrabold text-slate-800 dark:text-slate-100 hover:border-emerald-500 transition">
                                👁️ تصفح الموقع كزائر (بدون تسجيل)
                            </a>
                            <a href="/medical" class="px-3 py-2 rounded-xl bg-emerald-50 dark:bg-slate-800 border border-emerald-300 dark:border-slate-700 text-xs font-extrabold text-emerald-800 dark:text-emerald-300 hover:bg-emerald-100 transition">
                                🩺 تصفح الفضاء الطبي (Portail Médical)
                            </a>
                        </div>
                    </div>
                </form>
            </div>
        </div>
    </div>

    <footer class="py-4 px-4 text-center text-xs font-bold text-slate-600 dark:text-slate-400 border-t border-slate-200 dark:border-slate-800 bg-white/80 dark:bg-slate-900/80">
        SETIFBOOK &copy; {{ date('Y') }} &mdash; تطوير د. محمد سعودي | Dr Saoudi Mohamed &middot; <a href="tel:+213657348908" dir="ltr" class="text-blue-700 dark:text-blue-400 hover:underline">+213657348908</a>
    </footer>
</div>
@endsection
