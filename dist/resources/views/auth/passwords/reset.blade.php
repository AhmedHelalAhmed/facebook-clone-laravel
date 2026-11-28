@extends('layouts.app')

@section('content')
<div class="min-h-screen flex flex-col justify-center items-center px-4 py-10 bg-gradient-to-br from-blue-50 via-white to-blue-100 border-t-4 border-blue-600">
    <a href="{{ url('/') }}" class="mb-6">
        <img src="{{ asset('images/setifbook-logo.svg') }}" alt="SETIFBOOK Logo" class="h-12">
    </a>

    <div class="max-w-md w-full sb-card overflow-hidden">
        <div class="bg-gradient-to-r from-blue-600 to-blue-700 px-6 py-4 border-b-2 border-blue-700">
            <h2 class="text-white font-extrabold text-lg">{{ __('Set New Password') }}</h2>
        </div>

        <div class="p-6">
            <form method="POST" action="{{ route('password.update') }}" class="space-y-4">
                @csrf
                <input type="hidden" name="token" value="{{ $token }}">

                <div>
                    <label for="email" class="block text-sm font-bold text-slate-700 mb-1">{{ __('E-Mail Address') }}</label>
                    <input id="email" type="email" name="email" value="{{ $email ?? old('email') }}" required autocomplete="email" autofocus
                           class="sb-input @error('email') border-red-500 bg-red-50 @enderror">
                    @error('email')
                        <p class="mt-1 text-xs font-semibold text-red-600" role="alert">{{ $message }}</p>
                    @enderror
                </div>

                <div>
                    <label for="password" class="block text-sm font-bold text-slate-700 mb-1">{{ __('Password') }}</label>
                    <input id="password" type="password" name="password" required autocomplete="new-password"
                           class="sb-input @error('password') border-red-500 bg-red-50 @enderror">
                    @error('password')
                        <p class="mt-1 text-xs font-semibold text-red-600" role="alert">{{ $message }}</p>
                    @enderror
                </div>

                <div>
                    <label for="password-confirm" class="block text-sm font-bold text-slate-700 mb-1">{{ __('Confirm Password') }}</label>
                    <input id="password-confirm" type="password" name="password_confirmation" required autocomplete="new-password"
                           class="sb-input">
                </div>

                <button type="submit" class="sb-btn-primary w-full">
                    {{ __('Reset Password') }}
                </button>
            </form>
        </div>
    </div>
</div>
@endsection
