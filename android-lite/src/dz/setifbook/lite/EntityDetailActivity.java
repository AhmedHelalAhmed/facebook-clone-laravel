package dz.setifbook.lite;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.DialogInterface;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import org.json.JSONArray;
import org.json.JSONObject;

public class EntityDetailActivity extends Activity {
    private static final int REQ_POST_PHOTO = 701;
    private static final int REQ_ENTITY_AVATAR = 702;
    private static final int REQ_ENTITY_COVER = 703;

    private String mode = "user";
    private int entityId = 0;
    private LinearLayout bodyContainer;
    private TextView topTitle;
    private String pendingPhotoDataUrl = null;
    private TextView photoBadgeTv = null;
    private boolean managePanelOpen = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        mode = getIntent().getStringExtra("mode");
        if (mode == null) mode = "user";
        entityId = getIntent().getIntExtra("id", 0);

        buildShell();
        loadData();
    }

    private void buildShell() {
        Lang.applyDirection(this);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Ui.bgPage(this));

        Button refresh = Ui.topActionChip(this, "🔄", false);
        refresh.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                loadData();
            }
        });

        TextView[] outTitle = new TextView[1];
        LinearLayout headerWrap = Ui.cleanTopBar(
            this,
            Lang.t(this, "التفاصيل", "Détails", "Details"),
            new Runnable() {
                @Override
                public void run() {
                    finish();
                }
            },
            new View[]{refresh},
            outTitle
        );
        topTitle = outTitle[0];
        root.addView(headerWrap);

        ScrollView sv = new ScrollView(this);
        sv.setFillViewport(true);
        bodyContainer = new LinearLayout(this);
        bodyContainer.setOrientation(LinearLayout.VERTICAL);
        int bp = Ui.dp(this, 12);
        bodyContainer.setPadding(bp, bp, bp, bp);
        sv.addView(bodyContainer);
        root.addView(sv, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        setContentView(root);
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (resultCode != RESULT_OK || data == null || data.getData() == null) return;
        Uri u = data.getData();

        if (requestCode == REQ_POST_PHOTO) {
            String enc = ApiClient.encodeUriToDataUrl(this, u, 950);
            if (enc != null) {
                pendingPhotoDataUrl = enc;
                if (photoBadgeTv != null) photoBadgeTv.setVisibility(View.VISIBLE);
            }
        } else if (requestCode == REQ_ENTITY_AVATAR || requestCode == REQ_ENTITY_COVER) {
            String enc = ApiClient.encodeUriToDataUrl(this, u, requestCode == REQ_ENTITY_COVER ? 1024 : 480);
            if (enc != null) {
                uploadEntityMedia(requestCode == REQ_ENTITY_AVATAR ? "avatar" : "cover", enc);
            }
        }
    }

    private void uploadEntityMedia(String field, String dataUrl) {
        try {
            JSONObject payload = new JSONObject();
            payload.put(field, dataUrl);
            String endpoint = "page".equals(mode) ? ("/api/pages/" + entityId) : ("/api/groups/" + entityId);
            ApiClient.put(this, endpoint, payload, new ApiClient.Callback() {
                @Override
                public void onSuccess(int code, JSONObject res) {
                    Ui.toast(EntityDetailActivity.this, Lang.t(EntityDetailActivity.this, "✅ تم التحديث!", "✅ Mis à jour !", "✅ Updated!"));
                    loadData();
                }
                @Override
                public void onError(int code, String message) {
                    Ui.toast(EntityDetailActivity.this, message);
                }
            });
        } catch (Exception ignored) {}
    }

    private void loadData() {
        bodyContainer.removeAllViews();
        bodyContainer.addView(Ui.sub(this, Lang.t(this, "⏳ جاري جلب البيانات...", "⏳ Chargement...", "⏳ Loading..."), 14f));

        String path;
        if ("page".equals(mode)) path = "/api/pages/" + entityId;
        else if ("group".equals(mode)) path = "/api/groups/" + entityId;
        else path = "/api/users/" + entityId;

        ApiClient.get(this, path, new ApiClient.Callback() {
            @Override
            public void onSuccess(int code, JSONObject data) {
                bodyContainer.removeAllViews();
                if ("page".equals(mode)) renderPage(data);
                else if ("group".equals(mode)) renderGroup(data);
                else renderUser(data);
            }

            @Override
            public void onError(int code, String message) {
                bodyContainer.removeAllViews();
                bodyContainer.addView(Ui.errorRetryCard(EntityDetailActivity.this, message, new Runnable() {
                    @Override
                    public void run() {
                        loadData();
                    }
                }));
            }
        });
    }

    // ==================== USER PROFILE ====================
    private void renderUser(final JSONObject data) {
        final JSONObject u = data.optJSONObject("user");
        if (u == null) return;
        final String name = u.optString("name", "مستخدم");
        topTitle.setText("  👤 " + name);

        LinearLayout hero = Ui.card(this);
        hero.setGravity(Gravity.CENTER_HORIZONTAL);

        String cover = u.optString("cover", "");
        if (cover.length() > 0 && !"null".equals(cover)) {
            ImageView cv = new ImageView(this);
            cv.setScaleType(ImageView.ScaleType.CENTER_CROP);
            cv.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(this, 115)));
            ApiClient.loadImage(this, cover, cv, false, name);
            hero.addView(cv);
        }

        ImageView av = new ImageView(this);
        int s = Ui.dp(this, 76);
        LinearLayout.LayoutParams alp = new LinearLayout.LayoutParams(s, s);
        alp.topMargin = Ui.dp(this, 8);
        alp.bottomMargin = Ui.dp(this, 8);
        av.setLayoutParams(alp);
        ApiClient.loadImage(this, u.optString("avatar", ""), av, true, name);
        hero.addView(av);

        boolean isDoc = u.optBoolean("is_doctor", false) || "doctor".equals(u.optString("profession", ""));
        hero.addView(Ui.title(this, name + (isDoc ? " 🩺" : ""), 18f));
        String profCode = u.optString("profession", "");
        if (profCode.length() > 0 && !"null".equals(profCode)) {
            String pLbl = MedicalCatalog.professionLabel(this, profCode);
            String sp = u.optString("medical_specialty", "");
            if (isDoc && sp.length() > 0 && !"null".equals(sp)) {
                pLbl += " · " + MedicalCatalog.specialtyFrenchTitle(sp);
            }
            TextView pTv = Ui.sub(this, pLbl, 12.5f);
            pTv.setTextColor(ApiClient.isDark(this) ? 0xFF34D399 : Ui.EMERALD);
            hero.addView(pTv);
        }
        String bio = u.optString("bio", "");
        if (bio.length() > 0 && !"null".equals(bio)) {
            TextView tvBio = Ui.sub(this, bio, 13.5f);
            tvBio.setGravity(Gravity.CENTER);
            hero.addView(tvBio);
        }
        String loc = u.optString("location", "");
        if (loc.length() > 0 && !"null".equals(loc)) {
            hero.addView(Ui.sub(this, "📍 " + loc, 12.5f));
        }

        int myId = ApiClient.getCachedUser(this).optInt("id", 0);
        if (ApiClient.isLoggedIn(this) && entityId == myId) {
            Button changeProfBtn = Ui.goldButton(this, "💼 " + Lang.t(this,
                "تغيير المهنة / الاختصاص الطبي فوراً",
                "Changer ma profession / spécialité médicale",
                "Change Profession / Medical Specialty"));
            LinearLayout.LayoutParams cplp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            cplp.topMargin = Ui.dp(this, 10);
            changeProfBtn.setLayoutParams(cplp);
            changeProfBtn.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    MedicalCatalog.quickChangeProfession(EntityDetailActivity.this, new Runnable() {
                        @Override
                        public void run() {
                            loadData();
                        }
                    });
                }
            });
            hero.addView(changeProfBtn);
        } else if (ApiClient.isLoggedIn(this) && entityId != myId) {
            LinearLayout btns = new LinearLayout(this);
            btns.setOrientation(LinearLayout.HORIZONTAL);
            LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            blp.topMargin = Ui.dp(this, 12);
            btns.setLayoutParams(blp);

            Button msgBtn = Ui.primaryButton(this, "💬 " + Lang.t(this, "مراسلة", "Message", "Chat"));
            LinearLayout.LayoutParams mlp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            mlp.setMarginEnd(Ui.dp(this, 6));
            msgBtn.setLayoutParams(mlp);
            msgBtn.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    openDirectMessenger(entityId, name, u.optString("avatar", ""), u.optBoolean("is_online", false));
                }
            });
            btns.addView(msgBtn);

            JSONObject frObj = data.optJSONObject("friendship");
            final String fStatus = frObj != null ? frObj.optString("status", "none") : data.optString("friendship_status", u.optString("friendship_status", "none"));
            final int fReqId = frObj != null ? frObj.optInt("request_id", 0) : data.optInt("friend_request_id", u.optInt("friend_request_id", 0));
            String fLabel;
            if ("friends".equals(fStatus)) fLabel = "✓ " + Lang.t(this, "أصدقاء", "Amis", "Friends");
            else if ("sent".equals(fStatus) || "outgoing".equals(fStatus)) fLabel = "⏳ " + Lang.t(this, "تم الإرسال", "Envoyée", "Sent");
            else if ("received".equals(fStatus) || "incoming".equals(fStatus)) fLabel = "✓ " + Lang.t(this, "قبول الصداقة", "Accepter", "Accept");
            else fLabel = "➕ " + Lang.t(this, "إضافة صديق", "Ajouter", "Add Friend");

            final Button friendBtn = Ui.goldButton(this, fLabel);
            friendBtn.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            friendBtn.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    if ("friends".equals(fStatus)) {
                        ApiClient.delete(EntityDetailActivity.this, "/api/friends/" + entityId, new ApiClient.Callback() {
                            @Override public void onSuccess(int code, JSONObject res) { loadData(); }
                            @Override public void onError(int code, String message) { Ui.toast(EntityDetailActivity.this, message); }
                        });
                    } else if (("received".equals(fStatus) || "incoming".equals(fStatus)) && fReqId > 0) {
                        ApiClient.post(EntityDetailActivity.this, "/api/friends/requests/" + fReqId + "/accept", new JSONObject(), new ApiClient.Callback() {
                            @Override public void onSuccess(int code, JSONObject res) { loadData(); }
                            @Override public void onError(int code, String message) { Ui.toast(EntityDetailActivity.this, message); }
                        });
                    } else if (("sent".equals(fStatus) || "outgoing".equals(fStatus)) && fReqId > 0) {
                        ApiClient.delete(EntityDetailActivity.this, "/api/friends/requests/" + fReqId, new ApiClient.Callback() {
                            @Override public void onSuccess(int code, JSONObject res) { loadData(); }
                            @Override public void onError(int code, String message) { Ui.toast(EntityDetailActivity.this, message); }
                        });
                    } else {
                        try {
                            JSONObject b = new JSONObject();
                            b.put("user_id", entityId);
                            ApiClient.post(EntityDetailActivity.this, "/api/friends/request", b, new ApiClient.Callback() {
                                @Override
                                public void onSuccess(int code, JSONObject res) {
                                    Ui.toast(EntityDetailActivity.this, Lang.t(EntityDetailActivity.this, "✅ تم إرسال طلب الصداقة!", "✅ Demande envoyée !", "✅ Friend request sent!"));
                                    loadData();
                                }
                                @Override
                                public void onError(int code, String message) {
                                    Ui.toast(EntityDetailActivity.this, message);
                                }
                            });
                        } catch (Exception ignored) {}
                    }
                }
            });
            btns.addView(friendBtn);
            hero.addView(btns);

            // Secondary Row: Block/Unblock + Report User
            LinearLayout secBtns = new LinearLayout(this);
            secBtns.setOrientation(LinearLayout.HORIZONTAL);
            LinearLayout.LayoutParams sblp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            sblp.topMargin = Ui.dp(this, 6);
            secBtns.setLayoutParams(sblp);

            final boolean isBlocked = data.optBoolean("is_blocked", u.optBoolean("is_blocked", false));
            Button blockBtn = Ui.outlineButton(this, isBlocked
                ? ("🔓 " + Lang.t(this, "فك الحظر", "Débloquer", "Unblock"))
                : ("🚫 " + Lang.t(this, "حظر العضو", "Bloquer", "Block")));
            LinearLayout.LayoutParams bklp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            bklp.setMarginEnd(Ui.dp(this, 6));
            blockBtn.setLayoutParams(bklp);
            blockBtn.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    if (isBlocked) {
                        ApiClient.delete(EntityDetailActivity.this, "/api/users/" + entityId + "/block", new ApiClient.Callback() {
                            @Override public void onSuccess(int code, JSONObject res) { loadData(); }
                            @Override public void onError(int code, String message) { Ui.toast(EntityDetailActivity.this, message); }
                        });
                    } else {
                        ApiClient.post(EntityDetailActivity.this, "/api/users/" + entityId + "/block", new JSONObject(), new ApiClient.Callback() {
                            @Override
                            public void onSuccess(int code, JSONObject res) {
                                Ui.toast(EntityDetailActivity.this, Lang.t(EntityDetailActivity.this, "🚫 تم حظر المستخدم", "🚫 Utilisateur bloqué", "🚫 User blocked"));
                                finish();
                            }
                            @Override public void onError(int code, String message) { Ui.toast(EntityDetailActivity.this, message); }
                        });
                    }
                }
            });
            secBtns.addView(blockBtn);

            Button repBtn = Ui.outlineButton(this, "🚩 " + Lang.t(this, "إبلاغ", "Signaler", "Report"));
            repBtn.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            repBtn.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    Ui.showReportDialog(EntityDetailActivity.this, "user", entityId, name);
                }
            });
            secBtns.addView(repBtn);
            hero.addView(secBtns);
        }

        bodyContainer.addView(hero);
        appendPostsList(data.optJSONArray("posts"));
    }

    // ==================== PAGE + LEVEL 3 PAGE ADMIN DASHBOARD ====================
    private void renderPage(JSONObject data) {
        final JSONObject pg = data.optJSONObject("page");
        if (pg == null) return;
        final String name = pg.optString("name", "صفحة");
        topTitle.setText("  🚩 " + name);

        LinearLayout hero = Ui.card(this);
        hero.setGravity(Gravity.CENTER_HORIZONTAL);

        String cover = pg.optString("cover", "");
        if (cover.length() > 0 && !"null".equals(cover)) {
            ImageView cv = new ImageView(this);
            cv.setScaleType(ImageView.ScaleType.CENTER_CROP);
            cv.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(this, 110)));
            ApiClient.loadImage(this, cover, cv, false, name);
            hero.addView(cv);
        }

        ImageView av = new ImageView(this);
        int s = Ui.dp(this, 72);
        LinearLayout.LayoutParams avlp = new LinearLayout.LayoutParams(s, s);
        avlp.topMargin = Ui.dp(this, 6);
        av.setLayoutParams(avlp);
        ApiClient.loadImage(this, pg.optString("avatar", ""), av, true, name);
        hero.addView(av);

        hero.addView(Ui.title(this, "🚩 " + name, 18f));
        hero.addView(Ui.sub(this, pg.optString("category", "صفحة عامة") + "  ·  👥 " + pg.optInt("followers_count", 0) + " " + Lang.t(this, "متابع", "abonnés", "followers"), 13f));
        String desc = pg.optString("description", "");
        if (desc.length() > 0 && !"null".equals(desc)) {
            TextView dTv = Ui.sub(this, desc, 13f);
            dTv.setGravity(Gravity.CENTER);
            hero.addView(dTv);
        }

        final boolean canManage = ApiClient.isLoggedIn(this) && (pg.optBoolean("can_manage", false) || pg.optBoolean("is_owner", false) || ApiClient.getCachedUser(this).optBoolean("is_super_admin", false));

        if (ApiClient.isLoggedIn(this)) {
            LinearLayout pRow = new LinearLayout(this);
            pRow.setOrientation(LinearLayout.HORIZONTAL);
            LinearLayout.LayoutParams prlp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            prlp.topMargin = Ui.dp(this, 10);
            pRow.setLayoutParams(prlp);

            boolean isFollowing = pg.optBoolean("is_following", false);
            Button followBtn = isFollowing
                ? Ui.outlineButton(this, "✓ " + Lang.t(this, "متابَع", "Abonné", "Following"))
                : Ui.primaryButton(this, "👍 " + Lang.t(this, "متابعة الصفحة", "Suivre", "Follow Page"));
            LinearLayout.LayoutParams flp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            flp.setMarginEnd(Ui.dp(this, 6));
            followBtn.setLayoutParams(flp);
            followBtn.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    ApiClient.post(EntityDetailActivity.this, "/api/pages/" + entityId + "/follow", new JSONObject(), new ApiClient.Callback() {
                        @Override public void onSuccess(int code, JSONObject res) { loadData(); }
                        @Override public void onError(int code, String message) { Ui.toast(EntityDetailActivity.this, message); }
                    });
                }
            });
            pRow.addView(followBtn);

            Button flagBtn = Ui.outlineButton(this, "🚩");
            flagBtn.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    Ui.showReportDialog(EntityDetailActivity.this, "page", entityId, name);
                }
            });
            pRow.addView(flagBtn);
            hero.addView(pRow);

            if (canManage) {
                Button manageBtn = Ui.goldButton(this, managePanelOpen
                    ? Lang.t(this, "▲ إخفاء لوحة إدارة الصفحة", "▲ Masquer gestion Page", "▲ Hide Page Dashboard")
                    : Lang.t(this, "⚙️ لوحة إدارة الصفحة (الإعدادات / المشرفون / المتابعون)", "⚙️ Tableau de bord Page", "⚙️ Page Admin Dashboard"));
                LinearLayout.LayoutParams mglp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                mglp.topMargin = Ui.dp(this, 8);
                manageBtn.setLayoutParams(mglp);
                manageBtn.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        managePanelOpen = !managePanelOpen;
                        loadData();
                    }
                });
                hero.addView(manageBtn);
            }
        }
        bodyContainer.addView(hero);

        if (canManage && managePanelOpen) {
            bodyContainer.addView(buildPageAdminDashboard(pg));
        }

        if (ApiClient.isLoggedIn(this) && (pg.optBoolean("can_publish", false) || canManage)) {
            bodyContainer.addView(buildScopedComposer(Lang.t(this, "انشر باسم صفحة " + name + "...", "Publier au nom de " + name + "...", "Post as " + name + "..."), entityId, 0));
        }

        appendPostsList(data.optJSONArray("posts"));
    }

    private View buildPageAdminDashboard(final JSONObject pg) {
        final LinearLayout box = Ui.card(this);
        box.addView(Ui.title(this, "⚙️ " + Lang.t(this, "لوحة إدارة الصفحة (Level 3)", "Administration de la Page", "Page Management Dashboard"), 15f));

        final LinearLayout statsBox = new LinearLayout(this);
        statsBox.setOrientation(LinearLayout.VERTICAL);
        box.addView(statsBox);

        ApiClient.get(this, "/api/pages/" + entityId + "/manage/overview", new ApiClient.Callback() {
            @Override
            public void onSuccess(int code, JSONObject ov) {
                JSONObject st = ov.optJSONObject("stats");
                if (st != null) {
                    statsBox.addView(Ui.sub(EntityDetailActivity.this,
                        "📊 " + Lang.t(EntityDetailActivity.this, "المتابعون: ", "Abonnés : ", "Followers: ") + st.optInt("followers", pg.optInt("followers_count"))
                        + " · " + Lang.t(EntityDetailActivity.this, "المنشورات: ", "Posts : ", "Posts: ") + st.optInt("posts", 0)
                        + " · " + Lang.t(EntityDetailActivity.this, "الإعجابات: ", "J'aime : ", "Likes: ") + st.optInt("total_likes", 0), 12.5f));
                }
            }
            @Override public void onError(int code, String message) {}
        });

        LinearLayout mediaRow = new LinearLayout(this);
        mediaRow.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams mrlp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        mrlp.topMargin = Ui.dp(this, 8);
        mediaRow.setLayoutParams(mrlp);

        Button btnAv = Ui.outlineButton(this, "📷 " + Lang.t(this, "شعار الصفحة", "Logo", "Avatar"));
        LinearLayout.LayoutParams m1 = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        m1.setMarginEnd(Ui.dp(this, 6));
        btnAv.setLayoutParams(m1);
        btnAv.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Intent pick = new Intent(Intent.ACTION_GET_CONTENT);
                pick.setType("image/*");
                startActivityForResult(Intent.createChooser(pick, "Logo"), REQ_ENTITY_AVATAR);
            }
        });
        mediaRow.addView(btnAv);

        Button btnCv = Ui.outlineButton(this, "🖼️ " + Lang.t(this, "غلاف الصفحة", "Couverture", "Cover"));
        btnCv.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        btnCv.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Intent pick = new Intent(Intent.ACTION_GET_CONTENT);
                pick.setType("image/*");
                startActivityForResult(Intent.createChooser(pick, "Cover"), REQ_ENTITY_COVER);
            }
        });
        mediaRow.addView(btnCv);
        box.addView(mediaRow);

        // Edit Page Info
        Button editInfoBtn = Ui.outlineButton(this, "✏️ " + Lang.t(this, "تعديل اسم وتصنيف ووصف الصفحة", "Modifier infos de la page", "Edit Page Info"));
        LinearLayout.LayoutParams eilp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        eilp.topMargin = Ui.dp(this, 6);
        editInfoBtn.setLayoutParams(eilp);
        editInfoBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                LinearLayout form = new LinearLayout(EntityDetailActivity.this);
                form.setOrientation(LinearLayout.VERTICAL);
                int p = Ui.dp(EntityDetailActivity.this, 14);
                form.setPadding(p, p, p, p);
                final EditText etN = Ui.input(EntityDetailActivity.this, "Name", false, false);
                etN.setText(pg.optString("name", ""));
                final EditText etC = Ui.input(EntityDetailActivity.this, "Category", false, false);
                etC.setText(pg.optString("category", ""));
                final EditText etD = Ui.input(EntityDetailActivity.this, "Description", false, true);
                etD.setText("null".equals(pg.optString("description", "")) ? "" : pg.optString("description", ""));
                form.addView(etN);
                form.addView(etC);
                form.addView(etD);

                new AlertDialog.Builder(EntityDetailActivity.this)
                    .setTitle("✏️ " + Lang.t(EntityDetailActivity.this, "تعديل الصفحة", "Modifier la Page", "Edit Page"))
                    .setView(form)
                    .setPositiveButton(Lang.t(EntityDetailActivity.this, "حفظ", "Enregistrer", "Save"), new DialogInterface.OnClickListener() {
                        @Override
                        public void onClick(DialogInterface d, int w) {
                            try {
                                JSONObject req = new JSONObject();
                                req.put("name", etN.getText().toString().trim());
                                req.put("category", etC.getText().toString().trim());
                                req.put("description", etD.getText().toString().trim());
                                ApiClient.put(EntityDetailActivity.this, "/api/pages/" + entityId, req, new ApiClient.Callback() {
                                    @Override public void onSuccess(int code, JSONObject res) { loadData(); }
                                    @Override public void onError(int code, String message) { Ui.toast(EntityDetailActivity.this, message); }
                                });
                            } catch (Exception ignored) {}
                        }
                    })
                    .setNegativeButton(Lang.t(EntityDetailActivity.this, "إلغاء", "Annuler", "Cancel"), null)
                    .show();
            }
        });
        box.addView(editInfoBtn);

        // Manage Page Team Roles (Admins / Editors / Moderators)
        Button rolesBtn = Ui.outlineButton(this, "👥 " + Lang.t(this, "إدارة طاقم الصفحة (مدير / محرر / مشرف)", "Rôles de la page (Admin / Éditeur)", "Page Team Roles"));
        LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        rlp.topMargin = Ui.dp(this, 6);
        rolesBtn.setLayoutParams(rlp);
        rolesBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                showPageRolesDialog();
            }
        });
        box.addView(rolesBtn);

        // Manage Followers & Bans
        Button folBtn = Ui.outlineButton(this, "🛡️ " + Lang.t(this, "إدارة المتابعين والحظر", "Abonnés & Blocages", "Followers & Bans"));
        LinearLayout.LayoutParams fblp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        fblp.topMargin = Ui.dp(this, 6);
        folBtn.setLayoutParams(fblp);
        folBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                showPageFollowersDialog();
            }
        });
        box.addView(folBtn);

        // Delete Page
        Button delPageBtn = Ui.dangerButton(this, "🗑️ " + Lang.t(this, "حذف الصفحة نهائياً", "Supprimer la page", "Delete Page"));
        LinearLayout.LayoutParams dlp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        dlp.topMargin = Ui.dp(this, 6);
        delPageBtn.setLayoutParams(dlp);
        delPageBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                new AlertDialog.Builder(EntityDetailActivity.this)
                    .setTitle("🗑️ " + Lang.t(EntityDetailActivity.this, "تأكيد حذف الصفحة", "Supprimer la page ?", "Delete Page?"))
                    .setPositiveButton(Lang.t(EntityDetailActivity.this, "حذف", "Supprimer", "Delete"), new DialogInterface.OnClickListener() {
                        @Override
                        public void onClick(DialogInterface d, int w) {
                            ApiClient.delete(EntityDetailActivity.this, "/api/pages/" + entityId, new ApiClient.Callback() {
                                @Override public void onSuccess(int code, JSONObject res) { finish(); }
                                @Override public void onError(int code, String message) { Ui.toast(EntityDetailActivity.this, message); }
                            });
                        }
                    })
                    .setNegativeButton(Lang.t(EntityDetailActivity.this, "إلغاء", "Annuler", "Cancel"), null)
                    .show();
            }
        });
        box.addView(delPageBtn);
        return box;
    }

    private void showPageRolesDialog() {
        ApiClient.get(this, "/api/pages/" + entityId + "/manage/roles", new ApiClient.Callback() {
            @Override
            public void onSuccess(int code, JSONObject data) {
                ScrollView sv = new ScrollView(EntityDetailActivity.this);
                LinearLayout wrap = new LinearLayout(EntityDetailActivity.this);
                wrap.setOrientation(LinearLayout.VERTICAL);
                int p = Ui.dp(EntityDetailActivity.this, 14);
                wrap.setPadding(p, p, p, p);
                sv.addView(wrap);

                final EditText etEmailOrId = Ui.input(EntityDetailActivity.this, Lang.t(EntityDetailActivity.this, "البريد الإلكتروني أو رقم المستخدم (User ID)", "Email ou ID utilisateur", "User Email or ID"), false, false);
                wrap.addView(etEmailOrId);

                final String[] roleVal = new String[]{"editor"};
                final String[] roleCodes = new String[]{"admin", "editor", "moderator"};
                final Button btnRole = Ui.outlineButton(EntityDetailActivity.this, "Role: editor");
                btnRole.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        new AlertDialog.Builder(EntityDetailActivity.this).setItems(roleCodes, new DialogInterface.OnClickListener() {
                            @Override
                            public void onClick(DialogInterface d, int w) {
                                roleVal[0] = roleCodes[w];
                                btnRole.setText("Role: " + roleCodes[w]);
                            }
                        }).show();
                    }
                });
                wrap.addView(btnRole);

                JSONArray roles = data.optJSONArray("roles");
                if (roles != null) {
                    for (int i = 0; i < roles.length(); i++) {
                        JSONObject r = roles.optJSONObject(i);
                        if (r == null) continue;
                        JSONObject ru = r.optJSONObject("user");
                        final int ruid = ru != null ? ru.optInt("id") : r.optInt("user_id");
                        String rname = ru != null ? ru.optString("name") : ("#" + ruid);
                        LinearLayout row = new LinearLayout(EntityDetailActivity.this);
                        row.setOrientation(LinearLayout.HORIZONTAL);
                        row.setGravity(Gravity.CENTER_VERTICAL);
                        row.setPadding(0, Ui.dp(EntityDetailActivity.this, 6), 0, 0);
                        TextView tv = Ui.sub(EntityDetailActivity.this, rname + " (" + r.optString("role") + ")", 13f);
                        tv.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                        row.addView(tv);
                        if (!"owner".equals(r.optString("role"))) {
                            Button rm = Ui.dangerButton(EntityDetailActivity.this, "✕");
                            rm.setOnClickListener(new View.OnClickListener() {
                                @Override
                                public void onClick(View v) {
                                    ApiClient.delete(EntityDetailActivity.this, "/api/pages/" + entityId + "/manage/roles/" + ruid, new ApiClient.Callback() {
                                        @Override public void onSuccess(int c, JSONObject d) { Ui.toast(EntityDetailActivity.this, "✓"); }
                                        @Override public void onError(int c, String m) { Ui.toast(EntityDetailActivity.this, m); }
                                    });
                                }
                            });
                            row.addView(rm);
                        }
                        wrap.addView(row);
                    }
                }

                new AlertDialog.Builder(EntityDetailActivity.this)
                    .setTitle("👥 " + Lang.t(EntityDetailActivity.this, "طاقم إدارة الصفحة", "Équipe de la Page", "Page Team"))
                    .setView(sv)
                    .setPositiveButton(Lang.t(EntityDetailActivity.this, "➕ إضافة عضو للطاقم", "➕ Ajouter", "➕ Assign Role"), new DialogInterface.OnClickListener() {
                        @Override
                        public void onClick(DialogInterface d, int w) {
                            String raw = etEmailOrId.getText().toString().trim();
                            if (raw.length() == 0) return;
                            try {
                                JSONObject req = new JSONObject();
                                if (raw.contains("@")) req.put("email", raw);
                                else req.put("user_id", Integer.parseInt(raw));
                                req.put("role", roleVal[0]);
                                ApiClient.post(EntityDetailActivity.this, "/api/pages/" + entityId + "/manage/roles", req, new ApiClient.Callback() {
                                    @Override public void onSuccess(int c, JSONObject r) { Ui.toast(EntityDetailActivity.this, "✅ تم التعيين!"); }
                                    @Override public void onError(int c, String m) { Ui.toast(EntityDetailActivity.this, m); }
                                });
                            } catch (Exception ignored) {}
                        }
                    })
                    .setNegativeButton(Lang.t(EntityDetailActivity.this, "إغلاق", "Fermer", "Close"), null)
                    .show();
            }
            @Override public void onError(int code, String message) { Ui.toast(EntityDetailActivity.this, message); }
        });
    }

    private void showPageFollowersDialog() {
        ApiClient.get(this, "/api/pages/" + entityId + "/manage/followers", new ApiClient.Callback() {
            @Override
            public void onSuccess(int code, JSONObject data) {
                ScrollView sv = new ScrollView(EntityDetailActivity.this);
                LinearLayout wrap = new LinearLayout(EntityDetailActivity.this);
                wrap.setOrientation(LinearLayout.VERTICAL);
                int p = Ui.dp(EntityDetailActivity.this, 14);
                wrap.setPadding(p, p, p, p);
                sv.addView(wrap);

                JSONArray fols = data.optJSONArray("followers");
                if (fols == null || fols.length() == 0) {
                    wrap.addView(Ui.sub(EntityDetailActivity.this, Lang.t(EntityDetailActivity.this, "لا يوجد متابعون بعد.", "Aucun abonné.", "No followers yet."), 13f));
                } else {
                    for (int i = 0; i < fols.length(); i++) {
                        JSONObject f = fols.optJSONObject(i);
                        if (f == null) continue;
                        final int fuid = f.optInt("id");
                        LinearLayout r = new LinearLayout(EntityDetailActivity.this);
                        r.setOrientation(LinearLayout.HORIZONTAL);
                        r.setGravity(Gravity.CENTER_VERTICAL);
                        r.setPadding(0, Ui.dp(EntityDetailActivity.this, 5), 0, 0);
                        TextView tv = Ui.sub(EntityDetailActivity.this, f.optString("name", ""), 13.5f);
                        tv.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                        r.addView(tv);
                        Button blk = Ui.dangerButton(EntityDetailActivity.this, "🚫");
                        blk.setOnClickListener(new View.OnClickListener() {
                            @Override
                            public void onClick(View v) {
                                ApiClient.post(EntityDetailActivity.this, "/api/pages/" + entityId + "/manage/followers/" + fuid + "/block", new JSONObject(), new ApiClient.Callback() {
                                    @Override public void onSuccess(int c, JSONObject d) { Ui.toast(EntityDetailActivity.this, "🚫"); }
                                    @Override public void onError(int c, String m) { Ui.toast(EntityDetailActivity.this, m); }
                                });
                            }
                        });
                        r.addView(blk);
                        wrap.addView(r);
                    }
                }

                JSONArray bans = data.optJSONArray("blocked_users");
                if (bans != null && bans.length() > 0) {
                    wrap.addView(Ui.title(EntityDetailActivity.this, "🚫 المحظورون (" + bans.length() + ")", 13.5f));
                    for (int i = 0; i < bans.length(); i++) {
                        JSONObject b = bans.optJSONObject(i);
                        if (b == null) continue;
                        final int buid = b.optInt("id");
                        Button unb = Ui.outlineButton(EntityDetailActivity.this, "🔓 " + b.optString("name", ""));
                        unb.setOnClickListener(new View.OnClickListener() {
                            @Override
                            public void onClick(View v) {
                                ApiClient.delete(EntityDetailActivity.this, "/api/pages/" + entityId + "/manage/followers/" + buid + "/block", new ApiClient.Callback() {
                                    @Override public void onSuccess(int c, JSONObject d) { Ui.toast(EntityDetailActivity.this, "🔓"); }
                                    @Override public void onError(int c, String m) { Ui.toast(EntityDetailActivity.this, m); }
                                });
                            }
                        });
                        wrap.addView(unb);
                    }
                }

                new AlertDialog.Builder(EntityDetailActivity.this)
                    .setTitle("🛡️ " + Lang.t(EntityDetailActivity.this, "متابعو الصفحة", "Abonnés de la page", "Page Followers"))
                    .setView(sv)
                    .setPositiveButton("OK", null)
                    .show();
            }
            @Override public void onError(int code, String message) { Ui.toast(EntityDetailActivity.this, message); }
        });
    }

    // ==================== GROUP + LEVEL 4 GROUP ADMIN DASHBOARD ====================
    private void renderGroup(JSONObject data) {
        final JSONObject gr = data.optJSONObject("group");
        if (gr == null) return;
        final String name = gr.optString("name", "مجموعة");
        topTitle.setText("  🏛️ " + name);

        LinearLayout hero = Ui.card(this);
        hero.setGravity(Gravity.CENTER_HORIZONTAL);

        String cover = gr.optString("cover", "");
        if (cover.length() > 0 && !"null".equals(cover)) {
            ImageView cv = new ImageView(this);
            cv.setScaleType(ImageView.ScaleType.CENTER_CROP);
            cv.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(this, 110)));
            ApiClient.loadImage(this, cover, cv, false, name);
            hero.addView(cv);
        }

        ImageView av = new ImageView(this);
        int s = Ui.dp(this, 72);
        LinearLayout.LayoutParams avlp = new LinearLayout.LayoutParams(s, s);
        avlp.topMargin = Ui.dp(this, 6);
        av.setLayoutParams(avlp);
        ApiClient.loadImage(this, gr.optString("avatar", ""), av, true, name);
        hero.addView(av);

        hero.addView(Ui.title(this, "🏛️ " + name, 18f));
        String priv = "private".equals(gr.optString("privacy", "public"))
            ? Lang.t(this, "🔒 جروب خاص", "🔒 Groupe privé", "🔒 Private Group")
            : Lang.t(this, "🌍 جروب عام", "🌍 Groupe public", "🌍 Public Group");
        hero.addView(Ui.sub(this, priv + "  ·  👥 " + gr.optInt("members_count", 0) + " " + Lang.t(this, "عضو", "membres", "members"), 13f));
        String desc = gr.optString("description", "");
        if (desc.length() > 0 && !"null".equals(desc)) {
            TextView dTv = Ui.sub(this, desc, 13f);
            dTv.setGravity(Gravity.CENTER);
            hero.addView(dTv);
        }

        final String mStatus = gr.optString("membership_status", "none");
        final boolean isMember = ApiClient.isLoggedIn(this) && ("approved".equals(mStatus) || gr.optBoolean("is_member", false) || gr.optBoolean("is_owner", false));
        final boolean canManage = ApiClient.isLoggedIn(this) && (gr.optBoolean("can_manage", false) || gr.optBoolean("is_owner", false) || ApiClient.getCachedUser(this).optBoolean("is_super_admin", false));

        if (ApiClient.isLoggedIn(this)) {
            LinearLayout gRow = new LinearLayout(this);
            gRow.setOrientation(LinearLayout.HORIZONTAL);
            LinearLayout.LayoutParams grlp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            grlp.topMargin = Ui.dp(this, 10);
            gRow.setLayoutParams(grlp);

            String joinLabel;
            if (isMember) joinLabel = "✓ " + Lang.t(this, "عضو (مغادرة)", "Membre (Quitter)", "Member (Leave)");
            else if ("pending".equals(mStatus)) joinLabel = "⏳ " + Lang.t(this, "قيد المراجعة", "En attente", "Pending");
            else if ("private".equals(gr.optString("privacy"))) joinLabel = "🔑 " + Lang.t(this, "طلب الانضمام", "Demander l'accès", "Request Join");
            else joinLabel = "➕ " + Lang.t(this, "انضمام للجروب", "Rejoindre", "Join Group");

            Button joinBtn = isMember ? Ui.outlineButton(this, joinLabel) : Ui.primaryButton(this, joinLabel);
            LinearLayout.LayoutParams jlp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            jlp.setMarginEnd(Ui.dp(this, 6));
            joinBtn.setLayoutParams(jlp);
            joinBtn.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    String ep = isMember ? ("/api/groups/" + entityId + "/leave") : ("/api/groups/" + entityId + "/join");
                    ApiClient.post(EntityDetailActivity.this, ep, new JSONObject(), new ApiClient.Callback() {
                        @Override
                        public void onSuccess(int code, JSONObject res) {
                            Ui.toast(EntityDetailActivity.this, res.optString("message", "✓"));
                            loadData();
                        }
                        @Override public void onError(int code, String message) { Ui.toast(EntityDetailActivity.this, message); }
                    });
                }
            });
            gRow.addView(joinBtn);

            Button flagBtn = Ui.outlineButton(this, "🚩");
            flagBtn.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    Ui.showReportDialog(EntityDetailActivity.this, "group", entityId, name);
                }
            });
            gRow.addView(flagBtn);
            hero.addView(gRow);

            if (canManage) {
                Button manageBtn = Ui.goldButton(this, managePanelOpen
                    ? Lang.t(this, "▲ إخفاء لوحة إدارة المجموعة", "▲ Masquer gestion Groupe", "▲ Hide Group Dashboard")
                    : Lang.t(this, "⚙️ لوحة إدارة المجموعة (الإعدادات / الأعضاء / الطلبات)", "⚙️ Tableau de bord Groupe", "⚙️ Group Admin Dashboard"));
                LinearLayout.LayoutParams mglp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                mglp.topMargin = Ui.dp(this, 8);
                manageBtn.setLayoutParams(mglp);
                manageBtn.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        managePanelOpen = !managePanelOpen;
                        loadData();
                    }
                });
                hero.addView(manageBtn);
            }
        }
        bodyContainer.addView(hero);

        if (canManage && managePanelOpen) {
            bodyContainer.addView(buildGroupAdminDashboard(gr));
        }

        // Pending Join Requests for Group Admins
        JSONArray pendingReqs = data.optJSONArray("pending_requests");
        if (pendingReqs != null && pendingReqs.length() > 0) {
            LinearLayout reqCard = Ui.card(this);
            reqCard.addView(Ui.title(this, "🔑 " + Lang.t(this, "طلبات الولوج المعلقة", "Demandes d'adhésion", "Pending Join Requests") + " (" + pendingReqs.length() + ")", 15f));
            for (int i = 0; i < pendingReqs.length(); i++) {
                JSONObject reqItem = pendingReqs.optJSONObject(i);
                if (reqItem == null) continue;
                JSONObject ru = reqItem.optJSONObject("user");
                if (ru == null) continue;
                final int ruid = ru.optInt("id");

                LinearLayout row = new LinearLayout(this);
                row.setOrientation(LinearLayout.HORIZONTAL);
                row.setGravity(Gravity.CENTER_VERTICAL);
                row.setPadding(0, Ui.dp(this, 8), 0, Ui.dp(this, 4));

                TextView rName = Ui.title(this, ru.optString("name", ""), 13.5f);
                rName.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                row.addView(rName);

                Button okBtn = Ui.primaryButton(this, "✓");
                okBtn.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        handleGroupRequest(ruid, true);
                    }
                });
                row.addView(okBtn);

                Button noBtn = Ui.dangerButton(this, "✕");
                LinearLayout.LayoutParams nlp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                nlp.setMarginStart(Ui.dp(this, 6));
                noBtn.setLayoutParams(nlp);
                noBtn.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        handleGroupRequest(ruid, false);
                    }
                });
                row.addView(noBtn);
                reqCard.addView(row);
            }
            bodyContainer.addView(reqCard);
        }

        if (ApiClient.isLoggedIn(this) && (isMember || canManage)) {
            bodyContainer.addView(buildScopedComposer(Lang.t(this, "شارك منشوراً مع أعضاء " + name + "...", "Publier dans " + name + "...", "Share with " + name + "..."), 0, entityId));
        }

        if (data.optBoolean("can_view_posts", true)) {
            appendPostsList(data.optJSONArray("posts"));
        } else {
            bodyContainer.addView(Ui.sub(this, Lang.t(this,
                "🔒 هذه المجموعة خاصة. أرسل طلب الولوج لمشاهدة المنشورات والمشاركة.",
                "🔒 Ce groupe est privé. Demandez à rejoindre pour voir les publications.",
                "🔒 This group is private. Request to join to view posts."), 13.5f));
        }
    }

    private View buildGroupAdminDashboard(final JSONObject gr) {
        LinearLayout box = Ui.card(this);
        box.addView(Ui.title(this, "⚙️ " + Lang.t(this, "لوحة إدارة المجموعة (Level 4)", "Administration du Groupe", "Group Management Dashboard"), 15f));

        LinearLayout mediaRow = new LinearLayout(this);
        mediaRow.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams mrlp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        mrlp.topMargin = Ui.dp(this, 8);
        mediaRow.setLayoutParams(mrlp);

        Button btnAv = Ui.outlineButton(this, "📷 " + Lang.t(this, "صورة الجروب", "Photo", "Avatar"));
        LinearLayout.LayoutParams m1 = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        m1.setMarginEnd(Ui.dp(this, 6));
        btnAv.setLayoutParams(m1);
        btnAv.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Intent pick = new Intent(Intent.ACTION_GET_CONTENT);
                pick.setType("image/*");
                startActivityForResult(Intent.createChooser(pick, "Avatar"), REQ_ENTITY_AVATAR);
            }
        });
        mediaRow.addView(btnAv);

        Button btnCv = Ui.outlineButton(this, "🖼️ " + Lang.t(this, "غلاف الجروب", "Couverture", "Cover"));
        btnCv.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        btnCv.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Intent pick = new Intent(Intent.ACTION_GET_CONTENT);
                pick.setType("image/*");
                startActivityForResult(Intent.createChooser(pick, "Cover"), REQ_ENTITY_COVER);
            }
        });
        mediaRow.addView(btnCv);
        box.addView(mediaRow);

        // Edit Group Settings (Name, Description, Privacy)
        Button editGrpBtn = Ui.outlineButton(this, "✏️ " + Lang.t(this, "تعديل اسم ووصف وخصوصية المجموعة", "Modifier infos & confidentialité", "Edit Group Info & Privacy"));
        LinearLayout.LayoutParams eglp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        eglp.topMargin = Ui.dp(this, 6);
        editGrpBtn.setLayoutParams(eglp);
        editGrpBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                LinearLayout form = new LinearLayout(EntityDetailActivity.this);
                form.setOrientation(LinearLayout.VERTICAL);
                int p = Ui.dp(EntityDetailActivity.this, 14);
                form.setPadding(p, p, p, p);
                final EditText etN = Ui.input(EntityDetailActivity.this, "Name", false, false);
                etN.setText(gr.optString("name", ""));
                final EditText etD = Ui.input(EntityDetailActivity.this, "Description", false, true);
                etD.setText("null".equals(gr.optString("description", "")) ? "" : gr.optString("description", ""));
                final CheckBox cbPriv = new CheckBox(EntityDetailActivity.this);
                cbPriv.setChecked("private".equals(gr.optString("privacy", "public")));
                cbPriv.setText(Lang.t(EntityDetailActivity.this, "🔒 مجموعة خاصة (Private)", "🔒 Groupe privé", "🔒 Private Group"));
                form.addView(etN);
                form.addView(etD);
                form.addView(cbPriv);

                new AlertDialog.Builder(EntityDetailActivity.this)
                    .setTitle("✏️ " + Lang.t(EntityDetailActivity.this, "إعدادات المجموعة", "Paramètres du Groupe", "Group Settings"))
                    .setView(form)
                    .setPositiveButton(Lang.t(EntityDetailActivity.this, "حفظ", "Enregistrer", "Save"), new DialogInterface.OnClickListener() {
                        @Override
                        public void onClick(DialogInterface d, int w) {
                            try {
                                JSONObject req = new JSONObject();
                                req.put("name", etN.getText().toString().trim());
                                req.put("description", etD.getText().toString().trim());
                                req.put("privacy", cbPriv.isChecked() ? "private" : "public");
                                ApiClient.put(EntityDetailActivity.this, "/api/groups/" + entityId, req, new ApiClient.Callback() {
                                    @Override public void onSuccess(int c, JSONObject r) { loadData(); }
                                    @Override public void onError(int c, String m) { Ui.toast(EntityDetailActivity.this, m); }
                                });
                            } catch (Exception ignored) {}
                        }
                    })
                    .setNegativeButton(Lang.t(EntityDetailActivity.this, "إلغاء", "Annuler", "Cancel"), null)
                    .show();
            }
        });
        box.addView(editGrpBtn);

        // Manage Group Members & Roles & Invite
        Button memBtn = Ui.outlineButton(this, "👥 " + Lang.t(this, "إدارة الأعضاء والرتب والدعوات", "Membres, Rôles & Invitations", "Members, Roles & Invites"));
        LinearLayout.LayoutParams mmlp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        mmlp.topMargin = Ui.dp(this, 6);
        memBtn.setLayoutParams(mmlp);
        memBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                showGroupMembersDialog();
            }
        });
        box.addView(memBtn);

        // Delete Group
        Button delGrpBtn = Ui.dangerButton(this, "🗑️ " + Lang.t(this, "حذف المجموعة نهائياً", "Supprimer le groupe", "Delete Group"));
        LinearLayout.LayoutParams dlp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        dlp.topMargin = Ui.dp(this, 6);
        delGrpBtn.setLayoutParams(dlp);
        delGrpBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                new AlertDialog.Builder(EntityDetailActivity.this)
                    .setTitle("🗑️ " + Lang.t(EntityDetailActivity.this, "تأكيد حذف المجموعة", "Supprimer le groupe ?", "Delete Group?"))
                    .setPositiveButton(Lang.t(EntityDetailActivity.this, "حذف", "Supprimer", "Delete"), new DialogInterface.OnClickListener() {
                        @Override
                        public void onClick(DialogInterface d, int w) {
                            ApiClient.delete(EntityDetailActivity.this, "/api/groups/" + entityId, new ApiClient.Callback() {
                                @Override public void onSuccess(int c, JSONObject r) { finish(); }
                                @Override public void onError(int c, String m) { Ui.toast(EntityDetailActivity.this, m); }
                            });
                        }
                    })
                    .setNegativeButton(Lang.t(EntityDetailActivity.this, "إلغاء", "Annuler", "Cancel"), null)
                    .show();
            }
        });
        box.addView(delGrpBtn);
        return box;
    }

    private void showGroupMembersDialog() {
        ApiClient.get(this, "/api/groups/" + entityId + "/manage/members", new ApiClient.Callback() {
            @Override
            public void onSuccess(int code, JSONObject data) {
                ScrollView sv = new ScrollView(EntityDetailActivity.this);
                LinearLayout wrap = new LinearLayout(EntityDetailActivity.this);
                wrap.setOrientation(LinearLayout.VERTICAL);
                int p = Ui.dp(EntityDetailActivity.this, 14);
                wrap.setPadding(p, p, p, p);
                sv.addView(wrap);

                final EditText etInvite = Ui.input(EntityDetailActivity.this, Lang.t(EntityDetailActivity.this, "دعوة عضو بالبريد أو ID...", "Inviter par email ou ID...", "Invite by email or ID..."), false, false);
                wrap.addView(etInvite);

                JSONArray members = data.optJSONArray("members");
                if (members != null) {
                    for (int i = 0; i < members.length(); i++) {
                        JSONObject m = members.optJSONObject(i);
                        if (m == null) continue;
                        JSONObject mu = m.optJSONObject("user") != null ? m.optJSONObject("user") : m;
                        final int muid = mu.optInt("id", m.optInt("user_id"));
                        final String mname = mu.optString("name", "#" + muid);
                        final String mrole = m.optString("role", "member");

                        LinearLayout r = new LinearLayout(EntityDetailActivity.this);
                        r.setOrientation(LinearLayout.HORIZONTAL);
                        r.setGravity(Gravity.CENTER_VERTICAL);
                        r.setPadding(0, Ui.dp(EntityDetailActivity.this, 6), 0, 0);
                        TextView tv = Ui.sub(EntityDetailActivity.this, mname + " (" + mrole + ")", 13f);
                        tv.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                        r.addView(tv);

                        if (!"owner".equals(mrole)) {
                            Button actBtn = Ui.outlineButton(EntityDetailActivity.this, "⚙️");
                            actBtn.setOnClickListener(new View.OnClickListener() {
                                @Override
                                public void onClick(View v) {
                                    final String[] acts = new String[]{"promote_admin", "promote_moderator", "demote_member", "kick", "ban"};
                                    new AlertDialog.Builder(EntityDetailActivity.this)
                                        .setTitle(mname)
                                        .setItems(acts, new DialogInterface.OnClickListener() {
                                            @Override
                                            public void onClick(DialogInterface d, int w) {
                                                try {
                                                    JSONObject req = new JSONObject();
                                                    req.put("action", acts[w]);
                                                    ApiClient.post(EntityDetailActivity.this, "/api/groups/" + entityId + "/members/" + muid, req, new ApiClient.Callback() {
                                                        @Override public void onSuccess(int c, JSONObject r) { Ui.toast(EntityDetailActivity.this, "✓"); }
                                                        @Override public void onError(int c, String m) { Ui.toast(EntityDetailActivity.this, m); }
                                                    });
                                                } catch (Exception ignored) {}
                                            }
                                        }).show();
                                }
                            });
                            r.addView(actBtn);
                        }
                        wrap.addView(r);
                    }
                }

                new AlertDialog.Builder(EntityDetailActivity.this)
                    .setTitle("👥 " + Lang.t(EntityDetailActivity.this, "أعضاء المجموعة", "Membres du Groupe", "Group Members"))
                    .setView(sv)
                    .setPositiveButton(Lang.t(EntityDetailActivity.this, "➕ دعوة/إضافة", "➕ Inviter", "➕ Invite"), new DialogInterface.OnClickListener() {
                        @Override
                        public void onClick(DialogInterface d, int w) {
                            String raw = etInvite.getText().toString().trim();
                            if (raw.length() == 0) return;
                            try {
                                JSONObject req = new JSONObject();
                                if (raw.contains("@")) req.put("email", raw);
                                else req.put("user_id", Integer.parseInt(raw));
                                ApiClient.post(EntityDetailActivity.this, "/api/groups/" + entityId + "/manage/members/invite", req, new ApiClient.Callback() {
                                    @Override public void onSuccess(int c, JSONObject r) { Ui.toast(EntityDetailActivity.this, "✅ تمت الإضافة!"); loadData(); }
                                    @Override public void onError(int c, String m) { Ui.toast(EntityDetailActivity.this, m); }
                                });
                            } catch (Exception ignored) {}
                        }
                    })
                    .setNegativeButton(Lang.t(EntityDetailActivity.this, "إغلاق", "Fermer", "Close"), null)
                    .show();
            }
            @Override public void onError(int code, String message) { Ui.toast(EntityDetailActivity.this, message); }
        });
    }

    private void handleGroupRequest(int userId, boolean approve) {
        String action = approve ? "approve" : "reject";
        ApiClient.post(this, "/api/groups/" + entityId + "/requests/" + userId + "/" + action, new JSONObject(), new ApiClient.Callback() {
            @Override
            public void onSuccess(int code, JSONObject data) {
                Ui.toast(EntityDetailActivity.this, Lang.t(EntityDetailActivity.this, "✅ تم تحديث طلب العضوية.", "✅ Demande mise à jour.", "✅ Request updated."));
                loadData();
            }
            @Override
            public void onError(int code, String message) {
                Ui.toast(EntityDetailActivity.this, message);
            }
        });
    }

    private View buildScopedComposer(String hint, final int pageId, final int groupId) {
        LinearLayout box = Ui.card(this);
        final EditText et = Ui.input(this, hint, false, true);
        box.addView(et);

        photoBadgeTv = Ui.sub(this, Lang.t(this, "📷 تم إرفاق صورة — اضغط لإلغائها ✕", "📷 Photo jointe — toucher pour retirer ✕", "📷 Photo attached — tap to remove ✕"), 12f);
        photoBadgeTv.setVisibility(View.GONE);
        photoBadgeTv.setPadding(0, Ui.dp(this, 6), 0, 0);
        photoBadgeTv.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                pendingPhotoDataUrl = null;
                photoBadgeTv.setVisibility(View.GONE);
            }
        });
        box.addView(photoBadgeTv);

        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        rlp.topMargin = Ui.dp(this, 8);
        row.setLayoutParams(rlp);

        Button picBtn = Ui.outlineButton(this, "📷 " + Lang.t(this, "صورة", "Photo", "Photo"));
        LinearLayout.LayoutParams plp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        plp.setMarginEnd(Ui.dp(this, 8));
        picBtn.setLayoutParams(plp);
        picBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Intent pick = new Intent(Intent.ACTION_GET_CONTENT);
                pick.setType("image/*");
                startActivityForResult(Intent.createChooser(pick, "Photo"), REQ_POST_PHOTO);
            }
        });
        row.addView(picBtn);

        Button pubBtn = Ui.primaryButton(this, "🚀 " + Lang.t(this, "نشر الآن", "Publier", "Publish"));
        pubBtn.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        pubBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                String txt = et.getText().toString().trim();
                if (txt.length() == 0 && pendingPhotoDataUrl == null) return;
                try {
                    JSONObject p = new JSONObject();
                    p.put("body", txt);
                    if (pageId > 0) p.put("page_id", pageId);
                    if (groupId > 0) p.put("group_id", groupId);
                    if (pendingPhotoDataUrl != null) p.put("image", pendingPhotoDataUrl);

                    ApiClient.post(EntityDetailActivity.this, "/api/posts", p, new ApiClient.Callback() {
                        @Override
                        public void onSuccess(int code, JSONObject data) {
                            pendingPhotoDataUrl = null;
                            Ui.toast(EntityDetailActivity.this, Lang.t(EntityDetailActivity.this, "✅ تم النشر بنجاح!", "✅ Publié !", "✅ Published!"));
                            loadData();
                        }
                        @Override
                        public void onError(int code, String message) {
                            Ui.toast(EntityDetailActivity.this, message);
                        }
                    });
                } catch (Exception ignored) {}
            }
        });
        row.addView(pubBtn);
        box.addView(row);
        return box;
    }

    private void appendPostsList(JSONArray posts) {
        if (posts == null || posts.length() == 0) {
            bodyContainer.addView(Ui.sub(this, Lang.t(this, "لا توجد منشورات بعد.", "Aucune publication.", "No posts yet."), 13.5f));
            return;
        }
        for (int i = 0; i < posts.length(); i++) {
            JSONObject p = posts.optJSONObject(i);
            if (p != null) {
                bodyContainer.addView(Ui.buildPostCard(this, p, new Runnable() {
                    @Override
                    public void run() {
                        loadData();
                    }
                }));
            }
        }
    }

    private void openDirectMessenger(int userId, final String partnerName, final String partnerAvatar, final boolean online) {
        try {
            JSONObject payload = new JSONObject();
            payload.put("user_id", userId);
            ApiClient.post(this, "/api/conversations/direct", payload, new ApiClient.Callback() {
                @Override
                public void onSuccess(int code, JSONObject data) {
                    JSONObject conv = data.optJSONObject("conversation");
                    int cid = conv != null ? conv.optInt("id") : data.optInt("conversation_id", 0);
                    if (cid > 0) {
                        Intent i = new Intent(EntityDetailActivity.this, ChatActivity.class);
                        i.putExtra("conversation_id", cid);
                        i.putExtra("partner_name", partnerName);
                        i.putExtra("partner_avatar", partnerAvatar);
                        i.putExtra("partner_online", online);
                        startActivity(i);
                    }
                }
                @Override
                public void onError(int code, String message) {
                    Ui.toast(EntityDetailActivity.this, message);
                }
            });
        } catch (Exception ignored) {}
    }
}
