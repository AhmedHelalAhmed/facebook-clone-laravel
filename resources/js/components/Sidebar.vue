<template>
    <aside class="w-72 bg-white dark:bg-slate-900 p-4 border-e border-slate-200 dark:border-slate-800 flex-col justify-between overflow-y-auto">
        <div class="space-y-4">
            <!-- User Summary Card -->
            <router-link
                v-if="authUser"
                :to="'/users/' + authUser.id"
                class="flex items-center gap-3 p-3.5 rounded-2xl bg-gradient-to-br from-blue-50 via-white to-amber-50/40 dark:from-slate-800 dark:to-slate-900 border border-blue-200 dark:border-slate-700 hover:border-blue-500 transition shadow-sm">
                <div class="relative shrink-0">
                    <img :src="$avatar(authUser.avatar, authUser.name)"
                         alt="avatar"
                         class="w-12 h-12 rounded-full object-cover border-2 border-blue-600">
                    <span class="absolute bottom-0 right-0 w-3.5 h-3.5 rounded-full bg-emerald-500 border-2 border-white dark:border-slate-900"></span>
                </div>
                <div class="min-w-0">
                    <p class="text-sm font-extrabold text-slate-900 dark:text-white truncate">{{ authUser.name }}</p>
                    <p class="text-xs font-bold text-blue-600 dark:text-blue-400">🇩🇿 {{ $t('nav_profile') }}</p>
                </div>
            </router-link>

            <!-- Governance & AI Dashboards -->
            <div class="space-y-1.5">
                <router-link
                    v-if="isSuperAdmin"
                    to="/admin/dashboard"
                    class="flex items-center justify-between px-3.5 py-2.5 rounded-xl font-extrabold text-xs bg-gradient-to-r from-amber-600 to-amber-700 text-white border border-amber-800 hover:from-amber-700 hover:to-amber-800 shadow-sm transition">
                    <span>👑 {{ $t('nav_super_admin') }}</span>
                    <span v-if="counts.open_reports > 0" class="px-2 py-0.5 rounded-full bg-red-600 text-white text-[10px]">{{ counts.open_reports }}</span>
                </router-link>

                <router-link
                    v-if="isSuperAdmin"
                    to="/admin/ai"
                    class="flex items-center justify-between px-3.5 py-2.5 rounded-xl font-extrabold text-xs bg-gradient-to-r from-blue-600 to-blue-700 text-white border border-blue-800 shadow-sm transition">
                    <span>🤖 {{ aiNavLabel }}</span>
                    <span>✨</span>
                </router-link>

                <router-link
                    v-if="isPlatformModerator && !isSuperAdmin"
                    to="/moderator/dashboard"
                    class="flex items-center justify-between px-3.5 py-2.5 rounded-xl font-extrabold text-xs bg-amber-500 text-white border border-amber-700 shadow-sm transition">
                    <span>🛡️ {{ $t('nav_moderator') }}</span>
                    <span v-if="counts.open_reports > 0" class="px-2 py-0.5 rounded-full bg-red-600 text-white text-[10px]">{{ counts.open_reports }}</span>
                </router-link>

                <router-link
                    v-if="authUser"
                    to="/dashboard"
                    class="flex items-center justify-between px-3.5 py-2.5 rounded-xl font-extrabold text-xs bg-blue-50 dark:bg-slate-800 text-blue-800 dark:text-blue-200 border border-blue-200 dark:border-slate-700 hover:border-blue-500 transition">
                    <span>⚙️ {{ $t('nav_my_dashboard') }}</span>
                    <span>→</span>
                </router-link>

                <!-- Prominent Medical Portal Link (Open to Guests & Doctors) -->
                <router-link
                    to="/medical"
                    class="flex items-center justify-between px-3.5 py-2.5 rounded-xl font-extrabold text-xs bg-emerald-700 text-white border border-emerald-800 hover:bg-emerald-800 shadow-sm transition">
                    <span>🩺 {{ locale === 'ar' ? 'الفضاء الطبي (Portail Médical)' : 'Portail Médical IA' }}</span>
                    <span>→</span>
                </router-link>

                <!-- Prominent Search Pages & Groups Button -->
                <router-link
                    to="/search"
                    class="flex items-center justify-between px-3.5 py-2.5 rounded-xl font-extrabold text-xs bg-slate-100 dark:bg-slate-800 text-slate-800 dark:text-slate-100 border border-slate-300 dark:border-slate-700 hover:border-blue-500 transition">
                    <span>🔍 {{ discoverBtnLabel }}</span>
                    <span>→</span>
                </router-link>

                <!-- Android Lite APK Download / Open Card -->
                <div v-if="!isAndroidLite" class="p-2.5 rounded-xl bg-slate-900 text-white border border-blue-700 space-y-1.5 text-xs">
                    <div class="flex items-center justify-between">
                        <span class="font-extrabold text-emerald-300">📱 SETIFBOOK Lite</span>
                        <span class="text-[10px] px-1.5 py-0.5 rounded bg-amber-600 font-extrabold">APK</span>
                    </div>
                    <div class="flex gap-1.5">
                        <a href="/download/setifbook-lite.apk" class="flex-1 text-center py-1.5 rounded-lg bg-blue-600 hover:bg-blue-500 font-extrabold text-[11px] transition">
                            ⬇️ {{ locale === 'ar' ? 'تحميل للأندرويد' : 'Download APK' }}
                        </a>
                        <a :href="deepLinkUrl" class="px-2 py-1.5 rounded-lg bg-slate-800 border border-slate-600 text-amber-300 font-extrabold text-[11px]">
                            ⚡
                        </a>
                    </div>
                </div>
            </div>

            <!-- Primary Social Menu -->
            <nav class="space-y-1.5 pt-2 border-t border-slate-200 dark:border-slate-800">
                <router-link
                    v-for="item in menuItems"
                    :key="item.to"
                    :to="item.to"
                    :exact="item.exact"
                    class="flex items-center justify-between px-3.5 py-2.5 rounded-xl font-bold text-sm border transition"
                    :class="isActive(item) ? 'bg-blue-600 text-white border-blue-700 shadow-sm' : 'bg-white dark:bg-slate-800/70 text-slate-700 dark:text-slate-200 border-slate-200 dark:border-slate-800 hover:border-blue-500'">
                    <span class="truncate">{{ $t(item.label) }}</span>
                    <span v-if="item.badge > 0" class="px-2 py-0.5 text-xs font-extrabold rounded-full bg-red-600 text-white">
                        {{ item.badge }}
                    </span>
                </router-link>
            </nav>

            <!-- Managed Pages Shortcuts -->
            <div v-if="ownedPages && ownedPages.length > 0" class="pt-3 border-t border-slate-200 dark:border-slate-800 space-y-2">
                <h3 class="px-1 text-xs font-extrabold uppercase tracking-wider text-blue-700 dark:text-blue-400">
                    {{ $t('my_pages') }}
                </h3>
                <div
                    v-for="p in ownedPages"
                    :key="'p-' + p.id"
                    class="flex items-center justify-between gap-2 px-3 py-2 rounded-xl border border-slate-200 dark:border-slate-800 hover:border-blue-500 text-xs font-bold transition">
                    <router-link :to="'/pages/' + p.id" class="flex items-center gap-2 min-w-0 flex-1">
                        <img :src="$avatar(p.avatar, p.name)" class="w-7 h-7 rounded-lg object-cover border border-blue-400 shrink-0">
                        <span class="truncate">{{ p.name }}</span>
                    </router-link>
                    <router-link
                        v-if="p.can_manage !== false"
                        :to="'/pages/' + p.id + '/manage'"
                        :title="$t('manage_page_dashboard')"
                        class="px-2 py-1 rounded-lg bg-blue-50 dark:bg-slate-800 text-blue-700 dark:text-blue-300 hover:bg-blue-600 hover:text-white shrink-0">
                        ⚙️
                    </router-link>
                </div>
            </div>

            <!-- Joined & Managed Groups Shortcuts -->
            <div v-if="joinedGroups && joinedGroups.length > 0" class="pt-3 border-t border-slate-200 dark:border-slate-800 space-y-2">
                <h3 class="px-1 text-xs font-extrabold uppercase tracking-wider text-blue-700 dark:text-blue-400">
                    {{ $t('groups_title') }}
                </h3>
                <div
                    v-for="g in joinedGroups"
                    :key="'g-' + g.id"
                    class="flex items-center justify-between gap-2 px-3 py-2 rounded-xl border border-slate-200 dark:border-slate-800 hover:border-blue-500 text-xs font-bold transition">
                    <router-link :to="'/groups/' + g.id" class="flex items-center gap-2 min-w-0 flex-1">
                        <img :src="$avatar(g.avatar, g.name)" class="w-7 h-7 rounded-lg object-cover border border-blue-400 shrink-0">
                        <span class="truncate">{{ g.name }}</span>
                    </router-link>
                    <router-link
                        v-if="g.can_manage"
                        :to="'/groups/' + g.id + '/manage'"
                        :title="$t('manage_group_dashboard')"
                        class="px-2 py-1 rounded-lg bg-blue-50 dark:bg-slate-800 text-blue-700 dark:text-blue-300 hover:bg-blue-600 hover:text-white shrink-0">
                        ⚙️
                    </router-link>
                </div>
            </div>
        </div>

        <!-- Developer Attribution Card -->
        <div class="pt-4 mt-4 border-t border-slate-200 dark:border-slate-800 space-y-2">
            <div class="p-3 rounded-2xl bg-gradient-to-br from-blue-50 to-amber-50/50 dark:from-slate-800 dark:to-slate-800/80 border border-blue-200 dark:border-slate-700 space-y-1.5 text-xs">
                <p class="font-extrabold text-blue-800 dark:text-blue-300">👨‍💻 د. محمد سعودي</p>
                <p class="font-bold text-slate-700 dark:text-slate-200 text-[11px]">Dr Saoudi Mohamed</p>
                <div class="flex items-center gap-1.5 pt-0.5">
                    <a href="tel:+213657348908" dir="ltr" class="px-2 py-1 rounded-lg bg-blue-600 text-white font-extrabold text-[11px] hover:bg-blue-700 transition">
                        📞 +213657348908
                    </a>
                    <a href="https://wa.me/213657348908" target="_blank" rel="noopener" class="px-2 py-1 rounded-lg bg-emerald-100 dark:bg-slate-700 text-emerald-800 dark:text-emerald-300 font-extrabold text-[11px] hover:bg-emerald-200 transition">
                        WhatsApp
                    </a>
                </div>
            </div>
            <p class="text-[11px] font-bold text-slate-400 text-center">SETIFBOOK 🇩🇿 سطيف 19 &copy; 2026</p>
        </div>
    </aside>
