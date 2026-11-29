<template>
    <DashboardShell
        :title="$t('user_dashboard_title')"
        badge="USER SPACE · LEVEL 2"
        :items="navItems"
        back-link="/">

        <!-- 1. OVERVIEW (/dashboard) -->
        <div v-if="section === 'overview'" class="space-y-5">
            <!-- Direct Super Admin & AI Studio Shortcut -->
            <div v-if="isSuperAdmin" class="p-4 rounded-2xl bg-gradient-to-r from-blue-700 via-blue-800 to-amber-700 text-white flex flex-wrap items-center justify-between gap-3 shadow-md">
                <div>
                    <p class="text-sm font-extrabold">👑 {{ tr('Accès Super Administrateur Activé', 'صلاحية المدير العام (Super Admin) مفعّلة لحسابك', 'Super Admin Access Enabled') }}</p>
                    <p class="text-xs text-blue-100">{{ tr('Gérez la plateforme, verrouillez l\'accès admin et utilisez les outils IA OpenRouter.', 'يمكنك إدارة المنصة بالكامل، تثبيت الإدارة لحسابك للأبد، واستخدام أدوات الذكاء الاصطناعي OpenRouter.', 'Manage the platform, lock Super Admin to your account forever, and use OpenRouter AI tools.') }}</p>
                </div>
                <div class="flex flex-wrap gap-2">
                    <router-link to="/admin/dashboard" class="px-3.5 py-2 rounded-xl bg-white text-blue-800 font-extrabold text-xs shadow hover:bg-blue-50 transition">
                        👑 {{ tr('Ouvrir Admin', 'فتح لوحة الإدارة العليا', 'Open Super Admin') }}
                    </router-link>
                    <router-link to="/admin/ai" class="px-3.5 py-2 rounded-xl bg-amber-500 text-white font-extrabold text-xs shadow hover:bg-amber-600 transition">
                        🤖 {{ tr('Studio IA', 'الذكاء الاصطناعي (AI)', 'AI Studio') }}
                    </router-link>
                </div>
            </div>

            <div class="grid grid-cols-2 sm:grid-cols-4 xl:grid-cols-7 gap-3">
                <div v-for="c in statCards" :key="c.label" class="sb-card-subtle p-4">
                    <p class="text-xs font-bold text-slate-500">{{ c.label }}</p>
                    <p class="text-2xl font-extrabold text-blue-700 dark:text-blue-300">{{ c.value }}</p>
                </div>
            </div>

            <!-- My Managed Pages -->
            <div class="sb-card-subtle p-4 md:p-5 space-y-3">
                <div class="flex items-center justify-between">
                    <h3 class="text-sm font-extrabold">🚩 {{ tr('Mes Pages Gérées', 'صفحاتي التي أديرها', 'Pages I Manage') }}</h3>
                    <router-link to="/pages" class="text-xs font-extrabold text-blue-600 hover:underline">+ {{ $t('create_page') }}</router-link>
                </div>
                <div v-if="overviewData.managed_pages.length === 0" class="text-xs text-slate-500">{{ $t('no_pages') }}</div>
                <div class="grid grid-cols-1 md:grid-cols-2 gap-3">
                    <div v-for="p in overviewData.managed_pages" :key="p.id" class="p-3 rounded-xl border-2 border-blue-200 dark:border-slate-800 flex items-center justify-between gap-3">
                        <div class="flex items-center gap-2.5 min-w-0">
                            <img :src="$avatar(p.avatar, p.name)" class="w-10 h-10 rounded-xl object-cover border border-blue-400">
                            <div class="min-w-0">
                                <router-link :to="'/pages/' + p.id" class="text-xs font-extrabold hover:text-blue-600 block truncate">{{ p.name }}</router-link>
                                <span class="text-[10px] font-bold uppercase text-blue-600">{{ p.my_role || 'owner' }} · {{ p.followers_count }} followers</span>
                            </div>
                        </div>
                        <router-link :to="'/pages/' + p.id + '/manage'" class="sb-btn-primary text-xs py-1.5 px-3 shrink-0">📊 Manage</router-link>
                    </div>
                </div>
            </div>

            <!-- My Groups -->
            <div class="sb-card-subtle p-4 md:p-5 space-y-3">
                <div class="flex items-center justify-between">
                    <h3 class="text-sm font-extrabold">🏛️ {{ tr('Mes Groupes (Créés & Rejoints)', 'مجموعاتي (التي أنشأتها أو انضممت إليها)', 'My Groups (Owned & Joined)') }}</h3>
                    <router-link to="/groups" class="text-xs font-extrabold text-blue-600 hover:underline">+ {{ $t('create_group') }}</router-link>
                </div>
                <div v-if="overviewData.my_groups.length === 0" class="text-xs text-slate-500">{{ $t('no_groups') }}</div>
                <div class="grid grid-cols-1 md:grid-cols-2 gap-3">
                    <div v-for="g in overviewData.my_groups" :key="g.id" class="p-3 rounded-xl border-2 border-blue-200 dark:border-slate-800 flex items-center justify-between gap-3">
                        <div class="flex items-center gap-2.5 min-w-0">
                            <img :src="$avatar(g.avatar, g.name)" class="w-10 h-10 rounded-xl object-cover border border-blue-400">
                            <div class="min-w-0">
                                <router-link :to="'/groups/' + g.id" class="text-xs font-extrabold hover:text-blue-600 block truncate">{{ g.name }}</router-link>
                                <span class="text-[10px] font-bold uppercase text-blue-600">{{ g.membership_role || 'member' }} · {{ g.members_count }} members</span>
                            </div>
                        </div>
                        <router-link v-if="g.can_manage" :to="'/groups/' + g.id + '/manage'" class="sb-btn-primary text-xs py-1.5 px-3 shrink-0">📊 Manage</router-link>
                        <router-link v-else :to="'/groups/' + g.id" class="sb-btn-outline text-xs py-1.5 px-3 shrink-0">Open</router-link>
                    </div>
                </div>
            </div>
        </div>

        <!-- 2. PROFILE & ACCOUNT SECURITY (/dashboard/profile) -->
        <div v-else-if="section === 'profile'" class="grid grid-cols-1 lg:grid-cols-2 gap-5">
            <form @submit.prevent="saveProfileInfo" class="sb-card-subtle p-5 space-y-4">
                <h3 class="text-sm font-extrabold text-blue-700 dark:text-blue-300">👤 {{ $t('edit_profile') }}</h3>

                <div class="space-y-3 text-xs">
                    <div>
                        <label class="font-extrabold block mb-1">{{ $t('full_name') }}</label>
                        <input v-model="profileForm.name" type="text" required class="sb-input text-xs">
                    </div>
                    <div>
                        <label class="font-extrabold block mb-1">{{ $t('bio_label') }}</label>
                        <textarea v-model="profileForm.bio" rows="3" class="sb-input text-xs resize-none"></textarea>
                    </div>
                    <div>
                        <label class="font-extrabold block mb-1">{{ $t('location_label') }}</label>
                        <input v-model="profileForm.location" type="text" class="sb-input text-xs">
                    </div>
                    <div>
                        <label class="font-extrabold block mb-1">{{ $t('website_label') }}</label>
                        <input v-model="profileForm.website" type="text" class="sb-input text-xs">
                    </div>
                    <div>
                        <label class="font-extrabold block mb-1">🩺 {{ tr('Profession', 'المهنة', 'Profession') }}</label>
                        <select v-model="profileForm.profession" class="sb-input text-xs">
                            <option value="doctor">🩺 طبيب — Médecin (Publication Médicale IA)</option>
                            <option value="dentist">🦷 طبيب أسنان — Chirurgien-dentiste</option>
                            <option value="pharmacist">💊 صيدلي — Pharmacien</option>
                            <option value="nurse">🏥 ممرض — Infirmier</option>
                            <option value="professor">🎓 أستاذ جامعي / باحث — Professeur / Chercheur</option>
                            <option value="teacher">📚 أستاذ تعليم — Enseignant</option>
                            <option value="engineer">⚙️ مهندس — Ingénieur</option>
                            <option value="lawyer">⚖️ محامي / حقوقي — Avocat / Juriste</option>
                            <option value="student">📖 طالب — Étudiant</option>
                            <option value="merchant">💼 تاجر / رائد أعمال — Commerçant</option>
                            <option value="journalist">📰 صحفي / إعلامي — Journaliste</option>
                            <option value="civil_servant">🏛️ موظف — Fonctionnaire</option>
                            <option value="artisan">🛠️ حرفي / مهنة حرة — Artisan</option>
                            <option value="other">👤 مهنة أخرى — Autre profession</option>
                        </select>
                    </div>
                    <div v-if="profileForm.profession === 'doctor'">
                        <label class="font-extrabold block mb-1">🔬 {{ tr('Spécialité médicale', 'الاختصاص الطبي', 'Medical Specialty') }}</label>
                        <select v-model="profileForm.medical_specialty" class="sb-input text-xs">
                            <option value="medecine_generale">Médecine Générale & Interne — الطب العام والداخلي</option>
                            <option value="cardiologie">Cardiologie — أمراض القلب والشرايين</option>
                            <option value="pediatrie">Pédiatrie — طب الأطفال</option>
                            <option value="neurologie">Neurologie — طب الأعصاب</option>
                            <option value="endocrinologie">Endocrinologie & Diabétologie — الغدد الصماء والسكري</option>
                            <option value="oncologie">Oncologie & Hématologie — الأورام وأمراض الدم</option>
                            <option value="gastro_enterologie">Gastro-entérologie — الجهاز الهضمي</option>
                            <option value="pneumologie">Pneumologie — الأمراض الصدرية</option>
                            <option value="gynecologie_obstetrique">Gynécologie & Obstétrique — النساء والتوليد</option>
                            <option value="chirurgie_generale">Chirurgie Générale — الجراحة العامة</option>
                            <option value="orthopedie_rhumatologie">Orthopédie & Rhumatologie — العظام والروماتيزم</option>
                            <option value="nephrologie_urologie">Néphrologie & Urologie — الكلى والمسالك</option>
                            <option value="dermatologie">Dermatologie — الأمراض الجلدية</option>
                            <option value="ophtalmologie">Ophtalmologie — طب العيون</option>
                            <option value="orl">ORL — الأنف والأذن والحنجرة</option>
                            <option value="psychiatrie">Psychiatrie — الطب النفسي</option>
                            <option value="maladies_infectieuses">Maladies Infectieuses — الأمراض المعدية</option>
                            <option value="urgences_reanimation">Urgences & Réanimation — الاستعجالات والإنعاش</option>
                            <option value="radiologie">Radiologie — الأشعة والتصوير الطبي</option>
                            <option value="sante_publique">Santé Publique — الصحة العمومية</option>
                        </select>
                    </div>
                    <div class="flex flex-wrap gap-2 pt-1">
                        <label class="sb-btn-outline text-xs cursor-pointer">
                            📷 {{ $t('change_avatar') }}
                            <input type="file" accept="image/*" class="hidden" @change="pickAvatar">
                        </label>
                        <label class="sb-btn-outline text-xs cursor-pointer">
                            🖼️ {{ $t('change_cover') }}
                            <input type="file" accept="image/*" class="hidden" @change="pickCover">
                        </label>
                    </div>
                </div>

                <div class="flex justify-end">
                    <button type="submit" class="sb-btn-primary text-xs">{{ $t('save_changes') }}</button>
                </div>
            </form>

            <!-- Email & Password Security -->
            <form @submit.prevent="saveSecurity" class="sb-card-subtle p-5 space-y-4">
                <h3 class="text-sm font-extrabold text-blue-700 dark:text-blue-300">🔐 {{ tr('Email & Mot de passe', 'البريد الإلكتروني وكلمة المرور', 'Email & Password Security') }}</h3>

                <div class="space-y-3 text-xs">
                    <div>
                        <label class="font-extrabold block mb-1">Email</label>
                        <input v-model="securityForm.email" type="email" required class="sb-input text-xs">
                    </div>
                    <div>
                        <label class="font-extrabold block mb-1">{{ tr('Mot de passe actuel (requis)', 'كلمة المرور الحالية (مطلوبة)', 'Current Password (Required)') }}</label>
                        <input v-model="securityForm.current_password" type="password" required class="sb-input text-xs">
                    </div>
                    <div>
                        <label class="font-extrabold block mb-1">{{ tr('Nouveau mot de passe (optionnel)', 'كلمة المرور الجديدة (اختياري)', 'New Password (Optional)') }}</label>
                        <input v-model="securityForm.new_password" type="password" minlength="8" class="sb-input text-xs">
                    </div>
                    <div>
                        <label class="font-extrabold block mb-1">{{ $t('auth_confirm_password') }}</label>
                        <input v-model="securityForm.new_password_confirmation" type="password" class="sb-input text-xs">
                    </div>
                </div>

                <div class="flex justify-end">
                    <button type="submit" class="sb-btn-primary text-xs">{{ $t('save_changes') }}</button>
                </div>
            </form>
        </div>

        <!-- 3. MY CONTENT (/dashboard/posts) -->
        <div v-else-if="section === 'posts'" class="space-y-4">
            <div class="sb-card-subtle p-3.5 flex flex-wrap items-center gap-2">
                <button v-for="tb in contentTabs" :key="tb.id"
                        @click="activeContentTab = tb.id"
                        class="px-3.5 py-1.5 rounded-xl text-xs font-extrabold border-2 transition"
                        :class="activeContentTab === tb.id ? 'bg-blue-600 text-white border-blue-700' : 'border-blue-200 dark:border-slate-700'">
                    {{ tb.label }}
                </button>
            </div>

            <div v-if="activeContentTab === 'my_posts'" class="flex flex-col items-center space-y-4">
                <div v-if="myContent.my_posts.length === 0" class="sb-card-subtle w-full p-8 text-center text-xs text-slate-500">{{ $t('empty_feed') }}</div>
                <Post v-for="p in myContent.my_posts" :key="'mp-' + p.id" :post="p"
                      @post-deleted="(id) => (myContent.my_posts = myContent.my_posts.filter((x) => x.id !== id))" />
            </div>

            <div v-else-if="activeContentTab === 'saved_posts'" class="flex flex-col items-center space-y-4">
                <div v-if="myContent.saved_posts.length === 0" class="sb-card-subtle w-full p-8 text-center text-xs text-slate-500">{{ $t('no_results') }}</div>
                <Post v-for="p in myContent.saved_posts" :key="'sp-' + p.id" :post="p"
                      @post-saved-changed="({ id, saved }) => { if (!saved) myContent.saved_posts = myContent.saved_posts.filter((x) => x.id !== id); }" />
            </div>

            <div v-else-if="activeContentTab === 'media_posts'" class="grid grid-cols-1 md:grid-cols-2 gap-4">
                <div v-for="m in myContent.media_posts" :key="'med-' + m.id" class="sb-card-subtle overflow-hidden">
                    <img v-if="m.image" :src="m.image" class="w-full h-56 object-cover">
                    <video v-else-if="m.video" :src="m.video" controls class="w-full h-56 bg-black"></video>
                    <div class="p-3 flex items-center justify-between text-xs">
                        <span class="truncate">{{ m.body || '#' + m.id }}</span>
                        <router-link :to="'/posts/' + m.id" class="font-extrabold text-blue-600 shrink-0">View →</router-link>
                    </div>
                </div>
            </div>

            <div v-else class="space-y-2.5">
                <div v-for="c in myContent.my_comments" :key="'mc-' + c.id" class="sb-card-subtle p-4 flex items-center justify-between gap-3 text-xs">
                    <div>
                        <p class="font-bold">{{ c.body }}</p>
                        <p class="text-slate-400">On: {{ c.post_excerpt }} · {{ $timeAgo(c.created_at) }}</p>
                    </div>
                    <div class="flex items-center gap-2 shrink-0">
                        <router-link :to="'/posts/' + c.post_id" class="sb-btn-outline text-xs py-1 px-2.5">Post</router-link>
                        <button @click="deleteMyComment(c.id)" class="sb-btn-danger text-xs py-1 px-2.5">🗑️</button>
                    </div>
                </div>
            </div>
        </div>

        <!-- 4. FRIENDS & REQUESTS (/dashboard/friends) -->
        <div v-else-if="section === 'friends'" class="space-y-5">
            <!-- Incoming Friend Requests -->
            <div class="sb-card-subtle p-4 space-y-3">
                <h3 class="text-sm font-extrabold">📥 {{ $t('friend_requests_incoming') }} ({{ friendsData.incoming_requests.length }})</h3>
                <div v-if="friendsData.incoming_requests.length === 0" class="text-xs text-slate-500">{{ $t('no_results') }}</div>
                <div v-for="req in friendsData.incoming_requests" :key="'in-' + req.id" class="flex items-center justify-between gap-3 p-2.5 rounded-xl border border-blue-100 dark:border-slate-800 text-xs">
                    <router-link v-if="req.user" :to="'/users/' + req.user.id" class="flex items-center gap-2.5 font-extrabold">
                        <img :src="$avatar(req.user.avatar, req.user.name)" class="w-9 h-9 rounded-full object-cover border border-blue-400">
                        <span>{{ req.user.name }}</span>
                    </router-link>
                    <div class="flex gap-1.5">
                        <button @click="respondFriendReq(req.id, 'accept')" class="sb-btn-primary text-xs py-1 px-3">{{ $t('accept_request') }}</button>
                        <button @click="respondFriendReq(req.id, 'reject')" class="sb-btn-outline text-xs py-1 px-3">{{ $t('reject_request') }}</button>
                    </div>
                </div>
            </div>

            <!-- Sent Requests -->
            <div class="sb-card-subtle p-4 space-y-3">
                <h3 class="text-sm font-extrabold">📤 {{ $t('friend_requests_sent') }} ({{ friendsData.outgoing_requests.length }})</h3>
                <div v-if="friendsData.outgoing_requests.length === 0" class="text-xs text-slate-500">{{ $t('no_results') }}</div>
                <div v-for="req in friendsData.outgoing_requests" :key="'out-' + req.id" class="flex items-center justify-between gap-3 p-2.5 rounded-xl border border-blue-100 dark:border-slate-800 text-xs">
                    <span class="font-bold">{{ req.user ? req.user.name : '' }}</span>
                    <button @click="cancelFriendReq(req.id)" class="sb-btn-outline text-xs py-1 px-3">{{ $t('cancel_request') }}</button>
                </div>
            </div>

            <!-- Friends List -->
            <div class="sb-card-subtle p-4 space-y-3">
                <h3 class="text-sm font-extrabold">👥 {{ $t('all_friends') }} ({{ friendsData.friends.length }})</h3>
                <div class="grid grid-cols-1 sm:grid-cols-2 md:grid-cols-3 gap-3">
                    <div v-for="f in friendsData.friends" :key="f.id" class="p-3 rounded-xl border border-blue-200 dark:border-slate-800 flex items-center justify-between gap-2 text-xs">
                        <router-link :to="'/users/' + f.id" class="flex items-center gap-2 font-extrabold truncate">
                            <img :src="$avatar(f.avatar, f.name)" class="w-9 h-9 rounded-full object-cover border border-blue-400">
                            <span class="truncate">{{ f.name }}</span>
                        </router-link>
                        <button @click="unfriend(f.id)" class="text-red-600 font-bold hover:underline shrink-0">{{ $t('unfriend') }}</button>
                    </div>
                </div>
            </div>
        </div>

        <!-- 5. MY ACTIVITY & REPORTS (/dashboard/activity) -->
        <div v-else-if="section === 'activity'" class="space-y-5">
            <!-- My Reports Tracker -->
            <div class="sb-card-subtle p-4 space-y-3">
                <h3 class="text-sm font-extrabold">🚩 {{ tr('Suivi de mes signalements', 'متابعة البلاغات التي أرسلتها', 'My Submitted Reports & Decisions') }} ({{ activityData.reports.length }})</h3>
                <div v-if="activityData.reports.length === 0" class="text-xs text-slate-500">{{ $t('no_results') }}</div>
                <div v-for="r in activityData.reports" :key="r.id" class="p-3 rounded-xl border border-blue-100 dark:border-slate-800 text-xs space-y-1">
                    <div class="flex items-center justify-between">
                        <span class="font-extrabold uppercase text-blue-700">{{ r.target_type }} #{{ r.target_id }} — {{ r.reason }}</span>
                        <span class="px-2 py-0.5 rounded-full font-extrabold uppercase bg-blue-100 text-blue-800">{{ r.status }}</span>
                    </div>
                    <p v-if="r.resolution" class="text-emerald-700 font-bold">✅ Decision: {{ r.resolution }}</p>
                </div>
            </div>

            <div class="grid grid-cols-1 md:grid-cols-3 gap-4">
                <div class="sb-card-subtle p-4 space-y-2 text-xs">
                    <h4 class="font-extrabold text-blue-700">👍 {{ tr('Mes mentions J’aime', 'إعجاباتي', 'My Likes') }} ({{ activityData.likes.length }})</h4>
                    <div v-for="l in activityData.likes" :key="l.id" class="py-1.5 border-b border-blue-50 dark:border-slate-800">
                        <router-link :to="'/posts/' + l.post_id" class="hover:text-blue-600 font-semibold block truncate">{{ l.post_excerpt }}</router-link>
                        <span class="text-[10px] text-slate-400">{{ $timeAgo(l.created_at) }}</span>
                    </div>
                </div>

                <div class="sb-card-subtle p-4 space-y-2 text-xs">
                    <h4 class="font-extrabold text-blue-700">💬 {{ tr('Mes commentaires', 'تعليقاتي', 'My Comments') }} ({{ activityData.comments.length }})</h4>
                    <div v-for="c in activityData.comments" :key="c.id" class="py-1.5 border-b border-blue-50 dark:border-slate-800">
                        <router-link :to="'/posts/' + c.post_id" class="hover:text-blue-600 font-semibold block truncate">{{ c.body }}</router-link>
                        <span class="text-[10px] text-slate-400">{{ $timeAgo(c.created_at) }}</span>
                    </div>
                </div>

                <div class="sb-card-subtle p-4 space-y-2 text-xs">
                    <h4 class="font-extrabold text-blue-700">↗️ {{ tr('Mes partages', 'مشاركاتي', 'Shared Posts') }} ({{ activityData.shares.length }})</h4>
                    <div v-for="s in activityData.shares" :key="s.id" class="py-1.5 border-b border-blue-50 dark:border-slate-800">
                        <router-link :to="'/posts/' + s.id" class="hover:text-blue-600 font-semibold block truncate">{{ s.original_excerpt }}</router-link>
                        <span class="text-[10px] text-slate-400">{{ $timeAgo(s.created_at) }}</span>
                    </div>
                </div>
            </div>
        </div>

        <!-- 6. PRIVACY & BLOCKED USERS (/dashboard/privacy) -->
        <div v-else-if="section === 'privacy'" class="space-y-5">
            <form @submit.prevent="savePrivacySettings" class="sb-card-subtle p-5 space-y-4 text-xs">
                <h3 class="text-sm font-extrabold text-blue-700 dark:text-blue-300">🛡️ {{ tr('Confidentialité du compte & Publications', 'إعدادات الخصوصية والمنشورات', 'Account & Post Privacy Settings') }}</h3>

                <div class="max-w-sm">
                    <label class="font-extrabold block mb-1">{{ tr('Visibilité par défaut des publications', 'الخصوصية الافتراضية للمنشورات', 'Default Post Visibility') }}</label>
                    <select v-model="privacyForm.default_post_visibility" class="sb-input text-xs">
                        <option value="public">🌍 {{ $t('visibility_public') }}</option>
                        <option value="friends">👥 {{ $t('visibility_friends') }}</option>
                    </select>
                </div>

                <div class="space-y-2.5 font-bold">
                    <label class="flex items-center gap-2.5 p-3 rounded-xl bg-blue-50/50 dark:bg-slate-800 border border-blue-200 dark:border-slate-700">
                        <input v-model="privacyForm.allow_friend_requests" type="checkbox" class="w-4 h-4">
                        <span>{{ tr('Autoriser les autres utilisateurs à m’envoyer des demandes d’amis', 'السماح للآخرين بإرسال طلبات صداقة لي', 'Allow other users to send me friend requests') }}</span>
                    </label>
                    <label class="flex items-center gap-2.5 p-3 rounded-xl bg-blue-50/50 dark:bg-slate-800 border border-blue-200 dark:border-slate-700">
                        <input v-model="privacyForm.allow_messages" type="checkbox" class="w-4 h-4">
                        <span>{{ tr('Autoriser les messages directs des non-amis', 'السماح باستقبال رسائل من غير الأصدقاء', 'Allow direct messages from non-friends') }}</span>
                    </label>
                </div>

                <button type="submit" class="sb-btn-primary text-xs">{{ $t('save_changes') }}</button>
            </form>

            <!-- Blocked Users List -->
            <div class="sb-card-subtle p-5 space-y-3 text-xs">
                <h3 class="text-sm font-extrabold text-red-600">🚫 {{ tr('Utilisateurs Bloqués', 'قائمة المستخدمين المحظورين', 'Blocked Users') }} ({{ blockedUsers.length }})</h3>
                <div v-if="blockedUsers.length === 0" class="text-slate-500">{{ tr('Aucun utilisateur bloqué.', 'لا يوجد مستخدمون محظورون.', 'You have not blocked any users.') }}</div>
                <div v-for="b in blockedUsers" :key="b.id" class="flex items-center justify-between p-3 rounded-xl border border-blue-100 dark:border-slate-800">
                    <div class="flex items-center gap-2.5">
                        <img v-if="b.user" :src="$avatar(b.user.avatar, b.user.name)" class="w-8 h-8 rounded-full object-cover">
                        <span class="font-extrabold">{{ b.user ? b.user.name : 'User' }}</span>
                    </div>
                    <button v-if="b.user" @click="unblock(b.user.id)" class="sb-btn-outline text-xs py-1 px-3">{{ $t('unblock_user') }}</button>
                </div>
            </div>
        </div>
    </DashboardShell>
