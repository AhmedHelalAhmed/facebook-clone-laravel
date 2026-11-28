<template>
    <div class="max-w-4xl mx-auto px-3 md:px-6 py-6 space-y-6">
        <div class="sb-card p-5 flex flex-wrap items-center justify-between gap-3">
            <h1 class="text-xl font-extrabold text-blue-700 dark:text-blue-300">{{ $t('groups_title') }}</h1>
            <button @click="showCreateModal = true" class="sb-btn-primary">
                ➕ {{ $t('create_group') }}
            </button>
        </div>

        <div v-if="loading" class="sb-card-subtle p-8 text-center font-extrabold text-blue-600">{{ $t('loading') }}</div>

        <div v-else-if="groups.length === 0" class="sb-card-subtle p-8 text-center text-sm font-bold text-slate-500">
            {{ $t('no_groups') }}
        </div>

        <div v-else class="grid grid-cols-1 sm:grid-cols-2 gap-4">
            <div
                v-for="group in groups"
                :key="group.id"
                class="sb-card-subtle overflow-hidden flex flex-col justify-between">
                <div>
                    <div class="h-24 bg-gradient-to-r from-blue-800 to-blue-500 overflow-hidden">
                        <img v-if="group.cover" :src="group.cover" class="w-full h-full object-cover">
                    </div>
                    <div class="p-4 -mt-8 flex items-end gap-3">
                        <router-link :to="'/groups/' + group.id">
                            <img :src="$avatar(group.avatar, group.name)" class="w-16 h-16 rounded-2xl object-cover border-4 border-white dark:border-slate-900 shadow">
                        </router-link>
                        <div class="min-w-0 pb-1">
                            <router-link :to="'/groups/' + group.id" class="text-base font-extrabold hover:text-blue-600 truncate block">
                                {{ group.name }}
                            </router-link>
                            <p class="text-xs font-bold text-blue-600 dark:text-blue-400">
                                {{ group.privacy === 'private' ? '🔒 ' + $t('group_private') : '🌍 ' + $t('group_public') }}
                                · {{ $t('members_count', { count: group.members_count }) }}
                            </p>
                        </div>
                    </div>
                    <p v-if="group.description" class="px-4 pb-3 text-xs text-slate-600 dark:text-slate-300 line-clamp-2">
                        {{ group.description }}
                    </p>
                </div>

                <div class="px-4 py-3 border-t-2 border-blue-100 dark:border-slate-800 flex items-center justify-between gap-2">
                    <router-link :to="'/groups/' + group.id" class="sb-btn-outline text-xs py-1.5 px-3">
                        {{ $t('groups_title') }}
                    </router-link>

                    <button
                        v-if="!group.membership_status"
                        @click="joinGroup(group)"
                        class="sb-btn-primary text-xs py-1.5 px-3">
                        {{ group.privacy === 'private' ? $t('request_join_group') : $t('join_group') }}
                    </button>
                    <span v-else-if="group.membership_status === 'pending'" class="text-xs font-extrabold text-amber-600">
                        ⏳ {{ $t('pending_approval') }}
                    </span>
                </div>
            </div>
        </div>

        <!-- Create Group Modal -->
        <div v-if="showCreateModal" class="fixed inset-0 bg-slate-900/60 z-50 flex items-center justify-center p-4">
            <div class="sb-card w-full max-w-lg overflow-hidden">
                <div class="bg-blue-600 px-5 py-3.5 flex items-center justify-between text-white">
                    <h3 class="font-extrabold">{{ $t('create_group') }}</h3>
                    <button @click="showCreateModal = false" class="text-xl font-bold">&times;</button>
                </div>

                <form @submit.prevent="createGroup" class="p-5 space-y-4">
                    <div>
                        <label class="block text-xs font-extrabold mb-1">{{ $t('group_name') }}</label>
                        <input v-model="form.name" type="text" required class="sb-input">
                    </div>
                    <div>
                        <label class="block text-xs font-extrabold mb-1">{{ $t('group_privacy') }}</label>
                        <select v-model="form.privacy" class="sb-input">
                            <option value="public">🌍 {{ $t('group_public') }}</option>
                            <option value="private">🔒 {{ $t('group_private') }}</option>
                        </select>
                    </div>
                    <div>
                        <label class="block text-xs font-extrabold mb-1">{{ $t('group_description') }}</label>
                        <textarea v-model="form.description" rows="3" class="sb-input resize-none"></textarea>
                    </div>
                    <div class="flex flex-wrap gap-3">
                        <label class="sb-btn-outline text-xs cursor-pointer">
                            📷 {{ $t('change_avatar') }}
                            <input type="file" accept="image/*" class="hidden" @change="pickAvatar">
                        </label>
                        <label class="sb-btn-outline text-xs cursor-pointer">
                            🖼️ {{ $t('change_cover') }}
                            <input type="file" accept="image/*" class="hidden" @change="pickCover">
                        </label>
                    </div>
                    <div class="flex justify-end gap-2 pt-3 border-t-2 border-blue-100 dark:border-slate-800">
                        <button type="button" @click="showCreateModal = false" class="sb-btn-outline">{{ $t('cancel') }}</button>
                        <button type="submit" :disabled="submitting" class="sb-btn-primary">{{ $t('create_group') }}</button>
                    </div>
                </form>
            </div>
        </div>
    </div>
</template>

<script>
import { compressImageToDataUrl } from '../utils/media';

export default {
    name: 'GroupsIndexView',
    data() {
        return {
            groups: [],
            loading: true,
            showCreateModal: false,
            submitting: false,
            form: { name: '', privacy: 'public', description: '', avatar: null, cover: null },
        };
    },
    mounted() {
        this.loadGroups();
    },
    methods: {
        async loadGroups() {
            this.loading = true;
            try {
                const { data } = await axios.get('/api/groups');
                this.groups = data.groups || [];
            } catch (e) {
            } finally {
                this.loading = false;
            }
        },
        async pickAvatar(e) {
            const f = e.target.files && e.target.files[0];
            if (f) this.form.avatar = await compressImageToDataUrl(f, 500, 0.85);
        },
        async pickCover(e) {
            const f = e.target.files && e.target.files[0];
            if (f) this.form.cover = await compressImageToDataUrl(f, 1400, 0.82);
        },
        async createGroup() {
            this.submitting = true;
            try {
                const { data } = await axios.post('/api/groups', this.form);
                this.showCreateModal = false;
                await this.$store.dispatch('fetchMe');
                this.$router.push('/groups/' + data.group.id);
            } catch (e) {
            } finally {
                this.submitting = false;
            }
        },
        async joinGroup(group) {
            const { data } = await axios.post(`/api/groups/${group.id}/join`);
            group.membership_status = data.membership_status;
            group.members_count = data.members_count;
            this.$store.dispatch('fetchMe');
        },
    },
};
</script>
