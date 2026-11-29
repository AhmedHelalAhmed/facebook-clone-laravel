package dz.setifbook.lite;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.DialogInterface;
import android.content.Intent;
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

public class PostCommentsActivity extends Activity {
    private int postId;
    private JSONObject postObj;
    private LinearLayout contentBox;
    private EditText etComment;
    private int replyToParentId = 0;
    private TextView tvReplyHint;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!ApiClient.isLoggedIn(this)) {
            Ui.toast(this, Lang.t(this,
                "🔒 التعليقات مخصصة للأعضاء المسجلين فقط.",
                "🔒 Commentaires réservés aux membres connectés.",
                "🔒 Comments are for signed-in members only."));
            finish();
            return;
        }
        postId = getIntent().getIntExtra("post_id", 0);
        try {
            String raw = getIntent().getStringExtra("post_json");
            if (raw != null && raw.length() > 0) postObj = new JSONObject(raw);
        } catch (Exception ignored) {}

        buildUi();
        loadComments();
    }

    private void buildUi() {
        Lang.applyDirection(this);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Ui.bgPage(this));

        Button refreshBtn = Ui.topActionChip(this, "🔄", false);
        refreshBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                loadComments();
            }
        });

        root.addView(Ui.cleanTopBar(
            this,
            "💬 " + Lang.t(this, "المنشور والتعليقات", "Publication & Commentaires", "Post & Comments"),
            new Runnable() {
                @Override
                public void run() {
                    finish();
                }
            },
            new View[]{refreshBtn},
            (TextView[]) null
        ));

        ScrollView sv = new ScrollView(this);
        sv.setFillViewport(true);
        contentBox = new LinearLayout(this);
        contentBox.setOrientation(LinearLayout.VERTICAL);
        int cp = Ui.dp(this, 12);
        contentBox.setPadding(cp, cp, cp, cp);
        sv.addView(contentBox);
        root.addView(sv, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        tvReplyHint = new TextView(this);
        tvReplyHint.setVisibility(View.GONE);
        tvReplyHint.setBackgroundColor(Ui.GOLD);
        tvReplyHint.setTextColor(0xFFFFFFFF);
        tvReplyHint.setPadding(Ui.dp(this, 12), Ui.dp(this, 5), Ui.dp(this, 12), Ui.dp(this, 5));
        tvReplyHint.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                replyToParentId = 0;
                tvReplyHint.setVisibility(View.GONE);
            }
        });
        root.addView(tvReplyHint);

        LinearLayout bar = new LinearLayout(this);
        bar.setOrientation(LinearLayout.HORIZONTAL);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        bar.setBackgroundColor(Ui.bgCard(this));
        bar.setPadding(Ui.dp(this, 8), Ui.dp(this, 8), Ui.dp(this, 8), Ui.dp(this, 8));

        etComment = Ui.input(this, Lang.t(this, "اكتب تعليقاً...", "Écrire un commentaire...", "Write a comment..."), false, false);
        LinearLayout.LayoutParams elp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        elp.setMarginEnd(Ui.dp(this, 6));
        etComment.setLayoutParams(elp);
        bar.addView(etComment);

        Button send = Ui.primaryButton(this, Lang.t(this, "نشر ➤", "Envoyer ➤", "Post ➤"));
        send.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                submitComment();
            }
        });
        bar.addView(send);

        root.addView(bar);
        setContentView(root);
    }

    private void loadComments() {
        contentBox.removeAllViews();
        if (postObj != null) {
            contentBox.addView(Ui.buildPostCard(this, postObj, new Runnable() {
                @Override
                public void run() {
                    finish();
                }
            }));
        }

        final TextView loading = Ui.sub(this, Lang.t(this, "⏳ جاري تحميل التعليقات...", "⏳ Chargement des commentaires...", "⏳ Loading comments..."), 13f);
        contentBox.addView(loading);

        ApiClient.get(this, "/api/posts/" + postId + "/comments", new ApiClient.Callback() {
            @Override
            public void onSuccess(int code, JSONObject data) {
                contentBox.removeView(loading);
                JSONObject fetchedPost = data.optJSONObject("post");
                if (postObj == null && fetchedPost != null) {
                    postObj = fetchedPost;
                    contentBox.addView(Ui.buildPostCard(PostCommentsActivity.this, postObj, new Runnable() {
                        @Override
                        public void run() {
                            finish();
                        }
                    }), 0);
                }

                JSONArray comments = data.optJSONArray("comments");
                if (comments == null || comments.length() == 0) {
                    contentBox.addView(Ui.sub(PostCommentsActivity.this, Lang.t(PostCommentsActivity.this, "لا توجد تعليقات بعد. كن أول المعلقين!", "Aucun commentaire pour le moment.", "No comments yet. Be the first!"), 13.5f));
                    return;
                }
                for (int i = 0; i < comments.length(); i++) {
                    JSONObject c = comments.optJSONObject(i);
                    if (c != null) {
                        contentBox.addView(renderCommentCard(c, false));
                        JSONArray replies = c.optJSONArray("replies");
                        if (replies != null) {
                            for (int r = 0; r < replies.length(); r++) {
                                JSONObject rep = replies.optJSONObject(r);
                                if (rep != null) contentBox.addView(renderCommentCard(rep, true));
                            }
                        }
                    }
                }
            }

            @Override
            public void onError(int code, String message) {
                loading.setText(message);
            }
        });
    }

    private View renderCommentCard(final JSONObject c, boolean isReply) {
        LinearLayout card = Ui.card(this);
        if (isReply) {
            LinearLayout.LayoutParams lp = (LinearLayout.LayoutParams) card.getLayoutParams();
            lp.setMarginStart(Ui.dp(this, 22));
            card.setLayoutParams(lp);
        }

        final JSONObject u = c.optJSONObject("author") != null ? c.optJSONObject("author") : c.optJSONObject("user");
        final int uid = u != null ? u.optInt("id", 0) : 0;
        final String uname = u != null ? u.optString("name", "مستخدم") : "مستخدم";
        String uav = u != null ? u.optString("avatar", "") : "";

        LinearLayout head = new LinearLayout(this);
        head.setOrientation(LinearLayout.HORIZONTAL);
        head.setGravity(Gravity.CENTER_VERTICAL);

        ImageView av = new ImageView(this);
        int s = Ui.dp(this, 32);
        LinearLayout.LayoutParams alp = new LinearLayout.LayoutParams(s, s);
        alp.setMarginEnd(Ui.dp(this, 8));
        av.setLayoutParams(alp);
        ApiClient.loadImage(this, uav, av, true, uname);
        head.addView(av);

        TextView nameTv = Ui.title(this, uname + (u != null && u.optBoolean("is_doctor", false) ? " 🩺" : ""), 13.5f);
        nameTv.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        if (uid > 0) {
            nameTv.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    Intent pi = new Intent(PostCommentsActivity.this, EntityDetailActivity.class);
                    pi.putExtra("mode", "user");
                    pi.putExtra("id", uid);
                    startActivity(pi);
                }
            });
        }
        head.addView(nameTv);

        head.addView(Ui.sub(this, Ui.shortTime(this, c.optString("created_at", "")), 11f));
        card.addView(head);

        final String curBody = c.optString("body", "");
        TextView bodyTv = new TextView(this);
        bodyTv.setText(curBody);
        bodyTv.setTextColor(Ui.textPrimary(this));
        bodyTv.setTextSize(14f);
        bodyTv.setPadding(0, Ui.dp(this, 6), 0, Ui.dp(this, 6));
        card.addView(bodyTv);

        LinearLayout actions = new LinearLayout(this);
        actions.setOrientation(LinearLayout.HORIZONTAL);

        final int cid = c.optInt("id");
        final Button likeBtn = Ui.outlineButton(this, "❤️ " + c.optInt("likes_count", 0));
        likeBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                ApiClient.post(PostCommentsActivity.this, "/api/comments/" + cid + "/like", new JSONObject(), new ApiClient.Callback() {
                    @Override
                    public void onSuccess(int code, JSONObject data) {
                        likeBtn.setText("❤️ " + data.optInt("likes_count", 0));
                    }
                    @Override
                    public void onError(int code, String message) {}
                });
            }
        });
        actions.addView(likeBtn);

        if (!isReply) {
            Button repBtn = Ui.outlineButton(this, "↩️ " + Lang.t(this, "رد", "Répondre", "Reply"));
            LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            rlp.setMarginStart(Ui.dp(this, 6));
            repBtn.setLayoutParams(rlp);
            repBtn.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    replyToParentId = cid;
                    tvReplyHint.setText("↩️ " + Lang.t(PostCommentsActivity.this, "الرد على ", "Réponse à ", "Replying to ") + uname + " — ✕");
                    tvReplyHint.setVisibility(View.VISIBLE);
                    etComment.requestFocus();
                }
            });
            actions.addView(repBtn);
        }

        int myId = ApiClient.getCachedUser(this).optInt("id", -1);
        boolean isMine = c.optBoolean("is_mine", false) || (uid > 0 && uid == myId);
        if (isMine || c.optBoolean("can_edit", false)) {
            Button editBtn = Ui.outlineButton(this, "✏️");
            LinearLayout.LayoutParams elp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            elp.setMarginStart(Ui.dp(this, 6));
            editBtn.setLayoutParams(elp);
            editBtn.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    promptEditComment(cid, curBody);
                }
            });
            actions.addView(editBtn);
        }

        if (c.optBoolean("can_delete", isMine)) {
            Button delBtn = Ui.dangerButton(this, "🗑️");
            LinearLayout.LayoutParams dlp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            dlp.setMarginStart(Ui.dp(this, 6));
            delBtn.setLayoutParams(dlp);
            delBtn.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    ApiClient.delete(PostCommentsActivity.this, "/api/comments/" + cid, new ApiClient.Callback() {
                        @Override
                        public void onSuccess(int code, JSONObject data) {
                            loadComments();
                        }
                        @Override
                        public void onError(int code, String message) {
                            Ui.toast(PostCommentsActivity.this, message);
                        }
                    });
                }
            });
            actions.addView(delBtn);
        } else {
            Button flagBtn = Ui.outlineButton(this, "🚩");
            LinearLayout.LayoutParams flp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            flp.setMarginStart(Ui.dp(this, 6));
            flagBtn.setLayoutParams(flp);
            flagBtn.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    Ui.showReportDialog(PostCommentsActivity.this, "comment", cid, uname);
                }
            });
            actions.addView(flagBtn);
        }

        card.addView(actions);
        return card;
    }

    private void promptEditComment(final int commentId, String initialBody) {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        int p = Ui.dp(this, 14);
        box.setPadding(p, p, p, p);
        final EditText et = Ui.input(this, "", false, true);
        et.setText(initialBody);
        box.addView(et);

        new AlertDialog.Builder(this)
            .setTitle("✏️ " + Lang.t(this, "تعديل التعليق", "Modifier le commentaire", "Edit Comment"))
            .setView(box)
            .setPositiveButton(Lang.t(this, "حفظ", "Enregistrer", "Save"), new DialogInterface.OnClickListener() {
                @Override
                public void onClick(DialogInterface dialog, int which) {
                    try {
                        JSONObject req = new JSONObject();
                        req.put("body", et.getText().toString().trim());
                        ApiClient.put(PostCommentsActivity.this, "/api/comments/" + commentId, req, new ApiClient.Callback() {
                            @Override
                            public void onSuccess(int code, JSONObject data) {
                                loadComments();
                            }
                            @Override
                            public void onError(int code, String message) {
                                Ui.toast(PostCommentsActivity.this, message);
                            }
                        });
                    } catch (Exception ignored) {}
                }
            })
            .setNegativeButton(Lang.t(this, "إلغاء", "Annuler", "Cancel"), null)
            .show();
    }

    private void submitComment() {
        String txt = etComment.getText().toString().trim();
        if (txt.length() == 0) return;
        try {
            JSONObject payload = new JSONObject();
            payload.put("body", txt);
            if (replyToParentId > 0) payload.put("parent_id", replyToParentId);
            etComment.setText("");
            replyToParentId = 0;
            tvReplyHint.setVisibility(View.GONE);

            ApiClient.post(this, "/api/posts/" + postId + "/comments", payload, new ApiClient.Callback() {
                @Override
                public void onSuccess(int code, JSONObject data) {
                    loadComments();
                }
                @Override
                public void onError(int code, String message) {
                    Ui.toast(PostCommentsActivity.this, message);
                }
            });
        } catch (Exception ignored) {}
    }
}
