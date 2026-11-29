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
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import org.json.JSONArray;
import org.json.JSONObject;

public class EntityDetailActivity extends Activity {
    private static final int REQ_POST_PHOTO = 701;

    private String mode = "user";
    private int entityId = 0;
    private LinearLayout bodyContainer;
    private TextView topTitle;
    private String pendingPhotoDataUrl = null;
    private TextView photoBadgeTv = null;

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
        if (requestCode == REQ_POST_PHOTO && resultCode == RESULT_OK && data != null && data.getData() != null) {
            Uri u = data.getData();
            String enc = ApiClient.encodeUriToDataUrl(this, u, 950);
            if (enc != null) {
                pendingPhotoDataUrl = enc;
                if (photoBadgeTv != null) photoBadgeTv.setVisibility(View.VISIBLE);
            }
        }
    }

    private void loadData() {
        bodyContainer.removeAllViews();
        bodyContainer.addView(Ui.sub(this, "⏳ جاري جلب البيانات...", 14f));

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

    private void renderUser(JSONObject data) {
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
        if (ApiClient.isLoggedIn(this) && entityId != myId) {
            LinearLayout btns = new LinearLayout(this);
            btns.setOrientation(LinearLayout.HORIZONTAL);
            LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            blp.topMargin = Ui.dp(this, 12);
            btns.setLayoutParams(blp);

            Button msgBtn = Ui.primaryButton(this, "💬 مراسلة بالمسنجر");
            LinearLayout.LayoutParams mlp = new LinearLayout.LayoutParams(0, Ui.dp(this, 40), 1f);
            mlp.setMarginEnd(Ui.dp(this, 6));
            msgBtn.setLayoutParams(mlp);
            msgBtn.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    openDirectMessenger(entityId, name, u.optString("avatar", ""), u.optBoolean("is_online", false));
                }
            });
            btns.addView(msgBtn);

            String fStatus = data.optString("friendship_status", "none");
            String fLabel = "friends".equals(fStatus) ? "✓ أصدقاء" : ("sent".equals(fStatus) ? "⏳ طُلب الصداقة" : "➕ إضافة صديق");
            final Button friendBtn = Ui.goldButton(this, fLabel);
            friendBtn.setLayoutParams(new LinearLayout.LayoutParams(0, Ui.dp(this, 40), 1f));
            if ("none".equals(fStatus)) {
                friendBtn.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        try {
                            JSONObject b = new JSONObject();
                            b.put("receiver_id", entityId);
                            ApiClient.post(EntityDetailActivity.this, "/api/friends/request", b, new ApiClient.Callback() {
                                @Override
                                public void onSuccess(int code, JSONObject res) {
                                    Ui.toast(EntityDetailActivity.this, "تم إرسال طلب الصداقة!");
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
            }
            btns.addView(friendBtn);
            hero.addView(btns);
        }

        bodyContainer.addView(hero);
        appendPostsList(data.optJSONArray("posts"));
    }

    private void renderPage(JSONObject data) {
        final JSONObject pg = data.optJSONObject("page");
        if (pg == null) return;
        final String name = pg.optString("name", "صفحة");
        topTitle.setText("  🚩 " + name);

        LinearLayout hero = Ui.card(this);
        hero.setGravity(Gravity.CENTER_HORIZONTAL);

        ImageView av = new ImageView(this);
        int s = Ui.dp(this, 72);
        av.setLayoutParams(new LinearLayout.LayoutParams(s, s));
        ApiClient.loadImage(this, pg.optString("avatar", ""), av, true, name);
        hero.addView(av);

        hero.addView(Ui.title(this, "🚩 " + name, 18f));
        hero.addView(Ui.sub(this, pg.optString("category", "صفحة عامة") + "  ·  👥 " + pg.optInt("followers_count", 0) + " متابع", 13f));
        String desc = pg.optString("description", "");
        if (desc.length() > 0 && !"null".equals(desc)) {
            TextView dTv = Ui.sub(this, desc, 13f);
            dTv.setGravity(Gravity.CENTER);
            hero.addView(dTv);
        }

        if (ApiClient.isLoggedIn(this)) {
            boolean isFollowing = pg.optBoolean("is_following", false);
            Button followBtn = isFollowing ? Ui.outlineButton(this, "✓ متابَع (إلغاء المتابعة)") : Ui.primaryButton(this, "👍 إعجاب ومتابعة الصفحة");
            LinearLayout.LayoutParams flp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(this, 40));
            flp.topMargin = Ui.dp(this, 10);
            followBtn.setLayoutParams(flp);
            followBtn.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    ApiClient.post(EntityDetailActivity.this, "/api/pages/" + entityId + "/follow", new JSONObject(), new ApiClient.Callback() {
                        @Override
                        public void onSuccess(int code, JSONObject res) {
                            loadData();
                        }
                        @Override
                        public void onError(int code, String message) {
                            Ui.toast(EntityDetailActivity.this, message);
                        }
                    });
                }
            });
            hero.addView(followBtn);
        }
        bodyContainer.addView(hero);

        if (ApiClient.isLoggedIn(this) && pg.optBoolean("can_publish", false)) {
            bodyContainer.addView(buildScopedComposer("انشر باسم صفحة " + name + "...", entityId, 0));
        }

        appendPostsList(data.optJSONArray("posts"));
    }

    private void renderGroup(JSONObject data) {
        final JSONObject gr = data.optJSONObject("group");
        if (gr == null) return;
        final String name = gr.optString("name", "مجموعة");
        topTitle.setText("  🏛️ " + name);

        LinearLayout hero = Ui.card(this);
        hero.setGravity(Gravity.CENTER_HORIZONTAL);

        ImageView av = new ImageView(this);
        int s = Ui.dp(this, 72);
        av.setLayoutParams(new LinearLayout.LayoutParams(s, s));
        ApiClient.loadImage(this, gr.optString("avatar", ""), av, true, name);
        hero.addView(av);

        hero.addView(Ui.title(this, "🏛️ " + name, 18f));
        String priv = "private".equals(gr.optString("privacy", "public")) ? "🔒 جروب خاص" : "🌍 جروب عام";
        hero.addView(Ui.sub(this, priv + "  ·  👥 " + gr.optInt("members_count", 0) + " عضو", 13f));
        String desc = gr.optString("description", "");
        if (desc.length() > 0 && !"null".equals(desc)) {
            TextView dTv = Ui.sub(this, desc, 13f);
            dTv.setGravity(Gravity.CENTER);
            hero.addView(dTv);
        }

        String mStatus = gr.optString("membership_status", "none");
        boolean isMember = ApiClient.isLoggedIn(this) && ("approved".equals(mStatus) || gr.optBoolean("is_member", false) || gr.optBoolean("is_owner", false));
        if (ApiClient.isLoggedIn(this)) {
            String joinLabel;
            if (isMember) joinLabel = "✓ عضو في المجموعة (مغادرة)";
            else if ("pending".equals(mStatus)) joinLabel = "⏳ طلب الولوج قيد المراجعة (إلغاء)";
            else if ("private".equals(gr.optString("privacy"))) joinLabel = "🔑 إرسال طلب الولوج للمجموعة";
            else joinLabel = "➕ الانضمام الفوري للمجموعة";

            Button joinBtn = isMember ? Ui.outlineButton(this, joinLabel) : Ui.primaryButton(this, joinLabel);
            LinearLayout.LayoutParams jlp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(this, 40));
            jlp.topMargin = Ui.dp(this, 10);
            joinBtn.setLayoutParams(jlp);
            joinBtn.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    ApiClient.post(EntityDetailActivity.this, "/api/groups/" + entityId + "/join", new JSONObject(), new ApiClient.Callback() {
                        @Override
                        public void onSuccess(int code, JSONObject res) {
                            String msg = res.optString("message", "تم تحديث العضوية");
                            Ui.toast(EntityDetailActivity.this, msg);
                            loadData();
                        }
                        @Override
                        public void onError(int code, String message) {
                            Ui.toast(EntityDetailActivity.this, message);
                        }
                    });
                }
            });
            hero.addView(joinBtn);
        }
        bodyContainer.addView(hero);

        // Pending Join Requests for Group Admins
        JSONArray pendingReqs = data.optJSONArray("pending_requests");
        if (pendingReqs != null && pendingReqs.length() > 0) {
            LinearLayout reqCard = Ui.card(this);
            reqCard.addView(Ui.title(this, "🔑 طلبات الولوج المعلقة (" + pendingReqs.length() + ")", 15f));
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

                Button okBtn = Ui.primaryButton(this, "✓ قبول");
                okBtn.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        handleGroupRequest(ruid, true);
                    }
                });
                row.addView(okBtn);

                Button noBtn = Ui.dangerButton(this, "✕ رفض");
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

        if (ApiClient.isLoggedIn(this) && (isMember || ApiClient.getCachedUser(this).optBoolean("is_super_admin", false))) {
            bodyContainer.addView(buildScopedComposer("شارك منشوراً مع أعضاء " + name + "...", 0, entityId));
        }

        if (data.optBoolean("can_view_posts", true)) {
            appendPostsList(data.optJSONArray("posts"));
        } else {
            bodyContainer.addView(Ui.sub(this, "🔒 هذه المجموعة خاصة. أرسل طلب الولوج لمشاهدة المنشورات والمشاركة.", 13.5f));
        }
    }

    private void handleGroupRequest(int userId, boolean approve) {
        String action = approve ? "approve" : "reject";
        ApiClient.post(this, "/api/groups/" + entityId + "/requests/" + userId + "/" + action, new JSONObject(), new ApiClient.Callback() {
            @Override
            public void onSuccess(int code, JSONObject data) {
                Ui.toast(EntityDetailActivity.this, "تم تحديث طلب العضوية.");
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

        photoBadgeTv = Ui.sub(this, "📷 تم إرفاق صورة — اضغط لإلغائها ✕", 12f);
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

        Button picBtn = Ui.outlineButton(this, "📷 صورة");
        LinearLayout.LayoutParams plp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, Ui.dp(this, 38));
        plp.setMarginEnd(Ui.dp(this, 8));
        picBtn.setLayoutParams(plp);
        picBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Intent pick = new Intent(Intent.ACTION_GET_CONTENT);
                pick.setType("image/*");
                startActivityForResult(Intent.createChooser(pick, "اختر صورة"), REQ_POST_PHOTO);
            }
        });
        row.addView(picBtn);

        Button pubBtn = Ui.primaryButton(this, "🚀 نشر الآن");
        pubBtn.setLayoutParams(new LinearLayout.LayoutParams(0, Ui.dp(this, 38), 1f));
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
                            Ui.toast(EntityDetailActivity.this, "تم النشر بنجاح!");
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
            bodyContainer.addView(Ui.sub(this, "لا توجد منشورات بعد.", 13.5f));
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
