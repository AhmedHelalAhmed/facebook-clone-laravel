<template>
    <div class="flex flex-col items-center px-3 md:px-6 py-5 space-y-5">
        <NewPost @post-created="prependPost" />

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
