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
                Ui.toast(this, Lang.t(this,
                    "تم ربط السيرفر تلقائياً: " + ApiClient.getServerUrl(this),
                    "Serveur lié : " + ApiClient.getServerUrl(this),
                    "Server linked: " + ApiClient.getServerUrl(this)));
            }
        }
    }

    private void goMain() {
        startActivity(new Intent(this, MainActivity.class));
        finish();
    }

    private void renderUi() {
        Lang.applyDirection(this);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Ui.bgPage(this));
        root.addView(Ui.algeriaRibbon(this));

        // Top Bar with Language & Dark Mode Switcher
        LinearLayout topBar = new LinearLayout(this);
        topBar.setOrientation(LinearLayout.HORIZONTAL);
        topBar.setGravity(Gravity.CENTER_VERTICAL);
        topBar.setBackgroundColor(Ui.EMERALD);
        int tp = Ui.dp(this, 10);
        topBar.setPadding(tp, Ui.dp(this, 8), tp, Ui.dp(this, 8));

        TextView brandTv = new TextView(this);
        brandTv.setText("SETIFBOOK 🇩🇿");
        brandTv.setTextColor(0xFFFFFFFF);
        brandTv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f);
        brandTv.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
        brandTv.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        topBar.addView(brandTv);

        Button langBtn = Ui.goldButton(this, Lang.badgeLabel(this));
        LinearLayout.LayoutParams lglp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lglp.setMarginEnd(Ui.dp(this, 6));
        langBtn.setLayoutParams(lglp);
        langBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Lang.showPicker(AuthActivity.this, new Runnable() {
                    @Override
                    public void run() {
                        renderUi();
                    }
                });
            }
        });
        topBar.addView(langBtn);

        Button darkBtn = Ui.outlineButton(this, ApiClient.isDark(this) ? "☀️" : "🌙");
        darkBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                ApiClient.toggleDark(AuthActivity.this);
                renderUi();
            }
        });
        topBar.addView(darkBtn);
        root.addView(topBar);

        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        LinearLayout content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setGravity(Gravity.CENTER_HORIZONTAL);
        int p = Ui.dp(this, 16);
        content.setPadding(p, Ui.dp(this, 18), p, p);

        // Hero Banner Card
        LinearLayout hero = new LinearLayout(this);
        hero.setOrientation(LinearLayout.VERTICAL);
        hero.setGravity(Gravity.CENTER_HORIZONTAL);
        hero.setBackground(Ui.roundedShape(Ui.EMERALD, Ui.EMERALD_DARK, Ui.dp(this, 1), Ui.dp(this, 20)));
        hero.setPadding(p, Ui.dp(this, 18), p, Ui.dp(this, 18));
        LinearLayout.LayoutParams hlp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        hlp.bottomMargin = Ui.dp(this, 14);
        hero.setLayoutParams(hlp);

        ImageView logo = new ImageView(this);
        logo.setImageResource(R.mipmap.ic_launcher);
        int ls = Ui.dp(this, 64);
        LinearLayout.LayoutParams llp = new LinearLayout.LayoutParams(ls, ls);
        llp.bottomMargin = Ui.dp(this, 8);
        logo.setLayoutParams(llp);
        hero.addView(logo);

        TextView appTitle = new TextView(this);
        appTitle.setText("SETIFBOOK Lite 🇩🇿");
        appTitle.setTextColor(0xFFFFFFFF);
        appTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 22);
        appTitle.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
        hero.addView(appTitle);

        TextView appSub = new TextView(this);
        appSub.setText(Lang.t(this,
            "التطبيق الرسمي الأصلي لمنصة سطيف 19 والجزائر\nشبكة اجتماعية + مسنجر فوري",
            "Application Android Native officielle — Sétif 19 & Algérie\nRéseau social + Messenger instantané",
            "Official Native Android App — Sétif 19 & Algeria\nSocial Network + Instant Messenger"));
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

        LinearLayout tabRow = new LinearLayout(this);
        tabRow.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams trLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        trLp.bottomMargin = Ui.dp(this, 14);
        tabRow.setLayoutParams(trLp);

        String loginLabel = Lang.t(this, "🔑 تسجيل الدخول", "🔑 Connexion", "🔑 Sign In");
        String regLabel = Lang.t(this, "✨ حساب جديد", "✨ Inscription", "✨ Register");

        Button tabLogin = registerMode ? Ui.outlineButton(this, loginLabel) : Ui.primaryButton(this, loginLabel);
        LinearLayout.LayoutParams tl1 = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        tl1.setMarginEnd(Ui.dp(this, 6));
        tabLogin.setLayoutParams(tl1);
        tabLogin.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                registerMode = false;
                renderUi();
            }
        });

        Button tabReg = registerMode ? Ui.primaryButton(this, regLabel) : Ui.outlineButton(this, regLabel);
        tabReg.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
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
            formCard.addView(fieldLabel(Lang.t(this, "الاسم الكامل", "Nom complet", "Full Name")));
            etName = Ui.input(this, Lang.t(this, "مثال: محمد سطيف", "Ex : Mohamed Sétif", "e.g. Mohamed Setif"), false, false);
            addSpaced(formCard, etName);
        }

        formCard.addView(fieldLabel(Lang.t(this, "البريد الإلكتروني", "Adresse e-mail", "Email Address")));
        etEmail = Ui.input(this, "name@example.com", false, false);
        addSpaced(formCard, etEmail);

        formCard.addView(fieldLabel(Lang.t(this, "كلمة المرور", "Mot de passe", "Password")));
        etPassword = Ui.input(this, registerMode ? Lang.t(this, "8 أحرف على الأقل", "8 caractères min.", "Min 8 characters") : "••••••••", true, false);
        addSpaced(formCard, etPassword);

        final String submitLabel = registerMode
            ? Lang.t(this, "🚀 إنشاء الحساب والدخول", "🚀 Créer mon compte", "🚀 Create Account")
            : Lang.t(this, "🚀 دخول إلى SETIFBOOK", "🚀 Se connecter", "🚀 Sign In");

        btnSubmit = Ui.primaryButton(this, submitLabel);
        btnSubmit.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        btnSubmit.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                submitAuth(submitLabel);
            }
        });
        formCard.addView(btnSubmit);

        TextView toggleServer = Ui.sub(this, Lang.t(this,
            "🟢 متصل تلقائياً بـ: " + ApiClient.getServerUrl(this),
            "🟢 Connecté automatiquement à : " + ApiClient.getServerUrl(this),
            "🟢 Auto-connected to: " + ApiClient.getServerUrl(this)), 11.5f);
        toggleServer.setTextColor(ApiClient.isDark(this) ? 0xFF34D399 : Ui.EMERALD);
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
            etServer = Ui.input(this, "https://algeriabook.onrender.com", false, false);
            etServer.setText(ApiClient.getServerUrl(this));
            addSpaced(formCard, etServer);

            Button saveSrv = Ui.goldButton(this, Lang.t(this, "💾 حفظ رابط السيرفر", "💾 Enregistrer le serveur", "💾 Save Server URL"));
            saveSrv.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
            saveSrv.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    String s = etServer.getText().toString().trim();
                    if (s.length() > 0) {
                        ApiClient.setServerUrl(AuthActivity.this, s);
                        serverPanelOpen = false;
                        Ui.toast(AuthActivity.this, Lang.t(AuthActivity.this, "تم حفظ رابط السيرفر!", "Serveur enregistré !", "Server URL saved!"));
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
        devCard.addView(Ui.title(this, Lang.t(this, "💻 تطوير وإشراف تقني", "💻 Développement & Supervision", "💻 Developed & Supervised By"), 13f));
        TextView devName = Ui.sub(this, "د. محمد سعودي — Dr Saoudi Mohamed", 13f);
        devName.setGravity(Gravity.CENTER);
        devCard.addView(devName);
        Button callBtn = Ui.outlineButton(this, "📞 +213657348908");
        LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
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

    private void submitAuth(final String restoreLabel) {
        tvError.setVisibility(View.GONE);
        if (etServer != null && etServer.getText().toString().trim().length() > 0) {
            ApiClient.setServerUrl(this, etServer.getText().toString().trim());
        }

        String email = etEmail.getText().toString().trim();
        String pass = etPassword.getText().toString();
        String name = (registerMode && etName != null) ? etName.getText().toString().trim() : "";

        if (registerMode && name.length() < 2) {
            showError(Lang.t(this, "يرجى إدخال الاسم الكامل.", "Veuillez saisir votre nom complet.", "Please enter your full name."));
            return;
        }
        if (email.length() < 4 || !email.contains("@")) {
            showError(Lang.t(this, "يرجى إدخال بريد إلكتروني صحيح.", "Veuillez saisir un e-mail valide.", "Please enter a valid email."));
            return;
        }
        int minLen = registerMode ? 8 : 6;
        if (pass.length() < minLen) {
            showError(Lang.t(this,
                "كلمة المرور يجب أن تكون " + minLen + " أحرف على الأقل.",
                "Le mot de passe doit contenir au moins " + minLen + " caractères.",
                "Password must be at least " + minLen + " characters."));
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
            btnSubmit.setText(Lang.t(this, "⏳ جاري الاتصال...", "⏳ Connexion...", "⏳ Connecting..."));

            String endpoint = registerMode ? "/api/mobile/register" : "/api/mobile/login";
            ApiClient.post(this, endpoint, payload, new ApiClient.Callback() {
                @Override
                public void onSuccess(int code, JSONObject data) {
                    String token = data.optString("token", "");
                    JSONObject user = data.optJSONObject("user");
                    if (token.length() == 0) {
                        btnSubmit.setEnabled(true);
                        btnSubmit.setText(restoreLabel);
                        showError(Lang.t(AuthActivity.this,
                            "لم يُرجع السيرفر رمز الجلسة. تحقق من رابط السيرفر.",
                            "Jeton de session manquant. Vérifiez l'URL du serveur.",
                            "Missing session token. Verify server URL."));
                        return;
                    }
                    ApiClient.saveSession(AuthActivity.this, token, user);
                    Ui.toast(AuthActivity.this, Lang.t(AuthActivity.this,
                        "مرحباً بك في SETIFBOOK 🇩🇿",
                        "Bienvenue sur SETIFBOOK 🇩🇿",
                        "Welcome to SETIFBOOK 🇩🇿"));
                    goMain();
                }

                @Override
                public void onError(int code, String message) {
                    btnSubmit.setEnabled(true);
                    btnSubmit.setText(restoreLabel);
                    if (code == 0) {
                        serverPanelOpen = true;
                        renderUi();
                    }
                    showError(message);
                }
            });
        } catch (Exception e) {
            showError("Error");
        }
    }
}
