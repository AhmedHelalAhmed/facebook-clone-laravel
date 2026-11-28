@extends('layouts.app')

@section('content')
<div class="min-h-screen flex flex-col justify-between bg-gradient-to-br from-blue-50 via-white to-blue-100 border-t-4 border-blue-600">
    <!-- Top Brand Header Strip -->
    <div class="w-full bg-white/90 border-b-2 border-blue-500 py-3 px-6 shadow-sm">
        <div class="max-w-6xl mx-auto flex items-center justify-between">
            <a href="{{ url('/') }}" class="flex items-center space-x-2">
                <img src="{{ asset('images/setifbook-logo.svg') }}" alt="SETIFBOOK Logo" class="h-10">
            </a>
            <a href="{{ route('login') }}" class="sb-btn-outline text-sm py-1.5 px-4">
                {{ __('Log In') }}
            </a>
        </div>
    </div>

    <!-- Main Registration Card -->
    <div class="flex-1 flex items-center justify-center px-4 py-10">
        <div class="max-w-lg w-full sb-card overflow-hidden">
            <div class="bg-gradient-to-r from-blue-600 to-blue-700 px-6 py-4 border-b-2 border-blue-700 flex items-center justify-between">
                <div>
                    <h2 class="text-white font-extrabold text-xl">{{ __('Create a SETIFBOOK Account') }}</h2>
                    <p class="text-blue-100 text-xs mt-0.5">It's quick, free, and connects you right away.</p>
                </div>
                <img src="{{ asset('favicon.svg') }}" alt="SETIFBOOK" class="w-10 h-10 rounded-xl border border-white/40 shadow">
            </div>

            <div class="p-6 md:p-8">
                <form method="POST" action="{{ route('register') }}" class="space-y-4">
                    @csrf

                    <div>
                        <label for="name" class="block text-sm font-bold text-slate-700 mb-1">
                            {{ __('Full Name') }}
                        </label>
                        <input id="name" type="text" name="name" value="{{ old('name') }}" required autocomplete="name" autofocus
                               placeholder="Your full name"
                               class="sb-input @error('name') border-red-500 bg-red-50 @enderror">
                        @error('name')
                            <p class="mt-1 text-xs font-semibold text-red-600" role="alert">{{ $message }}</p>
                        @enderror
                    </div>

                    <div>
                        <label for="email" class="block text-sm font-bold text-slate-700 mb-1">
                            {{ __('E-Mail Address') }}
                        </label>
                        <input id="email" type="email" name="email" value="{{ old('email') }}" required autocomplete="email"
                               placeholder="you@example.com"
                               class="sb-input @error('email') border-red-500 bg-red-50 @enderror">
                        @error('email')
                            <p class="mt-1 text-xs font-semibold text-red-600" role="alert">{{ $message }}</p>
                        @enderror
                    </div>

                    <div class="grid grid-cols-1 sm:grid-cols-2 gap-4">
                        <div>
                            <label for="password" class="block text-sm font-bold text-slate-700 mb-1">
                                {{ __('Password') }}
                            </label>
                            <input id="password" type="password" name="password" required autocomplete="new-password"
                                   placeholder="Min. 8 characters"
                                   class="sb-input @error('password') border-red-500 bg-red-50 @enderror">
                            @error('password')
                                <p class="mt-1 text-xs font-semibold text-red-600" role="alert">{{ $message }}</p>
                            @enderror
                        </div>

                        <div>
                            <label for="password-confirm" class="block text-sm font-bold text-slate-700 mb-1">
                                {{ __('Confirm Password') }}
                            </label>
                            <input id="password-confirm" type="password" name="password_confirmation" required autocomplete="new-password"
                                   placeholder="Repeat password"
                                   class="sb-input">
                        </div>
                    </div>

                    <div class="pt-2">
                        <button type="submit" class="sb-btn-primary w-full text-base py-3">
                            {{ __('Sign Up for SETIFBOOK') }}
                        </button>
                    </div>

                    <div class="pt-4 border-t-2 border-blue-100 text-center text-sm text-gray-600">
                        Already have an account?
                        <a href="{{ route('login') }}" class="font-extrabold text-blue-600 hover:text-blue-800 hover:underline ml-1">
                            {{ __('Log In') }}
                        </a>
                    </div>
                </form>
            </div>
        </div>
    </div>

    <footer class="py-4 text-center text-xs font-semibold text-blue-800/70 border-t-2 border-blue-200 bg-white/70">
        SETIFBOOK &copy; {{ date('Y') }} &mdash; Social Network Platform
    </footer>
</div>
@endsection
