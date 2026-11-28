<template>
    <div class="max-w-5xl mx-auto p-4 md:p-6 space-y-5">
        <!-- Header + Search Bar + Create Button -->
        <div class="sb-card p-5 space-y-4">
            <div class="flex flex-wrap items-center justify-between gap-3">
                <div>
                    <h1 class="text-xl font-extrabold text-slate-900 dark:text-white">🚩 {{ $t('pages_title') }}</h1>
                    <p class="text-xs text-slate-500 mt-0.5">{{ $t('pages_subtitle') }}</p>
                </div>
                <button @click="showCreate = !showCreate" class="sb-btn-primary">
                    + {{ $t('create_page') }}
                </button>
            </div>

            <!-- Dedicated Pages Search Bar + Button -->
            <form @submit.prevent="fetchPages" class="flex flex-col sm:flex-row gap-2">
                <input
                    v-model="searchQ"
                    type="text"
                    :placeholder="tr('Rechercher une Page par nom ou catégorie...', 'ابحث عن صفحة (باج) بالاسم أو التصنيف...', 'Search Pages by name or category...')"
                    class="sb-input flex-1">
                <div class="flex gap-2">
                    <button type="submit" class="sb-btn-primary px-5 flex-1 sm:flex-initial">
                        🔍 {{ tr('Rechercher', 'بحث عن الصفحات', 'Search Pages') }}
                    </button>
                    <button v-if="searchQ" type="button" @click="searchQ = ''; fetchPages()" class="sb-btn-outline px-3">✕</button>
                </div>
            </form>
        </div>

        <!-- Create Page Form -->
        <div v-if="showCreate" class="sb-card p-5 space-y-4">
            <h2 class="text-base font-extrabold text-blue-700 dark:text-blue-400">{{ $t('create_page') }}</h2>
            <div class="grid grid-cols-1 md:grid-cols-2 gap-3">
                <div>
                    <label class="block text-xs font-bold mb-1">{{ $t('page_name') }}</label>
                    <input v-model="form.name" type="text" class="sb-input">
                </div>
                <div>
                    <label class="block text-xs font-bold mb-1">{{ $t('page_category') }}</label>
                    <input v-model="form.category" type="text" :placeholder="$t('page_category_ph')" class="sb-input">
                </div>
                <div class="md:col-span-2">
                    <label class="block text-xs font-bold mb-1">{{ $t('page_description') }}</label>
                    <textarea v-model="form.description" rows="3" class="sb-input"></textarea>
                </div>
                <div>
                    <label class="block text-xs font-bold mb-1">{{ $t('change_avatar') }}</label>
                    <input type="file" accept="image/*" @change="onAvatar" class="text-xs">
                </div>
                <div>
                    <label class="block text-xs font-bold mb-1">{{ $t('change_cover') }}</label>
                    <input type="file" accept="image/*" @change="onCover" class="text-xs">
                </div>
            </div>
            <div class="flex justify-end gap-2">
                <button @click="showCreate = false" class="sb-btn-outline">{{ $t('cancel') }}</button>
                <button @click="createPage" :disabled="saving || !form.name.trim()" class="sb-btn-primary">
                    {{ saving ? $t('loading') : $t('create_page') }}
                </button>
            </div>
        </div>

        <!-- Tabs -->
        <div class="flex flex-wrap gap-2">
            <button @click="tab = 'discover'"
                    class="px-4 py-2 rounded-xl text-sm font-extrabold border transition"
                    :class="tab === 'discover' ? 'bg-blue-600 text-white border-blue-700' : 'bg-white dark:bg-slate-900 border-slate-200 dark:border-slate-700'">
                {{ $t('discover_pages') }} ({{ pages.length }})
            </button>
            <button @click="tab = 'following'"
                    class="px-4 py-2 rounded-xl text-sm font-extrabold border transition"
                    :class="tab === 'following' ? 'bg-blue-600 text-white border-blue-700' : 'bg-white dark:bg-slate-900 border-slate-200 dark:border-slate-700'">
                {{ $t('following_pages') }} ({{ followingPages.length }})
            </button>
            <button @click="tab = 'mine'"
                    class="px-4 py-2 rounded-xl text-sm font-extrabold border transition"
                    :class="tab === 'mine' ? 'bg-blue-600 text-white border-blue-700' : 'bg-white dark:bg-slate-900 border-slate-200 dark:border-slate-700'">
                {{ $t('my_pages') }} ({{ myPages.length }})
            </button>
        </div>

        <div v-if="loading" class="sb-card-subtle p-10 text-center text-blue-600 font-bold">{{ $t('loading') }}</div>

        <div v-else-if="displayedPages.length === 0" class="sb-card-subtle p-10 text-center text-slate-500 font-semibold">
            {{ $t('no_pages') }}
        </div>

        <div v-else class="grid grid-cols-1 md:grid-cols-2 gap-4">
            <div v-for="p in displayedPages" :key="p.id" class="sb-card-subtle overflow-hidden flex flex-col justify-between">
                <div>
                    <router-link :to="'/pages/' + p.id" class="block h-28 bg-gradient-to-r from-blue-600 via-blue-700 to-amber-600 relative">
                        <img v-if="p.cover" :src="p.cover" class="w-full h-full object-cover">
                        <span v-if="p.category" class="absolute top-2.5 right-2.5 px-2.5 py-0.5 rounded-full text-xs font-extrabold bg-black/60 text-white">
                            {{ p.category }}
                        </span>
                    </router-link>

                    <div class="p-4 pt-0">
                        <div class="flex items-end justify-between -mt-8 mb-2">
                            <router-link :to="'/pages/' + p.id">
                                <img :src="$avatar(p.avatar, p.name)" class="w-16 h-16 rounded-2xl object-cover border-2 border-white dark:border-slate-900 shadow bg-white">
                            </router-link>
                            <span class="text-xs font-extrabold text-blue-700 dark:text-blue-300">
                                👥 {{ p.followers_count || 0 }} {{ $t('followers_label') }}
                            </span>
                        </div>

                        <router-link :to="'/pages/' + p.id" class="text-base font-extrabold hover:text-blue-600 block truncate">
                            {{ p.name }}
                        </router-link>
                        <p v-if="p.description" class="text-xs text-slate-600 dark:text-slate-300 mt-1 line-clamp-2">{{ p.description }}</p>
                    </div>
                </div>

                <!-- Direct Like/Follow + Open Page Buttons -->
                <div class="px-4 pb-4 pt-2 flex items-center gap-2 border-t border-slate-100 dark:border-slate-800">
                    <button
                        @click="toggleFollow(p)"
                        :class="p.is_following ? 'sb-btn-outline flex-1 text-xs py-2' : 'sb-btn-primary flex-1 text-xs py-2'">
                        {{ p.is_following ? ('✓ ' + $t('following_btn')) : ('👍 ' + tr('Aimer & Suivre', 'إعجاب ومتابعة', 'Like & Follow')) }}
                    </button>
                    <router-link :to="'/pages/' + p.id" class="sb-btn-outline text-xs py-2 px-3.5 shrink-0">
                        {{ tr('Ouvrir →', 'فتح الصفحة →', 'Open →') }}
                    </router-link>
                </div>
            </div>
        </div>
    </div>
