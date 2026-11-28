@extends('layouts.app')

@section('content')
<div class="min-h-screen flex flex-col justify-between bg-gradient-to-br from-blue-50 via-white to-blue-100 border-t-4 border-blue-600">
    <!-- Top Brand Header Strip -->
    <div class="w-full bg-white/90 border-b-2 border-blue-500 py-3 px-6 shadow-sm">
        <div class="max-w-6xl mx-auto flex items-center justify-between">
            <a href="{{ url('/') }}" class="flex items-center space-x-2">
                <img src="{{ asset('images/setifbook-logo.svg') }}" alt="SETIFBOOK Logo" class="h-10">
            </a>
            <div class="flex items-center space-x-3">
                @if (Route::has('register'))
                    <a href="{{ route('register') }}" class="sb-btn-outline text-sm py-1.5 px-4">
                        {{ __('Create Account') }}
                    </a>
                @endif
            </div>
        </div>
    </div>

    <!-- Main Content -->
    <div class="flex-1 flex items-center justify-center px-4 py-10">
        <div class="max-w-5xl w-full grid grid-cols-1 md:grid-cols-2 gap-10 items-center">
            <!-- Left Hero Branding -->
            <div class="p-6 rounded-2xl bg-white/80 border-2 border-blue-400 shadow-sm">
                <img src="{{ asset('images/setifbook-logo.svg') }}" alt="SETIFBOOK" class="h-16 mb-5">
                <h1 class="text-2xl md:text-3xl font-extrabold text-slate-900 leading-snug mb-3">
                    Welcome to <span class="text-blue-600">SETIFBOOK</span>
                </h1>
                <p class="text-gray-600 text-base leading-relaxed mb-6">
                    Connect with friends, share updates, and stay close to your community in Sétif and around the world.
                </p>
                <div class="grid grid-cols-3 gap-3 text-center">
                    <div class="p-3 rounded-xl bg-blue-50 border-2 border-blue-300">
                        <div class="text-blue-600 font-extrabold text-lg">Fast</div>
                        <div class="text-xs text-gray-600">Live Feed</div>
                    </div>
                    <div class="p-3 rounded-xl bg-blue-50 border-2 border-blue-300">
                        <div class="text-blue-600 font-extrabold text-lg">Friends</div>
                        <div class="text-xs text-gray-600">Community</div>
                    </div>
                    <div class="p-3 rounded-xl bg-blue-50 border-2 border-blue-300">
                        <div class="text-blue-600 font-extrabold text-lg">Secure</div>
                        <div class="text-xs text-gray-600">Profiles</div>
                    </div>
                </div>
            </div>

            <!-- Right Login Card with Signature Blue Frame -->
            <div class="sb-card overflow-hidden">
                <div class="bg-gradient-to-r from-blue-600 to-blue-700 px-6 py-4 border-b-2 border-blue-700 flex items-center justify-between">
                    <h2 class="text-white font-extrabold text-lg tracking-wide">{{ __('Sign In to SETIFBOOK') }}</h2>
                    <span class="px-2.5 py-0.5 text-xs font-bold bg-white/20 text-white rounded-full border border-white/40">Member Login</span>
                </div>

                <div class="p-6 md:p-8">
                    <form method="POST" action="{{ route('login') }}" class="space-y-5">
                        @csrf

                        <div>
                            <label for="email" class="block text-sm font-bold text-slate-700 mb-1.5">
                                {{ __('E-Mail Address') }}
                            </label>
                            <input id="email" type="email" name="email" value="{{ old('email') }}" required autocomplete="email" autofocus
                                   placeholder="you@example.com"
                                   class="sb-input @error('email') border-red-500 bg-red-50 @enderror">
                            @error('email')
                                <p class="mt-1.5 text-xs font-semibold text-red-600" role="alert">{{ $message }}</p>
                            @enderror
                        </div>

                        <div>
                            <label for="password" class="block text-sm font-bold text-slate-700 mb-1.5">
                                {{ __('Password') }}
                            </label>
                            <input id="password" type="password" name="password" required autocomplete="current-password"
                                   placeholder="••••••••"
                                   class="sb-input @error('password') border-red-500 bg-red-50 @enderror">
                            @error('password')
                                <p class="mt-1.5 text-xs font-semibold text-red-600" role="alert">{{ $message }}</p>
                            @enderror
                        </div>

                        <div class="flex items-center justify-between text-sm">
                            <label for="remember" class="inline-flex items-center cursor-pointer select-none text-gray-700 font-semibold">
                                <input class="w-4 h-4 text-blue-600 border-2 border-blue-400 rounded focus:ring-blue-500 mr-2"
                                       type="checkbox" name="remember" id="remember" {{ old('remember') ? 'checked' : '' }}>
                                <span>{{ __('Remember Me') }}</span>
                            </label>

                            @if (Route::has('password.request'))
                                <a class="font-bold text-blue-600 hover:text-blue-800 hover:underline" href="{{ route('password.request') }}">
                                    {{ __('Forgot Password?') }}
                                </a>
                            @endif
                        </div>

                        <button type="submit" class="sb-btn-primary w-full text-base py-3">
                            {{ __('Log In') }}
                        </button>

                        @if (Route::has('register'))
                            <div class="pt-4 border-t-2 border-blue-100 text-center">
                                <p class="text-sm text-gray-600 mb-3">New to SETIFBOOK?</p>
                                <a href="{{ route('register') }}" class="sb-btn-outline w-full">
                                    {{ __('Create New Account') }}
                                </a>
                            </div>
                        @endif
                    </form>
                </div>
            </div>
        </div>
    </div>

    <footer class="py-4 text-center text-xs font-semibold text-blue-800/70 border-t-2 border-blue-200 bg-white/70">
        SETIFBOOK &copy; {{ date('Y') }} &mdash; Social Network Platform
    </footer>
</div>
@endsection
