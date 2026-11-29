package dz.setifbook.lite;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.DialogInterface;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import org.json.JSONArray;
import org.json.JSONObject;

public class AdminActivity extends Activity {
    private int activeTab = 0; // 0: Overview, 1: AI Studio & Smart Publishing, 2: Moderation & Users
    private LinearLayout contentBox;
    private Button[] tabButtons = new Button[3];

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        JSONObject me = ApiClient.getCachedUser(this);
        if (!me.optBoolean("is_super_admin", false)) {
            Ui.toast(this, Lang.t(this,
                "⛔ لوحة الإدارة مخصصة حصرياً لصاحب أول حساب منشأ.",
                "⛔ Réservé exclusivement au premier compte fondateur.",
                "⛔ Reserved exclusively for the first created account."));
            finish();
            return;
        }
        renderShell();
    }

    private void renderShell() {
        Lang.applyDirection(this);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Ui.bgPage(this));

        Button langBtn = Ui.topActionChip(this, Lang.badgeLabel(this), false);
        langBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Lang.showPicker(AdminActivity.this, new Runnable() {
                    @Override
                    public void run() {
                        renderShell();
                    }
                });
            }
        });

        root.addView(Ui.cleanTopBar(
            this,
            "👑 " + Lang.t(this, "لوحة الإدارة العليا", "Super Administration", "Super Admin"),
            new Runnable() {
                @Override
                public void run() {
                    finish();
                }
            },
            new View[]{langBtn},
            (TextView[]) null
        ));

        // 3 Admin Tabs Row (Clean, non-clipping)
        LinearLayout tabsRow = new LinearLayout(this);
        tabsRow.setOrientation(LinearLayout.HORIZONTAL);
        int tp = Ui.dp(this, 10);
        tabsRow.setPadding(tp, Ui.dp(this, 8), tp, Ui.dp(this, 4));

        String[] labels = new String[]{
            "📊 " + Lang.t(this, "الإحصائيات", "Statistiques", "Overview"),
            "🤖 " + Lang.t(this, "النشر الذكي AI", "Studio IA", "Smart AI"),
            "⚖️ " + Lang.t(this, "الأعضاء والبلاغات", "Membres", "Moderation")
        };

        for (int i = 0; i < 3; i++) {
            final int idx = i;
            Button b = Ui.outlineButton(this, labels[i]);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            if (i < 2) lp.setMarginEnd(Ui.dp(this, 6));
            b.setLayoutParams(lp);
            b.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    selectTab(idx);
                }
            });
            tabButtons[i] = b;
            tabsRow.addView(b);
        }
        root.addView(tabsRow);

        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        contentBox = new LinearLayout(this);
        contentBox.setOrientation(LinearLayout.VERTICAL);
        int cp = Ui.dp(this, 12);
        contentBox.setPadding(cp, Ui.dp(this, 8), cp, cp);
        scroll.addView(contentBox);
        root.addView(scroll, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        setContentView(root);
        selectTab(activeTab);
    }

    private void selectTab(int idx) {
        activeTab = idx;
        for (int i = 0; i < 3; i++) {
            if (i == idx) {
                tabButtons[i].setBackground(Ui.roundedShape(Ui.EMERALD, Ui.EMERALD_DARK, Ui.dp(this, 1), Ui.dp(this, 12)));
                tabButtons[i].setTextColor(0xFFFFFFFF);
            } else {
                int fill = ApiClient.isDark(this) ? 0xFF19283B : Ui.EMERALD_SOFT;
                tabButtons[i].setBackground(Ui.roundedShape(fill, Ui.border(this), Ui.dp(this, 1), Ui.dp(this, 12)));
                tabButtons[i].setTextColor(ApiClient.isDark(this) ? 0xFF6EE7B7 : Ui.EMERALD);
            }
        }
        if (idx == 0) loadOverview();
        else if (idx == 1) loadAiStudio();
        else loadModeration();
    }

    private void loadOverview() {
        contentBox.removeAllViews();
        contentBox.addView(Ui.sub(this, Lang.t(this, "⏳ جاري جلب إحصائيات المنصة...", "⏳ Chargement...", "⏳ Loading..."), 13.5f));

        ApiClient.get(this, "/api/admin/overview", new ApiClient.Callback() {
            @Override
            public void onSuccess(int code, JSONObject data) {
                contentBox.removeAllViews();
                JSONObject m = data.optJSONObject("metrics");
                if (m == null) m = data.optJSONObject("kpis");
                if (m == null) m = new JSONObject();

                LinearLayout badgeCard = Ui.card(AdminActivity.this);
                badgeCard.addView(Ui.title(AdminActivity.this, "🔒 " + Lang.t(AdminActivity.this,
                    "إدارة حصرية لأول حساب منشأ",
                    "Administration exclusive au premier compte créé",
                    "Exclusive Admin for First Created Account"), 14.5f));
                badgeCard.addView(Ui.sub(AdminActivity.this, Lang.t(AdminActivity.this,
                    "جميع الصلاحيات الإدارية محصورة نهائياً في حسابك المؤسس فقط.",
                    "Tous les privilèges Super Admin sont exclusivement liés à votre compte fondateur.",
                    "All Super Admin privileges are strictly bound to your founder account."), 12.5f));
                contentBox.addView(badgeCard);

                LinearLayout grid = Ui.card(AdminActivity.this);
                grid.addView(Ui.title(AdminActivity.this, "📊 " + Lang.t(AdminActivity.this, "المؤشرات الحية للمنصة", "Indicateurs en direct", "Live Platform Metrics"), 15f));
                addStatLine(grid, "👥 " + Lang.t(AdminActivity.this, "إجمالي الأعضاء", "Utilisateurs totaux", "Total Users"), m.optInt("total_users", 0));
                addStatLine(grid, "🟢 " + Lang.t(AdminActivity.this, "المتصلون الآن", "En ligne maintenant", "Online Now"), m.optInt("online_now", m.optInt("online_users", 0)));
                addStatLine(grid, "📝 " + Lang.t(AdminActivity.this, "المنشورات", "Publications", "Total Posts"), m.optInt("total_posts", 0));
                addStatLine(grid, "💬 " + Lang.t(AdminActivity.this, "التعليقات", "Commentaires", "Comments"), m.optInt("total_comments", 0));
                addStatLine(grid, "🚩 " + Lang.t(AdminActivity.this, "الصفحات", "Pages", "Pages"), m.optInt("total_pages", 0));
                addStatLine(grid, "🏛️ " + Lang.t(AdminActivity.this, "المجموعات (الجروبات)", "Groupes", "Groups"), m.optInt("total_groups", 0));
                addStatLine(grid, "⚠️ " + Lang.t(AdminActivity.this, "البلاغات المفتوحة", "Signalements ouverts", "Open Reports"), m.optInt("open_reports", 0));
                contentBox.addView(grid);
            }

            @Override
            public void onError(int code, String message) {
                contentBox.removeAllViews();
                contentBox.addView(Ui.errorRetryCard(AdminActivity.this, message, new Runnable() {
                    @Override
                    public void run() {
                        loadOverview();
                    }
                }));
            }
        });
    }

    private void addStatLine(LinearLayout parent, String label, int val) {
        LinearLayout r = new LinearLayout(this);
        r.setOrientation(LinearLayout.HORIZONTAL);
        r.setGravity(Gravity.CENTER_VERTICAL);
        r.setPadding(0, Ui.dp(this, 6), 0, Ui.dp(this, 6));
        TextView tL = Ui.sub(this, label, 13.5f);
        tL.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        TextView tV = Ui.title(this, String.valueOf(val), 15.5f);
        tV.setTextColor(ApiClient.isDark(this) ? 0xFF34D399 : Ui.EMERALD);
        r.addView(tL);
        r.addView(tV);
        parent.addView(r);
    }

    private void loadAiStudio() {
        contentBox.removeAllViews();
        contentBox.addView(Ui.sub(this, Lang.t(this, "⏳ جاري تحميل إعدادات النشر التلقائي الذكي...", "⏳ Chargement Studio IA...", "⏳ Loading Smart AI Studio..."), 13.5f));

        ApiClient.get(this, "/api/admin/ai/status", new ApiClient.Callback() {
            @Override
            public void onSuccess(int code, JSONObject data) {
                renderFullAiStudio(data);
            }

            @Override
            public void onError(int code, String message) {
                contentBox.removeAllViews();
                contentBox.addView(Ui.errorRetryCard(AdminActivity.this, message, new Runnable() {
                    @Override
                    public void run() {
                        loadAiStudio();
                    }
                }));
            }
        });
    }

    private void renderFullAiStudio(JSONObject data) {
        contentBox.removeAllViews();

        final boolean hasKey = data.optBoolean("has_api_key", data.optBoolean("key_configured", false));
        final String[] currentModel = new String[]{data.optString("active_model", "openrouter/free")};
        final boolean[] modEnabled = new boolean[]{data.optBoolean("moderation_enabled", true)};
        final String[] modAction = new String[]{data.optString("moderation_action", "block")};
        final String[] modStrictness = new String[]{data.optString("strictness", "medium")};

        final JSONArray freeModels = data.optJSONArray("free_models") != null ? data.optJSONArray("free_models") : new JSONArray();
        final JSONArray pages = data.optJSONArray("pages") != null ? data.optJSONArray("pages") : new JSONArray();
        final JSONArray groups = data.optJSONArray("groups") != null ? data.optJSONArray("groups") : new JSONArray();

        // 1. AI Guard & OpenRouter Model Card
        LinearLayout guardCard = Ui.card(this);
        guardCard.addView(Ui.title(this, "🛡️ " + Lang.t(this, "إعدادات OpenRouter والحماية الذكية", "Configuration OpenRouter & Modération IA", "OpenRouter & AI Guard"), 14.5f));
        guardCard.addView(Ui.sub(this, hasKey
            ? "🟢 OPENROUTER_API_KEY: " + data.optString("masked_key", "Active")
            : "⚠️ " + Lang.t(this, "يرجى إضافة OPENROUTER_API_KEY في متغيرات البيئة على Render.", "Ajoutez OPENROUTER_API_KEY sur Render.", "Add OPENROUTER_API_KEY on Render."), 12f));

        final Button btnModel = Ui.outlineButton(this, "🤖 " + currentModel[0]);
        addTopMargin(guardCard, btnModel, 8);
        btnModel.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (freeModels.length() == 0) return;
                final String[] mIds = new String[freeModels.length()];
                final String[] mLabels = new String[freeModels.length()];
                for (int i = 0; i < freeModels.length(); i++) {
                    JSONObject m = freeModels.optJSONObject(i);
                    mIds[i] = m != null ? m.optString("id", "openrouter/free") : "openrouter/free";
                    mLabels[i] = m != null ? m.optString("label", mIds[i]) : mIds[i];
                }
                new AlertDialog.Builder(AdminActivity.this)
                    .setTitle(Lang.t(AdminActivity.this, "اختر النموذج المجاني", "Choisir le modèle gratuit", "Select Free AI Model"))
                    .setItems(mLabels, new DialogInterface.OnClickListener() {
                        @Override
                        public void onClick(DialogInterface dialog, int which) {
                            currentModel[0] = mIds[which];
                            btnModel.setText("🤖 " + currentModel[0]);
                            saveAiGuardSettings(currentModel[0], modEnabled[0], modAction[0], modStrictness[0]);
                        }
                    }).show();
            }
        });

        final CheckBox cbGuard = new CheckBox(this);
        cbGuard.setChecked(modEnabled[0]);
        cbGuard.setTextColor(Ui.textPrimary(this));
        cbGuard.setText(Lang.t(this, "تفعيل الفلترة التلقائية للكلمات البذيئة والمسيئة", "Activer le filtrage automatique IA", "Enable AI Auto-Moderation"));
        cbGuard.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                modEnabled[0] = cbGuard.isChecked();
                saveAiGuardSettings(currentModel[0], modEnabled[0], modAction[0], modStrictness[0]);
            }
        });
        guardCard.addView(cbGuard);

        LinearLayout guardActions = new LinearLayout(this);
        guardActions.setOrientation(LinearLayout.HORIZONTAL);
        Button btnPing = Ui.outlineButton(this, Lang.t(this, "⚡ فحص الاتصال", "⚡ Tester IA", "⚡ Test AI"));
        LinearLayout.LayoutParams p1 = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        p1.setMarginEnd(Ui.dp(this, 6));
        btnPing.setLayoutParams(p1);
        btnPing.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                try {
                    JSONObject b = new JSONObject();
                    b.put("mode", "ping");
                    b.put("model", currentModel[0]);
                    ApiClient.post(AdminActivity.this, "/api/admin/ai/test", b, new ApiClient.Callback() {
                        @Override
                        public void onSuccess(int code, JSONObject res) {
                            Ui.toast(AdminActivity.this, "✅ " + res.optString("reply", "Connected!"));
                        }
                        @Override
                        public void onError(int code, String message) {
                            Ui.toast(AdminActivity.this, message);
                        }
                    });
                } catch (Exception ignored) {}
            }
        });

        Button btnScan = Ui.outlineButton(this, Lang.t(this, "🔍 فحص المنشورات", "🔍 Scanner", "🔍 Scan Posts"));
        btnScan.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        btnScan.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                ApiClient.post(AdminActivity.this, "/api/admin/ai/scan-existing", new JSONObject(), new ApiClient.Callback() {
                    @Override
                    public void onSuccess(int code, JSONObject res) {
                        Ui.toast(AdminActivity.this, Lang.t(AdminActivity.this,
                            "تم فحص " + res.optInt("scanned_posts") + " منشور وحجب " + res.optInt("flagged_posts"),
                            "Scanné : " + res.optInt("scanned_posts") + " · Masqué : " + res.optInt("flagged_posts"),
                            "Scanned: " + res.optInt("scanned_posts") + " · Hidden: " + res.optInt("flagged_posts")));
                    }
                    @Override
                    public void onError(int code, String message) {
                        Ui.toast(AdminActivity.this, message);
                    }
                });
            }
        });
        guardActions.addView(btnPing);
        guardActions.addView(btnScan);
        addTopMargin(guardCard, guardActions, 6);
        contentBox.addView(guardCard);

        // =========================================================================
        // 2. COMPLETE SMART AI POST PUBLISHER (ALL FIELDS: Language, Target, Groups, Pages, Personal, Privacy, Tone, Length, Preview/Auto)
        // =========================================================================
        LinearLayout pubCard = Ui.card(this);
        pubCard.addView(Ui.title(this, "✨ " + Lang.t(this,
            "النشر التلقائي الذكي للمنشورات (جميع الحقول)",
            "Publication Automatique Intelligente (Tous les champs)",
            "Smart Auto-Publishing (All Fields)"), 15f));
        pubCard.addView(Ui.sub(this, Lang.t(this,
            "اختر اللغة، الأسلوب، الطول، ووجهة النشر (الحساب الخاص، الصفحات، أو الجروبات)",
            "Choisissez la langue, le style, la longueur et la destination (Compte personnel, Pages ou Groupes)",
            "Choose language, style, length, and target (Personal Account, Pages, or Groups)"), 12f));

        final String[] postLang = new String[]{Lang.get(this)}; // ar, fr, en, dz
        final String[] langCodes = new String[]{"ar", "fr", "en", "dz"};
        final String[] langNames = new String[]{
            "🌐 العربية الفصحى (ar)",
            "🇫🇷 الفرنسية — Français (fr)",
            "🇬🇧 الإنجليزية — English (en)",
            "🇩🇿 الدارجة الجزائرية السطايفية (dz)"
        };

        final String[] postTone = new String[]{"engaging"};
        final String[] toneCodes = new String[]{"engaging", "informative", "news", "academic", "humorous"};
        final String[] toneNames = new String[]{
            Lang.t(this, "🔥 تفاعلي وجذاب", "🔥 Engageant & interactif", "🔥 Engaging & Interactive"),
            Lang.t(this, "💡 معلوماتي وتثقيفي", "💡 Informatif & éducatif", "💡 Informative"),
            Lang.t(this, "📰 إخباري رسمي", "📰 Journalistique / Actualité", "📰 News / Formal"),
            Lang.t(this, "🎓 علمي وأكاديمي", "🎓 Scientifique & académique", "🎓 Academic / Scientific"),
            Lang.t(this, "😊 اجتماعي خفيف وودود", "😊 Convivial & chaleureux", "😊 Friendly & Light")
        };

        final String[] postLength = new String[]{"medium"};
        final String[] lenCodes = new String[]{"short", "medium", "detailed"};
        final String[] lenNames = new String[]{
            Lang.t(this, "📏 قصير ومختصر", "📏 Court & concis", "📏 Short"),
            Lang.t(this, "📐 متوسط الطول", "📐 Longueur moyenne", "📐 Medium"),
            Lang.t(this, "📖 مفصل وشامل", "📖 Détaillé & complet", "📖 Detailed")
        };

        final String[] targetType = new String[]{"personal"}; // personal, page, group
        final String[] visibility = new String[]{"public"}; // public, friends
        final int[] selectedPageId = new int[]{pages.length() > 0 ? pages.optJSONObject(0).optInt("id") : 0};
        final int[] selectedGroupId = new int[]{groups.length() > 0 ? groups.optJSONObject(0).optInt("id") : 0};

        // Field A: Language Button
        pubCard.addView(labelTv(Lang.t(this, "1. لغة المنشورات (Language)", "1. Langue des publications", "1. Post Language")));
        final Button btnLang = Ui.outlineButton(this, labelForCode(postLang[0], langCodes, langNames));
        addTopMargin(pubCard, btnLang, 4);
        btnLang.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                new AlertDialog.Builder(AdminActivity.this)
                    .setTitle(Lang.t(AdminActivity.this, "🌐 اختر لغة النشر", "🌐 Langue de génération", "🌐 Generation Language"))
                    .setItems(langNames, new DialogInterface.OnClickListener() {
                        @Override
                        public void onClick(DialogInterface d, int w) {
                            postLang[0] = langCodes[w];
                            btnLang.setText(langNames[w]);
                        }
                    }).show();
            }
        });

        // Field B: Destination (Personal Account / Page / Group) + Sub-selector (Privacy / Specific Page / Specific Group)
        pubCard.addView(labelTv(Lang.t(this, "2. مكان النشر (الحساب الخاص / الصفحات / الجروبات)", "2. Destination (Compte personnel / Pages / Groupes)", "2. Publishing Target (Personal / Pages / Groups)")));
        final Button btnTarget = Ui.outlineButton(this, "👤 " + Lang.t(this, "الحساب الخاص (الشخصي)", "Mon Compte Personnel", "My Personal Account"));
        addTopMargin(pubCard, btnTarget, 4);

        final LinearLayout subTargetWrap = new LinearLayout(this);
        subTargetWrap.setOrientation(LinearLayout.VERTICAL);
        pubCard.addView(subTargetWrap);

        final Runnable refreshSubTarget = new Runnable() {
            @Override
            public void run() {
                subTargetWrap.removeAllViews();
                if ("personal".equals(targetType[0])) {
                    final Button btnVis = Ui.outlineButton(AdminActivity.this, "public".equals(visibility[0])
                        ? Lang.t(AdminActivity.this, "🌍 خصوصية الحساب الخاص: عام للجميع", "🌍 Visibilité : Public", "🌍 Visibility: Public")
                        : Lang.t(AdminActivity.this, "👥 خصوصية الحساب الخاص: الأصدقاء فقط", "👥 Visibilité : Amis uniquement", "👥 Visibility: Friends Only"));
                    addTopMargin(subTargetWrap, btnVis, 6);
                    btnVis.setOnClickListener(new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            visibility[0] = "public".equals(visibility[0]) ? "friends" : "public";
                            run();
                        }
                    });
                } else if ("page".equals(targetType[0])) {
                    if (pages.length() == 0) {
                        subTargetWrap.addView(Ui.sub(AdminActivity.this, Lang.t(AdminActivity.this, "⚠️ لا توجد صفحات منشأة بعد.", "⚠️ Aucune page disponible.", "⚠️ No pages created yet."), 12f));
                        return;
                    }
                    String curName = pages.optJSONObject(0).optString("name");
                    for (int i = 0; i < pages.length(); i++) {
                        if (pages.optJSONObject(i).optInt("id") == selectedPageId[0]) {
                            curName = pages.optJSONObject(i).optString("name");
                        }
                    }
                    final Button btnPickPage = Ui.outlineButton(AdminActivity.this, "🚩 " + Lang.t(AdminActivity.this, "الصفحة المختارة: ", "Page : ", "Page: ") + curName);
                    addTopMargin(subTargetWrap, btnPickPage, 6);
                    btnPickPage.setOnClickListener(new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            String[] pItems = new String[pages.length()];
                            for (int i = 0; i < pages.length(); i++) pItems[i] = "🚩 " + pages.optJSONObject(i).optString("name");
                            new AlertDialog.Builder(AdminActivity.this)
                                .setTitle(Lang.t(AdminActivity.this, "اختر الصفحة للنشر فيها", "Choisir la Page", "Select Page"))
                                .setItems(pItems, new DialogInterface.OnClickListener() {
                                    @Override
                                    public void onClick(DialogInterface d, int w) {
                                        selectedPageId[0] = pages.optJSONObject(w).optInt("id");
                                        run();
                                    }
                                }).show();
                        }
                    });
                } else if ("group".equals(targetType[0])) {
                    if (groups.length() == 0) {
                        subTargetWrap.addView(Ui.sub(AdminActivity.this, Lang.t(AdminActivity.this, "⚠️ لا توجد جروبات منشأة بعد.", "⚠️ Aucun groupe disponible.", "⚠️ No groups created yet."), 12f));
                        return;
                    }
                    String curGName = groups.optJSONObject(0).optString("name");
                    for (int i = 0; i < groups.length(); i++) {
                        if (groups.optJSONObject(i).optInt("id") == selectedGroupId[0]) {
                            curGName = groups.optJSONObject(i).optString("name");
                        }
                    }
                    final Button btnPickGroup = Ui.outlineButton(AdminActivity.this, "🏛️ " + Lang.t(AdminActivity.this, "الجروب المختار: ", "Groupe : ", "Group: ") + curGName);
                    addTopMargin(subTargetWrap, btnPickGroup, 6);
                    btnPickGroup.setOnClickListener(new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            String[] gItems = new String[groups.length()];
                            for (int i = 0; i < groups.length(); i++) gItems[i] = "🏛️ " + groups.optJSONObject(i).optString("name");
                            new AlertDialog.Builder(AdminActivity.this)
                                .setTitle(Lang.t(AdminActivity.this, "اختر الجروب للنشر فيه", "Choisir le Groupe", "Select Group"))
                                .setItems(gItems, new DialogInterface.OnClickListener() {
                                    @Override
                                    public void onClick(DialogInterface d, int w) {
                                        selectedGroupId[0] = groups.optJSONObject(w).optInt("id");
                                        run();
                                    }
                                }).show();
                        }
                    });
                }
            }
        };
        refreshSubTarget.run();

        btnTarget.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                final String[] tOpts = new String[]{
                    "👤 " + Lang.t(AdminActivity.this, "النشر في الحساب الخاص (الشخصي)", "Mon Compte Personnel", "My Personal Account"),
                    "🚩 " + Lang.t(AdminActivity.this, "النشر في صفحة عامة", "Publier sur une Page", "Publish to a Page"),
                    "🏛️ " + Lang.t(AdminActivity.this, "النشر في مجموعة (جروب)", "Publier dans un Groupe", "Publish to a Group")
                };
                new AlertDialog.Builder(AdminActivity.this)
                    .setTitle(Lang.t(AdminActivity.this, "📍 اختر مكان النشر", "📍 Destination de publication", "📍 Publishing Destination"))
                    .setItems(tOpts, new DialogInterface.OnClickListener() {
                        @Override
                        public void onClick(DialogInterface d, int w) {
                            targetType[0] = w == 0 ? "personal" : (w == 1 ? "page" : "group");
                            btnTarget.setText(tOpts[w]);
                            refreshSubTarget.run();
                        }
                    }).show();
            }
        });

        // Field C: Tone + Length Row
        pubCard.addView(labelTv(Lang.t(this, "3. نبرة الكتابة وطول المنشور", "3. Ton & Longueur", "3. Tone & Length")));
        LinearLayout styleRow = new LinearLayout(this);
        styleRow.setOrientation(LinearLayout.HORIZONTAL);
        final Button btnTone = Ui.outlineButton(this, toneNames[0]);
        LinearLayout.LayoutParams st1 = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        st1.setMarginEnd(Ui.dp(this, 6));
        btnTone.setLayoutParams(st1);
        btnTone.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                new AlertDialog.Builder(AdminActivity.this)
                    .setTitle(Lang.t(AdminActivity.this, "اختر الأسلوب", "Ton", "Tone"))
                    .setItems(toneNames, new DialogInterface.OnClickListener() {
                        @Override
                        public void onClick(DialogInterface d, int w) {
                            postTone[0] = toneCodes[w];
                            btnTone.setText(toneNames[w]);
                        }
                    }).show();
            }
        });

        final Button btnLen = Ui.outlineButton(this, lenNames[1]);
        btnLen.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        btnLen.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                new AlertDialog.Builder(AdminActivity.this)
                    .setTitle(Lang.t(AdminActivity.this, "طول المنشور", "Longueur", "Length"))
                    .setItems(lenNames, new DialogInterface.OnClickListener() {
                        @Override
                        public void onClick(DialogInterface d, int w) {
                            postLength[0] = lenCodes[w];
                            btnLen.setText(lenNames[w]);
                        }
                    }).show();
            }
        });
        styleRow.addView(btnTone);
        styleRow.addView(btnLen);
        addTopMargin(pubCard, styleRow, 4);

        // Field D: Topic & Count
        pubCard.addView(labelTv(Lang.t(this, "4. موضوع المنشورات وعددها (1 - 10)", "4. Sujet & Nombre (1 - 10)", "4. Topic & Count (1 - 10)")));
        final EditText etTopic = Ui.input(this, Lang.t(this,
            "اكتب الموضوع بالتفصيل (مثال: نصائح صحية وتقنية، أخبار سطيف والجزائر...)",
            "Décrivez le sujet des publications...",
            "Describe the topic in detail..."), false, true);
        addTopMargin(pubCard, etTopic, 4);

        final EditText etCount = Ui.input(this, Lang.t(this, "عدد المنشورات (1 - 10)", "Nombre (1 - 10)", "Count (1 - 10)"), false, false);
        etCount.setText("3");
        addTopMargin(pubCard, etCount, 6);

        final CheckBox cbHashtags = new CheckBox(this);
        cbHashtags.setChecked(true);
        cbHashtags.setTextColor(Ui.textPrimary(this));
        cbHashtags.setText(Lang.t(this, "إضافة وسوم هاشتاغ (#) مناسبة تلقائياً", "Inclure des hashtags (#)", "Include hashtags (#)"));
        pubCard.addView(cbHashtags);

        final CheckBox cbAutoPublish = new CheckBox(this);
        cbAutoPublish.setChecked(true);
        cbAutoPublish.setTextColor(Ui.textPrimary(this));
        cbAutoPublish.setText(Lang.t(this, "⚡ نشر فوري تلقائي (أزل العلامة للمعاينة والتعديل قبل النشر)", "⚡ Publier immédiatement (décocher pour aperçu)", "⚡ Auto-publish immediately (uncheck to preview/edit)"));
        pubCard.addView(cbAutoPublish);

        final LinearLayout draftsBox = new LinearLayout(this);
        draftsBox.setOrientation(LinearLayout.VERTICAL);

        final String genLabel = Lang.t(this, "✨ توليد المنشورات بالذكاء الاصطناعي", "✨ Générer les publications IA", "✨ Generate AI Posts");
        final Button btnGenPosts = Ui.goldButton(this, genLabel);
        addTopMargin(pubCard, btnGenPosts, 8);
        btnGenPosts.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                String topic = etTopic.getText().toString().trim();
                if (topic.length() < 2) {
                    Ui.toast(AdminActivity.this, Lang.t(AdminActivity.this, "يرجى كتابة موضوع المنشورات أولاً.", "Veuillez saisir un sujet.", "Please enter a topic."));
                    return;
                }
                int cnt = 2;
                try { cnt = Integer.parseInt(etCount.getText().toString().trim()); } catch (Exception ignored) {}
                if (cnt < 1) cnt = 1;
                if (cnt > 10) cnt = 10;

                try {
                    JSONObject b = new JSONObject();
                    b.put("topic", topic);
                    b.put("count", cnt);
                    b.put("language", postLang[0]);
                    b.put("tone", postTone[0]);
                    b.put("length", postLength[0]);
                    b.put("include_hashtags", cbHashtags.isChecked());
                    b.put("model", currentModel[0]);
                    b.put("target_type", targetType[0]);
                    b.put("visibility", visibility[0]);
                    if ("page".equals(targetType[0]) && selectedPageId[0] > 0) b.put("page_id", selectedPageId[0]);
                    if ("group".equals(targetType[0]) && selectedGroupId[0] > 0) b.put("group_id", selectedGroupId[0]);
                    b.put("publish_now", cbAutoPublish.isChecked());

                    btnGenPosts.setEnabled(false);
                    btnGenPosts.setText("⏳ " + Lang.t(AdminActivity.this, "جاري التوليد الذكي...", "Génération en cours...", "Generating..."));

                    ApiClient.post(AdminActivity.this, "/api/admin/ai/generate-posts", b, new ApiClient.Callback() {
                        @Override
                        public void onSuccess(int code, JSONObject res) {
                            btnGenPosts.setEnabled(true);
                            btnGenPosts.setText(genLabel);
                            if (cbAutoPublish.isChecked()) {
                                int pubCnt = res.optInt("published_count", 0);
                                draftsBox.removeAllViews();
                                Ui.toast(AdminActivity.this, Lang.t(AdminActivity.this,
                                    "✅ تم توليد ونشر " + pubCnt + " منشورات بنجاح!",
                                    "✅ " + pubCnt + " publication(s) publiée(s) !",
                                    "✅ Published " + pubCnt + " post(s)!"));
                                etTopic.setText("");
                            } else {
                                renderPostDrafts(draftsBox, res.optJSONArray("drafts"), targetType[0], visibility[0], selectedPageId[0], selectedGroupId[0]);
                            }
                        }
                        @Override
                        public void onError(int code, String message) {
                            btnGenPosts.setEnabled(true);
                            btnGenPosts.setText(genLabel);
                            Ui.toast(AdminActivity.this, message);
                        }
                    });
                } catch (Exception ignored) {}
            }
        });
        pubCard.addView(draftsBox);
        contentBox.addView(pubCard);

        // =========================================================================
        // 3. SMART AI GROUP GENERATOR CARD (Language, Privacy, Count, Starter Posts)
        // =========================================================================
        LinearLayout grpCard = Ui.card(this);
        grpCard.addView(Ui.title(this, "🏛️ " + Lang.t(this,
            "إنشاء الجروبات الذكية بالذكاء الاصطناعي",
            "Générateur Intelligent de Groupes",
            "Smart AI Group Generator"), 14.5f));

        final String[] grpLang = new String[]{Lang.get(this)};
        final String[] grpPrivacy = new String[]{"public"};

        final Button btnGrpLang = Ui.outlineButton(this, labelForCode(grpLang[0], langCodes, langNames));
        addTopMargin(grpCard, btnGrpLang, 6);
        btnGrpLang.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                new AlertDialog.Builder(AdminActivity.this)
                    .setTitle(Lang.t(AdminActivity.this, "لغة الجروبات ومنشوراتها", "Langue des groupes", "Groups Language"))
                    .setItems(langNames, new DialogInterface.OnClickListener() {
                        @Override
                        public void onClick(DialogInterface d, int w) {
                            grpLang[0] = langCodes[w];
                            btnGrpLang.setText(langNames[w]);
                        }
                    }).show();
            }
        });

        final Button btnGrpPriv = Ui.outlineButton(this, Lang.t(this, "🌍 خصوصية الجروب: عام (Public)", "🌍 Groupe Public", "🌍 Public Group"));
        addTopMargin(grpCard, btnGrpPriv, 6);
        btnGrpPriv.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                grpPrivacy[0] = "public".equals(grpPrivacy[0]) ? "private" : "public";
                btnGrpPriv.setText("public".equals(grpPrivacy[0])
                    ? Lang.t(AdminActivity.this, "🌍 خصوصية الجروب: عام (Public)", "🌍 Groupe Public", "🌍 Public Group")
                    : Lang.t(AdminActivity.this, "🔒 خصوصية الجروب: خاص (Private)", "🔒 Groupe Privé", "🔒 Private Group"));
            }
        });

        final EditText etGrpTopic = Ui.input(this, Lang.t(this, "مجال الجروبات المطلوب إنشاؤها...", "Thème des groupes à créer...", "Topic for new groups..."), false, false);
        addTopMargin(grpCard, etGrpTopic, 6);

        LinearLayout grpNums = new LinearLayout(this);
        grpNums.setOrientation(LinearLayout.HORIZONTAL);
        final EditText etGrpCount = Ui.input(this, Lang.t(this, "عدد الجروبات (1-5)", "Nb groupes (1-5)", "Groups (1-5)"), false, false);
        etGrpCount.setText("2");
        LinearLayout.LayoutParams gn1 = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        gn1.setMarginEnd(Ui.dp(this, 6));
        etGrpCount.setLayoutParams(gn1);

        final EditText etPostsPerGrp = Ui.input(this, Lang.t(this, "منشورات لكل جروب (0-5)", "Posts/groupe (0-5)", "Posts/group (0-5)"), false, false);
        etPostsPerGrp.setText("2");
        etPostsPerGrp.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        grpNums.addView(etGrpCount);
        grpNums.addView(etPostsPerGrp);
        addTopMargin(grpCard, grpNums, 6);

        final String createGrpLbl = Lang.t(this, "🏛️ توليد وإنشاء الجروبات الآن", "🏛️ Générer & Créer les Groupes", "🏛️ Generate & Create Groups");
        final Button btnGenGrp = Ui.primaryButton(this, createGrpLbl);
        addTopMargin(grpCard, btnGenGrp, 8);
        btnGenGrp.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                String t = etGrpTopic.getText().toString().trim();
                if (t.length() < 2) {
                    Ui.toast(AdminActivity.this, Lang.t(AdminActivity.this, "يرجى تحديد مجال الجروبات.", "Veuillez saisir un thème.", "Please enter a group topic."));
                    return;
                }
                int gCnt = 1;
                int pCnt = 2;
                try { gCnt = Integer.parseInt(etGrpCount.getText().toString().trim()); } catch (Exception ignored) {}
                try { pCnt = Integer.parseInt(etPostsPerGrp.getText().toString().trim()); } catch (Exception ignored) {}
                if (gCnt < 1) gCnt = 1;
                if (gCnt > 5) gCnt = 5;
                if (pCnt < 0) pCnt = 0;
                if (pCnt > 5) pCnt = 5;

                try {
                    JSONObject b = new JSONObject();
                    b.put("topic", t);
                    b.put("count", gCnt);
                    b.put("posts_per_group", pCnt);
                    b.put("privacy", grpPrivacy[0]);
                    b.put("language", grpLang[0]);
                    b.put("model", currentModel[0]);
                    b.put("create_now", true);

                    btnGenGrp.setEnabled(false);
                    btnGenGrp.setText("⏳ ...");
                    ApiClient.post(AdminActivity.this, "/api/admin/ai/generate-groups", b, new ApiClient.Callback() {
                        @Override
                        public void onSuccess(int code, JSONObject res) {
                            btnGenGrp.setEnabled(true);
                            btnGenGrp.setText(createGrpLbl);
                            Ui.toast(AdminActivity.this, Lang.t(AdminActivity.this,
                                "✅ تم إنشاء " + res.optInt("created_count", 1) + " جروب مع منشوراتها!",
                                "✅ Groupes créés avec succès !",
                                "✅ Groups created!"));
                            etGrpTopic.setText("");
                            loadAiStudio();
                        }
                        @Override
                        public void onError(int code, String message) {
                            btnGenGrp.setEnabled(true);
                            btnGenGrp.setText(createGrpLbl);
                            Ui.toast(AdminActivity.this, message);
                        }
                    });
                } catch (Exception ignored) {}
            }
        });

        contentBox.addView(grpCard);
    }

    private void renderPostDrafts(final LinearLayout holder, JSONArray drafts, final String targetType, final String visibility, final int pageId, final int groupId) {
        holder.removeAllViews();
        if (drafts == null || drafts.length() == 0) return;

        final EditText[] editors = new EditText[drafts.length()];
        for (int i = 0; i < drafts.length(); i++) {
            EditText et = Ui.input(this, "", false, true);
            et.setText(drafts.optString(i, ""));
            addTopMargin(holder, et, 8);
            editors[i] = et;
        }

        final Button btnPubDrafts = Ui.primaryButton(this, Lang.t(this, "✅ اعتماد ونشر المسودات الآن", "✅ Publier les brouillons", "✅ Publish Drafts Now"));
        addTopMargin(holder, btnPubDrafts, 8);
        btnPubDrafts.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                try {
                    JSONArray bodies = new JSONArray();
                    for (int i = 0; i < editors.length; i++) {
                        String txt = editors[i].getText().toString().trim();
                        if (txt.length() > 0) bodies.put(txt);
                    }
                    JSONObject b = new JSONObject();
                    b.put("bodies", bodies);
                    b.put("target_type", targetType);
                    b.put("visibility", visibility);
                    if ("page".equals(targetType) && pageId > 0) b.put("page_id", pageId);
                    if ("group".equals(targetType) && groupId > 0) b.put("group_id", groupId);

                    btnPubDrafts.setEnabled(false);
                    ApiClient.post(AdminActivity.this, "/api/admin/ai/publish-drafts", b, new ApiClient.Callback() {
                        @Override
                        public void onSuccess(int code, JSONObject data) {
                            holder.removeAllViews();
                            Ui.toast(AdminActivity.this, Lang.t(AdminActivity.this,
                                "✅ تم نشر " + data.optInt("published_count") + " منشور بنجاح!",
                                "✅ Publié avec succès !",
                                "✅ Published!"));
                        }
                        @Override
                        public void onError(int code, String message) {
                            btnPubDrafts.setEnabled(true);
                            Ui.toast(AdminActivity.this, message);
                        }
                    });
                } catch (Exception ignored) {}
            }
        });
    }

    private void saveAiGuardSettings(String model, boolean enabled, String action, String strictness) {
        try {
            JSONObject s = new JSONObject();
            s.put("ai_openrouter_model", model);
            s.put("ai_moderation_enabled", enabled);
            s.put("ai_moderation_action", action);
            s.put("ai_strictness", strictness);
            ApiClient.put(this, "/api/admin/ai/settings", s, new ApiClient.Callback() {
                @Override public void onSuccess(int code, JSONObject data) {}
                @Override public void onError(int code, String message) {}
            });
        } catch (Exception ignored) {}
    }

    private TextView labelTv(String txt) {
        TextView tv = Ui.title(this, txt, 12.5f);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = Ui.dp(this, 10);
        tv.setLayoutParams(lp);
        return tv;
    }

    private void addTopMargin(LinearLayout parent, View child, int dpTop) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = Ui.dp(this, dpTop);
        child.setLayoutParams(lp);
        parent.addView(child);
    }

    private String labelForCode(String code, String[] codes, String[] names) {
        for (int i = 0; i < codes.length; i++) {
            if (codes[i].equals(code)) return names[i];
        }
        return names[0];
    }

    private void loadModeration() {
        contentBox.removeAllViews();
        contentBox.addView(Ui.sub(this, Lang.t(this, "⏳ جاري جلب البلاغات والأعضاء...", "⏳ Chargement...", "⏳ Loading..."), 13.5f));

        ApiClient.get(this, "/api/admin/reports", new ApiClient.Callback() {
            @Override
            public void onSuccess(int code, JSONObject repData) {
                contentBox.removeAllViews();
                JSONArray reps = repData.optJSONArray("reports");
                LinearLayout repCard = Ui.card(AdminActivity.this);
                repCard.addView(Ui.title(AdminActivity.this, "⚖️ " + Lang.t(AdminActivity.this, "البلاغات المفتوحة", "Signalements ouverts", "Open Reports") + " (" + (reps != null ? reps.length() : 0) + ")", 15f));
                if (reps == null || reps.length() == 0) {
                    repCard.addView(Ui.sub(AdminActivity.this, Lang.t(AdminActivity.this, "✅ لا توجد بلاغات معلقة.", "✅ Aucun signalement en attente.", "✅ No pending reports."), 13f));
                } else {
                    for (int i = 0; i < reps.length(); i++) {
                        final JSONObject r = reps.optJSONObject(i);
                        if (r == null) continue;
                        final int rid = r.optInt("id");

                        LinearLayout row = new LinearLayout(AdminActivity.this);
                        row.setOrientation(LinearLayout.VERTICAL);
                        row.setPadding(0, Ui.dp(AdminActivity.this, 8), 0, Ui.dp(AdminActivity.this, 8));
                        row.addView(Ui.title(AdminActivity.this, "🚩 " + r.optString("reason", "Report"), 13.5f));

                        LinearLayout act = new LinearLayout(AdminActivity.this);
                        act.setOrientation(LinearLayout.HORIZONTAL);
                        Button delTarget = Ui.dangerButton(AdminActivity.this, Lang.t(AdminActivity.this, "🗑️ حذف المحتوى", "🗑️ Supprimer", "🗑️ Delete Target"));
                        delTarget.setOnClickListener(new View.OnClickListener() {
                            @Override
                            public void onClick(View v) {
                                resolveReport(rid, "delete_target");
                            }
                        });
                        act.addView(delTarget);

                        Button dismiss = Ui.outlineButton(AdminActivity.this, Lang.t(AdminActivity.this, "تجاهل", "Ignorer", "Dismiss"));
                        LinearLayout.LayoutParams dlp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                        dlp.setMarginStart(Ui.dp(AdminActivity.this, 6));
                        dismiss.setLayoutParams(dlp);
                        dismiss.setOnClickListener(new View.OnClickListener() {
                            @Override
                            public void onClick(View v) {
                                resolveReport(rid, "dismiss");
                            }
                        });
                        act.addView(dismiss);
                        row.addView(act);
                        repCard.addView(row);
                    }
                }
                contentBox.addView(repCard);
                loadUsersList();
            }

            @Override
            public void onError(int code, String message) {
                contentBox.removeAllViews();
                contentBox.addView(Ui.errorRetryCard(AdminActivity.this, message, new Runnable() {
                    @Override
                    public void run() {
                        loadModeration();
                    }
                }));
            }
        });
    }

    private void resolveReport(int id, String action) {
        try {
            JSONObject b = new JSONObject();
            b.put("action", action);
            ApiClient.post(this, "/api/admin/reports/" + id + "/resolve", b, new ApiClient.Callback() {
                @Override
                public void onSuccess(int code, JSONObject data) {
                    loadModeration();
                }
                @Override
                public void onError(int code, String message) {
                    Ui.toast(AdminActivity.this, message);
                }
            });
        } catch (Exception ignored) {}
    }

    private void loadUsersList() {
        ApiClient.get(this, "/api/admin/users", new ApiClient.Callback() {
            @Override
            public void onSuccess(int code, JSONObject data) {
                JSONArray users = data.optJSONArray("users");
                LinearLayout uCard = Ui.card(AdminActivity.this);
                uCard.addView(Ui.title(AdminActivity.this, "👥 " + Lang.t(AdminActivity.this, "إدارة الأعضاء", "Gestion des membres", "Manage Members") + " (" + (users != null ? users.length() : 0) + ")", 15f));
                if (users != null) {
                    int myId = ApiClient.getCachedUser(AdminActivity.this).optInt("id", 0);
                    for (int i = 0; i < Math.min(users.length(), 40); i++) {
                        final JSONObject u = users.optJSONObject(i);
                        if (u == null) continue;
                        final int uid = u.optInt("id");
                        final boolean isFounder = u.optBoolean("is_super_admin", false) || uid == myId;
                        final String statusStr = u.optString("account_status", "active");
                        final boolean restricted = !"active".equals(statusStr);

                        LinearLayout row = new LinearLayout(AdminActivity.this);
                        row.setOrientation(LinearLayout.HORIZONTAL);
                        row.setGravity(Gravity.CENTER_VERTICAL);
                        row.setPadding(0, Ui.dp(AdminActivity.this, 6), 0, Ui.dp(AdminActivity.this, 6));

                        String tag = isFounder ? " 👑" : (u.optBoolean("is_doctor", false) ? " 🩺" : "");
                        TextView tv = Ui.title(AdminActivity.this, u.optString("name", "") + tag, 13.5f);
                        tv.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                        row.addView(tv);

                        if (!isFounder) {
                            Button bBtn = restricted
                                ? Ui.primaryButton(AdminActivity.this, Lang.t(AdminActivity.this, "تفعيل", "Activer", "Activate"))
                                : Ui.dangerButton(AdminActivity.this, Lang.t(AdminActivity.this, "حظر", "Bannir", "Ban"));
                            bBtn.setOnClickListener(new View.OnClickListener() {
                                @Override
                                public void onClick(View v) {
                                    try {
                                        JSONObject p = new JSONObject();
                                        p.put("status", restricted ? "active" : "banned");
                                        ApiClient.put(AdminActivity.this, "/api/admin/users/" + uid + "/status", p, new ApiClient.Callback() {
                                            @Override
                                            public void onSuccess(int code, JSONObject data) {
                                                loadModeration();
                                            }
                                            @Override
                                            public void onError(int code, String message) {
                                                Ui.toast(AdminActivity.this, message);
                                            }
                                        });
                                    } catch (Exception ignored) {}
                                }
                            });
                            row.addView(bBtn);
                        }
                        uCard.addView(row);
                    }
                }
                contentBox.addView(uCard);
            }

            @Override
            public void onError(int code, String message) {}
        });
    }
}
