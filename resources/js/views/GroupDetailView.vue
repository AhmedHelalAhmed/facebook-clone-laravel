<template>
    <div class="flex flex-col items-center px-3 md:px-6 py-5 space-y-5">
        <div v-if="loading" class="sb-card-subtle w-full max-w-3xl p-8 text-center font-extrabold text-blue-600">{{ $t('loading') }}</div>

        <template v-else-if="group">
            <!-- Group Header -->
            <div class="sb-card w-full max-w-3xl overflow-hidden">
                <div class="h-48 md:h-60 bg-gradient-to-r from-blue-800 via-blue-600 to-blue-400 border-b-2 border-blue-500 overflow-hidden">
                    <img v-if="group.cover" :src="group.cover" class="w-full h-full object-cover">
                </div>

                <div class="p-5">
                    <div class="flex flex-col md:flex-row md:items-end justify-between gap-4">
                        <div class="flex items-end gap-4 -mt-14">
                            <img :src="$avatar(group.avatar, group.name)" class="w-24 h-24 md:w-28 md:h-28 rounded-2xl object-cover border-4 border-blue-500 bg-white shadow-lg">
                            <div class="pb-1">
                                <h1 class="text-xl md:text-2xl font-extrabold">{{ group.name }}</h1>
                                <p class="text-xs font-bold text-blue-600 dark:text-blue-400">
                                    {{ group.privacy === 'private' ? '🔒 ' + $t('group_private') : '🌍 ' + $t('group_public') }}
                                    · {{ $t('members_count', { count: group.members_count }) }}
                                </p>
                            </div>
                        </div>

                        <!-- Membership & Owner Actions -->
                        <div class="flex flex-wrap items-center gap-2">
                            <button v-if="!group.membership_status" @click="joinGroup" class="sb-btn-primary">
                                {{ group.privacy === 'private' ? '🔒 ' + $t('request_join_group') : '➕ ' + $t('join_group') }}
                            </button>

                            <button v-else-if="group.membership_status === 'pending'" @click="leaveGroup" class="sb-btn-outline">
                                ⏳ {{ $t('pending_approval') }} ({{ $t('cancel') }})
                            </button>

                            <button v-else-if="group.membership_status === 'approved' && !group.is_owner" @click="leaveGroup" class="sb-btn-outline">
                                🚪 {{ $t('leave_group') }}
                            </button>

                            <router-link v-if="group.can_manage" :to="'/groups/' + group.id + '/manage'" class="sb-btn-primary">
                                📊 {{ $t('manage_group_dashboard') }}
                            </router-link>

                            <button v-if="group.is_owner" @click="deleteGroup" class="sb-btn-danger">
                                🗑️ {{ $t('delete_group') }}
                            </button>

                            <button
                                v-if="!group.is_owner"
                                @click="$store.dispatch('openReportModal', { targetType: 'group', targetId: group.id, targetTitle: group.name })"
                                class="px-3 py-2 rounded-xl text-xs font-extrabold border-2 border-amber-400 text-amber-700 bg-amber-50 hover:bg-amber-100">
                                🚩 {{ $t('report_btn') }}
                            </button>
                        </div>
                    </div>

                    <p v-if="group.description" class="mt-4 pt-3 border-t-2 border-blue-100 dark:border-slate-800 text-sm text-slate-700 dark:text-slate-200 whitespace-pre-line">
                        {{ group.description }}
                    </p>

                    <!-- Tabs -->
                    <div class="mt-4 pt-3 border-t-2 border-blue-100 dark:border-slate-800 flex flex-wrap items-center gap-2">
                        <button
                            @click="activeTab = 'posts'"
                            class="px-4 py-2 rounded-xl text-xs font-extrabold border-2 transition"
                            :class="activeTab === 'posts' ? 'bg-blue-600 text-white border-blue-700' : 'border-blue-200 dark:border-slate-800 text-blue-700 dark:text-blue-300'">
                            {{ $t('posts_tab') }}
                        </button>
                        <button
                            v-if="canViewPosts"
                            @click="activeTab = 'members'"
                            class="px-4 py-2 rounded-xl text-xs font-extrabold border-2 transition"
                            :class="activeTab === 'members' ? 'bg-blue-600 text-white border-blue-700' : 'border-blue-200 dark:border-slate-800 text-blue-700 dark:text-blue-300'">
                            {{ $t('members_tab') }} ({{ members.length }})
                        </button>
                        <button
                            v-if="group.is_admin"
                            @click="activeTab = 'requests'"
                            class="px-4 py-2 rounded-xl text-xs font-extrabold border-2 transition"
                            :class="activeTab === 'requests' ? 'bg-blue-600 text-white border-blue-700' : 'border-blue-200 dark:border-slate-800 text-blue-700 dark:text-blue-300'">
                            {{ $t('requests_tab') }} ({{ pendingRequests.length }})
                        </button>
                    </div>
                </div>
            </div>

            <!-- Locked Private Group Banner -->
            <div v-if="!canViewPosts" class="sb-card-subtle w-full max-w-2xl p-8 text-center">
                <p class="text-base font-extrabold text-blue-700 dark:text-blue-300">🔒 {{ $t('private_group_locked') }}</p>
            </div>

            <!-- Posts Tab -->
            <template v-else-if="activeTab === 'posts'">
                <NewPost
                    v-if="group.membership_status === 'approved'"
                    :group-id="group.id"
                    :group-name="group.name"
                    @post-created="onGroupPostCreated" />

                <Post
                    v-for="p in posts"
                    :key="p.id"
                    :post="p"
                    @post-deleted="(id) => (posts = posts.filter((x) => x.id !== id))" />

                <div v-if="posts.length === 0" class="sb-card-subtle w-full max-w-2xl p-8 text-center text-sm font-bold text-slate-500">
                    {{ $t('no_results') }}
                </div>
            </template>

            <!-- Members Management Tab -->
            <div v-else-if="activeTab === 'members'" class="sb-card-subtle w-full max-w-3xl p-5 space-y-3">
                <div
                    v-for="m in members"
                    :key="m.id"
                    class="p-3 rounded-xl border-2 border-blue-200 dark:border-slate-800 flex flex-wrap items-center justify-between gap-3">
                    <router-link :to="'/users/' + (m.user ? m.user.id : '')" class="flex items-center gap-3">
                        <img :src="$avatar(m.user && m.user.avatar, m.user && m.user.name)" class="w-11 h-11 rounded-full object-cover border-2 border-blue-500">
                        <div>
                            <p class="text-sm font-extrabold">{{ m.user ? m.user.name : '' }}</p>
                            <span class="text-[11px] font-bold px-2 py-0.5 rounded-full bg-blue-100 dark:bg-slate-800 text-blue-700 dark:text-blue-300 uppercase">
                                {{ m.role }}
                            </span>
                        </div>
                    </router-link>

                    <div v-if="group.is_admin && m.user && m.user.id !== group.owner_id" class="flex items-center gap-2">
                        <button
                            v-if="group.is_owner"
                            @click="changeRole(m.user.id, m.role === 'admin' ? 'member' : 'admin')"
                            class="sb-btn-outline text-xs py-1 px-2.5">
                            {{ m.role === 'admin' ? $t('remove_admin') : $t('make_admin') }}
                        </button>
                        <button @click="kickMember(m.user.id)" class="sb-btn-danger text-xs py-1 px-2.5">
                            {{ $t('remove_member') }}
                        </button>
                    </div>
                </div>
            </div>

            <!-- Admin Join Requests Tab -->
            <div v-else-if="activeTab === 'requests'" class="sb-card-subtle w-full max-w-3xl p-5 space-y-3">
                <p v-if="pendingRequests.length === 0" class="text-sm text-slate-500 text-center py-4">{{ $t('no_requests') }}</p>
                <div
                    v-for="r in pendingRequests"
                    :key="r.id"
                    class="p-3.5 rounded-xl border-2 border-blue-300 dark:border-blue-700 flex items-center justify-between gap-3">
                    <router-link :to="'/users/' + (r.user ? r.user.id : '')" class="flex items-center gap-3">
                        <img :src="$avatar(r.user && r.user.avatar, r.user && r.user.name)" class="w-11 h-11 rounded-full object-cover border-2 border-blue-500">
                        <span class="text-sm font-extrabold">{{ r.user ? r.user.name : '' }}</span>
                    </router-link>
                    <div class="flex items-center gap-2">
                        <button @click="handleJoinRequest(r.user ? r.user.id : r.id, 'approve')" class="sb-btn-primary text-xs py-1.5 px-3">{{ $t('approve') }}</button>
                        <button @click="handleJoinRequest(r.user ? r.user.id : r.id, 'reject')" class="sb-btn-outline text-xs py-1.5 px-3">{{ $t('reject') }}</button>
                    </div>
                </div>
            </div>
        </template>
    </div>
