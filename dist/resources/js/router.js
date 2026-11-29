import Vue from 'vue';
import VueRouter from 'vue-router';
import NewsFeed from './views/NewsFeed';
import ProfileView from './views/ProfileView';
import FriendsView from './views/FriendsView';
import MessengerView from './views/MessengerView';
import PagesIndexView from './views/PagesIndexView';
import PageDetailView from './views/PageDetailView';
import GroupsIndexView from './views/GroupsIndexView';
import GroupDetailView from './views/GroupDetailView';
import NotificationsView from './views/NotificationsView';
import SearchView from './views/SearchView';
import SinglePostView from './views/SinglePostView';
import MedicalPortalView from './views/MedicalPortalView';

// Multi-Level Admin & User Dashboards
import SuperAdminDashboard from './views/dashboards/SuperAdminDashboard';
import ModeratorDashboard from './views/dashboards/ModeratorDashboard';
import UserDashboard from './views/dashboards/UserDashboard';
import PageAdminDashboard from './views/dashboards/PageAdminDashboard';
import GroupAdminDashboard from './views/dashboards/GroupAdminDashboard';

Vue.use(VueRouter);

const router = new VueRouter({
    mode: 'history',
    routes: [
        // Core Social Platform & Medical Portal
        { path: '/', name: 'home', component: NewsFeed },
        { path: '/medical', name: 'medical', component: MedicalPortalView },
        { path: '/friends', name: 'friends', component: FriendsView },
        { path: '/messages', name: 'messages', component: MessengerView },
        { path: '/messages/:userId', name: 'messages.user', component: MessengerView },
        { path: '/pages', name: 'pages', component: PagesIndexView },
        { path: '/groups', name: 'groups', component: GroupsIndexView },
        { path: '/notifications', name: 'notifications', component: NotificationsView },
        { path: '/search', name: 'search', component: SearchView },
        { path: '/users/:userId', name: 'user.show', component: ProfileView },
        { path: '/posts/:postId', name: 'posts.show', component: SinglePostView },

        // Level 1: Super Admin Dashboard
        { path: '/admin', redirect: '/admin/dashboard' },
        { path: '/admin/dashboard', name: 'admin.dashboard', component: SuperAdminDashboard },
        { path: '/admin/ai', name: 'admin.ai', component: SuperAdminDashboard },
        { path: '/admin/users', name: 'admin.users', component: SuperAdminDashboard },
        { path: '/admin/content', name: 'admin.content', component: SuperAdminDashboard },
        { path: '/admin/pages', name: 'admin.pages', component: SuperAdminDashboard },
        { path: '/admin/groups', name: 'admin.groups', component: SuperAdminDashboard },
        { path: '/admin/reports', name: 'admin.reports', component: SuperAdminDashboard },
        { path: '/admin/settings', name: 'admin.settings', component: SuperAdminDashboard },

        // Level 2: User Personal Dashboard
        { path: '/dashboard', name: 'dashboard.home', component: UserDashboard },
        { path: '/dashboard/profile', name: 'dashboard.profile', component: UserDashboard },
        { path: '/dashboard/posts', name: 'dashboard.posts', component: UserDashboard },
        { path: '/dashboard/friends', name: 'dashboard.friends', component: UserDashboard },
        { path: '/dashboard/activity', name: 'dashboard.activity', component: UserDashboard },
        { path: '/dashboard/privacy', name: 'dashboard.privacy', component: UserDashboard },

        // Level 3: Page Admin Dashboard (placed before /pages/:id so specific routes match first)
        { path: '/pages/:pageId/manage', name: 'pages.manage', component: PageAdminDashboard },
        { path: '/pages/:pageId/manage/posts', name: 'pages.manage.posts', component: PageAdminDashboard },
        { path: '/pages/:pageId/manage/followers', name: 'pages.manage.followers', component: PageAdminDashboard },
        { path: '/pages/:pageId/manage/roles', name: 'pages.manage.roles', component: PageAdminDashboard },
        { path: '/pages/:pageId/manage/settings', name: 'pages.manage.settings', component: PageAdminDashboard },
        { path: '/pages/:id', name: 'pages.show', component: PageDetailView },

        // Level 4: Group Admin Dashboard (placed before /groups/:id so specific routes match first)
        { path: '/groups/:groupId/manage', name: 'groups.manage', component: GroupAdminDashboard },
        { path: '/groups/:groupId/manage/members', name: 'groups.manage.members', component: GroupAdminDashboard },
        { path: '/groups/:groupId/manage/posts', name: 'groups.manage.posts', component: GroupAdminDashboard },
        { path: '/groups/:groupId/manage/requests', name: 'groups.manage.requests', component: GroupAdminDashboard },
        { path: '/groups/:groupId/manage/roles', name: 'groups.manage.roles', component: GroupAdminDashboard },
        { path: '/groups/:groupId/manage/settings', name: 'groups.manage.settings', component: GroupAdminDashboard },
        { path: '/groups/:id', name: 'groups.show', component: GroupDetailView },

        // Level 5: Platform Moderator Dashboard
        { path: '/moderator', redirect: '/moderator/dashboard' },
        { path: '/moderator/dashboard', name: 'moderator.dashboard', component: ModeratorDashboard },
        { path: '/moderator/reports', name: 'moderator.reports', component: ModeratorDashboard },
        { path: '/moderator/content', name: 'moderator.content', component: ModeratorDashboard },
    ],
    scrollBehavior() {
        return { x: 0, y: 0 };
    },
});

router.beforeEach((to, from, next) => {
    const isGuest = typeof window !== 'undefined' && Boolean(window.SETIFBOOK_IS_GUEST);
    if (!isGuest) {
        return next();
    }
    const p = to.path || '/';
    const requiresAuth =
        p.startsWith('/messages') ||
        p.startsWith('/friends') ||
        p.startsWith('/notifications') ||
        p.startsWith('/dashboard') ||
        p.startsWith('/admin') ||
        p.startsWith('/moderator') ||
        p.includes('/manage');

    if (requiresAuth) {
        window.location.href = '/login';
        return;
    }
    next();
});

export default router;
