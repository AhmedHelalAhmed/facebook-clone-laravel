<template>
    <DashboardShell
        :title="page ? page.name : $t('page_admin_title')"
        badge="PAGE ADMIN · LEVEL 3"
        :items="navItems"
        :back-link="'/pages/' + pageId"
        :back-label="tr('Voir la Page publique', 'عرض الصفحة العامة', 'View Public Page')">

        <div v-if="forbidden" class="sb-card p-8 text-center space-y-3">
            <p class="text-lg font-extrabold text-red-600">⛔ 403 — {{ tr('Vous n’avez pas la permission de gérer cette Page.', 'ليس لديك صلاحية لإدارة هذه الصفحة.', 'You do not have permission to manage this Page.') }}</p>
            <router-link :to="'/pages/' + pageId" class="sb-btn-primary inline-block">← Back</router-link>
        </div>

        <template v-else-if="page">
            <!-- 1. PAGE OVERVIEW (/pages/:pageId/manage) -->
            <div v-if="section === 'overview'" class="space-y-5">
                <div class="grid grid-cols-2 sm:grid-cols-3 xl:grid-cols-6 gap-3">
                    <div class="sb-card-subtle p-4">
                        <p class="text-xs font-bold text-slate-500">Followers</p>
                        <p class="text-2xl font-extrabold text-blue-700 dark:text-blue-300">{{ stats.followers || 0 }}</p>
                    </div>
                    <div class="sb-card-subtle p-4">
                        <p class="text-xs font-bold text-slate-500">+7d Followers</p>
                        <p class="text-2xl font-extrabold text-emerald-600">+{{ stats.new_followers_7d || 0 }}</p>
                    </div>
                    <div class="sb-card-subtle p-4">
                        <p class="text-xs font-bold text-slate-500">Page Posts</p>
                        <p class="text-2xl font-extrabold text-blue-700 dark:text-blue-300">{{ stats.posts || 0 }}</p>
                    </div>
                    <div class="sb-card-subtle p-4">
                        <p class="text-xs font-bold text-slate-500">Likes</p>
                        <p class="text-2xl font-extrabold text-blue-700 dark:text-blue-300">{{ stats.total_likes || 0 }}</p>
                    </div>
                    <div class="sb-card-subtle p-4">
                        <p class="text-xs font-bold text-slate-500">Comments</p>
                        <p class="text-2xl font-extrabold text-blue-700 dark:text-blue-300">{{ stats.total_comments || 0 }}</p>
                    </div>
                    <div class="sb-card-subtle p-4">
                        <p class="text-xs font-bold text-slate-500">My Role</p>
                        <p class="text-lg font-extrabold uppercase text-indigo-600">{{ page.my_role || 'manager' }}</p>
                    </div>
                </div>

                <SimpleBarChart
                    :title="tr('Croissance des abonnés & Publications (7j)', 'نمو المتابعين والمنشورات (7 أيام)', 'Follower Growth & Posts (Last 7 Days)')"
                    :data="dailyActivity"
                    :series="[
                        { key: 'followers', label: 'New Followers', color: '#2563eb' },
                        { key: 'posts', label: 'Page Posts', color: '#10b981' },
                    ]" />
            </div>

            <!-- 2. PAGE POSTS & COMMENT MODERATION (/pages/:pageId/manage/posts) -->
            <div v-else-if="section === 'posts'" class="space-y-5">
                <div v-if="canPublish" class="flex justify-center">
                    <NewPost
                        :page-id="page.id"
                        :page-name="page.name"
                        :page-avatar="page.avatar || ''"
                        @post-created="(p) => pagePosts.unshift(p)" />
                </div>

                <div class="sb-card-subtle p-4 space-y-3">
                    <h3 class="text-sm font-extrabold">📌 {{ tr('Publications de la Page', 'منشورات الصفحة', 'Published Page Posts') }} ({{ pagePosts.length }})</h3>
                    <div v-if="pagePosts.length === 0" class="text-xs text-slate-500">{{ $t('no_results') }}</div>
                    <div v-for="p in pagePosts" :key="p.id" class="p-3.5 rounded-xl border border-blue-200 dark:border-slate-800 flex flex-col md:flex-row md:items-center justify-between gap-3 text-xs">
                        <div class="space-y-1 min-w-0">
                            <div class="flex items-center gap-2">
                                <span class="font-extrabold">#{{ p.id }}</span>
                                <span v-if="p.is_pinned" class="px-2 py-0.5 rounded bg-amber-100 text-amber-800 font-extrabold">📌 Pinned</span>
                                <span class="text-slate-400">{{ $timeAgo(p.created_at) }} · 👍 {{ p.likes_count }} · 💬 {{ p.comments_count }}</span>
                            </div>
                            <p class="truncate font-semibold">{{ p.body || '[Media Post]' }}</p>
                        </div>
                        <div class="flex items-center gap-2 shrink-0">
                            <button v-if="canPublish" @click="togglePinPost(p)" class="sb-btn-outline text-xs py-1 px-3">
                                {{ p.is_pinned ? 'Unpin' : '📌 Pin' }}
                            </button>
                            <button v-if="canPublish" @click="deletePagePost(p)" class="sb-btn-danger text-xs py-1 px-3">🗑️</button>
                        </div>
                    </div>
                </div>

                <!-- Comment Moderation -->
                <div class="sb-card-subtle p-4 space-y-3">
                    <h3 class="text-sm font-extrabold">💬 {{ tr('Modération des commentaires', 'إدارة التعليقات على الصفحة', 'Page Comments Moderation') }}</h3>
                    <div v-if="recentComments.length === 0" class="text-xs text-slate-500">{{ $t('no_comments_yet') }}</div>
                    <div v-for="c in recentComments" :key="c.id" class="p-3 rounded-xl border border-blue-100 dark:border-slate-800 flex items-center justify-between gap-3 text-xs">
                        <div class="min-w-0">
                            <p class="font-extrabold">{{ c.author ? c.author.name : 'User' }} <span v-if="c.is_hidden" class="text-red-600">(Hidden)</span></p>
                            <p class="text-slate-600 dark:text-slate-300 break-words">{{ c.body }}</p>
                        </div>
                        <div class="flex items-center gap-1.5 shrink-0">
                            <button @click="modComment(c, c.is_hidden ? 'unhide' : 'hide')" class="px-2.5 py-1 rounded bg-amber-500 text-white font-bold">
                                {{ c.is_hidden ? 'Unhide' : 'Hide' }}
                            </button>
                            <button @click="modComment(c, 'delete')" class="px-2.5 py-1 rounded bg-red-600 text-white font-bold">🗑️</button>
                        </div>
                    </div>
                </div>
            </div>

            <!-- 3. FOLLOWERS & BLOCKS (/pages/:pageId/manage/followers) -->
            <div v-else-if="section === 'followers'" class="space-y-5">
                <div class="sb-card-subtle p-4 flex items-center gap-2">
                    <input v-model="followerQuery" @keyup.enter="loadFollowers" type="text" :placeholder="tr('Rechercher abonné...', 'بحث في المتابعين...', 'Search followers...')" class="sb-input max-w-xs text-xs py-2">
                    <button @click="loadFollowers" class="sb-btn-primary text-xs py-2 px-4">🔍</button>
                </div>

                <div class="sb-card-subtle p-4 space-y-3 text-xs">
                    <h3 class="text-sm font-extrabold">👥 Followers ({{ followersList.length }})</h3>
                    <div v-for="f in followersList" :key="f.id" class="flex items-center justify-between p-2.5 rounded-xl border border-blue-100 dark:border-slate-800">
                        <router-link v-if="f.user" :to="'/users/' + f.user.id" class="flex items-center gap-2.5 font-extrabold">
                            <img :src="$avatar(f.user.avatar, f.user.name)" class="w-8 h-8 rounded-full object-cover">
                            <span>{{ f.user.name }}</span>
                        </router-link>
                        <button v-if="f.user && f.user.id !== page.owner_id" @click="blockFollower(f.user.id)" class="sb-btn-danger text-xs py-1 px-3">🚫 Block</button>
                    </div>
                </div>

                <div v-if="blockedFollowers.length > 0" class="sb-card-subtle p-4 space-y-3 text-xs">
                    <h3 class="text-sm font-extrabold text-red-600">🚫 Blocked from Page ({{ blockedFollowers.length }})</h3>
                    <div v-for="b in blockedFollowers" :key="b.id" class="flex items-center justify-between p-2.5 rounded-xl border border-red-200 dark:border-slate-800">
                        <span class="font-bold">{{ b.user ? b.user.name : '' }}</span>
                        <button v-if="b.user" @click="unblockFollower(b.user.id)" class="sb-btn-outline text-xs py-1 px-3">Unblock</button>
                    </div>
                </div>
            </div>

            <!-- 4. PAGE ROLES (/pages/:pageId/manage/roles) -->
            <div v-else-if="section === 'roles'" class="space-y-5">
                <form v-if="canManageRoles" @submit.prevent="assignPageRole" class="sb-card-subtle p-4 flex flex-wrap items-end gap-3 text-xs">
                    <div class="flex-1 min-w-[200px]">
                        <label class="font-extrabold block mb-1">{{ tr('Utilisateur (Email, Nom ou ID)', 'المستخدم (البريد أو الاسم أو المعرف)', 'User (Email, Name, or ID)') }}</label>
                        <input v-model="roleForm.user_identifier" type="text" required class="sb-input text-xs py-2">
                    </div>
                    <div>
                        <label class="font-extrabold block mb-1">Page Role</label>
                        <select v-model="roleForm.role" class="sb-input text-xs py-2">
                            <option value="admin">Page Admin</option>
                            <option value="editor">Page Editor</option>
                            <option value="moderator">Page Moderator</option>
                        </select>
                    </div>
                    <button type="submit" class="sb-btn-primary text-xs py-2 px-4">+ Assign Role</button>
                </form>

                <div class="sb-card-subtle p-4 space-y-3 text-xs">
                    <h3 class="text-sm font-extrabold">🔐 Page Management Team</h3>
                    <div v-for="a in pageAdmins" :key="a.id" class="flex items-center justify-between p-3 rounded-xl border border-blue-200 dark:border-slate-800">
                        <div class="flex items-center gap-2.5">
                            <img v-if="a.user" :src="$avatar(a.user.avatar, a.user.name)" class="w-9 h-9 rounded-full object-cover">
                            <div>
                                <p class="font-extrabold">{{ a.user ? a.user.name : '' }}</p>
                                <span class="px-2 py-0.5 rounded bg-blue-600 text-white text-[10px] font-extrabold uppercase">{{ a.role }}</span>
                            </div>
                        </div>
                        <button v-if="canManageRoles && a.role !== 'owner' && a.user" @click="removePageRole(a.user.id)" class="sb-btn-danger text-xs py-1 px-3">Remove</button>
                    </div>
                </div>
            </div>

            <!-- 5. PAGE SETTINGS (/pages/:pageId/manage/settings) -->
            <div v-else-if="section === 'settings'" class="space-y-5">
                <form @submit.prevent="savePageSettings" class="sb-card-subtle p-5 space-y-4 text-xs">
                    <h3 class="text-sm font-extrabold text-blue-700 dark:text-blue-300">⚙️ {{ $t('manage_page') }}</h3>
                    <div class="grid grid-cols-1 md:grid-cols-2 gap-4">
                        <div>
                            <label class="font-extrabold block mb-1">{{ $t('page_name') }}</label>
                            <input v-model="settingsForm.name" type="text" required class="sb-input text-xs">
                        </div>
                        <div>
                            <label class="font-extrabold block mb-1">{{ $t('page_category') }}</label>
                            <input v-model="settingsForm.category" type="text" class="sb-input text-xs">
                        </div>
                        <div>
                            <label class="font-extrabold block mb-1">Contact Email</label>
                            <input v-model="settingsForm.contact_email" type="email" class="sb-input text-xs">
                        </div>
                        <div>
                            <label class="font-extrabold block mb-1">Contact Phone</label>
                            <input v-model="settingsForm.contact_phone" type="text" class="sb-input text-xs">
                        </div>
                        <div>
                            <label class="font-extrabold block mb-1">Website</label>
                            <input v-model="settingsForm.website" type="text" class="sb-input text-xs">
                        </div>
                        <div>
                            <label class="font-extrabold block mb-1">Visibility Status</label>
                            <select v-model="settingsForm.status" class="sb-input text-xs">
                                <option value="active">Published (Active)</option>
                                <option value="unpublished">Unpublished (Hidden from public)</option>
                            </select>
                        </div>
                        <div class="md:col-span-2">
                            <label class="font-extrabold block mb-1">{{ $t('page_description') }}</label>
                            <textarea v-model="settingsForm.description" rows="3" class="sb-input text-xs resize-none"></textarea>
                        </div>
                    </div>

                    <div class="flex flex-wrap gap-2">
                        <label class="sb-btn-outline text-xs cursor-pointer">📷 {{ $t('change_avatar') }} <input type="file" accept="image/*" class="hidden" @change="pickAvatar"></label>
                        <label class="sb-btn-outline text-xs cursor-pointer">🖼️ {{ $t('change_cover') }} <input type="file" accept="image/*" class="hidden" @change="pickCover"></label>
                    </div>

                    <div class="flex items-center justify-between pt-3 border-t border-blue-100 dark:border-slate-800">
                        <button v-if="page.is_owner" type="button" @click="deleteEntirePage" class="sb-btn-danger text-xs">🗑️ {{ $t('delete_page') }}</button>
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
import NewPost from '../../components/NewPost';
import { compressImageToDataUrl } from '../../utils/media';

