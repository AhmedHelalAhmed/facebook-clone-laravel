<template>
    <div class="max-w-4xl mx-auto px-3 md:px-6 py-6 space-y-6">
        <!-- Search Input + Tabs -->
        <div class="sb-card p-5 space-y-4">
            <form @submit.prevent="runSearch" class="flex items-center gap-2">
                <input v-model="query" type="text" :placeholder="$t('nav_search_placeholder')" class="sb-input">
                <button type="submit" class="sb-btn-primary px-5">🔍</button>
            </form>

            <h1 v-if="activeQuery" class="text-base font-extrabold text-blue-700 dark:text-blue-300">
                {{ $t('search_results_for', { q: activeQuery }) }}
            </h1>

            <div class="flex flex-wrap items-center gap-2">
                <button
                    v-for="t in tabs"
                    :key="t.key"
                    @click="activeTab = t.key"
                    class="px-3.5 py-1.5 rounded-xl text-xs font-extrabold border-2 transition"
                    :class="activeTab === t.key ? 'bg-blue-600 text-white border-blue-700' : 'border-blue-200 dark:border-slate-800 text-blue-700 dark:text-blue-300'">
                    {{ t.label }} ({{ t.count }})
                </button>
            </div>
        </div>

        <div v-if="loading" class="sb-card-subtle p-8 text-center font-extrabold text-blue-600">{{ $t('loading') }}</div>

        <template v-else>
            <!-- Users Results -->
            <section v-if="(activeTab === 'all' || activeTab === 'users') && results.users.length > 0" class="sb-card-subtle p-5 space-y-3">
                <h2 class="text-sm font-extrabold uppercase tracking-wider text-blue-700 dark:text-blue-300">{{ $t('users_tab') }}</h2>
                <div class="grid grid-cols-1 sm:grid-cols-2 gap-3">
                    <router-link
                        v-for="u in results.users"
                        :key="'u-' + u.id"
                        :to="'/users/' + u.id"
                        class="p-3 rounded-xl border-2 border-blue-200 dark:border-slate-800 hover:border-blue-500 flex items-center gap-3 transition">
                        <img :src="$avatar(u.avatar, u.name)" class="w-11 h-11 rounded-full object-cover border-2 border-blue-500">
                        <div class="min-w-0">
                            <p class="text-sm font-extrabold truncate">{{ u.name }}</p>
                            <p v-if="u.bio" class="text-xs text-slate-500 truncate">{{ u.bio }}</p>
                        </div>
                    </router-link>
                </div>
            </section>

            <!-- Pages Results -->
            <section v-if="(activeTab === 'all' || activeTab === 'pages') && results.pages.length > 0" class="sb-card-subtle p-5 space-y-3">
                <h2 class="text-sm font-extrabold uppercase tracking-wider text-blue-700 dark:text-blue-300">{{ $t('pages_title') }}</h2>
                <div class="grid grid-cols-1 sm:grid-cols-2 gap-3">
                    <router-link
                        v-for="p in results.pages"
                        :key="'p-' + p.id"
                        :to="'/pages/' + p.id"
                        class="p-3 rounded-xl border-2 border-blue-200 dark:border-slate-800 hover:border-blue-500 flex items-center gap-3 transition">
                        <img :src="$avatar(p.avatar, p.name)" class="w-11 h-11 rounded-xl object-cover border-2 border-blue-500">
                        <div class="min-w-0">
                            <p class="text-sm font-extrabold truncate">{{ p.name }}</p>
                            <p class="text-xs text-blue-600">{{ $t('followers_count', { count: p.followers_count }) }}</p>
                        </div>
                    </router-link>
                </div>
            </section>

            <!-- Groups Results -->
            <section v-if="(activeTab === 'all' || activeTab === 'groups') && results.groups.length > 0" class="sb-card-subtle p-5 space-y-3">
                <h2 class="text-sm font-extrabold uppercase tracking-wider text-blue-700 dark:text-blue-300">{{ $t('groups_title') }}</h2>
                <div class="grid grid-cols-1 sm:grid-cols-2 gap-3">
                    <router-link
                        v-for="g in results.groups"
                        :key="'g-' + g.id"
                        :to="'/groups/' + g.id"
                        class="p-3 rounded-xl border-2 border-blue-200 dark:border-slate-800 hover:border-blue-500 flex items-center gap-3 transition">
                        <img :src="$avatar(g.avatar, g.name)" class="w-11 h-11 rounded-xl object-cover border-2 border-blue-500">
                        <div class="min-w-0">
                            <p class="text-sm font-extrabold truncate">{{ g.name }}</p>
                            <p class="text-xs text-blue-600">{{ $t('members_count', { count: g.members_count }) }}</p>
                        </div>
                    </router-link>
                </div>
            </section>

            <!-- Posts Results -->
            <div v-if="(activeTab === 'all' || activeTab === 'posts') && results.posts.length > 0" class="flex flex-col items-center space-y-4">
                <Post v-for="post in results.posts" :key="'post-' + post.id" :post="post" />
            </div>

            <div v-if="totalCount === 0" class="sb-card-subtle p-8 text-center text-sm font-bold text-slate-500">
                {{ $t('no_results') }}
            </div>
        </template>
    </div>
</template>

<script>
import Post from '../components/Post';

export default {
    name: 'SearchView',
    components: { Post },
    data() {
        return {
            query: this.$route.query.q || '',
            activeQuery: this.$route.query.q || '',
            activeTab: 'all',
            loading: false,
            results: {
                users: [],
                pages: [],
                groups: [],
                posts: [],
            },
        };
    },
    computed: {
        totalCount() {
            return (
                this.results.users.length +
                this.results.pages.length +
                this.results.groups.length +
                this.results.posts.length
            );
        },
        tabs() {
            return [
                { key: 'all', label: this.$t('all_tab'), count: this.totalCount },
                { key: 'users', label: this.$t('users_tab'), count: this.results.users.length },
                { key: 'pages', label: this.$t('pages_title'), count: this.results.pages.length },
                { key: 'groups', label: this.$t('groups_title'), count: this.results.groups.length },
                { key: 'posts', label: this.$t('posts_tab'), count: this.results.posts.length },
            ];
        },
    },
    mounted() {
        if (this.query) {
            this.fetchResults();
        }
    },
    methods: {
        runSearch() {
            const q = this.query.trim();
            if (!q) return;
            this.$router.replace({ path: '/search', query: { q } }).catch(() => {});
            this.activeQuery = q;
            this.fetchResults();
        },
        async fetchResults() {
            this.loading = true;
            try {
                const { data } = await axios.get('/api/search', { params: { q: this.activeQuery } });
                this.results = {
                    users: data.users || [],
                    pages: data.pages || [],
                    groups: data.groups || [],
                    posts: data.posts || [],
                };
            } catch (e) {
            } finally {
                this.loading = false;
            }
        },
    },
};
</script>
