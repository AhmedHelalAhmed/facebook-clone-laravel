<template>
    <div class="flex flex-col h-screen overflow-hidden bg-blue-50/70 dark:bg-slate-900 text-slate-800 dark:text-slate-100 transition-colors duration-150">
        <Nav />

        <div class="flex flex-1 overflow-hidden">
            <Sidebar class="hidden lg:flex shrink-0" />

            <main class="flex-1 overflow-y-auto overflow-x-hidden pb-16 md:pb-6">
                <router-view :key="$route.fullPath" />
            </main>

            <RightContactsPanel v-if="!$route.path.startsWith('/messages')" class="hidden xl:flex shrink-0" />
        </div>

        <!-- Mobile Bottom Navigation Bar -->
        <nav class="md:hidden fixed bottom-0 inset-x-0 h-14 bg-white dark:bg-slate-900 border-t-2 border-blue-500 flex items-center justify-around z-40 px-2">
            <router-link to="/" exact class="p-2 rounded-xl" :class="$route.path === '/' ? 'text-blue-600 bg-blue-50 dark:bg-slate-800' : 'text-slate-500'">
                <svg class="w-6 h-6 fill-current" viewBox="0 0 24 24"><path d="M12 3l9 8h-3v9h-5v-6H11v6H6v-9H3l9-8z"/></svg>
            </router-link>
            <router-link to="/friends" class="p-2 rounded-xl relative" :class="$route.path === '/friends' ? 'text-blue-600 bg-blue-50 dark:bg-slate-800' : 'text-slate-500'">
                <svg class="w-6 h-6 fill-current" viewBox="0 0 24 24"><path d="M16 11c1.66 0 2.99-1.34 2.99-3S17.66 5 16 5s-3 1.34-3 3 1.34 3 3 3zm-8 0c1.66 0 2.99-1.34 2.99-3S9.66 5 8 5 5 6.34 5 8s1.34 3 3 3zm0 2c-2.33 0-7 1.17-7 3.5V19h14v-2.5c0-2.33-4.67-3.5-7-3.5zm8 0c-.29 0-.62.02-.97.05 1.16.84 1.97 1.97 1.97 3.45V19h6v-2.5c0-2.33-4.67-3.5-7-3.5z"/></svg>
                <span v-if="counts.pending_friend_requests > 0" class="absolute top-1 right-1 bg-red-600 text-white text-[10px] font-bold rounded-full px-1.5">{{ counts.pending_friend_requests }}</span>
            </router-link>
            <router-link to="/groups" class="p-2 rounded-xl" :class="$route.path.startsWith('/groups') ? 'text-blue-600 bg-blue-50 dark:bg-slate-800' : 'text-slate-500'">
                <svg class="w-6 h-6 fill-current" viewBox="0 0 24 24"><path d="M12 12.75c1.63 0 3.07.39 4.24.9 1.08.48 1.76 1.56 1.76 2.73V18H6v-1.61c0-1.18.68-2.26 1.76-2.73 1.17-.52 2.61-.91 4.24-.91zM4 13c1.1 0 2-.9 2-2s-.9-2-2-2-2 .9-2 2 .9 2 2 2zm18 0c1.1 0 2-.9 2-2s-.9-2-2-2-2 .9-2 2 .9 2 2 2zm-10-2c1.66 0 3-1.34 3-3s-1.34-3-3-3-3 1.34-3 3 1.34 3 3 3z"/></svg>
            </router-link>
            <router-link to="/messages" class="p-2 rounded-xl relative" :class="$route.path.startsWith('/messages') ? 'text-blue-600 bg-blue-50 dark:bg-slate-800' : 'text-slate-500'">
                <svg class="w-6 h-6 fill-current" viewBox="0 0 24 24"><path d="M20 2H4c-1.1 0-2 .9-2 2v18l4-4h14c1.1 0 2-.9 2-2V4c0-1.1-.9-2-2-2z"/></svg>
                <span v-if="counts.unread_messages > 0" class="absolute top-1 right-1 bg-red-600 text-white text-[10px] font-bold rounded-full px-1.5">{{ counts.unread_messages }}</span>
            </router-link>
            <router-link to="/notifications" class="p-2 rounded-xl relative" :class="$route.path === '/notifications' ? 'text-blue-600 bg-blue-50 dark:bg-slate-800' : 'text-slate-500'">
                <svg class="w-6 h-6 fill-current" viewBox="0 0 24 24"><path d="M12 22c1.1 0 2-.9 2-2h-4c0 1.1.9 2 2 2zm6-6v-5c0-3.07-1.63-5.64-4.5-6.32V4c0-.83-.67-1.5-1.5-1.5s-1.5.67-1.5 1.5v.68C7.64 5.36 6 7.92 6 11v5l-2 2v1h16v-1l-2-2z"/></svg>
                <span v-if="counts.unread_notifications > 0" class="absolute top-1 right-1 bg-red-600 text-white text-[10px] font-bold rounded-full px-1.5">{{ counts.unread_notifications }}</span>
            </router-link>
        </nav>
    </div>
</template>

<script>
import { mapGetters } from 'vuex';
import Nav from './Nav';
import Sidebar from './Sidebar';
import RightContactsPanel from './RightContactsPanel';

export default {
    name: 'App',
    components: {
        Nav,
        Sidebar,
        RightContactsPanel,
    },
    data() {
        return {
            syncTimer: null,
        };
    },
    computed: {
        ...mapGetters(['counts']),
    },
    async mounted() {
        await this.$store.dispatch('fetchMe');
        await this.$store.dispatch('pollRealtime');

        this.syncTimer = setInterval(() => {
            if (!document.hidden) {
                this.$store.dispatch('pollRealtime');
            }
        }, 4500);
    },
    beforeDestroy() {
        if (this.syncTimer) {
            clearInterval(this.syncTimer);
        }
    },
};
</script>
