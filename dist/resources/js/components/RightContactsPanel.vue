<template>
    <aside class="w-68 bg-white dark:bg-slate-900 p-4 border-s-2 border-blue-400 dark:border-blue-800 flex-col overflow-y-auto">
        <div class="flex items-center justify-between mb-3 pb-2 border-b-2 border-blue-100 dark:border-slate-800">
            <h3 class="text-xs font-extrabold uppercase tracking-wider text-blue-700 dark:text-blue-400">
                {{ $t('contacts_title') }}
            </h3>
            <span class="text-xs font-bold text-slate-500">{{ friendsPresence.length }}</span>
        </div>

        <div v-if="friendsPresence.length === 0" class="text-xs text-slate-500 dark:text-slate-400 py-4 text-center">
            {{ $t('no_friends_yet') }}
        </div>

        <div v-else class="space-y-2">
            <router-link
                v-for="friend in friendsPresence"
                :key="friend.id"
                :to="'/messages/' + friend.id"
                class="flex items-center justify-between gap-2.5 p-2.5 rounded-xl border-2 border-blue-100 dark:border-slate-800 hover:border-blue-500 hover:bg-blue-50/50 dark:hover:bg-slate-800 transition">
                <div class="flex items-center gap-2.5 min-w-0">
                    <div class="relative shrink-0">
                        <img :src="$avatar(friend.avatar, friend.name)" class="w-9 h-9 rounded-full object-cover border-2 border-blue-400">
                        <span
                            class="absolute bottom-0 right-0 w-3 h-3 rounded-full border-2 border-white dark:border-slate-900"
                            :class="friend.is_online ? 'bg-green-500' : 'bg-slate-400'"></span>
                    </div>
                    <div class="min-w-0">
                        <p class="text-xs font-extrabold text-slate-900 dark:text-slate-100 truncate">{{ friend.name }}</p>
                        <p class="text-[11px] font-semibold" :class="friend.is_online ? 'text-green-600 dark:text-green-400' : 'text-slate-400'">
                            {{ friend.is_online ? $t('online') : $t('offline') }}
                        </p>
                    </div>
                </div>
            </router-link>
        </div>
    </aside>
</template>

<script>
import { mapGetters } from 'vuex';

export default {
    name: 'RightContactsPanel',
    computed: {
        ...mapGetters(['friendsPresence']),
    },
};
</script>
