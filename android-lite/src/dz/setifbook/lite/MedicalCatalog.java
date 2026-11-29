package dz.setifbook.lite;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.net.Uri;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.TextView;

import org.json.JSONArray;
import org.json.JSONObject;

public class MedicalCatalog {
    public static final String[][] PROFESSIONS = new String[][]{
        {"doctor", "🩺 طبيب (خدمة النشر الطبي الذكي)", "🩺 Médecin (Publication Médicale IA)", "🩺 Doctor (Medical AI Service)"},
        {"dentist", "🦷 طبيب أسنان", "🦷 Chirurgien-dentiste", "🦷 Dentist"},
        {"pharmacist", "💊 صيدلي", "💊 Pharmacien", "💊 Pharmacist"},
        {"nurse", "🏥 ممرض / شبه طبي", "🏥 Infirmier / Paramédical", "🏥 Nurse / Paramedical"},
        {"professor", "🎓 أستاذ جامعي / باحث", "🎓 Professeur / Chercheur", "🎓 Professor / Researcher"},
        {"teacher", "📚 أستاذ تعليم / مربي", "📚 Enseignant", "📚 Teacher"},
        {"engineer", "⚙️ مهندس / تقني", "⚙️ Ingénieur / Technicien", "⚙️ Engineer"},
        {"lawyer", "⚖️ محامي / حقوقي", "⚖️ Avocat / Juriste", "⚖️ Lawyer / Jurist"},
        {"student", "📖 طالب جامعي / تلميذ", "📖 Étudiant", "📖 Student"},
        {"merchant", "💼 تاجر / رائد أعمال", "💼 Commerçant / Entrepreneur", "💼 Merchant / Entrepreneur"},
        {"journalist", "📰 صحفي / إعلامي", "📰 Journaliste", "📰 Journalist"},
        {"civil_servant", "🏛️ موظف إداري", "🏛️ Fonctionnaire", "🏛️ Civil Servant"},
        {"artisan", "🛠️ حرفي / مهنة حرة", "🛠️ Artisan / Libéral", "🛠️ Artisan / Freelancer"},
        {"other", "👤 مهنة أخرى / عضو", "👤 Autre profession", "👤 Other Profession"}
    };

    public static final String[][] SPECIALTIES = new String[][]{
        {"medecine_generale", "🩺 Médecine Générale & Interne", "🩺 الطب العام والداخلي"},
        {"cardiologie", "❤️ Cardiologie & Vasculaire", "❤️ أمراض القلب والشرايين"},
        {"pediatrie", "👶 Pédiatrie & Néonatologie", "👶 طب الأطفال وحديثي الولادة"},
        {"neurologie", "🧠 Neurologie & Neurosciences", "🧠 طب الأعصاب والدماغ"},
        {"endocrinologie", "🩸 Endocrinologie & Diabétologie", "🩸 الغدد الصماء والسكري"},
        {"oncologie", "🎗️ Oncologie & Hématologie", "🎗️ الأورام وأمراض الدم"},
        {"gastro_enterologie", "🔬 Gastro-entérologie", "🔬 الجهاز الهضمي والكبد"},
        {"pneumologie", "🫁 Pneumologie & Allergologie", "🫁 الأمراض الصدرية والتنفسية"},
        {"gynecologie_obstetrique", "🤰 Gynécologie & Obstétrique", "🤰 طب النساء والتوليد"},
        {"chirurgie_generale", "🏥 Chirurgie Générale", "🏥 الجراحة العامة"},
        {"orthopedie_rhumatologie", "🦴 Orthopédie & Rhumatologie", "🦴 العظام والروماتيزم"},
        {"nephrologie_urologie", "💧 Néphrologie & Urologie", "💧 الكلى والمسالك البولية"},
        {"dermatologie", "✨ Dermatologie", "✨ الأمراض الجلدية"},
        {"ophtalmologie", "👁️ Ophtalmologie", "👁️ طب وجراحة العيون"},
        {"orl", "👂 ORL", "👂 الأنف والأذن والحنجرة"},
        {"psychiatrie", "🧩 Psychiatrie & Santé Mentale", "🧩 الطب النفسي"},
        {"maladies_infectieuses", "🦠 Maladies Infectieuses", "🦠 الأمراض المعدية"},
        {"urgences_reanimation", "🚑 Urgences & Réanimation", "🚑 الاستعجالات والإنعاش"},
        {"radiologie", "🩻 Radiologie & Imagerie", "🩻 الأشعة والتصوير الطبي"},
        {"sante_publique", "🌍 Santé Publique & Prévention", "🌍 الصحة العمومية والوقاية"}
    };