</template>

<script>
import { mapGetters } from 'vuex';
import { compressImageToDataUrl } from '../utils/media';

export default {
    name: 'PagesIndexView',
    data() {
        return {
            pages: [],
            searchQ: '',
            loading: true,
            tab: 'discover',
            showCreate: false,
            saving: false,
            form: { name: '', category: '', description: '', avatar: null, cover: null },
        };
    },
    computed: {
        ...mapGetters(['locale']),
        myPages() {
            return this.pages.filter((p) => p.is_owner || p.can_manage);
        },
        followingPages() {
            return this.pages.filter((p) => p.is_following);
        },
        displayedPages() {
            if (this.tab === 'mine') return this.myPages;
            if (this.tab === 'following') return this.followingPages;
            return this.pages;
        },
    },
    mounted() {
        this.fetchPages();
    },
    methods: {
        tr(fr, ar, en) {
            if (this.locale === 'ar') return ar;
            if (this.locale === 'en') return en;
            return fr;
        },
        async fetchPages() {
            this.loading = true;
            try {
                const { data } = await axios.get('/api/pages', { params: { q: this.searchQ.trim() } });
                this.pages = data.pages || [];
            } finally {
                this.loading = false;
            }
        },
        async onAvatar(e) {
            const file = e.target.files && e.target.files[0];
            if (file) this.form.avatar = await compressImageToDataUrl(file, 500, 0.85);
        },
        async onCover(e) {
            const file = e.target.files && e.target.files[0];
            if (file) this.form.cover = await compressImageToDataUrl(file, 1400, 0.82);
        },
        async createPage() {
            if (!this.form.name.trim()) return;
            this.saving = true;
            try {
                const { data } = await axios.post('/api/pages', this.form);
                this.pages.unshift(data.page);
                this.$store.dispatch('fetchMe');
                this.showCreate = false;
                this.$router.push('/pages/' + data.page.id);
            } finally {
                this.saving = false;
            }
        },
        async toggleFollow(page) {
            const { data } = await axios.post('/api/pages/' + page.id + '/follow');
            page.is_following = data.is_following;
            page.followers_count = data.followers_count;
        },
    },
};
</script>
