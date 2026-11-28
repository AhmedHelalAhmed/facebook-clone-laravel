<template>
    <aside class="w-72 bg-white dark:bg-slate-900 p-4 border-e-2 border-blue-400 dark:border-blue-800 flex-col justify-between overflow-y-auto">
        <div class="space-y-4">
            <!-- User Summary Card -->
            <router-link
                v-if="authUser"
                :to="'/users/' + authUser.id"
                class="flex items-center gap-3 p-3.5 rounded-2xl bg-gradient-to-br from-blue-50 to-white dark:from-slate-800 dark:to-slate-900 border-2 border-blue-400 dark:border-blue-600 hover:border-blue-600 transition shadow-sm">
                <div class="relative shrink-0">
                    <img :src="$avatar(authUser.avatar, authUser.name)"
                         alt="avatar"
                         class="w-12 h-12 rounded-full object-cover border-2 border-blue-600">
                    <span class="absolute bottom-0 right-0 w-3.5 h-3.5 rounded-full bg-green-500 border-2 border-white dark:border-slate-900"></span>
                </div>
                <div class="min-w-0">
                    <p class="text-sm font-extrabold text-slate-900 dark:text-white truncate">{{ authUser.name }}</p>
                    <p class="text-xs font-bold text-blue-600 dark:text-blue-400">{{ $t('nav_profile') }}</p>
                </div>
            </router-link>

            <!-- Governance & Personal Dashboards (Scoped by RBAC!) -->
            <div class="space-y-1.5">
                <router-link
                    v-if="isSuperAdmin"
                    to="/admin/dashboard"
                    class="flex items-center justify-between px-3.5 py-2.5 rounded-xl font-extrabold text-xs bg-indigo-600 text-white border-2 border-indigo-800 hover:bg-indigo-700 shadow-sm transition">
                    <span>👑 {{ $t('nav_super_admin') }}</span>
                    <span v-if="counts.open_reports > 0" class="px-2 py-0.5 rounded-full bg-red-600 text-white text-[10px]">{{ counts.open_reports }}</span>
                </router-link>

                <router-link
                    v-if="isPlatformModerator"
                    to="/moderator/dashboard"
                    class="flex items-center justify-between px-3.5 py-2.5 rounded-xl font-extrabold text-xs bg-amber-500 text-white border-2 border-amber-700 hover:bg-amber-600 shadow-sm transition">
                    <span>🛡️ {{ $t('nav_moderator') }}</span>
                    <span v-if="counts.open_reports > 0" class="px-2 py-0.5 rounded-full bg-red-600 text-white text-[10px]">{{ counts.open_reports }}</span>
                </router-link>

                <router-link
                    to="/dashboard"
                    class="flex items-center justify-between px-3.5 py-2.5 rounded-xl font-extrabold text-xs bg-blue-50 dark:bg-slate-800 text-blue-800 dark:text-blue-200 border-2 border-blue-400 dark:border-blue-700 hover:border-blue-600 transition">
                    <span>⚙️ {{ $t('nav_my_dashboard') }}</span>
                    <span>→</span>
                </router-link>
            </div>

            <!-- Primary Social Menu -->
            <nav class="space-y-2 pt-2 border-t-2 border-blue-100 dark:border-slate-800">
                <router-link
                    v-for="item in menuItems"
                    :key="item.to"
                    :to="item.to"
                    :exact="item.exact"
                    class="flex items-center justify-between px-3.5 py-2.5 rounded-xl font-bold text-sm border-2 transition"
                    :class="isActive(item) ? 'bg-blue-600 text-white border-blue-700 shadow-sm' : 'bg-white dark:bg-slate-800/70 text-slate-700 dark:text-slate-200 border-blue-200 dark:border-blue-800 hover:border-blue-500'">
                    <span class="truncate">{{ $t(item.label) }}</span>
                    <span v-if="item.badge > 0" class="px-2 py-0.5 text-xs font-extrabold rounded-full bg-red-600 text-white">
                        {{ item.badge }}
                    </span>
                </router-link>
            </nav>

            <!-- Managed Pages Shortcuts (with Page Admin Dashboard button) -->
            <div v-if="ownedPages && ownedPages.length > 0" class="pt-3 border-t-2 border-blue-100 dark:border-slate-800 space-y-2">
                <h3 class="px-1 text-xs font-extrabold uppercase tracking-wider text-blue-700 dark:text-blue-400">
                    {{ $t('my_pages') }}
                </h3>
                <div
                    v-for="p in ownedPages"
                    :key="'p-' + p.id"
                    class="flex items-center justify-between gap-2 px-3 py-2 rounded-xl border-2 border-blue-200 dark:border-slate-800 hover:border-blue-500 text-xs font-bold transition">
                    <router-link :to="'/pages/' + p.id" class="flex items-center gap-2 min-w-0 flex-1">
                        <img :src="$avatar(p.avatar, p.name)" class="w-7 h-7 rounded-lg object-cover border border-blue-400 shrink-0">
                        <span class="truncate">{{ p.name }}</span>
                    </router-link>
                    <router-link
                        v-if="p.can_manage !== false"
                        :to="'/pages/' + p.id + '/manage'"
                        :title="$t('manage_page_dashboard')"
                        class="px-2 py-1 rounded-lg bg-blue-100 dark:bg-slate-800 text-blue-700 dark:text-blue-300 hover:bg-blue-600 hover:text-white shrink-0">
                        ⚙️
                    </router-link>
                </div>
            </div>

            <!-- Joined & Managed Groups Shortcuts -->
            <div v-if="joinedGroups && joinedGroups.length > 0" class="pt-3 border-t-2 border-blue-100 dark:border-slate-800 space-y-2">
                <h3 class="px-1 text-xs font-extrabold uppercase tracking-wider text-blue-700 dark:text-blue-400">
                    {{ $t('groups_title') }}
                </h3>
                <div
                    v-for="g in joinedGroups"
                    :key="'g-' + g.id"
                    class="flex items-center justify-between gap-2 px-3 py-2 rounded-xl border-2 border-blue-200 dark:border-slate-800 hover:border-blue-500 text-xs font-bold transition">
                    <router-link :to="'/groups/' + g.id" class="flex items-center gap-2 min-w-0 flex-1">
                        <img :src="$avatar(g.avatar, g.name)" class="w-7 h-7 rounded-lg object-cover border border-blue-400 shrink-0">
                        <span class="truncate">{{ g.name }}</span>
                    </router-link>
                    <router-link
                        v-if="g.can_manage"
                        :to="'/groups/' + g.id + '/manage'"
                        :title="$t('manage_group_dashboard')"
                        class="px-2 py-1 rounded-lg bg-blue-100 dark:bg-slate-800 text-blue-700 dark:text-blue-300 hover:bg-blue-600 hover:text-white shrink-0">
                        ⚙️
                    </router-link>
                </div>
            </div>
        </div>

        <div class="pt-4 mt-4 border-t-2 border-blue-100 dark:border-slate-800 text-[11px] font-bold text-blue-800/70 dark:text-slate-400">
            SETIFBOOK &copy; 2026
        </div>
    </aside>
</template>

<script>
import { mapGetters } from 'vuex';

export default {
    name: 'Sidebar',
    computed: {
        ...mapGetters(['authUser', 'isSuperAdmin', 'isPlatformModerator', 'counts', 'ownedPages', 'joinedGroups']),
        menuItems() {
            return [
                { to: '/', label: 'nav_home', exact: true, badge: 0 },
                { to: '/friends', label: 'nav_friends', exact: false, badge: this.counts.pending_friend_requests },
                { to: '/messages', label: 'nav_messages', exact: false, badge: this.counts.unread_messages },
                { to: '/pages', label: 'nav_pages', exact: false, badge: 0 },
                { to: '/groups', label: 'nav_groups', exact: false, badge: 0 },
                { to: '/notifications', label: 'nav_notifications', exact: true, badge: this.counts.unread_notifications },
            ];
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
