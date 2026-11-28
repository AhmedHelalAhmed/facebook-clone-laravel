<template>
    <DashboardShell
        :title="$t('moderator_title')"
        badge="MODERATOR · LEVEL 5"
        :items="navItems"
        back-link="/">

        <div v-if="forbidden" class="sb-card p-8 text-center space-y-3">
            <p class="text-lg font-extrabold text-red-600">⛔ 403 — {{ tr('Accès réservé aux Modérateurs', 'صلاحية خاصة بالمشرفين فقط', 'Restricted to Platform Moderators') }}</p>
            <router-link to="/" class="sb-btn-primary inline-block">{{ $t('back_to_feed') }}</router-link>
        </div>

        <template v-else>
            <!-- 1. MODERATOR OVERVIEW (/moderator/dashboard) -->
            <div v-if="section === 'dashboard'" class="space-y-5">
                <div class="grid grid-cols-2 md:grid-cols-5 gap-3">
                    <div class="sb-card-subtle p-4">
                        <p class="text-xs font-bold text-slate-500">{{ tr('Nouveaux signalements', 'بلاغات جديدة', 'New Reports') }}</p>
                        <p class="text-2xl font-extrabold text-red-600">{{ overview.metrics.new_reports || 0 }}</p>
                    </div>
                    <div class="sb-card-subtle p-4">
                        <p class="text-xs font-bold text-slate-500">{{ tr('En cours d’examen', 'قيد المراجعة', 'In Review') }}</p>
                        <p class="text-2xl font-extrabold text-amber-600">{{ overview.metrics.in_review_reports || 0 }}</p>
                    </div>
                    <div class="sb-card-subtle p-4">
                        <p class="text-xs font-bold text-slate-500">{{ tr('Résolus aujourd’hui', 'تم حلها اليوم', 'Resolved Today') }}</p>
                        <p class="text-2xl font-extrabold text-emerald-600">{{ overview.metrics.resolved_today || 0 }}</p>
                    </div>
                    <div class="sb-card-subtle p-4">
                        <p class="text-xs font-bold text-slate-500">{{ tr('Posts masqués/suspendus', 'منشورات مخفية/معلقة', 'Hidden/Suspended Posts') }}</p>
                        <p class="text-2xl font-extrabold text-blue-700 dark:text-blue-300">{{ overview.metrics.hidden_posts || 0 }}</p>
                    </div>
                    <div class="sb-card-subtle p-4">
                        <p class="text-xs font-bold text-slate-500">{{ tr('Commentaires masqués', 'تعليقات مخفية', 'Hidden Comments') }}</p>
                        <p class="text-2xl font-extrabold text-blue-700 dark:text-blue-300">{{ overview.metrics.hidden_comments || 0 }}</p>
                    </div>
                </div>

                <!-- Open Cases -->
                <div class="sb-card-subtle p-4 space-y-3">
                    <div class="flex items-center justify-between">
                        <h3 class="text-sm font-extrabold">🚩 {{ tr('Dossiers ouverts prioritaires', 'الحالات المفتوحة للمراجعة', 'Open Moderation Cases') }}</h3>
                        <router-link to="/moderator/reports" class="text-xs font-extrabold text-blue-600 hover:underline">{{ tr('File complète', 'كل البلاغات', 'Full Queue') }} →</router-link>
                    </div>
                    <div v-if="overview.open_cases.length === 0" class="text-xs text-slate-500 py-4 text-center">{{ $t('no_results') }}</div>
                    <div v-for="c in overview.open_cases" :key="c.id" class="p-3 rounded-xl border border-blue-100 dark:border-slate-800 flex items-center justify-between gap-3 text-xs">
                        <div class="min-w-0">
                            <span class="font-extrabold uppercase text-blue-700">{{ c.target_type }} #{{ c.target_id }}</span>
                            <span class="mx-1">·</span>
                            <span class="font-bold text-red-600">{{ c.reason }}</span>
                            <p class="text-slate-500 truncate">{{ c.target_summary ? c.target_summary.title : '' }}</p>
                        </div>
                        <router-link to="/moderator/reports" class="sb-btn-outline text-xs py-1 px-3 shrink-0">Review</router-link>
                    </div>
                </div>
            </div>

            <!-- 2. MODERATOR REPORTS (/moderator/reports) -->
            <div v-else-if="section === 'reports'" class="space-y-4">
                <div class="sb-card-subtle p-4 flex items-center gap-2">
                    <select v-model="reportStatus" @change="loadReports" class="sb-input w-auto text-xs py-2">
                        <option value="">All Cases</option>
                        <option value="new">New</option>
                        <option value="in_review">In Review</option>
                        <option value="resolved">Resolved</option>
                        <option value="rejected">Rejected</option>
                    </select>
                </div>

                <div class="space-y-3">
                    <div v-if="reports.length === 0" class="sb-card-subtle p-8 text-center text-xs font-bold text-slate-500">{{ $t('no_results') }}</div>
                    <div v-for="r in reports" :key="r.id" class="sb-card-subtle p-4 space-y-3 text-xs">
                        <div class="flex flex-wrap items-start justify-between gap-3">
                            <div class="space-y-1">
                                <div class="flex items-center gap-2">
                                    <span class="px-2 py-0.5 rounded bg-amber-500 text-white font-extrabold uppercase">{{ r.target_type }} #{{ r.target_id }}</span>
                                    <span class="font-extrabold uppercase">{{ r.status }}</span>
                                    <span class="text-slate-400">{{ $timeAgo(r.created_at) }}</span>
                                </div>
                                <p class="font-extrabold text-red-600">🚩 {{ r.reason }}</p>
                                <p v-if="r.details" class="text-slate-600 dark:text-slate-300">{{ r.details }}</p>
                                <p class="p-2 rounded bg-blue-50/70 dark:bg-slate-800">{{ r.target_summary ? r.target_summary.title : '' }}</p>
                            </div>

                            <div class="flex flex-wrap gap-1.5">
                                <button @click="actOnReport(r, 'in_review', 'none')" class="px-2.5 py-1.5 rounded-lg bg-amber-500 text-white font-bold">⏳ In Review</button>
                                <button @click="actOnReport(r, 'resolved', 'hide')" class="px-2.5 py-1.5 rounded-lg bg-orange-600 text-white font-bold">🙈 Hide & Resolve</button>
                                <button @click="actOnReport(r, 'in_review', 'suspend_review')" class="px-2.5 py-1.5 rounded-lg bg-indigo-600 text-white font-bold">⏸ Suspend Content</button>
                                <button @click="actOnReport(r, 'rejected', 'none')" class="px-2.5 py-1.5 rounded-lg bg-slate-600 text-white font-bold">✕ Reject</button>
                            </div>
                        </div>
                    </div>
                </div>
            </div>

            <!-- 3. MODERATOR CONTENT (/moderator/content) -->
            <div v-else-if="section === 'content'" class="space-y-4">
                <div class="sb-card-subtle p-4 flex items-center gap-2">
                    <button v-for="t in ['posts', 'comments']" :key="t"
                            @click="contentType = t; loadContent()"
                            class="px-3.5 py-1.5 rounded-xl text-xs font-extrabold border-2"
                            :class="contentType === t ? 'bg-blue-600 text-white border-blue-700' : 'border-blue-200 dark:border-slate-700'">
                        {{ t.toUpperCase() }}
                    </button>
                </div>

                <div class="space-y-2.5">
                    <div v-for="it in contentItems" :key="contentType + '-' + it.id" class="sb-card-subtle p-4 flex flex-col md:flex-row md:items-center justify-between gap-3 text-xs">
                        <div class="space-y-1 min-w-0">
                            <p class="font-extrabold">#{{ it.id }} · {{ it.author ? it.author.name : '' }} · <span class="text-blue-600">{{ contentType === 'comments' ? (it.is_hidden ? 'hidden' : 'visible') : it.moderation_status }}</span></p>
                            <p class="text-slate-700 dark:text-slate-200 break-words">{{ it.body || '[Media Post]' }}</p>
                        </div>
                        <div class="flex items-center gap-1.5 shrink-0">
                            <button @click="moderateItem(it, 'hide')" class="px-2.5 py-1.5 rounded-lg bg-amber-500 text-white font-bold">🙈 Hide</button>
                            <button v-if="contentType === 'posts'" @click="moderateItem(it, 'suspend_review')" class="px-2.5 py-1.5 rounded-lg bg-indigo-600 text-white font-bold">⏸ Suspend</button>
                            <button @click="moderateItem(it, 'unhide')" class="px-2.5 py-1.5 rounded-lg bg-emerald-600 text-white font-bold">✓ Restore</button>
                        </div>
                    </div>
                </div>
            </div>
        </template>
    </DashboardShell>
