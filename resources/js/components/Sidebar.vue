<template>
    <aside class="w-72 bg-white p-5 border-r-2 border-blue-400 flex flex-col justify-between overflow-y-auto">
        <div class="space-y-4">
            <!-- Branded Profile Card -->
            <div class="p-4 rounded-2xl bg-gradient-to-br from-blue-50 to-white border-2 border-blue-400 shadow-sm">
                <div class="flex items-center space-x-3">
                    <img src="https://cdn.pixabay.com/photo/2014/07/09/10/04/man-388104_960_720.jpg"
                         alt="User avatar"
                         class="w-12 h-12 rounded-full object-cover border-2 border-blue-600 shadow-sm">
                    <div class="min-w-0">
                        <p class="text-sm font-extrabold text-slate-900 truncate">
                            {{ authUser ? authUser.data.attributes.name : 'SETIFBOOK Member' }}
                        </p>
                        <span class="inline-block mt-0.5 px-2 py-0.5 text-[11px] font-bold text-blue-700 bg-blue-100 border border-blue-300 rounded-full">
                            Online
                        </span>
                    </div>
                </div>
            </div>

            <!-- Navigation Links Framed in Blue -->
            <nav class="space-y-2.5">
                <router-link
                    to="/"
                    exact
                    class="flex items-center space-x-3 px-4 py-3 rounded-xl font-bold text-sm border-2 transition"
                    :class="$route.path === '/' ? 'bg-blue-600 text-white border-blue-700 shadow-sm' : 'bg-white text-slate-700 border-blue-200 hover:border-blue-500 hover:bg-blue-50'">
                    <span class="w-2.5 h-2.5 rounded-full" :class="$route.path === '/' ? 'bg-white' : 'bg-blue-500'"></span>
                    <span>News Feed</span>
                </router-link>

                <router-link
                    :to="profileLink"
                    class="flex items-center space-x-3 px-4 py-3 rounded-xl font-bold text-sm border-2 transition"
                    :class="$route.path.startsWith('/users/') ? 'bg-blue-600 text-white border-blue-700 shadow-sm' : 'bg-white text-slate-700 border-blue-200 hover:border-blue-500 hover:bg-blue-50'">
                    <span class="w-2.5 h-2.5 rounded-full" :class="$route.path.startsWith('/users/') ? 'bg-white' : 'bg-blue-500'"></span>
                    <span>My Profile</span>
                </router-link>
            </nav>

            <!-- Community Card -->
            <div class="p-4 rounded-2xl bg-blue-50/80 border-2 border-blue-300">
                <div class="flex items-center space-x-2 mb-1.5">
                    <img src="/favicon.svg" alt="SETIFBOOK" class="w-5 h-5">
                    <h3 class="text-xs font-extrabold uppercase tracking-wider text-blue-800">SETIFBOOK Community</h3>
                </div>
                <p class="text-xs text-slate-600 leading-relaxed">
                    Share thoughts, photos, and moments with friends across Sétif and beyond.
                </p>
            </div>
        </div>

        <div class="pt-4 border-t-2 border-blue-100 text-[11px] font-semibold text-blue-800/60">
            SETIFBOOK &copy; 2026
        </div>
    </aside>
</template>

<script>
import {mapGetters} from 'vuex';

export default {
    name: "Sidebar",
    computed: {
        ...mapGetters({
            authUser: 'authUser'
        }),
        profileLink() {
            if (!this.authUser) {
                return '/';
            }
            return '/users/' + this.authUser.data.user_id;
        }
    }
}
</script>
