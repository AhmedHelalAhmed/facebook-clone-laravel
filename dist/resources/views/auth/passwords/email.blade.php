@extends('layouts.app')

@section('content')
<div class="min-h-screen flex flex-col justify-center items-center px-4 py-10 bg-gradient-to-br from-blue-50 via-white to-blue-100 border-t-4 border-blue-600">
    <a href="{{ url('/') }}" class="mb-6">
        <img src="{{ asset('images/setifbook-logo.svg') }}" alt="SETIFBOOK Logo" class="h-12">
    </a>

    <div class="max-w-md w-full sb-card overflow-hidden">
        <div class="bg-gradient-to-r from-blue-600 to-blue-700 px-6 py-4 border-b-2 border-blue-700">
            <h2 class="text-white font-extrabold text-lg">{{ __('Reset Password') }}</h2>
        </div>

        <div class="p-6 space-y-4">
            @if (session('status'))
                <div class="p-3 rounded-xl bg-green-50 border-2 border-green-400 text-green-800 text-sm font-semibold" role="alert">
                    {{ session('status') }}
                </div>
            @endif

            <form method="POST" action="{{ route('password.email') }}" class="space-y-4">
                @csrf

                <div>
                    <label for="email" class="block text-sm font-bold text-slate-700 mb-1.5">{{ __('E-Mail Address') }}</label>
                    <input id="email" type="email" name="email" value="{{ old('email') }}" required autocomplete="email" autofocus
                           placeholder="you@example.com"
                           class="sb-input @error('email') border-red-500 bg-red-50 @enderror">
                    @error('email')
                        <p class="mt-1 text-xs font-semibold text-red-600" role="alert">{{ $message }}</p>
                    @enderror
                </div>

                <button type="submit" class="sb-btn-primary w-full">
                    {{ __('Send Password Reset Link') }}
                </button>

                <div class="text-center pt-2">
                    <a href="{{ route('login') }}" class="text-sm font-bold text-blue-600 hover:underline">
                        &larr; {{ __('Back to Login') }}
                    </a>
                </div>
            </form>
        </div>
    </div>
</div>
@endsection
