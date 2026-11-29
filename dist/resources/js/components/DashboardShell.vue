<template>
    <div class="flex min-h-full w-full bg-blue-50/60 dark:bg-slate-900">
        <!-- Mobile Drawer Overlay -->
        <div
            v-if="mobileOpen"
            @click="mobileOpen = false"
            class="fixed inset-0 bg-slate-900/60 z-40 lg:hidden"></div>

        <!-- Collapsible Scoped Dashboard Sidebar -->
        <aside
            class="bg-white dark:bg-slate-900 border-e-2 border-blue-500 dark:border-blue-800 flex flex-col justify-between transition-all duration-200 z-40 shrink-0"
            :class="[
                collapsed ? 'lg:w-20' : 'lg:w-64',
                mobileOpen ? 'fixed inset-y-0 start-0 w-64 flex shadow-2xl' : 'hidden lg:flex'
            ]">
            <div class="p-3.5 space-y-3 overflow-y-auto">
                <!-- Header & Collapse Toggle -->
                <div class="flex items-center justify-between gap-2 pb-3 border-b-2 border-blue-100 dark:border-slate-800">
                    <div v-if="!collapsed || mobileOpen" class="min-w-0">
                        <span class="inline-block px-2 py-0.5 rounded-md text-[10px] font-extrabold uppercase tracking-wider bg-blue-100 dark:bg-blue-900/60 text-blue-700 dark:text-blue-300">
                            {{ badge }}
                        </span>
                        <h2 class="mt-1 text-sm font-extrabold text-slate-900 dark:text-white truncate">
                            {{ title }}
                        </h2>
                    </div>
                    <button
                        @click="toggleSidebar"
                        class="w-8 h-8 rounded-lg flex items-center justify-center bg-blue-50 dark:bg-slate-800 border border-blue-300 dark:border-blue-700 text-blue-700 dark:text-blue-300 hover:bg-blue-600 hover:text-white transition shrink-0"
                        title="Toggle Sidebar">
                        <span class="text-xs font-extrabold">{{ collapsed && !mobileOpen ? '☰' : '⇤' }}</span>
                    </button>
                </div>

                <!-- Navigation Items -->
                <nav class="space-y-1.5">
                    <router-link
                        v-for="item in items"
                        :key="item.to"
                        :to="item.to"
                        :exact="!!item.exact"
                        @click.native="mobileOpen = false"
                        class="flex items-center justify-between gap-2.5 px-3 py-2.5 rounded-xl text-xs font-extrabold border-2 transition"
                        :class="isItemActive(item)
                            ? 'bg-blue-600 text-white border-blue-700 shadow-sm'
                            : 'bg-white dark:bg-slate-800/80 text-slate-700 dark:text-slate-200 border-blue-100 dark:border-slate-800 hover:border-blue-500'">
                        <div class="flex items-center gap-2.5 min-w-0">
                            <span class="text-base shrink-0">{{ item.icon }}</span>
                            <span v-if="!collapsed || mobileOpen" class="truncate">{{ item.label }}</span>
                        </div>
                        <span
                            v-if="(!collapsed || mobileOpen) && item.count > 0"
                            class="px-1.5 py-0.5 rounded-full text-[10px] font-extrabold bg-red-600 text-white shrink-0">
                            {{ item.count }}
                        </span>
                    </router-link>
                </nav>
            </div>

            <!-- Back Link & Developer Info -->
            <div class="p-3.5 border-t border-slate-200 dark:border-slate-800 space-y-2.5">
                <router-link
                    v-if="backLink"
                    :to="backLink"
                    class="flex items-center justify-center gap-2 px-3 py-2 rounded-xl text-xs font-extrabold bg-blue-50 dark:bg-slate-800 text-blue-700 dark:text-blue-300 border border-blue-300 dark:border-slate-700 hover:border-blue-600 transition">
                    <span>↩</span>
                    <span v-if="!collapsed || mobileOpen" class="truncate">{{ backLabel || $t('back_to_feed') }}</span>
                </router-link>

                <div v-if="!collapsed || mobileOpen" class="p-2.5 rounded-xl bg-slate-50 dark:bg-slate-800/80 border border-slate-200 dark:border-slate-700 text-[11px] space-y-0.5 text-center">
                    <p class="font-extrabold text-blue-700 dark:text-blue-300">د. محمد سعودي | Dr Saoudi Mohamed</p>
                    <a href="tel:+213657348908" dir="ltr" class="block font-bold text-slate-600 dark:text-slate-300 hover:text-blue-600">+213 657 34 89 08</a>
                </div>
            </div>
        </aside>

        <!-- Main Workspace Content -->
        <div class="flex-1 min-w-0 p-3.5 md:p-6 space-y-5">
            <!-- Mobile Header Bar -->
            <div class="flex lg:hidden items-center justify-between gap-3 p-3 rounded-2xl bg-white dark:bg-slate-800 border-2 border-blue-400 dark:border-blue-700 shadow-sm">
                <div class="flex items-center gap-2.5 min-w-0">
                    <button
                        @click="mobileOpen = true"
                        class="px-3 py-1.5 rounded-xl bg-blue-600 text-white text-xs font-extrabold">
                        ☰ Menu
                    </button>
                    <h1 class="text-sm font-extrabold truncate">{{ title }}</h1>
                </div>
                <router-link v-if="backLink" :to="backLink" class="text-xs font-extrabold text-blue-600 hover:underline shrink-0">
                    ↩
                </router-link>
            </div>

            <slot />
        </div>
    </div>
</template>

<script>
export default {
    name: 'DashboardShell',
    props: {
        title: { type: String, required: true },
        badge: { type: String, default: 'DASHBOARD' },
        items: { type: Array, required: true },
        backLink: { type: String, default: '/' },
        backLabel: { type: String, default: '' },
    },
    data() {
        return {
            collapsed: false,
            mobileOpen: false,
        };
    },
    methods: {
        toggleSidebar() {
            if (this.mobileOpen) {
                this.mobileOpen = false;
            } else {
                this.collapsed = !this.collapsed;
            }
        },
        isItemActive(item) {
            if (item.exact) {
                return this.$route.path === item.to;
            }
            return this.$route.path === item.to || this.$route.path.startsWith(item.to + '/');
        },
    },
};
</script>