    public interface SlugCallback {
        void onPicked(String slug);
    }

    public static String professionLabel(Context ctx, String slug) {
        if (slug == null || slug.length() == 0) slug = "other";
        for (int i = 0; i < PROFESSIONS.length; i++) {
            if (PROFESSIONS[i][0].equals(slug)) {
                return Lang.t(ctx, PROFESSIONS[i][1], PROFESSIONS[i][2], PROFESSIONS[i][3]);
            }
        }
        return Lang.t(ctx, PROFESSIONS[13][1], PROFESSIONS[13][2], PROFESSIONS[13][3]);
    }

    public static String specialtyLabel(Context ctx, String slug) {
        if (slug == null || slug.length() == 0) slug = "medecine_generale";
        for (int i = 0; i < SPECIALTIES.length; i++) {
            if (SPECIALTIES[i][0].equals(slug)) {
                return "ar".equals(Lang.get(ctx)) ? (SPECIALTIES[i][2] + " · " + SPECIALTIES[i][1]) : SPECIALTIES[i][1];
            }
        }
        return SPECIALTIES[0][1];
    }

    public static String specialtyFrenchTitle(String slug) {
        for (int i = 0; i < SPECIALTIES.length; i++) {
            if (SPECIALTIES[i][0].equals(slug)) return SPECIALTIES[i][1];
        }
        return SPECIALTIES[0][1];
    }

    public static void pickProfession(final Context ctx, final SlugCallback cb) {
        final String[] items = new String[PROFESSIONS.length];
        for (int i = 0; i < PROFESSIONS.length; i++) {
            items[i] = Lang.t(ctx, PROFESSIONS[i][1], PROFESSIONS[i][2], PROFESSIONS[i][3]);
        }
        new AlertDialog.Builder(ctx)
            .setTitle(Lang.t(ctx, "🩺 اختر المهنة", "🩺 Choisir la profession", "🩺 Select Profession"))
            .setItems(items, new DialogInterface.OnClickListener() {
                @Override
                public void onClick(DialogInterface dialog, int which) {
                    if (cb != null) cb.onPicked(PROFESSIONS[which][0]);
                }
            })
            .show();
    }

    public static void pickSpecialty(final Context ctx, final SlugCallback cb) {
        final String[] items = new String[SPECIALTIES.length];
        for (int i = 0; i < SPECIALTIES.length; i++) {
            items[i] = SPECIALTIES[i][1] + " — " + SPECIALTIES[i][2];
        }
        new AlertDialog.Builder(ctx)
            .setTitle(Lang.t(ctx, "🔬 اختر الاختصاص الطبي", "🔬 Spécialité médicale", "🔬 Medical Specialty"))
            .setItems(items, new DialogInterface.OnClickListener() {
                @Override
                public void onClick(DialogInterface dialog, int which) {
                    if (cb != null) cb.onPicked(SPECIALTIES[which][0]);
                }
            })
            .show();
    }

    // Persistent UI state inside Medical Tab
    private static String activeFilterSpec = "all";
    private static String activeSearchQ = "";
    private static boolean studioExpanded = false;

