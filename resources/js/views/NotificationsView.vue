<template>
    <div class="max-w-2xl mx-auto px-3 md:px-6 py-6 space-y-4">
        <div class="sb-card p-5 flex items-center justify-between gap-3">
            <h1 class="text-xl font-extrabold text-blue-700 dark:text-blue-300">{{ $t('notifications_title') }}</h1>
            <button v-if="notifications.length > 0" @click="markAllRead" class="sb-btn-outline text-xs py-1.5 px-3">
                ✓ {{ $t('mark_all_read') }}
            </button>
        </div>

        <div v-if="loading" class="sb-card-subtle p-8 text-center font-extrabold text-blue-600">{{ $t('loading') }}</div>

        <div v-else-if="notifications.length === 0" class="sb-card-subtle p-8 text-center text-sm font-bold text-slate-500">
            {{ $t('no_notifications') }}
        </div>

        <div v-else class="space-y-2.5">
            <button
                v-for="n in notifications"
                :key="n.id"
                @click="openNotification(n)"
                class="w-full text-start p-4 rounded-2xl border-2 flex items-center justify-between gap-3 transition"
                :class="n.is_read
                    ? 'bg-white dark:bg-slate-900 border-blue-200 dark:border-slate-800 hover:border-blue-400'
                    : 'bg-blue-50 dark:bg-slate-800 border-blue-500 shadow-sm'">
                <div class="flex items-center gap-3 min-w-0">
                    <img
                        :src="$avatar(n.actor && n.actor.avatar, n.actor && n.actor.name)"
                        class="w-11 h-11 rounded-full object-cover border-2 border-blue-500 shrink-0">
                    <div class="min-w-0">
                        <p class="text-sm text-slate-800 dark:text-slate-100">
                            <span class="font-extrabold">{{ n.actor ? n.actor.name : 'SETIFBOOK' }}</span>
                            {{ ' ' + notificationText(n.type) }}
                        </p>
                        <p class="text-xs font-semibold text-blue-600 dark:text-blue-400 mt-0.5">{{ $timeAgo(n.created_at) }}</p>
                    </div>
                </div>
                <span v-if="!n.is_read" class="w-3 h-3 rounded-full bg-blue-600 shrink-0"></span>
            </button>
        </div>
    </div>
</template>

<script>
export default {
    name: 'NotificationsView',
    data() {
        return {
            notifications: [],
            loading: true,
        };
    },
    mounted() {
        this.loadNotifications();
    },
    methods: {
        async loadNotifications() {
            this.loading = true;
            try {
                const { data } = await axios.get('/api/notifications');
                this.notifications = data.notifications || [];
            } catch (e) {
            } finally {
                this.loading = false;
            }
        },
        notificationText(type) {
            const key = 'notif_' + type;
            return this.$t(key);
        },
        async markAllRead() {
            await axios.post('/api/notifications/read-all');
            this.notifications.forEach((n) => (n.is_read = true));
            this.$store.dispatch('fetchMe');
        },
        async openNotification(n) {
            if (!n.is_read) {
                try {
                    await axios.post(`/api/notifications/${n.id}/read`);
                    n.is_read = true;
                    this.$store.dispatch('fetchMe');
                } catch (e) {}
            }

            const data = n.data || {};
            if (n.type === 'friend_request') {
                this.$router.push('/friends');
            } else if (n.type === 'friend_accepted') {
                this.$router.push('/users/' + (data.user_id || (n.actor && n.actor.id)));
            } else if (n.type === 'new_message') {
                this.$router.push('/messages/' + (data.sender_id || (n.actor && n.actor.id)));
            } else if (data.group_id) {
                this.$router.push('/groups/' + data.group_id);
            } else if (data.page_id && !data.post_id) {
                this.$router.push('/pages/' + data.page_id);
            } else if (data.post_id) {
                this.$router.push('/posts/' + data.post_id);
            }
        },
    },
};
</script>
