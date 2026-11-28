<template>
    <header class="bg-white h-16 flex px-4 md:px-6 items-center justify-between border-t-4 border-t-blue-600 border-b-2 border-b-blue-500 shadow-sm z-30">
        <!-- Left: SETIFBOOK Logo + Search -->
        <div class="flex items-center space-x-3 md:w-1/3">
            <router-link to="/" class="flex items-center shrink-0">
                <img src="/images/setifbook-logo.svg" alt="SETIFBOOK" class="h-10">
            </router-link>

            <div class="relative hidden sm:block">
                <div class="absolute inset-y-0 left-0 pl-3 flex items-center pointer-events-none text-blue-600">
                    <svg viewBox="0 0 24 24" class="fill-current w-4 h-4">
                        <path fill-rule="evenodd"
                              d="M20.2 18.1l-1.4 1.3-5.5-5.2 1.4-1.3 5.5 5.2zM7.5 12c-2.7 0-4.9-2.1-4.9-4.6s2.2-4.6 4.9-4.6 4.9 2.1 4.9 4.6S10.2 12 7.5 12zM7.5.8C3.7.8.7 3.7.7 7.3s3.1 6.5 6.8 6.5c3.8 0 6.8-2.9 6.8-6.5S11.3.8 7.5.8z"
                              clip-rule="evenodd"/>
                    </svg>
                </div>
                <input type="text" name="search"
                       placeholder="Search SETIFBOOK..."
                       class="rounded-full w-48 lg:w-60 bg-blue-50/70 border-2 border-blue-300 focus:border-blue-600 focus:bg-white h-9 focus:outline-none text-sm pl-9 pr-3 text-gray-800 placeholder-blue-400 transition">
            </div>
        </div>

        <!-- Center: Main Navigation Tabs -->
        <div class="flex justify-center items-center h-full space-x-2 md:w-1/3">
            <router-link
                to="/"
                exact
                class="px-5 h-11 rounded-xl flex items-center space-x-2 font-bold text-sm transition border-2"
                :class="$route.path === '/' ? 'bg-blue-600 text-white border-blue-700 shadow-sm' : 'text-blue-700 bg-blue-50/60 border-blue-200 hover:border-blue-500 hover:bg-blue-100'">
                <svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 24 24" class="fill-current w-5 h-5">
                    <path d="M22.6 11l-9.9-9c-.4-.4-1.1-.4-1.5 0l-9.9 9c-.3.3-.5.8-.3 1.2.2.5.6.8 1.1.8h1.6v9c0 .4.3.6.6.6h5.4c.4 0 .6-.3.6-.6v-5.5h3.2V22c0 .4.3.6.6.6h5.4c.4 0 .6-.3.6-.6v-9h1.6c.5 0 .9-.3 1.1-.7.3-.5.2-1-.2-1.3zm-2.5-8h-4.3l5 4.5V3.6c0-.3-.3-.6-.7-.6z"/>
                </svg>
                <span class="hidden lg:inline">Home</span>
            </router-link>

            <router-link
                :to="profileLink"
                class="px-5 h-11 rounded-xl flex items-center space-x-2 font-bold text-sm transition border-2"
                :class="$route.path.startsWith('/users/') ? 'bg-blue-600 text-white border-blue-700 shadow-sm' : 'text-blue-700 bg-blue-50/60 border-blue-200 hover:border-blue-500 hover:bg-blue-100'">
                <img src="https://cdn.pixabay.com/photo/2014/07/09/10/04/man-388104_960_720.jpg"
                     alt="profile image" class="w-6 h-6 object-cover rounded-full border-2 border-blue-400">
                <span class="hidden lg:inline">Profile</span>
            </router-link>
        </div>

        <!-- Right: User Pill & Logout -->
        <div class="flex items-center justify-end space-x-2.5 md:w-1/3">
            <router-link
                v-if="authUser"
                :to="profileLink"
                class="hidden sm:flex items-center space-x-2 px-3 py-1.5 rounded-full bg-blue-50 border-2 border-blue-400 hover:border-blue-600 transition">
                <img src="https://cdn.pixabay.com/photo/2014/07/09/10/04/man-388104_960_720.jpg"
                     alt="user avatar" class="w-7 h-7 object-cover rounded-full border-2 border-blue-500">
                <span class="text-xs font-extrabold text-blue-900 truncate max-w-[110px]">
                    {{ authUser.data.attributes.name }}
                </span>
            </router-link>

            <button
                @click="logout"
                title="Log Out"
                class="px-3 py-1.5 rounded-xl bg-white border-2 border-blue-500 text-blue-700 hover:bg-blue-600 hover:text-white text-xs font-extrabold transition flex items-center space-x-1">
                <span>Logout</span>
            </button>
        </div>
    </header>
</template>

<script>
import {mapGetters} from 'vuex';

export default {
    name: "Nav",
    computed: {
        ...mapGetters({
            authUser: 'authUser'
        }),
        profileLink: function () {
            if (!this.authUser) {
                return '/';
            }
            return '/users/' + this.authUser.data.user_id;
        }
    },
    methods: {
        logout() {
            axios.post('/logout')
                .finally(() => {
                    window.location.href = '/login';
                });
        }
    }
}
</script>
