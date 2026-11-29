<template>
    <DashboardShell
        :title="group ? group.name : $t('group_admin_title')"
        badge="GROUP ADMIN · LEVEL 4"
        :items="navItems"
        :back-link="'/groups/' + groupId"
        :back-label="tr('Voir le Groupe', 'عرض المجموعة', 'View Group')">

        <div v-if="forbidden" class="sb-card p-8 text-center space-y-3">
            <p class="text-lg font-extrabold text-red-600">⛔ 403 — {{ tr('Accès réservé aux administrateurs du groupe.', 'صلاحية خاصة بمشرفي المجموعة فقط.', 'Restricted to Group Admins & Moderators.') }}</p>
            <router-link :to="'/groups/' + groupId" class="sb-btn-primary inline-block">← Back</router-link>
        </div>

        <template v-else-if="group">
            <!-- 1. OVERVIEW (/groups/:groupId/manage) -->
            <div v-if="section === 'overview'" class="space-y-5">
                <div class="grid grid-cols-2 sm:grid-cols-3 xl:grid-cols-6 gap-3">
                    <div class="sb-card-subtle p-4">
                        <p class="text-xs font-bold text-slate-500">Members</p>
                        <p class="text-2xl font-extrabold text-blue-700 dark:text-blue-300">{{ stats.members || 0 }}</p>
                    </div>
                    <div class="sb-card-subtle p-4">
                        <p class="text-xs font-bold text-slate-500">Approved Posts</p>
                        <p class="text-2xl font-extrabold text-blue-700 dark:text-blue-300">{{ stats.posts || 0 }}</p>
                    </div>
                    <div class="sb-card-subtle p-4">
                        <p class="text-xs font-bold text-slate-500">Pending Posts</p>
                        <p class="text-2xl font-extrabold text-amber-600">{{ stats.pending_posts || 0 }}</p>
                    </div>
                    <div class="sb-card-subtle p-4">
                        <p class="text-xs font-bold text-slate-500">Comments</p>
                        <p class="text-2xl font-extrabold text-blue-700 dark:text-blue-300">{{ stats.comments || 0 }}</p>
                    </div>
                    <div class="sb-card-subtle p-4">
                        <p class="text-xs font-bold text-slate-500">Join Requests</p>
                        <p class="text-2xl font-extrabold text-red-600">{{ stats.join_requests || 0 }}</p>
                    </div>
                    <div class="sb-card-subtle p-4">
                        <p class="text-xs font-bold text-slate-500">Group Reports</p>
                        <p class="text-2xl font-extrabold text-red-600">{{ stats.open_reports || 0 }}</p>
                    </div>
                </div>

                <SimpleBarChart
                    :title="tr('Activité du Groupe (7 derniers jours)', 'نشاط المجموعة (آخر 7 أيام)', 'Group Activity (Last 7 Days)')"
                    :data="dailyActivity"
                    :series="[
                        { key: 'members', label: 'New Members', color: '#2563eb' },
                        { key: 'posts', label: 'Posts', color: '#10b981' },
                    ]" />
            </div>

            <!-- 2. MEMBERS & BANS (/groups/:groupId/manage/members) -->
            <div v-else-if="section === 'members'" class="space-y-5">
                <form @submit.prevent="inviteUser" class="sb-card-subtle p-4 flex flex-wrap items-end gap-3 text-xs">
                    <div class="flex-1 min-w-[200px]">
                        <label class="font-extrabold block mb-1">{{ tr('Inviter / Ajouter un membre (Email, Nom ou ID)', 'دعوة أو إضافة عضو (البريد أو الاسم أو المعرف)', 'Invite Member (Email, Name, or ID)') }}</label>
                        <input v-model="inviteIdentifier" type="text" required class="sb-input text-xs py-2">
                    </div>
                    <button type="submit" class="sb-btn-primary text-xs py-2 px-4">+ Invite Member</button>
                </form>

                <div class="sb-card-subtle p-4 space-y-3 text-xs">
                    <div class="flex items-center justify-between gap-2">
                        <h3 class="text-sm font-extrabold">👥 Approved Members ({{ membersList.length }})</h3>
                        <input v-model="memberQuery" @keyup.enter="loadMembers" type="text" placeholder="Search..." class="sb-input w-44 text-xs py-1.5">
                    </div>
                    <div v-for="m in membersList" :key="m.id" class="flex flex-wrap items-center justify-between gap-2 p-2.5 rounded-xl border border-blue-100 dark:border-slate-800">
                        <div class="flex items-center gap-2.5">
                            <img v-if="m.user" :src="$avatar(m.user.avatar, m.user.name)" class="w-8 h-8 rounded-full object-cover">
                            <div>
                                <p class="font-extrabold">{{ m.user ? m.user.name : '' }}</p>
                                <span class="text-[10px] font-bold uppercase text-blue-600">{{ m.role }}</span>
                            </div>
                        </div>
                        <div v-if="m.user && m.role !== 'owner'" class="flex items-center gap-1.5">
                            <button @click="memberAction(m.user.id, 'remove')" class="sb-btn-outline text-xs py-1 px-2.5">Remove</button>
                            <button @click="memberAction(m.user.id, 'ban')" class="sb-btn-danger text-xs py-1 px-2.5">🚫 Ban</button>
                        </div>
                    </div>
                </div>

                <div v-if="bannedList.length > 0" class="sb-card-subtle p-4 space-y-3 text-xs">
                    <h3 class="text-sm font-extrabold text-red-600">🚫 Banned from Group ({{ bannedList.length }})</h3>
                    <div v-for="b in bannedList" :key="b.id" class="flex items-center justify-between p-2.5 rounded-xl border border-red-200 dark:border-slate-800">
                        <span class="font-bold">{{ b.user ? b.user.name : '' }}</span>
                        <button v-if="b.user" @click="unbanUser(b.user.id)" class="sb-btn-outline text-xs py-1 px-3">Unban</button>
                    </div>
                </div>
            </div>

            <!-- 3. GROUP POSTS, PRE-APPROVAL & REPORTS (/groups/:groupId/manage/posts) -->
            <div v-else-if="section === 'posts'" class="space-y-5">
                <!-- Pending Pre-Approval Queue -->
                <div class="sb-card-subtle p-4 space-y-3 text-xs">
                    <h3 class="text-sm font-extrabold text-amber-600">⏳ {{ tr('Publications en attente d’approbation', 'منشورات بانتظار موافقة الإدارة', 'Posts Pending Approval') }} ({{ pendingPosts.length }})</h3>
                    <div v-if="pendingPosts.length === 0" class="text-slate-500">Queue is clear.</div>
                    <div v-for="pp in pendingPosts" :key="pp.id" class="p-3 rounded-xl border-2 border-amber-300 dark:border-amber-700 flex flex-col md:flex-row md:items-center justify-between gap-3">
                        <div>
                            <p class="font-extrabold">{{ pp.author ? pp.author.name : '' }} · {{ $timeAgo(pp.created_at) }}</p>
                            <p class="mt-1">{{ pp.body || '[Media Post]' }}</p>
                        </div>
                        <div class="flex gap-2 shrink-0">
                            <button @click="modGroupPost(pp, 'approve')" class="px-3 py-1.5 rounded-lg bg-emerald-600 text-white font-bold">✓ Approve</button>
                            <button @click="modGroupPost(pp, 'delete')" class="px-3 py-1.5 rounded-lg bg-red-600 text-white font-bold">✕ Reject</button>
                        </div>
                    </div>
                </div>

                <!-- Approved Posts Controls (Pin / Lock Comments / Delete) -->
                <div class="sb-card-subtle p-4 space-y-3 text-xs">
                    <h3 class="text-sm font-extrabold">📌 Published Group Posts ({{ approvedPosts.length }})</h3>
                    <div v-for="ap in approvedPosts" :key="ap.id" class="p-3 rounded-xl border border-blue-100 dark:border-slate-800 flex flex-col md:flex-row md:items-center justify-between gap-3">
                        <div class="min-w-0">
                            <p class="font-extrabold">
                                #{{ ap.id }} · {{ ap.author ? ap.author.name : '' }}
                                <span v-if="ap.is_pinned" class="text-amber-600 ms-1">📌 Pinned</span>
                                <span v-if="ap.comments_locked" class="text-slate-500 ms-1">🔒 Locked</span>
                            </p>
                            <p class="truncate">{{ ap.body || '[Media]' }}</p>
                        </div>
                        <div class="flex flex-wrap gap-1.5 shrink-0">
                            <button @click="modGroupPost(ap, 'toggle_pin')" class="sb-btn-outline text-xs py-1 px-2.5">{{ ap.is_pinned ? 'Unpin' : '📌 Pin' }}</button>
                            <button @click="modGroupPost(ap, 'toggle_lock_comments')" class="sb-btn-outline text-xs py-1 px-2.5">{{ ap.comments_locked ? '🔓 Unlock' : '🔒 Lock Comments' }}</button>
                            <button @click="modGroupPost(ap, 'delete')" class="sb-btn-danger text-xs py-1 px-2.5">🗑️</button>
                        </div>
                    </div>
                </div>

                <!-- Group Reports -->
                <div class="sb-card-subtle p-4 space-y-3 text-xs">
                    <h3 class="text-sm font-extrabold text-red-600">🚩 Reports Inside Group ({{ groupReports.length }})</h3>
                    <div v-if="groupReports.length === 0" class="text-slate-500">{{ $t('no_results') }}</div>
                    <div v-for="r in groupReports" :key="r.id" class="p-3 rounded-xl border border-blue-100 dark:border-slate-800 flex items-center justify-between gap-3">
                        <div>
                            <p class="font-extrabold uppercase">{{ r.target_type }} #{{ r.target_id }} — {{ r.reason }} ({{ r.status }})</p>
                            <p class="text-slate-500">{{ r.target_summary ? r.target_summary.title : '' }}</p>
                        </div>
                        <div class="flex gap-1.5">
                            <button @click="resolveReport(r, 'resolved')" class="px-2.5 py-1 rounded bg-emerald-600 text-white font-bold">Resolve</button>
                            <button @click="resolveReport(r, 'rejected')" class="px-2.5 py-1 rounded bg-slate-600 text-white font-bold">Dismiss</button>
                        </div>
                    </div>
                </div>
            </div>

            <!-- 4. JOIN REQUESTS (/groups/:groupId/manage/requests) -->
            <div v-else-if="section === 'requests'" class="sb-card-subtle p-4 space-y-3 text-xs">
                <h3 class="text-sm font-extrabold">🔑 {{ $t('requests_tab') }} ({{ joinRequests.length }})</h3>
                <div v-if="joinRequests.length === 0" class="text-slate-500 py-4 text-center">{{ $t('no_results') }}</div>
                <div v-for="req in joinRequests" :key="req.id" class="flex items-center justify-between p-3 rounded-xl border border-blue-200 dark:border-slate-800">
                    <router-link v-if="req.user" :to="'/users/' + req.user.id" class="flex items-center gap-2.5 font-extrabold">
                        <img :src="$avatar(req.user.avatar, req.user.name)" class="w-9 h-9 rounded-full object-cover">
                        <span>{{ req.user.name }}</span>
                    </router-link>
                    <div class="flex gap-2">
                        <button @click="respondJoin(req.user ? req.user.id : req.id, 'approve')" class="sb-btn-primary text-xs py-1.5 px-3">{{ $t('approve') }}</button>
                        <button @click="respondJoin(req.user ? req.user.id : req.id, 'reject')" class="sb-btn-outline text-xs py-1.5 px-3">{{ $t('reject') }}</button>
                    </div>
                </div>
            </div>

            <!-- 5. GROUP ROLES & OWNERSHIP (/groups/:groupId/manage/roles) -->
            <div v-else-if="section === 'roles'" class="space-y-5">
                <div class="sb-card-subtle p-4 space-y-3 text-xs">
                    <h3 class="text-sm font-extrabold">🔐 Group Roles (Owner / Admin / Moderator / Member)</h3>
                    <div v-for="m in membersList" :key="'role-' + m.id" class="flex flex-wrap items-center justify-between gap-2 p-3 rounded-xl border border-blue-100 dark:border-slate-800">
                        <div class="flex items-center gap-2.5">
                            <img v-if="m.user" :src="$avatar(m.user.avatar, m.user.name)" class="w-8 h-8 rounded-full object-cover">
                            <div>
                                <p class="font-extrabold">{{ m.user ? m.user.name : '' }}</p>
                                <span class="px-2 py-0.5 rounded bg-blue-100 dark:bg-slate-800 text-blue-700 dark:text-blue-300 font-extrabold uppercase text-[10px]">{{ m.role }}</span>
                            </div>
                        </div>
                        <div v-if="m.user && m.role !== 'owner'" class="flex flex-wrap gap-1.5">
                            <button @click="memberAction(m.user.id, 'make_admin')" class="px-2.5 py-1 rounded bg-blue-600 text-white font-bold">Make Admin</button>
                            <button @click="memberAction(m.user.id, 'make_moderator')" class="px-2.5 py-1 rounded bg-amber-500 text-white font-bold">Make Moderator</button>
                            <button @click="memberAction(m.user.id, 'make_member')" class="px-2.5 py-1 rounded bg-slate-200 dark:bg-slate-700 font-bold">Member</button>
                            <button v-if="group.is_owner" @click="transferOwner(m.user)" class="px-2.5 py-1 rounded bg-indigo-600 text-white font-bold">👑 Transfer Ownership</button>
                        </div>
                    </div>
                </div>
            </div>

            <!-- 6. GROUP SETTINGS (/groups/:groupId/manage/settings) -->
            <div v-else-if="section === 'settings'" class="sb-card-subtle p-5 space-y-4 text-xs">
                <h3 class="text-sm font-extrabold text-blue-700 dark:text-blue-300">⚙️ Group Settings</h3>
                <form @submit.prevent="saveGroupSettings" class="space-y-4">
                    <div class="grid grid-cols-1 md:grid-cols-2 gap-4">
                        <div>
                            <label class="font-extrabold block mb-1">{{ $t('group_name') }}</label>
                            <input v-model="settingsForm.name" type="text" required class="sb-input text-xs">
                        </div>
                        <div>
                            <label class="font-extrabold block mb-1">Privacy</label>
                            <select v-model="settingsForm.privacy" class="sb-input text-xs">
                                <option value="public">🌍 {{ $t('group_public') }}</option>
                                <option value="private">🔒 {{ $t('group_private') }}</option>
                            </select>
                        </div>
                        <div class="md:col-span-2">
                            <label class="font-extrabold block mb-1">{{ $t('group_description') }}</label>
                            <textarea v-model="settingsForm.description" rows="3" class="sb-input text-xs resize-none"></textarea>
                        </div>
                    </div>

                    <label class="flex items-center gap-2.5 p-3 rounded-xl bg-blue-50/60 dark:bg-slate-800 border border-blue-200 dark:border-slate-700 font-bold">
                        <input v-model="settingsForm.require_post_approval" type="checkbox" class="w-4 h-4">
                        <span>{{ tr('Exiger l’approbation d’un admin avant publication des posts des membres', 'اشتراط موافقة المشرف قبل نشر منشورات الأعضاء', 'Require admin/moderator approval before member posts are published') }}</span>
                    </label>

                    <div class="flex flex-wrap gap-2">
                        <label class="sb-btn-outline text-xs cursor-pointer">📷 {{ $t('change_avatar') }} <input type="file" accept="image/*" class="hidden" @change="pickAvatar"></label>
                        <label class="sb-btn-outline text-xs cursor-pointer">🖼️ {{ $t('change_cover') }} <input type="file" accept="image/*" class="hidden" @change="pickCover"></label>
                    </div>

                    <div class="flex items-center justify-between pt-3 border-t border-blue-100 dark:border-slate-800">
                        <button v-if="group.is_owner" type="button" @click="deleteEntireGroup" class="sb-btn-danger text-xs">🗑️ {{ $t('delete_group') }}</button>
                        <button type="submit" class="sb-btn-primary text-xs">{{ $t('save_changes') }}</button>
                    </div>
                </form>
            </div>
        </template>
    </DashboardShell>
