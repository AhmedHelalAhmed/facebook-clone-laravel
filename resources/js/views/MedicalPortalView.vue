<template>
    <div class="max-w-5xl mx-auto px-3 md:px-6 py-5 space-y-5">
        <!-- Header Banner -->
        <div class="rounded-2xl bg-gradient-to-r from-emerald-700 via-emerald-800 to-teal-900 text-white p-5 md:p-6 shadow-md border border-emerald-600">
            <div class="flex flex-wrap items-center justify-between gap-4">
                <div class="space-y-1">
                    <div class="inline-flex items-center gap-1.5 px-3 py-1 rounded-full bg-white/15 text-emerald-100 text-xs font-extrabold">
                        <span>🩺</span>
                        <span>{{ tr('Portail Médical Scientifique · Algérie', 'الفضاء الطبي العلمي الموثق · الجزائر', 'Verified Scientific Medical Portal · Algeria') }}</span>
                    </div>
                    <h1 class="text-xl md:text-2xl font-extrabold">
                        {{ tr('Publications Médicales IA en Français par Spécialité', 'المنشورات الطبية المترجمة بالفرنسية حسب الاختصاصات', 'French AI Medical Publications by Specialty') }}
                    </h1>
                    <p class="text-xs md:text-sm text-emerald-100 max-w-2xl">
                        {{ tr(
                            'Études et recommandations issues de sources médicales fiables (PubMed/NIH, Europe PMC, OMS/WHO), traduites et synthétisées en français médical par IA.',
                            'دراسات وأبحاث مجلوبة من المصادر الطبية العالمية الموثوقة (PubMed/NIH، Europe PMC، منظمة الصحة العالمية OMS)، مترجمة بالذكاء الاصطناعي من أي لغة إلى الفرنسية ومصنفة حسب الاختصاصات.',
                            'Studies fetched from trusted medical sources (PubMed/NIH, Europe PMC, WHO), translated from any language into French and classified by specialty.'
                        ) }}
                    </p>
                </div>

                <div class="flex flex-wrap items-center gap-2">
                    <button
                        v-if="isDoctor"
                        @click="showStudio = !showStudio"
                        class="px-4 py-2.5 rounded-xl bg-amber-500 hover:bg-amber-600 text-white font-extrabold text-xs md:text-sm shadow transition">
                        🤖 {{ showStudio ? tr('Masquer le Studio IA Médecin', 'إخفاء أستوديو الطبيب الذكي', 'Hide Doctor AI Studio') : tr('Publier via IA Médicale (Médecins)', 'نشر طبي بالذكاء الاصطناعي (للأطباء)', 'Publish via Medical AI (Doctors)') }}
                    </button>
                    <a
                        v-else-if="!authUser"
                        href="/register"
                        class="px-4 py-2 rounded-xl bg-white text-emerald-900 font-extrabold text-xs shadow hover:bg-emerald-50 transition">
                        🩺 {{ tr('Inscription Médecin / Membre', 'تسجيل حساب (طبيب / عضو)', 'Register (Doctor / Member)') }}
                    </a>
                </div>
            </div>
        </div>

        <!-- Guest / Non-Doctor Notice -->
        <div v-if="!authUser" class="p-3.5 rounded-xl bg-emerald-50 dark:bg-slate-800 border border-emerald-200 dark:border-slate-700 flex flex-wrap items-center justify-between gap-2 text-xs font-bold text-emerald-900 dark:text-emerald-200">
            <span>👁️ {{ tr('Navigation libre sans inscription — Consultez gratuitement toutes les publications médicales classées par spécialité.', 'تصفح مجاني للزوار بدون تسجيل — يمكنك قراءة جميع المنشورات الطبية المصنفة حسب الاختصاصات.', 'Free guest browsing without registration — read all medical publications classified by specialty.') }}</span>
            <a href="/login" class="px-3 py-1 rounded-lg bg-emerald-700 text-white font-extrabold hover:bg-emerald-800">{{ tr('Se connecter', 'تسجيل الدخول', 'Sign In') }}</a>
        </div>
        <div v-else-if="!isDoctor" class="p-3 rounded-xl bg-slate-100 dark:bg-slate-800 border border-slate-200 dark:border-slate-700 flex flex-wrap items-center justify-between gap-2 text-xs font-bold text-slate-700 dark:text-slate-300">
            <span>🔒 {{ tr('Le service de publication médicale IA est exclusivement réservé aux comptes ayant la profession « Médecin ».', 'خدمة النشر الطبي بالذكاء الاصطناعي مخصصة حصرياً للأطباء المسجلين.', 'Medical AI publishing is exclusively reserved for registered Doctors.') }}</span>
            <router-link to="/dashboard/profile" class="text-emerald-700 dark:text-emerald-400 font-extrabold hover:underline">
                {{ tr('Modifier ma profession →', 'تحديث المهنة في ملفي الشخصي ←', 'Update profession in profile →') }}
            </router-link>
        </div>

        <!-- DOCTOR-ONLY AI MEDICAL STUDIO -->
        <div v-if="isDoctor && showStudio" class="sb-card p-5 space-y-4 border-2 border-emerald-500">
            <div class="flex flex-wrap items-center justify-between gap-2 pb-3 border-b border-slate-200 dark:border-slate-800">
                <div>
                    <h2 class="text-sm md:text-base font-extrabold text-emerald-800 dark:text-emerald-300">
                        🩺🤖 {{ tr('Studio IA de Publication Médicale (Traduction automatique vers le Français)', 'أستوديو الأطباء للنشر الطبي الذكي (جلب وترجمة تلقائية إلى الفرنسية)', 'Doctor Medical AI Publishing Studio (Auto-Translation to French)') }}
                    </h2>
                    <p class="text-xs text-slate-500">
                        {{ tr('Réservé exclusivement aux médecins · Enregistré en base de données par spécialité et publié sur Web & App', 'حصري للأطباء فقط · يُحفظ في قاعدة البيانات مصنفاً حسب الاختصاص ويُنشر في الموقع والتطبيق', 'Doctors only · Saved in database by specialty & published on Web & App') }}
                    </p>
                </div>
                <span class="px-2.5 py-1 rounded-full text-[11px] font-extrabold" :class="aiConfigured ? 'bg-emerald-100 text-emerald-800' : 'bg-amber-100 text-amber-800'">
                    {{ aiConfigured ? '🟢 OpenRouter IA Prêt' : '⚠️ Configurer OPENROUTER_API_KEY' }}
                </span>
            </div>

            <div class="grid grid-cols-1 md:grid-cols-3 gap-3 text-xs">
                <div>
                    <label class="font-extrabold block mb-1">1. {{ tr('Spécialité médicale', 'الاختصاص الطبي', 'Medical Specialty') }}</label>
                    <select v-model="studio.specialty" class="sb-input text-xs">
                        <option v-for="sp in specialties" :key="sp.slug" :value="sp.slug">
                            {{ sp.icon }} {{ sp.label_fr }} — {{ sp.label_ar }}
                        </option>
                    </select>
                </div>

                <div>
                    <label class="font-extrabold block mb-1">2. {{ tr('Source médicale fiable', 'المصدر الطبي الموثوق', 'Trusted Medical Source') }}</label>
                    <select v-model="studio.source" class="sb-input text-xs">
                        <option value="pubmed">🔬 PubMed / NIH (National Library of Medicine)</option>
                        <option value="europepmc">🧬 Europe PMC (EMBL-EBI Biomedical)</option>
                        <option value="who">🌍 OMS / WHO (Organisation Mondiale de la Santé)</option>
                        <option value="custom_url">🔗 Lien médical vérifié (Lancet, NEJM, BMJ, Inserm, HAS, Mayo...)</option>
                        <option value="raw_text">📝 Texte / Résumé médical (toute langue → Français)</option>
                    </select>
                </div>

                <div>
                    <div class="flex items-center justify-between gap-1 mb-1">
                        <label class="font-extrabold">3. {{ tr('Modèle IA gratuit (OpenRouter)', 'نموذج الذكاء الاصطناعي المجاني', 'Free AI Model') }}</label>
                        <button
                            type="button"
                            @click="syncLiveMedicalModels"
                            :disabled="syncingLiveModels"
                            class="px-2 py-0.5 rounded-lg bg-emerald-600 text-white text-[10px] font-extrabold hover:bg-emerald-700 transition">
                            {{ syncingLiveModels ? '⏳...' : ('🔄 ' + tr('Modèle actif en direct', 'جلب نموذج شغّال حياً', 'Live Working Model')) }}
                        </button>
                    </div>
                    <select v-model="studio.model" class="sb-input text-xs">
                        <option v-for="m in freeModels" :key="m.id" :value="m.id">{{ m.label }}</option>
                    </select>
                    <p v-if="liveModelMsg" class="text-[11px] font-bold text-emerald-700 dark:text-emerald-300 mt-1">{{ liveModelMsg }}</p>
                </div>
            </div>

            <!-- Dynamic Source Input -->
            <div v-if="studio.source === 'custom_url'" class="text-xs">
                <label class="font-extrabold block mb-1">{{ tr('URL de l’article médical (PubMed, OMS, NIH, Lancet, NEJM, BMJ, Inserm, HAS, Mayo Clinic...)', 'رابط المقال من موقع طبي موثوق', 'Trusted Medical Article URL') }}</label>
                <input v-model="studio.source_url" type="url" dir="ltr" placeholder="https://pubmed.ncbi.nlm.nih.gov/..." class="sb-input text-xs">
            </div>

            <div v-else-if="studio.source === 'raw_text'" class="space-y-3 text-xs">
                <div class="grid grid-cols-1 md:grid-cols-2 gap-3">
                    <div>
                        <label class="font-extrabold block mb-1">{{ tr('Titre original (optionnel — toute langue)', 'العنوان الأصلي (بأي لغة)', 'Original Title (any language)') }}</label>
                        <input v-model="studio.raw_title" type="text" class="sb-input text-xs" placeholder="Ex: Novel SGLT2 inhibitor outcomes...">
                    </div>
                    <div>
                        <label class="font-extrabold block mb-1">{{ tr('Nom de la revue / source', 'اسم المجلة أو المصدر الطبي', 'Journal / Source Name') }}</label>
                        <input v-model="studio.source_name" type="text" class="sb-input text-xs" placeholder="Ex: The Lancet / PubMed / NEJM">
                    </div>
                </div>
                <div>
                    <label class="font-extrabold block mb-1">{{ tr('Texte ou résumé médical (Anglais, Arabe, Espagnol, Allemand... → sera traduit en Français)', 'النص أو الملخص الطبي (بأي لغة — سيُترجم ويُلخص علمياً إلى الفرنسية)', 'Medical abstract/text in any language (will be translated into French)') }}</label>
                    <textarea v-model="studio.raw_text" rows="4" class="sb-input text-xs" placeholder="Paste medical study abstract in English, Arabic, Spanish, German..."></textarea>
                </div>
            </div>

            <div v-else class="grid grid-cols-1 md:grid-cols-3 gap-3 text-xs">
                <div class="md:col-span-2">
                    <label class="font-extrabold block mb-1">{{ tr('Sujet clinique / Mots-clés (toute langue : Arabe, Anglais, Français — optionnel)', 'موضوع البحث الطبي (بأي لغة: عربي، إنجليزي، فرنسي — أو اتركه فارغاً لجلب أحدث أبحاث الاختصاص)', 'Clinical topic / keywords (any language, or leave empty for latest in specialty)') }}</label>
                    <input v-model="studio.query" type="text" class="sb-input text-xs" :placeholder="tr('Ex: hypertension artérielle, السكري، AVC ischémique...', 'مثال: ارتفاع ضغط الدم، السكري، الجلطة الدماغية...', 'e.g. heart failure, gestational diabetes...')">
                </div>
                <div>
                    <label class="font-extrabold block mb-1">{{ tr('Nombre d’articles à importer', 'عدد المقالات المجلوبة', 'Articles Count') }}</label>
                    <select v-model.number="studio.count" class="sb-input text-xs">
                        <option :value="1">1 article médical</option>
                        <option :value="2">2 articles médicaux</option>
                        <option :value="3">3 articles médicaux</option>
                    </select>
                </div>
            </div>

            <!-- Publishing Destination -->
            <div class="grid grid-cols-1 md:grid-cols-3 gap-3 text-xs pt-2 border-t border-slate-200 dark:border-slate-800">
                <div>
                    <label class="font-extrabold block mb-1">{{ tr('Destination de publication', 'مكان النشر المتزامن', 'Publishing Destination') }}</label>
                    <select v-model="studio.target_type" class="sb-input text-xs">
                        <option value="personal">👤 {{ tr('Portail Médical + Mon Compte (Fil principal)', 'الفضاء الطبي + حسابي الشخصي (الرئيسية)', 'Medical Portal + My Personal Feed') }}</option>
                        <option value="page" v-if="publishTargets.pages.length > 0">🚩 {{ tr('Portail Médical + Une Page que je gère', 'الفضاء الطبي + صفحة أديرها', 'Medical Portal + Managed Page') }}</option>
                        <option value="group" v-if="publishTargets.groups.length > 0">🏛️ {{ tr('Portail Médical + Un Groupe médical', 'الفضاء الطبي + جروب مشترك فيه', 'Medical Portal + Group') }}</option>
                        <option value="portal_only">🩺 {{ tr('Portail Médical uniquement', 'الفضاء الطبي المصنف فقط', 'Medical Portal Only') }}</option>
                    </select>
                </div>

                <div v-if="studio.target_type === 'page'">
                    <label class="font-extrabold block mb-1">{{ tr('Choisir la Page', 'اختر الصفحة', 'Select Page') }}</label>
                    <select v-model.number="studio.page_id" class="sb-input text-xs">
                        <option v-for="p in publishTargets.pages" :key="p.id" :value="p.id">🚩 {{ p.name }}</option>
                    </select>
                </div>

                <div v-if="studio.target_type === 'group'">
                    <label class="font-extrabold block mb-1">{{ tr('Choisir le Groupe', 'اختر الجروب', 'Select Group') }}</label>
                    <select v-model.number="studio.group_id" class="sb-input text-xs">
                        <option v-for="g in publishTargets.groups" :key="g.id" :value="g.id">🏛️ {{ g.name }}</option>
                    </select>
                </div>

                <div class="flex items-end">
                    <label class="flex items-center gap-2 font-extrabold cursor-pointer p-2.5 rounded-xl bg-emerald-50 dark:bg-slate-800 border border-emerald-200 dark:border-slate-700 w-full">
                        <input v-model="studio.publish_now" type="checkbox" class="w-4 h-4">
                        <span>⚡ {{ tr('Publier automatiquement en Français', 'نشر تلقائي فوري بالفرنسية بعد الجلب', 'Auto-publish immediately in French') }}</span>
                    </label>
                </div>
            </div>

            <div class="flex flex-wrap items-center gap-2 pt-1">
                <button
                    @click="fetchAndTranslate"
                    :disabled="fetchingAi"
                    class="px-5 py-2.5 rounded-xl bg-emerald-700 hover:bg-emerald-800 disabled:opacity-60 text-white font-extrabold text-xs md:text-sm shadow transition">
                    <span v-if="fetchingAi">⏳ {{ tr('Importation & Traduction IA en Français...', 'جاري الجلب من المصدر الطبي والترجمة إلى الفرنسية...', 'Fetching & Translating to French...') }}</span>
                    <span v-else>🚀 {{ tr('Importer & Traduire en Français par IA', 'جلب من المصدر الموثوق وترجمة إلى الفرنسية بالذكاء الاصطناعي', 'Fetch & Translate to French via AI') }}</span>
                </button>
            </div>

            <!-- Drafts Preview before Publishing -->
            <div v-if="drafts.length > 0" class="space-y-3 pt-3 border-t-2 border-emerald-200 dark:border-slate-700">
                <h3 class="text-xs font-extrabold text-emerald-800 dark:text-emerald-300">
                    📝 {{ tr('Aperçu en Français avant publication', 'معاينة وتعديل الترجمة الفرنسية قبل الحفظ والنشر', 'French Preview Before Publishing') }} ({{ drafts.length }})
                </h3>
                <div v-for="(d, idx) in drafts" :key="idx" dir="ltr" class="p-4 rounded-xl bg-slate-50 dark:bg-slate-800 border border-emerald-300 dark:border-slate-700 space-y-2.5 text-left">
                    <div class="flex items-center justify-between gap-2">
                        <span class="text-[11px] font-extrabold text-emerald-700 dark:text-emerald-300">📚 {{ d.source_name }} ({{ d.original_language || 'en' }} → FR)</span>
                        <button @click="drafts.splice(idx, 1)" class="text-xs font-bold text-red-600 hover:underline">Supprimer</button>
                    </div>
                    <input v-model="d.title_fr" type="text" class="sb-input text-xs font-extrabold" placeholder="Titre en français">
                    <textarea v-model="d.summary_fr" rows="5" class="sb-input text-xs"></textarea>
                </div>
                <button
                    @click="publishDrafts"
                    :disabled="publishingDrafts"
                    class="px-5 py-2.5 rounded-xl bg-amber-600 hover:bg-amber-700 text-white font-extrabold text-xs shadow">
                    ✅ {{ publishingDrafts ? 'Publication...' : tr('Confirmer & Publier en Français dans la base de données', 'تأكيد الحفظ في قاعدة البيانات والنشر بالفرنسية', 'Confirm & Publish in French') }}
                </button>
            </div>
        </div>

        <!-- SPECIALTIES FILTER BAR + SEARCH -->
        <div class="sb-card-subtle p-4 space-y-3">
            <div class="flex flex-wrap items-center justify-between gap-2">
                <h2 class="text-xs md:text-sm font-extrabold text-slate-800 dark:text-slate-100">
                    🗂️ {{ tr('Filtrer par Spécialité Médicale', 'تصنيف المنشورات حسب الاختصاصات الطبية', 'Filter by Medical Specialty') }}
                    <span class="text-emerald-700 dark:text-emerald-400">({{ totalCount }})</span>
                </h2>
                <form @submit.prevent="submitSearch" class="flex items-center gap-1.5 w-full sm:w-auto">
                    <input
                        v-model="searchQ"
                        type="text"
                        :placeholder="tr('Rechercher un sujet médical (génération IA auto)...', 'ابحث عن أي موضوع طبي (توليد وترجمة تلقائية للأطباء)...', 'Search any medical topic (auto AI generation)...')"
                        class="sb-input h-9 text-xs sm:w-72">
                    <button type="submit" :disabled="loading || autoGenerating" class="px-3 h-9 rounded-xl bg-emerald-700 text-white text-xs font-extrabold shrink-0">
                        {{ autoGenerating ? '⏳' : '🔍' }}
                    </button>
                </form>
            </div>

            <div v-if="isDoctor && searchQ.trim().length >= 2 && !loading" class="flex flex-wrap items-center justify-between gap-2 p-2.5 rounded-xl bg-emerald-50/80 dark:bg-slate-800 border border-emerald-200 dark:border-slate-700 text-xs">
                <span class="font-bold text-emerald-900 dark:text-emerald-200">
                    🧬 {{ tr('Recherche intelligente médicale active pour :', 'البحث والتوليد الطبي الذكي للموضوع:', 'Smart Medical AI Search for:') }}
                    « {{ searchQ.trim() }} »
                </span>
                <button
                    @click="generateFromSearchNow"
                    :disabled="autoGenerating"
                    class="px-3 py-1.5 rounded-xl bg-amber-600 hover:bg-amber-700 disabled:opacity-60 text-white font-extrabold text-xs shadow-sm">
                    {{ autoGenerating ? '⏳ Traduction IA...' : tr('⚡ Générer une nouvelle étude en Français', '⚡ توليد وترجمة دراسة جديدة بالفرنسية حول هذا الموضوع', '⚡ Generate New French Study') }}
                </button>
            </div>

            <div class="flex items-center gap-1.5 overflow-x-auto pb-1.5">
                <button
                    @click="selectSpecialty('all')"
                    class="px-3 py-1.5 rounded-xl text-xs font-extrabold shrink-0 border transition"
                    :class="selectedSpecialty === 'all' ? 'bg-emerald-700 text-white border-emerald-800 shadow-sm' : 'bg-white dark:bg-slate-800 text-slate-700 dark:text-slate-200 border-slate-200 dark:border-slate-700'">
                    🩺 {{ tr('Toutes', 'كل الاختصاصات', 'All') }} ({{ totalCount }})
                </button>
                <button
                    v-for="sp in specialties"
                    :key="sp.slug"
                    @click="selectSpecialty(sp.slug)"
                    class="px-3 py-1.5 rounded-xl text-xs font-bold shrink-0 border transition"
                    :class="selectedSpecialty === sp.slug ? 'bg-emerald-700 text-white border-emerald-800 shadow-sm' : 'bg-white dark:bg-slate-800 text-slate-700 dark:text-slate-200 border-slate-200 dark:border-slate-700'">
                    {{ sp.icon }} {{ locale === 'ar' ? sp.label_ar : sp.label_fr }}
                    <span v-if="specialtyCounts[sp.slug]" class="ms-1 px-1.5 py-0.2 rounded-full bg-emerald-100 text-emerald-900 text-[10px] font-extrabold">
                        {{ specialtyCounts[sp.slug] }}
                    </span>
                </button>
            </div>
        </div>

        <!-- MEDICAL POSTS LIST (Always rendered cleanly in French scientific layout) -->
        <div v-if="loading || autoGenerating" class="sb-card-subtle p-10 text-center font-extrabold text-emerald-700 space-y-2">
            <div>⏳ {{ autoGenerating
                ? tr('Recherche PubMed/EuropePMC & Traduction IA automatique en Français en cours...', 'جاري البحث التلقائي في المصادر الطبية الموثوقة وترجمة الدراسة إلى الفرنسية وحفظها...', 'Auto-fetching verified study & translating to French...')
                : tr('Chargement des publications médicales...', 'جاري تحميل المنشورات الطبية المصنفة...', 'Loading medical publications...') }}</div>
        </div>

        <div v-else-if="posts.length === 0" class="sb-card-subtle p-10 text-center space-y-2">
            <div class="text-3xl">🩺</div>
            <h3 class="text-base font-extrabold text-slate-800 dark:text-white">
                {{ tr('Aucune publication médicale dans cette spécialité pour le moment', 'لا توجد منشورات طبية محفوظة في هذا الاختصاص حالياً', 'No medical publications in this specialty yet') }}
            </h3>
            <p class="text-xs text-slate-500">
                {{ tr('Les médecins inscrits peuvent importer et traduire des études vérifiées en français via le Studio IA.', 'يمكن للأطباء المسجلين جلب وترجمة أحدث الأبحاث الطبية الموثوقة إلى الفرنسية بضغطة واحدة.', 'Registered doctors can fetch and translate verified medical studies into French in one click.') }}
            </p>
        </div>

        <div v-else class="space-y-4">
            <article
                v-for="mp in posts"
                :key="mp.id"
                dir="ltr"
                class="sb-card p-5 text-left space-y-3.5 border-l-4 border-l-emerald-600">
                <div class="flex flex-wrap items-center justify-between gap-2">
                    <div class="flex flex-wrap items-center gap-2">
                        <span class="px-3 py-1 rounded-full bg-emerald-100 dark:bg-emerald-900/50 text-emerald-800 dark:text-emerald-200 text-xs font-extrabold">
                            {{ (mp.specialty_meta && mp.specialty_meta.icon) || '🩺' }}
                            {{ (mp.specialty_meta && mp.specialty_meta.label_fr) || mp.specialty }}
                        </span>
                        <span class="px-2.5 py-0.5 rounded-full bg-amber-100 dark:bg-amber-900/40 text-amber-800 dark:text-amber-300 text-[11px] font-bold">
                            🌐 Traduit en Français ({{ (mp.original_language || 'en').toUpperCase() }} → FR)
                        </span>
                    </div>
                    <span class="text-xs text-slate-400 font-semibold">
                        {{ $timeAgo(mp.created_at) }} · 👁️ {{ mp.views_count || 0 }}
                    </span>
                </div>

                <h3 class="text-base md:text-lg font-extrabold text-slate-900 dark:text-white leading-snug">
                    {{ mp.title_fr }}
                </h3>

                <p class="text-sm text-slate-700 dark:text-slate-200 whitespace-pre-line leading-relaxed">
                    {{ mp.summary_fr }}
                </p>

                <div v-if="mp.key_points_fr && mp.key_points_fr.length > 0" class="p-3.5 rounded-xl bg-emerald-50/70 dark:bg-slate-800 border border-emerald-200 dark:border-slate-700 space-y-1.5">
                    <p class="text-xs font-extrabold text-emerald-800 dark:text-emerald-300">🔬 Points clés cliniques :</p>
                    <ul class="list-disc list-inside text-xs md:text-sm text-slate-700 dark:text-slate-200 space-y-1">
                        <li v-for="(kp, kIdx) in mp.key_points_fr" :key="kIdx">{{ kp }}</li>
                    </ul>
                </div>

                <div class="pt-3 border-t border-slate-200 dark:border-slate-800 flex flex-wrap items-center justify-between gap-3 text-xs">
                    <div class="space-y-0.5 text-slate-500 dark:text-slate-400">
                        <p class="font-bold text-slate-700 dark:text-slate-200">
                            📚 Source : <span class="text-emerald-700 dark:text-emerald-400">{{ mp.source_name }}</span>
                            <span v-if="mp.published_at_source">({{ mp.published_at_source }})</span>
                        </p>
                        <p v-if="mp.original_title" class="text-[11px] italic truncate max-w-xl">
                            Titre original : {{ mp.original_title }}
                        </p>
                        <p v-if="mp.doctor" class="text-[11px] font-bold text-slate-600 dark:text-slate-300">
                            🩺 Publié par :
                            <router-link :to="'/users/' + mp.doctor.id" class="text-emerald-700 dark:text-emerald-400 hover:underline">
                                Dr. {{ mp.doctor.name }}
                            </router-link>
                        </p>
                    </div>

                    <div class="flex items-center gap-2">
                        <a
                            v-if="mp.source_url"
                            :href="mp.source_url"
                            target="_blank"
                            rel="noopener noreferrer"
                            class="px-3 py-1.5 rounded-xl bg-emerald-50 dark:bg-slate-800 border border-emerald-300 dark:border-slate-600 text-emerald-800 dark:text-emerald-300 font-extrabold hover:bg-emerald-100 transition">
                            🔗 Source officielle
                        </a>
                        <button
                            v-if="canDelete(mp)"
                            @click="deleteMedicalPost(mp.id)"
                            class="px-2.5 py-1.5 rounded-xl bg-red-50 text-red-600 border border-red-200 font-bold hover:bg-red-100">
                            🗑️
                        </button>
                    </div>
                </div>
            </article>
        </div>
    </div>
