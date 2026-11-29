import Vue from 'vue';
import Vuex from 'vuex';

Vue.use(Vuex);

function applyDomPreferences(locale, darkMode) {
    const html = document.documentElement;
    html.setAttribute('lang', locale || 'fr');
    html.setAttribute('dir', locale === 'ar' ? 'rtl' : 'ltr');
    if (darkMode) {
        html.classList.add('dark');
    } else {
        html.classList.remove('dark');
    }
}

const savedLocale = localStorage.getItem('setifbook_locale') || 'ar';
const savedDark = localStorage.getItem('setifbook_dark') === '1';
applyDomPreferences(savedLocale, savedDark);

let toastTimeoutId = null;

export default new Vuex.Store({
    state: {
        authUser: null,
        counts: {
            pending_friend_requests: 0,
            unread_notifications: 0,
            unread_messages: 0,
            friends: 0,
            open_reports: 0,
        },
        ownedPages: [],
        joinedGroups: [],
        friendsPresence: [],
        locale: savedLocale,
        darkMode: savedDark,
        activeConversationId: 0,
        toast: null,
        reportModal: {
            open: false,
            targetType: 'post',
            targetId: 0,
            targetTitle: '',
        },
    },
    getters: {
        authUser: (state) => state.authUser,
        isSuperAdmin: (state) => !!(state.authUser && state.authUser.is_super_admin),
        isPlatformModerator: (state) => !!(state.authUser && (state.authUser.is_platform_moderator || state.authUser.is_super_admin)),
        counts: (state) => state.counts,
        ownedPages: (state) => state.ownedPages,
        joinedGroups: (state) => state.joinedGroups,
        friendsPresence: (state) => state.friendsPresence,
        locale: (state) => state.locale,
        isRtl: (state) => state.locale === 'ar',
        darkMode: (state) => state.darkMode,
        toast: (state) => state.toast,
        reportModal: (state) => state.reportModal,
    },
    mutations: {
        SET_ME_PAYLOAD(state, payload) {
            state.authUser = payload.user || null;
            if (payload.counts) {
                state.counts = { ...state.counts, ...payload.counts };
            }
            state.ownedPages = payload.owned_pages || [];
            state.joinedGroups = payload.joined_groups || [];

            if (payload.user) {
                if (!localStorage.getItem('setifbook_locale') && payload.user.locale) {
                    state.locale = payload.user.locale;
                    localStorage.setItem('setifbook_locale', state.locale);
                }
                if (localStorage.getItem('setifbook_dark') === null && typeof payload.user.dark_mode === 'boolean') {
                    state.darkMode = payload.user.dark_mode;
                    localStorage.setItem('setifbook_dark', state.darkMode ? '1' : '0');
                }
                applyDomPreferences(state.locale, state.darkMode);
            }
        },
        UPDATE_USER(state, user) {
            state.authUser = { ...(state.authUser || {}), ...user };
        },
        SET_COUNTS(state, counts) {
            state.counts = { ...state.counts, ...counts };
        },
        SET_FRIENDS_PRESENCE(state, list) {
            state.friendsPresence = list || [];
        },
        SET_LOCALE(state, locale) {
            state.locale = locale;
            localStorage.setItem('setifbook_locale', locale);
            applyDomPreferences(state.locale, state.darkMode);
        },
        SET_DARK_MODE(state, dark) {
            state.darkMode = !!dark;
            localStorage.setItem('setifbook_dark', state.darkMode ? '1' : '0');
            applyDomPreferences(state.locale, state.darkMode);
        },
        SET_ACTIVE_CONVERSATION(state, id) {
            state.activeConversationId = id || 0;
        },
        SET_TOAST(state, toast) {
            state.toast = toast;
        },
        SET_REPORT_MODAL(state, modal) {
            state.reportModal = modal;
        },
    },
    actions: {
        showToast({ commit }, payload) {
            const toast = typeof payload === 'string'
                ? { message: payload, type: 'success' }
                : { message: payload.message, type: payload.type || 'success' };
            commit('SET_TOAST', toast);
            if (toastTimeoutId) clearTimeout(toastTimeoutId);
            toastTimeoutId = setTimeout(() => {
                commit('SET_TOAST', null);
            }, 3800);
        },
        openReportModal({ commit }, { targetType, targetId, targetTitle = '' }) {
            commit('SET_REPORT_MODAL', {
                open: true,
                targetType,
                targetId,
                targetTitle,
            });
        },
        closeReportModal({ commit }) {
            commit('SET_REPORT_MODAL', {
                open: false,
                targetType: 'post',
                targetId: 0,
                targetTitle: '',
            });
        },
        async fetchMe({ commit }) {
            try {
                const { data } = await axios.get('/api/me');
                commit('SET_ME_PAYLOAD', data);
                return data;
            } catch (e) {
                return null;
            }
        },
        async changeLocale({ commit, state }, locale) {
            commit('SET_LOCALE', locale);
            if (state.authUser) {
                try {
                    await axios.put('/api/me', { locale });
                } catch (e) {}
            }
        },
        async toggleDarkMode({ commit, state }) {
            const next = !state.darkMode;
            commit('SET_DARK_MODE', next);
            if (state.authUser) {
                try {
                    await axios.put('/api/me', { dark_mode: next });
                } catch (e) {}
            }
        },
        async pollRealtime({ commit, state }) {
            if (!state.authUser) return null;
            try {
                const { data } = await axios.get('/api/realtime/sync', {
                    params: {
                        active_conversation_id: state.activeConversationId || 0,
                    },
                });
                if (data.counts) {
                    commit('SET_COUNTS', data.counts);
                }
                if (data.friends_presence) {
                    commit('SET_FRIENDS_PRESENCE', data.friends_presence);
                }
                return data;
            } catch (e) {
                return null;
            }
        },
    },
});
