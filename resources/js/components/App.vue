<template>
    <div class="flex flex-col h-screen overflow-hidden bg-blue-50/70 dark:bg-slate-900 text-slate-800 dark:text-slate-100 transition-colors duration-150">
        <Nav />

        <!-- Global Toast Notification -->
        <div
            v-if="toast"
            class="fixed top-20 end-4 z-50 max-w-sm px-4 py-3 rounded-2xl shadow-xl border-2 font-extrabold text-xs md:text-sm flex items-center justify-between gap-3"
            :class="toast.type === 'error'
                ? 'bg-red-600 text-white border-red-700'
                : 'bg-blue-600 text-white border-blue-800'">
            <span>{{ toast.message }}</span>
            <button @click="$store.commit('SET_TOAST', null)" class="font-bold text-base leading-none">&times;</button>
        </div>

        <div class="flex flex-1 overflow-hidden">
            <Sidebar v-if="!isDashboardLayout" class="hidden lg:flex shrink-0" />

            <main class="flex-1 overflow-y-auto overflow-x-hidden pb-16 md:pb-6">
                <router-view :key="$route.fullPath" />
            </main>

            <RightContactsPanel v-if="!isDashboardLayout && !$route.path.startsWith('/messages')" class="hidden xl:flex shrink-0" />
        </div>

        <!-- Global Report Submission Modal -->
        <div v-if="reportModal && reportModal.open" class="fixed inset-0 bg-slate-900/60 z-50 flex items-center justify-center p-4">
            <div class="sb-card w-full max-w-md overflow-hidden">
                <div class="bg-blue-600 px-5 py-3.5 flex items-center justify-between text-white">
                    <h3 class="font-extrabold text-sm">🚩 {{ $t('report_modal_title') }}</h3>
                    <button @click="closeReport" class="text-xl font-bold leading-none">&times;</button>
                </div>

                <form @submit.prevent="submitGlobalReport" class="p-5 space-y-4">
                    <p v-if="reportModal.targetTitle" class="text-xs font-bold text-blue-700 dark:text-blue-300 bg-blue-50 dark:bg-slate-800 p-2.5 rounded-xl border border-blue-200 dark:border-blue-800 truncate">
                        {{ reportModal.targetType.toUpperCase() }} #{{ reportModal.targetId }} — {{ reportModal.targetTitle }}
                    </p>

                    <div>
                        <label class="block text-xs font-extrabold mb-1">{{ $t('report_reason_label') }}</label>
                        <select v-model="reportReason" required class="sb-input text-xs">
                            <option value="Spam or misleading content">Spam / Contenu trompeur / محتوى مزعج</option>
                            <option value="Harassment or hate speech">Harassment / Discours haineux / إساءة أو كراهية</option>
                            <option value="Violence or harmful behavior">Violence / Comportement dangereux / عنف أو ضرر</option>
                            <option value="Inappropriate media or nudity">Inappropriate media / Contenu inapproprié / محتوى غير لائق</option>
                            <option value="Impersonation or fake account">Fake account / Usurpation / انتحال شخصية</option>
                            <option value="Other policy violation">Other violation / Autre infraction / مخالفة أخرى</option>
                        </select>
                    </div>

                    <div>
                        <label class="block text-xs font-extrabold mb-1">{{ $t('report_details_label') }}</label>
                        <textarea v-model="reportDetails" rows="3" class="sb-input resize-none text-xs"></textarea>
                    </div>

                    <div class="flex justify-end gap-2 pt-2 border-t-2 border-blue-100 dark:border-slate-800">
                        <button type="button" @click="closeReport" class="sb-btn-outline text-xs">{{ $t('cancel') }}</button>
                        <button type="submit" :disabled="submittingReport" class="sb-btn-danger text-xs">
                            🚩 {{ $t('report_submit') }}
                        </button>
                    </div>
                </form>
            </div>
        </div>

        <!-- Mobile Bottom Navigation Bar (Full Lite Services + Messenger + Notifications + Admin) -->
        <nav class="md:hidden fixed bottom-0 inset-x-0 h-14 bg-white dark:bg-slate-900 border-t border-slate-200 dark:border-slate-800 flex items-center justify-around z-40 px-1 shadow-lg">
            <router-link to="/" exact class="p-2 rounded-xl" :class="$route.path === '/' ? 'text-blue-600 bg-blue-50 dark:bg-slate-800' : 'text-slate-500'">
                <svg class="w-5 h-5 fill-current" viewBox="0 0 24 24"><path d="M12 3l9 8h-3v9h-5v-6H11v6H6v-9H3l9-8z"/></svg>
            </router-link>
            <router-link to="/pages" class="p-2 rounded-xl text-xs font-extrabold" :class="$route.path.startsWith('/pages') ? 'text-blue-600 bg-blue-50 dark:bg-slate-800' : 'text-slate-500'">
                🚩
            </router-link>
            <router-link to="/groups" class="p-2 rounded-xl" :class="$route.path.startsWith('/groups') ? 'text-blue-600 bg-blue-50 dark:bg-slate-800' : 'text-slate-500'">
                <svg class="w-5 h-5 fill-current" viewBox="0 0 24 24"><path d="M12 12.75c1.63 0 3.07.39 4.24.9 1.08.48 1.76 1.56 1.76 2.73V18H6v-1.61c0-1.18.68-2.26 1.76-2.73 1.17-.52 2.61-.91 4.24-.91zM4 13c1.1 0 2-.9 2-2s-.9-2-2-2-2 .9-2 2 .9 2 2 2zm18 0c1.1 0 2-.9 2-2s-.9-2-2-2-2 .9-2 2 .9 2 2 2zm-10-2c1.66 0 3-1.34 3-3s-1.34-3-3-3-3 1.34-3 3 1.34 3 3 3z"/></svg>
            </router-link>
            <router-link to="/search" class="p-2 rounded-xl text-xs font-extrabold" :class="$route.path.startsWith('/search') ? 'text-blue-600 bg-blue-50 dark:bg-slate-800' : 'text-slate-500'">
                🔍
            </router-link>
            <router-link to="/messages" class="p-2 rounded-xl relative" :class="$route.path.startsWith('/messages') ? 'text-blue-600 bg-blue-50 dark:bg-slate-800' : 'text-slate-500'">
                <svg class="w-5 h-5 fill-current" viewBox="0 0 24 24"><path d="M20 2H4c-1.1 0-2 .9-2 2v18l4-4h14c1.1 0 2-.9 2-2V4c0-1.1-.9-2-2-2z"/></svg>
                <span v-if="counts.unread_messages > 0" class="absolute top-0.5 right-0 bg-red-600 text-white text-[9px] font-bold rounded-full px-1">{{ counts.unread_messages }}</span>
            </router-link>
            <router-link to="/notifications" class="p-2 rounded-xl relative" :class="$route.path === '/notifications' ? 'text-blue-600 bg-blue-50 dark:bg-slate-800' : 'text-slate-500'">
                <svg class="w-5 h-5 fill-current" viewBox="0 0 24 24"><path d="M12 22c1.1 0 2-.9 2-2h-4c0 1.1.9 2 2 2zm6-6v-5c0-3.07-1.63-5.64-4.5-6.32V4c0-.83-.67-1.5-1.5-1.5s-1.5.67-1.5 1.5v.68C7.64 5.36 6 7.92 6 11v5l-2 2v1h16v-1l-2-2z"/></svg>
                <span v-if="counts.unread_notifications > 0" class="absolute top-0.5 right-0 bg-red-600 text-white text-[9px] font-bold rounded-full px-1">{{ counts.unread_notifications }}</span>
            </router-link>
            <router-link v-if="isSuperAdmin" to="/admin/dashboard" class="p-2 rounded-xl text-xs font-extrabold" :class="$route.path.startsWith('/admin') ? 'text-amber-600 bg-amber-50 dark:bg-slate-800' : 'text-amber-600'">
                👑
            </router-link>
            <router-link v-else to="/dashboard" class="p-2 rounded-xl" :class="$route.path.startsWith('/dashboard') ? 'text-blue-600 bg-blue-50 dark:bg-slate-800' : 'text-slate-500'">
                <span class="text-sm font-extrabold">⚙️</span>
            </router-link>
        </nav>
    </div>
