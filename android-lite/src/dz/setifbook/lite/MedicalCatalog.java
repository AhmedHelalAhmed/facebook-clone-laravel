package dz.setifbook.lite;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;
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
        if (slug == null || slug.length() == 0 || "null".equals(slug)) slug = "other";
        for (int i = 0; i < PROFESSIONS.length; i++) {
            if (PROFESSIONS[i][0].equals(slug)) {
                return Lang.t(ctx, PROFESSIONS[i][1], PROFESSIONS[i][2], PROFESSIONS[i][3]);
            }
        }
        return Lang.t(ctx, PROFESSIONS[13][1], PROFESSIONS[13][2], PROFESSIONS[13][3]);
    }

    public static String specialtyLabel(Context ctx, String slug) {
        if (slug == null || slug.length() == 0 || "null".equals(slug)) slug = "medecine_generale";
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
            .setTitle(Lang.t(ctx, "💼 اختر المهنة", "💼 Choisir votre profession", "💼 Select Profession"))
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

    /**
     * Direct 1-tap Profession (+ Medical Specialty if Doctor) updater that persists immediately to /api/profile.
     */
    public static void quickChangeProfession(final Activity act, final Runnable onUpdated) {
        pickProfession(act, new SlugCallback() {
            @Override
            public void onPicked(final String profSlug) {
                if ("doctor".equals(profSlug)) {
                    pickSpecialty(act, new SlugCallback() {
                        @Override
                        public void onPicked(String specSlug) {
                            saveProfessionToServer(act, profSlug, specSlug, onUpdated);
                        }
                    });
                } else {
                    saveProfessionToServer(act, profSlug, null, onUpdated);
                }
            }
        });
    }

    public static void quickChangeSpecialty(final Activity act, final Runnable onUpdated) {
        pickSpecialty(act, new SlugCallback() {
            @Override
            public void onPicked(String specSlug) {
                saveProfessionToServer(act, "doctor", specSlug, onUpdated);
            }
        });
    }

    private static void saveProfessionToServer(final Activity act, final String profSlug, final String specSlug, final Runnable onUpdated) {
        try {
            JSONObject payload = new JSONObject();
            payload.put("profession", profSlug);
            if (specSlug != null && specSlug.length() > 0) {
                payload.put("medical_specialty", specSlug);
            }
            ApiClient.put(act, "/api/profile", payload, new ApiClient.Callback() {
                @Override
                public void onSuccess(int code, JSONObject data) {
                    JSONObject u = data.optJSONObject("user");
                    if (u != null) {
                        ApiClient.updateCachedUser(act, u);
                    }
                    Ui.toast(act, Lang.t(act,
                        "✅ تم تحديث المهنة بنجاح!",
                        "✅ Profession mise à jour avec succès !",
                        "✅ Profession updated successfully!"));
                    if (onUpdated != null) onUpdated.run();
                }

                @Override
                public void onError(int code, String message) {
                    Ui.toast(act, message);
                }
            });
        } catch (Exception ignored) {}
    }

    // Persistent UI state inside Medical Tab
    private static String activeFilterSpec = "all";
    private static String activeSearchQ = "";
    private static boolean studioExpanded = false;
    private static JSONObject lastCountsBySpec = new JSONObject();
    private static int lastTotalCount = 0;

    public static void renderMedicalTab(final Activity act, final LinearLayout pageBody) {
        renderMedicalTabInternal(act, pageBody, false);
    }

    private static void renderMedicalTabInternal(final Activity act, final LinearLayout pageBody, final boolean fromUserSearch) {
        pageBody.removeAllViews();

        final JSONObject me = ApiClient.getCachedUser(act);
        final boolean loggedIn = ApiClient.isLoggedIn(act);
        final boolean isDoctor = loggedIn && (me.optBoolean("is_doctor", false) || "doctor".equals(me.optString("profession", "")));

        // Freshly sync /api/me in background if logged in and profession wasn't cached yet
        if (loggedIn && me.optString("profession", "").length() == 0) {
            ApiClient.get(act, "/api/me", new ApiClient.Callback() {
                @Override
                public void onSuccess(int code, JSONObject data) {
                    JSONObject u = data.optJSONObject("user");
                    if (u != null) {
                        boolean wasDoc = isDoctor;
                        ApiClient.updateCachedUser(act, u);
                        if (u.optBoolean("is_doctor", false) != wasDoc) {
                            renderMedicalTabInternal(act, pageBody, false);
                        }
                    }
                }
                @Override public void onError(int code, String message) {}
            });
        }

        // 1. Compact Medical Portal Header Card
        LinearLayout headCard = Ui.card(act);
        headCard.addView(Ui.title(act, Lang.t(act,
            "🩺 الفضاء الطبي العلمي (Portail Médical IA)",
            "🩺 Portail Médical Scientifique IA",
            "🩺 Scientific Medical AI Portal"), 15.5f));
        headCard.addView(Ui.sub(act, Lang.t(act,
            "مقالات وأبحاث طبية موثوقة مترجمة بالفرنسية ومصنفة حسب الاختصاصات · التوليد التلقائي بالبحث مفعل للأطباء",
            "Publications médicales vérifiées traduites en français par spécialité · Génération IA auto à la recherche",
            "Verified medical studies translated into French by specialty · Auto AI generation on search"), 12f));

        if (isDoctor) {
            LinearLayout docActions = new LinearLayout(act);
            docActions.setOrientation(LinearLayout.HORIZONTAL);
            LinearLayout.LayoutParams dalp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            dalp.topMargin = Ui.dp(act, 10);
            docActions.setLayoutParams(dalp);

            Button studioBtn = Ui.goldButton(act, studioExpanded
                ? Lang.t(act, "▲ إخفاء استوديو الطبيب", "▲ Masquer Studio IA", "▲ Hide Studio")
                : Lang.t(act, "🤖 استوديو النشر الطبي IA", "🤖 Publier via IA Médicale", "🤖 Medical AI Studio"));
            LinearLayout.LayoutParams sb1 = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            sb1.setMarginEnd(Ui.dp(act, 6));
            studioBtn.setLayoutParams(sb1);
            studioBtn.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    studioExpanded = !studioExpanded;
                    renderMedicalTabInternal(act, pageBody, false);
                }
            });
            docActions.addView(studioBtn);

            Button profChip = Ui.outlineButton(act, "💼 " + Lang.t(act, "المهنة/التخصص", "Métier", "Profession"));
            profChip.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    quickChangeProfession(act, new Runnable() {
                        @Override
                        public void run() {
                            renderMedicalTabInternal(act, pageBody, false);
                        }
                    });
                }
            });
            docActions.addView(profChip);
            headCard.addView(docActions);
        } else if (!loggedIn) {
            TextView guestHint = Ui.sub(act, Lang.t(act,
                "👁️ تتصفح الآن كزائر مجاناً — خدمة النشر والتوليد الطبي بالذكاء الاصطناعي مخصصة للأطباء المسجلين.",
                "👁️ Navigation libre — La génération médicale IA est réservée aux médecins inscrits.",
                "👁️ Free guest browsing — Medical AI generation is reserved for registered doctors."), 11.5f);
            LinearLayout.LayoutParams ghlp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            ghlp.topMargin = Ui.dp(act, 8);
            guestHint.setLayoutParams(ghlp);
            headCard.addView(guestHint);
        } else {
            TextView nonDocHint = Ui.sub(act, Lang.t(act,
                "🔒 خدمة النشر والتوليد الطبي بالذكاء الاصطناعي مخصصة للأطباء فقط. المهنة الحالية: " + professionLabel(act, me.optString("profession", "other")),
                "🔒 Publication médicale IA réservée aux médecins. Profession actuelle : " + professionLabel(act, me.optString("profession", "other")),
                "🔒 Medical AI publishing is for Doctors only. Current: " + professionLabel(act, me.optString("profession", "other"))), 11.5f);
            LinearLayout.LayoutParams nhlp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            nhlp.topMargin = Ui.dp(act, 8);
            nonDocHint.setLayoutParams(nhlp);
            headCard.addView(nonDocHint);

            Button changeProfBtn = Ui.outlineButton(act, "💼 " + Lang.t(act,
                "تغيير المهنة (تفعيل حساب طبيب 🩺)",
                "Changer ma profession (Activer statut Médecin 🩺)",
                "Change Profession (Activate Doctor Status 🩺)"));
            LinearLayout.LayoutParams cplp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            cplp.topMargin = Ui.dp(act, 8);
            changeProfBtn.setLayoutParams(cplp);
            changeProfBtn.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    quickChangeProfession(act, new Runnable() {
                        @Override
                        public void run() {
                            renderMedicalTabInternal(act, pageBody, false);
                        }
                    });
                }
            });
            headCard.addView(changeProfBtn);
        }
        pageBody.addView(headCard);

        // 2. Doctor-ONLY AI Studio Card
        if (isDoctor && studioExpanded) {
            pageBody.addView(buildDoctorAiStudioCard(act, me, new Runnable() {
                @Override
                public void run() {
                    studioExpanded = false;
                    activeFilterSpec = "all";
                    activeSearchQ = "";
                    renderMedicalTabInternal(act, pageBody, false);
                }
            }));
        }

        // 3. Search (with Auto-Generate on Medical Topic!) + Specialty Horizontal Chips Card
        LinearLayout filterCard = Ui.card(act);
        LinearLayout sRow = new LinearLayout(act);
        sRow.setOrientation(LinearLayout.HORIZONTAL);
        sRow.setGravity(Gravity.CENTER_VERTICAL);
        final EditText etQ = Ui.input(act, Lang.t(act,
            "ابحث عن أي موضوع طبي (توليد تلقائي للأطباء: سكري، ضغط، AVC...)",
            "Rechercher un sujet médical (génération IA auto : diabète, AVC...)",
            "Search any medical topic (auto AI generation: diabetes, stroke...)"), false, false);
        etQ.setText(activeSearchQ);
        etQ.setImeOptions(EditorInfo.IME_ACTION_SEARCH);
        LinearLayout.LayoutParams qlp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        qlp.setMarginEnd(Ui.dp(act, 6));
        etQ.setLayoutParams(qlp);
        sRow.addView(etQ);

        final Runnable triggerSearch = new Runnable() {
            @Override
            public void run() {
                activeSearchQ = etQ.getText().toString().trim();
                if (activeSearchQ.length() > 0) {
                    // Always search across ALL specialties so no article is hidden by a stale specialty chip!
                    activeFilterSpec = "all";
                }
                renderMedicalTabInternal(act, pageBody, true);
            }
        };

        etQ.setOnEditorActionListener(new TextView.OnEditorActionListener() {
            @Override
            public boolean onEditorAction(TextView v, int actionId, KeyEvent event) {
                triggerSearch.run();
                return true;
            }
        });

        Button btnSearch = Ui.primaryButton(act, "🔍");
        btnSearch.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                triggerSearch.run();
            }
        });
        sRow.addView(btnSearch);

        if (activeSearchQ.length() > 0) {
            Button btnClear = Ui.outlineButton(act, "✕");
            LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            clp.setMarginStart(Ui.dp(act, 5));
            btnClear.setLayoutParams(clp);
            btnClear.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    activeSearchQ = "";
                    renderMedicalTabInternal(act, pageBody, false);
                }
            });
            sRow.addView(btnClear);
        }
        filterCard.addView(sRow);

        // Quick 1-tap "Generate fresh French study for this searched topic" bar for Doctors
        if (isDoctor && activeSearchQ.length() >= 2) {
            final Button btnGenTopic = Ui.goldButton(act, "⚡ " + Lang.t(act,
                "توليد وترجمة دراسة جديدة بالفرنسية حول: «" + activeSearchQ + "»",
                "Générer une nouvelle étude IA en Français sur : « " + activeSearchQ + " »",
                "Generate New French AI Study on: \"" + activeSearchQ + "\""));
            LinearLayout.LayoutParams gtlp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            gtlp.topMargin = Ui.dp(act, 8);
            btnGenTopic.setLayoutParams(gtlp);
            btnGenTopic.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    runInstantTopicGeneration(act, activeSearchQ, btnGenTopic, pageBody);
                }
            });
            filterCard.addView(btnGenTopic);
        }

        final HorizontalScrollView hsv = new HorizontalScrollView(act);
        hsv.setHorizontalScrollBarEnabled(false);
        final LinearLayout chips = new LinearLayout(act);
        chips.setOrientation(LinearLayout.HORIZONTAL);
        chips.setPadding(0, Ui.dp(act, 8), 0, 0);
        populateSpecialtyChips(act, chips, pageBody);
        hsv.addView(chips);
        filterCard.addView(hsv);
        pageBody.addView(filterCard);

        // 4. Fetch & Render Medical Posts Classified by Specialty (with Auto-Generation on Search!)
        final LinearLayout listContainer = new LinearLayout(act);
        listContainer.setOrientation(LinearLayout.VERTICAL);

        final boolean autoGenNow = isDoctor && fromUserSearch && activeSearchQ.length() >= 2;
        listContainer.addView(Ui.sub(act, autoGenNow
            ? Lang.t(act,
                "🧬 جاري البحث في قاعدة البيانات والمصادر الطبية الموثوقة (PubMed / EuropePMC) وتوليد الدراسة بالفرنسية تلقائياً...",
                "🧬 Recherche intelligente & traduction IA automatique en Français depuis PubMed / EuropePMC...",
                "🧬 Searching DB & auto-generating French clinical study from PubMed / EuropePMC...")
            : Lang.t(act,
                "⏳ جاري تحميل المنشورات الطبية المصنفة...",
                "⏳ Chargement des publications médicales...",
                "⏳ Loading medical publications..."), 13f));
        pageBody.addView(listContainer);

        String path = "/api/medical/posts?specialty=" + Uri.encode(activeFilterSpec);
        if (activeSearchQ.length() > 0) {
            path += "&q=" + Uri.encode(activeSearchQ);
            if (autoGenNow) {
                path += "&auto_generate=1";
            }
        }

        ApiClient.get(act, path, new ApiClient.Callback() {
            @Override
            public void onSuccess(int code, JSONObject data) {
                listContainer.removeAllViews();

                JSONObject sc = data.optJSONObject("specialty_counts");
                if (sc != null) {
                    lastCountsBySpec = sc;
                    lastTotalCount = data.optInt("total_count", 0);
                    populateSpecialtyChips(act, chips, pageBody);
                }

                if (data.optBoolean("auto_generated", false)) {
                    Ui.toast(act, Lang.t(act,
                        "✅ تم جلب وترجمة وحفظ دراسة طبية موثوقة بالفرنسية تلقائياً!",
                        "✅ Étude médicale traduite en Français et enregistrée automatiquement !",
                        "✅ Medical study auto-translated to French & saved!"));
                }

                JSONArray arr = data.optJSONArray("medical_posts");
                if (arr == null || arr.length() == 0) {
                    LinearLayout empty = Ui.card(act);
                    empty.addView(Ui.title(act, Lang.t(act,
                        "🩺 لا توجد منشورات طبية مطابقة حالياً",
                        "🩺 Aucune publication correspondante pour le moment",
                        "🩺 No matching medical publications yet"), 14.5f));

                    String autoErr = data.optString("auto_generate_error", "");
                    if (autoErr != null && autoErr.length() > 0 && !"null".equals(autoErr)) {
                        empty.addView(Ui.sub(act, "⚠️ " + autoErr, 12f));
                    } else {
                        empty.addView(Ui.sub(act, Lang.t(act,
                            "ابحث عن أي موضوع طبي كطبيب ليتم جلب وترجمة أحدث الأبحاث الموثوقة إلى الفرنسية تلقائياً وحفظها في قاعدة البيانات.",
                            "En tant que médecin, recherchez n'importe quel sujet médical pour générer et traduire automatiquement des études vérifiées en français.",
                            "As a doctor, search any medical topic to auto-fetch & translate verified studies into French."), 12.5f));
                    }

                    if (!"all".equals(activeFilterSpec)) {
                        Button showAllBtn = Ui.outlineButton(act, Lang.t(act, "🩺 عرض كل الاختصاصات الطبية", "🩺 Afficher toutes les spécialités", "🩺 Show All Specialties"));
                        LinearLayout.LayoutParams salp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                        salp.topMargin = Ui.dp(act, 8);
                        showAllBtn.setLayoutParams(salp);
                        showAllBtn.setOnClickListener(new View.OnClickListener() {
                            @Override
                            public void onClick(View v) {
                                activeFilterSpec = "all";
                                renderMedicalTabInternal(act, pageBody, false);
                            }
                        });
                        empty.addView(showAllBtn);
                    }
                    listContainer.addView(empty);
                    return;
                }

                for (int i = 0; i < arr.length(); i++) {
                    JSONObject mp = arr.optJSONObject(i);
                    if (mp != null) {
                        listContainer.addView(buildMedicalPostCard(act, mp, new Runnable() {
                            @Override
                            public void run() {
                                renderMedicalTabInternal(act, pageBody, false);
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
                        renderMedicalTabInternal(act, pageBody, false);
                    }
                }));
            }
        });
    }

    private static void runInstantTopicGeneration(final Activity act, final String topic, final Button btn, final LinearLayout pageBody) {
        try {
            JSONObject req = new JSONObject();
            req.put("q", topic);
            if (!"all".equals(activeFilterSpec)) req.put("specialty", activeFilterSpec);
            req.put("count", 1);
            req.put("target_type", "personal");

            final CharSequence oldTxt = btn.getText();
            btn.setEnabled(false);
            btn.setText("⏳ " + Lang.t(act, "جاري الجلب من PubMed والترجمة للفرنسية...", "Importation PubMed & traduction IA en Français...", "Fetching & translating to French..."));

            ApiClient.post(act, "/api/medical/ai/search-generate", req, new ApiClient.Callback() {
                @Override
                public void onSuccess(int code, JSONObject data) {
                    btn.setEnabled(true);
                    btn.setText(oldTxt);
                    activeFilterSpec = "all";
                    Ui.toast(act, Lang.t(act,
                        "✅ تم توليد وترجمة وحفظ الدراسة الطبية بالفرنسية!",
                        "✅ Nouvelle étude traduite et publiée en Français !",
                        "✅ New French medical study published!"));
                    renderMedicalTabInternal(act, pageBody, false);
                }

                @Override
                public void onError(int code, String message) {
                    btn.setEnabled(true);
                    btn.setText(oldTxt);
                    Ui.toast(act, message);
                }
            });
        } catch (Exception ignored) {}
    }

    private static void populateSpecialtyChips(final Activity act, LinearLayout chips, final LinearLayout pageBody) {
        chips.removeAllViews();
        String allLbl = Lang.t(act, "🩺 الكل", "🩺 Toutes", "🩺 All") + (lastTotalCount > 0 ? " (" + lastTotalCount + ")" : "");
        addSpecChip(act, chips, "all", allLbl, pageBody);
        for (int i = 0; i < SPECIALTIES.length; i++) {
            String slug = SPECIALTIES[i][0];
            int c = lastCountsBySpec != null ? lastCountsBySpec.optInt(slug, 0) : 0;
            String lbl = ("ar".equals(Lang.get(act)) ? SPECIALTIES[i][2] : SPECIALTIES[i][1]) + (c > 0 ? " (" + c + ")" : "");
            addSpecChip(act, chips, slug, lbl, pageBody);
        }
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
                renderMedicalTabInternal(act, pageBody, false);
            }
        });
        parent.addView(b);
    }

    private static View buildDoctorAiStudioCard(final Activity act, JSONObject me, final Runnable onPublished) {
        final LinearLayout box = Ui.card(act);
        box.addView(Ui.title(act, Lang.t(act,
            "🩺🤖 استوديو الأطباء: جلب وترجمة من المصادر الطبية الموثوقة إلى الفرنسية",
            "🩺🤖 Studio Médecin : Importation & Traduction IA vers le Français",
            "🩺🤖 Doctor Studio: Fetch & Translate to French via AI"), 14.5f));

        final String[] selectedSpec = new String[]{
            me.optString("medical_specialty", "").length() > 0 && !"null".equals(me.optString("medical_specialty", ""))
                ? me.optString("medical_specialty")
                : "medecine_generale"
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

        final String[] selectedModel = new String[]{"openrouter/free"};
        final JSONArray[] freeModelsRef = new JSONArray[]{new JSONArray()};
        final String[] targetType = new String[]{"personal"};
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

        // 2. Source Picker + Inputs
        final LinearLayout dynamicInputs = new LinearLayout(act);
        dynamicInputs.setOrientation(LinearLayout.VERTICAL);

        final EditText etQuery = Ui.input(act, Lang.t(act,
            "موضوع البحث الطبي بأي لغة (مثال: السكري، diabète، HTA — اتركه فارغاً لجلب أحدث دراسات الاختصاص)...",
            "Sujet clinique en toute langue (ex: diabète, HTA, AVC)...",
            "Clinical topic in any language (optional)..."), false, false);
        final EditText etCount = Ui.input(act, Lang.t(act, "عدد الدراسات (1 - 3)", "Nombre d'études (1 - 3)", "Studies count (1 - 3)"), false, false);
        etCount.setText("1");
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
                    LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                    clp.topMargin = Ui.dp(act, 6);
                    etCount.setLayoutParams(clp);
                    dynamicInputs.addView(etCount);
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

        // 3. AI Model + Live Working Model Fetcher + Destination Picker
        final Button btnModel = Ui.outlineButton(act, "🤖 Modèle IA : " + selectedModel[0]);
        LinearLayout.LayoutParams mdLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        mdLp.topMargin = Ui.dp(act, 8);
        btnModel.setLayoutParams(mdLp);
        btnModel.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                final JSONArray fm = freeModelsRef[0];
                if (fm == null || fm.length() == 0) return;
                final String[] ids = new String[fm.length()];
                final String[] labels = new String[fm.length()];
                for (int i = 0; i < fm.length(); i++) {
                    JSONObject m = fm.optJSONObject(i);
                    ids[i] = m != null ? m.optString("id", "openrouter/free") : "openrouter/free";
                    labels[i] = m != null ? m.optString("label", ids[i]) : ids[i];
                }
                new AlertDialog.Builder(act)
                    .setTitle("🤖 OpenRouter Live Free Models")
                    .setItems(labels, new DialogInterface.OnClickListener() {
                        @Override
                        public void onClick(DialogInterface d, int w) {
                            selectedModel[0] = ids[w];
                            btnModel.setText("🤖 Modèle IA : " + ids[w]);
                        }
                    }).show();
            }
        });
        box.addView(btnModel);

        final Button btnLiveMedModel = Ui.outlineButton(act, Lang.t(act,
            "🔄 جلب حي وتفعيل نموذج OpenRouter شغّال تلقائياً",
            "🔄 Récupération directe d'un modèle OpenRouter actif",
            "🔄 Live Fetch & Activate Working OpenRouter Model"));
        LinearLayout.LayoutParams lmmLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lmmLp.topMargin = Ui.dp(act, 6);
        btnLiveMedModel.setLayoutParams(lmmLp);
        btnLiveMedModel.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                btnLiveMedModel.setEnabled(false);
                btnLiveMedModel.setText(Lang.t(act, "⏳ جاري فحص وجلب نموذج شغّال حياً...", "⏳ Recherche d'un modèle opérationnel...", "⏳ Probing live working models..."));
                try {
                    JSONObject req = new JSONObject();
                    req.put("probe", true);
                    req.put("reset_cooldown", true);
                    req.put("max_probes", 8);
                    ApiClient.post(act, "/api/medical/ai/live-models", req, new ApiClient.Callback() {
                        @Override
                        public void onSuccess(int code, JSONObject res) {
                            btnLiveMedModel.setEnabled(true);
                            btnLiveMedModel.setText(Lang.t(act,
                                "🔄 جلب حي وتفعيل نموذج OpenRouter شغّال تلقائياً",
                                "🔄 Récupération directe d'un modèle OpenRouter actif",
                                "🔄 Live Fetch & Activate Working OpenRouter Model"));
                            if (res.optJSONArray("free_models") != null) {
                                freeModelsRef[0] = res.optJSONArray("free_models");
                            }
                            String wm = res.optString("working_model", "");
                            if (wm.length() > 0 && !"null".equals(wm)) {
                                selectedModel[0] = wm;
                                btnModel.setText("🟢 Modèle IA actif : " + wm);
                            }
                            Ui.toast(act, "🟢 " + wm);
                        }

                        @Override
                        public void onError(int code, String message) {
                            btnLiveMedModel.setEnabled(true);
                            btnLiveMedModel.setText(Lang.t(act,
                                "🔄 جلب حي وتفعيل نموذج OpenRouter شغّال تلقائياً",
                                "🔄 Récupération directe d'un modèle OpenRouter actif",
                                "🔄 Live Fetch & Activate Working OpenRouter Model"));
                            Ui.toast(act, message);
                        }
                    });
                } catch (Exception ignored) {
                    btnLiveMedModel.setEnabled(true);
                }
            }
        });
        box.addView(btnLiveMedModel);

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
                if (meta.optJSONArray("free_models") != null) freeModelsRef[0] = meta.optJSONArray("free_models");
                String activeM = meta.optString("active_model", "");
                if (activeM.length() > 0 && !"null".equals(activeM)) {
                    selectedModel[0] = activeM;
                    btnModel.setText("🤖 Modèle IA : " + activeM);
                }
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
                    int cnt = 1;
                    try { cnt = Integer.parseInt(etCount.getText().toString().trim()); } catch (Exception ignored) {}
                    if (cnt < 1) cnt = 1;
                    if (cnt > 3) cnt = 3;

                    JSONObject body = new JSONObject();
                    body.put("specialty", selectedSpec[0]);
                    body.put("source", selectedSource[0]);
                    body.put("count", cnt);
                    body.put("model", selectedModel[0]);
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

        final EditText[] titleEds = new EditText[drafts.length()];
        final EditText[] sumEds = new EditText[drafts.length()];

        for (int i = 0; i < drafts.length(); i++) {
            JSONObject d = drafts.optJSONObject(i);
            if (d == null) continue;
            EditText etT = Ui.input(act, "Titre en français", false, false);
            etT.setText(d.optString("title_fr", ""));
            LinearLayout.LayoutParams lp1 = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp1.topMargin = Ui.dp(act, 8);
            etT.setLayoutParams(lp1);
            holder.addView(etT);
            titleEds[i] = etT;

            EditText etS = Ui.input(act, "Synthèse clinique en français", false, true);
            etS.setText(d.optString("summary_fr", ""));
            LinearLayout.LayoutParams lp2 = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp2.topMargin = Ui.dp(act, 6);
            etS.setLayoutParams(lp2);
            holder.addView(etS);
            sumEds[i] = etS;
        }

        final Button btnConfirm = Ui.goldButton(act, Lang.t(act, "✅ حفظ ونشر بالفرنسية", "✅ Confirmer & Publier en Français", "✅ Save & Publish in French"));
        LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        clp.topMargin = Ui.dp(act, 8);
        btnConfirm.setLayoutParams(clp);
        btnConfirm.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                try {
                    JSONArray arr = new JSONArray();
                    for (int i = 0; i < drafts.length(); i++) {
                        JSONObject d = drafts.optJSONObject(i);
                        if (d == null) continue;
                        if (titleEds[i] != null) d.put("title_fr", titleEds[i].getText().toString().trim());
                        if (sumEds[i] != null) d.put("summary_fr", sumEds[i].getText().toString().trim());
                        arr.put(d);
                    }
                    JSONObject req = new JSONObject();
                    req.put("drafts", arr);
                    req.put("target_type", targetType);
                    if ("page".equals(targetType) && pageId > 0) req.put("page_id", pageId);
                    if ("group".equals(targetType) && groupId > 0) req.put("group_id", groupId);

                    btnConfirm.setEnabled(false);
                    ApiClient.post(act, "/api/medical/posts", req, new ApiClient.Callback() {
                        @Override
                        public void onSuccess(int code, JSONObject data) {
                            Ui.toast(act, Lang.t(act, "✅ تم النشر والحفظ في قاعدة البيانات!", "✅ Publié avec succès !", "✅ Published successfully!"));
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
        if (Build.VERSION.SDK_INT >= 17) {
            card.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
        }

        final int mpId = mp.optInt("id");
        final int socialPostId = mp.optInt("post_id", 0);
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

        final JSONObject doc = mp.optJSONObject("doctor");
        String srcLine = "📚 Source : " + mp.optString("source_name", "PubMed / NIH");
        String origTitle = mp.optString("original_title", "");
        if (origTitle != null && origTitle.length() > 0 && !"null".equals(origTitle)) {
            srcLine += "\n📄 Titre original : " + origTitle;
        }
        if (doc != null) {
            srcLine += "\n🩺 Publié par : Dr. " + doc.optString("name", "");
        }
        TextView tvMeta = Ui.sub(act, srcLine, 11.5f);
        LinearLayout.LayoutParams mlp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        mlp.topMargin = Ui.dp(act, 8);
        tvMeta.setLayoutParams(mlp);
        if (doc != null && doc.optInt("id") > 0) {
            tvMeta.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    Intent pi = new Intent(act, EntityDetailActivity.class);
                    pi.putExtra("mode", "user");
                    pi.putExtra("id", doc.optInt("id"));
                    act.startActivity(pi);
                }
            });
        }
        card.addView(tvMeta);

        LinearLayout foot = new LinearLayout(act);
        foot.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams flp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        flp.topMargin = Ui.dp(act, 8);
        foot.setLayoutParams(flp);

        final String srcUrl = mp.optString("source_url", "");
        if (srcUrl != null && srcUrl.startsWith("http")) {
            Button btnSrc = Ui.outlineButton(act, "🔗 Source officielle");
            LinearLayout.LayoutParams b1 = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            b1.setMarginEnd(Ui.dp(act, 6));
            btnSrc.setLayoutParams(b1);
            btnSrc.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    try {
                        act.startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(srcUrl)));
                    } catch (Exception ignored) {}
                }
            });
            foot.addView(btnSrc);
        }

        if (ApiClient.isLoggedIn(act) && socialPostId > 0) {
            Button btnDiscuss = Ui.outlineButton(act, "💬 Discussion");
            LinearLayout.LayoutParams bd = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            bd.setMarginEnd(Ui.dp(act, 6));
            btnDiscuss.setLayoutParams(bd);
            btnDiscuss.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    Intent ci = new Intent(act, PostCommentsActivity.class);
                    ci.putExtra("post_id", socialPostId);
                    act.startActivity(ci);
                }
            });
            foot.addView(btnDiscuss);
        }

        JSONObject me = ApiClient.getCachedUser(act);
        boolean canDel = ApiClient.isLoggedIn(act) && (me.optBoolean("is_super_admin", false) || (doc != null && doc.optInt("id") == me.optInt("id", -1)));
        if (canDel && mpId > 0) {
            Button btnDel = Ui.dangerButton(act, "🗑️");
            btnDel.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    ApiClient.delete(act, "/api/medical/posts/" + mpId, new ApiClient.Callback() {
                        @Override
                        public void onSuccess(int code, JSONObject data) {
                            Ui.toast(act, "✅ Supprimé");
                            if (onRefresh != null) onRefresh.run();
                        }
                        @Override
                        public void onError(int code, String message) {
                            Ui.toast(act, message);
                        }
                    });
                }
            });
            foot.addView(btnDel);
        }

        if (foot.getChildCount() > 0) {
            card.addView(foot);
        }
        return card;
    }
}
