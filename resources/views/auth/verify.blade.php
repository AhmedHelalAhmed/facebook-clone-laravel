@extends('layouts.app')

@section('content')
<div class="min-h-screen flex flex-col justify-center items-center px-4 py-10 bg-gradient-to-br from-blue-50 via-white to-blue-100 border-t-4 border-blue-600">
    <a href="{{ url('/') }}" class="mb-6">
        <img src="{{ asset('images/setifbook-logo.svg') }}" alt="SETIFBOOK Logo" class="h-12">
    </a>

    <div class="max-w-md w-full sb-card overflow-hidden">
        <div class="bg-gradient-to-r from-blue-600 to-blue-700 px-6 py-4 border-b-2 border-blue-700">
            <h2 class="text-white font-extrabold text-lg">{{ __('Verify Your Email Address') }}</h2>
        </div>

        <div class="p-6 space-y-4 text-sm text-gray-700">
            @if (session('resent'))
                <div class="p-3 rounded-xl bg-green-50 border-2 border-green-400 text-green-800 font-semibold" role="alert">
                    {{ __('A fresh verification link has been sent to your email address.') }}
                </div>
            @endif

            <p>{{ __('Before proceeding, please check your email for a verification link.') }}</p>

            <form method="POST" action="{{ route('verification.resend') }}">
                @csrf
                <button type="submit" class="sb-btn-outline w-full">
                    {{ __('Click here to request another link') }}
                </button>
            </form>
        </div>
    </div>
</div>
@endsection