</template>

<script>
import { mapGetters } from 'vuex';

export default {
    name: 'MedicalPortalView',
    data() {
        return {
            loading: true,
            specialties: [],
            specialtyCounts: {},
            totalCount: 0,
            freeModels: [],
            aiConfigured: false,
            publishTargets: { pages: [], groups: [] },
            selectedSpecialty: this.$route.query.specialty || 'all',
            searchQ: '',
            posts: [],
            showStudio: false,
            fetchingAi: false,
            syncingLiveModels: false,
            liveModelMsg: '',
            autoGenerating: false,
            publishingDrafts: false,
            drafts: [],
            studio: {
                specialty: 'cardiologie',
                source: 'pubmed',
                query: '',
                source_url: '',
                raw_title: '',
                raw_text: '',
                source_name: 'PubMed / NIH',
                count: 1,
                model: 'openrouter/free',
                target_type: 'personal',
                page_id: null,
                group_id: null,
                publish_now: true,
            },
        };
    },
    computed: {
        ...mapGetters(['authUser', 'locale', 'isSuperAdmin']),
        isDoctor() {
            return !!(this.authUser && this.authUser.is_doctor);
        },
    },
    async mounted() {
        await Promise.all([this.loadMeta(), this.loadPosts()]);
        if (this.authUser && this.authUser.medical_specialty) {
            this.studio.specialty = this.authUser.medical_specialty;
        }
    },
    methods: {
        tr(fr, ar, en) {
            if (this.locale === 'ar') return ar;
            if (this.locale === 'en') return en;
            return fr;
        },
        canDelete(mp) {
            if (!this.authUser) return false;
            return this.isSuperAdmin || (mp.doctor && mp.doctor.id === this.authUser.id);
        },
        async loadMeta(refreshModels = false) {
            try {
                const { data } = await axios.get('/api/medical/meta', {
                    params: refreshModels ? { refresh_models: 1 } : {},
                });
                this.specialties = data.specialties || [];
                this.freeModels = data.free_models || [];
                this.aiConfigured = !!data.ai_configured;
                if (data.active_model) {
                    this.studio.model = data.active_model;
                }
                this.publishTargets = data.publish_targets || { pages: [], groups: [] };
                if (this.publishTargets.pages.length > 0 && !this.studio.page_id) {
                    this.studio.page_id = this.publishTargets.pages[0].id;
                }
                if (this.publishTargets.groups.length > 0 && !this.studio.group_id) {
                    this.studio.group_id = this.publishTargets.groups[0].id;
                }
            } catch (e) {}
        },
        async syncLiveMedicalModels() {
            this.syncingLiveModels = true;
            this.liveModelMsg = this.tr(
                '🔄 Recherche en direct d’un modèle OpenRouter opérationnel...',
                '🔄 جاري الجلب المباشر وفحص النماذج الشغّالة حياً...',
                '🔄 Probing live OpenRouter working models...'
            );
            try {
                const { data } = await axios.post('/api/medical/ai/live-models', {
                    probe: true,
                    reset_cooldown: true,
                    max_probes: 8,
                });
                if (data.free_models && data.free_models.length) {
                    this.freeModels = data.free_models;
                }
                if (data.working_model) {
                    this.studio.model = data.working_model;
                }
                this.liveModelMsg = data.ok
                    ? ('🟢 ' + this.tr('Modèle opérationnel activé : ', 'تم تفعيل النموذج الشغّال حياً: ', 'Active model locked: ') + (data.working_model || ''))
                    : ('⚠️ ' + (data.error || ''));
            } catch (e) {
                const errData = (e.response && e.response.data) || {};
                if (errData.free_models && errData.free_models.length) {
                    this.freeModels = errData.free_models;
                }
                this.liveModelMsg = '⚠️ ' + (errData.error || errData.message || 'OpenRouter indisponible');
            } finally {
                this.syncingLiveModels = false;
            }
        },
        async submitSearch() {
            if (this.searchQ.trim()) {
                this.selectedSpecialty = 'all';
            }
            await this.loadPosts(true);
        },
        async loadPosts(fromSearch = false) {
            this.loading = true;
            const willAutoGen = Boolean(fromSearch && this.isDoctor && this.searchQ.trim().length >= 2);
            if (willAutoGen) this.autoGenerating = true;
            try {
                const params = {};
                if (this.selectedSpecialty && this.selectedSpecialty !== 'all') {
                    params.specialty = this.selectedSpecialty;
                }
                if (this.searchQ.trim()) {
                    params.q = this.searchQ.trim();
                    if (willAutoGen) {
                        params.auto_generate = 1;
                    }
                }
                const { data } = await axios.get('/api/medical/posts', { params });
                this.posts = data.medical_posts || [];
                this.specialtyCounts = data.specialty_counts || {};
                this.totalCount = data.total_count || 0;
                if (data.auto_generated) {
                    this.$store.dispatch('showToast', this.tr(
                        'Étude médicale trouvée, traduite en Français et enregistrée automatiquement !',
                        'تم جلب وترجمة وحفظ دراسة طبية موثوقة بالفرنسية تلقائياً حول موضوع بحثك!',
                        'Verified medical study auto-translated to French & saved!'
                    ));
                }
            } catch (e) {
            } finally {
                this.loading = false;
                this.autoGenerating = false;
            }
        },
        async generateFromSearchNow() {
            const q = this.searchQ.trim();
            if (q.length < 2) return;
            this.autoGenerating = true;
            try {
                const { data } = await axios.post('/api/medical/ai/search-generate', {
                    q,
                    specialty: this.selectedSpecialty !== 'all' ? this.selectedSpecialty : undefined,
                    count: 1,
                    target_type: 'personal',
                });
                if (data.published && data.published.length > 0) {
                    this.selectedSpecialty = 'all';
                    await this.loadPosts(false);
                    this.$store.dispatch('showToast', this.tr(
                        'Nouvelle étude médicale traduite et publiée en Français !',
                        'تم توليد وترجمة ونشر دراسة طبية جديدة بالفرنسية!',
                        'New French medical study generated & published!'
                    ));
                }
            } catch (e) {
                const msg = (e.response && e.response.data && e.response.data.message) || 'Erreur IA médicale';
                this.$store.dispatch('showToast', { message: msg, type: 'error' });
            } finally {
                this.autoGenerating = false;
            }
        },
        selectSpecialty(slug) {
            this.selectedSpecialty = slug;
            this.loadPosts(false);
        },
        async fetchAndTranslate() {
            this.fetchingAi = true;
            try {
                const { data } = await axios.post('/api/medical/ai/fetch-translate', this.studio);
                if (this.studio.publish_now && data.published && data.published.length > 0) {
                    this.drafts = [];
                    this.selectedSpecialty = 'all';
                    this.searchQ = '';
                    this.$store.dispatch('showToast', this.tr(
                        `${data.published.length} publication(s) médicale(s) publiée(s) en français !`,
                        `تم جلب وترجمة ونشر ${data.published.length} منشور طبي بالفرنسية وحفظه في قاعدة البيانات!`,
                        `Published ${data.published.length} French medical post(s)!`
                    ));
                    await this.loadPosts(false);
                } else {
                    this.drafts = data.drafts || [];
                }
            } catch (e) {
                const msg = (e.response && e.response.data && e.response.data.message) || 'Erreur lors de la traduction médicale IA';
                this.$store.dispatch('showToast', { message: msg, type: 'error' });
            } finally {
                this.fetchingAi = false;
            }
        },
        async publishDrafts() {
            if (this.drafts.length === 0) return;
            this.publishingDrafts = true;
            try {
                const { data } = await axios.post('/api/medical/posts', {
                    drafts: this.drafts,
                    target_type: this.studio.target_type,
                    page_id: this.studio.page_id,
                    group_id: this.studio.group_id,
                });
                this.drafts = [];
                this.selectedSpecialty = 'all';
                this.searchQ = '';
                this.$store.dispatch('showToast', this.tr(
                    'Publications enregistrées et publiées en français !',
                    `تم حفظ ونشر ${data.published_count} منشور طبي بالفرنسية بنجاح!`,
                    'Medical publications saved & published!'
                ));
                await this.loadPosts(false);
            } catch (e) {
                const msg = (e.response && e.response.data && e.response.data.message) || 'Erreur de publication';
                this.$store.dispatch('showToast', { message: msg, type: 'error' });
            } finally {
                this.publishingDrafts = false;
            }
        },
        async deleteMedicalPost(id) {
            if (!confirm(this.tr('Supprimer cette publication médicale ?', 'هل تريد حذف هذا المنشور الطبي؟', 'Delete this medical post?'))) return;
            try {
                await axios.delete(`/api/medical/posts/${id}`);
                this.posts = this.posts.filter((p) => p.id !== id);
                await this.loadPosts();
            } catch (e) {}
        },
    },
};
</script>