</template>

<script>
import { mapGetters } from 'vuex';
import Nav from './Nav';
import Sidebar from './Sidebar';
import RightContactsPanel from './RightContactsPanel';

export default {
    name: 'App',
    components: {
        Nav,
        Sidebar,
        RightContactsPanel,
    },
    data() {
        return {
            syncTimer: null,
            reportReason: 'Spam or misleading content',
            reportDetails: '',
            submittingReport: false,
        };
    },
    computed: {
        ...mapGetters(['counts', 'toast', 'reportModal', 'isSuperAdmin']),
        isDashboardLayout() {
            const p = this.$route.path || '';
            return (
                p.startsWith('/admin') ||
                p.startsWith('/moderator') ||
                p.startsWith('/dashboard') ||
                /^\/pages\/[^/]+\/manage/.test(p) ||
                /^\/groups\/[^/]+\/manage/.test(p)
            );
        },
    },
    async mounted() {
        await this.$store.dispatch('fetchMe');
        await this.$store.dispatch('pollRealtime');

        this.syncTimer = setInterval(() => {
            if (!document.hidden) {
                this.$store.dispatch('pollRealtime');
            }
        }, 4500);
    },
    beforeDestroy() {
        if (this.syncTimer) {
            clearInterval(this.syncTimer);
        }
    },
    methods: {
        closeReport() {
            this.reportDetails = '';
            this.$store.dispatch('closeReportModal');
        },
        async submitGlobalReport() {
            if (this.submittingReport || !this.reportModal.targetId) return;
            this.submittingReport = true;
            try {
                await axios.post('/api/reports', {
                    target_type: this.reportModal.targetType,
                    target_id: this.reportModal.targetId,
                    reason: this.reportReason,
                    details: this.reportDetails,
                });
                this.closeReport();
                this.$store.dispatch('showToast', this.$t('report_sent_toast'));
            } catch (e) {
                const msg = (e.response && e.response.data && e.response.data.message) || 'Error submitting report';
                this.$store.dispatch('showToast', { message: msg, type: 'error' });
            } finally {
                this.submittingReport = false;
            }
        },
    },
};
</script>
