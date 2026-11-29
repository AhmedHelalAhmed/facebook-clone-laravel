package dz.setifbook.lite;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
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

import org.json.JSONArray;
import org.json.JSONObject;

public class ChatActivity extends Activity {
    private static final int REQ_PICK_IMAGE = 901;

    private int conversationId;
    private String partnerName = "محادثة";
    private String partnerAvatar = "";
    private boolean partnerOnline = false;

    private LinearLayout messagesContainer;
    private ScrollView scrollView;
    private EditText etMessage;
    private TextView tvPhotoBadge;
    private String pendingImageDataUrl = null;
    private int lastMessageCount = -1;

    private final Handler poller = new Handler(Looper.getMainLooper());
    private boolean active = false;

    private final Runnable pollTask = new Runnable() {
        @Override
        public void run() {
            if (!active) return;
            fetchMessages(false);
            poller.postDelayed(this, 4000);
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!ApiClient.isLoggedIn(this)) {
            Ui.toast(this, Lang.t(this,
                "🔒 المسنجر مخصص للأعضاء المسجلين فقط.",
                "🔒 Messenger réservé aux membres connectés.",
                "🔒 Messenger is for signed-in members only."));
            finish();
            return;
        }
        conversationId = getIntent().getIntExtra("conversation_id", 0);
        partnerName = getIntent().getStringExtra("partner_name");
        if (partnerName == null) partnerName = "محادثة المسنجر";
        partnerAvatar = getIntent().getStringExtra("partner_avatar");
        if (partnerAvatar == null) partnerAvatar = "";
        partnerOnline = getIntent().getBooleanExtra("partner_online", false);

        buildLayout();
        fetchMessages(true);
    }

    @Override
    protected void onResume() {
        super.onResume();
        active = true;
        poller.removeCallbacks(pollTask);
        poller.postDelayed(pollTask, 4000);
    }

    @Override
    protected void onPause() {
        super.onPause();
        active = false;
        poller.removeCallbacks(pollTask);
    }

    private void buildLayout() {
        Lang.applyDirection(this);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Ui.bgPage(this));

        ImageView av = new ImageView(this);
        ApiClient.loadImage(this, partnerAvatar, av, true, partnerName);

