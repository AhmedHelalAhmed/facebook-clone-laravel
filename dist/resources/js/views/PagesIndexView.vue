<template>
    <div class="max-w-4xl mx-auto px-3 md:px-6 py-6 space-y-6">
        <!-- Header + Create Page Button -->
        <div class="sb-card p-5 flex flex-wrap items-center justify-between gap-3">
            <div>
                <h1 class="text-xl font-extrabold text-blue-700 dark:text-blue-300">{{ $t('pages_title') }}</h1>
            </div>
            <button @click="showCreateModal = true" class="sb-btn-primary">
                ➕ {{ $t('create_page') }}
            </button>
        </div>

        <!-- Pages Grid -->
        <div v-if="loading" class="sb-card-subtle p-8 text-center font-extrabold text-blue-600">{{ $t('loading') }}</div>

        <div v-else-if="pages.length === 0" class="sb-card-subtle p-8 text-center text-sm font-bold text-slate-500">
            {{ $t('no_pages') }}
        </div>

        <div v-else class="grid grid-cols-1 sm:grid-cols-2 gap-4">
            <div
                v-for="page in pages"
                :key="page.id"
                class="sb-card-subtle overflow-hidden flex flex-col justify-between">
                <div>
                    <div class="h-24 bg-gradient-to-r from-blue-700 to-blue-400 overflow-hidden">
                        <img v-if="page.cover" :src="page.cover" class="w-full h-full object-cover">
                    </div>
                    <div class="p-4 -mt-8 flex items-end gap-3">
                        <router-link :to="'/pages/' + page.id">
                            <img :src="$avatar(page.avatar, page.name)" class="w-16 h-16 rounded-2xl object-cover border-4 border-white dark:border-slate-900 shadow">
                        </router-link>
                        <div class="min-w-0 pb-1">
                            <router-link :to="'/pages/' + page.id" class="text-base font-extrabold hover:text-blue-600 truncate block">
                                {{ page.name }}
                            </router-link>
                            <p class="text-xs font-bold text-blue-600 dark:text-blue-400">
                                {{ $t('followers_count', { count: page.followers_count }) }}
                                <span v-if="page.category"> · {{ page.category }}</span>
                            </p>
                        </div>
                    </div>
                    <p v-if="page.description" class="px-4 pb-3 text-xs text-slate-600 dark:text-slate-300 line-clamp-2">
                        {{ page.description }}
                    </p>
                </div>

                <div class="px-4 py-3 border-t-2 border-blue-100 dark:border-slate-800 flex items-center justify-between gap-2">
                    <router-link :to="'/pages/' + page.id" class="sb-btn-outline text-xs py-1.5 px-3">
                        {{ page.is_owner ? $t('manage_page') : $t('pages_title') }}
                    </router-link>
                    <button
                        v-if="!page.is_owner"
                        @click="toggleFollow(page)"
                        :class="page.is_following ? 'sb-btn-outline text-xs py-1.5 px-3' : 'sb-btn-primary text-xs py-1.5 px-3'">
                        {{ page.is_following ? '✓ ' + $t('following_page') : '➕ ' + $t('follow_page') }}
                    </button>
                </div>
            </div>
        </div>

        <!-- Create Page Modal -->
        <div v-if="showCreateModal" class="fixed inset-0 bg-slate-900/60 z-50 flex items-center justify-center p-4 overflow-y-auto">
            <div class="sb-card w-full max-w-lg overflow-hidden">
                <div class="bg-blue-600 px-5 py-3.5 flex items-center justify-between text-white">
                    <h3 class="font-extrabold">{{ $t('create_page') }}</h3>
                    <button @click="showCreateModal = false" class="text-xl font-bold">&times;</button>
                </div>

                <form @submit.prevent="createPage" class="p-5 space-y-4">
                    <div>
                        <label class="block text-xs font-extrabold mb-1">{{ $t('page_name') }}</label>
                        <input v-model="form.name" type="text" required class="sb-input">
                    </div>
                    <div>
                        <label class="block text-xs font-extrabold mb-1">{{ $t('page_category') }}</label>
                        <input v-model="form.category" type="text" class="sb-input">
                    </div>
                    <div>
                        <label class="block text-xs font-extrabold mb-1">{{ $t('page_description') }}</label>
                        <textarea v-model="form.description" rows="3" class="sb-input resize-none"></textarea>
                    </div>
                    <div class="flex flex-wrap items-center gap-3">
                        <label class="sb-btn-outline text-xs cursor-pointer">
                            📷 {{ $t('change_avatar') }}
                            <input type="file" accept="image/*" class="hidden" @change="pickAvatar">
                        </label>
                        <label class="sb-btn-outline text-xs cursor-pointer">
                            🖼️ {{ $t('change_cover') }}
                            <input type="file" accept="image/*" class="hidden" @change="pickCover">
                        </label>
                    </div>
                    <div v-if="form.avatar || form.cover" class="flex items-center gap-3">
                        <img v-if="form.avatar" :src="form.avatar" class="w-14 h-14 rounded-xl object-cover border-2 border-blue-500">
                        <img v-if="form.cover" :src="form.cover" class="h-14 w-28 rounded-xl object-cover border-2 border-blue-500">
                    </div>
                    <div class="flex justify-end gap-2 pt-3 border-t-2 border-blue-100 dark:border-slate-800">
                        <button type="button" @click="showCreateModal = false" class="sb-btn-outline">{{ $t('cancel') }}</button>
                        <button type="submit" :disabled="submitting" class="sb-btn-primary">{{ $t('create_page') }}</button>
                    </div>
                </form>
            </div>
        </div>
    </div>
</template>

<script>
import { compressImageToDataUrl } from '../utils/media';

export default {
    name: 'PagesIndexView',
    data() {
        return {
            pages: [],
            loading: true,
            showCreateModal: false,
            submitting: false,
            form: { name: '', category: '', description: '', avatar: null, cover: null },
        };
    },
    mounted() {
        this.loadPages();
    },
    methods: {
        async loadPages() {
            this.loading = true;
            try {
                const { data } = await axios.get('/api/pages');
                this.pages = data.pages || [];
            } catch (e) {
            } finally {
                this.loading = false;
            }
        },
        async pickAvatar(e) {
            const f = e.target.files && e.target.files[0];
            if (f) this.form.avatar = await compressImageToDataUrl(f, 500, 0.85);
        },
        async pickCover(e) {
            const f = e.target.files && e.target.files[0];
            if (f) this.form.cover = await compressImageToDataUrl(f, 1400, 0.82);
        },
        async createPage() {
            this.submitting = true;
            try {
                const { data } = await axios.post('/api/pages', this.form);
                this.showCreateModal = false;
                await this.$store.dispatch('fetchMe');
                this.$router.push('/pages/' + data.page.id);
            } catch (e) {
            } finally {
                this.submitting = false;
            }
        },
        async toggleFollow(page) {
            const { data } = await axios.post(`/api/pages/${page.id}/follow`);
            page.is_following = data.is_following;
            page.followers_count = data.followers_count;
        },
    },
};
</script>
