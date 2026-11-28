<template>
    <article class="bg-white rounded-2xl border-2 border-blue-400 hover:border-blue-600 shadow-md w-full max-w-2xl mt-5 overflow-hidden transition">
        <div class="flex flex-col p-5">
            <div class="flex items-center justify-between">
                <div class="flex items-center space-x-3">
                    <router-link :to="'/users/' + post.data.attributes.posted_by.data.user_id">
                        <img src="https://cdn.pixabay.com/photo/2014/07/09/10/04/man-388104_960_720.jpg"
                             alt="profile image for user"
                             class="w-10 h-10 object-cover rounded-full border-2 border-blue-500">
                    </router-link>
                    <div>
                        <router-link
                            :to="'/users/' + post.data.attributes.posted_by.data.user_id"
                            class="text-sm font-extrabold text-slate-900 hover:text-blue-600 transition">
                            {{ post.data.attributes.posted_by.data.attributes.name }}
                        </router-link>
                        <div class="text-xs font-semibold text-blue-600/80">{{ post.data.attributes.posted_at }}</div>
                    </div>
                </div>

                <span class="px-2.5 py-0.5 rounded-full text-[11px] font-bold bg-blue-50 text-blue-700 border border-blue-300">
                    SETIFBOOK
                </span>
            </div>

            <div class="mt-4 text-gray-800 text-base leading-relaxed">
                <p>{{ post.data.attributes.body }}</p>
            </div>
        </div>

        <div class="w-full border-y-2 border-blue-100" v-if="post.data.attributes.image">
            <img :src="post.data.attributes.image" alt="post image" class="w-full max-h-96 object-cover">
        </div>

        <div class="px-5 py-2.5 flex justify-between items-center text-gray-600 text-xs font-bold bg-blue-50/40 border-t-2 border-blue-100">
            <div class="flex items-center space-x-1.5 text-blue-700">
                <span class="inline-flex items-center justify-center w-5 h-5 rounded-full bg-blue-600 text-white">
                    <svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 24 24" class="fill-current w-3 h-3">
                        <path d="M20.8 15.6c.4-.5.6-1.1.6-1.7 0-.6-.3-1.1-.5-1.4.3-.7.4-1.7-.5-2.6-.7-.6-1.8-.9-3.4-.8-1.1.1-2 .3-2.1.3-.2 0-.4.1-.7.1 0-.3 0-.9.5-2.4.6-1.8.6-3.1-.1-4.1-.7-1-1.8-1-2.1-1-.3 0-.6.1-.8.4-.5.5-.4 1.5-.4 2-.4 1.5-2 5.1-3.3 6.1l-.1.1c-.4.4-.6.8-.8 1.2-.2-.1-.5-.2-.8-.2H3.7c-1 0-1.7.8-1.7 1.7v6.8c0 1 .8 1.7 1.7 1.7h2.5c.4 0 .7-.1 1-.3l1 .1c.2 0 2.8.4 5.6.3.5 0 1 .1 1.4.1.7 0 1.4-.1 1.9-.2 1.3-.3 2.2-.8 2.6-1.6.3-.6.3-1.2.3-1.6.8-.8 1-1.6.9-2.2.1-.3 0-.6-.1-.8z"/>
                    </svg>
                </span>
                <span>{{ liked ? 139 : 138 }} Likes</span>
            </div>

            <div>
                <span>12 Comments</span>
            </div>
        </div>

        <div class="grid grid-cols-2 gap-2 p-3 border-t-2 border-blue-200 bg-white">
            <button
                @click="liked = !liked"
                class="flex items-center justify-center py-2 rounded-xl text-sm font-bold border-2 transition"
                :class="liked ? 'bg-blue-600 text-white border-blue-700' : 'text-blue-700 bg-blue-50/50 border-blue-200 hover:border-blue-500 hover:bg-blue-100'">
                <svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 24 24" class="fill-current w-4 h-4">
                    <path d="M20.8 15.6c.4-.5.6-1.1.6-1.7 0-.6-.3-1.1-.5-1.4.3-.7.4-1.7-.5-2.6-.7-.6-1.8-.9-3.4-.8-1.1.1-2 .3-2.1.3-.2 0-.4.1-.7.1 0-.3 0-.9.5-2.4.6-1.8.6-3.1-.1-4.1-.7-1-1.8-1-2.1-1-.3 0-.6.1-.8.4-.5.5-.4 1.5-.4 2-.4 1.5-2 5.1-3.3 6.1l-.1.1c-.4.4-.6.8-.8 1.2-.2-.1-.5-.2-.8-.2H3.7c-1 0-1.7.8-1.7 1.7v6.8c0 1 .8 1.7 1.7 1.7h2.5c.4 0 .7-.1 1-.3l1 .1c.2 0 2.8.4 5.6.3.5 0 1 .1 1.4.1.7 0 1.4-.1 1.9-.2 1.3-.3 2.2-.8 2.6-1.6.3-.6.3-1.2.3-1.6.8-.8 1-1.6.9-2.2.1-.3 0-.6-.1-.8z"/>
                </svg>
                <span class="ml-2">{{ liked ? 'Liked' : 'Like' }}</span>
            </button>

            <button class="flex items-center justify-center py-2 rounded-xl text-sm font-bold text-blue-700 bg-blue-50/50 border-2 border-blue-200 hover:border-blue-500 hover:bg-blue-100 transition">
                <svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 24 24" class="fill-current w-4 h-4">
                    <path d="M20.3 2H3.7C2 2 .6 3.4.6 5.2v10.1c0 1.7 1.4 3.1 3.1 3.1V23l6.6-4.6h9.9c1.7 0 3.1-1.4 3.1-3.1V5.2c.1-1.8-1.3-3.2-3-3.2zm1.8 13.3c0 1-.8 1.8-1.8 1.8H9.9L5 20.4V17H3.7c-1 0-1.8-.8-1.8-1.8v-10c0-1 .8-1.8 1.8-1.8h16.5c1 0 1.8.8 1.8 1.8v10.1z"/>
                </svg>
                <span class="ml-2">Comment</span>
            </button>
        </div>
    </article>
</template>

<script>
export default {
    name: "Post",
    props: ['post'],
    data() {
        return {
            liked: false,
        };
    }
}
</script>
