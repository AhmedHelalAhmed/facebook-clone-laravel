package dz.setifbook.lite;

import android.app.Activity;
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
    private int currentTab = 0; // 0: Overview, 1: OpenRouter AI, 2: Users & Reports
    private LinearLayout contentBox;
    private Button tab0, tab1, tab2;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!ApiClient.getCachedUser(this).optBoolean("is_super_admin", false)) {
            Ui.toast(this, Lang.t(this,
                "الإدارة مخصصة فقط لأول حساب منشأ في المنصة.",
                "Administration réservée au tout premier compte créé.",
                "Admin is reserved strictly for the first created account."));
            finish();
            return;
        }
        buildShell();
        switchTab(0);
    }

    private void buildShell() {
        Lang.applyDirection(this);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Ui.bgPage(this));
        root.addView(Ui.algeriaRibbon(this));

        LinearLayout top = new LinearLayout(this);
        top.setOrientation(LinearLayout.HORIZONTAL);
        top.setGravity(Gravity.CENTER_VERTICAL);
        top.setBackgroundColor(Ui.EMERALD);
        int p = Ui.dp(this, 10);
        top.setPadding(p, p, p, p);

        Button back = Ui.goldButton(this, Lang.t(this, "→ رجوع", "← Retour", "← Back"));
        back.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
            }
        });
        top.addView(back);

        TextView t = new TextView(this);
        t.setText("  👑 " + Lang.t(this, "لوحة الإدارة والذكاء الاصطناعي", "Administration & Studio IA", "Admin & AI Studio"));
        t.setTextColor(0xFFFFFFFF);
        t.setTextSize(14.5f);
        t.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
        t.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        top.addView(t);

        Button langBtn = Ui.outlineButton(this, Lang.badgeLabel(this));
        langBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Lang.showPicker(AdminActivity.this, new Runnable() {
                    @Override
                    public void run() {
                        buildShell();
                        switchTab(currentTab);
                    }
                });
            }
        });
        top.addView(langBtn);
        root.addView(top);

        // Sub-tabs with WRAP_CONTENT height so labels NEVER clip vertically
        LinearLayout tabs = new LinearLayout(this);
        tabs.setOrientation(LinearLayout.HORIZONTAL);
        tabs.setPadding(Ui.dp(this, 10), Ui.dp(this, 8), Ui.dp(this, 10), Ui.dp(this, 4));

        tab0 = Ui.primaryButton(this, Lang.t(this, "📊 نظرة عامة", "📊 Aperçu", "📊 Overview"));
        tab1 = Ui.outlineButton(this, Lang.t(this, "🤖 ذكاء AI", "🤖 Studio IA", "🤖 AI Studio"));
        tab2 = Ui.outlineButton(this, Lang.t(this, "⚖️ الأعضاء", "⚖️ Membres", "⚖️ Members"));

        LinearLayout.LayoutParams lp0 = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        lp0.setMarginEnd(Ui.dp(this, 5));
        tab0.setLayoutParams(lp0);

        LinearLayout.LayoutParams lp1 = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        lp1.setMarginEnd(Ui.dp(this, 5));
        tab1.setLayoutParams(lp1);

        tab2.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        tab0.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { switchTab(0); } });
        tab1.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { switchTab(1); } });
        tab2.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { switchTab(2); } });

        tabs.addView(tab0);
        tabs.addView(tab1);
        tabs.addView(tab2);
        root.addView(tabs);

        ScrollView sv = new ScrollView(this);
        sv.setFillViewport(true);
        contentBox = new LinearLayout(this);
        contentBox.setOrientation(LinearLayout.VERTICAL);
        int cp = Ui.dp(this, 12);
        contentBox.setPadding(cp, cp, cp, cp);
        sv.addView(contentBox);
        root.addView(sv, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        setContentView(root);
    }

    private void switchTab(int idx) {
        currentTab = idx;
        styleTab(tab0, idx == 0);
        styleTab(tab1, idx == 1);
        styleTab(tab2, idx == 2);
        if (idx == 0) loadOverview();
        else if (idx == 1) loadAiStudio();
        else loadModeration();
    }

    private void styleTab(Button b, boolean selected) {
        if (selected) {
            b.setTextColor(0xFFFFFFFF);
            b.setBackground(Ui.roundedShape(Ui.EMERALD, Ui.EMERALD_DARK, Ui.dp(this, 1), Ui.dp(this, 11)));
        } else {
            b.setTextColor(ApiClient.isDark(this) ? 0xFF6EE7B7 : Ui.EMERALD);
            b.setBackground(Ui.roundedShape(Ui.bgCard(this), Ui.border(this), Ui.dp(this, 1), Ui.dp(this, 11)));
        }
    }

    private void loadOverview() {
        contentBox.removeAllViews();
        contentBox.addView(Ui.sub(this, Lang.t(this, "⏳ جاري تحميل مؤشرات المنصة...", "⏳ Chargement des indicateurs...", "⏳ Loading platform metrics..."), 13.5f));

        ApiClient.get(this, "/api/admin/overview", new ApiClient.Callback() {
            @Override
            public void onSuccess(int code, JSONObject data) {
                contentBox.removeAllViews();
                JSONObject m = data.optJSONObject("metrics");
                if (m == null) m = data.optJSONObject("kpis");
                if (m == null) m = new JSONObject();

                int users = m.optInt("total_users", 0);
                int online = m.optInt("online_now", m.optInt("online_users", 0));
                int posts = m.optInt("total_posts", 0);
                int comments = m.optInt("total_comments", 0);
                int pages = m.optInt("total_pages", 0);
                int groups = m.optInt("total_groups", 0);
                int msgs = m.optInt("total_messages", 0);
                int reports = m.optInt("open_reports", 0);

                LinearLayout statsCard = Ui.card(AdminActivity.this);
                statsCard.addView(Ui.title(AdminActivity.this, Lang.t(AdminActivity.this,
                    "📈 مؤشرات المنصة الحية",
                    "📈 Indicateurs de la plateforme en direct",
                    "📈 Live Platform Metrics"), 16f));

                String metricsBody = Lang.t(AdminActivity.this,
                    "👥 الأعضاء: " + users + "   |   🟢 متصلون الآن: " + online +
                    "\n📝 المنشورات: " + posts + "   |   💬 التعليقات: " + comments +
                    "\n🚩 الصفحات: " + pages + "   |   🏛️ المجموعات: " + groups +
                    "\n✉️ الرسائل: " + msgs + "   |   ⚖️ بلاغات مفتوحة: " + reports,
                    "👥 Membres : " + users + "   |   🟢 En ligne : " + online +
                    "\n📝 Publications : " + posts + "   |   💬 Commentaires : " + comments +
                    "\n🚩 Pages : " + pages + "   |   🏛️ Groupes : " + groups +
                    "\n✉️ Messages : " + msgs + "   |   ⚖️ Signalements : " + reports,
                    "👥 Users: " + users + "   |   🟢 Online: " + online +
                    "\n📝 Posts: " + posts + "   |   💬 Comments: " + comments +
                    "\n🚩 Pages: " + pages + "   |   🏛️ Groups: " + groups +
                    "\n✉️ Messages: " + msgs + "   |   ⚖️ Open Reports: " + reports);

                TextView tvM = Ui.sub(AdminActivity.this, metricsBody, 14f);
                tvM.setLineSpacing(Ui.dp(AdminActivity.this, 4), 1f);
                tvM.setPadding(0, Ui.dp(AdminActivity.this, 8), 0, 0);
                statsCard.addView(tvM);
                contentBox.addView(statsCard);

                // Exclusive First-Account Founder Security Badge
                LinearLayout secCard = Ui.card(AdminActivity.this);
                secCard.addView(Ui.title(AdminActivity.this, Lang.t(AdminActivity.this,
                    "👑 حماية صلاحية المدير العام",
                    "👑 Sécurité Super Administrateur",
                    "👑 Super Admin Security"), 15f));
                secCard.addView(Ui.sub(AdminActivity.this, Lang.t(AdminActivity.this,
                    "✅ تم حذف صلاحيات المدير من بقية الحسابات بنجاح، وحصر الإدارة العليا حصرياً في أول حساب منشأ بالمنصة فقط.",
                    "✅ Les privilèges Super Admin ont été retirés des autres comptes et réservés exclusivement au tout premier compte créé.",
                    "✅ Admin privileges have been removed from all other accounts and strictly reserved for the first created account."), 13f));
                contentBox.addView(secCard);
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

    private void loadAiStudio() {
        contentBox.removeAllViews();
        contentBox.addView(Ui.sub(this, Lang.t(this, "⏳ جاري تحميل استوديو OpenRouter AI...", "⏳ Chargement du Studio IA...", "⏳ Loading OpenRouter AI Studio..."), 13.5f));

        ApiClient.get(this, "/api/admin/ai/status", new ApiClient.Callback() {
            @Override
            public void onSuccess(int code, JSONObject data) {
                contentBox.removeAllViews();
                renderAiCards(data);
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

    private void renderAiCards(JSONObject status) {
        boolean hasKey = status.optBoolean("key_configured", false);
        JSONObject cfg = status.optJSONObject("settings");
        if (cfg == null) cfg = new JSONObject();

        LinearLayout modCard = Ui.card(this);
        modCard.addView(Ui.title(this, Lang.t(this, "🤖 الرقابة الذكية (OpenRouter Free)", "🤖 Modération IA (OpenRouter)", "🤖 Smart AI Moderation (OpenRouter)"), 15.5f));
        modCard.addView(Ui.sub(this, hasKey
            ? Lang.t(this, "✅ مفتاح OPENROUTER_API_KEY مفعّل في السيرفر", "✅ Clé OPENROUTER_API_KEY active", "✅ OPENROUTER_API_KEY configured")
            : Lang.t(this, "⚠️ مفتاح OPENROUTER_API_KEY غير مضبوط في Render (الحماية القاموسية فعالة)", "⚠️ OPENROUTER_API_KEY non défini sur Render (filtre lexical actif)", "⚠️ OPENROUTER_API_KEY not set in Render (lexical filter active)"), 12.5f));

        final CheckBox cbMod = new CheckBox(this);
        cbMod.setText(Lang.t(this, "منع السب والكلام البذيء تلقائياً", "Bloquer automatiquement les propos abusifs", "Auto-block profanity & abuse"));
        cbMod.setTextColor(Ui.textPrimary(this));
        cbMod.setChecked(cfg.optBoolean("moderation_enabled", true));
        modCard.addView(cbMod);

        final EditText etModel = Ui.input(this, "openrouter/free", false, false);
        etModel.setText(cfg.optString("model", "openrouter/free"));
        modCard.addView(etModel);

        Button saveCfg = Ui.primaryButton(this, Lang.t(this, "💾 حفظ إعدادات الذكاء الاصطناعي", "💾 Enregistrer les paramètres IA", "💾 Save AI Settings"));
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        slp.topMargin = Ui.dp(this, 8);
        saveCfg.setLayoutParams(slp);
        saveCfg.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                try {
                    JSONObject b = new JSONObject();
                    b.put("moderation_enabled", cbMod.isChecked());
                    b.put("moderation_action", "block");
                    b.put("model", etModel.getText().toString().trim());
                    ApiClient.put(AdminActivity.this, "/api/admin/ai/settings", b, new ApiClient.Callback() {
                        @Override
                        public void onSuccess(int code, JSONObject res) {
                            Ui.toast(AdminActivity.this, Lang.t(AdminActivity.this, "تم حفظ الإعدادات!", "Enregistré !", "Settings saved!"));
                        }
                        @Override
                        public void onError(int code, String message) {
                            Ui.toast(AdminActivity.this, message);
                        }
                    });
                } catch (Exception ignored) {}
            }
        });
        modCard.addView(saveCfg);

        Button scanBtn = Ui.outlineButton(this, Lang.t(this, "🛡️ فحص منشورات وتعليقات الموقع الحالية", "🛡️ Analyser le contenu existant", "🛡️ Scan Existing Site Content"));
        LinearLayout.LayoutParams sclp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        sclp.topMargin = Ui.dp(this, 6);
        scanBtn.setLayoutParams(sclp);
        scanBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                ApiClient.post(AdminActivity.this, "/api/admin/ai/scan-existing", new JSONObject(), new ApiClient.Callback() {
                    @Override
                    public void onSuccess(int code, JSONObject res) {
                        Ui.toast(AdminActivity.this, "Flagged: " + res.optInt("flagged_count", 0));
                    }
                    @Override
                    public void onError(int code, String message) {
                        Ui.toast(AdminActivity.this, message);
                    }
                });
            }
        });
        modCard.addView(scanBtn);
        contentBox.addView(modCard);

        // AI Post Generator
        LinearLayout postGen = Ui.card(this);
        postGen.addView(Ui.title(this, Lang.t(this, "✍️ توليد ونشر منشورات بالذكاء الاصطناعي", "✍️ Générer & publier avec l'IA", "✍️ AI Post Generator"), 15.5f));
        final EditText etTopic = Ui.input(this, Lang.t(this, "موضوع المنشورات (مثال: السياحة في سطيف)", "Sujet (ex : Tourisme à Sétif)", "Topic (e.g. Tourism in Sétif)"), false, true);
        postGen.addView(etTopic);

        final EditText etCount = Ui.input(this, "1 - 10", false, false);
        etCount.setText("3");
        LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        clp.topMargin = Ui.dp(this, 8);
        etCount.setLayoutParams(clp);
        postGen.addView(etCount);

        final String genLabel = Lang.t(this, "✨ توليد ونشر المنشورات الآن", "✨ Générer & publier", "✨ Generate & Publish");
        final Button btnGenPosts = Ui.goldButton(this, genLabel);
        LinearLayout.LayoutParams glp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        glp.topMargin = Ui.dp(this, 8);
        btnGenPosts.setLayoutParams(glp);
        btnGenPosts.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                String topic = etTopic.getText().toString().trim();
                if (topic.length() < 2) return;
                int cnt = 1;
                try { cnt = Integer.parseInt(etCount.getText().toString().trim()); } catch (Exception ignored) {}
                if (cnt < 1) cnt = 1;
                if (cnt > 10) cnt = 10;

                try {
                    JSONObject b = new JSONObject();
                    b.put("topic", topic);
                    b.put("count", cnt);
                    b.put("publish_now", true);
                    btnGenPosts.setEnabled(false);
                    btnGenPosts.setText("⏳ ...");
                    ApiClient.post(AdminActivity.this, "/api/admin/ai/generate-posts", b, new ApiClient.Callback() {
                        @Override
                        public void onSuccess(int code, JSONObject res) {
                            btnGenPosts.setEnabled(true);
                            btnGenPosts.setText(genLabel);
                            Ui.toast(AdminActivity.this, Lang.t(AdminActivity.this, "تم توليد ونشر المنشورات!", "Publications créées !", "Posts published!"));
                            etTopic.setText("");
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
        postGen.addView(btnGenPosts);
        contentBox.addView(postGen);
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
                repCard.addView(Ui.title(AdminActivity.this, "⚖️ " + Lang.t(AdminActivity.this, "البلاغات المفتوحة", "Signalements ouverts", "Open Reports") + " (" + (reps != null ? reps.length() : 0) + ")", 15.5f));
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
                uCard.addView(Ui.title(AdminActivity.this, "👥 " + Lang.t(AdminActivity.this, "إدارة الأعضاء", "Gestion des membres", "Manage Members") + " (" + (users != null ? users.length() : 0) + ")", 15.5f));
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

                        String tag = isFounder ? " 👑" : "";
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
                                        p.put("account_status", restricted ? "active" : "banned");
                                        ApiClient.put(AdminActivity.this, "/api/admin/users/" + uid + "/status", p, new ApiClient.Callback() {
                                            @Override
                                            public void onSuccess(int code, JSONObject res) {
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
