<template>
    <DashboardShell
        :title="$t('super_admin_title')"
        badge="SUPER ADMIN · LEVEL 1"
        :items="navItems"
        back-link="/">

        <!-- Access Denied Fallback -->
        <div v-if="forbidden" class="sb-card p-8 text-center space-y-3">
            <p class="text-lg font-extrabold text-red-600">⛔ 403 — {{ tr('Accès réservé au Super Administrateur', 'صلاحية خاصة بالمدير العام فقط', 'Restricted to Super Administrators') }}</p>
            <router-link to="/" class="sb-btn-primary inline-block">{{ $t('back_to_feed') }}</router-link>
        </div>

        <template v-else>
            <div class="mb-4 px-4 py-2.5 rounded-xl bg-emerald-50 dark:bg-emerald-900/30 border border-emerald-300 dark:border-emerald-700 flex flex-wrap items-center justify-between gap-2 text-xs">
                <span class="font-extrabold text-emerald-800 dark:text-emerald-300">
                    👑 {{ tr('Super Admin réservé exclusivement au tout premier compte créé sur la plateforme.', 'صلاحية المدير العام محصورة حصرياً في أول حساب منشأ بالمنصة فقط.', 'Super Admin is strictly reserved for the very first account created on the platform.') }}
                </span>
                <router-link to="/admin/ai" class="font-extrabold text-blue-700 dark:text-blue-300 hover:underline">
                    🤖 {{ tr('Ouvrir Studio IA OpenRouter →', 'فتح مركز الذكاء الاصطناعي OpenRouter →', 'Open OpenRouter AI Studio →') }}
                </router-link>
            </div>

            <!-- 1. OVERVIEW (/admin/dashboard) -->
            <div v-if="section === 'dashboard'" class="space-y-5">
                <div class="grid grid-cols-2 md:grid-cols-3 xl:grid-cols-6 gap-3">
                    <div v-for="card in statCards" :key="card.label" class="sb-card-subtle p-4 space-y-1">
                        <div class="flex items-center justify-between text-xs font-bold text-slate-500 dark:text-slate-400">
                            <span>{{ card.label }}</span>
                            <span>{{ card.icon }}</span>
                        </div>
                        <p class="text-2xl font-extrabold text-blue-700 dark:text-blue-300">{{ card.value }}</p>
                    </div>
                </div>

                <SimpleBarChart
                    :title="tr('Croissance & Activité (7 derniers jours)', 'إحصائيات النمو والنشاط (آخر 7 أيام)', 'Platform Growth & Activity (Last 7 Days)')"
                    :data="overview.growth_chart"
                    :series="[
                        { key: 'users', label: tr('Utilisateurs', 'مستخدمون', 'Users'), color: '#2563eb' },
                        { key: 'posts', label: tr('Publications', 'منشورات', 'Posts'), color: '#10b981' },
                        { key: 'comments', label: tr('Commentaires', 'تعليقات', 'Comments'), color: '#f59e0b' },
                        { key: 'reports', label: tr('Signalements', 'بلاغات', 'Reports'), color: '#ef4444' },
                    ]" />

                <!-- Recent Audit Trail -->
                <div class="sb-card-subtle p-4 md:p-5 space-y-3">
                    <div class="flex items-center justify-between">
                        <h3 class="text-sm font-extrabold">{{ tr('Journal d’audit récent (Audit Logs)', 'سجل العمليات الإدارية الأخير', 'Recent Administrative Audit Log') }}</h3>
                        <router-link to="/admin/settings" class="text-xs font-extrabold text-blue-600 hover:underline">
                            {{ tr('Voir tout', 'عرض الكل', 'View all') }} →
                        </router-link>
                    </div>
                    <div v-if="overview.recent_audit.length === 0" class="text-xs text-slate-500 py-4 text-center">{{ $t('no_results') }}</div>
                    <div v-else class="overflow-x-auto">
                        <table class="w-full text-xs text-start">
                            <thead>
                                <tr class="border-b-2 border-blue-100 dark:border-slate-800 text-slate-500">
                                    <th class="py-2 px-2 text-start">{{ tr('Acteur', 'المنفّذ', 'Actor') }}</th>
                                    <th class="py-2 px-2 text-start">{{ tr('Action', 'العملية', 'Action') }}</th>
                                    <th class="py-2 px-2 text-start">{{ tr('Cible', 'الهدف', 'Target') }}</th>
                                    <th class="py-2 px-2 text-start">IP</th>
                                    <th class="py-2 px-2 text-start">{{ tr('Date', 'التاريخ', 'Time') }}</th>
                                </tr>
                            </thead>
                            <tbody>
                                <tr v-for="log in overview.recent_audit" :key="log.id" class="border-b border-blue-50 dark:border-slate-800/70">
                                    <td class="py-2 px-2 font-bold">{{ log.actor ? log.actor.name : 'System' }}</td>
                                    <td class="py-2 px-2"><span class="px-2 py-0.5 rounded bg-blue-50 dark:bg-slate-800 font-bold text-blue-700 dark:text-blue-300">{{ log.action }}</span></td>
                                    <td class="py-2 px-2">{{ log.target_type }} #{{ log.target_id || '-' }}</td>
                                    <td class="py-2 px-2 text-slate-400">{{ log.ip_address || '-' }}</td>
                                    <td class="py-2 px-2 text-slate-500">{{ $timeAgo(log.created_at) }}</td>
                                </tr>
                            </tbody>
                        </table>
                    </div>
                </div>
            </div>

            <!-- 2. USERS MANAGEMENT (/admin/users) -->
            <div v-else-if="section === 'users'" class="space-y-4">
                <div class="sb-card-subtle p-4 flex flex-wrap items-center justify-between gap-3">
                    <div class="flex flex-wrap items-center gap-2 flex-1">
                        <input v-model="userFilters.q" @keyup.enter="loadUsers(1)" type="text" :placeholder="tr('Rechercher nom ou email...', 'بحث بالاسم أو البريد...', 'Search name or email...')" class="sb-input max-w-xs text-xs py-2">
                        <select v-model="userFilters.status" @change="loadUsers(1)" class="sb-input w-auto text-xs py-2">
                            <option value="">{{ tr('Tous statuts', 'كل الحالات', 'All Statuses') }}</option>
                            <option value="active">Active</option>
                            <option value="disabled">Disabled</option>
                            <option value="suspended">Suspended</option>
                            <option value="banned">Banned</option>
                        </select>
                        <select v-model="userFilters.role" @change="loadUsers(1)" class="sb-input w-auto text-xs py-2">
                            <option value="">{{ tr('Tous rôles', 'كل الأدوار', 'All Roles') }}</option>
                            <option value="super_admin">Super Admin</option>
                            <option value="platform_moderator">Platform Moderator</option>
                        </select>
                        <select v-model="userFilters.sort" @change="loadUsers(1)" class="sb-input w-auto text-xs py-2">
                            <option value="newest">{{ tr('Plus récents', 'الأحدث', 'Newest') }}</option>
                            <option value="oldest">{{ tr('Plus anciens', 'الأقدم', 'Oldest') }}</option>
                            <option value="name">{{ tr('Nom A-Z', 'الاسم', 'Name A-Z') }}</option>
                        </select>
                        <button @click="loadUsers(1)" class="sb-btn-primary text-xs py-2 px-4">🔍 {{ tr('Filtrer', 'تصفية', 'Filter') }}</button>
                    </div>
                    <span class="text-xs font-extrabold text-blue-700 dark:text-blue-300">Total: {{ usersPagination.total }}</span>
                </div>

                <div class="sb-card-subtle overflow-x-auto">
                    <table class="w-full text-xs">
                        <thead class="bg-blue-50 dark:bg-slate-800 text-slate-600 dark:text-slate-300">
                            <tr>
                                <th class="py-3 px-3 text-start">{{ tr('Utilisateur', 'المستخدم', 'User') }}</th>
                                <th class="py-3 px-3 text-start">Email</th>
                                <th class="py-3 px-3 text-start">{{ tr('Rôle Plateforme', 'الدور', 'Platform Role') }}</th>
                                <th class="py-3 px-3 text-start">{{ tr('Statut', 'الحالة', 'Status') }}</th>
                                <th class="py-3 px-3 text-start">{{ tr('Activité', 'النشاط', 'Stats') }}</th>
                                <th class="py-3 px-3 text-end">{{ tr('Actions', 'الإجراءات', 'Actions') }}</th>
                            </tr>
                        </thead>
                        <tbody>
                            <tr v-for="u in usersList" :key="u.id" class="border-t border-blue-100 dark:border-slate-800">
                                <td class="py-3 px-3">
                                    <div class="flex items-center gap-2.5">
                                        <img :src="$avatar(u.avatar, u.name)" class="w-8 h-8 rounded-full object-cover border border-blue-400">
                                        <div>
                                            <router-link :to="'/users/' + u.id" class="font-extrabold hover:text-blue-600">{{ u.name }}</router-link>
                                            <p class="text-[10px] text-slate-400">#{{ u.id }} · {{ u.is_online ? '🟢 Online' : '⚪ Offline' }}</p>
                                        </div>
                                    </div>
                                </td>
                                <td class="py-3 px-3 font-mono text-[11px]">{{ u.email }}</td>
                                <td class="py-3 px-3">
                                    <select
                                        :value="primaryPlatformRole(u)"
                                        @change="changeUserRole(u, $event.target.value)"
                                        class="px-2 py-1 rounded-lg border border-blue-300 dark:border-blue-700 bg-white dark:bg-slate-800 font-bold text-[11px]">
                                        <option value="regular_user">Regular User</option>
                                        <option value="platform_moderator">Moderator</option>
                                        <option value="super_admin">Super Admin</option>
                                    </select>
                                </td>
                                <td class="py-3 px-3">
                                    <span class="px-2 py-0.5 rounded-full font-extrabold text-[10px]"
                                          :class="statusBadgeClass(u.account_status)">
                                        {{ u.account_status }}
                                    </span>
                                </td>
                                <td class="py-3 px-3 text-slate-500">
                                    {{ u.posts_count }} posts · {{ u.friends_count }} friends
                                </td>
                                <td class="py-3 px-3">
                                    <div class="flex flex-wrap items-center justify-end gap-1">
                                        <button @click="inspectUser(u)" class="px-2 py-1 rounded bg-blue-50 dark:bg-slate-800 text-blue-700 dark:text-blue-300 font-bold border border-blue-200" title="Inspect & Edit">📋</button>
                                        <button v-if="u.account_status !== 'active'" @click="runUserAction(u, 'activate')" class="px-2 py-1 rounded bg-emerald-600 text-white font-bold">✓ Activate</button>
                                        <button v-if="u.account_status === 'active'" @click="runUserAction(u, 'suspend', 7)" class="px-2 py-1 rounded bg-amber-500 text-white font-bold">⏸ 7d</button>
                                        <button v-if="u.account_status !== 'disabled'" @click="runUserAction(u, 'disable')" class="px-2 py-1 rounded bg-slate-600 text-white font-bold">Disable</button>
                                        <button v-if="u.account_status !== 'banned'" @click="promptBanUser(u)" class="px-2 py-1 rounded bg-red-600 text-white font-bold">🚫 Ban</button>
                                        <button @click="confirmDeleteUser(u)" class="px-2 py-1 rounded bg-red-100 text-red-700 font-bold border border-red-300">🗑️</button>
                                    </div>
                                </td>
                            </tr>
                        </tbody>
                    </table>
                </div>

                <!-- Pagination -->
                <div v-if="usersPagination.last_page > 1" class="flex items-center justify-center gap-2">
                    <button :disabled="usersPagination.current_page <= 1" @click="loadUsers(usersPagination.current_page - 1)" class="sb-btn-outline text-xs py-1.5 px-3">← Prev</button>
                    <span class="text-xs font-extrabold">{{ usersPagination.current_page }} / {{ usersPagination.last_page }}</span>
                    <button :disabled="usersPagination.current_page >= usersPagination.last_page" @click="loadUsers(usersPagination.current_page + 1)" class="sb-btn-outline text-xs py-1.5 px-3">Next →</button>
                </div>

                <!-- User Activity & Edit Drawer Modal -->
                <div v-if="inspectedUser" class="fixed inset-0 bg-slate-900/60 z-50 flex items-center justify-center p-4">
                    <div class="sb-card w-full max-w-2xl max-h-[85vh] overflow-y-auto p-5 space-y-4">
                        <div class="flex items-center justify-between border-b-2 border-blue-100 dark:border-slate-800 pb-3">
                            <h3 class="font-extrabold text-base">👤 {{ inspectedUser.user.name }} ({{ inspectedUser.user.email }})</h3>
                            <button @click="inspectedUser = null" class="text-xl font-bold">&times;</button>
                        </div>

                        <form @submit.prevent="saveInspectedUserInfo" class="grid grid-cols-1 md:grid-cols-2 gap-3 bg-blue-50/50 dark:bg-slate-800 p-3.5 rounded-xl border border-blue-200 dark:border-slate-700">
                            <div>
                                <label class="text-[11px] font-extrabold block mb-1">{{ tr('Nom complet', 'الاسم الكامل', 'Full Name') }}</label>
                                <input v-model="inspectedEdit.name" type="text" required class="sb-input text-xs py-1.5">
                            </div>
                            <div>
                                <label class="text-[11px] font-extrabold block mb-1">Bio</label>
                                <input v-model="inspectedEdit.bio" type="text" class="sb-input text-xs py-1.5">
                            </div>
                            <div class="md:col-span-2 flex justify-end gap-2">
                                <button type="button" @click="runUserAction(inspectedUser.user, 'reset_status')" class="sb-btn-outline text-xs py-1.5 px-3">🔄 Reset Status</button>
                                <button type="submit" class="sb-btn-primary text-xs py-1.5 px-4">{{ $t('save_changes') }}</button>
                            </div>
                        </form>

                        <div>
                            <h4 class="text-xs font-extrabold uppercase text-blue-700 mb-2">{{ tr('Publications récentes', 'آخر المنشورات', 'Recent Posts') }}</h4>
                            <div v-if="inspectedUser.recent_posts.length === 0" class="text-xs text-slate-400">None</div>
                            <div v-for="rp in inspectedUser.recent_posts" :key="rp.id" class="text-xs py-1.5 border-b border-blue-50 dark:border-slate-800 flex justify-between gap-2">
                                <span class="truncate">#{{ rp.id }} — {{ rp.body || '[Media]' }}</span>
                                <span class="font-bold text-slate-400 shrink-0">{{ rp.moderation_status }}</span>
                            </div>
                        </div>

                        <div>
                            <h4 class="text-xs font-extrabold uppercase text-blue-700 mb-2">{{ tr('Historique d’audit', 'سجل التدقيق', 'Audit Trail') }}</h4>
                            <div v-for="al in inspectedUser.audit_history" :key="al.id" class="text-[11px] py-1 border-b border-blue-50 dark:border-slate-800">
                                <strong>{{ al.action }}</strong> — {{ $timeAgo(al.created_at) }} <span v-if="al.reason">({{ al.reason }})</span>
                            </div>
                        </div>
                    </div>
                </div>
            </div>

            <!-- 3. CONTENT MANAGEMENT (/admin/content) -->
            <div v-else-if="section === 'content'" class="space-y-4">
                <div class="sb-card-subtle p-4 flex flex-wrap items-center justify-between gap-3">
                    <div class="flex flex-wrap items-center gap-2">
                        <button v-for="t in ['posts', 'comments', 'media']" :key="t"
                                @click="contentFilters.type = t; loadContent(1)"
                                class="px-3.5 py-1.5 rounded-xl text-xs font-extrabold border-2 transition"
                                :class="contentFilters.type === t ? 'bg-blue-600 text-white border-blue-700' : 'border-blue-200 dark:border-slate-700'">
                            {{ t.toUpperCase() }}
                        </button>
                        <input v-model="contentFilters.q" @keyup.enter="loadContent(1)" type="text" :placeholder="tr('Rechercher texte...', 'بحث في المحتوى...', 'Search content...')" class="sb-input w-48 text-xs py-1.5">
                        <select v-if="contentFilters.type !== 'comments'" v-model="contentFilters.status" @change="loadContent(1)" class="sb-input w-auto text-xs py-1.5">
                            <option value="">All Status</option>
                            <option value="approved">Approved</option>
                            <option value="pending">Pending Review</option>
                            <option value="hidden">Hidden</option>
                            <option value="suspended">Suspended</option>
                        </select>
                        <button @click="loadContent(1)" class="sb-btn-primary text-xs py-1.5 px-3">🔍</button>
                    </div>
                </div>

                <div class="space-y-2.5">
                    <div v-if="contentItems.length === 0" class="sb-card-subtle p-8 text-center text-xs font-bold text-slate-500">{{ $t('no_results') }}</div>
                    <div v-for="item in contentItems" :key="contentFilters.type + '-' + item.id" class="sb-card-subtle p-4 flex flex-col md:flex-row md:items-center justify-between gap-4">
                        <div class="space-y-1.5 min-w-0 flex-1">
                            <div class="flex items-center gap-2 text-xs">
                                <span class="font-extrabold text-blue-700 dark:text-blue-300">#{{ item.id }}</span>
                                <span class="font-bold">{{ item.author ? item.author.name : 'Unknown' }}</span>
                                <span class="text-slate-400">· {{ $timeAgo(item.created_at) }}</span>
                                <span class="px-2 py-0.5 rounded-full text-[10px] font-extrabold bg-blue-100 dark:bg-slate-800 text-blue-800 dark:text-blue-300">
                                    {{ contentFilters.type === 'comments' ? (item.is_hidden ? 'hidden' : 'visible') : item.moderation_status }}
                                </span>
                            </div>
                            <p class="text-xs md:text-sm text-slate-800 dark:text-slate-100 break-words">{{ item.body || '[Media Attachment]' }}</p>
                            <div v-if="item.image || item.video" class="flex items-center gap-3 pt-1">
                                <img v-if="item.image" :src="item.image" class="h-24 rounded-lg object-cover border border-blue-300">
                                <video v-if="item.video" :src="item.video" controls class="h-24 rounded-lg bg-black"></video>
                            </div>
                        </div>

                        <div class="flex flex-wrap items-center gap-1.5 shrink-0">
                            <button @click="moderateContentItem(item, 'approve')" class="px-2.5 py-1.5 rounded-lg text-xs font-bold bg-emerald-600 text-white">✓ Approve</button>
                            <button @click="moderateContentItem(item, 'hide')" class="px-2.5 py-1.5 rounded-lg text-xs font-bold bg-amber-500 text-white">🙈 Hide</button>
                            <button v-if="contentFilters.type !== 'comments'" @click="moderateContentItem(item, 'suspend')" class="px-2.5 py-1.5 rounded-lg text-xs font-bold bg-orange-600 text-white">⏸ Suspend</button>
                            <button @click="moderateContentItem(item, 'delete')" class="px-2.5 py-1.5 rounded-lg text-xs font-bold bg-red-600 text-white">🗑️ Delete</button>
                        </div>
                    </div>
                </div>
            </div>

            <!-- 4. PAGES MANAGEMENT (/admin/pages) -->
            <div v-else-if="section === 'pages'" class="space-y-4">
                <div class="sb-card-subtle p-4 flex flex-wrap items-center gap-2">
                    <input v-model="pageFilters.q" @keyup.enter="loadAdminPages" type="text" :placeholder="tr('Rechercher une page...', 'بحث عن صفحة...', 'Search pages...')" class="sb-input max-w-xs text-xs py-2">
                    <select v-model="pageFilters.status" @change="loadAdminPages" class="sb-input w-auto text-xs py-2">
                        <option value="">All</option>
                        <option value="active">Active</option>
                        <option value="unpublished">Unpublished</option>
                        <option value="disabled">Disabled</option>
                    </select>
                    <button @click="loadAdminPages" class="sb-btn-primary text-xs py-2 px-4">🔍</button>
                </div>

                <div class="grid grid-cols-1 md:grid-cols-2 gap-4">
                    <div v-for="pg in adminPages" :key="pg.id" class="sb-card-subtle p-4 space-y-3">
                        <div class="flex items-start justify-between gap-3">
                            <div class="flex items-center gap-3 min-w-0">
                                <img :src="$avatar(pg.avatar, pg.name)" class="w-12 h-12 rounded-xl object-cover border-2 border-blue-500">
                                <div class="min-w-0">
                                    <router-link :to="'/pages/' + pg.id" class="font-extrabold text-sm hover:text-blue-600 block truncate">{{ pg.name }}</router-link>
                                    <p class="text-xs text-slate-500">Owner: {{ pg.owner ? pg.owner.name : '-' }} · {{ pg.followers_count }} followers · {{ pg.posts_count }} posts</p>
                                    <span class="inline-block mt-1 px-2 py-0.5 rounded-full text-[10px] font-extrabold" :class="statusBadgeClass(pg.status)">{{ pg.status }}</span>
                                    <span v-if="pg.reports_count > 0" class="ms-1 px-2 py-0.5 rounded-full text-[10px] font-extrabold bg-red-100 text-red-700">🚩 {{ pg.reports_count }} reports</span>
                                </div>
                            </div>
                            <router-link :to="'/pages/' + pg.id + '/manage'" class="px-2.5 py-1 rounded-lg bg-blue-50 dark:bg-slate-800 border border-blue-300 text-xs font-bold text-blue-700 dark:text-blue-300">⚙️ Manage</router-link>
                        </div>

                        <div class="flex flex-wrap items-center gap-2 pt-2 border-t border-blue-100 dark:border-slate-800">
                            <button v-if="pg.status !== 'active'" @click="runPageAction(pg, 'activate')" class="px-2.5 py-1 rounded-lg bg-emerald-600 text-white text-xs font-bold">Enable</button>
                            <button v-if="pg.status === 'active'" @click="runPageAction(pg, 'disable')" class="px-2.5 py-1 rounded-lg bg-amber-500 text-white text-xs font-bold">Disable</button>
                            <button @click="promptAssignPageAdmin(pg)" class="px-2.5 py-1 rounded-lg bg-blue-600 text-white text-xs font-bold">+ Assign Admin</button>
                            <button @click="runPageAction(pg, 'delete')" class="px-2.5 py-1 rounded-lg bg-red-600 text-white text-xs font-bold">🗑️ Delete</button>
                        </div>
                    </div>
                </div>
            </div>

            <!-- 5. GROUPS MANAGEMENT (/admin/groups) -->
            <div v-else-if="section === 'groups'" class="space-y-4">
                <div class="sb-card-subtle p-4 flex flex-wrap items-center gap-2">
                    <input v-model="groupFilters.q" @keyup.enter="loadAdminGroups" type="text" :placeholder="tr('Rechercher un groupe...', 'بحث عن مجموعة...', 'Search groups...')" class="sb-input max-w-xs text-xs py-2">
                    <select v-model="groupFilters.privacy" @change="loadAdminGroups" class="sb-input w-auto text-xs py-2">
                        <option value="">Public & Private</option>
                        <option value="public">Public</option>
                        <option value="private">Private</option>
                    </select>
                    <button @click="loadAdminGroups" class="sb-btn-primary text-xs py-2 px-4">🔍</button>
                </div>

                <div class="grid grid-cols-1 md:grid-cols-2 gap-4">
                    <div v-for="gr in adminGroups" :key="gr.id" class="sb-card-subtle p-4 space-y-3">
                        <div class="flex items-start justify-between gap-3">
                            <div class="flex items-center gap-3 min-w-0">
                                <img :src="$avatar(gr.avatar, gr.name)" class="w-12 h-12 rounded-xl object-cover border-2 border-blue-500">
                                <div class="min-w-0">
                                    <router-link :to="'/groups/' + gr.id" class="font-extrabold text-sm hover:text-blue-600 block truncate">{{ gr.name }}</router-link>
                                    <p class="text-xs text-slate-500">{{ gr.privacy.toUpperCase() }} · Owner: {{ gr.owner ? gr.owner.name : '-' }} · {{ gr.members_count }} members</p>
                                    <span class="inline-block mt-1 px-2 py-0.5 rounded-full text-[10px] font-extrabold" :class="statusBadgeClass(gr.status)">{{ gr.status }}</span>
                                    <span v-if="gr.reports_count > 0" class="ms-1 px-2 py-0.5 rounded-full text-[10px] font-extrabold bg-red-100 text-red-700">🚩 {{ gr.reports_count }} reports</span>
                                </div>
                            </div>
                            <router-link :to="'/groups/' + gr.id + '/manage'" class="px-2.5 py-1 rounded-lg bg-blue-50 dark:bg-slate-800 border border-blue-300 text-xs font-bold text-blue-700 dark:text-blue-300">⚙️ Manage</router-link>
                        </div>

                        <div class="flex flex-wrap items-center gap-2 pt-2 border-t border-blue-100 dark:border-slate-800">
                            <button v-if="gr.status !== 'active'" @click="runGroupAction(gr, 'activate')" class="px-2.5 py-1 rounded-lg bg-emerald-600 text-white text-xs font-bold">Enable</button>
                            <button v-if="gr.status === 'active'" @click="runGroupAction(gr, 'disable')" class="px-2.5 py-1 rounded-lg bg-amber-500 text-white text-xs font-bold">Disable</button>
                            <button @click="promptTransferGroupOwner(gr)" class="px-2.5 py-1 rounded-lg bg-blue-600 text-white text-xs font-bold">⇄ Transfer Owner</button>
                            <button @click="runGroupAction(gr, 'delete')" class="px-2.5 py-1 rounded-lg bg-red-600 text-white text-xs font-bold">🗑️ Delete</button>
                        </div>
                    </div>
                </div>
            </div>

            <!-- 6. REPORTS MANAGEMENT (/admin/reports) -->
            <div v-else-if="section === 'reports'" class="space-y-4">
                <div class="sb-card-subtle p-4 flex flex-wrap items-center gap-2">
                    <select v-model="reportFilters.status" @change="loadAdminReports" class="sb-input w-auto text-xs py-2">
                        <option value="">All Statuses</option>
                        <option value="new">New</option>
                        <option value="in_review">In Review</option>
                        <option value="resolved">Resolved</option>
                        <option value="rejected">Rejected</option>
                    </select>
                    <select v-model="reportFilters.target_type" @change="loadAdminReports" class="sb-input w-auto text-xs py-2">
                        <option value="">All Types</option>
                        <option value="post">Post</option>
                        <option value="comment">Comment</option>
                        <option value="user">User</option>
                        <option value="page">Page</option>
                        <option value="group">Group</option>
                    </select>
                </div>

                <div class="space-y-3">
                    <div v-if="adminReports.length === 0" class="sb-card-subtle p-8 text-center text-xs font-bold text-slate-500">{{ $t('no_results') }}</div>
                    <div v-for="rep in adminReports" :key="rep.id" class="sb-card-subtle p-4 space-y-3">
                        <div class="flex flex-wrap items-start justify-between gap-3">
                            <div class="space-y-1">
                                <div class="flex items-center gap-2 text-xs">
                                    <span class="px-2 py-0.5 rounded bg-blue-600 text-white font-extrabold uppercase">{{ rep.target_type }} #{{ rep.target_id }}</span>
                                    <span class="px-2 py-0.5 rounded-full font-extrabold text-[10px]" :class="reportBadgeClass(rep.status)">{{ rep.status }}</span>
                                    <span class="text-slate-400">{{ $timeAgo(rep.created_at) }}</span>
                                </div>
                                <p class="text-xs font-extrabold text-red-600">🚩 {{ rep.reason }}</p>
                                <p v-if="rep.details" class="text-xs text-slate-600 dark:text-slate-300">{{ rep.details }}</p>
                                <p class="text-xs text-slate-500 bg-blue-50/70 dark:bg-slate-800 p-2 rounded-lg">
                                    Target: <strong>{{ rep.target_summary ? rep.target_summary.title : '' }}</strong>
                                    <span v-if="rep.reporter"> · Reported by {{ rep.reporter.name }}</span>
                                </p>
                            </div>

                            <button @click="openResolveModal(rep)" class="sb-btn-primary text-xs py-1.5 px-3.5">⚖️ Review / Resolve</button>
                        </div>
                        <p v-if="rep.admin_notes || rep.resolution" class="text-[11px] text-slate-500 border-t border-blue-100 dark:border-slate-800 pt-2">
                            <span v-if="rep.admin_notes">📝 Notes: {{ rep.admin_notes }} · </span>
                            <span v-if="rep.resolution">✅ Resolution: {{ rep.resolution }}</span>
                        </p>
                    </div>
                </div>

                <!-- Resolve Report Modal -->
                <div v-if="resolvingReport" class="fixed inset-0 bg-slate-900/60 z-50 flex items-center justify-center p-4">
                    <div class="sb-card w-full max-w-lg p-5 space-y-4">
                        <div class="flex items-center justify-between border-b border-blue-100 dark:border-slate-800 pb-2">
                            <h3 class="font-extrabold text-sm">⚖️ Report #{{ resolvingReport.id }} ({{ resolvingReport.target_type }})</h3>
                            <button @click="resolvingReport = null" class="text-xl font-bold">&times;</button>
                        </div>
                        <form @submit.prevent="submitReportResolution" class="space-y-3 text-xs">
                            <div>
                                <label class="font-extrabold block mb-1">Status</label>
                                <select v-model="resolveForm.status" class="sb-input text-xs">
                                    <option value="in_review">In Review</option>
                                    <option value="resolved">Resolved</option>
                                    <option value="rejected">Rejected</option>
                                </select>
                            </div>
                            <div>
                                <label class="font-extrabold block mb-1">Direct Enforcement Action (Optional)</label>
                                <select v-model="resolveForm.target_action" class="sb-input text-xs">
                                    <option value="none">No enforcement change</option>
                                    <option value="hide_target">Hide Reported Post / Comment</option>
                                    <option value="delete_target">Delete Reported Post / Comment</option>
                                    <option value="ban_user">Ban Reported User</option>
                                    <option value="disable_target">Disable Reported Page / Group</option>
                                </select>
                            </div>
                            <div>
                                <label class="font-extrabold block mb-1">Admin Notes (Internal)</label>
                                <textarea v-model="resolveForm.admin_notes" rows="2" class="sb-input text-xs resize-none"></textarea>
                            </div>
                            <div>
                                <label class="font-extrabold block mb-1">Resolution Summary</label>
                                <input v-model="resolveForm.resolution" type="text" class="sb-input text-xs">
                            </div>
                            <div class="flex justify-end gap-2 pt-2">
                                <button type="button" @click="resolvingReport = null" class="sb-btn-outline text-xs">{{ $t('cancel') }}</button>
                                <button type="submit" class="sb-btn-primary text-xs">{{ $t('save_changes') }}</button>
                            </div>
                        </form>
                    </div>
                </div>
            </div>

            <!-- 7. PLATFORM SETTINGS, RBAC & AUDIT LOGS (/admin/settings) -->
            <div v-else-if="section === 'settings'" class="space-y-5">
                <form @submit.prevent="savePlatformSettings" class="sb-card-subtle p-5 space-y-4">
                    <h3 class="text-sm font-extrabold text-blue-700 dark:text-blue-300">⚙️ {{ tr('Paramètres Généraux, Confidentialité & Contenu', 'إعدادات المنصة والخصوصية والمحتوى', 'General, Registration, Privacy & Content Settings') }}</h3>

                    <div class="grid grid-cols-1 md:grid-cols-2 gap-4 text-xs">
                        <div>
                            <label class="font-extrabold block mb-1">Site Name</label>
                            <input v-model="settingsForm.site_name" type="text" class="sb-input text-xs">
                        </div>
                        <div>
                            <label class="font-extrabold block mb-1">Max Post Length (chars)</label>
                            <input v-model.number="settingsForm.max_post_length" type="number" min="100" max="20000" class="sb-input text-xs">
                        </div>
                        <div class="md:col-span-2">
                            <label class="font-extrabold block mb-1">Site Description</label>
                            <input v-model="settingsForm.site_description" type="text" class="sb-input text-xs">
                        </div>
                        <div>
                            <label class="font-extrabold block mb-1">Default Post Visibility</label>
                            <select v-model="settingsForm.default_post_visibility" class="sb-input text-xs">
                                <option value="public">Public</option>
                                <option value="friends">Friends Only</option>
                            </select>
                        </div>
                        <div>
                            <label class="font-extrabold block mb-1">Banned Words (comma-separated)</label>
                            <input v-model="settingsForm.banned_words" type="text" placeholder="spamword1, badword2" class="sb-input text-xs">
                        </div>
                    </div>

                    <div class="grid grid-cols-1 sm:grid-cols-2 gap-3 pt-2 text-xs font-bold">
                        <label class="flex items-center gap-2 p-2.5 rounded-xl bg-blue-50/60 dark:bg-slate-800 border border-blue-200 dark:border-slate-700">
                            <input v-model="settingsForm.registration_enabled" type="checkbox" class="w-4 h-4">
                            <span>Allow New Account Registrations</span>
                        </label>
                        <label class="flex items-center gap-2 p-2.5 rounded-xl bg-blue-50/60 dark:bg-slate-800 border border-blue-200 dark:border-slate-700">
                            <input v-model="settingsForm.allow_friend_requests_global" type="checkbox" class="w-4 h-4">
                            <span>Enable Friend Requests Platform-wide</span>
                        </label>
                        <label class="flex items-center gap-2 p-2.5 rounded-xl bg-blue-50/60 dark:bg-slate-800 border border-blue-200 dark:border-slate-700">
                            <input v-model="settingsForm.notifications_enabled" type="checkbox" class="w-4 h-4">
                            <span>Enable Platform Notifications</span>
                        </label>
                        <label class="flex items-center gap-2 p-2.5 rounded-xl bg-blue-50/60 dark:bg-slate-800 border border-blue-200 dark:border-slate-700">
                            <input v-model="settingsForm.block_banned_words" type="checkbox" class="w-4 h-4">
                            <span>Auto-Reject Posts/Comments with Banned Words</span>
                        </label>
                    </div>

                    <div class="flex justify-end">
                        <button type="submit" class="sb-btn-primary text-xs">{{ $t('save_changes') }}</button>
                    </div>
                </form>

                <!-- Central RBAC Matrix -->
                <div class="sb-card-subtle p-5 space-y-3">
                    <h3 class="text-sm font-extrabold text-blue-700 dark:text-blue-300">🔐 {{ tr('Matrice RBAC Multi-Niveaux (10 Rôles)', 'مصفوفة الأدوار والصلاحيات (RBAC)', 'Central Scoped RBAC Roles & Permissions') }}</h3>
                    <div class="grid grid-cols-1 md:grid-cols-2 gap-3">
                        <div v-for="r in rbacRoles" :key="r.id" class="p-3 rounded-xl border border-blue-200 dark:border-slate-700 bg-blue-50/30 dark:bg-slate-800/50 space-y-1.5">
                            <div class="flex items-center justify-between">
                                <span class="text-xs font-extrabold">{{ r.name }}</span>
                                <span class="px-2 py-0.5 rounded bg-blue-600 text-white text-[10px] font-extrabold uppercase">{{ r.scope }}</span>
                            </div>
                            <p class="text-[11px] text-slate-500">{{ r.description }}</p>
                            <div class="flex flex-wrap gap-1 pt-1">
                                <span v-for="perm in r.permissions" :key="perm" class="px-1.5 py-0.5 rounded bg-white dark:bg-slate-900 border border-blue-200 dark:border-slate-700 text-[10px] font-mono">{{ perm }}</span>
                            </div>
                        </div>
                    </div>
                </div>

                <!-- Full Immutable Audit Logs -->
                <div class="sb-card-subtle p-5 space-y-3">
                    <h3 class="text-sm font-extrabold text-blue-700 dark:text-blue-300">📜 Immutable Audit Logs ({{ auditLogs.length }})</h3>
                    <div class="overflow-x-auto max-h-96">
                        <table class="w-full text-xs">
                            <thead class="bg-blue-50 dark:bg-slate-800">
                                <tr>
                                    <th class="py-2 px-2 text-start">ID</th>
                                    <th class="py-2 px-2 text-start">Actor</th>
                                    <th class="py-2 px-2 text-start">Scope</th>
                                    <th class="py-2 px-2 text-start">Action</th>
                                    <th class="py-2 px-2 text-start">Target</th>
                                    <th class="py-2 px-2 text-start">Reason</th>
                                    <th class="py-2 px-2 text-start">When</th>
                                </tr>
                            </thead>
                            <tbody>
                                <tr v-for="log in auditLogs" :key="log.id" class="border-t border-blue-50 dark:border-slate-800">
                                    <td class="py-2 px-2 font-mono">#{{ log.id }}</td>
                                    <td class="py-2 px-2 font-bold">{{ log.actor ? log.actor.name : 'System' }}</td>
                                    <td class="py-2 px-2 uppercase text-[10px] font-extrabold">{{ log.scope }}</td>
                                    <td class="py-2 px-2 font-mono text-blue-700 dark:text-blue-300">{{ log.action }}</td>
                                    <td class="py-2 px-2">{{ log.target_type }} #{{ log.target_id || '-' }}</td>
                                    <td class="py-2 px-2 text-slate-500">{{ log.reason || '-' }}</td>
                                    <td class="py-2 px-2 text-slate-400">{{ $timeAgo(log.created_at) }}</td>
                                </tr>
                            </tbody>
                        </table>
                    </div>
                </div>
            </div>

            <!-- 8. AI STUDIO & AUTO-MODERATION (/admin/ai — OpenRouter Free Models) -->
            <div v-else-if="section === 'ai'" class="space-y-6">
                <!-- OpenRouter Status & Configuration Banner -->
                <div class="sb-card p-5 space-y-4">
                    <div class="flex flex-wrap items-start justify-between gap-3">
                        <div>
                            <h2 class="text-lg font-extrabold text-slate-900 dark:text-white flex items-center gap-2">
                                <span>🤖</span>
                                <span>{{ tr('Studio IA & Modération Automatique (OpenRouter Gratuit)', 'مركز الذكاء الاصطناعي — الرقابة التلقائية وتوليد المحتوى (OpenRouter مجاني)', 'OpenRouter Free AI Studio — Auto-Moderation & Content Generator') }}</span>
                            </h2>
                            <p class="text-xs text-slate-500 mt-1">
                                {{ tr(
                                    'Configurez OPENROUTER_API_KEY dans les variables d\'environnement Render pour activer les modèles IA gratuits.',
                                    'يعمل عبر النماذج المجانية لـ OpenRouter باستخدام المتغير البيئي OPENROUTER_API_KEY في Render دون تخزين المفتاح في الكود.',
                                    'Powered by OpenRouter free models via the OPENROUTER_API_KEY environment variable on Render.'
                                ) }}
                            </p>
                        </div>
                        <div class="flex flex-wrap items-center gap-2">
                            <span
                                class="px-3 py-1.5 rounded-xl text-xs font-extrabold border"
                                :class="aiStatus.has_api_key ? 'bg-emerald-50 text-emerald-800 border-emerald-300 dark:bg-emerald-900/40 dark:text-emerald-200' : 'bg-amber-50 text-amber-800 border-amber-300 dark:bg-amber-900/40 dark:text-amber-200'">
                                {{ aiStatus.has_api_key
                                    ? ('🟢 OPENROUTER_API_KEY: ' + aiStatus.masked_key)
                                    : ('🟠 ' + tr('Clé OPENROUTER_API_KEY non définie (Filtre lexical actif)', 'لم يتم ضبط OPENROUTER_API_KEY بعد (فلتر البذاءة القاموسي مفعّل)', 'OPENROUTER_API_KEY not set (Lexical profanity shield active)')) }}
                            </span>
                            <button @click="syncLiveWorkingModels" :disabled="aiBusy" class="sb-btn-primary text-xs py-1.5 px-3">
                                🔄 {{ tr('Récupération directe & Activation d’un modèle actif', 'جلب مباشر وحي + تفعيل نموذج شغال تلقائياً', 'Live Fetch & Auto-Select Working Model') }}
                            </button>
                            <button @click="pingOpenRouter" :disabled="aiBusy" class="sb-btn-outline text-xs py-1.5 px-3">
                                🔌 {{ tr('Tester OpenRouter', 'اختبار الاتصال', 'Test Connection') }}
                            </button>
                        </div>
                    </div>

                    <!-- Live Auto-Failover & Active Model Health Strip -->
                    <div class="flex flex-wrap items-center justify-between gap-2 px-3.5 py-2.5 rounded-xl bg-emerald-50/70 dark:bg-slate-800/80 border border-emerald-200 dark:border-slate-700 text-xs">
                        <div class="flex flex-wrap items-center gap-2">
                            <span class="font-extrabold text-emerald-800 dark:text-emerald-300">
                                ⚡ {{ tr('Basculement automatique en direct actif', 'نظام التبديل الحي التلقائي مفعّل عند توقف أي نموذج', 'Live Auto-Failover Active') }}
                            </span>
                            <span v-if="aiStatus.total_live_free" class="px-2 py-0.5 rounded-full bg-white dark:bg-slate-900 border border-emerald-300 dark:border-slate-600 font-bold text-[11px]">
                                {{ aiStatus.total_live_free }} {{ tr('modèles gratuits détectés', 'نموذج مجاني متاح حياً', 'live free models') }}
                            </span>
                            <span v-if="aiStatus.dead_models_count > 0" class="px-2 py-0.5 rounded-full bg-amber-100 text-amber-800 font-bold text-[11px]">
                                ⚠️ {{ aiStatus.dead_models_count }} {{ tr('en pause (auto-évités)', 'متوقف تم تجاوزه تلقائياً', 'bypassed') }}
                            </span>
                        </div>
                        <span v-if="aiStatus.last_working_model" class="font-mono text-[11px] font-extrabold text-emerald-700 dark:text-emerald-300">
                            🟢 {{ aiStatus.last_working_model }}
                        </span>
                    </div>

                    <div v-if="aiConnectionMsg" class="p-3 rounded-xl text-xs font-bold bg-blue-50 dark:bg-slate-800 border border-blue-200 dark:border-slate-700 text-blue-800 dark:text-blue-200">
                        {{ aiConnectionMsg }}
                    </div>

                    <!-- Moderation & Free Model Settings -->
                    <div class="grid grid-cols-1 md:grid-cols-3 gap-4 pt-2 border-t border-slate-200 dark:border-slate-800">
                        <div>
                            <label class="block text-xs font-extrabold mb-1">🆓 {{ tr('Modèle Gratuit OpenRouter', 'النموذج المجاني في OpenRouter', 'OpenRouter Free Model') }}</label>
                            <select v-model="aiSettings.ai_openrouter_model" class="sb-input text-xs">
                                <option v-for="m in aiStatus.free_models" :key="m.id" :value="m.id">{{ m.label }}</option>
                            </select>
                        </div>

                        <div>
                            <label class="block text-xs font-extrabold mb-1">🛡️ {{ tr('Action automatique sur contenu interdit', 'الإجراء التلقائي عند كشف كلام بذيء أو محظور', 'Auto-Action on Prohibited Content') }}</label>
                            <select v-model="aiSettings.ai_moderation_action" class="sb-input text-xs">
                                <option value="block">🚫 {{ tr('Bloquer immédiatement la publication', 'منع النشر فوراً وإظهار تنبيه للمستخدم', 'Block immediately before publishing') }}</option>
                                <option value="hide_and_report">👁️‍🗨️ {{ tr('Masquer automatiquement + Signaler', 'إخفاء المنشور/التعليق تلقائياً + إرسال بلاغ للإدارة', 'Auto-hide + Create Admin Report') }}</option>
                                <option value="report_only">🚩 {{ tr('Créer un signalement uniquement', 'السماح بالنشر مع إرسال بلاغ فوري للإدارة', 'Allow + Create Admin Report only') }}</option>
                            </select>
                        </div>

                        <div>
                            <label class="block text-xs font-extrabold mb-1">⚖️ {{ tr('Niveau de rigueur', 'مستوى صرامة الفحص الذكي', 'Moderation Strictness') }}</label>
                            <select v-model="aiSettings.ai_strictness" class="sb-input text-xs">
                                <option value="high">{{ tr('Élevé (Tolérance zéro)', 'عالي (حماية مشددة ضد أي بذاءة أو إساءة)', 'High (Zero tolerance)') }}</option>
                                <option value="medium">{{ tr('Moyen (Équilibré)', 'متوسط (متوازن)', 'Medium (Balanced)') }}</option>
                                <option value="low">{{ tr('Souple (Insultes graves)', 'منخفض (الشتائم والمحظورات الصريحة فقط)', 'Low (Severe violations only)') }}</option>
                            </select>
                        </div>
                    </div>

                    <div class="flex flex-wrap items-center justify-between gap-3 pt-2">
                        <label class="inline-flex items-center gap-2 text-xs font-extrabold cursor-pointer">
                            <input type="checkbox" v-model="aiSettings.ai_moderation_enabled" class="w-4 h-4">
                            <span>{{ tr('Activer la détection automatique des insultes, obscénités et contenus interdits sur tous les nouveaux posts et commentaires', 'تفعيل الكشف التلقائي عن المحظورات والكلام البذيء في جميع المنشورات والتعليقات الجديدة', 'Enable automatic profanity & prohibited content detection on all new posts & comments') }}</span>
                        </label>

                        <button @click="saveAiSettings" :disabled="aiBusy" class="sb-btn-primary text-xs">
                            💾 {{ tr('Enregistrer les réglages IA', 'حفظ إعدادات الحماية والذكاء الاصطناعي', 'Save AI Settings') }}
                        </button>
                    </div>
                </div>

                <!-- Live Content Moderation Tester & Existing Platform Scanner -->
                <div class="sb-card-subtle p-5 space-y-4">
                    <div class="flex flex-wrap items-center justify-between gap-2">
                        <h3 class="text-sm font-extrabold text-blue-700 dark:text-blue-300">
                            🛡️ {{ tr('Testeur de détection d\'obscénités & Scan de la plateforme', 'مختبر كشف الكلام البذيء والمحظورات + فحص محتوى المنصة الحالي', 'Live Profanity/Prohibited Detector & Existing Content Scanner') }}
                        </h3>
                        <button @click="scanExistingPlatformContent" :disabled="aiBusy" class="sb-btn-outline text-xs py-1.5 px-3">
                            🔍 {{ tr('Scanner les publications & commentaires existants', 'فحص المنشورات والتعليقات الموجودة حالياً في الموقع', 'Scan Existing Posts & Comments Now') }}
                        </button>
                    </div>

                    <div class="flex flex-col sm:flex-row gap-2">
                        <input
                            v-model="aiTestText"
                            type="text"
                            :placeholder="tr('Écrivez une phrase test pour vérifier la détection d\'insultes ou contenu interdit...', 'اكتب أي جملة أو تعليق هنا لاختبار كشف الكلام البذيء أو المحتوى المحظور...', 'Type any sample text to test profanity / prohibited content detection...')"
                            class="sb-input flex-1 text-xs">
                        <button @click="runLiveModerationTest" :disabled="aiBusy || !aiTestText.trim()" class="sb-btn-primary text-xs px-5">
                            🧪 {{ tr('Analyser le texte', 'فحص النص الآن', 'Inspect Text') }}
                        </button>
                    </div>

                    <div v-if="aiTestResult" class="p-3.5 rounded-xl border text-xs space-y-1"
                         :class="aiTestResult.flagged ? 'bg-red-50 border-red-300 text-red-800 dark:bg-red-900/30 dark:text-red-200' : 'bg-emerald-50 border-emerald-300 text-emerald-800 dark:bg-emerald-900/30 dark:text-emerald-200'">
                        <p class="font-extrabold">
                            {{ aiTestResult.flagged
                                ? ('🚫 ' + tr('CONTENU INTERDIT DÉTECTÉ', 'تم رصد محتوى محظور أو كلام بذيء!', 'PROHIBITED / PROFANE CONTENT DETECTED'))
                                : ('✅ ' + tr('Contenu sain et autorisé', 'النص سليم ومسموح بالنشر', 'Clean & Allowed Content')) }}
                            <span class="opacity-75">({{ aiTestResult.source }})</span>
                        </p>
                        <p v-if="aiTestResult.reason">{{ aiTestResult.reason }}</p>
                        <p v-if="aiTestResult.categories && aiTestResult.categories.length > 0" class="font-mono text-[11px]">
                            Categories: {{ aiTestResult.categories.join(', ') }}
                        </p>
                    </div>

                    <div v-if="scanSummary" class="p-3.5 rounded-xl bg-blue-50 dark:bg-slate-800 border border-blue-200 dark:border-slate-700 text-xs font-bold space-y-1">
                        <p>📊 {{ tr('Résultat du scan :', 'نتيجة فحص المنصة:', 'Scan Summary:') }}
                            Posts: {{ scanSummary.scanned_posts }} ({{ scanSummary.flagged_posts }} 🚩) ·
                            Comments: {{ scanSummary.scanned_comments }} ({{ scanSummary.flagged_comments }} 🚩)
                        </p>
                    </div>
                </div>

                <!-- AI Post & Batch Posts Generator -->
                <div class="sb-card-subtle p-5 space-y-4">
                    <h3 class="text-base font-extrabold text-blue-700 dark:text-blue-300">
                        ✍️ {{ tr('Générateur IA de Publication ou Lot de Publications', 'توليد منشور مفرد أو مجموعة منشورات بالذكاء الاصطناعي', 'AI Single Post & Batch Posts Generator') }}
                    </h3>

                    <div class="grid grid-cols-1 md:grid-cols-4 gap-3">
                        <div class="md:col-span-2">
                            <label class="block text-xs font-bold mb-1">{{ tr('Sujet ou idée des publications', 'موضوع المنشور أو المنشورات المطلوب توليدها', 'Topic or Prompt') }}</label>
                            <input
                                v-model="postGenForm.topic"
                                type="text"
                                :placeholder="tr('Ex: Tourisme à Sétif, conseils tech, sport algérien...', 'مثال: معالم مدينة سطيف وعين الفوارة، نصائح تقنية، ريادة الأعمال في الجزائر...', 'e.g. Sétif landmarks, Algerian tech community, study tips...')"
                                class="sb-input text-xs">
                        </div>

                        <div>
                            <label class="block text-xs font-bold mb-1">{{ tr('Nombre de posts (1 à 10)', 'عدد المنشورات (1 إلى 10)', 'Number of Posts (1–10)') }}</label>
                            <input v-model.number="postGenForm.count" type="number" min="1" max="10" class="sb-input text-xs">
                        </div>

                        <div>
                            <label class="block text-xs font-bold mb-1">{{ tr('Langue', 'اللغة / اللهجة', 'Language') }}</label>
                            <select v-model="postGenForm.language" class="sb-input text-xs">
                                <option value="ar">العربية الفصحى</option>
                                <option value="dz">الدارجة الجزائرية / السطايفية</option>
                                <option value="fr">Français</option>
                                <option value="en">English</option>
                            </select>
                        </div>

                        <div>
                            <label class="block text-xs font-bold mb-1">{{ tr('Ton', 'أسلوب الكتابة', 'Tone') }}</label>
                            <input v-model="postGenForm.tone" type="text" class="sb-input text-xs" placeholder="تفاعلي، هادف، ودي">
                        </div>

                        <div>
                            <label class="block text-xs font-bold mb-1">{{ tr('Publier dans une Page (optionnel)', 'النشر باسم صفحة (اختياري)', 'Target Page (optional)') }}</label>
                            <select v-model="postGenForm.page_id" class="sb-input text-xs">
                                <option :value="null">— {{ tr('Mon profil public', 'حسابي العام', 'My Public Feed') }} —</option>
                                <option v-for="p in aiStatus.pages" :key="'aip-' + p.id" :value="p.id">🚩 {{ p.name }}</option>
                            </select>
                        </div>

                        <div>
                            <label class="block text-xs font-bold mb-1">{{ tr('Publier dans un Groupe (optionnel)', 'النشر داخل جروب (اختياري)', 'Target Group (optional)') }}</label>
                            <select v-model="postGenForm.group_id" class="sb-input text-xs">
                                <option :value="null">— {{ tr('Aucun groupe', 'بدون جروب', 'No Group') }} —</option>
                                <option v-for="g in aiStatus.groups" :key="'aig-' + g.id" :value="g.id">🏛️ {{ g.name }}</option>
                            </select>
                        </div>
                    </div>

                    <div class="flex flex-wrap gap-2">
                        <button @click="generateAiPosts(false)" :disabled="aiBusy || !postGenForm.topic.trim()" class="sb-btn-outline text-xs">
                            ✨ {{ tr('Générer & Prévisualiser', 'توليد ومعاينة قبل النشر', 'Generate & Preview Drafts') }}
                        </button>
                        <button @click="generateAiPosts(true)" :disabled="aiBusy || !postGenForm.topic.trim()" class="sb-btn-primary text-xs">
                            🚀 {{ tr('Générer & Publier immédiatement', 'توليد ونشر فوري في المنصة', 'Generate & Publish Immediately') }}
                        </button>
                    </div>

                    <!-- Editable Draft Posts Preview -->
                    <div v-if="generatedPostDrafts.length > 0" class="space-y-3 pt-3 border-t border-slate-200 dark:border-slate-800">
                        <div class="flex items-center justify-between">
                            <h4 class="text-xs font-extrabold text-blue-700 dark:text-blue-300">
                                📝 {{ tr('Brouillons générés (modifiables avant publication)', 'المسودات المولّدة (يمكنك تعديلها قبل النشر)', 'Generated Drafts (Editable)') }} ({{ generatedPostDrafts.length }})
                            </h4>
                            <button @click="publishPostDrafts" :disabled="aiBusy" class="sb-btn-primary text-xs">
                                ✅ {{ tr('Publier tous ces posts', 'اعتماد ونشر جميع المسودات الآن', 'Publish All Drafts Now') }}
                            </button>
                        </div>
                        <div v-for="(draft, idx) in generatedPostDrafts" :key="'dp-' + idx" class="flex gap-2 items-start">
                            <textarea v-model="generatedPostDrafts[idx]" rows="3" class="sb-input text-xs flex-1"></textarea>
                            <button @click="generatedPostDrafts.splice(idx, 1)" class="sb-btn-danger text-xs py-1.5 px-2.5">✕</button>
                        </div>
                    </div>
                </div>

                <!-- AI Groups + Starter Posts Generator -->
                <div class="sb-card-subtle p-5 space-y-4">
                    <h3 class="text-base font-extrabold text-blue-700 dark:text-blue-300">
                        🏛️ {{ tr('Générateur IA de Groupes & Communautés (avec posts d\'accueil)', 'توليد وإنشاء جروبات كاملة مع منشوراتها الترحيبية بالذكاء الاصطناعي', 'AI Groups & Starter Posts Generator') }}
                    </h3>

                    <div class="grid grid-cols-1 md:grid-cols-4 gap-3">
                        <div class="md:col-span-2">
                            <label class="block text-xs font-bold mb-1">{{ tr('Thème des groupes à créer', 'موضوع أو مجال الجروبات المطلوب إنشاؤها', 'Groups Theme / Topic') }}</label>
                            <input
                                v-model="groupGenForm.topic"
                                type="text"
                                :placeholder="tr('Ex: Étudiants Sétif UFAS-1, Commerce Algérie, Développeurs Web...', 'مثال: طلبة جامعة فرحات عباس سطيف، التجارة الإلكترونية بالجزائر، عشاق وفاق سطيف...', 'e.g. Sétif University Students, Algeria Startups, Football Fans...')"
                                class="sb-input text-xs">
                        </div>

                        <div>
                            <label class="block text-xs font-bold mb-1">{{ tr('Nombre de groupes (1 à 5)', 'عدد الجروبات (1 إلى 5)', 'Groups Count (1–5)') }}</label>
                            <input v-model.number="groupGenForm.count" type="number" min="1" max="5" class="sb-input text-xs">
                        </div>

                        <div>
                            <label class="block text-xs font-bold mb-1">{{ tr('Confidentialité', 'نوع الجروبات', 'Privacy') }}</label>
                            <select v-model="groupGenForm.privacy" class="sb-input text-xs">
                                <option value="public">🌍 {{ $t('group_public') }}</option>
                                <option value="private">🔒 {{ $t('group_private') }}</option>
                            </select>
                        </div>

                        <div>
                            <label class="block text-xs font-bold mb-1">{{ tr('Posts initiaux par groupe (0-5)', 'عدد المنشورات الترحيبية بكل جروب', 'Starter Posts / Group (0–5)') }}</label>
                            <input v-model.number="groupGenForm.posts_per_group" type="number" min="0" max="5" class="sb-input text-xs">
                        </div>

                        <div>
                            <label class="block text-xs font-bold mb-1">{{ tr('Langue', 'اللغة', 'Language') }}</label>
                            <select v-model="groupGenForm.language" class="sb-input text-xs">
                                <option value="ar">العربية</option>
                                <option value="dz">الدارجة الجزائرية / السطايفية</option>
                                <option value="fr">Français</option>
                                <option value="en">English</option>
                            </select>
                        </div>
                    </div>

                    <div class="flex flex-wrap gap-2">
                        <button @click="generateAiGroups(false)" :disabled="aiBusy || !groupGenForm.topic.trim()" class="sb-btn-outline text-xs">
                            ✨ {{ tr('Prévisualiser les groupes', 'توليد ومعاينة الجروبات المقترحة', 'Generate & Preview Groups') }}
                        </button>
                        <button @click="generateAiGroups(true)" :disabled="aiBusy || !groupGenForm.topic.trim()" class="sb-btn-primary text-xs">
                            🏛️ {{ tr('Créer les groupes immédiatement', 'توليد وإنشاء الجروبات فوراً في الموقع', 'Generate & Create Groups Now') }}
                        </button>
                    </div>

                    <!-- Preview Draft Groups -->
                    <div v-if="generatedGroupDrafts.length > 0" class="space-y-3 pt-3 border-t border-slate-200 dark:border-slate-800">
                        <div class="flex items-center justify-between">
                            <h4 class="text-xs font-extrabold text-blue-700 dark:text-blue-300">
                                🏛️ {{ tr('Groupes proposés', 'الجروبات المقترحة للإنشاء', 'Proposed Groups') }} ({{ generatedGroupDrafts.length }})
                            </h4>
                            <button @click="createDraftGroupsNow" :disabled="aiBusy" class="sb-btn-primary text-xs">
                                ✅ {{ tr('Créer tous ces groupes', 'اعتماد وإنشاء جميع هذه الجروبات', 'Create All Groups Now') }}
                            </button>
                        </div>
                        <div v-for="(gd, gIdx) in generatedGroupDrafts" :key="'gd-' + gIdx" class="p-3.5 rounded-xl border border-slate-200 dark:border-slate-700 space-y-2">
                            <div class="flex gap-2">
                                <input v-model="gd.name" type="text" class="sb-input text-xs font-extrabold flex-1">
                                <button @click="generatedGroupDrafts.splice(gIdx, 1)" class="sb-btn-danger text-xs py-1 px-2.5">✕</button>
                            </div>
                            <textarea v-model="gd.description" rows="2" class="sb-input text-xs"></textarea>
                            <p v-if="gd.starter_posts && gd.starter_posts.length" class="text-[11px] text-slate-500">
                                📝 {{ gd.starter_posts.length }} {{ tr('publications initiales prêtes', 'منشورات ترحيبية جاهزة للنشر داخل الجروب', 'starter posts included') }}
                            </p>
                        </div>
                    </div>

                    <!-- Newly Created Groups Links -->
                    <div v-if="createdAiGroups.length > 0" class="p-4 rounded-xl bg-emerald-50 dark:bg-emerald-900/30 border border-emerald-300 dark:border-emerald-700 space-y-2">
                        <p class="text-xs font-extrabold text-emerald-800 dark:text-emerald-200">
                            🎉 {{ tr('Groupes créés avec succès !', 'تم إنشاء الجروبات ومنشوراتها بنجاح!', 'Groups created successfully!') }}
                        </p>
                        <div class="flex flex-wrap gap-2">
                            <router-link
                                v-for="cg in createdAiGroups"
                                :key="'cg-' + cg.id"
                                :to="'/groups/' + cg.id"
                                class="px-3 py-1.5 rounded-xl bg-white dark:bg-slate-800 border border-emerald-400 text-xs font-extrabold text-blue-700 dark:text-blue-300 hover:underline">
                                🏛️ {{ cg.name }} →
                            </router-link>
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
import SimpleBarChart from '../../components/SimpleBarChart';