</template>

<script>
import { mapGetters } from 'vuex';
import DashboardShell from '../../components/DashboardShell';

export default {
    name: 'ModeratorDashboard',
    components: { DashboardShell },
    data() {
        return {
            forbidden: false,
            overview: { metrics: {}, open_cases: [], recent_actions: [] },
            reports: [],
            reportStatus: '',
            contentType: 'posts',
            contentItems: [],
        };
    },
    computed: {
        ...mapGetters(['locale', 'counts']),
        section() {
            const p = this.$route.path;
            if (p.endsWith('/reports')) return 'reports';
            if (p.endsWith('/content')) return 'content';
            return 'dashboard';
        },
        navItems() {
            return [
                { to: '/moderator/dashboard', icon: '🛡️', label: this.tr('Tableau Modérateur', 'ملخص الإشراف', 'Moderator Overview'), exact: true },
                { to: '/moderator/reports', icon: '🚩', label: this.tr('Signalements', 'مراجعة البلاغات', 'Review Reports'), count: this.counts.open_reports || 0 },
                { to: '/moderator/content', icon: '📝', label: this.tr('Contenus & Commentaires', 'فحص المحتوى', 'Content Review') },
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
        async loadSection() {
            try {
                if (this.section === 'dashboard') {
                    const { data } = await axios.get('/api/moderator/overview');
                    this.overview = data;
                } else if (this.section === 'reports') {
                    await this.loadReports();
                } else {
                    await this.loadContent();
                }
            } catch (e) {
                if (e.response && e.response.status === 403) this.forbidden = true;
            }
        },
        async loadReports() {
            const { data } = await axios.get('/api/moderator/reports', { params: { status: this.reportStatus } });
            this.reports = data.reports || [];
        },
        async actOnReport(r, status, contentAction) {
            const notes = window.prompt('Moderator Note (optional):', r.admin_notes || '') || '';
            await axios.post(`/api/moderator/reports/${r.id}/action`, {
                status,
                content_action: contentAction,
                admin_notes: notes,
            });
            this.$store.dispatch('showToast', 'Case updated.');
            this.$store.dispatch('fetchMe');
            await this.loadReports();
        },
        async loadContent() {
            const { data } = await axios.get('/api/moderator/content', { params: { type: this.contentType } });
            this.contentItems = data.items || [];
        },
        async moderateItem(it, action) {
            const notes = window.prompt('Moderation note (optional):', '') || '';
            await axios.post('/api/moderator/content/action', {
                target_type: this.contentType === 'comments' ? 'comment' : 'post',
                target_id: it.id,
                action,
                notes,
            });
            this.$store.dispatch('showToast', 'Content status updated.');
            await this.loadContent();
        },
    },
};
</script>
