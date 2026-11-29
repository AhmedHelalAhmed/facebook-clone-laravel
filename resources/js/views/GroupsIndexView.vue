<template>
    <div class="max-w-5xl mx-auto p-4 md:p-6 space-y-5">
        <!-- Header + Search Bar + Create Group Button -->
        <div class="sb-card p-5 space-y-4">
            <div class="flex flex-wrap items-center justify-between gap-3">
                <div>
                    <h1 class="text-xl font-extrabold text-slate-900 dark:text-white">🏛️ {{ $t('groups_title') }}</h1>
                    <p class="text-xs text-slate-500 mt-0.5">{{ $t('groups_subtitle') }}</p>
                </div>
                <button @click="showCreate = !showCreate" class="sb-btn-primary">
                    + {{ $t('create_group') }}
                </button>
            </div>

            <!-- Dedicated Groups Search Bar + Button -->
            <form @submit.prevent="fetchGroups" class="flex flex-col sm:flex-row gap-2">
                <input
                    v-model="searchQ"
                    type="text"
                    :placeholder="tr('Rechercher un Groupe (public ou privé)...', 'ابحث عن جروب (عام أو خاص) للانضمام أو طلب الولوج...', 'Search Groups (public or private)...')"
                    class="sb-input flex-1">
                <div class="flex gap-2">
                    <button type="submit" class="sb-btn-primary px-5 flex-1 sm:flex-initial">
                        🔍 {{ tr('Rechercher', 'بحث عن الجروبات', 'Search Groups') }}
                    </button>
                    <button v-if="searchQ" type="button" @click="searchQ = ''; fetchGroups()" class="sb-btn-outline px-3">✕</button>
                </div>
            </form>
        </div>

        <!-- Create Group Form -->
        <div v-if="showCreate" class="sb-card p-5 space-y-4">
            <h2 class="text-base font-extrabold text-blue-700 dark:text-blue-400">{{ $t('create_group') }}</h2>
            <div class="grid grid-cols-1 md:grid-cols-2 gap-3">
                <div>
                    <label class="block text-xs font-bold mb-1">{{ $t('group_name') }}</label>
                    <input v-model="form.name" type="text" class="sb-input">
                </div>
                <div>
                    <label class="block text-xs font-bold mb-1">{{ $t('group_privacy') }}</label>
                    <select v-model="form.privacy" class="sb-input">
                        <option value="public">{{ $t('group_public') }}</option>
                        <option value="private">{{ $t('group_private') }}</option>
                    </select>
                </div>
                <div class="md:col-span-2">
                    <label class="block text-xs font-bold mb-1">{{ $t('group_description') }}</label>
                    <textarea v-model="form.description" rows="3" class="sb-input"></textarea>
                </div>
                <div>
                    <label class="block text-xs font-bold mb-1">{{ $t('change_avatar') }}</label>
                    <input type="file" accept="image/*" @change="onAvatar" class="text-xs">
                </div>
                <div>
                    <label class="block text-xs font-bold mb-1">{{ $t('change_cover') }}</label>
                    <input type="file" accept="image/*" @change="onCover" class="text-xs">
                </div>
            </div>
            <div class="flex justify-end gap-2">
                <button @click="showCreate = false" class="sb-btn-outline">{{ $t('cancel') }}</button>
                <button @click="createGroup" :disabled="saving || !form.name.trim()" class="sb-btn-primary">
                    {{ saving ? $t('loading') : $t('create_group') }}
                </button>
            </div>
        </div>

        <!-- Tabs -->
        <div class="flex flex-wrap gap-2">
            <button @click="tab = 'discover'"
                    class="px-4 py-2 rounded-xl text-sm font-extrabold border transition"
                    :class="tab === 'discover' ? 'bg-blue-600 text-white border-blue-700' : 'bg-white dark:bg-slate-900 border-slate-200 dark:border-slate-700'">
                {{ $t('discover_groups') }} ({{ groups.length }})
            </button>
            <button @click="tab = 'joined'"
                    class="px-4 py-2 rounded-xl text-sm font-extrabold border transition"
                    :class="tab === 'joined' ? 'bg-blue-600 text-white border-blue-700' : 'bg-white dark:bg-slate-900 border-slate-200 dark:border-slate-700'">
                {{ $t('my_groups') }} ({{ joinedGroups.length }})
            </button>
        </div>

        <div v-if="loading" class="sb-card-subtle p-10 text-center text-blue-600 font-bold">{{ $t('loading') }}</div>

        <div v-else-if="displayedGroups.length === 0" class="sb-card-subtle p-10 text-center text-slate-500 font-semibold">
            {{ $t('no_groups') }}
        </div>

        <div v-else class="grid grid-cols-1 md:grid-cols-2 gap-4">
            <div v-for="g in displayedGroups" :key="g.id" class="sb-card-subtle overflow-hidden flex flex-col justify-between">
                <div>
                    <router-link :to="'/groups/' + g.id" class="block h-28 bg-gradient-to-r from-blue-700 via-emerald-700 to-slate-800 relative">
                        <img v-if="g.cover" :src="g.cover" class="w-full h-full object-cover">
                        <span class="absolute top-2.5 right-2.5 px-2.5 py-0.5 rounded-full text-xs font-extrabold bg-black/60 text-white">
                            {{ g.privacy === 'private' ? '🔒 ' + $t('group_private') : '🌍 ' + $t('group_public') }}
                        </span>
                    </router-link>

                    <div class="p-4 pt-0">
                        <div class="flex items-end justify-between -mt-8 mb-2">
                            <router-link :to="'/groups/' + g.id">
                                <img :src="$avatar(g.avatar, g.name)" class="w-16 h-16 rounded-2xl object-cover border-2 border-white dark:border-slate-900 shadow bg-white">
                            </router-link>
                            <span class="text-xs font-extrabold text-blue-700 dark:text-blue-300">
                                👥 {{ g.members_count || 0 }} {{ $t('members_label') }}
                            </span>
                        </div>

                        <router-link :to="'/groups/' + g.id" class="text-base font-extrabold hover:text-blue-600 block truncate">
                            {{ g.name }}
                        </router-link>
                        <p v-if="g.description" class="text-xs text-slate-600 dark:text-slate-300 mt-1 line-clamp-2">{{ g.description }}</p>
                    </div>
                </div>

                <!-- Direct Join / Request Access + Open Group Buttons -->
                <div class="px-4 pb-4 pt-2 flex items-center gap-2 border-t border-slate-100 dark:border-slate-800">
                    <button
                        v-if="g.membership_status === 'none'"
                        @click="joinGroup(g)"
                        class="sb-btn-primary flex-1 text-xs py-2">
                        {{ g.privacy === 'private' ? ('🔑 ' + tr('Demander l\'accès', 'طلب الولوج للجروب', 'Request Access')) : ('➕ ' + $t('join_group')) }}
                    </button>
                    <button
                        v-else-if="g.membership_status === 'pending'"
                        @click="leaveGroup(g)"
                        class="sb-btn-outline flex-1 text-xs py-2">
                        ⏳ {{ tr('Demande envoyée (Annuler)', 'تم إرسال طلب الولوج (إلغاء)', 'Request Sent (Cancel)') }}
                    </button>
                    <router-link
                        v-else
                        :to="'/groups/' + g.id"
                        class="sb-btn-outline flex-1 text-xs py-2 text-center">
                        ✓ {{ tr('Membre ✓', 'عضو بالجروب ✓', 'Joined ✓') }}
                    </router-link>

                    <router-link :to="'/groups/' + g.id" class="sb-btn-outline text-xs py-2 px-3.5 shrink-0">
                        {{ tr('Ouvrir →', 'فتح الجروب →', 'Open →') }}
                    </router-link>
                </div>
            </div>
        </div>
    </div>
