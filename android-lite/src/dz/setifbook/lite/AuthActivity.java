package dz.setifbook.lite;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import org.json.JSONObject;

public class AuthActivity extends Activity {
    private boolean registerMode = false;
    private boolean serverPanelOpen = false;
    private String selectedProfession = "other";
    private String selectedSpecialty = "medecine_generale";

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

        boolean forceAuth = getIntent() != null && getIntent().getBooleanExtra("force_auth", false);
        if (ApiClient.isLoggedIn(this) || (!forceAuth && ApiClient.isGuest(this))) {
            goMain(0);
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
        if (ApiClient.isLoggedIn(this)) {
            goMain(0);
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

    private void goMain(int openTab) {
        Intent i = new Intent(this, MainActivity.class);
        i.putExtra("open_tab", openTab);
        startActivity(i);
        finish();
    }

    private void renderUi() {
        Lang.applyDirection(this);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Ui.bgPage(this));

        Button langBtn = Ui.topActionChip(this, Lang.badgeLabel(this), false);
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

        Button darkBtn = Ui.topActionChip(this, ApiClient.isDark(this) ? "☀️" : "🌙", false);
        darkBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                ApiClient.toggleDark(AuthActivity.this);
                renderUi();
            }
        });

        root.addView(Ui.cleanTopBar(this, "SETIFBOOK 🇩🇿", null, new View[]{langBtn, darkBtn}, (TextView[]) null));

        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        LinearLayout content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        int p = Ui.dp(this, 14);
        content.setPadding(p, p, p, p);

        // Clean Compact Welcome Card (No bloated green header!)
        LinearLayout introCard = Ui.card(this);
        introCard.addView(Ui.title(this, Lang.t(this,
            "مرحباً بك في SETIFBOOK سطيف والجزائر 🇩🇿",
            "Bienvenue sur SETIFBOOK Algérie 🇩🇿",
            "Welcome to SETIFBOOK Algeria 🇩🇿"), 16f));
        introCard.addView(Ui.sub(this, Lang.t(this,
            "التواصل الاجتماعي، الفضاء الطبي الموثق، والمجتمعات — تصفح كزائر أو سجل حسابك",
            "Réseau social, Portail Médical IA en français & Communautés",
            "Social platform, French AI Medical Portal & Communities"), 12.5f));

        // Prominent Guest Browsing Row (Without Registration!)
        LinearLayout guestRow = new LinearLayout(this);
        guestRow.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams grLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        grLp.topMargin = Ui.dp(this, 10);
        guestRow.setLayoutParams(grLp);

        Button btnGuestHome = Ui.outlineButton(this, Lang.t(this, "👁️ تصفح كزائر", "👁️ Visiteur", "👁️ Guest Browse"));
        LinearLayout.LayoutParams ghLp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        ghLp.setMarginEnd(Ui.dp(this, 6));
        btnGuestHome.setLayoutParams(ghLp);
        btnGuestHome.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                ApiClient.enterGuestMode(AuthActivity.this);
                goMain(0);
            }
        });

        Button btnGuestMed = Ui.goldButton(this, Lang.t(this, "🩺 الفضاء الطبي", "🩺 Portail Médical", "🩺 Medical Portal"));
        btnGuestMed.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        btnGuestMed.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                ApiClient.enterGuestMode(AuthActivity.this);
                goMain(3);
            }
        });

        guestRow.addView(btnGuestHome);
        guestRow.addView(btnGuestMed);
        introCard.addView(guestRow);
        content.addView(introCard);

        // Login / Register Switch + Form Card
        LinearLayout formCard = Ui.card(this);

        LinearLayout modeTabs = new LinearLayout(this);
        modeTabs.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams mtLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        mtLp.bottomMargin = Ui.dp(this, 12);
        modeTabs.setLayoutParams(mtLp);

        Button tabLogin = !registerMode
            ? Ui.primaryButton(this, Lang.t(this, "🔑 تسجيل الدخول", "🔑 Connexion", "🔑 Sign In"))
            : Ui.outlineButton(this, Lang.t(this, "🔑 تسجيل الدخول", "🔑 Connexion", "🔑 Sign In"));
        LinearLayout.LayoutParams t1 = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        t1.setMarginEnd(Ui.dp(this, 6));
        tabLogin.setLayoutParams(t1);
        tabLogin.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                registerMode = false;
                renderUi();
            }
        });

        Button tabReg = registerMode
            ? Ui.primaryButton(this, Lang.t(this, "✨ حساب جديد", "✨ Inscription", "✨ Register"))
            : Ui.outlineButton(this, Lang.t(this, "✨ حساب جديد", "✨ Inscription", "✨ Register"));
        tabReg.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        tabReg.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                registerMode = true;
                renderUi();
            }
        });
        modeTabs.addView(tabLogin);
        modeTabs.addView(tabReg);
        formCard.addView(modeTabs);

        tvError = Ui.title(this, "", 12.5f);
        tvError.setTextColor(Ui.CRIMSON);
        tvError.setVisibility(View.GONE);
        addSpaced(formCard, tvError);

        if (registerMode) {
            formCard.addView(fieldLabel(Lang.t(this, "الاسم الكامل", "Nom complet", "Full Name")));
            etName = Ui.input(this, Lang.t(this, "مثال: د. محمد سعودي", "Ex: Dr Mohamed Saoudi", "e.g. Dr Mohamed Saoudi"), false, false);
            addSpaced(formCard, etName);

            formCard.addView(fieldLabel(Lang.t(this, "🩺 المهنة (خدمة النشر الطبي الذكي تُمنح للأطباء فقط)", "🩺 Profession (IA Médicale réservée aux médecins)", "🩺 Profession (Medical AI for Doctors only)")));
            final Button btnProf = Ui.outlineButton(this, MedicalCatalog.professionLabel(this, selectedProfession));
            btnProf.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    MedicalCatalog.pickProfession(AuthActivity.this, new MedicalCatalog.SlugCallback() {
                        @Override
                        public void onPicked(String slug) {
                            selectedProfession = slug;
                            renderUi();
                        }
                    });
                }
            });
            addSpaced(formCard, btnProf);

            if ("doctor".equals(selectedProfession)) {
                formCard.addView(fieldLabel(Lang.t(this, "🔬 الاختصاص الطبي", "🔬 Spécialité médicale", "🔬 Medical Specialty")));
                Button btnSpec = Ui.outlineButton(this, MedicalCatalog.specialtyLabel(this, selectedSpecialty));
                btnSpec.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        MedicalCatalog.pickSpecialty(AuthActivity.this, new MedicalCatalog.SlugCallback() {
                            @Override
                            public void onPicked(String slug) {
                                selectedSpecialty = slug;
                                renderUi();
                            }
                        });
                    }
                });
                addSpaced(formCard, btnSpec);
            }
        }

        formCard.addView(fieldLabel(Lang.t(this, "البريد الإلكتروني", "Adresse e-mail", "Email Address")));
        etEmail = Ui.input(this, "name@example.com", false, false);
        addSpaced(formCard, etEmail);

        formCard.addView(fieldLabel(Lang.t(this, "كلمة المرور", "Mot de passe", "Password")));
        etPassword = Ui.input(this, "••••••••", true, false);
        addSpaced(formCard, etPassword);

        final String submitLabel = registerMode
            ? Lang.t(this, "🚀 إنشاء الحساب والدخول", "🚀 Créer mon compte", "🚀 Create Account")
            : Lang.t(this, "✅ تسجيل الدخول", "✅ Se connecter", "✅ Sign In");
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
        toggleServer.setPadding(0, Ui.dp(this, 10), 0, Ui.dp(this, 4));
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
        TextView devName = Ui.sub(this, "د. محمد سعودي — Dr Saoudi Mohamed", 12.5f);
        devName.setGravity(Gravity.CENTER);
        devCard.addView(devName);
        Button callBtn = Ui.outlineButton(this, "📞 +213657348908");
        LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        clp.topMargin = Ui.dp(this, 6);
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
        lp.bottomMargin = Ui.dp(this, 10);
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
            payload.put("locale", Lang.get(this));
            if (registerMode) {
                payload.put("name", name);
                payload.put("password_confirmation", pass);
                payload.put("profession", selectedProfession);
                if ("doctor".equals(selectedProfession)) {
                    payload.put("medical_specialty", selectedSpecialty);
                }
            }

            btnSubmit.setEnabled(false);
            btnSubmit.setText("⏳ " + Lang.t(this, "يرجى الانتظار...", "Veuillez patienter...", "Please wait..."));

            String endpoint = registerMode ? "/api/mobile/register" : "/api/mobile/login";
            ApiClient.post(this, endpoint, payload, new ApiClient.Callback() {
                @Override
                public void onSuccess(int code, JSONObject data) {
                    String token = data.optString("token", "");
                    JSONObject user = data.optJSONObject("user");
                    if (token.length() > 0) {
                        ApiClient.saveSession(AuthActivity.this, token, user);
                        goMain(0);
                    } else {
                        btnSubmit.setEnabled(true);
                        btnSubmit.setText(restoreLabel);
                        showError(data.optString("message", "Error"));
                    }
                }

                @Override
                public void onError(int code, String message) {
                    btnSubmit.setEnabled(true);
                    btnSubmit.setText(restoreLabel);
                    showError(message);
                }
            });
        } catch (Exception e) {
            btnSubmit.setEnabled(true);
            btnSubmit.setText(restoreLabel);
            showError(e.getMessage());
        }
    }
}