    public static void renderMedicalTab(final Activity act, final LinearLayout pageBody) {
        pageBody.removeAllViews();

        final JSONObject me = ApiClient.getCachedUser(act);
        final boolean loggedIn = ApiClient.isLoggedIn(act);
        final boolean isDoctor = loggedIn && me.optBoolean("is_doctor", "doctor".equals(me.optString("profession", "")));

        // 1. Compact Medical Portal Header Card
        LinearLayout headCard = Ui.card(act);
        LinearLayout topRow = new LinearLayout(act);
        topRow.setOrientation(LinearLayout.HORIZONTAL);
        topRow.setGravity(Gravity.CENTER_VERTICAL);

        LinearLayout titleCol = new LinearLayout(act);
        titleCol.setOrientation(LinearLayout.VERTICAL);
        titleCol.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        titleCol.addView(Ui.title(act, Lang.t(act,
            "🩺 الفضاء الطبي العلمي (Portail Médical)",
            "🩺 Portail Médical Scientifique IA",
            "🩺 Scientific Medical AI Portal"), 15.5f));
        titleCol.addView(Ui.sub(act, Lang.t(act,
            "مقالات وأبحاث موثقة مترجمة تلقائياً بالفرنسية ومصنفة حسب الاختصاصات · التصفح متاح للزوار والأعضاء",
            "Publications issues de sources médicales fiables traduites en français par spécialité",
            "Verified medical studies translated into French & classified by specialty"), 12f));
        topRow.addView(titleCol);
        headCard.addView(topRow);

        if (isDoctor) {
            Button studioBtn = Ui.goldButton(act, studioExpanded
                ? Lang.t(act, "▲ إخفاء أستوديو الطبيب الذكي", "▲ Masquer Studio IA", "▲ Hide Doctor AI Studio")
                : Lang.t(act, "🤖 نشر مقال طبي بالذكاء الاصطناعي (للأطباء)", "🤖 Publier via IA Médicale (Médecins)", "🤖 Publish Medical AI (Doctors)"));
            LinearLayout.LayoutParams sblp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            sblp.topMargin = Ui.dp(act, 10);
            studioBtn.setLayoutParams(sblp);
            studioBtn.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    studioExpanded = !studioExpanded;
                    renderMedicalTab(act, pageBody);
                }
            });
            headCard.addView(studioBtn);
        } else if (!loggedIn) {
            TextView guestHint = Ui.sub(act, Lang.t(act,
                "👁️ تتصفح الآن كزائر مجاناً — خدمة النشر الطبي بالذكاء الاصطناعي مخصصة للأطباء المسجلين.",
                "👁️ Navigation libre — La publication médicale IA est réservée aux médecins inscrits.",
                "👁️ Free guest browsing — Medical AI publishing is reserved for registered doctors."), 11.5f);
            LinearLayout.LayoutParams ghlp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            ghlp.topMargin = Ui.dp(act, 8);
            guestHint.setLayoutParams(ghlp);
            headCard.addView(guestHint);
        } else {
            TextView nonDocHint = Ui.sub(act, Lang.t(act,
                "🔒 خدمة النشر الطبي الذكي مخصصة للأطباء فقط (يمكنك تحديث مهنتك من تبويب حسابي إذا كنت طبيباً).",
                "🔒 Publication médicale IA réservée aux médecins (modifiable dans Mon Compte).",
                "🔒 Medical AI publishing is exclusively for Doctors (editable in Account tab)."), 11.5f);
            LinearLayout.LayoutParams nhlp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            nhlp.topMargin = Ui.dp(act, 8);
            nonDocHint.setLayoutParams(nhlp);
            headCard.addView(nonDocHint);
        }
        pageBody.addView(headCard);

        // 2. Doctor-ONLY AI Studio Card
        if (isDoctor && studioExpanded) {
            pageBody.addView(buildDoctorAiStudioCard(act, me, new Runnable() {
                @Override
                public void run() {
                    studioExpanded = false;
                    renderMedicalTab(act, pageBody);
                }
            }));
        }

        // 3. Search + Specialty Horizontal Chips Card
        LinearLayout filterCard = Ui.card(act);
        LinearLayout sRow = new LinearLayout(act);
        sRow.setOrientation(LinearLayout.HORIZONTAL);
        sRow.setGravity(Gravity.CENTER_VERTICAL);
        final EditText etQ = Ui.input(act, Lang.t(act, "ابحث بالفرنسية في المنشورات الطبية...", "Rechercher en français (ex: diabète, AVC)...", "Search French medical posts..."), false, false);
        etQ.setText(activeSearchQ);
        LinearLayout.LayoutParams qlp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        qlp.setMarginEnd(Ui.dp(act, 6));
        etQ.setLayoutParams(qlp);
        sRow.addView(etQ);

        Button btnSearch = Ui.primaryButton(act, "🔍");
        btnSearch.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                activeSearchQ = etQ.getText().toString().trim();
                renderMedicalTab(act, pageBody);
            }
        });
        sRow.addView(btnSearch);
        filterCard.addView(sRow);

        HorizontalScrollView hsv = new HorizontalScrollView(act);
        hsv.setHorizontalScrollBarEnabled(false);
        LinearLayout chips = new LinearLayout(act);
        chips.setOrientation(LinearLayout.HORIZONTAL);
        chips.setPadding(0, Ui.dp(act, 8), 0, 0);

        addSpecChip(act, chips, "all", Lang.t(act, "🩺 الكل", "🩺 Toutes", "🩺 All"), pageBody);
        for (int i = 0; i < SPECIALTIES.length; i++) {
            String slug = SPECIALTIES[i][0];
            String lbl = "ar".equals(Lang.get(act)) ? SPECIALTIES[i][2] : SPECIALTIES[i][1];
            addSpecChip(act, chips, slug, lbl, pageBody);
        }
        hsv.addView(chips);
        filterCard.addView(hsv);
        pageBody.addView(filterCard);

        // 4. Fetch & Render Medical Posts Classified by Specialty
        final LinearLayout listContainer = new LinearLayout(act);
        listContainer.setOrientation(LinearLayout.VERTICAL);
        listContainer.addView(Ui.sub(act, Lang.t(act, "⏳ جاري تحميل المنشورات الطبية المصنفة...", "⏳ Chargement des publications médicales...", "⏳ Loading medical publications..."), 13.5f));
        pageBody.addView(listContainer);

        String path = "/api/medical/posts?specialty=" + Uri.encode(activeFilterSpec);
        if (activeSearchQ.length() > 0) {
            path += "&q=" + Uri.encode(activeSearchQ);
        }

        ApiClient.get(act, path, new ApiClient.Callback() {
            @Override
            public void onSuccess(int code, JSONObject data) {
                listContainer.removeAllViews();
                JSONArray arr = data.optJSONArray("medical_posts");
                if (arr == null || arr.length() == 0) {
                    LinearLayout empty = Ui.card(act);
                    empty.addView(Ui.title(act, Lang.t(act, "🩺 لا توجد منشورات طبية في هذا الاختصاص بعد", "🩺 Aucune publication dans cette spécialité", "🩺 No medical publications yet"), 14f));
                    empty.addView(Ui.sub(act, Lang.t(act,
                        "الأطباء المسجلون يمكنهم جلب وترجمة أحدث الأبحاث الطبية الموثوقة إلى الفرنسية وحفظها في قاعدة البيانات.",
                        "Les médecins inscrits peuvent importer et traduire des études médicales fiables en français.",
                        "Registered doctors can fetch & translate verified medical studies into French."), 12.5f));
                    listContainer.addView(empty);
                    return;
                }

                for (int i = 0; i < arr.length(); i++) {
                    JSONObject mp = arr.optJSONObject(i);
                    if (mp != null) {
                        listContainer.addView(buildMedicalPostCard(act, mp, new Runnable() {
                            @Override
                            public void run() {
                                renderMedicalTab(act, pageBody);
                            }
                        }));
                    }
                }
            }

            @Override
            public void onError(int code, String message) {
                listContainer.removeAllViews();
                listContainer.addView(Ui.errorRetryCard(act, message, new Runnable() {
                    @Override
                    public void run() {
                        renderMedicalTab(act, pageBody);
                    }
                }));
            }
        });
    }

    private static void addSpecChip(final Activity act, LinearLayout parent, final String slug, String label, final LinearLayout pageBody) {
        boolean sel = slug.equals(activeFilterSpec);
        Button b = sel ? Ui.primaryButton(act, label) : Ui.outlineButton(act, label);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.setMarginEnd(Ui.dp(act, 6));
        b.setLayoutParams(lp);
        b.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                activeFilterSpec = slug;
                renderMedicalTab(act, pageBody);
            }
        });
        parent.addView(b);
    }

    private static View buildDoctorAiStudioCard(final Activity act, JSONObject me, final Runnable onPublished) {
        final LinearLayout box = Ui.card(act);
        box.addView(Ui.title(act, Lang.t(act,
            "🩺🤖 أستوديو الأطباء: جلب وترجمة من المصادر الطبية الموثوقة إلى الفرنسية",
            "🩺🤖 Studio Médecin : Importation & Traduction IA vers le Français",
            "🩺🤖 Doctor Studio: Fetch & Translate to French via AI"), 14.5f));

        final String[] selectedSpec = new String[]{
            me.optString("medical_specialty", "").length() > 0 && !"null".equals(me.optString("medical_specialty", ""))
                ? me.optString("medical_specialty")
                : "cardiologie"
        };
        final String[] selectedSource = new String[]{"pubmed"};
        final String[] sourceIds = new String[]{"pubmed", "europepmc", "who", "custom_url", "raw_text"};
        final String[] sourceLabels = new String[]{
            "🔬 PubMed / NIH (National Library of Medicine)",
            "🧬 Europe PMC (EMBL-EBI Biomedical)",
            "🌍 OMS / WHO (World Health Organization)",
            "🔗 رابط مقال من موقع طبي موثوق (Lancet, NEJM, Inserm...)",
            "📝 نص / ملخص دراسة طبية بأي لغة ← ترجمة للفرنسية"
        };

        final String[] targetType = new String[]{"personal"}; // personal, page, group, portal_only
        final int[] targetPageId = new int[]{0};
        final int[] targetGroupId = new int[]{0};
        final JSONArray[] myPagesRef = new JSONArray[]{new JSONArray()};
        final JSONArray[] myGroupsRef = new JSONArray[]{new JSONArray()};

        // 1. Specialty Picker
        final Button btnSpec = Ui.outlineButton(act, "🔬 " + specialtyLabel(act, selectedSpec[0]));
        LinearLayout.LayoutParams fullLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        fullLp.topMargin = Ui.dp(act, 8);
        btnSpec.setLayoutParams(fullLp);
        btnSpec.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                pickSpecialty(act, new SlugCallback() {
                    @Override
                    public void onPicked(String slug) {
                        selectedSpec[0] = slug;
                        btnSpec.setText("🔬 " + specialtyLabel(act, slug));
                    }
                });
            }
        });
        box.addView(btnSpec);

        // 2. Source Picker
        final LinearLayout dynamicInputs = new LinearLayout(act);
        dynamicInputs.setOrientation(LinearLayout.VERTICAL);

        final EditText etQuery = Ui.input(act, Lang.t(act,
            "موضوع البحث الطبي بأي لغة (اتركه فارغاً لجلب أحدث دراسات الاختصاص)...",
            "Sujet clinique en toute langue (optionnel)...",
            "Clinical topic in any language (optional)..."), false, false);
        final EditText etUrl = Ui.input(act, "https://pubmed.ncbi.nlm.nih.gov/...", false, false);
        final EditText etRawTitle = Ui.input(act, Lang.t(act, "العنوان الأصلي للدراسة (اختياري)", "Titre original (optionnel)", "Original title (optional)"), false, false);
        final EditText etRawText = Ui.input(act, Lang.t(act, "الصق النص أو الملخص الطبي بأي لغة ليُترجم علمياً إلى الفرنسية...", "Collez le résumé médical (toute langue → Français)...", "Paste medical abstract (any language -> French)..."), false, true);

        final Runnable refreshSourceInputs = new Runnable() {
            @Override
            public void run() {
                dynamicInputs.removeAllViews();
                LinearLayout.LayoutParams ilp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                ilp.topMargin = Ui.dp(act, 8);
                if ("custom_url".equals(selectedSource[0])) {
                    etUrl.setLayoutParams(ilp);
                    dynamicInputs.addView(etUrl);
                } else if ("raw_text".equals(selectedSource[0])) {
                    etRawTitle.setLayoutParams(ilp);
                    dynamicInputs.addView(etRawTitle);
                    LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                    tlp.topMargin = Ui.dp(act, 8);
                    etRawText.setLayoutParams(tlp);
                    dynamicInputs.addView(etRawText);
                } else {
                    etQuery.setLayoutParams(ilp);
                    dynamicInputs.addView(etQuery);
                }
            }
        };

        final Button btnSource = Ui.outlineButton(act, sourceLabels[0]);
        LinearLayout.LayoutParams sLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        sLp.topMargin = Ui.dp(act, 8);
        btnSource.setLayoutParams(sLp);
        btnSource.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                new AlertDialog.Builder(act)
                    .setTitle(Lang.t(act, "📚 اختر المصدر الطبي الموثوق", "📚 Source médicale fiable", "📚 Trusted Medical Source"))
                    .setItems(sourceLabels, new DialogInterface.OnClickListener() {
                        @Override
                        public void onClick(DialogInterface dialog, int which) {
                            selectedSource[0] = sourceIds[which];
                            btnSource.setText(sourceLabels[which]);
                            refreshSourceInputs.run();
                        }
                    })
                    .show();
            }
        });
        box.addView(btnSource);
        refreshSourceInputs.run();
        box.addView(dynamicInputs);

        // 3. Destination Picker (Personal Account + Portal / Page / Group / Portal Only)
        final Button btnTarget = Ui.outlineButton(act, Lang.t(act,
            "📍 مكان النشر: الفضاء الطبي + حسابي الشخصي",
            "📍 Destination : Portail Médical + Mon Compte",
            "📍 Target: Medical Portal + Personal Feed"));
        LinearLayout.LayoutParams tgLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        tgLp.topMargin = Ui.dp(act, 8);
        btnTarget.setLayoutParams(tgLp);

        ApiClient.get(act, "/api/medical/meta", new ApiClient.Callback() {
            @Override
            public void onSuccess(int code, JSONObject meta) {
                JSONObject pt = meta.optJSONObject("publish_targets");
                if (pt != null) {
                    if (pt.optJSONArray("pages") != null) myPagesRef[0] = pt.optJSONArray("pages");
                    if (pt.optJSONArray("groups") != null) myGroupsRef[0] = pt.optJSONArray("groups");
                }
            }
            @Override public void onError(int code, String message) {}
        });

        btnTarget.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                final String[] opts = new String[]{
                    Lang.t(act, "👤 الفضاء الطبي + حسابي الشخصي", "👤 Portail Médical + Mon Compte", "👤 Medical Portal + Personal Account"),
                    Lang.t(act, "🚩 الفضاء الطبي + صفحة أديرها", "🚩 Portail Médical + Une Page", "🚩 Medical Portal + My Page"),
                    Lang.t(act, "🏛️ الفضاء الطبي + مجموعة (جروب)", "🏛️ Portail Médical + Un Groupe", "🏛️ Medical Portal + Group"),
                    Lang.t(act, "🩺 الفضاء الطبي المصنف فقط", "🩺 Portail Médical uniquement", "🩺 Medical Portal Only")
                };
                new AlertDialog.Builder(act)
                    .setTitle(Lang.t(act, "📍 اختر وجهة النشر", "📍 Choisir la destination", "📍 Publishing Destination"))
                    .setItems(opts, new DialogInterface.OnClickListener() {
                        @Override
                        public void onClick(DialogInterface dialog, int which) {
                            if (which == 0) {
                                targetType[0] = "personal";
                                btnTarget.setText("📍 " + opts[0]);
                            } else if (which == 3) {
                                targetType[0] = "portal_only";
                                btnTarget.setText("📍 " + opts[3]);
                            } else if (which == 1) {
                                final JSONArray pgs = myPagesRef[0];
                                if (pgs == null || pgs.length() == 0) {
                                    Ui.toast(act, Lang.t(act, "لا توجد صفحات تديرها حالياً.", "Aucune page gérée.", "No managed pages found."));
                                    return;
                                }
                                String[] pNames = new String[pgs.length()];
                                for (int i = 0; i < pgs.length(); i++) pNames[i] = "🚩 " + pgs.optJSONObject(i).optString("name");
                                new AlertDialog.Builder(act).setTitle(Lang.t(act, "اختر الصفحة", "Choisir la page", "Select Page"))
                                    .setItems(pNames, new DialogInterface.OnClickListener() {
                                        @Override
                                        public void onClick(DialogInterface d2, int idx) {
                                            JSONObject pg = pgs.optJSONObject(idx);
                                            targetType[0] = "page";
                                            targetPageId[0] = pg.optInt("id");
                                            btnTarget.setText("📍 🚩 " + pg.optString("name"));
                                        }
                                    }).show();
                            } else if (which == 2) {
                                final JSONArray grps = myGroupsRef[0];
                                if (grps == null || grps.length() == 0) {
                                    Ui.toast(act, Lang.t(act, "أنت غير منضم لأي مجموعة بعد.", "Aucun groupe rejoint.", "No joined groups found."));
                                    return;
                                }
                                String[] gNames = new String[grps.length()];
                                for (int i = 0; i < grps.length(); i++) gNames[i] = "🏛️ " + grps.optJSONObject(i).optString("name");
                                new AlertDialog.Builder(act).setTitle(Lang.t(act, "اختر الجروب", "Choisir le groupe", "Select Group"))
                                    .setItems(gNames, new DialogInterface.OnClickListener() {
                                        @Override
                                        public void onClick(DialogInterface d2, int idx) {
                                            JSONObject gr = grps.optJSONObject(idx);
                                            targetType[0] = "group";
                                            targetGroupId[0] = gr.optInt("id");
                                            btnTarget.setText("📍 🏛️ " + gr.optString("name"));
                                        }
                                    }).show();
                            }
                        }
                    }).show();
            }
        });
        box.addView(btnTarget);

        final CheckBox cbAutoPub = new CheckBox(act);
        cbAutoPub.setChecked(true);
        cbAutoPub.setTextColor(Ui.textPrimary(act));
        cbAutoPub.setText(Lang.t(act,
            "⚡ نشر تلقائي فوري بالفرنسية وحفظه في قاعدة البيانات",
            "⚡ Publier automatiquement en Français en base de données",
            "⚡ Auto-publish immediately in French & save to DB"));
        box.addView(cbAutoPub);

        final LinearLayout draftsHolder = new LinearLayout(act);
        draftsHolder.setOrientation(LinearLayout.VERTICAL);

        final String runLbl = Lang.t(act,
            "🚀 جلب من المصدر الطبي والترجمة إلى الفرنسية",
            "🚀 Importer & Traduire en Français par IA",
            "🚀 Fetch & Translate into French via AI");
        final Button btnRun = Ui.primaryButton(act, runLbl);
        LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        rlp.topMargin = Ui.dp(act, 8);
        btnRun.setLayoutParams(rlp);
        btnRun.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                try {
                    JSONObject body = new JSONObject();
                    body.put("specialty", selectedSpec[0]);
                    body.put("source", selectedSource[0]);
                    body.put("count", 1);
                    body.put("publish_now", cbAutoPub.isChecked());
                    body.put("target_type", targetType[0]);
                    if ("page".equals(targetType[0]) && targetPageId[0] > 0) body.put("page_id", targetPageId[0]);
                    if ("group".equals(targetType[0]) && targetGroupId[0] > 0) body.put("group_id", targetGroupId[0]);

                    if ("custom_url".equals(selectedSource[0])) {
                        body.put("source_url", etUrl.getText().toString().trim());
                    } else if ("raw_text".equals(selectedSource[0])) {
                        body.put("raw_title", etRawTitle.getText().toString().trim());
                        body.put("raw_text", etRawText.getText().toString().trim());
                    } else {
                        body.put("query", etQuery.getText().toString().trim());
                    }

                    btnRun.setEnabled(false);
                    btnRun.setText("⏳ " + Lang.t(act, "جاري الجلب والترجمة للفرنسية...", "Traduction médicale IA en cours...", "Translating to French..."));

                    ApiClient.post(act, "/api/medical/ai/fetch-translate", body, new ApiClient.Callback() {
                        @Override
                        public void onSuccess(int code, JSONObject res) {
                            btnRun.setEnabled(true);
                            btnRun.setText(runLbl);
                            if (cbAutoPub.isChecked() && res.optInt("published_count", 0) > 0) {
                                Ui.toast(act, Lang.t(act,
                                    "✅ تم جلب وترجمة ونشر المنشور الطبي بالفرنسية بنجاح!",
                                    "✅ Publication médicale traduite et publiée en français !",
                                    "✅ Medical post translated & published in French!"));
                                if (onPublished != null) onPublished.run();
                            } else {
                                JSONArray drafts = res.optJSONArray("drafts");
                                renderFrenchDraftPreview(act, draftsHolder, drafts, targetType[0], targetPageId[0], targetGroupId[0], onPublished);
                            }
                        }

                        @Override
                        public void onError(int code, String message) {
                            btnRun.setEnabled(true);
                            btnRun.setText(runLbl);
                            Ui.toast(act, message);
                        }
                    });
                } catch (Exception ignored) {}
            }
        });
        box.addView(btnRun);
        box.addView(draftsHolder);
        return box;
    }

    private static void renderFrenchDraftPreview(final Activity act, final LinearLayout holder, final JSONArray drafts, final String targetType, final int pageId, final int groupId, final Runnable onPublished) {
        holder.removeAllViews();
        if (drafts == null || drafts.length() == 0) return;

        final JSONObject d = drafts.optJSONObject(0);
        if (d == null) return;

        final EditText etT = Ui.input(act, "Titre en français", false, false);
        etT.setText(d.optString("title_fr", ""));
        LinearLayout.LayoutParams lp1 = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp1.topMargin = Ui.dp(act, 8);
        etT.setLayoutParams(lp1);
        holder.addView(etT);

        final EditText etS = Ui.input(act, "Synthèse clinique en français", false, true);
        etS.setText(d.optString("summary_fr", ""));
        etS.setLayoutParams(lp1);
        holder.addView(etS);

        final Button btnConfirm = Ui.goldButton(act, Lang.t(act, "✅ حفظ ونشر بالفرنسية", "✅ Confirmer & Publier en Français", "✅ Save & Publish in French"));
        btnConfirm.setLayoutParams(lp1);
        btnConfirm.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                try {
                    d.put("title_fr", etT.getText().toString().trim());
                    d.put("summary_fr", etS.getText().toString().trim());
                    JSONArray arr = new JSONArray();
                    arr.put(d);
                    JSONObject req = new JSONObject();
                    req.put("drafts", arr);
                    req.put("target_type", targetType);
                    if ("page".equals(targetType) && pageId > 0) req.put("page_id", pageId);
                    if ("group".equals(targetType) && groupId > 0) req.put("group_id", groupId);

                    btnConfirm.setEnabled(false);
                    ApiClient.post(act, "/api/medical/posts", req, new ApiClient.Callback() {
                        @Override
                        public void onSuccess(int code, JSONObject data) {
                            Ui.toast(act, Lang.t(act, "تم النشر والحفظ في قاعدة البيانات!", "Publié avec succès !", "Published successfully!"));
                            if (onPublished != null) onPublished.run();
                        }
                        @Override
                        public void onError(int code, String message) {
                            btnConfirm.setEnabled(true);
                            Ui.toast(act, message);
                        }
                    });
                } catch (Exception ignored) {}
            }
        });
        holder.addView(btnConfirm);
    }

    private static View buildMedicalPostCard(final Activity act, final JSONObject mp, final Runnable onRefresh) {
        LinearLayout card = Ui.card(act);
        if (android.os.Build.VERSION.SDK_INT >= 17) {
            card.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
        }

        String specSlug = mp.optString("specialty", "medecine_generale");
        JSONObject specMeta = mp.optJSONObject("specialty_meta");
        String specTitle = specMeta != null ? (specMeta.optString("icon", "🩺") + " " + specMeta.optString("label_fr", specialtyFrenchTitle(specSlug))) : specialtyFrenchTitle(specSlug);

        TextView badge = Ui.title(act, specTitle + "  ·  " + (mp.optString("original_language", "EN").toUpperCase()) + " → FR", 12f);
        badge.setTextColor(ApiClient.isDark(act) ? 0xFF34D399 : Ui.EMERALD);
        card.addView(badge);

        TextView tvTitle = Ui.title(act, mp.optString("title_fr", ""), 15.5f);
        LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        tlp.topMargin = Ui.dp(act, 6);
        tvTitle.setLayoutParams(tlp);
        card.addView(tvTitle);

        TextView tvSum = new TextView(act);
        tvSum.setText(mp.optString("summary_fr", ""));
        tvSum.setTextColor(Ui.textPrimary(act));
        tvSum.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.8f);
        tvSum.setLineSpacing(Ui.dp(act, 3), 1f);
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        slp.topMargin = Ui.dp(act, 8);
        tvSum.setLayoutParams(slp);
        card.addView(tvSum);

        JSONArray kps = mp.optJSONArray("key_points_fr");
        if (kps != null && kps.length() > 0) {
            LinearLayout kpBox = new LinearLayout(act);
            kpBox.setOrientation(LinearLayout.VERTICAL);
            kpBox.setBackground(Ui.roundedShape(Ui.bgInput(act), Ui.border(act), Ui.dp(act, 1), Ui.dp(act, 10)));
            int kp = Ui.dp(act, 10);
            kpBox.setPadding(kp, kp, kp, kp);
            LinearLayout.LayoutParams klp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            klp.topMargin = Ui.dp(act, 8);
            kpBox.setLayoutParams(klp);
            kpBox.addView(Ui.title(act, "🔬 Points clés cliniques :", 12.5f));
            for (int i = 0; i < kps.length(); i++) {
                kpBox.addView(Ui.sub(act, "• " + kps.optString(i, ""), 12.5f));
            }
            card.addView(kpBox);
        }

        JSONObject doc = mp.optJSONObject("doctor");
        String srcLine = "📚 Source : " + mp.optString("source_name", "PubMed / NIH");
        if (doc != null) {
            srcLine += "\n🩺 Publié par : Dr. " + doc.optString("name", "");
        }
        TextView tvMeta = Ui.sub(act, srcLine, 11.5f);
        LinearLayout.LayoutParams mlp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        mlp.topMargin = Ui.dp(act, 8);
        tvMeta.setLayoutParams(mlp);
        card.addView(tvMeta);

        final String srcUrl = mp.optString("source_url", "");
        if (srcUrl != null && srcUrl.startsWith("http")) {
            Button btnSrc = Ui.outlineButton(act, "🔗 Consulter la source médicale officielle");
            LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            blp.topMargin = Ui.dp(act, 8);
            btnSrc.setLayoutParams(blp);
            btnSrc.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    try {
                        act.startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(srcUrl)));
                    } catch (Exception ignored) {}
                }
            });
            card.addView(btnSrc);
        }

        return card;
    }
}
