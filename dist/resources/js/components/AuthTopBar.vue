<template>
    <div class="w-full bg-white/95 dark:bg-slate-900/95 border-b-2 border-blue-500 py-3 px-4 md:px-6 shadow-sm">
        <div class="max-w-6xl mx-auto flex items-center justify-between gap-3">
            <a href="/" class="flex items-center shrink-0">
                <img src="/images/setifbook-logo.svg" alt="SETIFBOOK Logo" class="h-9 md:h-10 dark:brightness-110">
            </a>

            <div class="flex items-center gap-2.5">
                <!-- Language Switcher -->
                <div class="flex items-center rounded-xl border-2 border-blue-400 dark:border-blue-700 overflow-hidden text-xs font-extrabold">
                    <button
                        type="button"
                        @click="$store.dispatch('changeLocale', 'fr')"
                        class="px-2.5 py-1 transition"
                        :class="locale === 'fr' ? 'bg-blue-600 text-white' : 'bg-white dark:bg-slate-800 text-blue-700 dark:text-blue-300'">
                        FR
                    </button>
                    <button
                        type="button"
                        @click="$store.dispatch('changeLocale', 'ar')"
                        class="px-2.5 py-1 border-x border-blue-300 dark:border-blue-700 transition"
                        :class="locale === 'ar' ? 'bg-blue-600 text-white' : 'bg-white dark:bg-slate-800 text-blue-700 dark:text-blue-300'">
                        عربي
                    </button>
                    <button
                        type="button"
                        @click="$store.dispatch('changeLocale', 'en')"
                        class="px-2.5 py-1 transition"
                        :class="locale === 'en' ? 'bg-blue-600 text-white' : 'bg-white dark:bg-slate-800 text-blue-700 dark:text-blue-300'">
                        EN
                    </button>
                </div>

                <!-- Dark Mode Toggle -->
                <button
                    type="button"
                    @click="$store.dispatch('toggleDarkMode')"
                    class="w-9 h-9 rounded-xl flex items-center justify-center bg-blue-50 dark:bg-slate-800 border-2 border-blue-400 dark:border-blue-600 text-blue-700 dark:text-yellow-300">
                    <span v-if="darkMode">☀️</span>
                    <span v-else>🌙</span>
                </button>

                <a v-if="ctaHref" :href="ctaHref" class="sb-btn-outline text-xs md:text-sm py-1.5 px-3.5">
                    {{ $t(ctaKey) }}
                </a>
            </div>
        </div>
    </div>
</template>

<script>
import { mapGetters } from 'vuex';

export default {
    name: 'AuthTopBar',
    props: {
        ctaHref: { type: String, default: '' },
        ctaKey: { type: String, default: 'auth_create_account' },
    },
    computed: {
        ...mapGetters(['locale', 'darkMode']),
    },
};
</script>
