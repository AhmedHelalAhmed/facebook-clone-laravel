<template>
    <div class="max-w-4xl mx-auto px-3 md:px-6 py-6 space-y-6">
        <!-- Incoming Friend Requests -->
        <section class="sb-card p-5">
            <h2 class="text-lg font-extrabold text-blue-700 dark:text-blue-300 mb-4">
                {{ $t('incoming_requests') }} ({{ incoming.length }})
            </h2>

            <p v-if="incoming.length === 0" class="text-sm text-slate-500">{{ $t('no_requests') }}</p>

            <div v-else class="grid grid-cols-1 sm:grid-cols-2 gap-3">
                <div
                    v-for="req in incoming"
                    :key="req.id"
                    class="p-3.5 rounded-xl border-2 border-blue-300 dark:border-blue-700 flex items-center justify-between gap-3">
                    <router-link :to="'/users/' + (req.user ? req.user.id : '')" class="flex items-center gap-3 min-w-0">
                        <img :src="$avatar(req.user && req.user.avatar, req.user && req.user.name)" class="w-12 h-12 rounded-full object-cover border-2 border-blue-500">
                        <div class="min-w-0">
                            <p class="text-sm font-extrabold truncate">{{ req.user ? req.user.name : '' }}</p>
                            <p class="text-xs text-slate-400">{{ $timeAgo(req.created_at) }}</p>
                        </div>
                    </router-link>
                    <div class="flex items-center gap-1.5 shrink-0">
                        <button @click="respond(req.id, 'accept')" class="sb-btn-primary text-xs py-1.5 px-3">{{ $t('accept_request') }}</button>
                        <button @click="respond(req.id, 'reject')" class="sb-btn-outline text-xs py-1.5 px-3">{{ $t('reject_request') }}</button>
                    </div>
                </div>
            </div>
        </section>

        <!-- Sent Requests -->
        <section v-if="outgoing.length > 0" class="sb-card-subtle p-5">
            <h2 class="text-base font-extrabold text-blue-700 dark:text-blue-300 mb-3">
                {{ $t('outgoing_requests') }} ({{ outgoing.length }})
            </h2>
            <div class="grid grid-cols-1 sm:grid-cols-2 gap-3">
                <div
                    v-for="req in outgoing"
                    :key="req.id"
                    class="p-3 rounded-xl border-2 border-blue-200 dark:border-slate-800 flex items-center justify-between gap-3">
                    <router-link :to="'/users/' + (req.user ? req.user.id : '')" class="flex items-center gap-2.5 min-w-0">
                        <img :src="$avatar(req.user && req.user.avatar, req.user && req.user.name)" class="w-10 h-10 rounded-full object-cover border border-blue-400">
                        <span class="text-sm font-bold truncate">{{ req.user ? req.user.name : '' }}</span>
                    </router-link>
                    <button @click="cancelOutgoing(req.id)" class="sb-btn-outline text-xs py-1.5 px-3">{{ $t('cancel_request') }}</button>
                </div>
            </div>
        </section>

        <!-- My Friends -->
        <section class="sb-card-subtle p-5">
            <h2 class="text-lg font-extrabold text-blue-700 dark:text-blue-300 mb-4">
                {{ $t('my_friends') }} ({{ friends.length }})
            </h2>

            <p v-if="friends.length === 0" class="text-sm text-slate-500">{{ $t('no_friends_yet') }}</p>

            <div v-else class="grid grid-cols-1 sm:grid-cols-2 gap-3">
                <div
                    v-for="f in friends"
                    :key="f.id"
                    class="p-3.5 rounded-xl border-2 border-blue-200 dark:border-slate-800 hover:border-blue-500 flex items-center justify-between gap-3 transition">
                    <router-link :to="'/users/' + f.id" class="flex items-center gap-3 min-w-0">
                        <div class="relative shrink-0">
                            <img :src="$avatar(f.avatar, f.name)" class="w-12 h-12 rounded-full object-cover border-2 border-blue-500">
                            <span
                                class="absolute bottom-0 right-0 w-3 h-3 rounded-full border-2 border-white"
                                :class="f.is_online ? 'bg-green-500' : 'bg-slate-400'"></span>
                        </div>
                        <div class="min-w-0">
                            <p class="text-sm font-extrabold truncate">{{ f.name }}</p>
                            <p class="text-xs font-semibold" :class="f.is_online ? 'text-green-600' : 'text-slate-400'">
                                {{ f.is_online ? $t('online') : $t('offline') }}
                            </p>
                        </div>
                    </router-link>
                    <div class="flex items-center gap-1.5 shrink-0">
                        <router-link :to="'/messages/' + f.id" class="sb-btn-primary text-xs py-1.5 px-3">💬</router-link>
                        <button @click="unfriend(f.id)" class="sb-btn-danger text-xs py-1.5 px-2.5">{{ $t('unfriend') }}</button>
                    </div>
                </div>
            </div>
        </section>

        <!-- People You May Know -->
        <section v-if="suggestions.length > 0" class="sb-card-subtle p-5">
            <h2 class="text-lg font-extrabold text-blue-700 dark:text-blue-300 mb-4">
                {{ $t('people_you_may_know') }}
            </h2>
            <div class="grid grid-cols-1 sm:grid-cols-2 md:grid-cols-3 gap-3">
                <div
                    v-for="u in suggestions"
                    :key="u.id"
                    class="p-4 rounded-2xl border-2 border-blue-200 dark:border-slate-800 flex flex-col items-center text-center gap-2.5">
                    <router-link :to="'/users/' + u.id">
                        <img :src="$avatar(u.avatar, u.name)" class="w-16 h-16 rounded-full object-cover border-2 border-blue-500 mx-auto">
                    </router-link>
                    <router-link :to="'/users/' + u.id" class="text-sm font-extrabold hover:text-blue-600 truncate max-w-full">
                        {{ u.name }}
                    </router-link>
                    <button @click="sendRequest(u.id)" class="sb-btn-primary text-xs w-full">
                        ➕ {{ $t('add_friend') }}
                    </button>
                </div>
            </div>
        </section>
    </div>
</template>

<script>
export default {
    name: 'FriendsView',
    data() {
        return {
            friends: [],
            incoming: [],
            outgoing: [],
            suggestions: [],
        };
    },
    mounted() {
        this.loadData();
    },
    methods: {
        async loadData() {
            const { data } = await axios.get('/api/friends');
            this.friends = data.friends || [];
            this.incoming = data.incoming_requests || [];
            this.outgoing = data.outgoing_requests || [];
            this.suggestions = data.suggestions || [];
        },
        async sendRequest(userId) {
            await axios.post('/api/friends/requests', { user_id: userId });
            await this.loadData();
        },
        async respond(requestId, action) {
            await axios.post(`/api/friends/requests/${requestId}/respond`, { action });
            await this.loadData();
            this.$store.dispatch('fetchMe');
        },
        async cancelOutgoing(requestId) {
            await axios.delete(`/api/friends/requests/${requestId}`);
            await this.loadData();
        },
        async unfriend(userId) {
            await axios.delete(`/api/friends/${userId}`);
            await this.loadData();
            this.$store.dispatch('fetchMe');
        },
    },
};
</script>
