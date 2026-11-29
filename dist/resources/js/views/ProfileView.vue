<template>
    <div class="flex flex-col items-center px-3 md:px-6 py-5 space-y-5">
        <div v-if="loading" class="sb-card-subtle w-full max-w-3xl p-8 text-center font-extrabold text-blue-600">
            {{ $t('loading') }}
        </div>

        <template v-else-if="profileUser">
            <!-- Profile Header Card -->
            <div class="sb-card w-full max-w-3xl overflow-hidden">
                <!-- Cover Photo -->
                <div class="relative h-52 md:h-64 bg-gradient-to-r from-blue-700 via-blue-600 to-blue-400 border-b-2 border-blue-500 overflow-hidden">
                    <img v-if="profileUser.cover" :src="profileUser.cover" alt="cover" class="w-full h-full object-cover">
                </div>

                <!-- Avatar + Info + Actions -->
                <div class="px-5 pb-5 pt-3">
                    <div class="flex flex-col md:flex-row md:items-end justify-between gap-4">
                        <div class="flex items-end gap-4 -mt-14 md:-mt-16">
                            <div class="relative shrink-0">
                                <img
                                    :src="$avatar(profileUser.avatar, profileUser.name)"
                                    alt="avatar"
                                    class="w-28 h-28 md:w-32 md:h-32 rounded-full object-cover border-4 border-blue-500 bg-white dark:bg-slate-900 shadow-lg">
                                <span
                                    class="absolute bottom-2 right-2 w-4 h-4 rounded-full border-2 border-white dark:border-slate-900"
                                    :class="profileUser.is_online ? 'bg-green-500' : 'bg-slate-400'"></span>
                            </div>

                            <div class="pb-1">
                                <h1 class="text-xl md:text-2xl font-extrabold text-slate-900 dark:text-white">
                                    {{ profileUser.name }}
                                </h1>
                                <p class="text-xs font-bold text-blue-600 dark:text-blue-400">
                                    {{ friendsCount }} {{ $t('friends_tab') }} ·
                                    <span>{{ profileUser.is_online ? $t('online') : $t('offline') }}</span>
                                </p>
                            </div>
                        </div>

                        <!-- Relationship / Edit / Dashboard / Block / Report Buttons -->
                        <div class="flex flex-wrap items-center gap-2">
                            <template v-if="friendship.status === 'self'">
                                <button @click="openEditModal" class="sb-btn-primary">
                                    ✏️ {{ $t('edit_profile') }}
                                </button>
                                <router-link to="/dashboard" class="sb-btn-outline">
                                    ⚙️ {{ $t('nav_my_dashboard') }}
                                </router-link>
                            </template>

                            <template v-else>
                                <button v-if="friendship.status === 'none'" @click="sendFriendRequest" class="sb-btn-primary">
                                    ➕ {{ $t('add_friend') }}
                                </button>

                                <button v-else-if="friendship.status === 'outgoing_pending'" @click="cancelFriendRequest" class="sb-btn-outline">
                                    ⏳ {{ $t('cancel_request') }}
                                </button>

                                <template v-else-if="friendship.status === 'incoming_pending'">
                                    <button @click="respondRequest('accept')" class="sb-btn-primary">{{ $t('accept_request') }}</button>
                                    <button @click="respondRequest('reject')" class="sb-btn-outline">{{ $t('reject_request') }}</button>
                                </template>

                                <button v-else-if="friendship.status === 'friends'" @click="unfriendUser" class="sb-btn-outline">
                                    ✓ {{ $t('friends_status') }} ({{ $t('unfriend') }})
                                </button>

                                <router-link :to="'/messages/' + profileUser.id" class="sb-btn-outline">
                                    💬 {{ $t('message_btn') }}
                                </router-link>

                                <button @click="blockThisUser" class="sb-btn-danger text-xs">
                                    🚫 {{ $t('block_user') }}
                                </button>

                                <button @click="reportThisUser" class="px-3 py-2 rounded-xl text-xs font-extrabold border-2 border-amber-400 text-amber-700 bg-amber-50 hover:bg-amber-100">
                                    🚩 {{ $t('report_btn') }}
                                </button>
                            </template>
                        </div>
                    </div>

                    <!-- Bio & Basic Info -->
                    <div v-if="profileUser.bio || profileUser.location || profileUser.website" class="mt-4 pt-3 border-t-2 border-blue-100 dark:border-slate-800 space-y-1.5 text-sm">
                        <p v-if="profileUser.bio" class="text-slate-700 dark:text-slate-200 whitespace-pre-line">{{ profileUser.bio }}</p>
                        <div class="flex flex-wrap items-center gap-4 text-xs font-bold text-slate-500 dark:text-slate-400">
                            <span v-if="profileUser.location">📍 {{ profileUser.location }}</span>
                            <a v-if="profileUser.website" :href="normalizedWebsite(profileUser.website)" target="_blank" rel="noopener" class="text-blue-600 hover:underline">
                                🔗 {{ profileUser.website }}
                            </a>
                        </div>
                    </div>

                    <!-- Tabs -->
                    <div class="mt-4 pt-3 border-t-2 border-blue-100 dark:border-slate-800 flex items-center gap-2">
                        <button
                            @click="activeTab = 'posts'"
                            class="px-4 py-2 rounded-xl text-xs font-extrabold border-2 transition"
                            :class="activeTab === 'posts' ? 'bg-blue-600 text-white border-blue-700' : 'border-blue-200 dark:border-slate-800 text-blue-700 dark:text-blue-300'">
                            {{ $t('posts_tab') }} ({{ posts.length }})
                        </button>
                        <button
                            @click="activeTab = 'friends'"
                            class="px-4 py-2 rounded-xl text-xs font-extrabold border-2 transition"
                            :class="activeTab === 'friends' ? 'bg-blue-600 text-white border-blue-700' : 'border-blue-200 dark:border-slate-800 text-blue-700 dark:text-blue-300'">
                            {{ $t('friends_tab') }} ({{ friendsCount }})
                        </button>
                    </div>
                </div>
            </div>

            <!-- Posts Tab -->
            <template v-if="activeTab === 'posts'">
                <NewPost v-if="friendship.status === 'self'" @post-created="(p) => posts.unshift(p)" />

                <Post
                    v-for="p in posts"
                    :key="p.id"
                    :post="p"
                    @post-deleted="(id) => (posts = posts.filter((x) => x.id !== id))"
                    @post-shared="(np) => posts.unshift(np)" />

                <div v-if="posts.length === 0" class="sb-card-subtle w-full max-w-2xl p-8 text-center text-sm font-bold text-slate-500">
                    {{ $t('no_results') }}
                </div>
            </template>

            <!-- Friends Tab -->
            <div v-else class="sb-card-subtle w-full max-w-3xl p-5">
                <div v-if="friends.length === 0" class="text-center py-6 text-sm font-bold text-slate-500">
                    {{ $t('no_friends_yet') }}
                </div>
                <div v-else class="grid grid-cols-1 sm:grid-cols-2 md:grid-cols-3 gap-3">
                    <router-link
                        v-for="f in friends"
                        :key="f.id"
                        :to="'/users/' + f.id"
                        class="flex items-center gap-3 p-3 rounded-xl border-2 border-blue-200 dark:border-slate-800 hover:border-blue-500 transition">
                        <img :src="$avatar(f.avatar, f.name)" class="w-12 h-12 rounded-full object-cover border-2 border-blue-400">
                        <div class="min-w-0">
                            <p class="text-sm font-extrabold text-slate-900 dark:text-white truncate">{{ f.name }}</p>
                            <p class="text-xs font-semibold" :class="f.is_online ? 'text-green-600' : 'text-slate-400'">
                                {{ f.is_online ? $t('online') : $t('offline') }}
                            </p>
                        </div>
                    </router-link>
                </div>
            </div>

            <!-- Edit Profile Modal -->
            <div v-if="showEditModal" class="fixed inset-0 bg-slate-900/60 z-50 flex items-center justify-center p-4 overflow-y-auto">
                <div class="sb-card w-full max-w-lg overflow-hidden my-8">
                    <div class="bg-blue-600 px-5 py-3.5 flex items-center justify-between text-white">
                        <h3 class="font-extrabold text-base">{{ $t('edit_profile') }}</h3>
                        <button @click="showEditModal = false" class="text-xl font-bold">&times;</button>
                    </div>

                    <form @submit.prevent="saveProfile" class="p-5 space-y-4">
                        <div class="flex flex-wrap items-center gap-3">
                            <label class="sb-btn-outline text-xs cursor-pointer">
                                📷 {{ $t('change_avatar') }}
                                <input type="file" accept="image/*" class="hidden" @change="onPickAvatar">
                            </label>
                            <label class="sb-btn-outline text-xs cursor-pointer">
                                🖼️ {{ $t('change_cover') }}
                                <input type="file" accept="image/*" class="hidden" @change="onPickCover">
                            </label>
                        </div>

                        <div v-if="editForm.avatar || editForm.cover" class="flex items-center gap-4">
                            <img v-if="editForm.avatar" :src="editForm.avatar" class="w-16 h-16 rounded-full object-cover border-2 border-blue-500">
                            <img v-if="editForm.cover" :src="editForm.cover" class="h-16 w-32 rounded-xl object-cover border-2 border-blue-500">
                        </div>

                        <div>
                            <label class="block text-xs font-extrabold mb-1">{{ $t('full_name') }}</label>
                            <input v-model="editForm.name" type="text" required class="sb-input">
                        </div>

                        <div>
                            <label class="block text-xs font-extrabold mb-1">{{ $t('bio') }}</label>
                            <textarea v-model="editForm.bio" rows="3" class="sb-input resize-none"></textarea>
                        </div>

                        <div class="grid grid-cols-1 sm:grid-cols-2 gap-3">
                            <div>
                                <label class="block text-xs font-extrabold mb-1">{{ $t('location') }}</label>
                                <input v-model="editForm.location" type="text" class="sb-input">
                            </div>
                            <div>
                                <label class="block text-xs font-extrabold mb-1">{{ $t('website') }}</label>
                                <input v-model="editForm.website" type="text" placeholder="https://..." class="sb-input">
                            </div>
                        </div>

                        <div class="flex items-center justify-end gap-2 pt-3 border-t-2 border-blue-100 dark:border-slate-800">
                            <button type="button" @click="showEditModal = false" class="sb-btn-outline">{{ $t('cancel') }}</button>
                            <button type="submit" :disabled="savingProfile" class="sb-btn-primary">{{ $t('save_changes') }}</button>
                        </div>
                    </form>
                </div>
            </div>
        </template>
    </div>
