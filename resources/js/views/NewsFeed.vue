<template>
    <div class="flex flex-col items-center px-4 py-6">
        <new-post @post-created="prependPost"></new-post>

        <div v-if="loading" class="mt-6 w-full max-w-2xl p-6 rounded-2xl bg-white border-2 border-blue-300 text-center text-blue-700 font-bold">
            Loading SETIFBOOK feed...
        </div>

        <template v-else>
            <post v-for="post in posts" :post="post" :key="post.data.post_id"></post>

            <div v-if="!posts || posts.length === 0" class="mt-6 w-full max-w-2xl p-8 rounded-2xl bg-white border-2 border-blue-400 shadow-sm text-center">
                <img src="/favicon.svg" alt="SETIFBOOK" class="w-12 h-12 mx-auto mb-3">
                <h3 class="text-lg font-extrabold text-slate-900">Welcome to SETIFBOOK!</h3>
                <p class="text-sm text-gray-600 mt-1">No posts yet &mdash; write your first update in the box above.</p>
            </div>
        </template>
    </div>
</template>

<script>
import NewPost from "../components/NewPost";
import Post from "../components/Post";

export default {
    name: "NewsFeed",
    components: {
        NewPost,
        Post,
    },
    data: () => {
        return {
            posts: [],
            loading: true,
        }
    },
    mounted() {
        axios.get('/api/posts')
            .then(response => {
                this.posts = response.data.data || [];
                this.loading = false;
            }).catch(() => {
                console.log('Unable to fetch posts');
                this.loading = false;
            });
    },
    methods: {
        prependPost(newPost) {
            this.posts.unshift(newPost);
        }
    }
}
</script>
