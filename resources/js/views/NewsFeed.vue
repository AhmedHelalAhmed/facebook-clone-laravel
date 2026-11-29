<template>
    <div class="flex flex-col items-center px-3 md:px-6 py-5 space-y-5">
        <!-- Quick Medical Portal Banner -->
        <div class="w-full max-w-2xl p-4 rounded-2xl bg-gradient-to-r from-emerald-700 to-teal-800 text-white flex flex-wrap items-center justify-between gap-3 shadow-sm">
            <div class="space-y-0.5">
                <p class="text-xs md:text-sm font-extrabold">🩺 {{ $store.state.locale === 'ar' ? 'الفضاء الطبي العلمي — المنشورات المترجمة بالفرنسية حسب الاختصاصات' : 'Portail Médical IA — Publications en Français par Spécialité' }}</p>
                <p class="text-[11px] text-emerald-100">{{ $store.state.locale === 'ar' ? 'متاح للتصفح المجاني للزوار والأعضاء · خدمة النشر الطبي بالذكاء الاصطناعي مخصصة للأطباء' : 'Ouvert aux visiteurs & membres · Publication IA réservée aux médecins' }}</p>
            </div>
            <router-link to="/medical" class="px-3.5 py-2 rounded-xl bg-white text-emerald-900 text-xs font-extrabold shadow hover:bg-emerald-50 transition">
                🩺 {{ $store.state.locale === 'ar' ? 'فتح الفضاء الطبي' : 'Ouvrir le Portail Médical' }}
            </router-link>
        </div>

        <NewPost v-if="$store.getters.authUser" @post-created="prependPost" />
        <div v-else class="sb-card-subtle w-full max-w-2xl p-4 flex flex-wrap items-center justify-between gap-3 text-xs font-bold">
            <span class="text-slate-600 dark:text-slate-300">
                👁️ {{ $store.state.locale === 'ar' ? 'أنت تتصفح المنصة كزائر — سجّل دخولك للنشر أو التعليق أو استخدام المسنجر.' : 'Mode visiteur — Connectez-vous pour publier, commenter ou envoyer des messages.' }}
            </span>
            <div class="flex items-center gap-2">
                <a href="/login" class="px-3 py-1.5 rounded-xl bg-blue-600 text-white font-extrabold">🔑 {{ $store.state.locale === 'ar' ? 'تسجيل الدخول' : 'Connexion' }}</a>
                <a href="/register" class="px-3 py-1.5 rounded-xl bg-emerald-700 text-white font-extrabold">✨ {{ $store.state.locale === 'ar' ? 'حساب جديد' : "S'inscrire" }}</a>
            </div>
        </div>

        <div v-if="loading" class="sb-card-subtle w-full max-w-2xl p-8 text-center font-extrabold text-blue-600">
            {{ $t('loading') }}
        </div>

        <template v-else>
            <Post
                v-for="post in posts"
                :key="post.id"
                :post="post"
                @post-deleted="removePost"
                @post-shared="prependPost" />

            <div v-if="posts.length === 0" class="sb-card-subtle w-full max-w-2xl p-8 text-center">
                <img src="/favicon.svg" alt="SETIFBOOK" class="w-12 h-12 mx-auto mb-3">
                <h3 class="text-lg font-extrabold text-slate-900 dark:text-white">{{ $t('empty_feed_title') }}</h3>
                <p class="text-sm text-slate-500 dark:text-slate-400 mt-1">{{ $t('empty_feed_desc') }}</p>
            </div>
        </template>
    </div>
</template>

<script>
import NewPost from '../components/NewPost';
import Post from '../components/Post';

export default {
    name: 'NewsFeed',
    components: { NewPost, Post },
    data() {
        return {
            posts: [],
            loading: true,
        };
    },
    mounted() {
        this.loadFeed();
    },
    methods: {
        async loadFeed() {
            this.loading = true;
            try {
                const { data } = await axios.get('/api/feed');
                this.posts = data.posts || [];
            } catch (e) {
            } finally {
                this.loading = false;
            }
        },
        prependPost(post) {
            this.posts.unshift(post);
        },
        removePost(postId) {
            this.posts = this.posts.filter((p) => p.id !== postId);
        },
    },
};
</script>