</template>

<script>
import { mapGetters } from 'vuex';
import DashboardShell from '../../components/DashboardShell';
import Post from '../../components/Post';
import { compressImageToDataUrl } from '../../utils/media';

export default {
    name: 'UserDashboard',
    components: { DashboardShell, Post },
    data() {
        return {
            overviewData: { stats: {}, managed_pages: [], followed_pages: [], my_groups: [] },
            profileForm: { name: '', bio: '', location: '', website: '', profession: 'other', medical_specialty: 'medecine_generale', avatar: null, cover: null },
            securityForm: { email: '', current_password: '', new_password: '', new_password_confirmation: '' },
            activeContentTab: 'my_posts',
            myContent: { my_posts: [], saved_posts: [], media_posts: [], my_comments: [] },
            friendsData: { friends: [], incoming_requests: [], outgoing_requests: [] },
            activityData: { likes: [], comments: [], shares: [], reports: [] },
            privacyForm: { default_post_visibility: 'public', allow_friend_requests: true, allow_messages: true },
            blockedUsers: [],
        };
    },
    computed: {
        ...mapGetters(['authUser', 'locale', 'counts', 'isSuperAdmin']),
        section() {
            const p = this.$route.path;
            if (p.endsWith('/profile')) return 'profile';
            if (p.endsWith('/posts')) return 'posts';
            if (p.endsWith('/friends')) return 'friends';
            if (p.endsWith('/activity')) return 'activity';
            if (p.endsWith('/privacy')) return 'privacy';
            return 'overview';
        },
        navItems() {
            return [
                { to: '/dashboard', icon: '🏠', label: this.tr('Aperçu', 'نظرة عامة', 'Overview'), exact: true },
                { to: '/dashboard/profile', icon: '👤', label: this.tr('Profil & Sécurité', 'الملف والأمان', 'Profile & Security') },
                { to: '/dashboard/posts', icon: '📝', label: this.tr('Mes Publications & Enregistrés', 'منشوراتي والمحفوظات', 'My Posts & Saved') },
                { to: '/dashboard/friends', icon: '👥', label: this.tr('Amis & Demandes', 'الأصدقاء والطلبات', 'Friends & Requests'), count: this.counts.pending_friend_requests || 0 },
                { to: '/dashboard/activity', icon: '📈', label: this.tr('Activité & Signalements', 'نشاطي وبلاغاتي', 'Activity & Reports') },
                { to: '/dashboard/privacy', icon: '🔒', label: this.tr('Confidentialité & Blocages', 'الخصوصية والحظر', 'Privacy & Blocking') },
            ];
        },
        statCards() {
            const s = this.overviewData.stats || {};
            return [
                { label: this.tr('Mes Posts', 'منشوراتي', 'My Posts'), value: s.posts || 0 },
                { label: this.tr('Enregistrés', 'المحفوظات', 'Saved Posts'), value: s.saved_posts || 0 },
                { label: this.tr('Amis', 'الأصدقاء', 'Friends'), value: s.friends || 0 },
                { label: this.tr('Commentaires', 'تعليقاتي', 'Comments'), value: s.comments || 0 },
                { label: this.tr('J’aime donnés', 'إعجاباتي', 'Likes Given'), value: s.likes_given || 0 },
                { label: this.tr('Signalements', 'بلاغاتي', 'My Reports'), value: s.reports || 0 },
                { label: this.tr('Bloqués', 'المحظورون', 'Blocked'), value: s.blocked_users || 0 },
            ];
        },
        contentTabs() {
            return [
                { id: 'my_posts', label: `${this.tr('Mes Posts', 'منشوراتي', 'My Posts')} (${this.myContent.my_posts.length})` },
                { id: 'saved_posts', label: `🔖 ${this.tr('Enregistrés', 'المحفوظات', 'Saved')} (${this.myContent.saved_posts.length})` },
                { id: 'media_posts', label: `📷 ${this.tr('Mes Médias', 'الوسائط', 'My Media')} (${this.myContent.media_posts.length})` },
                { id: 'my_comments', label: `💬 ${this.tr('Mes Commentaires', 'تعليقاتي', 'My Comments')} (${this.myContent.my_comments.length})` },
            ];
        },
    },
    async mounted() {
        if (!this.authUser) {
            await this.$store.dispatch('fetchMe');
        }
        this.hydrateForms();
        await this.loadSection();
    },
    methods: {
        tr(fr, ar, en) {
            if (this.locale === 'ar') return ar;
            if (this.locale === 'en') return en;
            return fr;
        },
        hydrateForms() {
            if (!this.authUser) return;
            this.profileForm = {
                name: this.authUser.name || '',
                bio: this.authUser.bio || '',
                location: this.authUser.location || '',
                website: this.authUser.website || '',
                profession: this.authUser.profession || 'other',
                medical_specialty: this.authUser.medical_specialty || 'medecine_generale',
                avatar: null,
                cover: null,
            };
            this.securityForm.email = this.authUser.email || '';
            this.privacyForm = {
                default_post_visibility: this.authUser.default_post_visibility || 'public',
                allow_friend_requests: this.authUser.allow_friend_requests !== false,
                allow_messages: this.authUser.allow_messages !== 'friends' && this.authUser.allow_messages !== false,
            };
        },
        async loadSection() {
            if (this.section === 'overview') {
                const { data } = await axios.get('/api/dashboard/overview');
                this.overviewData = data;
            } else if (this.section === 'posts') {
                const { data } = await axios.get('/api/dashboard/content');
                this.myContent = data;
            } else if (this.section === 'friends') {
                const { data } = await axios.get('/api/friends');
                this.friendsData = data;
            } else if (this.section === 'activity') {
                const { data } = await axios.get('/api/dashboard/activity');
                this.activityData = data;
            } else if (this.section === 'privacy') {
                const { data } = await axios.get('/api/dashboard/blocks');
                this.blockedUsers = data.blocks || [];
            }
        },
        async pickAvatar(e) {
            const f = e.target.files && e.target.files[0];
            if (f) this.profileForm.avatar = await compressImageToDataUrl(f, 500, 0.85);
        },
        async pickCover(e) {
            const f = e.target.files && e.target.files[0];
            if (f) this.profileForm.cover = await compressImageToDataUrl(f, 1400, 0.82);
        },
        async saveProfileInfo() {
            const payload = {
                name: this.profileForm.name,
                bio: this.profileForm.bio,
                location: this.profileForm.location,
                website: this.profileForm.website,
                profession: this.profileForm.profession,
                medical_specialty: this.profileForm.profession === 'doctor' ? this.profileForm.medical_specialty : null,
            };
            if (this.profileForm.avatar) payload.avatar = this.profileForm.avatar;
            if (this.profileForm.cover) payload.cover = this.profileForm.cover;
            const { data } = await axios.put('/api/me', payload);
            this.$store.commit('UPDATE_USER', data.user);
            this.$store.dispatch('showToast', 'Profile updated.');
        },
        async saveSecurity() {
            try {
                const { data } = await axios.post('/api/dashboard/security', this.securityForm);
                this.$store.commit('UPDATE_USER', data.user);
                this.securityForm.current_password = '';
                this.securityForm.new_password = '';
                this.securityForm.new_password_confirmation = '';
                this.$store.dispatch('showToast', 'Account security updated.');
            } catch (e) {
                this.$store.dispatch('showToast', { message: (e.response && e.response.data.message) || 'Error', type: 'error' });
            }
        },
        async deleteMyComment(id) {
            await axios.delete(`/api/comments/${id}`);
            this.myContent.my_comments = this.myContent.my_comments.filter((c) => c.id !== id);
        },
        async respondFriendReq(id, action) {
            await axios.post(`/api/friends/requests/${id}/respond`, { action });
            await this.loadSection();
            this.$store.dispatch('fetchMe');
        },
        async cancelFriendReq(id) {
            await axios.delete(`/api/friends/requests/${id}`);
            await this.loadSection();
        },
        async unfriend(userId) {
            await axios.delete(`/api/friends/${userId}`);
            await this.loadSection();
            this.$store.dispatch('fetchMe');
        },
        async savePrivacySettings() {
            const { data } = await axios.put('/api/me', this.privacyForm);
            this.$store.commit('UPDATE_USER', data.user);
            this.$store.dispatch('showToast', 'Privacy preferences saved.');
        },
        async unblock(userId) {
            await axios.delete(`/api/users/${userId}/block`);
            this.blockedUsers = this.blockedUsers.filter((b) => !b.user || b.user.id !== userId);
            this.$store.dispatch('showToast', 'User unblocked.');
        },
    },
};
</script>