</template>

<script>
import { mapGetters } from 'vuex';
import DashboardShell from '../../components/DashboardShell';
import SimpleBarChart from '../../components/SimpleBarChart';
import { compressImageToDataUrl } from '../../utils/media';

export default {
    name: 'GroupAdminDashboard',
    components: { DashboardShell, SimpleBarChart },
    data() {
        return {
            forbidden: false,
            group: null,
            stats: {},
            dailyActivity: [],
            membersList: [],
            joinRequests: [],
            bannedList: [],
            memberQuery: '',
            inviteIdentifier: '',
            pendingPosts: [],
            approvedPosts: [],
            groupReports: [],
            settingsForm: {
                name: '',
                privacy: 'public',
                description: '',
                require_post_approval: false,
                avatar: null,
                cover: null,
            },
        };
    },
    computed: {
        ...mapGetters(['locale']),
        groupId() {
            return this.$route.params.groupId;
        },
        section() {
            const p = this.$route.path;
            if (p.endsWith('/members')) return 'members';
            if (p.endsWith('/posts')) return 'posts';
            if (p.endsWith('/requests')) return 'requests';
            if (p.endsWith('/roles')) return 'roles';
            if (p.endsWith('/settings')) return 'settings';
            return 'overview';
        },
        navItems() {
            const base = `/groups/${this.groupId}/manage`;
            return [
                { to: base, icon: '📊', label: this.tr('Aperçu', 'نظرة عامة', 'Overview'), exact: true },
                { to: `${base}/members`, icon: '👥', label: this.tr('Membres & Bannis', 'الأعضاء والحظر', 'Members & Bans') },
                { to: `${base}/posts`, icon: '📝', label: this.tr('Posts & Approbation', 'المنشورات والمراجعة', 'Posts & Queue'), count: this.stats.pending_posts || 0 },
                { to: `${base}/requests`, icon: '🔑', label: this.tr('Demandes d’adhésion', 'طلبات الانضمام', 'Join Requests'), count: this.stats.join_requests || 0 },
                { to: `${base}/roles`, icon: '🔐', label: this.tr('Rôles & Propriété', 'الأدوار والملكية', 'Roles & Ownership') },
                { to: `${base}/settings`, icon: '⚙️', label: this.tr('Paramètres', 'الإعدادات', 'Group Settings') },
            ];
        },
    },
    mounted() {
        this.loadSection();
    },
    methods: {
        tr(fr, ar, en) {
            if (this.locale === 'ar') return ar;
            if (this.locale === 'en') return en;
            return fr;
        },
        hydrateSettings(gr) {
            if (!gr) return;
            this.settingsForm = {
                name: gr.name || '',
                privacy: gr.privacy || 'public',
                description: gr.description || '',
                require_post_approval: !!gr.require_post_approval,
                avatar: null,
                cover: null,
            };
        },
        async loadSection() {
            try {
                const ov = await axios.get(`/api/groups/${this.groupId}/manage/overview`);
                this.group = ov.data.group;
                this.stats = ov.data.stats || {};
                this.dailyActivity = ov.data.daily_activity || [];
                this.hydrateSettings(this.group);

                if (['members', 'requests', 'roles'].includes(this.section)) {
                    await this.loadMembers();
                } else if (this.section === 'posts') {
                    const { data } = await axios.get(`/api/groups/${this.groupId}/manage/posts`);
                    this.pendingPosts = data.pending_posts || [];
                    this.approvedPosts = data.approved_posts || [];
                    this.groupReports = data.reports || [];
                }
            } catch (e) {
                if (e.response && e.response.status === 403) this.forbidden = true;
            }
        },
        async loadMembers() {
            const { data } = await axios.get(`/api/groups/${this.groupId}/manage/members`, {
                params: { q: this.memberQuery },
            });
            this.membersList = data.members || [];
            this.joinRequests = data.pending_requests || [];
            this.bannedList = data.bans || [];
        },
        async inviteUser() {
            try {
                await axios.post(`/api/groups/${this.groupId}/manage/members/invite`, {
                    user_identifier: this.inviteIdentifier,
                });
                this.inviteIdentifier = '';
                this.$store.dispatch('showToast', 'Member added to group.');
                await this.loadMembers();
            } catch (e) {
                this.$store.dispatch('showToast', { message: (e.response && e.response.data.message) || 'Not found', type: 'error' });
            }
        },
        async memberAction(userId, action) {
            await axios.post(`/api/groups/${this.groupId}/members/${userId}`, { action });
            this.$store.dispatch('showToast', 'Member updated.');
            await this.loadMembers();
        },
        async unbanUser(userId) {
            await axios.delete(`/api/groups/${this.groupId}/manage/bans/${userId}`);
            await this.loadMembers();
        },
        async modGroupPost(post, action) {
            await axios.post(`/api/groups/${this.groupId}/manage/posts/${post.id}/moderate`, { action });
            await this.loadSection();
        },
        async resolveReport(r, status) {
            await axios.post(`/api/groups/${this.groupId}/manage/reports/${r.id}`, { status });
            await this.loadSection();
        },
        async respondJoin(userId, action) {
            await axios.post(`/api/groups/${this.groupId}/requests/${userId}`, { action });
            await this.loadSection();
        },
        async transferOwner(user) {
            if (!window.confirm(`Transfer group ownership to ${user.name}?`)) return;
            await axios.post(`/api/groups/${this.groupId}/manage/transfer`, { new_owner_id: user.id });
            this.$store.dispatch('showToast', `Ownership transferred to ${user.name}`);
            await this.loadSection();
        },
        async pickAvatar(e) {
            const f = e.target.files && e.target.files[0];
            if (f) this.settingsForm.avatar = await compressImageToDataUrl(f, 500, 0.85);
        },
        async pickCover(e) {
            const f = e.target.files && e.target.files[0];
            if (f) this.settingsForm.cover = await compressImageToDataUrl(f, 1400, 0.82);
        },
        async saveGroupSettings() {
            const payload = { ...this.settingsForm };
            if (!payload.avatar) delete payload.avatar;
            if (!payload.cover) delete payload.cover;
            const { data } = await axios.put(`/api/groups/${this.groupId}`, payload);
            this.group = data.group;
            this.$store.dispatch('fetchMe');
            this.$store.dispatch('showToast', 'Group settings saved.');
        },
        async deleteEntireGroup() {
            if (!window.confirm('Permanently delete this Group?')) return;
            await axios.delete(`/api/groups/${this.groupId}`);
            await this.$store.dispatch('fetchMe');
            this.$router.push('/groups');
        },
    },
};
</script>
