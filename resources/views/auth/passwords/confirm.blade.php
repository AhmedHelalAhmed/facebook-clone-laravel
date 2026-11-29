@extends('layouts.app')

@section('content')
<div class="min-h-screen flex flex-col justify-center items-center px-4 py-10 bg-gradient-to-br from-blue-50 via-white to-blue-100 border-t-4 border-blue-600">
    <a href="{{ url('/') }}" class="mb-6">
        <img src="{{ asset('images/setifbook-logo.svg') }}" alt="SETIFBOOK Logo" class="h-12">
    </a>

    <div class="max-w-md w-full sb-card overflow-hidden">
        <div class="bg-gradient-to-r from-blue-600 to-blue-700 px-6 py-4 border-b-2 border-blue-700">
            <h2 class="text-white font-extrabold text-lg">{{ __('Confirm Password') }}</h2>
        </div>

        <div class="p-6 space-y-4">
            <p class="text-sm text-gray-600">{{ __('Please confirm your password before continuing.') }}</p>

            <form method="POST" action="{{ route('password.confirm') }}" class="space-y-4">
                @csrf

                <div>
                    <label for="password" class="block text-sm font-bold text-slate-700 mb-1">{{ __('Password') }}</label>
                    <input id="password" type="password" name="password" required autocomplete="current-password"
                           class="sb-input @error('password') border-red-500 bg-red-50 @enderror">
                    @error('password')
                        <p class="mt-1 text-xs font-semibold text-red-600" role="alert">{{ $message }}</p>
                    @enderror
                </div>

                <button type="submit" class="sb-btn-primary w-full">
                    {{ __('Confirm Password') }}
                </button>
            </form>
        </div>
    </div>
</div>
@endsection
