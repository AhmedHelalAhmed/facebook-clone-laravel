import Vue from 'vue';
import router from './router';
import App from './components/App';
import AuthTopBar from './components/AuthTopBar';
import store from './store';
import { translate } from './i18n/translations';
import { avatarFallback, formatTimeAgo } from './utils/media';

require('./bootstrap');

Vue.mixin({
    methods: {
        $t(key, params = {}) {
            return translate(this.$store.state.locale || 'fr', key, params);
        },
        $avatar(src, name) {
            return src || avatarFallback(name || 'S');
        },
        $timeAgo(iso) {
            return formatTimeAgo(iso, this.$store.state.locale || 'fr');
        },
    },
});

const app = new Vue({
    el: '#app',
    components: {
        App,
        AuthTopBar,
    },
    router,
    store,
});
