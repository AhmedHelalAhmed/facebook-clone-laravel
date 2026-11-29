<template>
    <div class="z-30 shrink-0">
        <!-- Algerian & Sétif Heritage Ribbon -->
        <div class="h-1 w-full algeria-ribbon"></div>

        <header class="bg-white/95 dark:bg-slate-900/95 backdrop-blur h-16 px-2.5 md:px-6 flex items-center justify-between gap-2 border-b border-slate-200 dark:border-slate-800 shadow-sm">
            <!-- Brand + Search Bar + Mobile Search Button -->
            <div class="flex items-center gap-2 min-w-0">
                <router-link to="/" class="flex items-center shrink-0">
                    <img src="/images/setifbook-logo.svg" alt="SETIFBOOK" class="h-9 md:h-10 dark:brightness-125">
                </router-link>

                <!-- Desktop/Tablet Search Input + Search Button -->
                <form @submit.prevent="submitSearch" class="hidden sm:flex items-center gap-1.5">
                    <input
                        v-model="searchQuery"
                        type="text"
                        :placeholder="searchPlaceholder"
                        class="rounded-xl w-44 lg:w-64 bg-slate-100 dark:bg-slate-800 border border-slate-300 dark:border-slate-700 focus:border-blue-600 h-9 px-3.5 text-xs md:text-sm text-slate-800 dark:text-slate-100 placeholder-slate-400 focus:outline-none transition">
                    <button
                        type="submit"
                        class="h-9 px-3 rounded-xl bg-blue-600 hover:bg-blue-700 text-white text-xs font-extrabold flex items-center gap-1 transition shrink-0"
                        :title="searchPlaceholder">
                        <span>🔍</span>
                        <span class="hidden xl:inline">{{ searchBtnLabel }}</span>
                    </button>
                </form>

                <!-- Mobile Quick Search Pages & Groups Button -->
                <router-link
                    to="/search"
                    class="sm:hidden h-9 px-2.5 rounded-xl bg-blue-50 dark:bg-slate-800 border border-blue-200 dark:border-slate-700 text-blue-700 dark:text-blue-300 text-xs font-extrabold flex items-center gap-1 shrink-0">
                    <span>🔍</span>
                    <span>{{ searchShortLabel }}</span>
                </router-link>
            </div>

            <!-- Center Navigation Tabs (Desktop) -->
            <nav class="hidden md:flex items-center gap-1.5">
                <router-link
                    to="/"
                    exact
                    :title="$t('nav_home')"
                    class="px-3 h-10 rounded-xl flex items-center gap-1.5 font-bold text-xs lg:text-sm border transition"
                    :class="$route.path === '/' ? 'bg-blue-600 text-white border-blue-700 shadow-sm' : 'text-slate-700 dark:text-slate-200 bg-slate-50 dark:bg-slate-800 border-slate-200 dark:border-slate-700 hover:border-blue-500'">
                    <svg class="w-4 h-4 fill-current" viewBox="0 0 24 24"><path d="M12 3l9 8h-3v9h-5v-6H11v6H6v-9H3l9-8z"/></svg>
                    <span class="hidden xl:inline">{{ $t('nav_home') }}</span>
                </router-link>

                <router-link
                    to="/medical"
                    title="Portail Médical / الفضاء الطبي"
                    class="px-3 h-10 rounded-xl flex items-center gap-1.5 font-extrabold text-xs lg:text-sm border transition"
                    :class="$route.path.startsWith('/medical') ? 'bg-emerald-700 text-white border-emerald-800 shadow-sm' : 'text-emerald-800 dark:text-emerald-300 bg-emerald-50 dark:bg-slate-800 border-emerald-200 dark:border-slate-700 hover:border-emerald-500'">
                    <span>🩺</span>
                    <span class="hidden xl:inline">{{ locale === 'ar' ? 'الفضاء الطبي' : 'Médical' }}</span>
                </router-link>

                <router-link
                    to="/pages"
                    :title="$t('nav_pages')"
                    class="px-3 h-10 rounded-xl flex items-center gap-1.5 font-bold text-xs lg:text-sm border transition"
                    :class="$route.path.startsWith('/pages') ? 'bg-blue-600 text-white border-blue-700 shadow-sm' : 'text-slate-700 dark:text-slate-200 bg-slate-50 dark:bg-slate-800 border-slate-200 dark:border-slate-700 hover:border-blue-500'">
                    <svg class="w-4 h-4 fill-current" viewBox="0 0 24 24"><path d="M14.4 6L14 4H5v17h2v-7h5.6l.4 2h7V6z"/></svg>
                    <span class="hidden xl:inline">{{ $t('nav_pages') }}</span>
                </router-link>

                <router-link
                    to="/groups"
                    :title="$t('nav_groups')"
                    class="px-3 h-10 rounded-xl flex items-center gap-1.5 font-bold text-xs lg:text-sm border transition"
                    :class="$route.path.startsWith('/groups') ? 'bg-blue-600 text-white border-blue-700 shadow-sm' : 'text-slate-700 dark:text-slate-200 bg-slate-50 dark:bg-slate-800 border-slate-200 dark:border-slate-700 hover:border-blue-500'">
                    <svg class="w-4 h-4 fill-current" viewBox="0 0 24 24"><path d="M12 12.75c1.63 0 3.07.39 4.24.9 1.08.48 1.76 1.56 1.76 2.73V18H6v-1.61c0-1.18.68-2.26 1.76-2.73 1.17-.52 2.61-.91 4.24-.91zM4 13c1.1 0 2-.9 2-2s-.9-2-2-2-2 .9-2 2 .9 2 2 2zm18 0c1.1 0 2-.9 2-2s-.9-2-2-2-2 .9-2 2 .9 2 2 2zm-10-2c1.66 0 3-1.34 3-3s-1.34-3-3-3-3 1.34-3 3 1.34 3 3 3z"/></svg>
                    <span class="hidden xl:inline">{{ $t('nav_groups') }}</span>
                </router-link>

                <router-link
                    v-if="authUser"
                    to="/friends"
                    :title="$t('nav_friends')"
                    class="relative px-3 h-10 rounded-xl flex items-center gap-1.5 font-bold text-xs lg:text-sm border transition"
                    :class="$route.path === '/friends' ? 'bg-blue-600 text-white border-blue-700 shadow-sm' : 'text-slate-700 dark:text-slate-200 bg-slate-50 dark:bg-slate-800 border-slate-200 dark:border-slate-700 hover:border-blue-500'">
                    <svg class="w-4 h-4 fill-current" viewBox="0 0 24 24"><path d="M16 11c1.66 0 2.99-1.34 2.99-3S17.66 5 16 5s-3 1.34-3 3 1.34 3 3 3zm-8 0c1.66 0 2.99-1.34 2.99-3S9.66 5 8 5 5 6.34 5 8s1.34 3 3 3zm0 2c-2.33 0-7 1.17-7 3.5V19h14v-2.5c0-2.33-4.67-3.5-7-3.5zm8 0c-.29 0-.62.02-.97.05 1.16.84 1.97 1.97 1.97 3.45V19h6v-2.5c0-2.33-4.67-3.5-7-3.5z"/></svg>
                    <span class="hidden xl:inline">{{ $t('nav_friends') }}</span>
                    <span v-if="counts.pending_friend_requests > 0" class="px-1.5 bg-red-600 text-white text-[10px] font-extrabold rounded-full">
                        {{ counts.pending_friend_requests }}
                    </span>
                </router-link>

                <router-link
                    v-if="authUser"
                    to="/messages"
                    :title="$t('nav_messages')"
                    class="relative px-3 h-10 rounded-xl flex items-center gap-1.5 font-bold text-xs lg:text-sm border transition"
                    :class="$route.path.startsWith('/messages') ? 'bg-blue-600 text-white border-blue-700 shadow-sm' : 'text-slate-700 dark:text-slate-200 bg-slate-50 dark:bg-slate-800 border-slate-200 dark:border-slate-700 hover:border-blue-500'">
                    <svg class="w-4 h-4 fill-current" viewBox="0 0 24 24"><path d="M20 2H4c-1.1 0-2 .9-2 2v18l4-4h14c1.1 0 2-.9 2-2V4c0-1.1-.9-2-2-2z"/></svg>
                    <span class="hidden xl:inline">{{ $t('nav_messages') }}</span>
                    <span v-if="counts.unread_messages > 0" class="px-1.5 bg-red-600 text-white text-[10px] font-extrabold rounded-full">
                        {{ counts.unread_messages }}
                    </span>
                </router-link>

                <router-link
                    v-if="authUser"
                    to="/notifications"
                    :title="$t('nav_notifications')"
                    class="relative px-3 h-10 rounded-xl flex items-center gap-1.5 font-bold text-xs lg:text-sm border transition"
                    :class="$route.path === '/notifications' ? 'bg-blue-600 text-white border-blue-700 shadow-sm' : 'text-slate-700 dark:text-slate-200 bg-slate-50 dark:bg-slate-800 border-slate-200 dark:border-slate-700 hover:border-blue-500'">
                    <svg class="w-4 h-4 fill-current" viewBox="0 0 24 24"><path d="M12 22c1.1 0 2-.9 2-2h-4c0 1.1.9 2 2 2zm6-6v-5c0-3.07-1.63-5.64-4.5-6.32V4c0-.83-.67-1.5-1.5-1.5s-1.5.67-1.5 1.5v.68C7.64 5.36 6 7.92 6 11v5l-2 2v1h16v-1l-2-2z"/></svg>
                    <span v-if="counts.unread_notifications > 0" class="px-1.5 bg-red-600 text-white text-[10px] font-extrabold rounded-full">
                        {{ counts.unread_notifications }}
                    </span>
                </router-link>
            </nav>

            <!-- Right Controls: Super Admin (Visible on ALL devices!), Language, Dark Mode, Profile, Logout -->
            <div class="flex items-center gap-1.5 md:gap-2 shrink-0">
                <!-- Super Admin Button (Visible on BOTH Mobile & Desktop!) -->
                <router-link
                    v-if="isSuperAdmin"
                    to="/admin/dashboard"
                    class="flex items-center gap-1 px-2.5 py-1.5 rounded-xl bg-amber-600 hover:bg-amber-700 text-white border border-amber-700 text-xs font-extrabold shadow-sm transition">
                    <span>👑</span>
                    <span>{{ adminShortLabel }}</span>
                </router-link>

                <router-link
                    v-else-if="isPlatformModerator"
                    to="/moderator/dashboard"
                    class="flex items-center gap-1 px-2.5 py-1.5 rounded-xl bg-amber-500 text-white border border-amber-600 text-xs font-extrabold shadow-sm">
                    <span>🛡️</span>
                    <span class="hidden sm:inline">{{ $t('nav_moderator') }}</span>
                </router-link>

                <router-link
                    v-if="authUser"
                    to="/dashboard"
                    :title="$t('nav_my_dashboard')"
                    class="hidden lg:flex items-center gap-1 px-2.5 py-1.5 rounded-xl bg-blue-50 dark:bg-slate-800 border border-blue-200 dark:border-slate-700 text-xs font-extrabold text-blue-800 dark:text-blue-200 transition">
                    <span>⚙️</span>
                    <span>{{ $t('nav_my_dashboard') }}</span>
                </router-link>

                <!-- Language Switcher (🌐 Languages Button) -->
                <div class="flex items-center rounded-xl border border-slate-300 dark:border-slate-700 overflow-hidden text-[11px] font-extrabold shadow-sm" title="اللغات / Langues / Languages">
                    <span class="px-1.5 py-1 bg-slate-100 dark:bg-slate-900 text-xs">🌐</span>
                    <button
                        @click="$store.dispatch('changeLocale', 'ar')"
                        class="px-2 py-1 transition"
                        :class="locale === 'ar' ? 'bg-blue-600 text-white' : 'bg-white dark:bg-slate-800 text-slate-700 dark:text-slate-300'">
                        عربي
                    </button>
                    <button
                        @click="$store.dispatch('changeLocale', 'fr')"
                        class="px-2 py-1 border-x border-slate-200 dark:border-slate-700 transition"
                        :class="locale === 'fr' ? 'bg-blue-600 text-white' : 'bg-white dark:bg-slate-800 text-slate-700 dark:text-slate-300'">
                        FR
                    </button>
                    <button
                        @click="$store.dispatch('changeLocale', 'en')"
                        class="px-2 py-1 transition"
                        :class="locale === 'en' ? 'bg-blue-600 text-white' : 'bg-white dark:bg-slate-800 text-slate-700 dark:text-slate-300'">
                        EN
                    </button>
                </div>

                <!-- Android APK Download (on Web) OR Lite Server Settings (inside Android Lite App) -->
                <button
                    v-if="isAndroidLite"
                    @click="openNativeLiteSettings"
                    title="SETIFBOOK Lite"
                    class="px-2 py-1 rounded-xl bg-emerald-700 text-white text-[10px] font-extrabold border border-emerald-500">
                    LITE ⚙️
                </button>
                <a
                    v-else
                    href="/download/setifbook-lite.apk"
                    :title="locale === 'ar' ? 'تحميل تطبيق الأندرويد SETIFBOOK Lite' : 'Download Android Lite APK'"
                    class="flex items-center gap-1 px-2.5 py-1.5 rounded-xl bg-slate-900 dark:bg-emerald-700 text-white text-xs font-extrabold hover:opacity-90 transition">
                    <span>📱</span>
                    <span class="hidden xl:inline">APK</span>
                </a>

                <!-- Dark Mode Toggle -->
                <button
                    @click="$store.dispatch('toggleDarkMode')"
                    :title="darkMode ? $t('light_mode') : $t('dark_mode')"
                    class="w-9 h-9 rounded-xl flex items-center justify-center bg-slate-100 dark:bg-slate-800 border border-slate-300 dark:border-slate-700 text-slate-700 dark:text-yellow-300 transition">
                    <span class="text-sm">{{ darkMode ? '☀️' : '🌙' }}</span>
                </button>

                <!-- User Profile Pill -->
                <router-link
                    v-if="authUser"
                    :to="'/users/' + authUser.id"
                    class="hidden sm:flex items-center gap-2 px-2.5 py-1 rounded-full bg-blue-50 dark:bg-slate-800 border border-blue-200 dark:border-slate-700 transition">
                    <img :src="$avatar(authUser.avatar, authUser.name)"
                         alt="avatar" class="w-7 h-7 rounded-full object-cover border border-blue-600">
                    <span class="text-xs font-extrabold text-slate-800 dark:text-slate-100 max-w-[90px] truncate">
                        {{ authUser.name }}
                    </span>
                </router-link>

                <!-- Logout (Authenticated) OR Login/Register (Guest) -->
                <button
                    v-if="authUser"
                    @click="logout"
                    :title="$t('nav_logout')"
                    class="px-2.5 py-1.5 rounded-xl bg-white dark:bg-slate-800 border border-slate-300 dark:border-slate-700 text-slate-700 dark:text-slate-200 hover:bg-red-600 hover:text-white hover:border-red-600 text-xs font-extrabold transition">
                    <span class="hidden sm:inline">{{ $t('nav_logout') }}</span>
                    <span class="sm:hidden">🚪</span>
                </button>
                <template v-else>
                    <a
                        href="/login"
                        class="px-3 py-1.5 rounded-xl bg-blue-600 hover:bg-blue-700 text-white text-xs font-extrabold transition">
                        🔑 {{ locale === 'ar' ? 'دخول' : (locale === 'en' ? 'Login' : 'Connexion') }}
                    </a>
                    <a
                        href="/register"
                        class="hidden sm:inline-flex px-2.5 py-1.5 rounded-xl bg-emerald-700 hover:bg-emerald-800 text-white text-xs font-extrabold transition">
                        {{ locale === 'ar' ? 'تسجيل' : (locale === 'en' ? 'Sign up' : "S'inscrire") }}
                    </a>
                </template>
            </div>
        </header>
    </div>