        Button refreshBtn = Ui.topActionChip(this, "🔄", false);
        refreshBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                fetchMessages(true);
            }
        });

        Button delConvBtn = Ui.topActionChip(this, "🗑️", false);
        delConvBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                new android.app.AlertDialog.Builder(ChatActivity.this)
                    .setTitle("🗑️ " + Lang.t(ChatActivity.this, "حذف المحادثة", "Supprimer la conversation", "Delete Conversation"))
                    .setMessage(Lang.t(ChatActivity.this, "هل تريد حذف هذه المحادثة؟", "Voulez-vous supprimer cette conversation ?", "Delete this conversation?"))
                    .setPositiveButton(Lang.t(ChatActivity.this, "حذف", "Supprimer", "Delete"), new android.content.DialogInterface.OnClickListener() {
                        @Override
                        public void onClick(android.content.DialogInterface d, int w) {
                            ApiClient.delete(ChatActivity.this, "/api/conversations/" + conversationId, new ApiClient.Callback() {
                                @Override
                                public void onSuccess(int code, JSONObject data) {
                                    Ui.toast(ChatActivity.this, Lang.t(ChatActivity.this, "✅ تم حذف المحادثة", "✅ Conversation supprimée", "✅ Conversation deleted"));
                                    finish();
                                }
                                @Override
                                public void onError(int code, String message) {
                                    Ui.toast(ChatActivity.this, message);
                                }
                            });
                        }
                    })
                    .setNegativeButton(Lang.t(ChatActivity.this, "إلغاء", "Annuler", "Cancel"), null)
                    .show();
            }
        });

        root.addView(Ui.cleanTopBar(
            this,
            (partnerOnline ? "🟢 " : "💬 ") + partnerName,
            new Runnable() {
                @Override
                public void run() {
                    finish();
                }
            },
            new View[]{refreshBtn, delConvBtn},
            av
        ));

        // Scrollable Chat Bubbles Area
        scrollView = new ScrollView(this);
        scrollView.setFillViewport(true);
        messagesContainer = new LinearLayout(this);
        messagesContainer.setOrientation(LinearLayout.VERTICAL);
        int mp = Ui.dp(this, 12);
        messagesContainer.setPadding(mp, mp, mp, mp);
        scrollView.addView(messagesContainer);
        root.addView(scrollView, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        // Photo Attached Preview Strip
        tvPhotoBadge = new TextView(this);
        tvPhotoBadge.setVisibility(View.GONE);
        tvPhotoBadge.setBackgroundColor(Ui.GOLD);
        tvPhotoBadge.setTextColor(0xFFFFFFFF);
        tvPhotoBadge.setPadding(Ui.dp(this, 12), Ui.dp(this, 6), Ui.dp(this, 12), Ui.dp(this, 6));
        tvPhotoBadge.setText("📷 تم إرفاق صورة — اضغط هنا لإلغائها ✕");
        tvPhotoBadge.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                pendingImageDataUrl = null;
                tvPhotoBadge.setVisibility(View.GONE);
            }
        });
        root.addView(tvPhotoBadge);

        // Bottom Composer Bar
        LinearLayout composer = new LinearLayout(this);
        composer.setOrientation(LinearLayout.HORIZONTAL);
        composer.setGravity(Gravity.CENTER_VERTICAL);
        composer.setBackgroundColor(Ui.bgCard(this));
        int cp = Ui.dp(this, 8);
        composer.setPadding(cp, cp, cp, cp);

        Button btnPick = Ui.outlineButton(this, "📷");
        LinearLayout.LayoutParams plp = new LinearLayout.LayoutParams(Ui.dp(this, 44), Ui.dp(this, 42));
        plp.setMarginEnd(Ui.dp(this, 6));
        btnPick.setLayoutParams(plp);
        btnPick.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Intent pick = new Intent(Intent.ACTION_GET_CONTENT);
                pick.setType("image/*");
                startActivityForResult(Intent.createChooser(pick, "اختر صورة لإرسالها"), REQ_PICK_IMAGE);
            }
        });
        composer.addView(btnPick);

        etMessage = Ui.input(this, "اكتب رسالة فورية...", false, false);
        LinearLayout.LayoutParams elp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        elp.setMarginEnd(Ui.dp(this, 6));
        etMessage.setLayoutParams(elp);
        composer.addView(etMessage);

        Button btnSend = Ui.primaryButton(this, "إرسال ➤");
        btnSend.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, Ui.dp(this, 42)));
        btnSend.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                sendMessage();
            }
        });
        composer.addView(btnSend);

        root.addView(composer);
        setContentView(root);
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQ_PICK_IMAGE && resultCode == RESULT_OK && data != null && data.getData() != null) {
            Uri uri = data.getData();
            String encoded = ApiClient.encodeUriToDataUrl(this, uri, 900);
            if (encoded != null) {
                pendingImageDataUrl = encoded;
                tvPhotoBadge.setVisibility(View.VISIBLE);
            } else {
                Ui.toast(this, "تعذر قراءة الصورة المختارة.");
            }
        }
    }

    private void fetchMessages(final boolean forceScroll) {
        if (conversationId <= 0) return;
        ApiClient.get(this, "/api/conversations/" + conversationId + "/messages", new ApiClient.Callback() {
            @Override
            public void onSuccess(int code, JSONObject data) {
                JSONArray arr = data.optJSONArray("messages");
                if (arr == null) arr = new JSONArray();
                if (!forceScroll && arr.length() == lastMessageCount) {
                    return;
                }
                lastMessageCount = arr.length();
                renderMessages(arr);
            }

            @Override
            public void onError(int code, String message) {
                if (forceScroll) Ui.toast(ChatActivity.this, message);
            }
        });
    }

    private void renderMessages(JSONArray messages) {
        messagesContainer.removeAllViews();
        if (messages.length() == 0) {
            TextView empty = Ui.sub(this, "👋 ابدأ المحادثة الآن مع " + partnerName, 14f);
            empty.setGravity(Gravity.CENTER);
            empty.setPadding(0, Ui.dp(this, 40), 0, 0);
            messagesContainer.addView(empty);
            return;
        }

        int myId = ApiClient.getCachedUser(this).optInt("id", -1);
        for (int i = 0; i < messages.length(); i++) {
            JSONObject m = messages.optJSONObject(i);
            if (m == null) continue;
            boolean isMine = m.optBoolean("is_mine", false) || (myId > 0 && m.optInt("sender_id", 0) == myId);
            String body = m.optString("body", "");
            final String img = m.optString("image", m.optString("media_image", ""));
            boolean isRead = m.optBoolean("is_read", false);
            String time = Ui.shortTime(this, m.optString("created_at", ""));

            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(isMine ? Gravity.START : Gravity.END);
            LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            rlp.bottomMargin = Ui.dp(this, 8);
            row.setLayoutParams(rlp);

            LinearLayout bubble = new LinearLayout(this);
            bubble.setOrientation(LinearLayout.VERTICAL);
            int maxW = Math.round(getResources().getDisplayMetrics().widthPixels * 0.78f);
            LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            bubble.setLayoutParams(blp);
            int bp = Ui.dp(this, 11);
            bubble.setPadding(bp, Ui.dp(this, 8), bp, Ui.dp(this, 8));

            if (isMine) {
                bubble.setBackground(Ui.roundedShape(Ui.EMERALD, Ui.EMERALD_DARK, 0, Ui.dp(this, 16)));
            } else {
                bubble.setBackground(Ui.roundedShape(Ui.bgCard(this), Ui.border(this), Ui.dp(this, 1), Ui.dp(this, 16)));
            }

            if (img != null && img.length() > 0 && !"null".equals(img)) {
                ImageView iv = new ImageView(this);
                iv.setScaleType(ImageView.ScaleType.CENTER_CROP);
                LinearLayout.LayoutParams ilp = new LinearLayout.LayoutParams(Ui.dp(this, 210), Ui.dp(this, 170));
                ilp.bottomMargin = Ui.dp(this, 6);
                iv.setLayoutParams(ilp);
                ApiClient.loadImage(this, img, iv, false, partnerName);
                iv.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        Ui.showFullscreenImage(ChatActivity.this, img, partnerName);
                    }
                });
                bubble.addView(iv);
            }

            if (body != null && body.length() > 0 && !"null".equals(body)) {
                TextView tv = new TextView(this);
                tv.setMaxWidth(maxW);
                tv.setText(body);
                tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14.5f);
                tv.setTextColor(isMine ? 0xFFFFFFFF : Ui.textPrimary(this));
                bubble.addView(tv);
            }

            TextView meta = new TextView(this);
            meta.setText(time + (isMine ? (isRead ? "  ✓✓ مقروءة" : "  ✓ مرسلة") : ""));
            meta.setTextSize(TypedValue.COMPLEX_UNIT_SP, 10.5f);
            meta.setTextColor(isMine ? 0xFFD1FAE5 : Ui.textSecondary(this));
            LinearLayout.LayoutParams mlp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            mlp.topMargin = Ui.dp(this, 3);
            meta.setLayoutParams(mlp);
            bubble.addView(meta);

            row.addView(bubble);
            messagesContainer.addView(row);
        }

        scrollView.post(new Runnable() {
            @Override
            public void run() {
                scrollView.fullScroll(View.FOCUS_DOWN);
            }
        });
    }

    private void sendMessage() {
        String txt = etMessage.getText().toString().trim();
        if (txt.length() == 0 && pendingImageDataUrl == null) {
            return;
        }
        try {
            JSONObject payload = new JSONObject();
            if (txt.length() > 0) payload.put("body", txt);
            if (pendingImageDataUrl != null) payload.put("image", pendingImageDataUrl);

            etMessage.setText("");
            final String clearPending = pendingImageDataUrl;
            pendingImageDataUrl = null;
            tvPhotoBadge.setVisibility(View.GONE);

            ApiClient.post(this, "/api/conversations/" + conversationId + "/messages", payload, new ApiClient.Callback() {
                @Override
                public void onSuccess(int code, JSONObject data) {
                    lastMessageCount = -1;
                    fetchMessages(true);
                }

                @Override
                public void onError(int code, String message) {
                    pendingImageDataUrl = clearPending;
                    if (pendingImageDataUrl != null) tvPhotoBadge.setVisibility(View.VISIBLE);
                    Ui.toast(ChatActivity.this, message);
                }
            });
        } catch (Exception ignored) {}
    }
}
