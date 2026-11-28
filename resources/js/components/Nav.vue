<template>
    <header class="bg-white dark:bg-slate-900 h-16 px-3 md:px-6 flex items-center justify-between gap-3 border-t-4 border-t-blue-600 border-b-2 border-b-blue-500 shadow-sm z-30 shrink-0">
        <!-- Brand + Search -->
        <div class="flex items-center gap-3 min-w-0">
            <router-link to="/" class="flex items-center shrink-0">
                <img src="/images/setifbook-logo.svg" alt="SETIFBOOK" class="h-9 md:h-10 dark:brightness-110">
            </router-link>

            <form @submit.prevent="submitSearch" class="relative hidden sm:block">
                <input
                    v-model="searchQuery"
                    type="text"
                    :placeholder="$t('nav_search_placeholder')"
                    class="rounded-full w-44 lg:w-64 bg-blue-50/70 dark:bg-slate-800 border-2 border-blue-300 dark:border-blue-700 focus:border-blue-600 dark:focus:border-blue-400 h-9 px-4 text-sm text-slate-800 dark:text-slate-100 placeholder-blue-400 focus:outline-none transition">
            </form>
        </div>

        <!-- Center Navigation Tabs (Desktop) -->
        <nav class="hidden md:flex items-center gap-1.5">
            <router-link
                to="/"
                exact
                :title="$t('nav_home')"
                class="px-3.5 h-10 rounded-xl flex items-center gap-1.5 font-bold text-xs lg:text-sm border-2 transition"
                :class="$route.path === '/' ? 'bg-blue-600 text-white border-blue-700 shadow-sm' : 'text-blue-700 dark:text-blue-300 bg-blue-50/50 dark:bg-slate-800 border-blue-200 dark:border-blue-800 hover:border-blue-500'">
                <svg class="w-4 h-4 fill-current" viewBox="0 0 24 24"><path d="M12 3l9 8h-3v9h-5v-6H11v6H6v-9H3l9-8z"/></svg>
                <span class="hidden xl:inline">{{ $t('nav_home') }}</span>
            </router-link>

            <router-link
                to="/friends"
                :title="$t('nav_friends')"
                class="relative px-3.5 h-10 rounded-xl flex items-center gap-1.5 font-bold text-xs lg:text-sm border-2 transition"
                :class="$route.path === '/friends' ? 'bg-blue-600 text-white border-blue-700 shadow-sm' : 'text-blue-700 dark:text-blue-300 bg-blue-50/50 dark:bg-slate-800 border-blue-200 dark:border-blue-800 hover:border-blue-500'">
                <svg class="w-4 h-4 fill-current" viewBox="0 0 24 24"><path d="M16 11c1.66 0 2.99-1.34 2.99-3S17.66 5 16 5s-3 1.34-3 3 1.34 3 3 3zm-8 0c1.66 0 2.99-1.34 2.99-3S9.66 5 8 5 5 6.34 5 8s1.34 3 3 3zm0 2c-2.33 0-7 1.17-7 3.5V19h14v-2.5c0-2.33-4.67-3.5-7-3.5zm8 0c-.29 0-.62.02-.97.05 1.16.84 1.97 1.97 1.97 3.45V19h6v-2.5c0-2.33-4.67-3.5-7-3.5z"/></svg>
                <span class="hidden xl:inline">{{ $t('nav_friends') }}</span>
                <span v-if="counts.pending_friend_requests > 0" class="px-1.5 py-0.2 bg-red-600 text-white text-[10px] font-extrabold rounded-full">
                    {{ counts.pending_friend_requests }}
                </span>
            </router-link>

            <router-link
                to="/pages"
                :title="$t('nav_pages')"
                class="px-3.5 h-10 rounded-xl flex items-center gap-1.5 font-bold text-xs lg:text-sm border-2 transition"
                :class="$route.path.startsWith('/pages') ? 'bg-blue-600 text-white border-blue-700 shadow-sm' : 'text-blue-700 dark:text-blue-300 bg-blue-50/50 dark:bg-slate-800 border-blue-200 dark:border-blue-800 hover:border-blue-500'">
                <svg class="w-4 h-4 fill-current" viewBox="0 0 24 24"><path d="M14.4 6L14 4H5v17h2v-7h5.6l.4 2h7V6z"/></svg>
                <span class="hidden xl:inline">{{ $t('nav_pages') }}</span>
            </router-link>

            <router-link
                to="/groups"
                :title="$t('nav_groups')"
                class="px-3.5 h-10 rounded-xl flex items-center gap-1.5 font-bold text-xs lg:text-sm border-2 transition"
                :class="$route.path.startsWith('/groups') ? 'bg-blue-600 text-white border-blue-700 shadow-sm' : 'text-blue-700 dark:text-blue-300 bg-blue-50/50 dark:bg-slate-800 border-blue-200 dark:border-blue-800 hover:border-blue-500'">
                <svg class="w-4 h-4 fill-current" viewBox="0 0 24 24"><path d="M12 12.75c1.63 0 3.07.39 4.24.9 1.08.48 1.76 1.56 1.76 2.73V18H6v-1.61c0-1.18.68-2.26 1.76-2.73 1.17-.52 2.61-.91 4.24-.91zM4 13c1.1 0 2-.9 2-2s-.9-2-2-2-2 .9-2 2 .9 2 2 2zm18 0c1.1 0 2-.9 2-2s-.9-2-2-2-2 .9-2 2 .9 2 2 2zm-10-2c1.66 0 3-1.34 3-3s-1.34-3-3-3-3 1.34-3 3 1.34 3 3 3z"/></svg>
                <span class="hidden xl:inline">{{ $t('nav_groups') }}</span>
            </router-link>

            <router-link
                to="/messages"
                :title="$t('nav_messages')"
                class="relative px-3.5 h-10 rounded-xl flex items-center gap-1.5 font-bold text-xs lg:text-sm border-2 transition"
                :class="$route.path.startsWith('/messages') ? 'bg-blue-600 text-white border-blue-700 shadow-sm' : 'text-blue-700 dark:text-blue-300 bg-blue-50/50 dark:bg-slate-800 border-blue-200 dark:border-blue-800 hover:border-blue-500'">
                <svg class="w-4 h-4 fill-current" viewBox="0 0 24 24"><path d="M20 2H4c-1.1 0-2 .9-2 2v18l4-4h14c1.1 0 2-.9 2-2V4c0-1.1-.9-2-2-2z"/></svg>
                <span class="hidden xl:inline">{{ $t('nav_messages') }}</span>
                <span v-if="counts.unread_messages > 0" class="px-1.5 py-0.2 bg-red-600 text-white text-[10px] font-extrabold rounded-full">
                    {{ counts.unread_messages }}
                </span>
            </router-link>

            <router-link
                to="/notifications"
                :title="$t('nav_notifications')"
                class="relative px-3.5 h-10 rounded-xl flex items-center gap-1.5 font-bold text-xs lg:text-sm border-2 transition"
                :class="$route.path === '/notifications' ? 'bg-blue-600 text-white border-blue-700 shadow-sm' : 'text-blue-700 dark:text-blue-300 bg-blue-50/50 dark:bg-slate-800 border-blue-200 dark:border-blue-800 hover:border-blue-500'">
                <svg class="w-4 h-4 fill-current" viewBox="0 0 24 24"><path d="M12 22c1.1 0 2-.9 2-2h-4c0 1.1.9 2 2 2zm6-6v-5c0-3.07-1.63-5.64-4.5-6.32V4c0-.83-.67-1.5-1.5-1.5s-1.5.67-1.5 1.5v.68C7.64 5.36 6 7.92 6 11v5l-2 2v1h16v-1l-2-2z"/></svg>
                <span v-if="counts.unread_notifications > 0" class="px-1.5 py-0.2 bg-red-600 text-white text-[10px] font-extrabold rounded-full">
                    {{ counts.unread_notifications }}
                </span>
            </router-link>
        </nav>

        <!-- Right Controls: Language, Dark Mode, Profile, Logout -->
        <div class="flex items-center gap-2 shrink-0">
            <!-- Language Switcher (Default FR + AR + EN) -->
            <div class="flex items-center rounded-xl border-2 border-blue-400 dark:border-blue-700 overflow-hidden text-[11px] font-extrabold">
                <button
                    @click="$store.dispatch('changeLocale', 'fr')"
                    class="px-2 py-1 transition"
                    :class="locale === 'fr' ? 'bg-blue-600 text-white' : 'bg-white dark:bg-slate-800 text-blue-700 dark:text-blue-300 hover:bg-blue-50'">
                    FR
                </button>
                <button
                    @click="$store.dispatch('changeLocale', 'ar')"
                    class="px-2 py-1 border-x border-blue-300 dark:border-blue-700 transition"
                    :class="locale === 'ar' ? 'bg-blue-600 text-white' : 'bg-white dark:bg-slate-800 text-blue-700 dark:text-blue-300 hover:bg-blue-50'">
                    عربي
                </button>
                <button
                    @click="$store.dispatch('changeLocale', 'en')"
                    class="px-2 py-1 transition"
                    :class="locale === 'en' ? 'bg-blue-600 text-white' : 'bg-white dark:bg-slate-800 text-blue-700 dark:text-blue-300 hover:bg-blue-50'">
                    EN
                </button>
            </div>

            <!-- Dark / Light Mode Toggle -->
            <button
                @click="$store.dispatch('toggleDarkMode')"
                :title="darkMode ? $t('light_mode') : $t('dark_mode')"
                class="w-9 h-9 rounded-xl flex items-center justify-center bg-blue-50 dark:bg-slate-800 border-2 border-blue-400 dark:border-blue-600 text-blue-700 dark:text-yellow-300 hover:border-blue-600 transition">
                <svg v-if="darkMode" class="w-4 h-4 fill-current" viewBox="0 0 24 24">
                    <path d="M6.76 4.84l-1.8-1.79-1.41 1.41 1.79 1.79 1.42-1.41zM4 10.5H1v2h3v-2zm9-9.95h-2V3.5h2V.55zm7.45 3.91l-1.41-1.41-1.79 1.79 1.41 1.41 1.79-1.79zm-3.21 13.7l1.79 1.8 1.41-1.41-1.8-1.79-1.4 1.4zM20 10.5v2h3v-2h-3zm-8-5c-3.31 0-6 2.69-6 6s2.69 6 6 6 6-2.69 6-6-2.69-6-6-6zm-1 16.95h2V19.5h-2v2.95zm-7.45-3.91l1.41 1.41 1.79-1.8-1.41-1.41-1.79 1.8z"/>
                </svg>
                <svg v-else class="w-4 h-4 fill-current" viewBox="0 0 24 24">
                    <path d="M12 3a9 9 0 109 9c0-.46-.04-.92-.1-1.36a5.389 5.389 0 01-4.4 2.26 5.403 5.403 0 01-3.14-9.8c-.44-.06-.9-.1-1.36-.1z"/>
                </svg>
            </button>

            <!-- User Profile Pill -->
            <router-link
                v-if="authUser"
                to="/dashboard"
                :title="$t('nav_my_dashboard')"
                class="hidden lg:flex items-center gap-1.5 px-2.5 py-1.5 rounded-xl bg-blue-50 dark:bg-slate-800 border-2 border-blue-400 dark:border-blue-600 hover:border-blue-600 text-xs font-extrabold text-blue-800 dark:text-blue-200 transition">
                <span>⚙️</span>
                <span>{{ $t('nav_my_dashboard') }}</span>
            </router-link>

            <router-link
                v-if="isPlatformModerator && !isSuperAdmin"
                to="/moderator/dashboard"
                class="hidden sm:flex items-center gap-1 px-2.5 py-1.5 rounded-xl bg-amber-500 text-white border-2 border-amber-600 text-xs font-extrabold shadow-sm">
                <span>🛡️</span>
                <span class="hidden xl:inline">{{ $t('nav_moderator') }}</span>
            </router-link>

            <router-link
                v-if="isSuperAdmin"
                to="/admin/dashboard"
                class="hidden sm:flex items-center gap-1 px-2.5 py-1.5 rounded-xl bg-indigo-600 hover:bg-indigo-700 text-white border-2 border-indigo-800 text-xs font-extrabold shadow-sm transition">
                <span>👑</span>
                <span class="hidden xl:inline">{{ $t('nav_super_admin') }}</span>
            </router-link>

            <router-link
                v-if="authUser"
                :to="'/users/' + authUser.id"
                class="hidden sm:flex items-center gap-2 px-2.5 py-1 rounded-full bg-blue-50 dark:bg-slate-800 border-2 border-blue-400 dark:border-blue-600 hover:border-blue-600 transition">
                <img :src="$avatar(authUser.avatar, authUser.name)"
                     alt="avatar" class="w-7 h-7 rounded-full object-cover border border-blue-500">
                <span class="text-xs font-extrabold text-blue-900 dark:text-blue-200 max-w-[95px] truncate">
                    {{ authUser.name }}
                </span>
            </router-link>

            <!-- Logout -->
            <button
                @click="logout"
                :title="$t('nav_logout')"
                class="px-2.5 py-1.5 rounded-xl bg-white dark:bg-slate-800 border-2 border-blue-500 text-blue-700 dark:text-blue-300 hover:bg-blue-600 hover:text-white text-xs font-extrabold transition">
                {{ $t('nav_logout') }}
            </button>
        </div>
    </header>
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
    },
    watch: {
        '$route.query.q'(val) {
            this.searchQuery = val || '';
        },
    },
    methods: {
        submitSearch() {
            const q = this.searchQuery.trim();
            if (!q) return;
            this.$router.push({ path: '/search', query: { q } }).catch(() => {});
        },
        logout() {
            axios.post('/logout').finally(() => {
                window.location.href = '/login';
            });
        },
    },
};
</script>
