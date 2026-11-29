<template>
    <div class="max-w-5xl mx-auto p-4 md:p-6 space-y-5">
        <!-- Search Hero & Filter Bar -->
        <div class="sb-card p-5 space-y-4">
            <div class="flex flex-wrap items-center justify-between gap-2">
                <div>
                    <h1 class="text-xl font-extrabold text-slate-900 dark:text-white">
                        🔍 {{ tr('Rechercher Pages, Groupes & Membres', 'البحث عن الصفحات، الجروبات والأعضاء', 'Search Pages, Groups & People') }}
                    </h1>
                    <p class="text-xs text-slate-500 font-semibold mt-0.5">
                        {{ tr('Rejoignez des groupes, suivez vos pages préférées et accédez directement aux résultats.', 'ابحث عن أي صفحة أو جروب، أرسل طلب الولوج أو الإعجاب والمتابعة وادخل إليها مباشرة.', 'Find any Page or Group, like/follow or request group access, and open results directly.') }}
                    </p>
                </div>
                <div class="flex gap-2">
                    <router-link to="/pages" class="sb-btn-outline text-xs py-1.5 px-3">🚩 {{ $t('pages_title') }}</router-link>
                    <router-link to="/groups" class="sb-btn-outline text-xs py-1.5 px-3">🏛️ {{ $t('groups_title') }}</router-link>
                </div>
            </div>

            <!-- Search Input + Prominent Search Button -->
            <form @submit.prevent="submitQuery" class="flex flex-col sm:flex-row gap-2">
                <input
                    v-model="q"
                    type="text"
                    :placeholder="tr('Nom de page, groupe, personne ou sujet...', 'اكتب اسم الصفحة (الباج)، الجروب، الشخص أو الموضوع...', 'Type Page name, Group, person or topic...')"
                    class="sb-input flex-1 text-sm">
                <div class="flex gap-2">
                    <button type="submit" class="sb-btn-primary px-6 flex-1 sm:flex-initial">
                        🔍 {{ tr('Rechercher', 'بحث الآن', 'Search Now') }}
                    </button>
                    <button v-if="q" type="button" @click="clearSearch" class="sb-btn-outline px-3">
                        ✕
                    </button>
                </div>
            </form>

            <!-- Category Tabs (All | Pages | Groups | Users | Posts) -->
            <div class="flex flex-wrap gap-2 pt-1">
                <button
                    v-for="t in filterTabs"
                    :key="t.key"
                    @click="activeFilter = t.key"
                    class="px-3.5 py-1.5 rounded-xl text-xs font-extrabold border transition"
                    :class="activeFilter === t.key ? 'bg-blue-600 text-white border-blue-700 shadow-sm' : 'bg-slate-50 dark:bg-slate-800 text-slate-700 dark:text-slate-200 border-slate-200 dark:border-slate-700 hover:border-blue-500'">
                    {{ t.icon }} {{ t.label }} ({{ t.count }})
                </button>
            </div>
        </div>

        <div v-if="loading" class="sb-card-subtle p-10 text-center text-blue-600 font-extrabold">
            {{ $t('loading') }}
        </div>

        <template v-else>
            <!-- 1. PAGES RESULTS (Like & Follow + Direct Open) -->
            <div v-if="(activeFilter === 'all' || activeFilter === 'pages') && pages.length > 0" class="sb-card-subtle p-5 space-y-4">
                <div class="flex items-center justify-between">
                    <h2 class="text-base font-extrabold text-blue-700 dark:text-blue-300">
                        🚩 {{ $t('pages_title') }} ({{ pages.length }})
                    </h2>
                    <span v-if="!$route.query.q" class="text-xs font-bold text-slate-400">
                        {{ tr('Pages actives à découvrir', 'صفحات مقترحة ونشطة', 'Discover active Pages') }}
                    </span>
                </div>

                <div class="grid grid-cols-1 md:grid-cols-2 gap-4">
                    <div
                        v-for="p in pages"
                        :key="'sp-' + p.id"
                        class="rounded-2xl overflow-hidden border border-slate-200 dark:border-slate-700 bg-white dark:bg-slate-900 hover:border-blue-500 transition flex flex-col justify-between shadow-sm">
                        <div>
                            <router-link :to="'/pages/' + p.id" class="block h-24 bg-gradient-to-r from-blue-600 via-blue-700 to-amber-600 relative">
                                <img v-if="p.cover" :src="p.cover" class="w-full h-full object-cover">
                                <span v-if="p.category" class="absolute top-2 right-2 px-2.5 py-0.5 rounded-full text-[11px] font-extrabold bg-black/60 text-white">
                                    {{ p.category }}
                                </span>
                            </router-link>

                            <div class="p-4 pt-0">
                                <div class="flex items-end justify-between -mt-7 mb-2">
                                    <router-link :to="'/pages/' + p.id">
                                        <img :src="$avatar(p.avatar, p.name)" class="w-14 h-14 rounded-2xl object-cover border-2 border-white dark:border-slate-900 shadow bg-white">
                                    </router-link>
                                    <span class="text-xs font-extrabold text-blue-700 dark:text-blue-300">
                                        👥 {{ p.followers_count || 0 }} {{ $t('followers_label') }}
                                    </span>
                                </div>

                                <router-link :to="'/pages/' + p.id" class="font-extrabold text-base text-slate-900 dark:text-white hover:text-blue-600 block truncate">
                                    {{ p.name }}
                                </router-link>
                                <p v-if="p.description" class="text-xs text-slate-500 dark:text-slate-400 line-clamp-2 mt-1">
                                    {{ p.description }}
                                </p>
                            </div>
                        </div>

                        <!-- Direct Action Buttons: Like/Follow + Open Page -->
                        <div class="px-4 pb-4 pt-2 flex items-center gap-2 border-t border-slate-100 dark:border-slate-800">
                            <button
                                @click="toggleFollowPage(p)"
                                :disabled="busyKey === 'p-' + p.id"
                                :class="p.is_following ? 'sb-btn-outline flex-1 text-xs py-2' : 'sb-btn-primary flex-1 text-xs py-2'">
                                {{ p.is_following ? ('✓ ' + tr('Abonné (Suivi)', 'معجب ومتابع ✓', 'Following ✓')) : ('👍 ' + tr('Aimer & Suivre', 'إعجاب ومتابعة', 'Like & Follow')) }}
                            </button>
                            <router-link
                                :to="'/pages/' + p.id"
                                class="sb-btn-outline text-xs py-2 px-3.5 shrink-0">
                                {{ tr('Ouvrir →', 'فتح الصفحة →', 'Open →') }}
                            </router-link>
                        </div>
                    </div>
                </div>
            </div>

            <!-- 2. GROUPS RESULTS (Join / Request Access + Direct Open) -->
            <div v-if="(activeFilter === 'all' || activeFilter === 'groups') && groups.length > 0" class="sb-card-subtle p-5 space-y-4">
                <div class="flex items-center justify-between">
                    <h2 class="text-base font-extrabold text-blue-700 dark:text-blue-300">
                        🏛️ {{ $t('groups_title') }} ({{ groups.length }})
                    </h2>
                    <span v-if="!$route.query.q" class="text-xs font-bold text-slate-400">
                        {{ tr('Groupes actifs à rejoindre', 'جروبات نشطة للانضمام', 'Discover active Groups') }}
                    </span>
                </div>

                <div class="grid grid-cols-1 md:grid-cols-2 gap-4">
                    <div
                        v-for="g in groups"
                        :key="'sg-' + g.id"
                        class="rounded-2xl overflow-hidden border border-slate-200 dark:border-slate-700 bg-white dark:bg-slate-900 hover:border-blue-500 transition flex flex-col justify-between shadow-sm">
                        <div>
                            <router-link :to="'/groups/' + g.id" class="block h-24 bg-gradient-to-r from-blue-700 via-emerald-700 to-slate-800 relative">
                                <img v-if="g.cover" :src="g.cover" class="w-full h-full object-cover">
                                <span class="absolute top-2 right-2 px-2.5 py-0.5 rounded-full text-[11px] font-extrabold bg-black/65 text-white">
                                    {{ g.privacy === 'private' ? ('🔒 ' + $t('group_private')) : ('🌍 ' + $t('group_public')) }}
                                </span>
                            </router-link>

                            <div class="p-4 pt-0">
                                <div class="flex items-end justify-between -mt-7 mb-2">
                                    <router-link :to="'/groups/' + g.id">
                                        <img :src="$avatar(g.avatar, g.name)" class="w-14 h-14 rounded-2xl object-cover border-2 border-white dark:border-slate-900 shadow bg-white">
                                    </router-link>
                                    <span class="text-xs font-extrabold text-blue-700 dark:text-blue-300">
                                        👥 {{ g.members_count || 0 }} {{ $t('members_label') }}
                                    </span>
                                </div>

                                <router-link :to="'/groups/' + g.id" class="font-extrabold text-base text-slate-900 dark:text-white hover:text-blue-600 block truncate">
                                    {{ g.name }}
                                </router-link>
                                <p v-if="g.description" class="text-xs text-slate-500 dark:text-slate-400 line-clamp-2 mt-1">
                                    {{ g.description }}
                                </p>
                            </div>
                        </div>

                        <!-- Direct Action Buttons: Join / Request Access / Cancel + Open Group -->
                        <div class="px-4 pb-4 pt-2 flex items-center gap-2 border-t border-slate-100 dark:border-slate-800">
                            <button
                                v-if="g.membership_status === 'none'"
                                @click="joinOrRequestGroup(g)"
                                :disabled="busyKey === 'g-' + g.id"
                                class="sb-btn-primary flex-1 text-xs py-2">
                                {{ g.privacy === 'private' ? ('🔑 ' + tr('Demander l\'accès', 'طلب الولوج للجروب', 'Request Access')) : ('➕ ' + tr('Rejoindre le groupe', 'انضمام للجروب', 'Join Group')) }}
                            </button>
                            <button
                                v-else-if="g.membership_status === 'pending'"
                                @click="leaveOrCancelGroup(g)"
                                :disabled="busyKey === 'g-' + g.id"
                                class="sb-btn-outline flex-1 text-xs py-2">
                                ⏳ {{ tr('Demande envoyée (Annuler)', 'تم إرسال طلب الولوج (إلغاء)', 'Request Sent (Cancel)') }}
                            </button>
                            <router-link
                                v-else
                                :to="'/groups/' + g.id"
                                class="sb-btn-outline flex-1 text-xs py-2 text-center">
                                ✓ {{ tr('Membre du groupe', 'عضو في الجروب ✓', 'Joined ✓') }}
                            </router-link>

                            <router-link
                                :to="'/groups/' + g.id"
                                class="sb-btn-outline text-xs py-2 px-3.5 shrink-0">
                                {{ tr('Ouvrir →', 'فتح الجروب →', 'Open →') }}
                            </router-link>
                        </div>
                    </div>
                </div>
            </div>

            <!-- 3. USERS RESULTS -->
            <div v-if="(activeFilter === 'all' || activeFilter === 'users') && users.length > 0" class="sb-card-subtle p-5 space-y-3">
                <h2 class="text-base font-extrabold text-blue-700 dark:text-blue-300">
                    👥 {{ $t('people_results') }} ({{ users.length }})
                </h2>
                <div class="grid grid-cols-1 md:grid-cols-2 gap-3">
                    <div
                        v-for="u in users"
                        :key="'su-' + u.id"
                        class="flex items-center justify-between gap-3 p-3.5 rounded-2xl border border-slate-200 dark:border-slate-700 hover:border-blue-500 transition">
                        <router-link :to="'/users/' + u.id" class="flex items-center gap-3 min-w-0 flex-1">
                            <img :src="$avatar(u.avatar, u.name)" class="w-12 h-12 rounded-full object-cover border-2 border-blue-600 shrink-0">
                            <div class="min-w-0">
                                <p class="font-extrabold text-sm truncate hover:text-blue-600">{{ u.name }}</p>
                                <p class="text-xs text-slate-500 truncate">{{ u.location || u.bio || 'SETIFBOOK' }}</p>
                            </div>
                        </router-link>
                        <router-link :to="'/users/' + u.id" class="sb-btn-outline text-xs py-1.5 px-3 shrink-0">
                            {{ tr('Profil →', 'الملف →', 'Profile →') }}
                        </router-link>
                    </div>
                </div>
            </div>

            <!-- 4. POSTS RESULTS -->
            <div v-if="(activeFilter === 'all' || activeFilter === 'posts') && posts.length > 0" class="space-y-4">
                <h2 class="text-base font-extrabold px-1 text-blue-700 dark:text-blue-300">
                    📝 {{ $t('posts_results') }} ({{ posts.length }})
                </h2>
                <Post v-for="post in posts" :key="'spost-' + post.id" :post="post" />
            </div>

            <!-- Empty State -->
            <div v-if="hasNothingForCurrentFilter" class="sb-card-subtle p-10 text-center space-y-2">
                <p class="text-slate-600 dark:text-slate-300 font-extrabold text-base">{{ $t('no_results') }}</p>
                <p class="text-xs text-slate-400">
                    {{ tr('Essayez un autre mot-clé ou créez une nouvelle Page / Groupe.', 'جرب كلمة بحث أخرى أو أنشئ صفحة أو جروب جديداً.', 'Try another keyword or create a new Page or Group.') }}
                </p>
            </div>
        </template>
    </div>
