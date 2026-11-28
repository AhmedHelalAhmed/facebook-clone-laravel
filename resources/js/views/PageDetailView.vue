<template>
    <div class="flex flex-col items-center px-3 md:px-6 py-5 space-y-5">
        <div v-if="loading" class="sb-card-subtle w-full max-w-3xl p-8 text-center font-extrabold text-blue-600">{{ $t('loading') }}</div>

        <template v-else-if="page">
            <!-- Page Header -->
            <div class="sb-card w-full max-w-3xl overflow-hidden">
                <div class="h-48 md:h-60 bg-gradient-to-r from-blue-700 via-blue-600 to-blue-400 border-b-2 border-blue-500 overflow-hidden">
                    <img v-if="page.cover" :src="page.cover" class="w-full h-full object-cover">
                </div>

                <div class="p-5">
                    <div class="flex flex-col md:flex-row md:items-end justify-between gap-4">
                        <div class="flex items-end gap-4 -mt-14">
                            <img :src="$avatar(page.avatar, page.name)" class="w-24 h-24 md:w-28 md:h-28 rounded-2xl object-cover border-4 border-blue-500 bg-white shadow-lg">
                            <div class="pb-1">
                                <h1 class="text-xl md:text-2xl font-extrabold">{{ page.name }}</h1>
                                <p class="text-xs font-bold text-blue-600 dark:text-blue-400">
                                    {{ $t('followers_count', { count: page.followers_count }) }}
                                    <span v-if="page.category"> · {{ page.category }}</span>
                                </p>
                            </div>
                        </div>

                        <div class="flex flex-wrap items-center gap-2">
                            <button
                                @click="toggleFollow"
                                :class="page.is_following ? 'sb-btn-outline' : 'sb-btn-primary'">
                                {{ page.is_following ? '✓ ' + $t('following_page') : '➕ ' + $t('follow_page') }}
                            </button>

                            <router-link v-if="page.can_manage" :to="'/pages/' + page.id + '/manage'" class="sb-btn-primary">
                                📊 {{ $t('manage_page_dashboard') }}
                            </router-link>

                            <template v-if="page.is_owner">
                                <button @click="openEdit" class="sb-btn-outline">⚙️ {{ $t('manage_page') }}</button>
                                <button @click="deletePage" class="sb-btn-danger">🗑️ {{ $t('delete_page') }}</button>
                            </template>

                            <button
                                v-if="!page.is_owner"
                                @click="$store.dispatch('openReportModal', { targetType: 'page', targetId: page.id, targetTitle: page.name })"
                                class="px-3 py-2 rounded-xl text-xs font-extrabold border-2 border-amber-400 text-amber-700 bg-amber-50 hover:bg-amber-100">
                                🚩 {{ $t('report_btn') }}
                            </button>
                        </div>
                    </div>

                    <p v-if="page.description" class="mt-4 pt-3 border-t-2 border-blue-100 dark:border-slate-800 text-sm text-slate-700 dark:text-slate-200 whitespace-pre-line">
                        {{ page.description }}
                    </p>
                </div>
            </div>

            <!-- Page Admin/Editor Post Composer (Posts AS Page!) -->
            <NewPost
                v-if="page.is_owner || ['owner', 'admin', 'editor'].includes(page.my_role)"
                :page-id="page.id"
                :page-name="page.name"
                :page-avatar="page.avatar || ''"
                @post-created="(p) => posts.unshift(p)" />

            <!-- Page Posts -->
            <Post
                v-for="p in posts"
                :key="p.id"
                :post="p"
                @post-deleted="(id) => (posts = posts.filter((x) => x.id !== id))" />

            <div v-if="posts.length === 0" class="sb-card-subtle w-full max-w-2xl p-8 text-center text-sm font-bold text-slate-500">
                {{ $t('no_results') }}
            </div>

            <!-- Edit Page Modal -->
            <div v-if="showEdit" class="fixed inset-0 bg-slate-900/60 z-50 flex items-center justify-center p-4">
                <div class="sb-card w-full max-w-lg overflow-hidden">
                    <div class="bg-blue-600 px-5 py-3.5 flex items-center justify-between text-white">
                        <h3 class="font-extrabold">{{ $t('manage_page') }}</h3>
                        <button @click="showEdit = false" class="text-xl font-bold">&times;</button>
                    </div>
                    <form @submit.prevent="saveEdit" class="p-5 space-y-4">
                        <input v-model="editForm.name" type="text" required :placeholder="$t('page_name')" class="sb-input">
                        <input v-model="editForm.category" type="text" :placeholder="$t('page_category')" class="sb-input">
                        <textarea v-model="editForm.description" rows="3" :placeholder="$t('page_description')" class="sb-input resize-none"></textarea>
                        <div class="flex gap-2">
                            <label class="sb-btn-outline text-xs cursor-pointer">
                                📷 {{ $t('change_avatar') }}
                                <input type="file" accept="image/*" class="hidden" @change="pickAvatar">
                            </label>
                            <label class="sb-btn-outline text-xs cursor-pointer">
                                🖼️ {{ $t('change_cover') }}
                                <input type="file" accept="image/*" class="hidden" @change="pickCover">
                            </label>
                        </div>
                        <div class="flex justify-end gap-2 pt-3 border-t-2 border-blue-100 dark:border-slate-800">
                            <button type="button" @click="showEdit = false" class="sb-btn-outline">{{ $t('cancel') }}</button>
                            <button type="submit" class="sb-btn-primary">{{ $t('save_changes') }}</button>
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
    name: 'PageDetailView',
    components: { NewPost, Post },
    data() {
        return {
            page: null,
            posts: [],
            loading: true,
            showEdit: false,
            editForm: { name: '', category: '', description: '', avatar: null, cover: null },
        };
    },
    mounted() {
        this.loadPage();
    },
    methods: {
        async loadPage() {
            this.loading = true;
            try {
                const { data } = await axios.get(`/api/pages/${this.$route.params.id}`);
                this.page = data.page;
                this.posts = data.posts || [];
            } catch (e) {
            } finally {
                this.loading = false;
            }
        },
        async toggleFollow() {
            const { data } = await axios.post(`/api/pages/${this.page.id}/follow`);
            this.page.is_following = data.is_following;
            this.page.followers_count = data.followers_count;
        },
        openEdit() {
            this.editForm = {
                name: this.page.name,
                category: this.page.category || '',
                description: this.page.description || '',
                avatar: null,
                cover: null,
            };
            this.showEdit = true;
        },
        async pickAvatar(e) {
            const f = e.target.files && e.target.files[0];
            if (f) this.editForm.avatar = await compressImageToDataUrl(f, 500, 0.85);
        },
        async pickCover(e) {
            const f = e.target.files && e.target.files[0];
            if (f) this.editForm.cover = await compressImageToDataUrl(f, 1400, 0.82);
        },
        async saveEdit() {
            const payload = {
                name: this.editForm.name,
                category: this.editForm.category,
                description: this.editForm.description,
            };
            if (this.editForm.avatar) payload.avatar = this.editForm.avatar;
            if (this.editForm.cover) payload.cover = this.editForm.cover;

            const { data } = await axios.put(`/api/pages/${this.page.id}`, payload);
            this.page = data.page;
            this.showEdit = false;
            this.$store.dispatch('fetchMe');
        },
        async deletePage() {
            await axios.delete(`/api/pages/${this.page.id}`);
            await this.$store.dispatch('fetchMe');
            this.$router.push('/pages');
        },
    },
};
</script>