</template>

<script>
import NewPost from '../components/NewPost';
import Post from '../components/Post';
import { compressImageToDataUrl } from '../utils/media';

export default {
    name: 'ProfileView',
    components: { NewPost, Post },
    data() {
        return {
            profileUser: null,
            friendship: { status: 'none', request_id: null },
            friendsCount: 0,
            friends: [],
            posts: [],
            activeTab: 'posts',
            loading: true,
            showEditModal: false,
            savingProfile: false,
            editForm: {
                name: '',
                bio: '',
                location: '',
                website: '',
                avatar: null,
                cover: null,
            },
        };
    },
    mounted() {
        this.loadProfile();
    },
    methods: {
        normalizedWebsite(url) {
            if (!url) return '#';
            return url.startsWith('http://') || url.startsWith('https://') ? url : 'https://' + url;
        },
        async loadProfile() {
            this.loading = true;
            try {
                const { data } = await axios.get(`/api/users/${this.$route.params.userId}/profile`);
                this.profileUser = data.user;
                this.friendship = data.friendship;
                this.friendsCount = data.friends_count;
                this.friends = data.friends || [];
                this.posts = data.posts || [];
            } catch (e) {
            } finally {
                this.loading = false;
            }
        },
        openEditModal() {
            this.editForm = {
                name: this.profileUser.name || '',
                bio: this.profileUser.bio || '',
                location: this.profileUser.location || '',
                website: this.profileUser.website || '',
                avatar: null,
                cover: null,
            };
            this.showEditModal = true;
        },
        async onPickAvatar(e) {
            const file = e.target.files && e.target.files[0];
            if (!file) return;
            this.editForm.avatar = await compressImageToDataUrl(file, 500, 0.85);
        },
        async onPickCover(e) {
            const file = e.target.files && e.target.files[0];
            if (!file) return;
            this.editForm.cover = await compressImageToDataUrl(file, 1400, 0.82);
        },
        async saveProfile() {
            this.savingProfile = true;
            try {
                const payload = {
                    name: this.editForm.name,
                    bio: this.editForm.bio,
                    location: this.editForm.location,
                    website: this.editForm.website,
                };
                if (this.editForm.avatar) payload.avatar = this.editForm.avatar;
                if (this.editForm.cover) payload.cover = this.editForm.cover;

                const { data } = await axios.put('/api/me', payload);
                this.profileUser = data.user;
                this.$store.commit('UPDATE_USER', data.user);
                this.showEditModal = false;
            } catch (e) {
            } finally {
                this.savingProfile = false;
            }
        },
        async sendFriendRequest() {
            const { data } = await axios.post('/api/friends/requests', { user_id: this.profileUser.id });
            this.friendship = { status: data.status, request_id: data.request_id || null };
            this.$store.dispatch('fetchMe');
        },
        async cancelFriendRequest() {
            if (!this.friendship.request_id) return;
            await axios.delete(`/api/friends/requests/${this.friendship.request_id}`);
            this.friendship = { status: 'none', request_id: null };
        },
        async respondRequest(action) {
            if (!this.friendship.request_id) return;
            const { data } = await axios.post(`/api/friends/requests/${this.friendship.request_id}/respond`, { action });
            this.friendship = { status: data.status, request_id: null };
            await this.loadProfile();
            this.$store.dispatch('fetchMe');
        },
        async unfriendUser() {
            await axios.delete(`/api/friends/${this.profileUser.id}`);
            this.friendship = { status: 'none', request_id: null };
            await this.loadProfile();
            this.$store.dispatch('fetchMe');
        },
        async blockThisUser() {
            if (!window.confirm(this.$t('block_user') + ' — ' + this.profileUser.name + ' ?')) return;
            await axios.post(`/api/users/${this.profileUser.id}/block`);
            this.$store.dispatch('showToast', this.$t('block_user') + ': ' + this.profileUser.name);
            this.$router.push('/dashboard/privacy');
        },
        reportThisUser() {
            this.$store.dispatch('openReportModal', {
                targetType: 'user',
                targetId: this.profileUser.id,
                targetTitle: this.profileUser.name,
            });
        },
    },
};
</script>