</template>

<script>
import { mapGetters } from 'vuex';

export default {
    name: 'Nav',
    data() {
        return {
            searchQuery: this.$route.query.q || '',
        };
    },
    computed: {
        ...mapGetters(['authUser', 'isSuperAdmin', 'isPlatformModerator', 'counts', 'locale', 'darkMode']),
        searchPlaceholder() {
            if (this.locale === 'ar') return 'ابحث عن صفحات، جروبات، أصدقاء...';
            if (this.locale === 'en') return 'Search Pages, Groups, People...';
            return 'Rechercher Pages, Groupes, Amis...';
        },
        searchBtnLabel() {
            if (this.locale === 'ar') return 'بحث';
            if (this.locale === 'en') return 'Search';
            return 'Chercher';
        },
        searchShortLabel() {
            return this.locale === 'ar' ? 'بحث' : 'Search';
        },
        adminShortLabel() {
            if (this.locale === 'ar') return 'الإدارة';
            return 'Admin';
        },
        isAndroidLite() {
            return typeof navigator !== 'undefined' && /SetifbookLiteAndroid/i.test(navigator.userAgent || '');
        },
    },
    watch: {
        '$route.query.q'(val) {
            this.searchQuery = val || '';
        },
    },
    methods: {
        openNativeLiteSettings() {
            if (window.AndroidLite && window.AndroidLite.openServerSettings) {
                window.AndroidLite.openServerSettings();
            }
        },
        submitSearch() {
            const q = this.searchQuery.trim();
            this.$router.push({ path: '/search', query: q ? { q } : {} }).catch(() => {});
        },
        logout() {
            axios.post('/logout').finally(() => {
                window.location.href = '/login';
            });
        },
    },
};
</script>
