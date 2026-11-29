<template>
    <div class="flex flex-col items-center px-4 py-6">
        <!-- Profile Header Framed in Blue -->
        <div class="w-full max-w-3xl bg-white rounded-2xl border-2 border-blue-500 shadow-md overflow-hidden mb-6">
            <div class="relative h-56 bg-gradient-to-r from-blue-700 via-blue-600 to-blue-500 overflow-hidden border-b-2 border-blue-500">
                <img
                    class="object-cover w-full h-full opacity-80"
                    src="https://images.unsplash.com/photo-1641566956210-3e4070983356?ixlib=rb-1.2.1&ixid=MnwxMjA3fDB8MHxwaG90by1wYWdlfHx8fGVufDB8fHx8&auto=format&fit=crop&w=1470&q=80"
                    alt="user background image">
            </div>

            <div class="px-6 pb-5 pt-3 flex flex-col sm:flex-row sm:items-end justify-between gap-4 relative">
                <div class="flex items-end space-x-4 -mt-14">
                    <img src="https://cdn.pixabay.com/photo/2014/07/09/10/04/man-388104_960_720.jpg"
                         alt="user profile image"
                         class="w-28 h-28 object-cover border-4 border-blue-500 bg-white rounded-full shadow-lg">
                    <div class="pb-1">
                        <p v-if="userStatus === 'loading'" class="text-sm font-bold text-blue-600">Loading user...</p>
                        <h1 v-else class="text-2xl font-extrabold text-slate-900">
                            {{ user ? user.data.attributes.name : 'Not Found' }}
                        </h1>
                        <span class="text-xs font-bold text-blue-600">SETIFBOOK Profile</span>
                    </div>
                </div>

                <div>
                    <button class="px-5 py-2 rounded-xl font-extrabold text-sm text-white bg-blue-600 border-2 border-blue-700 hover:bg-blue-700 shadow-sm transition">
                        + Add Friend
                    </button>
                </div>
            </div>
        </div>

        <div v-if="postsLoading" class="w-full max-w-2xl p-6 rounded-2xl bg-white border-2 border-blue-300 text-center text-blue-700 font-bold">
            Loading posts...
        </div>
        <post v-else v-for="post in posts" :post="post" :key="post.data.post_id"></post>
        <div v-if="!postsLoading && (!posts || posts.length < 1)" class="w-full max-w-2xl p-8 rounded-2xl bg-white border-2 border-blue-400 text-center text-gray-600 font-semibold">
            No posts found yet on this SETIFBOOK profile.
        </div>
    </div>
</template>

<script>
import Post from "../../components/Post";
import {mapGetters} from "vuex";

export default {
    name: "Show",
    components: {
        Post,
    },
    data: () => {
        return {
            posts: null,
            postsLoading: true,
        }
    },
    mounted() {
        this.$store.dispatch('fetchUser', this.$route.params.userId);

        axios.get('/api/users/' + this.$route.params.userId + '/posts')
            .then(response => {
                this.posts = response.data.data;
            })
            .catch(() => {
                console.log('Unable to fetch posts');
            })
            .finally(() => {
                this.postsLoading = false;
            });
    },
    computed: {
        ...mapGetters({user: 'user', userStatus: 'userStatus'})
    }
}
</script>