export default {
    name: 'PageAdminDashboard',
    components: { DashboardShell, SimpleBarChart, NewPost },
    data() {
        return {
            forbidden: false,
            page: null,
            stats: {},
            dailyActivity: [],
            pagePosts: [],
            recentComments: [],
            followersList: [],
            blockedFollowers: [],
            followerQuery: '',
            pageAdmins: [],
            roleForm: { user_identifier: '', role: 'editor' },
            settingsForm: {
                name: '',
                category: '',
                description: '',
                contact_email: '',
                contact_phone: '',
                website: '',
                status: 'active',
                avatar: null,
                cover: null,
            },
        };
    },
    computed: {
        ...mapGetters(['locale']),
        pageId() {
            return this.$route.params.pageId;
        },
        section() {
            const p = this.$route.path;
            if (p.endsWith('/posts')) return 'posts';
            if (p.endsWith('/followers')) return 'followers';
            if (p.endsWith('/roles')) return 'roles';
            if (p.endsWith('/settings')) return 'settings';
            return 'overview';
        },
        canPublish() {
            return this.page && (this.page.is_owner || ['owner', 'admin', 'editor'].includes(this.page.my_role));
        },
        canManageRoles() {
            return this.page && (this.page.is_owner || ['owner', 'admin'].includes(this.page.my_role));
        },
        navItems() {
            const base = `/pages/${this.pageId}/manage`;
            return [
                { to: base, icon: '📊', label: this.tr('Aperçu', 'نظرة عامة', 'Overview'), exact: true },
                { to: `${base}/posts`, icon: '📝', label: this.tr('Publications & Commentaires', 'المنشورات والتعليقات', 'Posts & Comments') },
                { to: `${base}/followers`, icon: '👥', label: this.tr('Abonnés & Blocages', 'المتابعون والحظر', 'Followers & Blocks') },
                { to: `${base}/roles`, icon: '🔐', label: this.tr('Rôles de la Page', 'أدوار الصفحة', 'Page Roles') },
                { to: `${base}/settings`, icon: '⚙️', label: this.tr('Paramètres', 'إعدادات الصفحة', 'Page Settings') },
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
        hydrateSettings(pg) {
            if (!pg) return;
            this.settingsForm = {
                name: pg.name || '',
                category: pg.category || '',
                description: pg.description || '',
                contact_email: pg.contact_email || '',
                contact_phone: pg.contact_phone || '',
                website: pg.website || '',
                status: pg.status || 'active',
                avatar: null,
                cover: null,
            };
        },
        async loadSection() {
            try {
                if (this.section === 'overview' || this.section === 'settings') {
                    const { data } = await axios.get(`/api/pages/${this.pageId}/manage/overview`);
                    this.page = data.page;
                    this.stats = data.stats || {};
                    this.dailyActivity = data.daily_activity || [];
                    this.hydrateSettings(this.page);
                } else if (this.section === 'posts') {
                    const { data } = await axios.get(`/api/pages/${this.pageId}/manage/posts`);
                    this.page = data.page;
                    this.pagePosts = data.posts || [];
                    this.recentComments = data.recent_comments || [];
                } else if (this.section === 'followers') {
                    await this.loadFollowers();
                } else if (this.section === 'roles') {
                    const { data } = await axios.get(`/api/pages/${this.pageId}/manage/roles`);
                    this.page = data.page;
                    this.pageAdmins = data.admins || [];
                }
            } catch (e) {
                if (e.response && e.response.status === 403) this.forbidden = true;
            }
        },
        async togglePinPost(p) {
            const { data } = await axios.post(`/api/pages/${this.pageId}/manage/posts/${p.id}/pin`);
            p.is_pinned = data.is_pinned;
            this.$store.dispatch('showToast', data.is_pinned ? 'Post pinned!' : 'Post unpinned.');
        },
        async deletePagePost(p) {
            if (!window.confirm('Delete this Page post?')) return;
            await axios.delete(`/api/posts/${p.id}`);
            this.pagePosts = this.pagePosts.filter((x) => x.id !== p.id);
        },
        async modComment(c, action) {
            await axios.post(`/api/pages/${this.pageId}/manage/comments/${c.id}/moderate`, { action });
            if (action === 'delete') {
                this.recentComments = this.recentComments.filter((x) => x.id !== c.id);
            } else {
                c.is_hidden = action === 'hide';
            }
        },
        async loadFollowers() {
            const { data } = await axios.get(`/api/pages/${this.pageId}/manage/followers`, {
                params: { q: this.followerQuery },
            });
            this.page = data.page;
            this.followersList = data.followers || [];
            this.blockedFollowers = data.blocked_users || [];
        },
        async blockFollower(userId) {
            await axios.post(`/api/pages/${this.pageId}/manage/followers/${userId}/block`);
            await this.loadFollowers();
        },
        async unblockFollower(userId) {
            await axios.delete(`/api/pages/${this.pageId}/manage/followers/${userId}/block`);
            await this.loadFollowers();
        },
        async assignPageRole() {
            try {
                await axios.post(`/api/pages/${this.pageId}/manage/roles`, this.roleForm);
                this.roleForm.user_identifier = '';
                this.$store.dispatch('showToast', 'Page role assigned.');
                await this.loadSection();
            } catch (e) {
                this.$store.dispatch('showToast', { message: (e.response && e.response.data.message) || 'Error', type: 'error' });
            }
        },
        async removePageRole(userId) {
            await axios.delete(`/api/pages/${this.pageId}/manage/roles/${userId}`);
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
        async savePageSettings() {
            const payload = { ...this.settingsForm };
            if (!payload.avatar) delete payload.avatar;
            if (!payload.cover) delete payload.cover;
            const { data } = await axios.put(`/api/pages/${this.pageId}`, payload);
            this.page = data.page;
            this.$store.dispatch('fetchMe');
            this.$store.dispatch('showToast', 'Page settings saved.');
        },
        async deleteEntirePage() {
            if (!window.confirm('Permanently delete this Page?')) return;
            await axios.delete(`/api/pages/${this.pageId}`);
            await this.$store.dispatch('fetchMe');
            this.$router.push('/pages');
        },
    },
};
</script>
