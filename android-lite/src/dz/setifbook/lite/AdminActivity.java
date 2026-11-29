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
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import org.json.JSONArray;
import org.json.JSONObject;

public class AdminActivity extends Activity {
    private boolean isSuperAdmin = false;
    private boolean isModeratorOnly = false;

    // Super Admin tabs: 0:Overview, 1:AI Studio, 2:Users, 3:Content, 4:Communities, 5:Reports, 6:Settings
    private int activeTab = 0;
    private LinearLayout contentBox;
    private Button[] tabButtons;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        JSONObject me = ApiClient.getCachedUser(this);
        isSuperAdmin = me.optBoolean("is_super_admin", false);
        isModeratorOnly = !isSuperAdmin && (me.optBoolean("is_moderator", false) || "platform_moderator".equals(me.optString("global_role", "")));

        if (!isSuperAdmin && !isModeratorOnly) {
            Ui.toast(this, Lang.t(this,
                "⛔ لوحة الإدارة العليا مخصصة حصرياً لصاحب أول حساب منشأ.",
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
            isSuperAdmin
                ? ("👑 " + Lang.t(this, "الإدارة العليا الشاملة", "Super Administration", "Super Admin"))
                : ("🛡️ " + Lang.t(this, "لوحة المشرفين (Level 5)", "Modération Plateforme", "Moderator Panel")),
            new Runnable() {
                @Override
                public void run() {
                    finish();
                }
            },
            new View[]{langBtn},
            (TextView[]) null
        ));

        HorizontalScrollView hsv = new HorizontalScrollView(this);
        hsv.setHorizontalScrollBarEnabled(false);
        LinearLayout tabsRow = new LinearLayout(this);
        tabsRow.setOrientation(LinearLayout.HORIZONTAL);
        int tp = Ui.dp(this, 10);
        tabsRow.setPadding(tp, Ui.dp(this, 8), tp, Ui.dp(this, 4));

        String[] labels = isSuperAdmin
            ? new String[]{
                "📊 " + Lang.t(this, "الإحصائيات", "Aperçu", "Overview"),
                "🤖 " + Lang.t(this, "النشر الذكي AI", "Studio IA", "AI Studio"),
                "👥 " + Lang.t(this, "الأعضاء والرتب", "Membres", "Users & Roles"),
                "📝 " + Lang.t(this, "المحتوى", "Contenu", "Content"),
                "🚩🏛️ " + Lang.t(this, "الصفحات والجروبات", "Pages & Groupes", "Pages & Groups"),
                "⚖️ " + Lang.t(this, "البلاغات", "Signalements", "Reports"),
                "⚙️ " + Lang.t(this, "الإعدادات والسجل", "Paramètres", "Settings")
            }
            : new String[]{
                "📊 " + Lang.t(this, "ملخص الإشراف", "Aperçu", "Overview"),
                "⚖️ " + Lang.t(this, "معالجة البلاغات", "Signalements", "Reports"),
                "📝 " + Lang.t(this, "مراقبة المحتوى", "Contenu", "Content")
            };

        tabButtons = new Button[labels.length];
        for (int i = 0; i < labels.length; i++) {
            final int idx = i;
            Button b = Ui.outlineButton(this, labels[i]);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.setMarginEnd(Ui.dp(this, 6));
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
        hsv.addView(tabsRow);
        root.addView(hsv);

        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        contentBox = new LinearLayout(this);
        contentBox.setOrientation(LinearLayout.VERTICAL);
        int cp = Ui.dp(this, 12);
        contentBox.setPadding(cp, Ui.dp(this, 8), cp, cp);
        scroll.addView(contentBox);
        root.addView(scroll, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        setContentView(root);
        if (activeTab >= labels.length) activeTab = 0;
        selectTab(activeTab);
    }

    private void selectTab(int idx) {
        activeTab = idx;
        for (int i = 0; i < tabButtons.length; i++) {
            if (i == idx) {
                tabButtons[i].setBackground(Ui.roundedShape(Ui.EMERALD, Ui.EMERALD_DARK, Ui.dp(this, 1), Ui.dp(this, 12)));
                tabButtons[i].setTextColor(0xFFFFFFFF);
            } else {
                int fill = ApiClient.isDark(this) ? 0xFF19283B : Ui.EMERALD_SOFT;
                tabButtons[i].setBackground(Ui.roundedShape(fill, Ui.border(this), Ui.dp(this, 1), Ui.dp(this, 12)));
                tabButtons[i].setTextColor(ApiClient.isDark(this) ? 0xFF6EE7B7 : Ui.EMERALD);
            }
        }
        if (isModeratorOnly) {
            if (idx == 0) loadModeratorOverview();
            else if (idx == 1) loadModeratorReports();
            else loadModeratorContent();
            return;
        }
        if (idx == 0) loadOverview();
        else if (idx == 1) loadAiStudio();
        else if (idx == 2) loadUsersTab("");
        else if (idx == 3) loadAdminContentTab("posts");
        else if (idx == 4) loadAdminCommunitiesTab();
        else if (idx == 5) loadReportsTab();
        else loadSettingsTab();
    }

    // ==================== LEVEL 5 MODERATOR DASHBOARD ====================
    private void loadModeratorOverview() {
        contentBox.removeAllViews();
        contentBox.addView(Ui.sub(this, "⏳ ...", 13.5f));
        ApiClient.get(this, "/api/moderator/overview", new ApiClient.Callback() {
            @Override
            public void onSuccess(int code, JSONObject data) {
                contentBox.removeAllViews();
                JSONObject m = data.optJSONObject("metrics");
                if (m == null) m = new JSONObject();
                LinearLayout card = Ui.card(AdminActivity.this);
                card.addView(Ui.title(AdminActivity.this, "🛡️ " + Lang.t(AdminActivity.this, "مؤشرات الإشراف (Level 5)", "Indicateurs Modérateur", "Moderator Metrics"), 15f));
                addStatLine(card, "🆕 " + Lang.t(AdminActivity.this, "بلاغات جديدة", "Nouveaux signalements", "New Reports"), m.optInt("new_reports", 0));
                addStatLine(card, "🔍 " + Lang.t(AdminActivity.this, "قيد المراجعة", "En examen", "In Review"), m.optInt("in_review_reports", 0));
                addStatLine(card, "✅ " + Lang.t(AdminActivity.this, "عولجت اليوم", "Résolus aujourd'hui", "Resolved Today"), m.optInt("resolved_today", 0));
                addStatLine(card, "🙈 " + Lang.t(AdminActivity.this, "منشورات محجوبة", "Posts masqués", "Hidden Posts"), m.optInt("hidden_posts", 0));
                contentBox.addView(card);
            }
            @Override
            public void onError(int code, String message) {
                contentBox.removeAllViews();
                contentBox.addView(Ui.errorRetryCard(AdminActivity.this, message, new Runnable() {
                    @Override public void run() { loadModeratorOverview(); }
                }));
            }
        });
    }

    private void loadModeratorReports() {
        contentBox.removeAllViews();
        contentBox.addView(Ui.sub(this, "⏳ ...", 13.5f));
        ApiClient.get(this, "/api/moderator/reports", new ApiClient.Callback() {
            @Override
            public void onSuccess(int code, JSONObject data) {
                contentBox.removeAllViews();
                JSONArray reps = data.optJSONArray("reports");
                LinearLayout card = Ui.card(AdminActivity.this);
                card.addView(Ui.title(AdminActivity.this, "⚖️ " + Lang.t(AdminActivity.this, "البلاغات", "Signalements", "Reports"), 15f));
                if (reps == null || reps.length() == 0) {
                    card.addView(Ui.sub(AdminActivity.this, "✅ لا توجد بلاغات.", 13f));
                } else {
                    for (int i = 0; i < reps.length(); i++) {
                        final JSONObject r = reps.optJSONObject(i);
                        if (r == null) continue;
                        final int rid = r.optInt("id");
                        LinearLayout row = new LinearLayout(AdminActivity.this);
                        row.setOrientation(LinearLayout.VERTICAL);
                        row.setPadding(0, Ui.dp(AdminActivity.this, 8), 0, Ui.dp(AdminActivity.this, 8));
                        row.addView(Ui.title(AdminActivity.this, "🚩 [" + r.optString("status") + "] " + r.optString("reason") + " (" + r.optString("target_type") + " #" + r.optInt("target_id") + ")", 13f));
                        LinearLayout act = new LinearLayout(AdminActivity.this);
                        act.setOrientation(LinearLayout.HORIZONTAL);
                        Button hideBtn = Ui.dangerButton(AdminActivity.this, Lang.t(AdminActivity.this, "حجب وحل", "Masquer", "Hide & Resolve"));
                        hideBtn.setOnClickListener(new View.OnClickListener() {
                            @Override
                            public void onClick(View v) {
                                handleModeratorReport(rid, "resolved", "hide");
                            }
                        });
                        Button rejBtn = Ui.outlineButton(AdminActivity.this, Lang.t(AdminActivity.this, "رفض", "Rejeter", "Dismiss"));
                        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                        lp.setMarginStart(Ui.dp(AdminActivity.this, 6));
                        rejBtn.setLayoutParams(lp);
                        rejBtn.setOnClickListener(new View.OnClickListener() {
                            @Override
                            public void onClick(View v) {
                                handleModeratorReport(rid, "rejected", "none");
                            }
                        });
                        act.addView(hideBtn);
                        act.addView(rejBtn);
                        row.addView(act);
                        card.addView(row);
                    }
                }
                contentBox.addView(card);
            }
            @Override
            public void onError(int code, String message) {
                contentBox.removeAllViews();
                contentBox.addView(Ui.sub(AdminActivity.this, message, 13f));
            }
        });
    }

    private void handleModeratorReport(int id, String status, String contentAction) {
        try {
            JSONObject req = new JSONObject();
            req.put("status", status);
            req.put("content_action", contentAction);
            ApiClient.post(this, "/api/moderator/reports/" + id + "/action", req, new ApiClient.Callback() {
                @Override public void onSuccess(int code, JSONObject data) { loadModeratorReports(); }
                @Override public void onError(int code, String message) { Ui.toast(AdminActivity.this, message); }
            });
        } catch (Exception ignored) {}
    }

    private void loadModeratorContent() {
        contentBox.removeAllViews();
        ApiClient.get(this, "/api/moderator/content?type=posts", new ApiClient.Callback() {
            @Override
            public void onSuccess(int code, JSONObject data) {
                JSONArray items = data.optJSONArray("items");
                LinearLayout card = Ui.card(AdminActivity.this);
                card.addView(Ui.title(AdminActivity.this, "📝 " + Lang.t(AdminActivity.this, "مراقبة المنشورات", "Contenu", "Posts Moderation"), 15f));
                if (items != null) {
                    for (int i = 0; i < items.length(); i++) {
                        final JSONObject it = items.optJSONObject(i);
                        if (it == null) continue;
                        final int pid = it.optInt("id");
                        LinearLayout r = new LinearLayout(AdminActivity.this);
                        r.setOrientation(LinearLayout.HORIZONTAL);
                        r.setGravity(Gravity.CENTER_VERTICAL);
                        r.setPadding(0, Ui.dp(AdminActivity.this, 6), 0, 0);
                        TextView tv = Ui.sub(AdminActivity.this, "#" + pid + ": " + it.optString("body", ""), 12.5f);
                        tv.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                        r.addView(tv);
                        Button hide = Ui.outlineButton(AdminActivity.this, "🙈");
                        hide.setOnClickListener(new View.OnClickListener() {
                            @Override
                            public void onClick(View v) {
                                try {
                                    JSONObject req = new JSONObject();
                                    req.put("target_type", "post");
                                    req.put("target_id", pid);
                                    req.put("action", "hide");
                                    ApiClient.post(AdminActivity.this, "/api/moderator/content/action", req, new ApiClient.Callback() {
                                        @Override public void onSuccess(int c, JSONObject d) { loadModeratorContent(); }
                                        @Override public void onError(int c, String m) { Ui.toast(AdminActivity.this, m); }
                                    });
                                } catch (Exception ignored) {}
                            }
                        });
                        r.addView(hide);
                        card.addView(r);
                    }
                }
                contentBox.addView(card);
            }
            @Override public void onError(int code, String message) { contentBox.addView(Ui.sub(AdminActivity.this, message, 13f)); }
        });
    }

    // ==================== LEVEL 1 SUPER ADMIN: 0. OVERVIEW ====================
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
                    "إدارة حصرية لأول حساب منشأ (Level 1)",
                    "Administration exclusive au premier compte créé",
                    "Exclusive Admin for First Created Account"), 14.5f));
                badgeCard.addView(Ui.sub(AdminActivity.this, Lang.t(AdminActivity.this,
                    "جميع الصلاحيات الإدارية العليا محصورة نهائياً في حسابك المؤسس فقط.",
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

    // ==================== LEVEL 1 SUPER ADMIN: 1. AI STUDIO ====================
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

        final JSONArray[] freeModelsRef = new JSONArray[]{
            data.optJSONArray("free_models") != null ? data.optJSONArray("free_models") : new JSONArray()
        };
        final JSONArray pages = data.optJSONArray("pages") != null ? data.optJSONArray("pages") : new JSONArray();
        final JSONArray groups = data.optJSONArray("groups") != null ? data.optJSONArray("groups") : new JSONArray();

        LinearLayout guardCard = Ui.card(this);
        guardCard.addView(Ui.title(this, "🛡️ " + Lang.t(this, "إعدادات OpenRouter والحماية الذكية", "Configuration OpenRouter & Modération IA", "OpenRouter & AI Guard"), 14.5f));
        guardCard.addView(Ui.sub(this, hasKey
            ? "🟢 OPENROUTER_API_KEY: " + data.optString("masked_key", "Active")
            : "⚠️ " + Lang.t(this, "يرجى إضافة OPENROUTER_API_KEY في متغيرات البيئة على Render.", "Ajoutez OPENROUTER_API_KEY sur Render.", "Add OPENROUTER_API_KEY on Render."), 12f));

        final String lastWorking = data.optString("last_working_model", "");
        final int totalLiveFree = data.optInt("total_live_free", freeModelsRef[0].length());
        final TextView liveHealthTv = Ui.sub(this,
            "⚡ " + Lang.t(this,
                "تبديل حي تلقائي مفعّل · " + totalLiveFree + " نموذج مجاني متاح" + (lastWorking.length() > 0 && !"null".equals(lastWorking) ? " · الشغال: " + lastWorking : ""),
                "Basculement direct actif · " + totalLiveFree + " modèles gratuits",
                "Live auto-failover active · " + totalLiveFree + " free models"),
            12f);
        addTopMargin(guardCard, liveHealthTv, 4);

        final Button btnModel = Ui.outlineButton(this, "🤖 " + currentModel[0]);
        addTopMargin(guardCard, btnModel, 8);
        btnModel.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                final JSONArray fm = freeModelsRef[0];
                if (fm == null || fm.length() == 0) return;
                final String[] mIds = new String[fm.length()];
                final String[] mLabels = new String[fm.length()];
                for (int i = 0; i < fm.length(); i++) {
                    JSONObject m = fm.optJSONObject(i);
                    mIds[i] = m != null ? m.optString("id", "openrouter/free") : "openrouter/free";
                    mLabels[i] = m != null ? m.optString("label", mIds[i]) : mIds[i];
                }
                new AlertDialog.Builder(AdminActivity.this)
                    .setTitle(Lang.t(AdminActivity.this, "اختر النموذج المجاني (جلب حي)", "Choisir le modèle gratuit (en direct)", "Select Live Free AI Model"))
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

        final Button btnLiveSync = Ui.primaryButton(this, Lang.t(this,
            "🔄 جلب مباشر وحي + تفعيل نموذج شغّال تلقائياً",
            "🔄 Récupération directe & Activation d'un modèle actif",
            "🔄 Live Fetch & Activate Working Model"));
        addTopMargin(guardCard, btnLiveSync, 6);
        btnLiveSync.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                btnLiveSync.setEnabled(false);
                btnLiveSync.setText(Lang.t(AdminActivity.this, "⏳ جاري الجلب المباشر وفحص النماذج الشغالة...", "⏳ Recherche d'un modèle actif...", "⏳ Probing live OpenRouter models..."));
                try {
                    JSONObject req = new JSONObject();
                    req.put("probe", true);
                    req.put("reset_cooldown", true);
                    req.put("max_probes", 8);
                    ApiClient.post(AdminActivity.this, "/api/admin/ai/live-models", req, new ApiClient.Callback() {
                        @Override
                        public void onSuccess(int code, JSONObject res) {
                            btnLiveSync.setEnabled(true);
                            btnLiveSync.setText(Lang.t(AdminActivity.this,
                                "🔄 جلب مباشر وحي + تفعيل نموذج شغّال تلقائياً",
                                "🔄 Récupération directe & Activation d'un modèle actif",
                                "🔄 Live Fetch & Activate Working Model"));
                            if (res.optJSONArray("free_models") != null) {
                                freeModelsRef[0] = res.optJSONArray("free_models");
                            }
                            String wm = res.optString("working_model", "");
                            if (wm.length() > 0 && !"null".equals(wm)) {
                                currentModel[0] = wm;
                                btnModel.setText("🤖 " + wm);
                                liveHealthTv.setText("🟢 " + Lang.t(AdminActivity.this,
                                    "النموذج الشغّال المفعّل حياً: " + wm,
                                    "Modèle actif vérifié : " + wm,
                                    "Verified working model: " + wm));
                            }
                            Ui.toast(AdminActivity.this, "🟢 " + wm + ": " + res.optString("reply", "Active!"));
                        }

                        @Override
                        public void onError(int code, String message) {
                            btnLiveSync.setEnabled(true);
                            btnLiveSync.setText(Lang.t(AdminActivity.this,
                                "🔄 جلب مباشر وحي + تفعيل نموذج شغّال تلقائياً",
                                "🔄 Récupération directe & Activation d'un modèle actif",
                                "🔄 Live Fetch & Activate Working Model"));
                            Ui.toast(AdminActivity.this, message);
                        }
                    });
                } catch (Exception ignored) {
                    btnLiveSync.setEnabled(true);
                }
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
                            if (res.optJSONArray("free_models") != null) {
                                freeModelsRef[0] = res.optJSONArray("free_models");
                            }
                            String usedModel = res.optString("model", "");
                            if (usedModel.length() > 0 && !"null".equals(usedModel)) {
                                currentModel[0] = usedModel;
                                btnModel.setText("🤖 " + usedModel);
                            }
                            Ui.toast(AdminActivity.this, "✅ (" + usedModel + ") " + res.optString("reply", "Connected!"));
                        }
                        @Override public void onError(int code, String message) { Ui.toast(AdminActivity.this, message); }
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
                        Ui.toast(AdminActivity.this, "Scanned: " + res.optInt("scanned_posts") + " · Flagged: " + res.optInt("flagged_posts"));
                    }
                    @Override public void onError(int code, String message) { Ui.toast(AdminActivity.this, message); }
                });
            }
        });
        guardActions.addView(btnPing);
        guardActions.addView(btnScan);
        addTopMargin(guardCard, guardActions, 6);
        contentBox.addView(guardCard);

        // Smart AI Post Publisher
        LinearLayout pubCard = Ui.card(this);
        pubCard.addView(Ui.title(this, "✨ " + Lang.t(this, "النشر التلقائي الذكي للمنشورات", "Publication Automatique IA", "Smart AI Post Publisher"), 15f));

        final String[] postLang = new String[]{Lang.get(this)};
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
            Lang.t(this, "🔥 تفاعلي وجذاب", "🔥 Engageant", "🔥 Engaging"),
            Lang.t(this, "💡 معلوماتي وتثقيفي", "💡 Informatif", "💡 Informative"),
            Lang.t(this, "📰 إخباري رسمي", "📰 Actualité", "📰 News"),
            Lang.t(this, "🎓 علمي وأكاديمي", "🎓 Académique", "🎓 Academic"),
            Lang.t(this, "😊 اجتماعي ودود", "😊 Convivial", "😊 Friendly")
        };

        final String[] postLength = new String[]{"medium"};
        final String[] lenCodes = new String[]{"short", "medium", "detailed"};
        final String[] lenNames = new String[]{
            Lang.t(this, "📏 قصير", "📏 Court", "📏 Short"),
            Lang.t(this, "📐 متوسط", "📐 Moyen", "📐 Medium"),
            Lang.t(this, "📖 مفصل", "📖 Détaillé", "📖 Detailed")
        };

        final String[] targetType = new String[]{"personal"};
        final String[] visibility = new String[]{"public"};
        final int[] selectedPageId = new int[]{pages.length() > 0 ? pages.optJSONObject(0).optInt("id") : 0};
        final int[] selectedGroupId = new int[]{groups.length() > 0 ? groups.optJSONObject(0).optInt("id") : 0};

        final Button btnLang = Ui.outlineButton(this, labelForCode(postLang[0], langCodes, langNames));
        addTopMargin(pubCard, btnLang, 6);
        btnLang.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                new AlertDialog.Builder(AdminActivity.this).setItems(langNames, new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface d, int w) {
                        postLang[0] = langCodes[w];
                        btnLang.setText(langNames[w]);
                    }
                }).show();
            }
        });

        final Button btnTarget = Ui.outlineButton(this, "👤 " + Lang.t(this, "الحساب الشخصي", "Mon Compte", "Personal Account"));
        addTopMargin(pubCard, btnTarget, 6);
        final LinearLayout subTargetWrap = new LinearLayout(this);
        subTargetWrap.setOrientation(LinearLayout.VERTICAL);
        pubCard.addView(subTargetWrap);

        final Runnable refreshSubTarget = new Runnable() {
            @Override
            public void run() {
                subTargetWrap.removeAllViews();
                if ("personal".equals(targetType[0])) {
                    final Button btnVis = Ui.outlineButton(AdminActivity.this, "public".equals(visibility[0])
                        ? Lang.t(AdminActivity.this, "🌍 عام للجميع", "🌍 Public", "🌍 Public")
                        : Lang.t(AdminActivity.this, "👥 الأصدقاء فقط", "👥 Amis", "👥 Friends"));
                    addTopMargin(subTargetWrap, btnVis, 6);
                    btnVis.setOnClickListener(new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            visibility[0] = "public".equals(visibility[0]) ? "friends" : "public";
                            run();
                        }
                    });
                } else if ("page".equals(targetType[0]) && pages.length() > 0) {
                    String curName = pages.optJSONObject(0).optString("name");
                    for (int i = 0; i < pages.length(); i++) {
                        if (pages.optJSONObject(i).optInt("id") == selectedPageId[0]) curName = pages.optJSONObject(i).optString("name");
                    }
                    final Button btnPickPage = Ui.outlineButton(AdminActivity.this, "🚩 " + curName);
                    addTopMargin(subTargetWrap, btnPickPage, 6);
                    btnPickPage.setOnClickListener(new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            String[] pItems = new String[pages.length()];
                            for (int i = 0; i < pages.length(); i++) pItems[i] = "🚩 " + pages.optJSONObject(i).optString("name");
                            new AlertDialog.Builder(AdminActivity.this).setItems(pItems, new DialogInterface.OnClickListener() {
                                @Override public void onClick(DialogInterface d, int w) { selectedPageId[0] = pages.optJSONObject(w).optInt("id"); run(); }
                            }).show();
                        }
                    });
                } else if ("group".equals(targetType[0]) && groups.length() > 0) {
                    String curGName = groups.optJSONObject(0).optString("name");
                    for (int i = 0; i < groups.length(); i++) {
                        if (groups.optJSONObject(i).optInt("id") == selectedGroupId[0]) curGName = groups.optJSONObject(i).optString("name");
                    }
                    final Button btnPickGroup = Ui.outlineButton(AdminActivity.this, "🏛️ " + curGName);
                    addTopMargin(subTargetWrap, btnPickGroup, 6);
                    btnPickGroup.setOnClickListener(new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            String[] gItems = new String[groups.length()];
                            for (int i = 0; i < groups.length(); i++) gItems[i] = "🏛️ " + groups.optJSONObject(i).optString("name");
                            new AlertDialog.Builder(AdminActivity.this).setItems(gItems, new DialogInterface.OnClickListener() {
                                @Override public void onClick(DialogInterface d, int w) { selectedGroupId[0] = groups.optJSONObject(w).optInt("id"); run(); }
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
                    "👤 " + Lang.t(AdminActivity.this, "الحساب الشخصي", "Compte Personnel", "Personal"),
                    "🚩 " + Lang.t(AdminActivity.this, "صفحة", "Page", "Page"),
                    "🏛️ " + Lang.t(AdminActivity.this, "مجموعة (جروب)", "Groupe", "Group")
                };
                new AlertDialog.Builder(AdminActivity.this).setItems(tOpts, new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface d, int w) {
                        targetType[0] = w == 0 ? "personal" : (w == 1 ? "page" : "group");
                        btnTarget.setText(tOpts[w]);
                        refreshSubTarget.run();
                    }
                }).show();
            }
        });

        LinearLayout styleRow = new LinearLayout(this);
        styleRow.setOrientation(LinearLayout.HORIZONTAL);
        final Button btnTone = Ui.outlineButton(this, toneNames[0]);
        LinearLayout.LayoutParams st1 = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        st1.setMarginEnd(Ui.dp(this, 6));
        btnTone.setLayoutParams(st1);
        btnTone.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                new AlertDialog.Builder(AdminActivity.this).setItems(toneNames, new DialogInterface.OnClickListener() {
                    @Override public void onClick(DialogInterface d, int w) { postTone[0] = toneCodes[w]; btnTone.setText(toneNames[w]); }
                }).show();
            }
        });

        final Button btnLen = Ui.outlineButton(this, lenNames[1]);
        btnLen.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        btnLen.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                new AlertDialog.Builder(AdminActivity.this).setItems(lenNames, new DialogInterface.OnClickListener() {
                    @Override public void onClick(DialogInterface d, int w) { postLength[0] = lenCodes[w]; btnLen.setText(lenNames[w]); }
                }).show();
            }
        });
        styleRow.addView(btnTone);
        styleRow.addView(btnLen);
        addTopMargin(pubCard, styleRow, 6);

        final EditText etTopic = Ui.input(this, Lang.t(this, "اكتب الموضوع بالتفصيل...", "Sujet des publications...", "Topic in detail..."), false, true);
        addTopMargin(pubCard, etTopic, 6);

        final EditText etCount = Ui.input(this, Lang.t(this, "عدد المنشورات (1 - 10)", "Nombre (1 - 10)", "Count (1 - 10)"), false, false);
        etCount.setText("3");
        addTopMargin(pubCard, etCount, 6);

        final CheckBox cbHashtags = new CheckBox(this);
        cbHashtags.setChecked(true);
        cbHashtags.setTextColor(Ui.textPrimary(this));
        cbHashtags.setText(Lang.t(this, "إضافة هاشتاغات (#)", "Hashtags (#)", "Hashtags (#)"));
        pubCard.addView(cbHashtags);

        final CheckBox cbAutoPublish = new CheckBox(this);
        cbAutoPublish.setChecked(true);
        cbAutoPublish.setTextColor(Ui.textPrimary(this));
        cbAutoPublish.setText(Lang.t(this, "⚡ نشر فوري تلقائي", "⚡ Publier immédiatement", "⚡ Auto-publish immediately"));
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
                if (topic.length() < 2) return;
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
                    btnGenPosts.setText("⏳ ...");

                    ApiClient.post(AdminActivity.this, "/api/admin/ai/generate-posts", b, new ApiClient.Callback() {
                        @Override
                        public void onSuccess(int code, JSONObject res) {
                            btnGenPosts.setEnabled(true);
                            btnGenPosts.setText(genLabel);
                            if (cbAutoPublish.isChecked()) {
                                draftsBox.removeAllViews();
                                Ui.toast(AdminActivity.this, "✅ Published: " + res.optInt("published_count", 0));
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

        // Smart AI Group Generator
        LinearLayout grpCard = Ui.card(this);
        grpCard.addView(Ui.title(this, "🏛️ " + Lang.t(this, "إنشاء الجروبات الذكية بالذكاء الاصطناعي", "Générateur IA de Groupes", "Smart AI Group Generator"), 14.5f));
        final EditText etGrpTopic = Ui.input(this, Lang.t(this, "مجال الجروبات...", "Thème des groupes...", "Group topic..."), false, false);
        addTopMargin(grpCard, etGrpTopic, 6);
        final Button btnGenGrp = Ui.primaryButton(this, Lang.t(this, "🏛️ توليد وإنشاء الجروبات الآن", "🏛️ Créer Groupes IA", "🏛️ Create AI Groups"));
        addTopMargin(grpCard, btnGenGrp, 8);
        btnGenGrp.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                String t = etGrpTopic.getText().toString().trim();
                if (t.length() < 2) return;
                try {
                    JSONObject b = new JSONObject();
                    b.put("topic", t);
                    b.put("count", 2);
                    b.put("posts_per_group", 2);
                    b.put("privacy", "public");
                    b.put("language", postLang[0]);
                    b.put("model", currentModel[0]);
                    b.put("create_now", true);
                    btnGenGrp.setEnabled(false);
                    ApiClient.post(AdminActivity.this, "/api/admin/ai/generate-groups", b, new ApiClient.Callback() {
                        @Override
                        public void onSuccess(int code, JSONObject res) {
                            btnGenGrp.setEnabled(true);
                            Ui.toast(AdminActivity.this, "✅ Created " + res.optInt("created_count", 1) + " groups!");
                            loadAiStudio();
                        }
                        @Override
                        public void onError(int code, String message) {
                            btnGenGrp.setEnabled(true);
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

        final Button btnPubDrafts = Ui.primaryButton(this, Lang.t(this, "✅ اعتماد ونشر المسودات الآن", "✅ Publier", "✅ Publish Drafts"));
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
                            Ui.toast(AdminActivity.this, "✅ Published!");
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
            ApiClient.put(this, "/api/admin/ai/settings", s, null);
        } catch (Exception ignored) {}
    }

    // ==================== LEVEL 1 SUPER ADMIN: 2. USERS & ROLES ====================
    private void loadUsersTab(final String searchQ) {
        contentBox.removeAllViews();
        LinearLayout sCard = Ui.card(this);
        LinearLayout sRow = new LinearLayout(this);
        sRow.setOrientation(LinearLayout.HORIZONTAL);
        final EditText etQ = Ui.input(this, Lang.t(this, "ابحث عن عضو بالاسم أو البريد...", "Rechercher un membre...", "Search user..."), false, false);
        etQ.setText(searchQ);
        LinearLayout.LayoutParams qlp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        qlp.setMarginEnd(Ui.dp(this, 6));
        etQ.setLayoutParams(qlp);
        sRow.addView(etQ);
        Button btnS = Ui.primaryButton(this, "🔍");
        btnS.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { loadUsersTab(etQ.getText().toString().trim()); }
        });
        sRow.addView(btnS);
        sCard.addView(sRow);
        contentBox.addView(sCard);

        String path = "/api/admin/users" + (searchQ.length() > 0 ? ("?q=" + android.net.Uri.encode(searchQ)) : "");
        ApiClient.get(this, path, new ApiClient.Callback() {
            @Override
            public void onSuccess(int code, JSONObject data) {
                JSONArray users = data.optJSONArray("users");
                LinearLayout uCard = Ui.card(AdminActivity.this);
                uCard.addView(Ui.title(AdminActivity.this, "👥 " + Lang.t(AdminActivity.this, "إدارة الأعضاء والرتب", "Membres & Rôles", "Users & Roles") + " (" + (users != null ? users.length() : 0) + ")", 15f));
                if (users != null) {
                    int myId = ApiClient.getCachedUser(AdminActivity.this).optInt("id", 0);
                    for (int i = 0; i < users.length(); i++) {
                        final JSONObject u = users.optJSONObject(i);
                        if (u == null) continue;
                        final int uid = u.optInt("id");
                        final boolean isFounder = u.optBoolean("is_super_admin", false) || uid == myId;
                        final String statusStr = u.optString("account_status", "active");
                        final String uname = u.optString("name", "");

                        LinearLayout row = new LinearLayout(AdminActivity.this);
                        row.setOrientation(LinearLayout.HORIZONTAL);
                        row.setGravity(Gravity.CENTER_VERTICAL);
                        row.setPadding(0, Ui.dp(AdminActivity.this, 6), 0, Ui.dp(AdminActivity.this, 6));

                        String tag = isFounder ? " 👑" : (u.optBoolean("is_doctor", false) ? " 🩺" : "");
                        if (!"active".equals(statusStr)) tag += " [" + statusStr + "]";
                        TextView tv = Ui.title(AdminActivity.this, uname + tag, 13.5f);
                        tv.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                        row.addView(tv);

                        if (!isFounder) {
                            Button manageBtn = Ui.outlineButton(AdminActivity.this, "⚙️");
                            manageBtn.setOnClickListener(new View.OnClickListener() {
                                @Override
                                public void onClick(View v) {
                                    final String[] opts = new String[]{
                                        "✅ Activate Account",
                                        "⏳ Suspend 7 Days",
                                        "🚫 Ban Permanently",
                                        "🛡️ Set Role: Platform Moderator (Level 5)",
                                        "👤 Set Role: Regular User",
                                        "🗑️ Delete User"
                                    };
                                    new AlertDialog.Builder(AdminActivity.this)
                                        .setTitle(uname)
                                        .setItems(opts, new DialogInterface.OnClickListener() {
                                            @Override
                                            public void onClick(DialogInterface d, int w) {
                                                try {
                                                    JSONObject req = new JSONObject();
                                                    if (w == 0) req.put("action", "activate");
                                                    else if (w == 1) { req.put("action", "suspend"); req.put("days", 7); }
                                                    else if (w == 2) req.put("action", "ban");
                                                    else if (w == 3) { req.put("action", "set_role"); req.put("role", "platform_moderator"); }
                                                    else if (w == 4) { req.put("action", "set_role"); req.put("role", "regular_user"); }
                                                    else req.put("action", "delete");

                                                    ApiClient.post(AdminActivity.this, "/api/admin/users/" + uid + "/action", req, new ApiClient.Callback() {
                                                        @Override public void onSuccess(int c, JSONObject r) { loadUsersTab(searchQ); }
                                                        @Override public void onError(int c, String m) { Ui.toast(AdminActivity.this, m); }
                                                    });
                                                } catch (Exception ignored) {}
                                            }
                                        }).show();
                                }
                            });
                            row.addView(manageBtn);
                        }
                        uCard.addView(row);
                    }
                }
                contentBox.addView(uCard);
            }
            @Override public void onError(int code, String message) { contentBox.addView(Ui.sub(AdminActivity.this, message, 13f)); }
        });
    }

    // ==================== LEVEL 1 SUPER ADMIN: 3. CONTENT ====================
    private void loadAdminContentTab(final String type) {
        contentBox.removeAllViews();
        LinearLayout sw = new LinearLayout(this);
        sw.setOrientation(LinearLayout.HORIZONTAL);
        Button bPosts = "posts".equals(type) ? Ui.primaryButton(this, "📝 المنشورات") : Ui.outlineButton(this, "📝 المنشورات");
        LinearLayout.LayoutParams l1 = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        l1.setMarginEnd(Ui.dp(this, 6));
        bPosts.setLayoutParams(l1);
        bPosts.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { loadAdminContentTab("posts"); }
        });
        Button bComs = "comments".equals(type) ? Ui.primaryButton(this, "💬 التعليقات") : Ui.outlineButton(this, "💬 التعليقات");
        bComs.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        bComs.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { loadAdminContentTab("comments"); }
        });
        sw.addView(bPosts);
        sw.addView(bComs);
        contentBox.addView(sw);

        ApiClient.get(this, "/api/admin/content?type=" + type, new ApiClient.Callback() {
            @Override
            public void onSuccess(int code, JSONObject data) {
                JSONArray items = data.optJSONArray("items");
                LinearLayout card = Ui.card(AdminActivity.this);
                addTopMargin(contentBox, card, 8);
                if (items == null || items.length() == 0) {
                    card.addView(Ui.sub(AdminActivity.this, "لا يوجد محتوى حالياً.", 13f));
                    return;
                }
                for (int i = 0; i < items.length(); i++) {
                    final JSONObject it = items.optJSONObject(i);
                    if (it == null) continue;
                    final int tid = it.optInt("id");
                    final String tType = "comments".equals(type) ? "comment" : "post";
                    LinearLayout row = new LinearLayout(AdminActivity.this);
                    row.setOrientation(LinearLayout.HORIZONTAL);
                    row.setGravity(Gravity.CENTER_VERTICAL);
                    row.setPadding(0, Ui.dp(AdminActivity.this, 6), 0, Ui.dp(AdminActivity.this, 6));
                    TextView tv = Ui.sub(AdminActivity.this, "#" + tid + ": " + it.optString("body", ""), 12.5f);
                    tv.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                    row.addView(tv);

                    Button actBtn = Ui.outlineButton(AdminActivity.this, "⚙️");
                    actBtn.setOnClickListener(new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            final String[] acts = new String[]{"approve", "hide", "delete"};
                            new AlertDialog.Builder(AdminActivity.this).setItems(acts, new DialogInterface.OnClickListener() {
                                @Override
                                public void onClick(DialogInterface d, int w) {
                                    try {
                                        JSONObject req = new JSONObject();
                                        req.put("target_type", tType);
                                        req.put("target_id", tid);
                                        req.put("action", acts[w]);
                                        ApiClient.post(AdminActivity.this, "/api/admin/content/action", req, new ApiClient.Callback() {
                                            @Override public void onSuccess(int c, JSONObject r) { loadAdminContentTab(type); }
                                            @Override public void onError(int c, String m) { Ui.toast(AdminActivity.this, m); }
                                        });
                                    } catch (Exception ignored) {}
                                }
                            }).show();
                        }
                    });
                    row.addView(actBtn);
                    card.addView(row);
                }
            }
            @Override public void onError(int code, String message) {}
        });
    }

    // ==================== LEVEL 1 SUPER ADMIN: 4. PAGES & GROUPS ====================
    private void loadAdminCommunitiesTab() {
        contentBox.removeAllViews();
        ApiClient.get(this, "/api/admin/pages", new ApiClient.Callback() {
            @Override
            public void onSuccess(int code, JSONObject pData) {
                JSONArray pages = pData.optJSONArray("pages");
                LinearLayout pCard = Ui.card(AdminActivity.this);
                pCard.addView(Ui.title(AdminActivity.this, "🚩 الصفحات (" + (pages != null ? pages.length() : 0) + ")", 15f));
                if (pages != null) {
                    for (int i = 0; i < pages.length(); i++) {
                        final JSONObject pg = pages.optJSONObject(i);
                        if (pg == null) continue;
                        final int pid = pg.optInt("id");
                        LinearLayout r = new LinearLayout(AdminActivity.this);
                        r.setOrientation(LinearLayout.HORIZONTAL);
                        r.setGravity(Gravity.CENTER_VERTICAL);
                        r.setPadding(0, Ui.dp(AdminActivity.this, 5), 0, 0);
                        TextView tv = Ui.sub(AdminActivity.this, "🚩 " + pg.optString("name") + " [" + pg.optString("status", "active") + "]", 13f);
                        tv.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                        r.addView(tv);
                        Button del = Ui.dangerButton(AdminActivity.this, "🗑️");
                        del.setOnClickListener(new View.OnClickListener() {
                            @Override
                            public void onClick(View v) {
                                try {
                                    JSONObject req = new JSONObject();
                                    req.put("action", "delete");
                                    ApiClient.post(AdminActivity.this, "/api/admin/pages/" + pid + "/action", req, new ApiClient.Callback() {
                                        @Override public void onSuccess(int c, JSONObject d) { loadAdminCommunitiesTab(); }
                                        @Override public void onError(int c, String m) { Ui.toast(AdminActivity.this, m); }
                                    });
                                } catch (Exception ignored) {}
                            }
                        });
                        r.addView(del);
                        pCard.addView(r);
                    }
                }
                contentBox.addView(pCard);

                ApiClient.get(AdminActivity.this, "/api/admin/groups", new ApiClient.Callback() {
                    @Override
                    public void onSuccess(int code2, JSONObject gData) {
                        JSONArray groups = gData.optJSONArray("groups");
                        LinearLayout gCard = Ui.card(AdminActivity.this);
                        gCard.addView(Ui.title(AdminActivity.this, "🏛️ المجموعات (" + (groups != null ? groups.length() : 0) + ")", 15f));
                        if (groups != null) {
                            for (int i = 0; i < groups.length(); i++) {
                                final JSONObject gr = groups.optJSONObject(i);
                                if (gr == null) continue;
                                final int gid = gr.optInt("id");
                                LinearLayout r = new LinearLayout(AdminActivity.this);
                                r.setOrientation(LinearLayout.HORIZONTAL);
                                r.setGravity(Gravity.CENTER_VERTICAL);
                                r.setPadding(0, Ui.dp(AdminActivity.this, 5), 0, 0);
                                TextView tv = Ui.sub(AdminActivity.this, "🏛️ " + gr.optString("name") + " [" + gr.optString("privacy") + "]", 13f);
                                tv.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                                r.addView(tv);
                                Button del = Ui.dangerButton(AdminActivity.this, "🗑️");
                                del.setOnClickListener(new View.OnClickListener() {
                                    @Override
                                    public void onClick(View v) {
                                        try {
                                            JSONObject req = new JSONObject();
                                            req.put("action", "delete");
                                            ApiClient.post(AdminActivity.this, "/api/admin/groups/" + gid + "/action", req, new ApiClient.Callback() {
                                                @Override public void onSuccess(int c, JSONObject d) { loadAdminCommunitiesTab(); }
                                                @Override public void onError(int c, String m) { Ui.toast(AdminActivity.this, m); }
                                            });
                                        } catch (Exception ignored) {}
                                    }
                                });
                                r.addView(del);
                                gCard.addView(r);
                            }
                        }
                        contentBox.addView(gCard);
                    }
                    @Override public void onError(int code2, String message2) {}
                });
            }
            @Override public void onError(int code, String message) {}
        });
    }

    // ==================== LEVEL 1 SUPER ADMIN: 5. REPORTS ====================
    private void loadReportsTab() {
        contentBox.removeAllViews();
        contentBox.addView(Ui.sub(this, "⏳ ...", 13.5f));

        ApiClient.get(this, "/api/admin/reports", new ApiClient.Callback() {
            @Override
            public void onSuccess(int code, JSONObject repData) {
                contentBox.removeAllViews();
                JSONArray reps = repData.optJSONArray("reports");
                LinearLayout repCard = Ui.card(AdminActivity.this);
                repCard.addView(Ui.title(AdminActivity.this, "⚖️ " + Lang.t(AdminActivity.this, "البلاغات", "Signalements", "Reports") + " (" + (reps != null ? reps.length() : 0) + ")", 15f));
                if (reps == null || reps.length() == 0) {
                    repCard.addView(Ui.sub(AdminActivity.this, "✅ " + Lang.t(AdminActivity.this, "لا توجد بلاغات معلقة.", "Aucun signalement.", "No pending reports."), 13f));
                } else {
                    for (int i = 0; i < reps.length(); i++) {
                        final JSONObject r = reps.optJSONObject(i);
                        if (r == null) continue;
                        final int rid = r.optInt("id");

                        LinearLayout row = new LinearLayout(AdminActivity.this);
                        row.setOrientation(LinearLayout.VERTICAL);
                        row.setPadding(0, Ui.dp(AdminActivity.this, 8), 0, Ui.dp(AdminActivity.this, 8));
                        row.addView(Ui.title(AdminActivity.this, "🚩 [" + r.optString("status", "new") + "] " + r.optString("reason", "Report") + " — " + r.optString("target_type") + " #" + r.optInt("target_id"), 13.5f));
                        String details = r.optString("details", "");
                        if (details.length() > 0 && !"null".equals(details)) {
                            row.addView(Ui.sub(AdminActivity.this, details, 12f));
                        }

                        LinearLayout act = new LinearLayout(AdminActivity.this);
                        act.setOrientation(LinearLayout.HORIZONTAL);
                        Button delTarget = Ui.dangerButton(AdminActivity.this, "🗑️ " + Lang.t(AdminActivity.this, "حذف المحتوى", "Supprimer", "Delete Target"));
                        delTarget.setOnClickListener(new View.OnClickListener() {
                            @Override
                            public void onClick(View v) {
                                resolveReport(rid, "resolved", "delete_target");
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
                                resolveReport(rid, "rejected", "none");
                            }
                        });
                        act.addView(dismiss);
                        row.addView(act);
                        repCard.addView(row);
                    }
                }
                contentBox.addView(repCard);
            }

            @Override
            public void onError(int code, String message) {
                contentBox.removeAllViews();
                contentBox.addView(Ui.errorRetryCard(AdminActivity.this, message, new Runnable() {
                    @Override public void run() { loadReportsTab(); }
                }));
            }
        });
    }

    private void resolveReport(int id, String status, String targetAction) {
        try {
            JSONObject b = new JSONObject();
            b.put("status", status);
            b.put("target_action", targetAction);
            ApiClient.post(this, "/api/admin/reports/" + id + "/resolve", b, new ApiClient.Callback() {
                @Override public void onSuccess(int code, JSONObject data) { loadReportsTab(); }
                @Override public void onError(int code, String message) { Ui.toast(AdminActivity.this, message); }
            });
        } catch (Exception ignored) {}
    }

    // ==================== LEVEL 1 SUPER ADMIN: 6. PLATFORM SETTINGS & AUDIT ====================
    private void loadSettingsTab() {
        contentBox.removeAllViews();
        contentBox.addView(Ui.sub(this, "⏳ ...", 13.5f));

        ApiClient.get(this, "/api/admin/settings", new ApiClient.Callback() {
            @Override
            public void onSuccess(int code, JSONObject data) {
                contentBox.removeAllViews();
                JSONObject s = data.optJSONObject("settings");
                if (s == null) s = new JSONObject();

                LinearLayout card = Ui.card(AdminActivity.this);
                card.addView(Ui.title(AdminActivity.this, "⚙️ " + Lang.t(AdminActivity.this, "إعدادات المنصة الشاملة", "Paramètres de la Plateforme", "Platform Settings"), 15f));

                final EditText etSite = Ui.input(AdminActivity.this, "Site Name", false, false);
                etSite.setText(s.optString("site_name", "SETIFBOOK"));
                addTopMargin(card, etSite, 8);

                final EditText etDesc = Ui.input(AdminActivity.this, "Site Description", false, true);
                etDesc.setText(s.optString("site_description", ""));
                addTopMargin(card, etDesc, 6);

                final CheckBox cbReg = new CheckBox(AdminActivity.this);
                cbReg.setChecked(s.optBoolean("registration_enabled", true));
                cbReg.setTextColor(Ui.textPrimary(AdminActivity.this));
                cbReg.setText(Lang.t(AdminActivity.this, "السماح بتسجيل أعضاء جدد", "Inscription ouverte", "Allow New Registrations"));
                card.addView(cbReg);

                final CheckBox cbFriends = new CheckBox(AdminActivity.this);
                cbFriends.setChecked(s.optBoolean("allow_friend_requests_global", true));
                cbFriends.setTextColor(Ui.textPrimary(AdminActivity.this));
                cbFriends.setText(Lang.t(AdminActivity.this, "تفعيل طلبات الصداقة", "Demandes d'amis actives", "Enable Friend Requests"));
                card.addView(cbFriends);

                final CheckBox cbWords = new CheckBox(AdminActivity.this);
                cbWords.setChecked(s.optBoolean("block_banned_words", true));
                cbWords.setTextColor(Ui.textPrimary(AdminActivity.this));
                cbWords.setText(Lang.t(AdminActivity.this, "حظر الكلمات الممنوعة تلقائياً", "Bloquer mots interdits", "Block Banned Words"));
                card.addView(cbWords);

                final EditText etBanned = Ui.input(AdminActivity.this, Lang.t(AdminActivity.this, "قائمة الكلمات الممنوعة (مفصولة بفاصلة)", "Mots interdits (séparés par virgule)", "Banned words (comma-separated)"), false, true);
                etBanned.setText(s.optString("banned_words", ""));
                addTopMargin(card, etBanned, 6);

                Button btnSave = Ui.primaryButton(AdminActivity.this, "💾 " + Lang.t(AdminActivity.this, "حفظ إعدادات المنصة", "Enregistrer", "Save Platform Settings"));
                addTopMargin(card, btnSave, 10);
                btnSave.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        try {
                            JSONObject req = new JSONObject();
                            req.put("site_name", etSite.getText().toString().trim());
                            req.put("site_description", etDesc.getText().toString().trim());
                            req.put("registration_enabled", cbReg.isChecked());
                            req.put("allow_friend_requests_global", cbFriends.isChecked());
                            req.put("block_banned_words", cbWords.isChecked());
                            req.put("banned_words", etBanned.getText().toString().trim());
                            ApiClient.put(AdminActivity.this, "/api/admin/settings", req, new ApiClient.Callback() {
                                @Override
                                public void onSuccess(int c, JSONObject r) {
                                    Ui.toast(AdminActivity.this, Lang.t(AdminActivity.this, "✅ تم حفظ الإعدادات!", "✅ Paramètres enregistrés !", "✅ Settings saved!"));
                                }
                                @Override public void onError(int c, String m) { Ui.toast(AdminActivity.this, m); }
                            });
                        } catch (Exception ignored) {}
                    }
                });
                contentBox.addView(card);

                // Recent Audit Logs
                JSONArray logs = data.optJSONArray("audit_logs");
                if (logs != null && logs.length() > 0) {
                    LinearLayout lCard = Ui.card(AdminActivity.this);
                    lCard.addView(Ui.title(AdminActivity.this, "📜 " + Lang.t(AdminActivity.this, "سجل العمليات الإدارية الأخير", "Journal d'audit", "Recent Audit Logs"), 14.5f));
                    for (int i = 0; i < Math.min(logs.length(), 15); i++) {
                        JSONObject lg = logs.optJSONObject(i);
                        if (lg == null) continue;
                        JSONObject ac = lg.optJSONObject("actor");
                        String an = ac != null ? ac.optString("name", "") : "";
                        lCard.addView(Ui.sub(AdminActivity.this, "• " + an + " → " + lg.optString("action") + " (" + Ui.shortTime(AdminActivity.this, lg.optString("created_at", "")) + ")", 12f));
                    }
                    contentBox.addView(lCard);
                }
            }
            @Override
            public void onError(int code, String message) {
                contentBox.removeAllViews();
                contentBox.addView(Ui.sub(AdminActivity.this, message, 13f));
            }
        });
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
}
