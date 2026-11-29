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
                // Remap primary brand palette to Authentic Algerian Emerald & Sétif High-Plateaus
                blue: {
                    50: '#F3F8F5',
                    100: '#E2F1E8',
                    200: '#C4E3D2',
                    300: '#93CCB0',
                    400: '#52AD83',
                    500: '#0E8A53',
                    600: '#006B38',
                    700: '#00552C',
                    800: '#064025',
                    900: '#042B19',
                },
                indigo: {
                    50: '#FEFBEB',
                    100: '#FEF3C7',
                    200: '#FDE68A',
                    500: '#D97706',
                    600: '#B45309',
                    700: '#92400E',
                    800: '#78350F',
                    900: '#451A03',
                },
                dz: {
                    green: '#006B38',
                    red: '#D21034',
                    gold: '#D97706',
                },
            },
        },
    },
    plugins: [],
}
