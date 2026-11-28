<template>
    <div class="bg-white rounded-2xl border-2 border-blue-500 shadow-md w-full max-w-2xl overflow-hidden">
        <div class="bg-blue-50 px-4 py-2 border-b-2 border-blue-200 flex items-center justify-between">
            <span class="text-xs font-extrabold uppercase tracking-wider text-blue-700">Create Post</span>
            <span class="text-[11px] font-bold text-blue-500">SETIFBOOK Feed</span>
        </div>

        <div class="p-4 flex items-center space-x-3">
            <img src="https://cdn.pixabay.com/photo/2014/07/09/10/04/man-388104_960_720.jpg"
                 alt="profile image for user"
                 class="w-10 h-10 object-cover rounded-full border-2 border-blue-500 shrink-0">

            <input
                v-model="postMessage"
                @keyup.enter="submitPost"
                type="text"
                name="body"
                class="flex-1 px-4 h-11 bg-blue-50/50 border-2 border-blue-300 focus:border-blue-600 focus:bg-white rounded-full focus:outline-none text-sm text-gray-800 placeholder-gray-400 transition"
                placeholder="What's on your mind on SETIFBOOK?">

            <button
                @click="submitPost"
                :disabled="submitting || !postMessage.trim()"
                class="px-5 h-11 rounded-full font-extrabold text-sm text-white bg-blue-600 border-2 border-blue-700 hover:bg-blue-700 disabled:opacity-50 transition shrink-0">
                {{ submitting ? '...' : 'Post' }}
            </button>
        </div>
    </div>
</template>

<script>
export default {
    name: "NewPost",
    data() {
        return {
            postMessage: '',
            submitting: false,
        };
    },
    methods: {
        submitPost() {
            const body = this.postMessage.trim();
            if (!body || this.submitting) {
                return;
            }
            this.submitting = true;
            axios.post('/api/posts', {
                data: {
                    type: 'posts',
                    attributes: {
                        body: body,
                    }
                }
            }).then(response => {
                this.postMessage = '';
                this.$emit('post-created', response.data);
            }).catch(() => {
                console.log('Unable to create post');
            }).finally(() => {
                this.submitting = false;
            });
        }
    }
}
</script>
