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
    private int currentTab = 0; // 0: Overview & Lock, 1: OpenRouter AI, 2: Users & Reports
    private LinearLayout contentBox;
    private Button tab0, tab1, tab2;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        buildShell();
        switchTab(0);
    }

    private void buildShell() {
        getWindow().getDecorView().setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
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

        Button back = Ui.goldButton(this, "→ رجوع");
        back.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
            }
        });
        top.addView(back);

        TextView t = new TextView(this);
        t.setText("  👑 لوحة الإدارة الشاملة والذكاء الاصطناعي");
        t.setTextColor(0xFFFFFFFF);
        t.setTextSize(15f);
        t.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
        top.addView(t);
        root.addView(top);

        // Sub-tabs
        LinearLayout tabs = new LinearLayout(this);
        tabs.setOrientation(LinearLayout.HORIZONTAL);
        tabs.setPadding(Ui.dp(this, 10), Ui.dp(this, 8), Ui.dp(this, 10), Ui.dp(this, 4));

        tab0 = Ui.primaryButton(this, "📊 عامة وقفل");
        tab1 = Ui.outlineButton(this, "🤖 ذكاء AI");
        tab2 = Ui.outlineButton(this, "⚖️ أعضاء وبلاغات");

        LinearLayout.LayoutParams lp0 = new LinearLayout.LayoutParams(0, Ui.dp(this, 38), 1f);
        lp0.setMarginEnd(Ui.dp(this, 5));
        tab0.setLayoutParams(lp0);

        LinearLayout.LayoutParams lp1 = new LinearLayout.LayoutParams(0, Ui.dp(this, 38), 1f);
        lp1.setMarginEnd(Ui.dp(this, 5));
        tab1.setLayoutParams(lp1);

        tab2.setLayoutParams(new LinearLayout.LayoutParams(0, Ui.dp(this, 38), 1f));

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
        contentBox.addView(Ui.sub(this, "⏳ جاري تحميل إحصائيات المنصة...", 13.5f));

        ApiClient.get(this, "/api/admin/overview", new ApiClient.Callback() {
            @Override
            public void onSuccess(int code, JSONObject data) {
                contentBox.removeAllViews();
                JSONObject kpis = data.optJSONObject("kpis");
                if (kpis == null) kpis = new JSONObject();

                LinearLayout statsCard = Ui.card(AdminActivity.this);
                statsCard.addView(Ui.title(AdminActivity.this, "📈 مؤشرات المنصة الحية", 16f));
                statsCard.addView(Ui.sub(AdminActivity.this,
                    "👥 الأعضاء: " + kpis.optInt("total_users", 0) +
                    "  |  🟢 نشطون: " + kpis.optInt("online_users", 0) +
                    "\n📝 المنشورات: " + kpis.optInt("total_posts", 0) +
                    "  |  💬 التعليقات: " + kpis.optInt("total_comments", 0) +
                    "\n🚩 الصفحات: " + kpis.optInt("total_pages", 0) +
                    "  |  🏛️ المجموعات: " + kpis.optInt("total_groups", 0) +
                    "\n✉️ المحادثات: " + kpis.optInt("total_messages", 0) +
                    "  |  ⚖️ بلاغات مفتوحة: " + kpis.optInt("open_reports", 0), 13.5f));
                contentBox.addView(statsCard);

                // Permanent Super Admin Lock Card
                JSONObject lockInfo = data.optJSONObject("super_admin_grant");
                boolean isLocked = lockInfo != null && lockInfo.optBoolean("locked_forever", false);

                LinearLayout lockCard = Ui.card(AdminActivity.this);
                lockCard.addView(Ui.title(AdminActivity.this, "🔒 قفل صلاحية الإدارة العليا للأبد", 15.5f));
                if (isLocked) {
                    lockCard.addView(Ui.sub(AdminActivity.this, "✅ تم تفعيل القفل الأبدي بنجاح! الإدارة محصورة في حسابك فقط ولا تُمنح لأي مستخدم آخر نهائياً.", 13f));
                } else {
                    lockCard.addView(Ui.sub(AdminActivity.this, "حالياً تُمنح الإدارة تلقائياً لتجربة المنصة. اضغط الزر أدناه لتثبيت الإدارة في حسابك الحالي فقط وتعطيل منحها للأبد:", 13f));
                    Button lockBtn = Ui.dangerButton(AdminActivity.this, "🔒 تثبيت الإدارة لحسابي فقط للأبد");
                    LinearLayout.LayoutParams llp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(AdminActivity.this, 42));
                    llp.topMargin = Ui.dp(AdminActivity.this, 10);
                    lockBtn.setLayoutParams(llp);
                    lockBtn.setOnClickListener(new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            confirmLockForever();
                        }
                    });
                    lockCard.addView(lockBtn);
                }
                contentBox.addView(lockCard);
            }

            @Override
            public void onError(int code, String message) {
                contentBox.removeAllViews();
                contentBox.addView(Ui.title(AdminActivity.this, "⚠️ " + message, 14f));
            }
        });
    }

    private void confirmLockForever() {
        new AlertDialog.Builder(this)
            .setTitle("🔒 تأكيد القفل الأبدي للإدارة")
            .setMessage("هل أنت متأكد؟ سيتم سحب الإدارة من بقية الحسابات وحصرها في حسابك الحالي فقط للأبد (عملية نهائية لا رجعة فيها).")
            .setPositiveButton("نعم، قفل للأبد", new DialogInterface.OnClickListener() {
                @Override
                public void onClick(DialogInterface dialog, int which) {
                    ApiClient.post(AdminActivity.this, "/api/admin/lock-super-admin-forever", new JSONObject(), new ApiClient.Callback() {
                        @Override
                        public void onSuccess(int code, JSONObject data) {
                            Ui.toast(AdminActivity.this, "تم تثبيت الإدارة في حسابك للأبد!");
                            loadOverview();
                        }
                        @Override
                        public void onError(int code, String message) {
                            Ui.toast(AdminActivity.this, message);
                        }
                    });
                }
            })
            .setNegativeButton("إلغاء", null)
            .show();
    }

    private void loadAiStudio() {
        contentBox.removeAllViews();
        contentBox.addView(Ui.sub(this, "⏳ جاري تحميل استوديو OpenRouter AI...", 13.5f));

        ApiClient.get(this, "/api/admin/ai/status", new ApiClient.Callback() {
            @Override
            public void onSuccess(int code, JSONObject data) {
                contentBox.removeAllViews();
                renderAiCards(data);
            }
            @Override
            public void onError(int code, String message) {
                contentBox.removeAllViews();
                contentBox.addView(Ui.title(AdminActivity.this, "⚠️ " + message, 14f));
            }
        });
    }

    private void renderAiCards(JSONObject status) {
        boolean hasKey = status.optBoolean("key_configured", false);
        JSONObject cfg = status.optJSONObject("settings");
        if (cfg == null) cfg = new JSONObject();

        // Card 1: AI Status & Moderation Settings
        LinearLayout modCard = Ui.card(this);
        modCard.addView(Ui.title(this, "🤖 إعدادات الرقابة الذكية (OpenRouter Free)", 15.5f));
        modCard.addView(Ui.sub(this, hasKey ? "✅ مفتاح OPENROUTER_API_KEY مفعّل في السيرفر" : "⚠️ مفتاح OPENROUTER_API_KEY غير مضبوط في متغيرات Render (تعمل الحماية القاموسية التلقائية حالياً)", 12.5f));

        final CheckBox cbMod = new CheckBox(this);
        cbMod.setText("تفعيل فحص ومنع السب والكلام البذيء تلقائياً");
        cbMod.setTextColor(Ui.textPrimary(this));
        cbMod.setChecked(cfg.optBoolean("moderation_enabled", true));
        modCard.addView(cbMod);

        final EditText etModel = Ui.input(this, "النموذج المجاني (مثال: openrouter/free)", false, false);
        etModel.setText(cfg.optString("model", "openrouter/free"));
        modCard.addView(etModel);

        Button saveCfg = Ui.primaryButton(this, "💾 حفظ إعدادات الذكاء الاصطناعي");
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(this, 40));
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
                            Ui.toast(AdminActivity.this, "تم حفظ إعدادات الذكاء الاصطناعي!");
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

        Button scanBtn = Ui.outlineButton(this, "🛡️ فحص منشورات وتعليقات الموقع الحالية");
        LinearLayout.LayoutParams sclp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(this, 38));
        sclp.topMargin = Ui.dp(this, 6);
        scanBtn.setLayoutParams(sclp);
        scanBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                ApiClient.post(AdminActivity.this, "/api/admin/ai/scan-existing", new JSONObject(), new ApiClient.Callback() {
                    @Override
                    public void onSuccess(int code, JSONObject res) {
                        Ui.toast(AdminActivity.this, "اكتمل الفحص! المخالفات المكتشفة: " + res.optInt("flagged_count", 0));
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

        // Card 2: AI Post / Batch Posts Generator
        LinearLayout postGen = Ui.card(this);
        postGen.addView(Ui.title(this, "✍️ توليد ونشر منشورات بالذكاء الاصطناعي", 15.5f));
        final EditText etTopic = Ui.input(this, "موضوع المنشورات (مثال: السياحة في سطيف وعين الفوارة)", false, true);
        postGen.addView(etTopic);

        final EditText etCount = Ui.input(this, "عدد المنشورات (1 إلى 10)", false, false);
        etCount.setText("3");
        LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        clp.topMargin = Ui.dp(this, 8);
        etCount.setLayoutParams(clp);
        postGen.addView(etCount);

        final Button btnGenPosts = Ui.goldButton(this, "✨ توليد ونشر المنشورات الآن");
        LinearLayout.LayoutParams glp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(this, 42));
        glp.topMargin = Ui.dp(this, 8);
        btnGenPosts.setLayoutParams(glp);
        btnGenPosts.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                String topic = etTopic.getText().toString().trim();
                if (topic.length() < 2) {
                    Ui.toast(AdminActivity.this, "أدخل موضوع المنشورات أولاً.");
                    return;
                }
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
                    btnGenPosts.setText("⏳ جاري التوليد والنشر...");
                    ApiClient.post(AdminActivity.this, "/api/admin/ai/generate-posts", b, new ApiClient.Callback() {
                        @Override
                        public void onSuccess(int code, JSONObject res) {
                            btnGenPosts.setEnabled(true);
                            btnGenPosts.setText("✨ توليد ونشر المنشورات الآن");
                            Ui.toast(AdminActivity.this, "تم توليد ونشر المنشورات بنجاح!");
                            etTopic.setText("");
                        }
                        @Override
                        public void onError(int code, String message) {
                            btnGenPosts.setEnabled(true);
                            btnGenPosts.setText("✨ توليد ونشر المنشورات الآن");
                            Ui.toast(AdminActivity.this, message);
                        }
                    });
                } catch (Exception ignored) {}
            }
        });
        postGen.addView(btnGenPosts);
        contentBox.addView(postGen);

        // Card 3: AI Group + Starter Posts Generator
        LinearLayout grpGen = Ui.card(this);
        grpGen.addView(Ui.title(this, "🏛️ إنشاء مجموعات ذكية مع منشورات افتتاحية", 15.5f));
        final EditText etGrpTopic = Ui.input(this, "مجال المجموعات (مثال: طلاب جامعة فرحات عباس سطيف)", false, true);
        grpGen.addView(etGrpTopic);

        final EditText etGrpCount = Ui.input(this, "عدد المجموعات (1 إلى 5)", false, false);
        etGrpCount.setText("1");
        LinearLayout.LayoutParams gclp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        gclp.topMargin = Ui.dp(this, 8);
        etGrpCount.setLayoutParams(gclp);
        grpGen.addView(etGrpCount);

        final Button btnGenGroups = Ui.primaryButton(this, "🏛️ إنشاء المجموعات بالذكاء الاصطناعي");
        LinearLayout.LayoutParams gblp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(this, 42));
        gblp.topMargin = Ui.dp(this, 8);
        btnGenGroups.setLayoutParams(gblp);
        btnGenGroups.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                String topic = etGrpTopic.getText().toString().trim();
                if (topic.length() < 2) {
                    Ui.toast(AdminActivity.this, "أدخل مجال المجموعة أولاً.");
                    return;
                }
                int cnt = 1;
                try { cnt = Integer.parseInt(etGrpCount.getText().toString().trim()); } catch (Exception ignored) {}
                if (cnt < 1) cnt = 1;
                if (cnt > 5) cnt = 5;

                try {
                    JSONObject b = new JSONObject();
                    b.put("topic", topic);
                    b.put("count", cnt);
                    b.put("privacy", "public");
                    b.put("with_starter_posts", true);
                    btnGenGroups.setEnabled(false);
                    btnGenGroups.setText("⏳ جاري الإنشاء...");
                    ApiClient.post(AdminActivity.this, "/api/admin/ai/generate-groups", b, new ApiClient.Callback() {
                        @Override
                        public void onSuccess(int code, JSONObject res) {
                            btnGenGroups.setEnabled(true);
                            btnGenGroups.setText("🏛️ إنشاء المجموعات بالذكاء الاصطناعي");
                            Ui.toast(AdminActivity.this, "تم إنشاء المجموعات ومنشوراتها بنجاح!");
                            etGrpTopic.setText("");
                        }
                        @Override
                        public void onError(int code, String message) {
                            btnGenGroups.setEnabled(true);
                            btnGenGroups.setText("🏛️ إنشاء المجموعات بالذكاء الاصطناعي");
                            Ui.toast(AdminActivity.this, message);
                        }
                    });
                } catch (Exception ignored) {}
            }
        });
        grpGen.addView(btnGenGroups);
        contentBox.addView(grpGen);
    }

    private void loadModeration() {
        contentBox.removeAllViews();
        contentBox.addView(Ui.sub(this, "⏳ جاري جلب البلاغات والأعضاء...", 13.5f));

        ApiClient.get(this, "/api/admin/reports", new ApiClient.Callback() {
            @Override
            public void onSuccess(int code, JSONObject repData) {
                contentBox.removeAllViews();
                JSONArray reps = repData.optJSONArray("reports");
                LinearLayout repCard = Ui.card(AdminActivity.this);
                repCard.addView(Ui.title(AdminActivity.this, "⚖️ البلاغات المفتوحة (" + (reps != null ? reps.length() : 0) + ")", 15.5f));
                if (reps == null || reps.length() == 0) {
                    repCard.addView(Ui.sub(AdminActivity.this, "✅ لا توجد بلاغات معلقة حالياً.", 13f));
                } else {
                    for (int i = 0; i < reps.length(); i++) {
                        final JSONObject r = reps.optJSONObject(i);
                        if (r == null || !"open".equals(r.optString("status", "open"))) continue;
                        final int rid = r.optInt("id");

                        LinearLayout row = new LinearLayout(AdminActivity.this);
                        row.setOrientation(LinearLayout.VERTICAL);
                        row.setPadding(0, Ui.dp(AdminActivity.this, 8), 0, Ui.dp(AdminActivity.this, 8));
                        row.addView(Ui.title(AdminActivity.this, "🚩 " + r.optString("reason", "بلاغ"), 13.5f));

                        LinearLayout act = new LinearLayout(AdminActivity.this);
                        act.setOrientation(LinearLayout.HORIZONTAL);
                        Button delTarget = Ui.dangerButton(AdminActivity.this, "🗑️ حذف المحتوى");
                        delTarget.setOnClickListener(new View.OnClickListener() {
                            @Override
                            public void onClick(View v) {
                                resolveReport(rid, "delete_target");
                            }
                        });
                        act.addView(delTarget);

                        Button dismiss = Ui.outlineButton(AdminActivity.this, "تجاهل البلاغ");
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
                contentBox.addView(Ui.title(AdminActivity.this, "⚠️ " + message, 14f));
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
                    Ui.toast(AdminActivity.this, "تمت معالجة البلاغ.");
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
                uCard.addView(Ui.title(AdminActivity.this, "👥 إدارة الأعضاء (" + (users != null ? users.length() : 0) + ")", 15.5f));
                if (users != null) {
                    for (int i = 0; i < Math.min(users.length(), 30); i++) {
                        final JSONObject u = users.optJSONObject(i);
                        if (u == null) continue;
                        final int uid = u.optInt("id");
                        final boolean banned = u.optBoolean("is_banned", false);

                        LinearLayout row = new LinearLayout(AdminActivity.this);
                        row.setOrientation(LinearLayout.HORIZONTAL);
                        row.setGravity(Gravity.CENTER_VERTICAL);
                        row.setPadding(0, Ui.dp(AdminActivity.this, 6), 0, Ui.dp(AdminActivity.this, 6));

                        TextView tv = Ui.title(AdminActivity.this, u.optString("name", "") + " (" + u.optString("role", "member") + ")", 13f);
                        tv.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                        row.addView(tv);

                        Button bBtn = banned ? Ui.primaryButton(AdminActivity.this, "فك الحظر") : Ui.dangerButton(AdminActivity.this, "حظر");
                        bBtn.setOnClickListener(new View.OnClickListener() {
                            @Override
                            public void onClick(View v) {
                                try {
                                    JSONObject p = new JSONObject();
                                    p.put("is_banned", !banned);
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
