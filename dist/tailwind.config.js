module.exports = {
    darkMode: 'class',
    content: [
        './resources/**/*.blade.php',
        './resources/js/**/*.js',
        './resources/js/**/*.vue',
        './resources/sass/**/*.scss',
    ],
    theme: {
        extend: {
            colors: {
                setif: {
                    50: '#EFF6FF',
                    100: '#DBEAFE',
                    200: '#BFDBFE',
                    300: '#93C5FD',
                    400: '#60A5FA',
                    500: '#1877F2',
                    600: '#1464D2',
                    700: '#0E4FB0',
                    800: '#0F294A',
                },
            },
        },
    },
    plugins: [],
}
