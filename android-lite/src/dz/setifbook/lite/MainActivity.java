package dz.setifbook.lite;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.DialogInterface;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import org.json.JSONArray;
import org.json.JSONObject;

public class MainActivity extends Activity {
    private static final int REQ_FEED_PHOTO = 501;
    private static final int REQ_AVATAR_PHOTO = 502;

    private int activeTab = 0; // 0:Feed, 1:Messenger, 2:Communities, 3:Medical(FR), 4:Account/Notifs, 5:Search/Friends
    private boolean savedFeedMode = false;
    private boolean groupsSubMode = false;

    private LinearLayout pageBody;
    private Button[] navBtns = new Button[5];
    private Button btnAdminTop;

    private String pendingFeedImage = null;
    private TextView feedPhotoBadge = null;

    private int unreadMessages = 0;
    private int unreadNotifs = 0;
    private int prevNotifiedUnread = 0;

    private final Handler syncHandler = new Handler(Looper.getMainLooper());
    private boolean resumed = false;

    private final Runnable liveSyncRunnable = new Runnable() {
        @Override
        public void run() {
            if (!resumed) return;
            if (ApiClient.isLoggedIn(MainActivity.this)) {
                syncMeSilently();
                if (activeTab == 1) {
                    loadMessengerTab(true);
                }
            }
            syncHandler.postDelayed(this, 12000);
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        // Ensure https://algeriabook.onrender.com is embedded & auto-activated immediately
        ApiClient.getServerUrl(this);
        if (!ApiClient.isLoggedIn(this)) {
            ApiClient.enterGuestMode(this);
        } else if (Build.VERSION.SDK_INT >= 33) {
            try {
                requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"}, 101);
            } catch (Exception ignored) {}
        }
        activeTab = getIntent().getIntExtra("open_tab", 0);
        buildMainShell();
        if (ApiClient.isLoggedIn(this)) {
            syncMeSilently();
        }
        selectTab(activeTab);
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        if (intent != null && intent.hasExtra("open_tab")) {
            selectTab(intent.getIntExtra("open_tab", 0));
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        resumed = true;
        syncHandler.removeCallbacks(liveSyncRunnable);
        syncHandler.postDelayed(liveSyncRunnable, 12000);
    }

    @Override
    protected void onPause() {
        super.onPause();
        resumed = false;
        syncHandler.removeCallbacks(liveSyncRunnable);
    }

    private void goAuth() {
        Intent in = new Intent(this, AuthActivity.class);
        in.putExtra("force_auth", true);
        startActivity(in);
    }

    private void buildMainShell() {
        Lang.applyDirection(this);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Ui.bgPage(this));

        boolean loggedIn = ApiClient.isLoggedIn(this);
        JSONObject cachedUser = ApiClient.getCachedUser(this);

        // Compact Top Action Chips (setMinWidth(0) — zero header inflation!)
        Button searchChip = Ui.topActionChip(this, "🔍", activeTab == 5);
        searchChip.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                selectTab(5);
            }
        });

        btnAdminTop = Ui.topActionChip(this, "👑", true);
        btnAdminTop.setVisibility(loggedIn && cachedUser.optBoolean("is_super_admin", false) ? View.VISIBLE : View.GONE);
        btnAdminTop.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startActivity(new Intent(MainActivity.this, AdminActivity.class));
            }
        });

        Button authChip = Ui.topActionChip(this, Lang.t(this, "🔑 دخول", "🔑 Connexion", "🔑 Login"), true);
        authChip.setVisibility(loggedIn ? View.GONE : View.VISIBLE);
        authChip.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                goAuth();
            }
        });

        Button langBtn = Ui.topActionChip(this, Lang.badgeLabel(this), false);
        langBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Lang.showPicker(MainActivity.this, new Runnable() {
                    @Override
                    public void run() {
                        buildMainShell();
                        selectTab(activeTab);
                    }
                });
            }
        });

        Button themeBtn = Ui.topActionChip(this, ApiClient.isDark(this) ? "☀️" : "🌙", false);
        themeBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                ApiClient.toggleDark(MainActivity.this);
                buildMainShell();
                selectTab(activeTab);
            }
        });

        ImageView icon = new ImageView(this);
        icon.setImageResource(R.mipmap.ic_launcher);
        root.addView(Ui.cleanTopBar(
            this,
            "SETIFBOOK",
            null,
            new View[]{searchChip, btnAdminTop, authChip, langBtn, themeBtn},
            icon
        ));

        // Main Scrollable Content Area
        ScrollView sv = new ScrollView(this);
        sv.setFillViewport(true);
        pageBody = new LinearLayout(this);
        pageBody.setOrientation(LinearLayout.VERTICAL);
        int bp = Ui.dp(this, 12);
        pageBody.setPadding(bp, bp, bp, bp);
        sv.addView(pageBody);
        root.addView(sv, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        View navDiv = new View(this);
        navDiv.setBackgroundColor(Ui.border(this));
        root.addView(navDiv, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(this, 1)));

        // Native 5-Tab Bottom Navigation Bar (setMinWidth(0) prevents clipping on narrow screens)
        LinearLayout bottomBar = new LinearLayout(this);
        bottomBar.setOrientation(LinearLayout.HORIZONTAL);
        bottomBar.setBackgroundColor(Ui.bgCard(this));
        int np = Ui.dp(this, 5);
        bottomBar.setPadding(np, np, np, np);

        for (int i = 0; i < 5; i++) {
            final int tabIdx = i;
            Button b = new Button(this);
            b.setAllCaps(false);
            b.setMinWidth(0);
            b.setMinimumWidth(0);
            b.setMinHeight(0);
            b.setMinimumHeight(0);
            b.setSingleLine(true);
            b.setTextSize(TypedValue.COMPLEX_UNIT_SP, 10.5f);
            b.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
            b.setPadding(Ui.dp(this, 2), Ui.dp(this, 7), Ui.dp(this, 2), Ui.dp(this, 7));
            LinearLayout.LayoutParams nlp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            if (i < 4) nlp.setMarginEnd(Ui.dp(this, 3));
            b.setLayoutParams(nlp);
            b.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    selectTab(tabIdx);
                }
            });
            navBtns[i] = b;
            bottomBar.addView(b);
        }

        root.addView(bottomBar);
        setContentView(root);
        refreshNavLabels();
    }

    private void refreshNavLabels() {
        boolean loggedIn = ApiClient.isLoggedIn(this);
        String msgBase = Lang.t(this, "💬 المسنجر", "💬 Msgr", "💬 Chat");
        String msgLabel = (loggedIn && unreadMessages > 0) ? (msgBase + " (" + unreadMessages + ")") : msgBase;

        String accBase = loggedIn
            ? Lang.t(this, "👤 حسابي", "👤 Compte", "👤 Me")
            : Lang.t(this, "🔑 دخول", "🔑 Entrer", "🔑 Sign in");
        String ntfLabel = (loggedIn && unreadNotifs > 0) ? (accBase + " (" + unreadNotifs + ")") : accBase;

        String[] labels = new String[]{
            Lang.t(this, "🏠 الرئيسية", "🏠 Accueil", "🏠 Feed"),
            msgLabel,
            Lang.t(this, "🏛️ مجتمعات", "🏛️ Groupes", "🏛️ Hub"),
            Lang.t(this, "🩺 الطب FR", "🩺 Médical", "🩺 Medical"),
            ntfLabel
        };
        for (int i = 0; i < 5; i++) {
            if (navBtns[i] == null) continue;
            navBtns[i].setText(labels[i]);
            if (i == activeTab) {
                navBtns[i].setTextColor(0xFFFFFFFF);
                navBtns[i].setBackground(Ui.roundedShape(Ui.EMERALD, Ui.EMERALD_DARK, 0, Ui.dp(this, 12)));
            } else {
                boolean hasAlert = loggedIn && ((i == 1 && unreadMessages > 0) || (i == 4 && unreadNotifs > 0));
                navBtns[i].setTextColor(hasAlert ? Ui.CRIMSON : Ui.textSecondary(this));
                navBtns[i].setBackground(Ui.roundedShape(Ui.bgInput(this), 0, 0, Ui.dp(this, 12)));
            }
        }
    }

    private void syncMeSilently() {
        if (!ApiClient.isLoggedIn(this)) return;
        ApiClient.get(this, "/api/me", new ApiClient.Callback() {
            @Override
            public void onSuccess(int code, JSONObject data) {
                JSONObject u = data.optJSONObject("user");
                if (u != null) {
                    ApiClient.updateCachedUser(MainActivity.this, u);
                    if (btnAdminTop != null) {
                        btnAdminTop.setVisibility(u.optBoolean("is_super_admin", false) ? View.VISIBLE : View.GONE);
                    }
                }
                JSONObject counts = data.optJSONObject("counts");
                if (counts != null) {
                    unreadMessages = counts.optInt("unread_messages", 0);
                    unreadNotifs = counts.optInt("unread_notifications", 0) + counts.optInt("pending_friend_requests", 0);
                    if (unreadMessages > prevNotifiedUnread && activeTab != 1) {
                        ApiClient.notifyNewMessage(MainActivity.this, unreadMessages);
                    }
                    prevNotifiedUnread = unreadMessages;
                    refreshNavLabels();
                }
            }

            @Override
            public void onError(int code, String message) {}
        });
    }

    private void selectTab(int idx) {
        activeTab = idx;
        refreshNavLabels();
        if (idx == 0) loadFeedTab();
        else if (idx == 1) loadMessengerTab(false);
        else if (idx == 2) loadCommunitiesTab("");
        else if (idx == 3) MedicalCatalog.renderMedicalTab(this, pageBody);
        else if (idx == 4) loadAccountAndNotificationsTab();
        else loadSearchAndFriendsTab("", "all");
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (resultCode != RESULT_OK || data == null || data.getData() == null) return;
        Uri uri = data.getData();

        if (requestCode == REQ_FEED_PHOTO) {
            String enc = ApiClient.encodeUriToDataUrl(this, uri, 960);
            if (enc != null) {
                pendingFeedImage = enc;
                if (feedPhotoBadge != null) feedPhotoBadge.setVisibility(View.VISIBLE);
            }
        } else if (requestCode == REQ_AVATAR_PHOTO) {
            String enc = ApiClient.encodeUriToDataUrl(this, uri, 450);
            if (enc != null) {
                try {
                    JSONObject p = new JSONObject();
                    p.put("avatar", enc);
                    p.put("name", ApiClient.getCachedUser(this).optString("name", "User"));
                    ApiClient.put(this, "/api/profile", p, new ApiClient.Callback() {
                        @Override
                        public void onSuccess(int code, JSONObject res) {
                            JSONObject u = res.optJSONObject("user");
                            if (u != null) ApiClient.updateCachedUser(MainActivity.this, u);
                            Ui.toast(MainActivity.this, Lang.t(MainActivity.this, "تم تحديث الصورة!", "Photo mise à jour !", "Avatar updated!"));
                            loadAccountAndNotificationsTab();
                        }
                        @Override
                        public void onError(int code, String message) {
                            Ui.toast(MainActivity.this, message);
                        }
                    });
                } catch (Exception ignored) {}
            }
        }
    }

    // ==================== TAB 0: NATIVE FEED ====================
    private void loadFeedTab() {
        pageBody.removeAllViews();
        final boolean loggedIn = ApiClient.isLoggedIn(this);
        if (!loggedIn) {
            savedFeedMode = false;
            LinearLayout guestCard = Ui.card(this);
            guestCard.addView(Ui.title(this, Lang.t(this,
                "👁️ مرحباً بك كزائر في SETIFBOOK",
                "👁️ Mode Visiteur — Navigation libre",
                "👁️ Guest Mode — Free Browsing"), 14.5f));
            guestCard.addView(Ui.sub(this, Lang.t(this,
                "تصفح المنشورات، الصفحات، الجروبات، والبوابة الطبية بدون تسجيل. التعليقات والرسائل متاحة للأعضاء المسجلين فقط.",
                "Parcourez librement les publications, pages, groupes et le portail médical. Commentaires et messages réservés aux membres.",
                "Browse posts, pages, groups, and the Medical Portal freely. Comments and messages are for signed-in members only."), 12f));

            LinearLayout gRow = new LinearLayout(this);
            gRow.setOrientation(LinearLayout.HORIZONTAL);
            LinearLayout.LayoutParams grlp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            grlp.topMargin = Ui.dp(this, 8);
            gRow.setLayoutParams(grlp);

            Button medShortcut = Ui.outlineButton(this, "🩺 " + Lang.t(this, "البوابة الطبية FR", "Portail Médical FR", "Medical Portal FR"));
            LinearLayout.LayoutParams ms1 = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            ms1.setMarginEnd(Ui.dp(this, 6));
            medShortcut.setLayoutParams(ms1);
            medShortcut.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    selectTab(3);
                }
            });

            Button joinBtn = Ui.primaryButton(this, "🔑 " + Lang.t(this, "دخول / تسجيل", "Connexion", "Sign In"));
            joinBtn.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            joinBtn.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    goAuth();
                }
            });
            gRow.addView(medShortcut);
            gRow.addView(joinBtn);
            guestCard.addView(gRow);
            pageBody.addView(guestCard);
        } else {
            LinearLayout modeBar = new LinearLayout(this);
            modeBar.setOrientation(LinearLayout.HORIZONTAL);
            LinearLayout.LayoutParams mblp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            mblp.bottomMargin = Ui.dp(this, 10);
            modeBar.setLayoutParams(mblp);

            String lblFeed = Lang.t(this, "🌍 آخر الأخبار", "🌍 Fil d'actualité", "🌍 News Feed");
            String lblSaved = Lang.t(this, "🔖 المحفوظات", "🔖 Enregistrés", "🔖 Saved");

            Button btnMainFeed = savedFeedMode ? Ui.outlineButton(this, lblFeed) : Ui.primaryButton(this, lblFeed);
            LinearLayout.LayoutParams f1 = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            f1.setMarginEnd(Ui.dp(this, 6));
            btnMainFeed.setLayoutParams(f1);
            btnMainFeed.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    savedFeedMode = false;
                    loadFeedTab();
                }
            });

            Button btnSaved = savedFeedMode ? Ui.primaryButton(this, lblSaved) : Ui.outlineButton(this, lblSaved);
            btnSaved.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            btnSaved.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    savedFeedMode = true;
                    loadFeedTab();
                }
            });

            modeBar.addView(btnMainFeed);
            modeBar.addView(btnSaved);
            pageBody.addView(modeBar);
        }

        if (loggedIn && !savedFeedMode) {
            LinearLayout composer = Ui.card(this);
            String uname = ApiClient.getCachedUser(this).optString("name", "");
            composer.addView(Ui.title(this, Lang.t(this, "✍️ انشر جديدك في سطيف والجزائر", "✍️ Publier une actualité", "✍️ Create a Post"), 14f));
            final EditText etPost = Ui.input(this, Lang.t(this,
                "بم تفكر اليوم يا " + uname + "؟",
                "Quoi de neuf, " + uname + " ?",
                "What's on your mind, " + uname + "?"), false, true);
            LinearLayout.LayoutParams elp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            elp.topMargin = Ui.dp(this, 8);
            etPost.setLayoutParams(elp);
            composer.addView(etPost);

            feedPhotoBadge = Ui.sub(this, Lang.t(this, "📷 تم إرفاق صورة — اضغط لإلغائها ✕", "📷 Photo jointe — toucher pour retirer ✕", "📷 Photo attached — tap to remove ✕"), 12f);
            feedPhotoBadge.setVisibility(pendingFeedImage != null ? View.VISIBLE : View.GONE);
            feedPhotoBadge.setPadding(0, Ui.dp(this, 6), 0, 0);
            feedPhotoBadge.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    pendingFeedImage = null;
                    feedPhotoBadge.setVisibility(View.GONE);
                }
            });
            composer.addView(feedPhotoBadge);

            LinearLayout actRow = new LinearLayout(this);
            actRow.setOrientation(LinearLayout.HORIZONTAL);
            LinearLayout.LayoutParams arLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            arLp.topMargin = Ui.dp(this, 8);
            actRow.setLayoutParams(arLp);

            Button pickPhoto = Ui.outlineButton(this, Lang.t(this, "📷 صورة", "📷 Photo", "📷 Photo"));
            LinearLayout.LayoutParams plp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            plp.setMarginEnd(Ui.dp(this, 8));
            pickPhoto.setLayoutParams(plp);
            pickPhoto.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    Intent pick = new Intent(Intent.ACTION_GET_CONTENT);
                    pick.setType("image/*");
                    startActivityForResult(Intent.createChooser(pick, "Photo"), REQ_FEED_PHOTO);
                }
            });
            actRow.addView(pickPhoto);

            final String pubLabel = Lang.t(this, "🚀 نشر الآن", "🚀 Publier", "🚀 Publish");
            final Button pubBtn = Ui.primaryButton(this, pubLabel);
            pubBtn.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            pubBtn.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    String txt = etPost.getText().toString().trim();
                    if (txt.length() == 0 && pendingFeedImage == null) {
                        return;
                    }
                    try {
                        JSONObject payload = new JSONObject();
                        payload.put("body", txt);
                        if (pendingFeedImage != null) payload.put("image", pendingFeedImage);
                        pubBtn.setEnabled(false);
                        pubBtn.setText("⏳ ...");
                        ApiClient.post(MainActivity.this, "/api/posts", payload, new ApiClient.Callback() {
                            @Override
                            public void onSuccess(int code, JSONObject data) {
                                pendingFeedImage = null;
                                Ui.toast(MainActivity.this, Lang.t(MainActivity.this, "تم النشر بنجاح!", "Publié avec succès !", "Post published!"));
                                loadFeedTab();
                            }
                            @Override
                            public void onError(int code, String message) {
                                pubBtn.setEnabled(true);
                                pubBtn.setText(pubLabel);
                                Ui.toast(MainActivity.this, message);
                            }
                        });
                    } catch (Exception ignored) {}
                }
            });
            actRow.addView(pubBtn);
            composer.addView(actRow);
            pageBody.addView(composer);
        }

        final TextView loadingTv = Ui.sub(this, Lang.t(this, "⏳ جاري جلب المنشورات...", "⏳ Chargement des publications...", "⏳ Loading posts..."), 13.5f);
        pageBody.addView(loadingTv);

        String endpoint = savedFeedMode ? "/api/feed/saved" : "/api/feed";
        ApiClient.get(this, endpoint, new ApiClient.Callback() {
            @Override
            public void onSuccess(int code, JSONObject data) {
                if (activeTab != 0) return;
                pageBody.removeView(loadingTv);
                JSONArray posts = data.optJSONArray("posts");
                if (posts == null || posts.length() == 0) {
                    LinearLayout empty = Ui.card(MainActivity.this);
                    empty.addView(Ui.title(MainActivity.this, Lang.t(MainActivity.this, "✨ لا توجد منشورات حالياً", "✨ Aucune publication", "✨ No posts yet"), 15f));
                    empty.addView(Ui.sub(MainActivity.this, Lang.t(MainActivity.this, "كن أول من ينشر في المنصة أو انضم إلى المجموعات والصفحات!", "Publiez le premier message ou rejoignez des groupes !", "Publish the first post or join groups & pages!"), 13f));
                    pageBody.addView(empty);
                    return;
                }
                for (int i = 0; i < posts.length(); i++) {
                    JSONObject p = posts.optJSONObject(i);
                    if (p != null) {
                        pageBody.addView(Ui.buildPostCard(MainActivity.this, p, new Runnable() {
                            @Override
                            public void run() {
                                loadFeedTab();
                            }
                        }));
                    }
                }
            }

            @Override
            public void onError(int code, String message) {
                if (activeTab != 0) return;
                pageBody.removeView(loadingTv);
                pageBody.addView(Ui.errorRetryCard(MainActivity.this, message, new Runnable() {
                    @Override
                    public void run() {
                        loadFeedTab();
                    }
                }));
            }
        });
    }

    // ==================== TAB 1: NATIVE MESSENGER ====================
    private void loadMessengerTab(final boolean silentRefresh) {
        if (!ApiClient.isLoggedIn(this)) {
            pageBody.removeAllViews();
            LinearLayout lockCard = Ui.card(this);
            lockCard.addView(Ui.title(this, "🔒 " + Lang.t(this,
                "المسنجر مخصص للأعضاء المسجلين فقط",
                "Messenger réservé aux membres connectés",
                "Messenger is for Signed-In Members Only"), 15.5f));
            lockCard.addView(Ui.sub(this, Lang.t(this,
                "تصفح المنشورات، الصفحات، الجروبات، والبوابة الطبية متاح للزوار بدون تسجيل، بينما الرسائل والتعليقات تتطلب تسجيل الدخول.",
                "La navigation est libre pour les visiteurs, mais les messages et commentaires nécessitent un compte.",
                "Browsing is open to guests, while messages and comments require signing in."), 13f));

            Button signBtn = Ui.primaryButton(this, "🔑 " + Lang.t(this, "تسجيل الدخول أو إنشاء حساب", "Se connecter / Créer un compte", "Sign In / Create Account"));
            LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            slp.topMargin = Ui.dp(this, 10);
            signBtn.setLayoutParams(slp);
            signBtn.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    goAuth();
                }
            });
            lockCard.addView(signBtn);
            pageBody.addView(lockCard);
            return;
        }

        if (!silentRefresh) {
            pageBody.removeAllViews();
            pageBody.addView(Ui.sub(this, Lang.t(this, "⏳ جاري تحميل المسنجر الفوري...", "⏳ Chargement de Messenger...", "⏳ Loading Messenger..."), 13.5f));
        }

        ApiClient.get(this, "/api/conversations", new ApiClient.Callback() {
            @Override
            public void onSuccess(int code, JSONObject data) {
                if (activeTab != 1) return;
                pageBody.removeAllViews();

                LinearLayout headCard = Ui.card(MainActivity.this);
                LinearLayout hRow = new LinearLayout(MainActivity.this);
                hRow.setOrientation(LinearLayout.HORIZONTAL);
                hRow.setGravity(Gravity.CENTER_VERTICAL);

                TextView hTitle = Ui.title(MainActivity.this, Lang.t(MainActivity.this, "💬 مسنجر SETIFBOOK الفوري", "💬 SETIFBOOK Messenger", "💬 SETIFBOOK Messenger"), 15.5f);
                hTitle.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                hRow.addView(hTitle);

                Button newChatBtn = Ui.goldButton(MainActivity.this, Lang.t(MainActivity.this, "➕ محادثة جديدة", "➕ Nouveau", "➕ New Chat"));
                newChatBtn.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        selectTab(5);
                    }
                });
                hRow.addView(newChatBtn);
                headCard.addView(hRow);

                JSONArray online = data.optJSONArray("online_friends");
                if (online != null && online.length() > 0) {
                    TextView onLabel = Ui.sub(MainActivity.this, "🟢 " + Lang.t(MainActivity.this, "متصلون الآن", "En ligne", "Online now") + " (" + online.length() + ")", 12f);
                    onLabel.setPadding(0, Ui.dp(MainActivity.this, 8), 0, Ui.dp(MainActivity.this, 6));
                    headCard.addView(onLabel);

                    HorizontalScrollView hsv = new HorizontalScrollView(MainActivity.this);
                    LinearLayout strip = new LinearLayout(MainActivity.this);
                    strip.setOrientation(LinearLayout.HORIZONTAL);

                    for (int i = 0; i < online.length(); i++) {
                        final JSONObject f = online.optJSONObject(i);
                        if (f == null) continue;
                        LinearLayout chip = new LinearLayout(MainActivity.this);
                        chip.setOrientation(LinearLayout.VERTICAL);
                        chip.setGravity(Gravity.CENTER_HORIZONTAL);
                        chip.setPadding(Ui.dp(MainActivity.this, 8), Ui.dp(MainActivity.this, 4), Ui.dp(MainActivity.this, 8), Ui.dp(MainActivity.this, 4));

                        ImageView av = new ImageView(MainActivity.this);
                        int s = Ui.dp(MainActivity.this, 46);
                        av.setLayoutParams(new LinearLayout.LayoutParams(s, s));
                        final String fname = f.optString("name", "");
                        ApiClient.loadImage(MainActivity.this, f.optString("avatar", ""), av, true, fname);
                        chip.addView(av);

                        TextView fn = Ui.sub(MainActivity.this, "🟢 " + fname, 11.5f);
                        chip.addView(fn);
                        chip.setOnClickListener(new View.OnClickListener() {
                            @Override
                            public void onClick(View v) {
                                startDirectChatWithUser(f.optInt("id"), fname, f.optString("avatar", ""), true);
                            }
                        });
                        strip.addView(chip);
                    }
                    hsv.addView(strip);
                    headCard.addView(hsv);
                }

                pageBody.addView(headCard);

                JSONArray convs = data.optJSONArray("conversations");
                if (convs == null || convs.length() == 0) {
                    LinearLayout empty = Ui.card(MainActivity.this);
                    empty.addView(Ui.title(MainActivity.this, Lang.t(MainActivity.this, "📭 لا توجد محادثات بعد", "📭 Aucune conversation", "📭 No conversations yet"), 15f));
                    empty.addView(Ui.sub(MainActivity.this, Lang.t(MainActivity.this,
                        "اضغط (➕ محادثة جديدة) لاختيار أي عضو ومراسلته فوراً بالرسائل والصور!",
                        "Appuyez sur (➕ Nouveau) pour discuter avec un membre !",
                        "Tap (➕ New Chat) to message any member instantly!"), 13f));
                    pageBody.addView(empty);
                    return;
                }

                for (int i = 0; i < convs.length(); i++) {
                    final JSONObject c = convs.optJSONObject(i);
                    if (c == null) continue;
                    final int cid = c.optInt("id");
                    JSONObject partner = c.optJSONObject("partner");
                    final String pName = c.optString("title", partner != null ? partner.optString("name", "Chat") : "Chat");
                    final String pAvatar = c.optString("avatar", partner != null ? partner.optString("avatar", "") : "");
                    final boolean pOnline = partner != null && partner.optBoolean("is_online", false);
                    int unread = c.optInt("unread_count", 0);
                    JSONObject lastMsg = c.optJSONObject("last_message");
                    String snippet = lastMsg != null
                        ? (lastMsg.optString("body", "").length() > 0 && !"null".equals(lastMsg.optString("body", "")) ? lastMsg.optString("body", "") : "📷 Photo")
                        : "...";

                    LinearLayout rowCard = Ui.card(MainActivity.this);
                    LinearLayout row = new LinearLayout(MainActivity.this);
                    row.setOrientation(LinearLayout.HORIZONTAL);
                    row.setGravity(Gravity.CENTER_VERTICAL);

                    ImageView av = new ImageView(MainActivity.this);
                    int s = Ui.dp(MainActivity.this, 50);
                    LinearLayout.LayoutParams alp = new LinearLayout.LayoutParams(s, s);
                    alp.setMarginEnd(Ui.dp(MainActivity.this, 10));
                    av.setLayoutParams(alp);
                    ApiClient.loadImage(MainActivity.this, pAvatar, av, true, pName);
                    row.addView(av);

                    LinearLayout col = new LinearLayout(MainActivity.this);
                    col.setOrientation(LinearLayout.VERTICAL);
                    col.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                    col.addView(Ui.title(MainActivity.this, (pOnline ? "🟢 " : "") + pName, 15f));
                    col.addView(Ui.sub(MainActivity.this, snippet, 13f));
                    row.addView(col);

                    if (unread > 0) {
                        TextView badge = new TextView(MainActivity.this);
                        badge.setText(String.valueOf(unread));
                        badge.setTextColor(0xFFFFFFFF);
                        badge.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
                        badge.setBackground(Ui.roundedShape(Ui.CRIMSON, Ui.CRIMSON, 0, Ui.dp(MainActivity.this, 14)));
                        badge.setPadding(Ui.dp(MainActivity.this, 9), Ui.dp(MainActivity.this, 4), Ui.dp(MainActivity.this, 9), Ui.dp(MainActivity.this, 4));
                        row.addView(badge);
                    }

                    rowCard.addView(row);
                    rowCard.setOnClickListener(new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            Intent chat = new Intent(MainActivity.this, ChatActivity.class);
                            chat.putExtra("conversation_id", cid);
                            chat.putExtra("partner_name", pName);
                            chat.putExtra("partner_avatar", pAvatar);
                            chat.putExtra("partner_online", pOnline);
                            startActivity(chat);
                        }
                    });
                    pageBody.addView(rowCard);
                }
            }

            @Override
            public void onError(int code, String message) {
                if (activeTab != 1 || silentRefresh) return;
                pageBody.removeAllViews();
                pageBody.addView(Ui.errorRetryCard(MainActivity.this, message, new Runnable() {
                    @Override
                    public void run() {
                        loadMessengerTab(false);
                    }
                }));
            }
        });
    }

    private void startDirectChatWithUser(int userId, final String name, final String avatar, final boolean online) {
        try {
            JSONObject p = new JSONObject();
            p.put("user_id", userId);
            ApiClient.post(this, "/api/conversations/direct", p, new ApiClient.Callback() {
                @Override
                public void onSuccess(int code, JSONObject data) {
                    JSONObject conv = data.optJSONObject("conversation");
                    int cid = conv != null ? conv.optInt("id") : data.optInt("conversation_id", 0);
                    if (cid > 0) {
                        Intent chat = new Intent(MainActivity.this, ChatActivity.class);
                        chat.putExtra("conversation_id", cid);
                        chat.putExtra("partner_name", name);
                        chat.putExtra("partner_avatar", avatar);
                        chat.putExtra("partner_online", online);
                        startActivity(chat);
                    }
                }
                @Override
                public void onError(int code, String message) {
                    Ui.toast(MainActivity.this, message);
                }
            });
        } catch (Exception ignored) {}
    }

    // ==================== TAB 2: PAGES & GROUPS ====================
    private void loadCommunitiesTab(final String searchQ) {
        pageBody.removeAllViews();

        LinearLayout sw = new LinearLayout(this);
        sw.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams swLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        swLp.bottomMargin = Ui.dp(this, 10);
        sw.setLayoutParams(swLp);

        String pgLbl = Lang.t(this, "🚩 الصفحات", "🚩 Pages", "🚩 Pages");
        String grLbl = Lang.t(this, "🏛️ المجموعات", "🏛️ Groupes", "🏛️ Groups");

        Button btnPages = !groupsSubMode ? Ui.primaryButton(this, pgLbl) : Ui.outlineButton(this, pgLbl);
        LinearLayout.LayoutParams p1 = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        p1.setMarginEnd(Ui.dp(this, 6));
        btnPages.setLayoutParams(p1);
        btnPages.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                groupsSubMode = false;
                loadCommunitiesTab("");
            }
        });

        Button btnGroups = groupsSubMode ? Ui.primaryButton(this, grLbl) : Ui.outlineButton(this, grLbl);
        btnGroups.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        btnGroups.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                groupsSubMode = true;
                loadCommunitiesTab("");
            }
        });

        sw.addView(btnPages);
        sw.addView(btnGroups);
        pageBody.addView(sw);

        LinearLayout barCard = Ui.card(this);
        LinearLayout sRow = new LinearLayout(this);
        sRow.setOrientation(LinearLayout.HORIZONTAL);
        final EditText etQ = Ui.input(this, groupsSubMode
            ? Lang.t(this, "ابحث عن مجموعة...", "Rechercher un groupe...", "Search groups...")
            : Lang.t(this, "ابحث عن صفحة...", "Rechercher une page...", "Search pages..."), false, false);
        etQ.setText(searchQ);
        LinearLayout.LayoutParams qlp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        qlp.setMarginEnd(Ui.dp(this, 6));
        etQ.setLayoutParams(qlp);
        sRow.addView(etQ);

        Button findBtn = Ui.primaryButton(this, "🔍");
        findBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                loadCommunitiesTab(etQ.getText().toString().trim());
            }
        });
        sRow.addView(findBtn);
        barCard.addView(sRow);

        if (ApiClient.isLoggedIn(this)) {
            Button createBtn = Ui.goldButton(this, groupsSubMode
                ? Lang.t(this, "➕ إنشاء مجموعة جديدة", "➕ Créer un groupe", "➕ Create Group")
                : Lang.t(this, "➕ إنشاء صفحة جديدة", "➕ Créer une page", "➕ Create Page"));
            LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            clp.topMargin = Ui.dp(this, 8);
            createBtn.setLayoutParams(clp);
            createBtn.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    if (groupsSubMode) promptCreateGroup();
                    else promptCreatePage();
                }
            });
            barCard.addView(createBtn);
        }
        pageBody.addView(barCard);

        final TextView waitTv = Ui.sub(this, Lang.t(this, "⏳ جاري التحميل...", "⏳ Chargement...", "⏳ Loading..."), 13.5f);
        pageBody.addView(waitTv);

        String path = (groupsSubMode ? "/api/groups" : "/api/pages") + (searchQ.length() > 0 ? ("?q=" + Uri.encode(searchQ)) : "");
        ApiClient.get(this, path, new ApiClient.Callback() {
            @Override
            public void onSuccess(int code, JSONObject data) {
                if (activeTab != 2) return;
                pageBody.removeView(waitTv);
                JSONArray items = data.optJSONArray(groupsSubMode ? "groups" : "pages");
                if (items == null || items.length() == 0) {
                    pageBody.addView(Ui.sub(MainActivity.this, Lang.t(MainActivity.this, "لا توجد نتائج حالياً.", "Aucun résultat.", "No results yet."), 14f));
                    return;
                }
                for (int i = 0; i < items.length(); i++) {
                    final JSONObject item = items.optJSONObject(i);
                    if (item == null) continue;
                    final int id = item.optInt("id");
                    final String name = item.optString("name", "");

                    LinearLayout c = Ui.card(MainActivity.this);
                    LinearLayout r = new LinearLayout(MainActivity.this);
                    r.setOrientation(LinearLayout.HORIZONTAL);
                    r.setGravity(Gravity.CENTER_VERTICAL);

                    ImageView av = new ImageView(MainActivity.this);
                    int s = Ui.dp(MainActivity.this, 48);
                    LinearLayout.LayoutParams alp = new LinearLayout.LayoutParams(s, s);
                    alp.setMarginEnd(Ui.dp(MainActivity.this, 10));
                    av.setLayoutParams(alp);
                    ApiClient.loadImage(MainActivity.this, item.optString("avatar", ""), av, true, name);
                    r.addView(av);

                    LinearLayout col = new LinearLayout(MainActivity.this);
                    col.setOrientation(LinearLayout.VERTICAL);
                    col.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                    col.addView(Ui.title(MainActivity.this, (groupsSubMode ? "🏛️ " : "🚩 ") + name, 15f));
                    String subTxt = groupsSubMode
                        ? (("private".equals(item.optString("privacy")) ? "🔒 " : "🌍 ") + item.optInt("members_count", 0) + " " + Lang.t(MainActivity.this, "عضو", "membres", "members"))
                        : (item.optString("category", "") + " · " + item.optInt("followers_count", 0) + " " + Lang.t(MainActivity.this, "متابع", "abonnés", "followers"));
                    col.addView(Ui.sub(MainActivity.this, subTxt, 12.5f));
                    r.addView(col);

                    Button openBtn = Ui.primaryButton(MainActivity.this, Lang.t(MainActivity.this, "فتح", "Ouvrir", "Open"));
                    openBtn.setOnClickListener(new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            Intent d = new Intent(MainActivity.this, EntityDetailActivity.class);
                            d.putExtra("mode", groupsSubMode ? "group" : "page");
                            d.putExtra("id", id);
                            startActivity(d);
                        }
                    });
                    r.addView(openBtn);
                    c.addView(r);
                    pageBody.addView(c);
                }
            }

            @Override
            public void onError(int code, String message) {
                if (activeTab != 2) return;
                pageBody.removeView(waitTv);
                pageBody.addView(Ui.errorRetryCard(MainActivity.this, message, new Runnable() {
                    @Override
                    public void run() {
                        loadCommunitiesTab(searchQ);
                    }
                }));
            }
        });
    }

    private void promptCreatePage() {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        int p = Ui.dp(this, 14);
        box.setPadding(p, p, p, p);
        final EditText etName = Ui.input(this, Lang.t(this, "اسم الصفحة", "Nom de la page", "Page Name"), false, false);
        final EditText etCat = Ui.input(this, Lang.t(this, "التصنيف", "Catégorie", "Category"), false, false);
        final EditText etDesc = Ui.input(this, Lang.t(this, "وصف الصفحة...", "Description...", "Description..."), false, true);
        box.addView(etName);
        box.addView(etCat);
        box.addView(etDesc);

        new AlertDialog.Builder(this)
            .setTitle("🚩 " + Lang.t(this, "إنشاء صفحة جديدة", "Créer une page", "Create Page"))
            .setView(box)
            .setPositiveButton(Lang.t(this, "إنشاء", "Créer", "Create"), new DialogInterface.OnClickListener() {
                @Override
                public void onClick(DialogInterface dialog, int which) {
                    try {
                        JSONObject b = new JSONObject();
                        b.put("name", etName.getText().toString().trim());
                        b.put("category", etCat.getText().toString().trim());
                        b.put("description", etDesc.getText().toString().trim());
                        ApiClient.post(MainActivity.this, "/api/pages", b, new ApiClient.Callback() {
                            @Override
                            public void onSuccess(int code, JSONObject data) {
                                loadCommunitiesTab("");
                            }
                            @Override
                            public void onError(int code, String message) {
                                Ui.toast(MainActivity.this, message);
                            }
                        });
                    } catch (Exception ignored) {}
                }
            })
            .setNegativeButton(Lang.t(this, "إلغاء", "Annuler", "Cancel"), null)
            .show();
    }

    private void promptCreateGroup() {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        int p = Ui.dp(this, 14);
        box.setPadding(p, p, p, p);
        final EditText etName = Ui.input(this, Lang.t(this, "اسم المجموعة", "Nom du groupe", "Group Name"), false, false);
        final EditText etDesc = Ui.input(this, Lang.t(this, "وصف المجموعة...", "Description...", "Description..."), false, true);
        final android.widget.CheckBox cbPrivate = new android.widget.CheckBox(this);
        cbPrivate.setText(Lang.t(this, "🔒 مجموعة خاصة", "🔒 Groupe privé", "🔒 Private Group"));
        box.addView(etName);
        box.addView(etDesc);
        box.addView(cbPrivate);

        new AlertDialog.Builder(this)
            .setTitle("🏛️ " + Lang.t(this, "إنشاء مجموعة جديدة", "Créer un groupe", "Create Group"))
            .setView(box)
            .setPositiveButton(Lang.t(this, "إنشاء", "Créer", "Create"), new DialogInterface.OnClickListener() {
                @Override
                public void onClick(DialogInterface dialog, int which) {
                    try {
                        JSONObject b = new JSONObject();
                        b.put("name", etName.getText().toString().trim());
                        b.put("description", etDesc.getText().toString().trim());
                        b.put("privacy", cbPrivate.isChecked() ? "private" : "public");
                        ApiClient.post(MainActivity.this, "/api/groups", b, new ApiClient.Callback() {
                            @Override
                            public void onSuccess(int code, JSONObject data) {
                                loadCommunitiesTab("");
                            }
                            @Override
                            public void onError(int code, String message) {
                                Ui.toast(MainActivity.this, message);
                            }
                        });
                    } catch (Exception ignored) {}
                }
            })
            .setNegativeButton(Lang.t(this, "إلغاء", "Annuler", "Cancel"), null)
            .show();
    }

    // ==================== TAB 3: SEARCH & FRIENDS ====================
    private void loadSearchAndFriendsTab(final String query, final String typeFilter) {
        pageBody.removeAllViews();

        LinearLayout searchCard = Ui.card(this);
        searchCard.addView(Ui.title(this, Lang.t(this, "🔍 البحث الشامل والأصدقاء", "🔍 Recherche & Amis", "🔍 Search & Friends"), 15.5f));

        LinearLayout sRow = new LinearLayout(this);
        sRow.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams srlp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        srlp.topMargin = Ui.dp(this, 8);
        sRow.setLayoutParams(srlp);

        final EditText etSearch = Ui.input(this, Lang.t(this, "ابحث عن صفحات، جروبات، أو أعضاء...", "Pages, groupes, membres...", "Pages, groups, people..."), false, false);
        etSearch.setText(query);
        LinearLayout.LayoutParams elp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        elp.setMarginEnd(Ui.dp(this, 6));
        etSearch.setLayoutParams(elp);
        sRow.addView(etSearch);

        Button goBtn = Ui.primaryButton(this, Lang.t(this, "بحث", "OK", "Search"));
        goBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                loadSearchAndFriendsTab(etSearch.getText().toString().trim(), typeFilter);
            }
        });
        sRow.addView(goBtn);
        searchCard.addView(sRow);
        pageBody.addView(searchCard);

        final LinearLayout resultsBox = new LinearLayout(this);
        resultsBox.setOrientation(LinearLayout.VERTICAL);
        pageBody.addView(resultsBox);

        String path = "/api/search?type=" + Uri.encode(typeFilter) + (query.length() > 0 ? ("&q=" + Uri.encode(query)) : "");
        ApiClient.get(this, path, new ApiClient.Callback() {
            @Override
            public void onSuccess(int code, JSONObject data) {
                if (activeTab != 5) return;
                renderSearchResults(resultsBox, data);
            }
            @Override
            public void onError(int code, String message) {
                if (activeTab != 5) return;
                resultsBox.addView(Ui.errorRetryCard(MainActivity.this, message, new Runnable() {
                    @Override
                    public void run() {
                        loadSearchAndFriendsTab(query, typeFilter);
                    }
                }));
            }
        });

        if (ApiClient.isLoggedIn(this)) {
            ApiClient.get(this, "/api/friends/overview", new ApiClient.Callback() {
                @Override
                public void onSuccess(int code, JSONObject data) {
                    if (activeTab != 5) return;
                    JSONArray incoming = data.optJSONArray("incoming_requests");
                    if (incoming != null && incoming.length() > 0) {
                        LinearLayout reqCard = Ui.card(MainActivity.this);
                        reqCard.addView(Ui.title(MainActivity.this, "🤝 " + Lang.t(MainActivity.this, "طلبات الصداقة", "Demandes d'amis", "Friend Requests") + " (" + incoming.length() + ")", 15f));
                        for (int i = 0; i < incoming.length(); i++) {
                            JSONObject r = incoming.optJSONObject(i);
                            if (r == null) continue;
                            final int reqId = r.optInt("id");
                            JSONObject sender = r.optJSONObject("sender");
                            String sname = sender != null ? sender.optString("name", "") : "";

                            LinearLayout row = new LinearLayout(MainActivity.this);
                            row.setOrientation(LinearLayout.HORIZONTAL);
                            row.setGravity(Gravity.CENTER_VERTICAL);
                            row.setPadding(0, Ui.dp(MainActivity.this, 6), 0, Ui.dp(MainActivity.this, 6));
                            TextView tv = Ui.title(MainActivity.this, sname, 13.5f);
                            tv.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                            row.addView(tv);

                            Button acc = Ui.primaryButton(MainActivity.this, "✓ " + Lang.t(MainActivity.this, "قبول", "Accepter", "Accept"));
                            acc.setOnClickListener(new View.OnClickListener() {
                                @Override
                                public void onClick(View v) {
                                    ApiClient.post(MainActivity.this, "/api/friends/requests/" + reqId + "/accept", new JSONObject(), new ApiClient.Callback() {
                                        @Override
                                        public void onSuccess(int code, JSONObject res) {
                                            loadSearchAndFriendsTab(query, typeFilter);
                                        }
                                        @Override public void onError(int code, String message) {}
                                    });
                                }
                            });
                            row.addView(acc);
                            reqCard.addView(row);
                        }
                        if (pageBody.getChildCount() > 1) pageBody.addView(reqCard, 1);
                        else pageBody.addView(reqCard);
                    }
                }
                @Override public void onError(int code, String message) {}
            });
        }
    }

    private void renderSearchResults(LinearLayout box, JSONObject data) {
        box.removeAllViews();
        final boolean loggedIn = ApiClient.isLoggedIn(this);
        JSONArray users = data.optJSONArray("users");
        if (users != null && users.length() > 0) {
            LinearLayout uCard = Ui.card(this);
            uCard.addView(Ui.title(this, "👥 " + Lang.t(this, "الأعضاء", "Membres", "People") + " (" + users.length() + ")", 14.5f));
            for (int i = 0; i < users.length(); i++) {
                final JSONObject u = users.optJSONObject(i);
                if (u == null) continue;
                final int uid = u.optInt("id");
                final String uname = u.optString("name", "");
                final boolean isDoc = u.optBoolean("is_doctor", false);

                LinearLayout r = new LinearLayout(this);
                r.setOrientation(LinearLayout.HORIZONTAL);
                r.setGravity(Gravity.CENTER_VERTICAL);
                r.setPadding(0, Ui.dp(this, 7), 0, Ui.dp(this, 7));

                ImageView av = new ImageView(this);
                int s = Ui.dp(this, 38);
                LinearLayout.LayoutParams alp = new LinearLayout.LayoutParams(s, s);
                alp.setMarginEnd(Ui.dp(this, 8));
                av.setLayoutParams(alp);
                ApiClient.loadImage(this, u.optString("avatar", ""), av, true, uname);
                r.addView(av);

                TextView tv = Ui.title(this, uname + (isDoc ? " 🩺" : ""), 14f);
                tv.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                tv.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        Intent d = new Intent(MainActivity.this, EntityDetailActivity.class);
                        d.putExtra("mode", "user");
                        d.putExtra("id", uid);
                        startActivity(d);
                    }
                });
                r.addView(tv);

                if (loggedIn) {
                    Button chatBtn = Ui.primaryButton(this, "💬 " + Lang.t(this, "مراسلة", "Message", "Chat"));
                    chatBtn.setOnClickListener(new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            startDirectChatWithUser(uid, uname, u.optString("avatar", ""), u.optBoolean("is_online", false));
                        }
                    });
                    r.addView(chatBtn);
                } else {
                    Button openBtn = Ui.outlineButton(this, Lang.t(this, "عرض", "Profil", "View"));
                    openBtn.setOnClickListener(new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            Intent d = new Intent(MainActivity.this, EntityDetailActivity.class);
                            d.putExtra("mode", "user");
                            d.putExtra("id", uid);
                            startActivity(d);
                        }
                    });
                    r.addView(openBtn);
                }
                uCard.addView(r);
            }
            box.addView(uCard);
        }

        JSONArray pages = data.optJSONArray("pages");
        if (pages != null && pages.length() > 0) {
            LinearLayout pCard = Ui.card(this);
            pCard.addView(Ui.title(this, "🚩 " + Lang.t(this, "الصفحات", "Pages", "Pages") + " (" + pages.length() + ")", 14.5f));
            for (int i = 0; i < pages.length(); i++) {
                final JSONObject pg = pages.optJSONObject(i);
                if (pg == null) continue;
                final int pid = pg.optInt("id");
                Button b = Ui.outlineButton(this, "🚩 " + pg.optString("name", "") + "  (" + pg.optInt("followers_count", 0) + ")");
                LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                blp.topMargin = Ui.dp(this, 6);
                b.setLayoutParams(blp);
                b.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        Intent d = new Intent(MainActivity.this, EntityDetailActivity.class);
                        d.putExtra("mode", "page");
                        d.putExtra("id", pid);
                        startActivity(d);
                    }
                });
                pCard.addView(b);
            }
            box.addView(pCard);
        }

        JSONArray groups = data.optJSONArray("groups");
        if (groups != null && groups.length() > 0) {
            LinearLayout gCard = Ui.card(this);
            gCard.addView(Ui.title(this, "🏛️ " + Lang.t(this, "المجموعات", "Groupes", "Groups") + " (" + groups.length() + ")", 14.5f));
            for (int i = 0; i < groups.length(); i++) {
                final JSONObject gr = groups.optJSONObject(i);
                if (gr == null) continue;
                final int gid = gr.optInt("id");
                Button b = Ui.outlineButton(this, "🏛️ " + gr.optString("name", "") + "  (" + gr.optInt("members_count", 0) + ")");
                LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                blp.topMargin = Ui.dp(this, 6);
                b.setLayoutParams(blp);
                b.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        Intent d = new Intent(MainActivity.this, EntityDetailActivity.class);
                        d.putExtra("mode", "group");
                        d.putExtra("id", gid);
                        startActivity(d);
                    }
                });
                gCard.addView(b);
            }
            box.addView(gCard);
        }
    }

    // ==================== TAB 4: ACCOUNT & NOTIFICATIONS ====================
    private void loadAccountAndNotificationsTab() {
        pageBody.removeAllViews();

        if (!ApiClient.isLoggedIn(this)) {
            LinearLayout guestAcc = Ui.card(this);
            guestAcc.addView(Ui.title(this, "🔑 " + Lang.t(this,
                "الدخول أو إنشاء حساب جديد",
                "Connexion ou Inscription",
                "Sign In or Create Account"), 16f));
            guestAcc.addView(Ui.sub(this, Lang.t(this,
                "سجّل حسابك للتعليق والمراسلة عبر المسنجر. إذا كنت طبيباً (🩺 طبيب / Médecin) ستحصل تلقائياً على خدمة النشر الطبي بالذكاء الاصطناعي بالفرنسية.",
                "Inscrivez-vous pour commenter et utiliser Messenger. Les médecins (🩺 Médecin) accèdent au Studio Médical IA en français.",
                "Sign up to comment and use Messenger. Doctors (🩺 Doctor) unlock the French AI Medical Publishing Studio."), 12.5f));

            Button loginBtn = Ui.primaryButton(this, "🔑 " + Lang.t(this, "تسجيل الدخول / إنشاء حساب", "Se connecter / S'inscrire", "Sign In / Register"));
            LinearLayout.LayoutParams lbp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lbp.topMargin = Ui.dp(this, 10);
            loginBtn.setLayoutParams(lbp);
            loginBtn.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    goAuth();
                }
            });
            guestAcc.addView(loginBtn);

            Button langRow = Ui.outlineButton(this, Lang.t(this, "🌐 تغيير اللغة (العربية / FR / EN)", "🌐 Changer la langue (AR / FR / EN)", "🌐 Change Language (AR / FR / EN)"));
            LinearLayout.LayoutParams lrp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lrp.topMargin = Ui.dp(this, 8);
            langRow.setLayoutParams(lrp);
            langRow.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    Lang.showPicker(MainActivity.this, new Runnable() {
                        @Override
                        public void run() {
                            buildMainShell();
                            selectTab(activeTab);
                        }
                    });
                }
            });
            guestAcc.addView(langRow);
            pageBody.addView(guestAcc);

            LinearLayout dev = Ui.card(this);
            dev.setGravity(Gravity.CENTER_HORIZONTAL);
            dev.addView(Ui.title(this, "🇩🇿 SETIFBOOK Native Android v2.2", 13.5f));
            dev.addView(Ui.sub(this, "د. محمد سعودي — Dr Saoudi Mohamed · +213657348908", 12.5f));
            pageBody.addView(dev);
            return;
        }

        final JSONObject me = ApiClient.getCachedUser(this);
        final String myName = me.optString("name", Lang.t(this, "مستخدم", "Membre", "User"));
        final int myId = me.optInt("id", 0);
        final String profCode = me.optString("profession", "");
        final String specCode = me.optString("medical_specialty", "");
        final boolean isDoctor = me.optBoolean("is_doctor", false) || "doctor".equals(profCode);

        LinearLayout profCard = Ui.card(this);
        profCard.setGravity(Gravity.CENTER_HORIZONTAL);

        ImageView av = new ImageView(this);
        int s = Ui.dp(this, 76);
        av.setLayoutParams(new LinearLayout.LayoutParams(s, s));
        ApiClient.loadImage(this, me.optString("avatar", ""), av, true, myName);
        profCard.addView(av);

        profCard.addView(Ui.title(this, myName + (isDoctor ? " 🩺" : ""), 18f));
        profCard.addView(Ui.sub(this, me.optString("email", ""), 12.5f));

        String profBadgeText = MedicalCatalog.professionLabel(this, profCode.length() > 0 ? profCode : "other");
        if (isDoctor && specCode.length() > 0 && !"null".equals(specCode)) {
            profBadgeText += " · " + MedicalCatalog.specialtyFrenchTitle(specCode);
        }
        TextView profBadge = Ui.sub(this, profBadgeText, 12.5f);
        profBadge.setTextColor(ApiClient.isDark(this) ? 0xFF34D399 : Ui.EMERALD);
        profCard.addView(profBadge);

        if (isDoctor) {
            Button docStudioBtn = Ui.goldButton(this, "🩺 " + Lang.t(this,
                "استوديو النشر الطبي بالذكاء الاصطناعي (للأطباء)",
                "Studio Médical IA en Français (Médecins)",
                "French AI Medical Studio (Doctors Only)"));
            LinearLayout.LayoutParams dlp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            dlp.topMargin = Ui.dp(this, 8);
            docStudioBtn.setLayoutParams(dlp);
            docStudioBtn.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    selectTab(3);
                }
            });
            profCard.addView(docStudioBtn);
        }

        LinearLayout pActions = new LinearLayout(this);
        pActions.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams palp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        palp.topMargin = Ui.dp(this, 10);
        pActions.setLayoutParams(palp);

        Button picBtn = Ui.outlineButton(this, Lang.t(this, "📷 تغيير الصورة", "📷 Photo", "📷 Change Photo"));
        LinearLayout.LayoutParams l1 = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        l1.setMarginEnd(Ui.dp(this, 6));
        picBtn.setLayoutParams(l1);
        picBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Intent pick = new Intent(Intent.ACTION_GET_CONTENT);
                pick.setType("image/*");
                startActivityForResult(Intent.createChooser(pick, "Photo"), REQ_AVATAR_PHOTO);
            }
        });
        pActions.addView(picBtn);

        Button editBtn = Ui.primaryButton(this, Lang.t(this, "✏️ تعديل والمهنة", "✏️ Profil & Métier", "✏️ Edit & Profession"));
        editBtn.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        editBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                promptEditProfile(me);
            }
        });
        pActions.addView(editBtn);
        profCard.addView(pActions);

        // Language Selection Row inside Account Card too!
        Button langRowBtn = Ui.goldButton(this, Lang.t(this, "🌐 تغيير لغة التطبيق (العربية / FR / EN)", "🌐 Changer la langue (AR / FR / EN)", "🌐 Change App Language (AR / FR / EN)"));
        LinearLayout.LayoutParams lrlp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lrlp.topMargin = Ui.dp(this, 6);
        langRowBtn.setLayoutParams(lrlp);
        langRowBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Lang.showPicker(MainActivity.this, new Runnable() {
                    @Override
                    public void run() {
                        buildMainShell();
                        selectTab(activeTab);
                    }
                });
            }
        });
        profCard.addView(langRowBtn);

        Button viewMyProfile = Ui.outlineButton(this, Lang.t(this, "👤 عرض صفحتي الشخصية ومنشوراتي", "👤 Voir mon profil", "👤 View My Profile & Posts"));
        LinearLayout.LayoutParams vmlp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        vmlp.topMargin = Ui.dp(this, 6);
        viewMyProfile.setLayoutParams(vmlp);
        viewMyProfile.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (myId > 0) {
                    Intent d = new Intent(MainActivity.this, EntityDetailActivity.class);
                    d.putExtra("mode", "user");
                    d.putExtra("id", myId);
                    startActivity(d);
                } else {
                    ApiClient.get(MainActivity.this, "/api/me", new ApiClient.Callback() {
                        @Override
                        public void onSuccess(int code, JSONObject data) {
                            JSONObject u = data.optJSONObject("user");
                            if (u != null && u.optInt("id", 0) > 0) {
                                ApiClient.updateCachedUser(MainActivity.this, u);
                                Intent d = new Intent(MainActivity.this, EntityDetailActivity.class);
                                d.putExtra("mode", "user");
                                d.putExtra("id", u.optInt("id"));
                                startActivity(d);
                            }
                        }
                        @Override public void onError(int code, String message) {
                            Ui.toast(MainActivity.this, message);
                        }
                    });
                }
            }
        });
        profCard.addView(viewMyProfile);

        Button logoutBtn = Ui.dangerButton(this, Lang.t(this, "🚪 تسجيل الخروج", "🚪 Se déconnecter", "🚪 Sign Out"));
        LinearLayout.LayoutParams lolp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lolp.topMargin = Ui.dp(this, 6);
        logoutBtn.setLayoutParams(lolp);
        logoutBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                ApiClient.post(MainActivity.this, "/api/mobile/logout", new JSONObject(), new ApiClient.Callback() {
                    @Override public void onSuccess(int code, JSONObject data) {
                        ApiClient.clearSession(MainActivity.this);
                        goAuth();
                    }
                    @Override public void onError(int code, String message) {
                        ApiClient.clearSession(MainActivity.this);
                        goAuth();
                    }
                });
            }
        });
        profCard.addView(logoutBtn);
        pageBody.addView(profCard);

        // Notifications List
        final LinearLayout nCard = Ui.card(this);
        nCard.addView(Ui.title(this, Lang.t(this, "🔔 الإشعارات الأخيرة", "🔔 Notifications récentes", "🔔 Recent Notifications"), 15.5f));
        pageBody.addView(nCard);

        ApiClient.get(this, "/api/notifications", new ApiClient.Callback() {
            @Override
            public void onSuccess(int code, JSONObject data) {
                if (activeTab != 4) return;
                ApiClient.post(MainActivity.this, "/api/notifications/read-all", new JSONObject(), null);
                unreadNotifs = 0;
                refreshNavLabels();

                JSONArray arr = data.optJSONArray("notifications");
                if (arr == null || arr.length() == 0) {
                    nCard.addView(Ui.sub(MainActivity.this, Lang.t(MainActivity.this, "لا توجد إشعارات جديدة.", "Aucune notification.", "No new notifications."), 13f));
                    return;
                }
                for (int i = 0; i < Math.min(arr.length(), 20); i++) {
                    JSONObject n = arr.optJSONObject(i);
                    if (n == null) continue;
                    JSONObject actor = n.optJSONObject("actor");
                    String actorName = actor != null ? actor.optString("name", "") : "";
                    String line = (actorName.length() > 0 ? (actorName + " · ") : "") + n.optString("type", "notification");
                    TextView tv = Ui.sub(MainActivity.this, "• " + line + " (" + Ui.shortTime(MainActivity.this, n.optString("created_at", "")) + ")", 13f);
                    tv.setPadding(0, Ui.dp(MainActivity.this, 5), 0, Ui.dp(MainActivity.this, 5));
                    nCard.addView(tv);
                }
            }
            @Override public void onError(int code, String message) {}
        });

        LinearLayout dev = Ui.card(this);
        dev.setGravity(Gravity.CENTER_HORIZONTAL);
        dev.addView(Ui.title(this, "🇩🇿 SETIFBOOK Native Android v2.2", 13.5f));
        TextView srvTv = Ui.sub(this, "🟢 " + ApiClient.getServerUrl(this), 12f);
        srvTv.setTextColor(ApiClient.isDark(this) ? 0xFF34D399 : Ui.EMERALD);
        dev.addView(srvTv);
        dev.addView(Ui.sub(this, "د. محمد سعودي — Dr Saoudi Mohamed · +213657348908", 12.5f));
        pageBody.addView(dev);
    }

    private void promptEditProfile(JSONObject me) {
        ScrollView sv = new ScrollView(this);
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        int p = Ui.dp(this, 14);
        box.setPadding(p, p, p, p);
        sv.addView(box);

        final EditText etName = Ui.input(this, Lang.t(this, "الاسم", "Nom", "Name"), false, false);
        etName.setText(me.optString("name", ""));
        box.addView(etName);

        final String curProf = me.optString("profession", "");
        final String[] selProf = new String[]{(curProf.length() == 0 || "null".equals(curProf)) ? "other" : curProf};
        final String curSpec = me.optString("medical_specialty", "");
        final String[] selSpec = new String[]{(curSpec.length() == 0 || "null".equals(curSpec)) ? "medecine_generale" : curSpec};

        final Button btnProf = Ui.outlineButton(this, MedicalCatalog.professionLabel(this, selProf[0]));
        LinearLayout.LayoutParams prlp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        prlp.topMargin = Ui.dp(this, 8);
        btnProf.setLayoutParams(prlp);
        box.addView(btnProf);

        final Button btnSpec = Ui.outlineButton(this, MedicalCatalog.specialtyLabel(this, selSpec[0]));
        LinearLayout.LayoutParams splp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        splp.topMargin = Ui.dp(this, 6);
        btnSpec.setLayoutParams(splp);
        btnSpec.setVisibility("doctor".equals(selProf[0]) ? View.VISIBLE : View.GONE);
        box.addView(btnSpec);

        btnProf.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                MedicalCatalog.pickProfession(MainActivity.this, new MedicalCatalog.SlugCallback() {
                    @Override
                    public void onPicked(String slug) {
                        selProf[0] = slug;
                        btnProf.setText(MedicalCatalog.professionLabel(MainActivity.this, slug));
                        btnSpec.setVisibility("doctor".equals(slug) ? View.VISIBLE : View.GONE);
                    }
                });
            }
        });

        btnSpec.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                MedicalCatalog.pickSpecialty(MainActivity.this, new MedicalCatalog.SlugCallback() {
                    @Override
                    public void onPicked(String slug) {
                        selSpec[0] = slug;
                        btnSpec.setText(MedicalCatalog.specialtyLabel(MainActivity.this, slug));
                    }
                });
            }
        });

        final EditText etLoc = Ui.input(this, Lang.t(this, "الولاية / المدينة", "Ville", "City / Wilaya"), false, false);
        etLoc.setText("null".equals(me.optString("location", "")) ? "" : me.optString("location", ""));
        LinearLayout.LayoutParams lclp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lclp.topMargin = Ui.dp(this, 8);
        etLoc.setLayoutParams(lclp);
        box.addView(etLoc);

        final EditText etBio = Ui.input(this, Lang.t(this, "النبذة الشخصية...", "Biographie...", "Bio..."), false, true);
        etBio.setText("null".equals(me.optString("bio", "")) ? "" : me.optString("bio", ""));
        LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        blp.topMargin = Ui.dp(this, 8);
        etBio.setLayoutParams(blp);
        box.addView(etBio);

        new AlertDialog.Builder(this)
            .setTitle("✏️ " + Lang.t(this, "تعديل الملف الشخصي والمهنة", "Profil & Profession", "Edit Profile & Profession"))
            .setView(sv)
            .setPositiveButton(Lang.t(this, "حفظ", "Enregistrer", "Save"), new DialogInterface.OnClickListener() {
                @Override
                public void onClick(DialogInterface dialog, int which) {
                    try {
                        JSONObject b = new JSONObject();
                        b.put("name", etName.getText().toString().trim());
                        b.put("profession", selProf[0]);
                        if ("doctor".equals(selProf[0])) {
                            b.put("medical_specialty", selSpec[0]);
                        }
                        b.put("location", etLoc.getText().toString().trim());
                        b.put("bio", etBio.getText().toString().trim());
                        ApiClient.put(MainActivity.this, "/api/profile", b, new ApiClient.Callback() {
                            @Override
                            public void onSuccess(int code, JSONObject res) {
                                JSONObject u = res.optJSONObject("user");
                                if (u != null) ApiClient.updateCachedUser(MainActivity.this, u);
                                loadAccountAndNotificationsTab();
                            }
                            @Override
                            public void onError(int code, String message) {
                                Ui.toast(MainActivity.this, message);
                            }
                        });
                    } catch (Exception ignored) {}
                }
            })
            .setNegativeButton(Lang.t(this, "إلغاء", "Annuler", "Cancel"), null)
            .show();
    }
}
