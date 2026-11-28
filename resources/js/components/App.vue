<template>
    <div class="flex flex-col flex-1 h-screen overflow-y-hidden bg-blue-50">
        <Nav></Nav>

        <div class="flex overflow-y-hidden flex-1">
            <Sidebar class="hidden md:block"></Sidebar>
            <div class="overflow-y-auto overflow-x-hidden flex-1">
                <router-view :key="$route.fullPath"></router-view>
            </div>
        </div>
    </div>
</template>

<script>
import Nav from "./Nav";
import Sidebar from "./Sidebar";

export default {
    name: 'App',
    components: {
        Nav,
        Sidebar
    },
    mounted() {
        this.$store.dispatch('fetchAuthUser');
    },
    created() {
        this.$store.dispatch('setPageTitle', this.$route.meta.title);
    },
    watch: {
        $route(to, from) {
            this.$store.dispatch('setPageTitle', to.meta.title);
        }
    }
}
</script>
