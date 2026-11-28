<template>
    <div class="flex flex-col items-center px-3 md:px-6 py-6">
        <div v-if="loading" class="sb-card-subtle w-full max-w-2xl p-8 text-center font-extrabold text-blue-600">
            {{ $t('loading') }}
        </div>
        <Post
            v-else-if="post"
            :post="post"
            :default-open-comments="true"
            @post-deleted="$router.push('/')" />
        <div v-else class="sb-card-subtle w-full max-w-2xl p-8 text-center font-bold text-slate-500">
            {{ $t('no_results') }}
        </div>
    </div>
</template>

<script>
import Post from '../components/Post';

export default {
    name: 'SinglePostView',
    components: { Post },
    data() {
        return {
            post: null,
            loading: true,
        };
    },
    async mounted() {
        try {
            const { data } = await axios.get(`/api/posts/${this.$route.params.postId}`);
            this.post = data.post;
        } catch (e) {
        } finally {
            this.loading = false;
        }
    },
};
</script>