export default {
    name: 'SuperAdminDashboard',
    components: { DashboardShell, SimpleBarChart },
    data() {
        return {
            forbidden: false,
            lockingForever: false,
            overview: { metrics: {}, growth_chart: [], recent_audit: [], open_super_admin_unlocked: true },
            aiBusy: false,
            aiConnectionMsg: '',
            aiStatus: {
                has_api_key: false,
                masked_key: null,
                selected_model: 'openrouter/free',
                free_models: [
                    { id: 'openrouter/free', label: 'OpenRouter Auto Free Router (openrouter/free)' },
                    { id: 'meta-llama/llama-3.3-70b-instruct:free', label: 'Meta Llama 3.3 70B Instruct (Free)' },
                    { id: 'google/gemma-3-27b-it:free', label: 'Google Gemma 3 27B (Free)' },
                    { id: 'mistralai/mistral-small-3.1-24b-instruct:free', label: 'Mistral Small 3.1 24B (Free)' },
                    { id: 'qwen/qwen3-235b-a22b:free', label: 'Qwen 3 235B (Free)' },
                ],
                pages: [],
                groups: [],
            },
            aiSettings: {
                ai_moderation_enabled: true,
                ai_moderation_action: 'block',
                ai_strictness: 'medium',
                ai_openrouter_model: 'openrouter/free',
            },
            aiTestText: '',
            aiTestResult: null,
            scanSummary: null,
            postGenForm: {
                topic: '',
                count: 3,
                language: 'ar',
                tone: 'تفاعلي، راقي، ومناسب للمجتمع السطايفي والجزائري',
                page_id: null,
                group_id: null,
            },
            generatedPostDrafts: [],
            groupGenForm: {
                topic: '',
                count: 2,
                privacy: 'public',
                posts_per_group: 2,
                language: 'ar',
            },
            generatedGroupDrafts: [],
            createdAiGroups: [],
            usersList: [],
            usersPagination: { current_page: 1, last_page: 1, total: 0 },
            userFilters: { q: '', status: '', role: '', sort: 'newest' },
            inspectedUser: null,
            inspectedEdit: { name: '', bio: '' },
            contentItems: [],
            contentFilters: { type: 'posts', status: '', q: '' },
            adminPages: [],
            pageFilters: { q: '', status: '' },
            adminGroups: [],
            groupFilters: { q: '', privacy: '' },
            adminReports: [],
            reportFilters: { status: '', target_type: '' },
            resolvingReport: null,
            resolveForm: { status: 'resolved', target_action: 'none', admin_notes: '', resolution: '' },
            settingsForm: {
                site_name: 'SETIFBOOK',
                site_description: '',
                registration_enabled: true,
                default_post_visibility: 'public',
                allow_friend_requests_global: true,
                notifications_enabled: true,
                max_post_length: 5000,
                block_banned_words: false,
                banned_words: '',
            },
            rbacRoles: [],
            auditLogs: [],
        };
    },
    computed: {
        ...mapGetters(['locale', 'counts']),
        section() {
            const p = this.$route.path;
            if (p.endsWith('/ai')) return 'ai';
            if (p.endsWith('/users')) return 'users';
            if (p.endsWith('/content')) return 'content';
            if (p.endsWith('/pages')) return 'pages';
            if (p.endsWith('/groups')) return 'groups';
            if (p.endsWith('/reports')) return 'reports';
            if (p.endsWith('/settings')) return 'settings';
            return 'dashboard';
        },
        navItems() {
            return [
                { to: '/admin/dashboard', icon: '📊', label: this.tr('Vue d’ensemble', 'نظرة عامة', 'Overview'), exact: true },
                { to: '/admin/ai', icon: '🤖', label: this.tr('IA & Auto-Modération', 'الذكاء الاصطناعي (AI)', 'AI Studio & Guard') },
                { to: '/admin/users', icon: '👥', label: this.tr('Utilisateurs', 'المستخدمون', 'Users Management') },
                { to: '/admin/content', icon: '📝', label: this.tr('Contenus & Médias', 'إدارة المحتوى', 'Content & Media') },
                { to: '/admin/pages', icon: '🚩', label: this.tr('Pages', 'إدارة الصفحات', 'Pages Management') },
                { to: '/admin/groups', icon: '🏛️', label: this.tr('Groupes', 'إدارة المجموعات', 'Groups Management') },
                { to: '/admin/reports', icon: '⚖️', label: this.tr('Signalements', 'البلاغات والشكاوى', 'Reports Queue'), count: this.counts.open_reports || 0 },
                { to: '/admin/settings', icon: '⚙️', label: this.tr('Paramètres & RBAC', 'الإعدادات والصلاحيات', 'Settings & Audit') },
            ];
        },
        statCards() {
            const m = this.overview.metrics || {};
            return [
                { label: this.tr('Utilisateurs totaux', 'إجمالي المستخدمين', 'Total Users'), value: m.total_users || 0, icon: '👥' },
                { label: this.tr('Actifs (24h)', 'نشطون (24 ساعة)', 'Active (24h)'), value: m.active_users_24h || 0, icon: '🟢' },
                { label: this.tr('Nouveaux (7j)', 'جدد (7 أيام)', 'New (7d)'), value: m.new_users_7d || 0, icon: '✨' },
                { label: this.tr('Publications', 'المنشورات', 'Total Posts'), value: m.total_posts || 0, icon: '📝' },
                { label: this.tr('Commentaires', 'التعليقات', 'Comments'), value: m.total_comments || 0, icon: '💬' },
                { label: this.tr('Messages (Total)', 'إجمالي الرسائل', 'Messages (Count)'), value: m.total_messages || 0, icon: '✉️' },
                { label: this.tr('Pages', 'الصفحات', 'Pages'), value: m.total_pages || 0, icon: '📄' },
                { label: this.tr('Groupes', 'المجموعات', 'Groups'), value: m.total_groups || 0, icon: '🏛️' },
                { label: this.tr('Signalements ouverts', 'بلاغات مفتوحة', 'Open Reports'), value: m.open_reports || 0, icon: '🚩' },
                { label: this.tr('Posts signalés', 'منشورات مبلّغ عنها', 'Reported Posts'), value: m.reported_posts || 0, icon: '⚠️' },
                { label: this.tr('Comptes restreints', 'حسابات محظورة/مقيدة', 'Banned/Suspended'), value: m.banned_accounts || 0, icon: '🚫' },
                { label: this.tr('En ligne', 'متصلون الآن', 'Online Now'), value: m.online_now || 0, icon: '⚡' },
            ];
        },
    },
    watch: {
        '$route.path'() {
            this.loadCurrentSection();
        },
    },
    mounted() {
        this.loadOverviewHeaderState();
        this.loadCurrentSection();
    },
    methods: {
        tr(fr, ar, en) {
            if (this.locale === 'ar') return ar;
            if (this.locale === 'en') return en;
            return fr;
        },
        statusBadgeClass(st) {
            if (st === 'active') return 'bg-emerald-100 text-emerald-800 dark:bg-emerald-900/50 dark:text-emerald-300';
            if (st === 'banned') return 'bg-red-100 text-red-800 dark:bg-red-900/50 dark:text-red-300';
            return 'bg-amber-100 text-amber-800 dark:bg-amber-900/50 dark:text-amber-300';
        },
        reportBadgeClass(st) {
            if (st === 'new') return 'bg-red-100 text-red-700';
            if (st === 'in_review') return 'bg-amber-100 text-amber-800';
            if (st === 'resolved') return 'bg-emerald-100 text-emerald-800';
            return 'bg-slate-200 text-slate-700';
        },
        primaryPlatformRole(u) {
            const roles = u.platform_roles || [];
            if (roles.includes('super_admin')) return 'super_admin';
            if (roles.includes('platform_moderator')) return 'platform_moderator';
            return 'regular_user';
        },
        async loadOverviewHeaderState() {
            try {
                const { data } = await axios.get('/api/admin/overview');
                this.overview = { ...this.overview, ...data };
            } catch (e) {
                if (e.response && e.response.status === 403) this.forbidden = true;
            }
        },
        async lockSuperAdminForever() {
            const confirmMsg = this.tr(
                'Confirmer : Verrouiller Super Admin EXCLUSIVEMENT pour votre compte et désactiver l\'attribution automatique POUR TOUJOURS ?',
                'تأكيد نهائي: هل تريد حصر صلاحية المدير العام في حسابك الحالي فقط وتعطيل منحها لأي حساب آخر إلى الأبد؟',
                'Confirm: Permanently lock Super Admin exclusively to your account and disable auto-grant FOREVER?'
            );
            if (!window.confirm(confirmMsg)) return;
            this.lockingForever = true;
            try {
                const { data } = await axios.post('/api/admin/lock-super-admin-forever');
                this.overview.open_super_admin_unlocked = false;
                this.$store.dispatch('fetchMe');
                this.$store.dispatch('showToast', data.message || 'Locked forever!');
            } catch (e) {
                const msg = (e.response && e.response.data && e.response.data.message) || 'Error';
                this.$store.dispatch('showToast', msg);
            } finally {
                this.lockingForever = false;
            }
        },
        async loadAiStudio() {
            const { data } = await axios.get('/api/admin/ai/status');
            this.aiStatus = { ...this.aiStatus, ...data };
            this.aiSettings = {
                ai_moderation_enabled: data.moderation_enabled !== false,
                ai_moderation_action: data.moderation_action || 'block',
                ai_strictness: data.strictness || 'medium',
                ai_openrouter_model: data.selected_model || 'openrouter/free',
            };
        },
        async saveAiSettings() {
            this.aiBusy = true;
            try {
                await axios.put('/api/admin/settings', this.aiSettings);
                this.$store.dispatch('showToast', this.tr('Paramètres IA enregistrés !', 'تم حفظ إعدادات الذكاء الاصطناعي والحماية!', 'AI settings saved!'));
                await this.loadAiStudio();
            } finally {
                this.aiBusy = false;
            }
        },
        async pingOpenRouter() {
            this.aiBusy = true;
            this.aiConnectionMsg = '';
            try {
                const { data } = await axios.post('/api/admin/ai/test', { model: this.aiSettings.ai_openrouter_model });
                if (data.free_models && data.free_models.length) {
                    this.aiStatus.free_models = data.free_models;
                }
                if (data.model) {
                    this.aiSettings.ai_openrouter_model = data.model;
                    this.aiStatus.last_working_model = data.model;
                }
                this.aiConnectionMsg = data.ok
                    ? ('✅ OpenRouter شغّال وتم التثبيت على النموذج الحي (' + (data.model || '') + '): ' + (data.reply || ''))
                    : ('⚠️ ' + (data.error || 'Connection error'));
            } catch (e) {
                this.aiConnectionMsg = '⚠️ ' + ((e.response && e.response.data && e.response.data.error) || 'Failed to connect');
            } finally {
                this.aiBusy = false;
            }
        },
        async syncLiveWorkingModels() {
            this.aiBusy = true;
            this.aiConnectionMsg = this.tr(
                '🔄 Récupération en direct des modèles OpenRouter gratuits et vérification d’un modèle actif...',
                '🔄 جاري الجلب المباشر لقائمة نماذج OpenRouter الحية وفحص وتفعيل النموذج الشغّال الآن...',
                '🔄 Live-fetching OpenRouter free models & probing for an active working model...'
            );
            try {
                const { data } = await axios.post('/api/admin/ai/live-models', {
                    probe: true,
                    reset_cooldown: true,
                    max_probes: 8,
                });
                if (data.free_models && data.free_models.length) {
                    this.aiStatus.free_models = data.free_models;
                    this.aiStatus.total_live_free = data.total_live_free || data.free_models.length;
                }
                if (data.working_model) {
                    this.aiSettings.ai_openrouter_model = data.working_model;
                    this.aiStatus.selected_model = data.working_model;
                    this.aiStatus.last_working_model = data.working_model;
                }
                this.aiConnectionMsg = data.ok
                    ? ('🟢 تم الجلب الحي وتفعيل النموذج الشغّال (' + (data.working_model || '') + ') بنجاح! الرد: ' + (data.reply || 'OK'))
                    : ('⚠️ ' + (data.error || 'تعذر التحقق الحي'));
                await this.loadAiStudio();
            } catch (e) {
                const errData = (e.response && e.response.data) || {};
                if (errData.free_models && errData.free_models.length) {
                    this.aiStatus.free_models = errData.free_models;
                }
                this.aiConnectionMsg = '⚠️ ' + (errData.error || errData.message || 'تعذر الجلب المباشر من OpenRouter');
            } finally {
                this.aiBusy = false;
            }
        },
        async runLiveModerationTest() {
            if (!this.aiTestText.trim()) return;
            this.aiBusy = true;
            try {
                const { data } = await axios.post('/api/admin/ai/test', { text: this.aiTestText });
                this.aiTestResult = data.inspection || null;
            } finally {
                this.aiBusy = false;
            }
        },
        async scanExistingPlatformContent() {
            this.aiBusy = true;
            try {
                const { data } = await axios.post('/api/admin/ai/scan-existing', { limit: 40, auto_apply: true });
                this.scanSummary = data;
                this.$store.dispatch('fetchMe');
                this.$store.dispatch('showToast', this.tr('Scan terminé !', 'اكتمل فحص المنشورات والتعليقات!', 'Platform scan completed!'));
            } finally {
                this.aiBusy = false;
            }
        },
        async generateAiPosts(publishImmediately) {
            this.aiBusy = true;
            try {
                const { data } = await axios.post('/api/admin/ai/generate-posts', {
                    ...this.postGenForm,
                    publish_immediately: publishImmediately,
                });
                if (publishImmediately) {
                    this.generatedPostDrafts = [];
                    this.$store.dispatch('showToast', this.tr(
                        `${data.published_count} publication(s) créée(s) !`,
                        `تم توليد ونشر ${data.published_count} منشور(ات) بنجاح!`,
                        `Published ${data.published_count} post(s)!`
                    ));
                } else {
                    this.generatedPostDrafts = data.drafts || [];
                    this.$store.dispatch('showToast', this.tr('Brouillons prêts !', 'تم توليد المسودات بنجاح!', 'Drafts generated!'));
                }
            } catch (e) {
                const msg = (e.response && e.response.data && e.response.data.message) || 'AI generation failed';
                this.$store.dispatch('showToast', msg);
            } finally {
                this.aiBusy = false;
            }
        },
        async publishPostDrafts() {
            if (!this.generatedPostDrafts.length) return;
            this.aiBusy = true;
            try {
                const { data } = await axios.post('/api/admin/ai/publish-drafts', {
                    bodies: this.generatedPostDrafts,
                    page_id: this.postGenForm.page_id,
                    group_id: this.postGenForm.group_id,
                    visibility: 'public',
                });
                this.generatedPostDrafts = [];
                this.$store.dispatch('showToast', this.tr(
                    `${data.published_count} publication(s) publiée(s) !`,
                    `تم نشر ${data.published_count} منشور(ات) في المنصة!`,
                    `Published ${data.published_count} post(s)!`
                ));
            } finally {
                this.aiBusy = false;
            }
        },
        async generateAiGroups(createImmediately) {
            this.aiBusy = true;
            try {
                const { data } = await axios.post('/api/admin/ai/generate-groups', {
                    ...this.groupGenForm,
                    create_immediately: createImmediately,
                });
                if (createImmediately) {
                    this.generatedGroupDrafts = [];
                    this.createdAiGroups = data.created_groups || [];
                    this.$store.dispatch('fetchMe');
                    this.$store.dispatch('showToast', this.tr(
                        `${data.created_count} groupe(s) créé(s) !`,
                        `تم إنشاء ${data.created_count} جروب(ات) مع منشوراتها بنجاح!`,
                        `Created ${data.created_count} group(s)!`
                    ));
                } else {
                    this.generatedGroupDrafts = data.draft_groups || [];
                }
            } catch (e) {
                const msg = (e.response && e.response.data && e.response.data.message) || 'AI group generation failed';
                this.$store.dispatch('showToast', msg);
            } finally {
                this.aiBusy = false;
            }
        },
        async createDraftGroupsNow() {
            if (!this.generatedGroupDrafts.length) return;
            this.aiBusy = true;
            try {
                const { data } = await axios.post('/api/admin/ai/create-draft-groups', {
                    privacy: this.groupGenForm.privacy,
                    groups: this.generatedGroupDrafts,
                });
                this.generatedGroupDrafts = [];
                this.createdAiGroups = data.created_groups || [];
                this.$store.dispatch('fetchMe');
                this.$store.dispatch('showToast', this.tr(
                    `${data.created_count} groupe(s) créé(s) !`,
                    `تم إنشاء ${data.created_count} جروب(ات) بنجاح!`,
                    `Created ${data.created_count} group(s)!`
                ));
            } finally {
                this.aiBusy = false;
            }
        },
        async loadCurrentSection() {
            try {
                if (this.section === 'dashboard') {
                    const { data } = await axios.get('/api/admin/overview');
                    this.overview = data;
                } else if (this.section === 'ai') {
                    await this.loadAiStudio();
                } else if (this.section === 'users') {
                    await this.loadUsers(1);
                } else if (this.section === 'content') {
                    await this.loadContent(1);
                } else if (this.section === 'pages') {
                    await this.loadAdminPages();
                } else if (this.section === 'groups') {
                    await this.loadAdminGroups();
                } else if (this.section === 'reports') {
                    await this.loadAdminReports();
                } else if (this.section === 'settings') {
                    const { data } = await axios.get('/api/admin/settings');
                    this.settingsForm = { ...this.settingsForm, ...(data.settings || {}) };
                    this.rbacRoles = data.roles || [];
                    this.auditLogs = data.audit_logs || [];
                }
            } catch (e) {
                if (e.response && e.response.status === 403) this.forbidden = true;
            }
        },
        async loadUsers(page = 1) {
            const { data } = await axios.get('/api/admin/users', { params: { ...this.userFilters, page } });
            this.usersList = data.users || [];
            this.usersPagination = data.pagination || { current_page: 1, last_page: 1, total: 0 };
        },
        async changeUserRole(u, role) {
            try {
                await axios.post(`/api/admin/users/${u.id}/action`, { action: 'set_role', role });
                this.$store.dispatch('showToast', `Role updated: ${u.name} → ${role}`);
                await this.loadUsers(this.usersPagination.current_page);
            } catch (e) {
                this.$store.dispatch('showToast', { message: (e.response && e.response.data.message) || 'Failed', type: 'error' });
            }
        },
        async runUserAction(u, action, days = null, reason = null) {
            try {
                await axios.post(`/api/admin/users/${u.id}/action`, { action, days, reason });
                this.$store.dispatch('showToast', `Action ${action} applied to ${u.name}`);
                await this.loadUsers(this.usersPagination.current_page);
                if (this.inspectedUser && this.inspectedUser.user.id === u.id) {
                    await this.inspectUser(u);
                }
            } catch (e) {
                this.$store.dispatch('showToast', { message: (e.response && e.response.data.message) || 'Failed', type: 'error' });
            }
        },
        promptBanUser(u) {
            const reason = window.prompt(`Ban reason for ${u.name}:`, 'Violation of community standards');
            if (reason === null) return;
            this.runUserAction(u, 'ban', null, reason);
        },
        confirmDeleteUser(u) {
            if (!window.confirm(`Permanently delete user account "${u.name}"?`)) return;
            this.runUserAction(u, 'delete');
        },
        async inspectUser(u) {
            const { data } = await axios.get(`/api/admin/users/${u.id}/activity`);
            this.inspectedUser = data;
            this.inspectedEdit = { name: data.user.name || '', bio: data.user.bio || '' };
        },
        async saveInspectedUserInfo() {
            if (!this.inspectedUser) return;
            await axios.post(`/api/admin/users/${this.inspectedUser.user.id}/action`, {
                action: 'update_info',
                name: this.inspectedEdit.name,
                bio: this.inspectedEdit.bio,
            });
            this.$store.dispatch('showToast', 'User account updated.');
            await this.inspectUser(this.inspectedUser.user);
            await this.loadUsers(this.usersPagination.current_page);
        },
        async loadContent(page = 1) {
            const { data } = await axios.get('/api/admin/content', { params: { ...this.contentFilters, page } });
            this.contentItems = data.items || [];
        },
        async moderateContentItem(item, action) {
            if (action === 'delete' && !window.confirm('Permanently delete this item?')) return;
            const targetType = this.contentFilters.type === 'comments' ? 'comment' : 'post';
            await axios.post('/api/admin/content/action', {
                target_type: targetType,
                target_id: item.id,
                action,
            });
            this.$store.dispatch('showToast', `Content #${item.id}: ${action}`);
            await this.loadContent(1);
        },
        async loadAdminPages() {
            const { data } = await axios.get('/api/admin/pages', { params: this.pageFilters });
            this.adminPages = data.pages || [];
        },
        async runPageAction(pg, action, extra = {}) {
            if (action === 'delete' && !window.confirm(`Delete Page "${pg.name}"?`)) return;
            await axios.post(`/api/admin/pages/${pg.id}/action`, { action, ...extra });
            this.$store.dispatch('showToast', `Page updated: ${action}`);
            await this.loadAdminPages();
        },
        promptAssignPageAdmin(pg) {
            const ident = window.prompt('Enter User Email, Name, or ID to assign as Page Admin:');
            if (!ident) return;
            this.runPageAction(pg, 'assign_admin', { user_identifier: ident, role: 'admin' });
        },
        async loadAdminGroups() {
            const { data } = await axios.get('/api/admin/groups', { params: this.groupFilters });
            this.adminGroups = data.groups || [];
        },
        async runGroupAction(gr, action, extra = {}) {
            if (action === 'delete' && !window.confirm(`Delete Group "${gr.name}"?`)) return;
            await axios.post(`/api/admin/groups/${gr.id}/action`, { action, ...extra });
            this.$store.dispatch('showToast', `Group updated: ${action}`);
            await this.loadAdminGroups();
        },
        promptTransferGroupOwner(gr) {
            const ident = window.prompt('Enter New Owner Email, Name, or ID:');
            if (!ident) return;
            this.runGroupAction(gr, 'transfer_owner', { user_identifier: ident });
        },
        async loadAdminReports() {
            const { data } = await axios.get('/api/admin/reports', { params: this.reportFilters });
            this.adminReports = data.reports || [];
        },
        openResolveModal(rep) {
            this.resolvingReport = rep;
            this.resolveForm = {
                status: rep.status === 'new' ? 'in_review' : rep.status,
                target_action: 'none',
                admin_notes: rep.admin_notes || '',
                resolution: rep.resolution || '',
            };
        },
        async submitReportResolution() {
            if (!this.resolvingReport) return;
            await axios.post(`/api/admin/reports/${this.resolvingReport.id}/resolve`, this.resolveForm);
            this.resolvingReport = null;
            this.$store.dispatch('showToast', 'Report updated.');
            this.$store.dispatch('fetchMe');
            await this.loadAdminReports();
        },
        async savePlatformSettings() {
            const { data } = await axios.put('/api/admin/settings', this.settingsForm);
            this.settingsForm = { ...this.settingsForm, ...(data.settings || {}) };
            this.$store.dispatch('showToast', 'Platform settings saved.');
        },
    },
};
</script>