</template>

<script>
import { mapGetters } from 'vuex';
import { compressImageToDataUrl } from '../utils/media';

export default {
    name: 'GroupsIndexView',
    data() {
        return {
            groups: [],
            searchQ: '',
            loading: true,
            tab: 'discover',
            showCreate: false,
            saving: false,
            form: { name: '', privacy: 'public', description: '', avatar: null, cover: null },
        };
    },
    computed: {
        ...mapGetters(['locale']),
        joinedGroups() {
            return this.groups.filter((g) => g.membership_status === 'approved');
        },
        displayedGroups() {
            return this.tab === 'joined' ? this.joinedGroups : this.groups;
        },
    },
    mounted() {
        this.fetchGroups();
    },
    methods: {
        tr(fr, ar, en) {
            if (this.locale === 'ar') return ar;
            if (this.locale === 'en') return en;
            return fr;
        },
        async fetchGroups() {
            this.loading = true;
            try {
                const { data } = await axios.get('/api/groups', { params: { q: this.searchQ.trim() } });
                this.groups = data.groups || [];
            } finally {
                this.loading = false;
            }
        },
        async onAvatar(e) {
            const file = e.target.files && e.target.files[0];
            if (file) this.form.avatar = await compressImageToDataUrl(file, 500, 0.85);
        },
        async onCover(e) {
            const file = e.target.files && e.target.files[0];
            if (file) this.form.cover = await compressImageToDataUrl(file, 1400, 0.82);
        },
        async createGroup() {
            if (!this.form.name.trim()) return;
            this.saving = true;
            try {
                const { data } = await axios.post('/api/groups', this.form);
                this.groups.unshift(data.group);
                this.$store.dispatch('fetchMe');
                this.showCreate = false;
                this.$router.push('/groups/' + data.group.id);
            } finally {
                this.saving = false;
            }
        },
        async joinGroup(group) {
            try {
                const { data } = await axios.post('/api/groups/' + group.id + '/join');
                group.membership_status = data.membership_status;
                group.members_count = data.members_count;
                this.$store.dispatch('fetchMe');
                this.$store.dispatch('showToast', data.membership_status === 'pending'
                    ? this.tr('Demande d\'accès envoyée !', 'تم إرسال طلب الولوج إلى إدارة الجروب!', 'Access request sent!')
                    : this.tr('Groupe rejoint !', 'تم الانضمام للجروب!', 'Joined group!'));
            } catch (err) {
                const msg = (err.response && err.response.data && err.response.data.message) || 'Error';
                this.$store.dispatch('showToast', msg);
            }
        },
        async leaveGroup(group) {
            const { data } = await axios.post('/api/groups/' + group.id + '/leave');
            group.membership_status = data.membership_status;
            group.members_count = data.members_count;
            this.$store.dispatch('fetchMe');
        },
    },
};
</script>
