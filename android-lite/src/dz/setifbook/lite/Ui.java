package dz.setifbook.lite;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.text.InputType;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONObject;

public class Ui {
    public static final int EMERALD = 0xFF006B38;
    public static final int EMERALD_DARK = 0xFF004F29;
    public static final int EMERALD_SOFT = 0xFFE6F4EC;
    public static final int GOLD = 0xFFD97706;
    public static final int GOLD_DARK = 0xFFB45309;
    public static final int CRIMSON = 0xFFD21034;

    public static int dp(Context ctx, float val) {
        return Math.round(TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, val, ctx.getResources().getDisplayMetrics()));
    }

    public static int bgPage(Context ctx) {
        return ApiClient.isDark(ctx) ? 0xFF0B131E : 0xFFF2F6F4;
    }

    public static int bgCard(Context ctx) {
        return ApiClient.isDark(ctx) ? 0xFF131F2E : 0xFFFFFFFF;
    }

    public static int bgInput(Context ctx) {
        return ApiClient.isDark(ctx) ? 0xFF1B2A3D : 0xFFF8FAFC;
    }

    public static int border(Context ctx) {
        return ApiClient.isDark(ctx) ? 0xFF283B52 : 0xFFD1E5DA;
    }

    public static int textPrimary(Context ctx) {
        return ApiClient.isDark(ctx) ? 0xFFF8FAFC : 0xFF0F172A;
    }

    public static int textSecondary(Context ctx) {
        return ApiClient.isDark(ctx) ? 0xFF94A3B8 : 0xFF64748B;
    }

    public static GradientDrawable roundedShape(int fillColor, int strokeColor, int strokePx, float radiusPx) {
        GradientDrawable gd = new GradientDrawable();
        gd.setColor(fillColor);
        gd.setCornerRadius(radiusPx);
        if (strokePx > 0) {
            gd.setStroke(strokePx, strokeColor);
        }
        return gd;
    }

    public static View algeriaRibbon(Context ctx) {
        View v = new View(ctx) {
            private final Paint p = new Paint();
            @Override
            protected void onDraw(Canvas c) {
                int w = getWidth();
                int h = getHeight();
                p.setColor(EMERALD);
                c.drawRect(0, 0, w * 0.44f, h, p);
                p.setColor(0xFFFFFFFF);
                c.drawRect(w * 0.44f, 0, w * 0.52f, h, p);
                p.setColor(CRIMSON);
                c.drawRect(w * 0.52f, 0, w * 0.62f, h, p);
                p.setColor(GOLD);
                c.drawRect(w * 0.62f, 0, w, h, p);
            }
        };
        v.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(ctx, 4)));
        return v;
    }

    public static LinearLayout card(Context ctx) {
        LinearLayout box = new LinearLayout(ctx);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setBackground(roundedShape(bgCard(ctx), border(ctx), dp(ctx, 1), dp(ctx, 16)));
        int pad = dp(ctx, 14);
        box.setPadding(pad, pad, pad, pad);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = dp(ctx, 11);
        box.setLayoutParams(lp);
        return box;
    }

    public static EditText input(Context ctx, String hint, boolean password, boolean multiline) {
        EditText et = new EditText(ctx);
        et.setHint(hint);
        et.setHintTextColor(textSecondary(ctx));
        et.setTextColor(textPrimary(ctx));
        et.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        et.setBackground(roundedShape(bgInput(ctx), border(ctx), dp(ctx, 1), dp(ctx, 12)));
        int px = dp(ctx, 12);
        int py = dp(ctx, 10);
        et.setPadding(px, py, px, py);
        if (password) {
            et.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
        } else if (multiline) {
            et.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE);
            et.setMinLines(2);
            et.setGravity(Gravity.TOP | Gravity.START);
        } else {
            et.setSingleLine(true);
        }
        return et;
    }

    public static Button primaryButton(Context ctx, String label) {
        Button b = new Button(ctx);
        b.setAllCaps(false);
        b.setText(label);
        b.setTextColor(0xFFFFFFFF);
        b.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f);
        b.setTypeface(Typeface.DEFAULT_BOLD);
        b.setBackground(roundedShape(EMERALD, EMERALD_DARK, dp(ctx, 1), dp(ctx, 12)));
        b.setPadding(dp(ctx, 12), dp(ctx, 8), dp(ctx, 12), dp(ctx, 8));
        b.setMinWidth(0);
        b.setMinimumWidth(0);
        b.setMinHeight(dp(ctx, 36));
        b.setMinimumHeight(dp(ctx, 36));
        return b;
    }

    public static Button goldButton(Context ctx, String label) {
        Button b = primaryButton(ctx, label);
        b.setBackground(roundedShape(GOLD, GOLD_DARK, dp(ctx, 1), dp(ctx, 12)));
        return b;
    }

    public static Button outlineButton(Context ctx, String label) {
        Button b = new Button(ctx);
        b.setAllCaps(false);
        b.setText(label);
        b.setTextColor(ApiClient.isDark(ctx) ? 0xFF6EE7B7 : EMERALD);
        b.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
        b.setTypeface(Typeface.DEFAULT_BOLD);
        int fill = ApiClient.isDark(ctx) ? 0xFF19283B : EMERALD_SOFT;
        b.setBackground(roundedShape(fill, border(ctx), dp(ctx, 1), dp(ctx, 12)));
        b.setPadding(dp(ctx, 10), dp(ctx, 7), dp(ctx, 10), dp(ctx, 7));
        b.setMinWidth(0);
        b.setMinimumWidth(0);
        b.setMinHeight(dp(ctx, 34));
        b.setMinimumHeight(dp(ctx, 34));
        return b;
    }

    public static Button dangerButton(Context ctx, String label) {
        Button b = new Button(ctx);
        b.setAllCaps(false);
        b.setText(label);
        b.setTextColor(0xFFFFFFFF);
        b.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
        b.setTypeface(Typeface.DEFAULT_BOLD);
        b.setBackground(roundedShape(CRIMSON, 0xFF9F1239, dp(ctx, 1), dp(ctx, 11)));
        b.setPadding(dp(ctx, 11), dp(ctx, 7), dp(ctx, 11), dp(ctx, 7));
        b.setMinWidth(0);
        b.setMinimumWidth(0);
        b.setMinHeight(dp(ctx, 34));
        b.setMinimumHeight(dp(ctx, 34));
        return b;
    }

    public static Button topActionChip(Context ctx, String label, boolean goldAccent) {
        Button b = new Button(ctx);
        b.setAllCaps(false);
        b.setSingleLine(true);
        b.setText(label);
        b.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f);
        b.setTypeface(Typeface.DEFAULT_BOLD);
        b.setMinWidth(0);
        b.setMinimumWidth(0);
        b.setMinHeight(dp(ctx, 32));
        b.setMinimumHeight(dp(ctx, 32));
        b.setPadding(dp(ctx, 9), dp(ctx, 4), dp(ctx, 9), dp(ctx, 4));
        if (goldAccent) {
            b.setTextColor(0xFFFFFFFF);
            b.setBackground(roundedShape(GOLD, GOLD_DARK, dp(ctx, 1), dp(ctx, 10)));
        } else {
            b.setTextColor(ApiClient.isDark(ctx) ? 0xFFE2E8F0 : EMERALD);
            int fill = ApiClient.isDark(ctx) ? 0xFF1E293B : 0xFFF1F5F9;
            b.setBackground(roundedShape(fill, border(ctx), dp(ctx, 1), dp(ctx, 10)));
        }
        return b;
    }

    public static LinearLayout cleanTopBar(Context ctx, String brandText, final Runnable onBack, View[] trailingViews, ImageView leadingIcon) {
        return cleanTopBarFull(ctx, brandText, onBack, trailingViews, leadingIcon, null);
    }

    public static LinearLayout cleanTopBar(Context ctx, String brandText, final Runnable onBack, View[] trailingViews, TextView[] outTitleRef) {
        return cleanTopBarFull(ctx, brandText, onBack, trailingViews, null, outTitleRef);
    }

    public static void applySystemBars(Context ctx) {
        if (!(ctx instanceof Activity) || Build.VERSION.SDK_INT < 21) return;
        try {
            Activity act = (Activity) ctx;
            Window w = act.getWindow();
            if (w == null) return;
            boolean dark = ApiClient.isDark(ctx);
            int barCol = bgCard(ctx);
            w.setStatusBarColor(barCol);
            w.setNavigationBarColor(barCol);
            if (Build.VERSION.SDK_INT >= 23) {
                View decor = w.getDecorView();
                int flags = decor.getSystemUiVisibility();
                if (!dark) {
                    flags |= 0x00002000; // View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR
                } else {
                    flags &= ~0x00002000;
                }
                decor.setSystemUiVisibility(flags);
            }
        } catch (Exception ignored) {}
    }

    public static LinearLayout cleanTopBarFull(Context ctx, String brandText, final Runnable onBack, View[] trailingViews, ImageView leadingIcon, TextView[] outTitleRef) {
        applySystemBars(ctx);
        LinearLayout wrap = new LinearLayout(ctx);
        wrap.setOrientation(LinearLayout.VERTICAL);
        wrap.setBackgroundColor(bgCard(ctx));

        LinearLayout bar = new LinearLayout(ctx);
        bar.setOrientation(LinearLayout.HORIZONTAL);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        bar.setPadding(dp(ctx, 10), dp(ctx, 7), dp(ctx, 10), dp(ctx, 7));

        if (onBack != null) {
            Button backBtn = topActionChip(ctx, Lang.isRtl(ctx) ? "→" : "←", false);
            LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            blp.setMarginEnd(dp(ctx, 6));
            backBtn.setLayoutParams(blp);
            backBtn.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    onBack.run();
                }
            });
            bar.addView(backBtn);
        }

        if (leadingIcon != null) {
            int sz = dp(ctx, 26);
            LinearLayout.LayoutParams ilp = new LinearLayout.LayoutParams(sz, sz);
            ilp.setMarginEnd(dp(ctx, 6));
            leadingIcon.setLayoutParams(ilp);
            bar.addView(leadingIcon);
        }

        TextView tvBrand = new TextView(ctx);
        tvBrand.setText(brandText);
        tvBrand.setSingleLine(true);
        tvBrand.setMaxLines(1);
        tvBrand.setEllipsize(TextUtils.TruncateAt.END);
        tvBrand.setTextColor(ApiClient.isDark(ctx) ? 0xFF34D399 : EMERALD);
        tvBrand.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15.5f);
        tvBrand.setTypeface(Typeface.DEFAULT_BOLD);
        tvBrand.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        bar.addView(tvBrand);
        if (outTitleRef != null && outTitleRef.length > 0) {
            outTitleRef[0] = tvBrand;
        }

        if (trailingViews != null) {
            for (int i = 0; i < trailingViews.length; i++) {
                View v = trailingViews[i];
                if (v == null) continue;
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                lp.setMarginStart(dp(ctx, 5));
                v.setLayoutParams(lp);
                bar.addView(v);
            }
        }

        wrap.addView(bar);
        View line = new View(ctx);
        line.setBackgroundColor(border(ctx));
        line.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(ctx, 1)));
        wrap.addView(line);
        return wrap;
    }

    public static View errorRetryCard(Context ctx, String msg, final Runnable onRetry) {
        LinearLayout box = card(ctx);
        box.addView(title(ctx, "⚠️ " + msg, 13.5f));
        if (onRetry != null) {
            Button btn = primaryButton(ctx, Lang.t(ctx, "🔄 إعادة المحاولة", "🔄 Réessayer", "🔄 Retry"));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.topMargin = dp(ctx, 8);
            btn.setLayoutParams(lp);
            btn.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    onRetry.run();
                }
            });
            box.addView(btn);
        }
        return box;
    }

    public static TextView title(Context ctx, String text, float sp) {
        TextView tv = new TextView(ctx);
        tv.setText(text);
        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, sp);
        tv.setTypeface(Typeface.DEFAULT_BOLD);
        tv.setTextColor(textPrimary(ctx));
        return tv;
    }

    public static TextView sub(Context ctx, String text, float sp) {
        TextView tv = new TextView(ctx);
        tv.setText(text);
        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, sp);
        tv.setTextColor(textSecondary(ctx));
        return tv;
    }

    public static String shortTime(Context ctx, String iso) {
        if (iso == null || iso.length() < 10) return Lang.t(ctx, "الآن", "À l'instant", "Just now");
        String d = iso.substring(0, 10);
        if (iso.length() >= 16) {
            return d + " · " + iso.substring(11, 16);
        }
        return d;
    }

    public static void toast(Context ctx, String msg) {
        Toast.makeText(ctx, msg, Toast.LENGTH_SHORT).show();
    }

    public static View buildPostCard(final Context ctx, final JSONObject post, final Runnable onRefreshNeeded) {
        LinearLayout card = card(ctx);
        final int postId = post.optInt("id");
        final JSONObject author = post.optJSONObject("author") != null ? post.optJSONObject("author") : post.optJSONObject("user");
        final JSONObject page = post.optJSONObject("page");
        final JSONObject group = post.optJSONObject("group");

        LinearLayout header = new LinearLayout(ctx);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);

        ImageView avatar = new ImageView(ctx);
        int avSize = dp(ctx, 42);
        LinearLayout.LayoutParams avLp = new LinearLayout.LayoutParams(avSize, avSize);
        avLp.setMarginEnd(dp(ctx, 10));
        avatar.setLayoutParams(avLp);

        String fallbackUser = Lang.t(ctx, "مستخدم", "Membre", "User");
        final String displayName = page != null ? page.optString("name", "Page") : (author != null ? author.optString("name", fallbackUser) : fallbackUser);
        final String displayAvatar = page != null ? page.optString("avatar", "") : (author != null ? author.optString("avatar", "") : "");
        ApiClient.loadImage(ctx, displayAvatar, avatar, true, displayName);

        LinearLayout metaCol = new LinearLayout(ctx);
        metaCol.setOrientation(LinearLayout.VERTICAL);
        metaCol.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        String headLabel = displayName;
        if (author != null && author.optBoolean("is_doctor", false) && page == null) {
            headLabel = "🩺 Dr. " + displayName;
        }
        if (group != null) {
            headLabel = headLabel + "  ▸  🏛️ " + group.optString("name", "");
        } else if (page != null) {
            headLabel = "🚩 " + displayName;
        }
        TextView tvAuthor = title(ctx, headLabel, 14f);
        TextView tvTime = sub(ctx, shortTime(ctx, post.optString("created_at", "")), 11.5f);
        metaCol.addView(tvAuthor);
        metaCol.addView(tvTime);

        View.OnClickListener openOwner = new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Intent i = new Intent(ctx, EntityDetailActivity.class);
                if (page != null && page.optInt("id") > 0) {
                    i.putExtra("mode", "page");
                    i.putExtra("id", page.optInt("id"));
                    ctx.startActivity(i);
                } else if (author != null && author.optInt("id") > 0) {
                    i.putExtra("mode", "user");
                    i.putExtra("id", author.optInt("id"));
                    ctx.startActivity(i);
                }
            }
        };
        avatar.setOnClickListener(openOwner);
        tvAuthor.setOnClickListener(openOwner);

        header.addView(avatar);
        header.addView(metaCol);
        if (ApiClient.isLoggedIn(ctx)) {
            TextView moreBtn = title(ctx, "⋯", 18f);
            moreBtn.setPadding(dp(ctx, 10), dp(ctx, 4), dp(ctx, 10), dp(ctx, 4));
            moreBtn.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    showPostMenu(ctx, post, onRefreshNeeded);
                }
            });
            header.addView(moreBtn);
        }
        card.addView(header);

        String body = post.optString("body", "");
        if (body != null && body.trim().length() > 0 && !"null".equals(body)) {
            TextView tvBody = new TextView(ctx);
            tvBody.setText(body);
            tvBody.setTextColor(textPrimary(ctx));
            tvBody.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14.5f);
            tvBody.setLineSpacing(dp(ctx, 3), 1f);
            LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            blp.topMargin = dp(ctx, 10);
            tvBody.setLayoutParams(blp);
            card.addView(tvBody);
        }

        final String imgUrl = post.optString("image", post.optString("media_image", ""));
        if (imgUrl != null && imgUrl.length() > 0 && !"null".equals(imgUrl)) {
            ImageView iv = new ImageView(ctx);
            iv.setScaleType(ImageView.ScaleType.CENTER_CROP);
            LinearLayout.LayoutParams ilp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(ctx, 220));
            ilp.topMargin = dp(ctx, 10);
            iv.setLayoutParams(ilp);
            ApiClient.loadImage(ctx, imgUrl, iv, false, displayName);
            iv.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    showFullscreenImage(ctx, imgUrl, displayName);
                }
            });
            card.addView(iv);
        }

        JSONObject shared = post.optJSONObject("shared_post");
        if (shared != null) {
            LinearLayout sBox = new LinearLayout(ctx);
            sBox.setOrientation(LinearLayout.VERTICAL);
            sBox.setBackground(roundedShape(bgInput(ctx), border(ctx), dp(ctx, 1), dp(ctx, 12)));
            int sp = dp(ctx, 10);
            sBox.setPadding(sp, sp, sp, sp);
            LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            slp.topMargin = dp(ctx, 8);
            sBox.setLayoutParams(slp);

            JSONObject su = shared.optJSONObject("author") != null ? shared.optJSONObject("author") : shared.optJSONObject("user");
            sBox.addView(title(ctx, "🔄 " + (su != null ? su.optString("name", "") : ""), 12.5f));
            TextView sb = sub(ctx, shared.optString("body", ""), 13f);
            sb.setMaxLines(4);
            sb.setEllipsize(TextUtils.TruncateAt.END);
            sBox.addView(sb);
            card.addView(sBox);
        }

        final int[] likesArr = new int[]{post.optInt("likes_count", 0)};
        final boolean[] likedArr = new boolean[]{post.optBoolean("liked_by_me", post.optBoolean("is_liked", false))};
        final int commentsCount = post.optInt("comments_count", 0);
        final int sharesCount = post.optInt("shares_count", 0);

        final TextView statsTv = sub(ctx, formatStats(ctx, likesArr[0], commentsCount, sharesCount), 12f);
        LinearLayout.LayoutParams stLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        stLp.topMargin = dp(ctx, 10);
        statsTv.setLayoutParams(stLp);
        card.addView(statsTv);

        View div = new View(ctx);
        div.setBackgroundColor(border(ctx));
        LinearLayout.LayoutParams dlp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(ctx, 1));
        dlp.topMargin = dp(ctx, 8);
        dlp.bottomMargin = dp(ctx, 8);
        div.setLayoutParams(dlp);
        card.addView(div);

        if (!ApiClient.isLoggedIn(ctx)) {
            LinearLayout guestBar = new LinearLayout(ctx);
            guestBar.setOrientation(LinearLayout.HORIZONTAL);
            guestBar.setGravity(Gravity.CENTER_VERTICAL);
            TextView gNote = sub(ctx, Lang.t(ctx,
                "👁️ وضع التصفح للزوار — التعليقات والتفاعل للأعضاء المسجلين",
                "👁️ Mode visiteur — Commentaires réservés aux membres",
                "👁️ Guest mode — Comments reserved for members"), 11.5f);
            gNote.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            guestBar.addView(gNote);

            Button loginChip = topActionChip(ctx, Lang.t(ctx, "🔑 دخول", "🔑 Connexion", "🔑 Login"), false);
            loginChip.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    Intent ai = new Intent(ctx, AuthActivity.class);
                    ai.putExtra("force_auth", true);
                    ctx.startActivity(ai);
                }
            });
            guestBar.addView(loginChip);
            card.addView(guestBar);
            return card;
        }

        LinearLayout actions = new LinearLayout(ctx);
        actions.setOrientation(LinearLayout.HORIZONTAL);

        final Button btnLike = outlineButton(ctx, likeLabel(ctx, likedArr[0]));
        LinearLayout.LayoutParams aLp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        aLp.setMarginEnd(dp(ctx, 6));
        btnLike.setLayoutParams(aLp);
        btnLike.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                ApiClient.post(ctx, "/api/posts/" + postId + "/like", new JSONObject(), new ApiClient.Callback() {
                    @Override
                    public void onSuccess(int code, JSONObject data) {
                        likedArr[0] = data.optBoolean("liked_by_me", data.optBoolean("liked", !likedArr[0]));
                        likesArr[0] = data.optInt("likes_count", likesArr[0]);
                        btnLike.setText(likeLabel(ctx, likedArr[0]));
                        statsTv.setText(formatStats(ctx, likesArr[0], commentsCount, sharesCount));
                    }
                    @Override
                    public void onError(int code, String message) {
                        toast(ctx, message);
                    }
                });
            }
        });

        Button btnComment = outlineButton(ctx, Lang.t(ctx, "💬 تعليق", "💬 Commenter", "💬 Comment"));
        LinearLayout.LayoutParams cLp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        cLp.setMarginEnd(dp(ctx, 6));
        btnComment.setLayoutParams(cLp);
        btnComment.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Intent i = new Intent(ctx, PostCommentsActivity.class);
                i.putExtra("post_id", postId);
                i.putExtra("post_json", post.toString());
                ctx.startActivity(i);
            }
        });

        Button btnShare = outlineButton(ctx, Lang.t(ctx, "🔄 مشاركة", "🔄 Partager", "🔄 Share"));
        btnShare.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        btnShare.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                promptSharePost(ctx, postId, onRefreshNeeded);
            }
        });

        actions.addView(btnLike);
        actions.addView(btnComment);
        actions.addView(btnShare);
        card.addView(actions);

        return card;
    }

    private static String likeLabel(Context ctx, boolean liked) {
        if (liked) return Lang.t(ctx, "❤️ معجب", "❤️ Aimé", "❤️ Liked");
        return Lang.t(ctx, "🤍 إعجاب", "🤍 J'aime", "🤍 Like");
    }

    private static String formatStats(Context ctx, int likes, int comments, int shares) {
        return Lang.t(ctx,
            "❤️ " + likes + " إعجاب   ·   💬 " + comments + " تعليق   ·   🔄 " + shares + " مشاركة",
            "❤️ " + likes + " j'aime   ·   💬 " + comments + " comm.   ·   🔄 " + shares + " partages",
            "❤️ " + likes + " likes   ·   💬 " + comments + " comments   ·   🔄 " + shares + " shares");
    }

    private static void promptSharePost(final Context ctx, final int postId, final Runnable onRefreshNeeded) {
        final EditText et = input(ctx, Lang.t(ctx, "أضف تعليقاً مع المشاركة (اختياري)...", "Ajouter un commentaire (optionnel)...", "Add a comment (optional)..."), false, true);
        new AlertDialog.Builder(ctx)
            .setTitle(Lang.t(ctx, "🔄 مشاركة المنشور", "🔄 Partager la publication", "🔄 Share Post"))
            .setView(et)
            .setPositiveButton(Lang.t(ctx, "مشاركة الآن", "Partager", "Share Now"), new DialogInterface.OnClickListener() {
                @Override
                public void onClick(DialogInterface dialog, int which) {
                    try {
                        JSONObject body = new JSONObject();
                        body.put("body", et.getText().toString().trim());
                        ApiClient.post(ctx, "/api/posts/" + postId + "/share", body, new ApiClient.Callback() {
                            @Override
                            public void onSuccess(int code, JSONObject data) {
                                toast(ctx, Lang.t(ctx, "تمت مشاركة المنشور بنجاح!", "Publication partagée !", "Post shared!"));
                                if (onRefreshNeeded != null) onRefreshNeeded.run();
                            }
                            @Override
                            public void onError(int code, String message) {
                                toast(ctx, message);
                            }
                        });
                    } catch (Exception ignored) {}
                }
            })
            .setNegativeButton(Lang.t(ctx, "إلغاء", "Annuler", "Cancel"), null)
            .show();
    }

    public static void showReportDialog(final Context ctx, final String targetType, final int targetId, String targetTitle) {
        LinearLayout box = new LinearLayout(ctx);
        box.setOrientation(LinearLayout.VERTICAL);
        int p = dp(ctx, 14);
        box.setPadding(p, p, p, p);

        if (targetTitle != null && targetTitle.length() > 0) {
            box.addView(sub(ctx, "🎯 " + targetType.toUpperCase() + " #" + targetId + " — " + targetTitle, 12f));
        }

        final String[] reasons = new String[]{
            "Spam or misleading content",
            "Harassment or hate speech",
            "Violence or harmful behavior",
            "Inappropriate media or nudity",
            "Impersonation or fake account",
            "Other policy violation"
        };
        final String[] reasonLabels = new String[]{
            Lang.t(ctx, "🚫 محتوى مزعج أو مضلل (Spam)", "🚫 Spam / Contenu trompeur", "🚫 Spam or misleading content"),
            Lang.t(ctx, "⚠️ إساءة أو خطاب كراهية", "⚠️ Harcèlement / Discours haineux", "⚠️ Harassment or hate speech"),
            Lang.t(ctx, "🛑 عنف أو سلوك ضار", "🛑 Violence / Comportement dangereux", "🛑 Violence or harmful behavior"),
            Lang.t(ctx, "🔞 وسائط أو محتوى غير لائق", "🔞 Contenu inapproprié", "🔞 Inappropriate media"),
            Lang.t(ctx, "🎭 انتحال شخصية أو حساب وهمي", "🎭 Usurpation / Faux compte", "🎭 Impersonation or fake account"),
            Lang.t(ctx, "🚩 مخالفة أخرى لمعايير المنصة", "🚩 Autre infraction", "🚩 Other policy violation")
        };
        final int[] selIdx = new int[]{0};

        final Button btnReason = outlineButton(ctx, reasonLabels[0]);
        LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        rlp.topMargin = dp(ctx, 8);
        btnReason.setLayoutParams(rlp);
        btnReason.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                new AlertDialog.Builder(ctx)
                    .setTitle(Lang.t(ctx, "اختر سبب البلاغ", "Motif du signalement", "Report Reason"))
                    .setItems(reasonLabels, new DialogInterface.OnClickListener() {
                        @Override
                        public void onClick(DialogInterface d, int w) {
                            selIdx[0] = w;
                            btnReason.setText(reasonLabels[w]);
                        }
                    }).show();
            }
        });
        box.addView(btnReason);

        final EditText etDetails = input(ctx, Lang.t(ctx, "تفاصيل إضافية للإدارة (اختياري)...", "Détails supplémentaires (optionnel)...", "Additional details (optional)..."), false, true);
        LinearLayout.LayoutParams dlp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        dlp.topMargin = dp(ctx, 8);
        etDetails.setLayoutParams(dlp);
        box.addView(etDetails);

        new AlertDialog.Builder(ctx)
            .setTitle("🚩 " + Lang.t(ctx, "إرسال بلاغ للإدارة", "Signaler un contenu", "Submit Report"))
            .setView(box)
            .setPositiveButton(Lang.t(ctx, "إرسال البلاغ", "Envoyer", "Submit"), new DialogInterface.OnClickListener() {
                @Override
                public void onClick(DialogInterface dialog, int which) {
                    try {
                        JSONObject rep = new JSONObject();
                        rep.put("target_type", targetType);
                        rep.put("target_id", targetId);
                        rep.put("reason", reasons[selIdx[0]]);
                        rep.put("details", etDetails.getText().toString().trim());
                        ApiClient.post(ctx, "/api/reports", rep, new ApiClient.Callback() {
                            @Override
                            public void onSuccess(int code, JSONObject data) {
                                toast(ctx, Lang.t(ctx, "✅ تم إرسال البلاغ للإدارة بنجاح.", "✅ Signalement envoyé.", "✅ Report submitted."));
                            }
                            @Override
                            public void onError(int code, String message) {
                                toast(ctx, message);
                            }
                        });
                    } catch (Exception ignored) {}
                }
            })
            .setNegativeButton(Lang.t(ctx, "إلغاء", "Annuler", "Cancel"), null)
            .show();
    }

    private static void promptEditPost(final Context ctx, final JSONObject post, final Runnable onRefreshNeeded) {
        final int postId = post.optInt("id");
        LinearLayout box = new LinearLayout(ctx);
        box.setOrientation(LinearLayout.VERTICAL);
        int p = dp(ctx, 14);
        box.setPadding(p, p, p, p);

        final EditText etBody = input(ctx, Lang.t(ctx, "نص المنشور...", "Contenu de la publication...", "Post content..."), false, true);
        etBody.setText("null".equals(post.optString("body", "")) ? "" : post.optString("body", ""));
        box.addView(etBody);

        final String[] vis = new String[]{post.optString("visibility", "public")};
        final Button btnVis = outlineButton(ctx, "friends".equals(vis[0])
            ? Lang.t(ctx, "👥 الخصوصية: الأصدقاء فقط", "👥 Visibilité : Amis", "👥 Visibility: Friends")
            : Lang.t(ctx, "🌍 الخصوصية: عام للجميع", "🌍 Visibilité : Public", "🌍 Visibility: Public"));
        LinearLayout.LayoutParams vlp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        vlp.topMargin = dp(ctx, 8);
        btnVis.setLayoutParams(vlp);
        btnVis.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                vis[0] = "public".equals(vis[0]) ? "friends" : "public";
                btnVis.setText("friends".equals(vis[0])
                    ? Lang.t(ctx, "👥 الخصوصية: الأصدقاء فقط", "👥 Visibilité : Amis", "👥 Visibility: Friends")
                    : Lang.t(ctx, "🌍 الخصوصية: عام للجميع", "🌍 Visibilité : Public", "🌍 Visibility: Public"));
            }
        });
        box.addView(btnVis);

        new AlertDialog.Builder(ctx)
            .setTitle("✏️ " + Lang.t(ctx, "تعديل المنشور", "Modifier la publication", "Edit Post"))
            .setView(box)
            .setPositiveButton(Lang.t(ctx, "حفظ", "Enregistrer", "Save"), new DialogInterface.OnClickListener() {
                @Override
                public void onClick(DialogInterface dialog, int which) {
                    try {
                        JSONObject req = new JSONObject();
                        req.put("body", etBody.getText().toString().trim());
                        req.put("visibility", vis[0]);
                        ApiClient.put(ctx, "/api/posts/" + postId, req, new ApiClient.Callback() {
                            @Override
                            public void onSuccess(int code, JSONObject data) {
                                toast(ctx, Lang.t(ctx, "✅ تم تحديث المنشور!", "✅ Publication mise à jour !", "✅ Post updated!"));
                                if (onRefreshNeeded != null) onRefreshNeeded.run();
                            }
                            @Override
                            public void onError(int code, String message) {
                                toast(ctx, message);
                            }
                        });
                    } catch (Exception ignored) {}
                }
            })
            .setNegativeButton(Lang.t(ctx, "إلغاء", "Annuler", "Cancel"), null)
            .show();
    }

    private static void showPostMenu(final Context ctx, final JSONObject post, final Runnable onRefreshNeeded) {
        final int postId = post.optInt("id");
        final int myId = ApiClient.getCachedUser(ctx).optInt("id", 0);
        JSONObject author = post.optJSONObject("author") != null ? post.optJSONObject("author") : post.optJSONObject("user");
        final boolean isMine = post.optBoolean("is_mine", false) || (author != null && author.optInt("id") == myId && myId > 0);
        final boolean canEdit = post.optBoolean("can_edit", isMine);
        final boolean canDelete = post.optBoolean("can_delete", false) || isMine || ApiClient.getCachedUser(ctx).optBoolean("is_super_admin", false);

        final String saveItem = Lang.t(ctx, "🔖 حفظ / إلغاء حفظ المنشور", "🔖 Enregistrer / Retirer", "🔖 Save / Unsave Post");
        final String editItem = Lang.t(ctx, "✏️ تعديل المنشور", "✏️ Modifier la publication", "✏️ Edit Post");
        final String repItem = Lang.t(ctx, "🚩 الإبلاغ عن المنشور", "🚩 Signaler la publication", "🚩 Report Post");
        final String delItem = Lang.t(ctx, "🗑️ حذف المنشور", "🗑️ Supprimer la publication", "🗑️ Delete Post");

        final java.util.ArrayList<String> list = new java.util.ArrayList<String>();
        final java.util.ArrayList<String> codes = new java.util.ArrayList<String>();
        list.add(saveItem); codes.add("save");
        if (canEdit) { list.add(editItem); codes.add("edit"); }
        list.add(repItem); codes.add("report");
        if (canDelete) { list.add(delItem); codes.add("delete"); }

        new AlertDialog.Builder(ctx)
            .setItems(list.toArray(new String[0]), new DialogInterface.OnClickListener() {
                @Override
                public void onClick(DialogInterface dialog, int which) {
                    String act = codes.get(which);
                    if ("save".equals(act)) {
                        ApiClient.post(ctx, "/api/posts/" + postId + "/save", new JSONObject(), new ApiClient.Callback() {
                            @Override
                            public void onSuccess(int code, JSONObject data) {
                                boolean sv = data.optBoolean("saved_by_me", data.optBoolean("saved"));
                                toast(ctx, sv
                                    ? Lang.t(ctx, "تم حفظ المنشور!", "Publication enregistrée !", "Post saved!")
                                    : Lang.t(ctx, "تمت إزالة المنشور من المحفوظات.", "Retirée des favoris.", "Removed from saved."));
                            }
                            @Override
                            public void onError(int code, String message) {
                                toast(ctx, message);
                            }
                        });
                    } else if ("edit".equals(act)) {
                        promptEditPost(ctx, post, onRefreshNeeded);
                    } else if ("report".equals(act)) {
                        showReportDialog(ctx, "post", postId, post.optString("body", ""));
                    } else if ("delete".equals(act)) {
                        ApiClient.delete(ctx, "/api/posts/" + postId, new ApiClient.Callback() {
                            @Override
                            public void onSuccess(int code, JSONObject data) {
                                toast(ctx, Lang.t(ctx, "تم حذف المنشور.", "Publication supprimée.", "Post deleted."));
                                if (onRefreshNeeded != null) onRefreshNeeded.run();
                            }
                            @Override
                            public void onError(int code, String message) {
                                toast(ctx, message);
                            }
                        });
                    }
                }
            })
            .show();
    }

    public static void showFullscreenImage(Context ctx, String url, String label) {
        ImageView iv = new ImageView(ctx);
        iv.setAdjustViewBounds(true);
        iv.setMinimumHeight(dp(ctx, 280));
        ApiClient.loadImage(ctx, url, iv, false, label);
        new AlertDialog.Builder(ctx)
            .setView(iv)
            .setPositiveButton(Lang.t(ctx, "إغلاق", "Fermer", "Close"), null)
            .show();
    }
}