</template>

<script>
import { mapGetters } from 'vuex';
import Post from '../components/Post';

export default {
    name: 'SearchView',
    components: { Post },
    data() {
        return {
            q: this.$route.query.q || '',
            activeFilter: this.$route.query.tab || 'all',
            users: [],
            pages: [],
            groups: [],
            posts: [],
            loading: false,
            busyKey: null,
        };
    },
    computed: {
        ...mapGetters(['locale']),
        filterTabs() {
            const total = this.pages.length + this.groups.length + this.users.length + this.posts.length;
            return [
                { key: 'all', icon: '✨', label: this.tr('Tout', 'الكل', 'All'), count: total },
                { key: 'pages', icon: '🚩', label: this.$t('pages_title'), count: this.pages.length },
                { key: 'groups', icon: '🏛️', label: this.$t('groups_title'), count: this.groups.length },
                { key: 'users', icon: '👥', label: this.$t('people_results'), count: this.users.length },
                { key: 'posts', icon: '📝', label: this.$t('posts_results'), count: this.posts.length },
            ];
        },
        hasNothingForCurrentFilter() {
            if (this.activeFilter === 'pages') return this.pages.length === 0;
            if (this.activeFilter === 'groups') return this.groups.length === 0;
            if (this.activeFilter === 'users') return this.users.length === 0;
            if (this.activeFilter === 'posts') return this.posts.length === 0;
            return this.pages.length === 0 && this.groups.length === 0 && this.users.length === 0 && this.posts.length === 0;
        },
    },
    watch: {
        '$route.query.q': {
            immediate: true,
            handler(val) {
                this.q = val || '';
                this.runSearch(this.q);
            },
        },
    },
    methods: {
        tr(fr, ar, en) {
            if (this.locale === 'ar') return ar;
            if (this.locale === 'en') return en;
            return fr;
        },
        submitQuery() {
            const trimmed = this.q.trim();
            this.$router.push({ path: '/search', query: trimmed ? { q: trimmed } : {} }).catch(() => {
                this.runSearch(trimmed);
            });
        },
        clearSearch() {
            this.q = '';
            this.$router.push({ path: '/search' }).catch(() => {
                this.runSearch('');
            });
        },
        async runSearch(q) {
            this.loading = true;
            try {
                const { data } = await axios.get('/api/search', { params: { q: q || '' } });
                this.users = data.users || [];
                this.pages = data.pages || [];
                this.groups = data.groups || [];
                this.posts = data.posts || [];
                this.$store.commit('SET_FEED_POSTS', this.posts);
            } finally {
                this.loading = false;
            }
        },
        async toggleFollowPage(page) {
            this.busyKey = 'p-' + page.id;
            try {
                const { data } = await axios.post('/api/pages/' + page.id + '/follow');
                this.$set(page, 'is_following', data.is_following);
                this.$set(page, 'followers_count', data.followers_count);
                this.$store.dispatch('showToast', data.is_following
                    ? this.tr('Page suivie avec succès !', 'تم الإعجاب ومتابعة الصفحة بنجاح!', 'Page followed!')
                    : this.tr('Abonnement annulé.', 'تم إلغاء متابعة الصفحة.', 'Unfollowed Page.'));
            } finally {
                this.busyKey = null;
            }
        },
        async joinOrRequestGroup(group) {
            this.busyKey = 'g-' + group.id;
            try {
                const { data } = await axios.post('/api/groups/' + group.id + '/join');
                this.$set(group, 'membership_status', data.membership_status);
                this.$set(group, 'members_count', data.members_count);
                this.$store.dispatch('fetchMe');
                this.$store.dispatch('showToast', data.membership_status === 'pending'
                    ? this.tr('Demande d\'accès envoyée aux admins du groupe !', 'تم إرسال طلب الولوج إلى إدارة الجروب بنجاح!', 'Access request sent to group admins!')
                    : this.tr('Vous avez rejoint le groupe !', 'تم الانضمام إلى الجروب بنجاح!', 'Joined group!'));
            } catch (err) {
                const msg = (err.response && err.response.data && err.response.data.message) || 'Error';
                this.$store.dispatch('showToast', msg);
            } finally {
                this.busyKey = null;
            }
        },
        async leaveOrCancelGroup(group) {
            this.busyKey = 'g-' + group.id;
            try {
                const { data } = await axios.post('/api/groups/' + group.id + '/leave');
                this.$set(group, 'membership_status', data.membership_status);
                this.$set(group, 'members_count', data.members_count);
                this.$store.dispatch('fetchMe');
            } finally {
                this.busyKey = null;
            }
        },
    },
};
</script>