</template>

<script>
import { mapGetters } from 'vuex';

export default {
    name: 'Sidebar',
    computed: {
        ...mapGetters(['authUser', 'isSuperAdmin', 'isPlatformModerator', 'counts', 'ownedPages', 'joinedGroups', 'locale']),
        aiNavLabel() {
            if (this.locale === 'ar') return 'مركز الذكاء الاصطناعي (AI)';
            if (this.locale === 'en') return 'AI Studio & Guard';
            return 'Studio IA & Modération';
        },
        discoverBtnLabel() {
            if (this.locale === 'ar') return 'بحث الجروبات والصفحات';
            if (this.locale === 'en') return 'Search Pages & Groups';
            return 'Chercher Pages & Groupes';
        },
        isAndroidLite() {
            return typeof navigator !== 'undefined' && /SetifbookLiteAndroid/i.test(navigator.userAgent || '');
        },
        deepLinkUrl() {
            const origin = typeof window !== 'undefined' ? window.location.origin : '';
            return 'setifbook://connect?url=' + encodeURIComponent(origin);
        },
        menuItems() {
            const base = [
                { to: '/', label: 'nav_home', exact: true, badge: 0 },
                { to: '/pages', label: 'nav_pages', exact: false, badge: 0 },
                { to: '/groups', label: 'nav_groups', exact: false, badge: 0 },
            ];
            if (this.authUser) {
                base.push(
                    { to: '/friends', label: 'nav_friends', exact: false, badge: this.counts.pending_friend_requests },
                    { to: '/messages', label: 'nav_messages', exact: false, badge: this.counts.unread_messages },
                    { to: '/notifications', label: 'nav_notifications', exact: true, badge: this.counts.unread_notifications }
                );
            }
            return base;
        },
    },
    methods: {
        isActive(item) {
            if (item.exact) {
                return this.$route.path === item.to;
            }
            return this.$route.path.startsWith(item.to);
        },
    },
};
</script>
