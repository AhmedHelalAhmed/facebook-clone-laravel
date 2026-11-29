package dz.setifbook.lite;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import org.json.JSONObject;

public class AuthActivity extends Activity {
    private boolean registerMode = false;
    private boolean serverPanelOpen = false;
    private EditText etName;
    private EditText etEmail;
    private EditText etPassword;
    private EditText etServer;
    private Button btnSubmit;
    private TextView tvError;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        handleDeepLink(getIntent());

        if (ApiClient.getToken(this).length() > 0) {
            goMain();
            return;
        }

        ApiClient.autoDiscoverServer(this, new Runnable() {
            @Override
            public void run() {
                if (etServer != null) {
                    etServer.setText(ApiClient.getServerUrl(AuthActivity.this));
                }
            }
        });

        renderUi();
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        handleDeepLink(intent);
        if (ApiClient.getToken(this).length() > 0) {
            goMain();
        } else {
            renderUi();
        }
    }

    private void handleDeepLink(Intent intent) {
        if (intent == null) return;
        Uri data = intent.getData();
        if (data != null && "setifbook".equals(data.getScheme())) {
            String url = data.getQueryParameter("url");
            if (url != null && url.length() > 0) {
                ApiClient.setServerUrl(this, url);
                Ui.toast(this, "تم ربط التطبيق بالسيرفر تلقائياً: " + ApiClient.getServerUrl(this));
            }
        }
    }

    private void goMain() {
        startActivity(new Intent(this, MainActivity.class));
        finish();
    }

    private void renderUi() {
        getWindow().getDecorView().setLayoutDirection(View.LAYOUT_DIRECTION_RTL);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Ui.bgPage(this));

        root.addView(Ui.algeriaRibbon(this));

        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        LinearLayout content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setGravity(Gravity.CENTER_HORIZONTAL);
        int p = Ui.dp(this, 18);
        content.setPadding(p, Ui.dp(this, 24), p, p);

        // Hero Banner Card
        LinearLayout hero = new LinearLayout(this);
        hero.setOrientation(LinearLayout.VERTICAL);
        hero.setGravity(Gravity.CENTER_HORIZONTAL);
        hero.setBackground(Ui.roundedShape(Ui.EMERALD, Ui.EMERALD_DARK, Ui.dp(this, 1), Ui.dp(this, 20)));
        hero.setPadding(p, Ui.dp(this, 20), p, Ui.dp(this, 20));
        LinearLayout.LayoutParams hlp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        hlp.bottomMargin = Ui.dp(this, 14);
        hero.setLayoutParams(hlp);

        ImageView logo = new ImageView(this);
        logo.setImageResource(R.mipmap.ic_launcher);
        int ls = Ui.dp(this, 68);
        LinearLayout.LayoutParams llp = new LinearLayout.LayoutParams(ls, ls);
        llp.bottomMargin = Ui.dp(this, 10);
        logo.setLayoutParams(llp);
        hero.addView(logo);

        TextView appTitle = new TextView(this);
        appTitle.setText("SETIFBOOK Lite 🇩🇿");
        appTitle.setTextColor(0xFFFFFFFF);
        appTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 23);
        appTitle.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
        hero.addView(appTitle);

        TextView appSub = new TextView(this);
        appSub.setText("التطبيق الرسمي الأصلي لمنصة سطيف 19 والجزائر\nشبكة اجتماعية + مسنجر فوري (Native Android)");
        appSub.setTextColor(0xFFD1FAE5);
        appSub.setGravity(Gravity.CENTER);
        appSub.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        slp.topMargin = Ui.dp(this, 4);
        appSub.setLayoutParams(slp);
        hero.addView(appSub);

        content.addView(hero);

        // Auth Form Card
        LinearLayout formCard = Ui.card(this);

        // Mode Switcher Tabs
        LinearLayout tabRow = new LinearLayout(this);
        tabRow.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams trLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        trLp.bottomMargin = Ui.dp(this, 14);
        tabRow.setLayoutParams(trLp);

        Button tabLogin = registerMode ? Ui.outlineButton(this, "🔑 تسجيل الدخول") : Ui.primaryButton(this, "🔑 تسجيل الدخول");
        LinearLayout.LayoutParams tl1 = new LinearLayout.LayoutParams(0, Ui.dp(this, 40), 1f);
        tl1.setMarginEnd(Ui.dp(this, 6));
        tabLogin.setLayoutParams(tl1);
        tabLogin.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                registerMode = false;
                renderUi();
            }
        });

        Button tabReg = registerMode ? Ui.primaryButton(this, "✨ حساب جديد") : Ui.outlineButton(this, "✨ حساب جديد");
        tabReg.setLayoutParams(new LinearLayout.LayoutParams(0, Ui.dp(this, 40), 1f));
        tabReg.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                registerMode = true;
                renderUi();
            }
        });

        tabRow.addView(tabLogin);
        tabRow.addView(tabReg);
        formCard.addView(tabRow);

        tvError = new TextView(this);
        tvError.setVisibility(View.GONE);
        tvError.setTextColor(0xFFFFFFFF);
        tvError.setBackground(Ui.roundedShape(Ui.CRIMSON, Ui.CRIMSON, 0, Ui.dp(this, 10)));
        tvError.setPadding(Ui.dp(this, 10), Ui.dp(this, 8), Ui.dp(this, 10), Ui.dp(this, 8));
        LinearLayout.LayoutParams elp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        elp.bottomMargin = Ui.dp(this, 10);
        tvError.setLayoutParams(elp);
        formCard.addView(tvError);

        if (registerMode) {
            formCard.addView(fieldLabel("الاسم الكامل"));
            etName = Ui.input(this, "مثال: محمد سطيف", false, false);
            addSpaced(formCard, etName);
        }

        formCard.addView(fieldLabel("البريد الإلكتروني"));
        etEmail = Ui.input(this, "name@example.com", false, false);
        addSpaced(formCard, etEmail);

        formCard.addView(fieldLabel("كلمة المرور"));
        etPassword = Ui.input(this, "••••••••", true, false);
        addSpaced(formCard, etPassword);

        btnSubmit = Ui.primaryButton(this, registerMode ? "🚀 إنشاء الحساب والدخول" : "🚀 دخول إلى SETIFBOOK");
        btnSubmit.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(this, 46)));
        btnSubmit.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                submitAuth();
            }
        });
        formCard.addView(btnSubmit);

        // Collapsible Server Settings
        TextView toggleServer = Ui.sub(this, "⚙️ رابط السيرفر المتصل: " + ApiClient.getServerUrl(this) + " (اضغط للتعديل)", 11.5f);
        toggleServer.setGravity(Gravity.CENTER);
        toggleServer.setPadding(0, Ui.dp(this, 12), 0, Ui.dp(this, 4));
        toggleServer.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                serverPanelOpen = !serverPanelOpen;
                renderUi();
            }
        });
        formCard.addView(toggleServer);

        if (serverPanelOpen) {
            etServer = Ui.input(this, "https://your-site.onrender.com", false, false);
            etServer.setText(ApiClient.getServerUrl(this));
            addSpaced(formCard, etServer);

            Button saveSrv = Ui.goldButton(this, "💾 حفظ رابط السيرفر");
            saveSrv.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(this, 38)));
            saveSrv.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    String s = etServer.getText().toString().trim();
                    if (s.length() > 0) {
                        ApiClient.setServerUrl(AuthActivity.this, s);
                        serverPanelOpen = false;
                        Ui.toast(AuthActivity.this, "تم حفظ رابط السيرفر بنجاح!");
                        renderUi();
                    }
                }
            });
            formCard.addView(saveSrv);
        }

        content.addView(formCard);

        // Developer Credits Card
        LinearLayout devCard = Ui.card(this);
        devCard.setGravity(Gravity.CENTER_HORIZONTAL);
        devCard.addView(Ui.title(this, "💻 تطوير وإشراف تقني", 13f));
        TextView devName = Ui.sub(this, "د. محمد سعودي — Dr Saoudi Mohamed", 13f);
        devName.setGravity(Gravity.CENTER);
        devCard.addView(devName);
        Button callBtn = Ui.outlineButton(this, "📞 اتصال / واتساب: +213657348908");
        LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, Ui.dp(this, 36));
        clp.topMargin = Ui.dp(this, 8);
        callBtn.setLayoutParams(clp);
        callBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startActivity(new Intent(Intent.ACTION_DIAL, Uri.parse("tel:+213657348908")));
            }
        });
        devCard.addView(callBtn);
        content.addView(devCard);

        scroll.addView(content);
        root.addView(scroll, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        setContentView(root);
    }

    private TextView fieldLabel(String txt) {
        TextView tv = Ui.title(this, txt, 12.5f);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = Ui.dp(this, 4);
        tv.setLayoutParams(lp);
        return tv;
    }

    private void addSpaced(LinearLayout parent, View child) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = Ui.dp(this, 12);
        child.setLayoutParams(lp);
        parent.addView(child);
    }

    private void showError(String msg) {
        tvError.setText("⚠️ " + msg);
        tvError.setVisibility(View.VISIBLE);
    }

    private void submitAuth() {
        tvError.setVisibility(View.GONE);
        if (etServer != null && etServer.getText().toString().trim().length() > 0) {
            ApiClient.setServerUrl(this, etServer.getText().toString().trim());
        }

        String email = etEmail.getText().toString().trim();
        String pass = etPassword.getText().toString();
        String name = (registerMode && etName != null) ? etName.getText().toString().trim() : "";

        if (registerMode && name.length() < 2) {
            showError("يرجى إدخال الاسم الكامل.");
            return;
        }
        if (email.length() < 4 || !email.contains("@")) {
            showError("يرجى إدخال بريد إلكتروني صحيح.");
            return;
        }
        if (pass.length() < 6) {
            showError("كلمة المرور يجب أن تكون 6 أحرف على الأقل.");
            return;
        }

        try {
            JSONObject payload = new JSONObject();
            payload.put("email", email);
            payload.put("password", pass);
            if (registerMode) {
                payload.put("name", name);
                payload.put("password_confirmation", pass);
            }

            btnSubmit.setEnabled(false);
            btnSubmit.setText("⏳ جاري الاتصال...");

            String endpoint = registerMode ? "/api/mobile/register" : "/api/mobile/login";
            ApiClient.post(this, endpoint, payload, new ApiClient.Callback() {
                @Override
                public void onSuccess(int code, JSONObject data) {
                    String token = data.optString("token", "");
                    JSONObject user = data.optJSONObject("user");
                    if (token.length() == 0) {
                        btnSubmit.setEnabled(true);
                        btnSubmit.setText(registerMode ? "🚀 إنشاء الحساب والدخول" : "🚀 دخول إلى SETIFBOOK");
                        showError("لم يُرجع السيرفر رمز الجلسة. تحقق من رابط السيرفر.");
                        return;
                    }
                    ApiClient.saveSession(AuthActivity.this, token, user);
                    Ui.toast(AuthActivity.this, "مرحباً بك في SETIFBOOK 🇩🇿");
                    goMain();
                }

                @Override
                public void onError(int code, String message) {
                    btnSubmit.setEnabled(true);
                    btnSubmit.setText(registerMode ? "🚀 إنشاء الحساب والدخول" : "🚀 دخول إلى SETIFBOOK");
                    if (code == 0) {
                        serverPanelOpen = true;
                        renderUi();
                    }
                    showError(message);
                }
            });
        } catch (Exception e) {
            showError("خطأ في البيانات المدخلة.");
        }
    }
}
