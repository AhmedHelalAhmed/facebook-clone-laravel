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

Vue.use(VueRouter);

const router = new VueRouter({
    mode: 'history',
    routes: [
        { path: '/', name: 'home', component: NewsFeed },
        { path: '/friends', name: 'friends', component: FriendsView },
        { path: '/messages', name: 'messages', component: MessengerView },
        { path: '/messages/:userId', name: 'messages.user', component: MessengerView },
        { path: '/pages', name: 'pages', component: PagesIndexView },
        { path: '/pages/:id', name: 'pages.show', component: PageDetailView },
        { path: '/groups', name: 'groups', component: GroupsIndexView },
        { path: '/groups/:id', name: 'groups.show', component: GroupDetailView },
        { path: '/notifications', name: 'notifications', component: NotificationsView },
        { path: '/search', name: 'search', component: SearchView },
        { path: '/users/:userId', name: 'user.show', component: ProfileView },
        { path: '/posts/:postId', name: 'posts.show', component: SinglePostView },
    ],
    scrollBehavior() {
        return { x: 0, y: 0 };
    },
});

export default router;
