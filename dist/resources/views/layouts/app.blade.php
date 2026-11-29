<!doctype html>
<html lang="fr" dir="ltr">
<head>
    <meta charset="utf-8">
    <meta name="viewport" content="width=device-width, initial-scale=1">
    <meta name="csrf-token" content="{{ csrf_token() }}">

    <title>{{ config('app.name', 'SETIFBOOK') }} — سطيف بوك الجزائر</title>
    <link rel="icon" type="image/svg+xml" href="{{ asset('favicon.svg') }}">

    <!-- Apply saved language/RTL & dark mode before first paint -->
    <script>
        window.SETIFBOOK_IS_GUEST = {{ auth()->guest() ? 'true' : 'false' }};
        (function () {
            try {
                var loc = localStorage.getItem('setifbook_locale') || 'ar';
                var dark = localStorage.getItem('setifbook_dark') === '1';
                document.documentElement.setAttribute('lang', loc);
                document.documentElement.setAttribute('dir', loc === 'ar' ? 'rtl' : 'ltr');
                if (dark) document.documentElement.classList.add('dark');
            } catch (e) {}
        })();
    </script>

    <script src="{{ asset('js/app.js') }}" defer></script>

    <link rel="dns-prefetch" href="//fonts.gstatic.com">
    <link href="https://fonts.googleapis.com/css2?family=Cairo:wght@500;600;700;800;900&family=Tajawal:wght@500;700;800&family=Nunito:wght@400;600;700;800;900&display=swap" rel="stylesheet">

    <link href="{{ asset('css/app.css') }}" rel="stylesheet">
    <style>
        html[dir="rtl"] body { font-family: 'Cairo', 'Tajawal', 'Nunito', sans-serif; }
        html[dir="ltr"] body { font-family: 'Nunito', 'Cairo', sans-serif; }
    </style>
</head>
<body class="text-slate-800 dark:text-slate-100 antialiased min-h-screen transition-colors duration-150">
    <div id="app" class="min-h-screen">
        @yield('content')
    </div>
</body>
</html>