</template>

<script>
import NewPost from '../components/NewPost';
import Post from '../components/Post';

export default {
    name: 'GroupDetailView',
    components: { NewPost, Post },
    data() {
        return {
            group: null,
            canViewPosts: false,
            posts: [],
            members: [],
            pendingRequests: [],
            activeTab: 'posts',
            loading: true,
        };
    },
    mounted() {
        this.loadGroup();
    },
    methods: {
        async loadGroup() {
            this.loading = true;
            try {
                const { data } = await axios.get(`/api/groups/${this.$route.params.id}`);
                this.group = data.group;
                this.canViewPosts = data.can_view_posts;
                this.posts = data.posts || [];
                this.members = data.members || [];
                this.pendingRequests = data.pending_requests || [];
            } catch (e) {
            } finally {
                this.loading = false;
            }
        },
        async joinGroup() {
            await axios.post(`/api/groups/${this.group.id}/join`);
            await this.loadGroup();
            this.$store.dispatch('fetchMe');
        },
        async leaveGroup() {
            await axios.post(`/api/groups/${this.group.id}/leave`);
            await this.loadGroup();
            this.$store.dispatch('fetchMe');
        },
        async deleteGroup() {
            await axios.delete(`/api/groups/${this.group.id}`);
            await this.$store.dispatch('fetchMe');
            this.$router.push('/groups');
        },
        async handleJoinRequest(memberUserId, action) {
            await axios.post(`/api/groups/${this.group.id}/requests/${memberUserId}`, { action });
            await this.loadGroup();
        },
        async changeRole(userId, role) {
            await axios.post(`/api/groups/${this.group.id}/members/${userId}`, {
                action: role === 'admin' ? 'make_admin' : 'make_member',
            });
            await this.loadGroup();
        },
        async kickMember(userId) {
            await axios.post(`/api/groups/${this.group.id}/members/${userId}`, {
                action: 'remove',
            });
            await this.loadGroup();
        },
        onGroupPostCreated(p) {
            if (p.moderation_status === 'pending') {
                this.$store.dispatch('showToast', '⏳ Post submitted for Group Admin approval.');
            } else {
                this.posts.unshift(p);
            }
        },
    },
};
</script>
