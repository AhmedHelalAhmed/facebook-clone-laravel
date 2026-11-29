package dz.setifbook.lite;

import android.app.Activity;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.BitmapShader;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Shader;
import android.net.Uri;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.util.Base64;
import android.util.LruCache;
import android.widget.ImageView;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.Iterator;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class ApiClient {
    public static final String PREFS_NAME = "setifbook_native_v2";
    public static final String DEFAULT_SERVER = "https://algeriabook.onrender.com";
    public static final String[] CANDIDATE_SERVERS = new String[]{
        "https://algeriabook.onrender.com"
    };

    // Dedicated pools so image loading NEVER delays JSON API or Messenger requests
    private static final ExecutorService API_EXECUTOR = Executors.newFixedThreadPool(4);
    private static final ExecutorService IMAGE_EXECUTOR = Executors.newFixedThreadPool(3);
    private static final Handler MAIN_HANDLER = new Handler(Looper.getMainLooper());
    private static final LruCache<String, Bitmap> BITMAP_CACHE = new LruCache<String, Bitmap>(64) {
        @Override
        protected int sizeOf(String key, Bitmap value) {
            return 1;
        }
    };

    public interface Callback {
        void onSuccess(int code, JSONObject data);
        void onError(int code, String message);
    }

    public static SharedPreferences prefs(Context ctx) {
        return ctx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
    }

    public static String normalizeServerUrl(String url) {
        if (url == null) return "";
        String s = url.trim();
        if (s.length() == 0) return "";
        if (!s.startsWith("http://") && !s.startsWith("https://")) {
            s = "https://" + s;
        }
        while (s.endsWith("/")) {
            s = s.substring(0, s.length() - 1);
        }
        return s;
    }

    public static String getServerUrl(Context ctx) {
        SharedPreferences p = prefs(ctx);
        boolean activated = p.getBoolean("algeriabook_url_activated_v21", false);
        String saved = p.getString("server_url", "");
        if (!activated || saved == null || saved.length() == 0
                || "https://setifbook.onrender.com".equalsIgnoreCase(saved)
                || "https://facebook-clone-laravel.onrender.com".equalsIgnoreCase(saved)
                || "https://facebook-clone-laravel-web.onrender.com".equalsIgnoreCase(saved)
                || "https://setifbook-dz.onrender.com".equalsIgnoreCase(saved)) {
            p.edit()
                .putString("server_url", DEFAULT_SERVER)
                .putBoolean("algeriabook_url_activated_v21", true)
                .apply();
            return DEFAULT_SERVER;
        }
        return saved;
    }

    public static void setServerUrl(Context ctx, String url) {
        String clean = normalizeServerUrl(url);
        if (clean.length() > 0) {
            prefs(ctx).edit().putString("server_url", clean).apply();
        }
    }

    public static String getToken(Context ctx) {
        return prefs(ctx).getString("auth_token", "");
    }

    public static boolean isLoggedIn(Context ctx) {
        return getToken(ctx).length() > 0;
    }

    public static boolean isGuest(Context ctx) {
        return !isLoggedIn(ctx) && prefs(ctx).getBoolean("guest_mode", false);
    }

    public static void enterGuestMode(Context ctx) {
        prefs(ctx).edit()
            .remove("auth_token")
            .remove("user_json")
            .putBoolean("guest_mode", true)
            .apply();
    }

    public static void saveSession(Context ctx, String token, JSONObject user) {
        SharedPreferences.Editor ed = prefs(ctx).edit();
        ed.putBoolean("guest_mode", false);
        if (token != null) ed.putString("auth_token", token);
        if (user != null) {
            ed.putString("user_json", user.toString());
            String loc = user.optString("locale", "");
            if ("ar".equals(loc) || "fr".equals(loc) || "en".equals(loc)) {
                ed.putString("app_locale", loc);
            }
        }
        ed.apply();
    }

    public static void updateCachedUser(Context ctx, JSONObject user) {
        if (user != null) {
            prefs(ctx).edit().putString("user_json", user.toString()).apply();
        }
    }

    public static JSONObject getCachedUser(Context ctx) {
        try {
            String raw = prefs(ctx).getString("user_json", "");
            if (raw != null && raw.length() > 0) {
                return new JSONObject(raw);
            }
        } catch (Exception ignored) {}
        return new JSONObject();
    }

    public static void clearSession(Context ctx) {
        prefs(ctx).edit().remove("auth_token").remove("user_json").apply();
    }

    public static void handleUnauthorized(Context ctx) {
        if (ctx == null) return;
        boolean hadToken = getToken(ctx).length() > 0;
        clearSession(ctx);
        if (hadToken && !(ctx instanceof AuthActivity)) {
            Ui.toast(ctx, Lang.t(ctx,
                "انتهت الجلسة، يرجى تسجيل الدخول مجدداً.",
                "Session expirée, veuillez vous reconnecter.",
                "Session expired, please sign in again."));
            Intent i = new Intent(ctx, AuthActivity.class);
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            ctx.startActivity(i);
            if (ctx instanceof Activity) {
                ((Activity) ctx).finish();
            }
        }
    }

    public static boolean isDark(Context ctx) {
        return prefs(ctx).getBoolean("dark_mode", false);
    }

    public static void toggleDark(Context ctx) {
        prefs(ctx).edit().putBoolean("dark_mode", !isDark(ctx)).apply();
    }

    public static void autoDiscoverServer(final Context ctx, final Runnable onFound) {
        // Ensure https://algeriabook.onrender.com is immediately active and warm up the server connection
        final String activeUrl = getServerUrl(ctx);
        if (onFound != null) {
            MAIN_HANDLER.post(onFound);
        }
        API_EXECUTOR.execute(new Runnable() {
            @Override
            public void run() {
                HttpURLConnection conn = null;
                try {
                    URL u = new URL(activeUrl + "/api/ping-lite");
                    conn = (HttpURLConnection) u.openConnection();
                    conn.setConnectTimeout(10000);
                    conn.setReadTimeout(10000);
                    conn.setRequestProperty("Accept", "application/json");
                    conn.getResponseCode();
                } catch (Exception ignored) {
                } finally {
                    if (conn != null) conn.disconnect();
                }
            }
        });
    }

    public static void get(Context ctx, String path, Callback cb) {
        request(ctx, "GET", path, null, cb);
    }

    public static void post(Context ctx, String path, JSONObject body, Callback cb) {
        request(ctx, "POST", path, body, cb);
    }

    public static void put(Context ctx, String path, JSONObject body, Callback cb) {
        request(ctx, "PUT", path, body, cb);
    }

    public static void delete(Context ctx, String path, Callback cb) {
        request(ctx, "DELETE", path, null, cb);
    }

    public static void request(final Context ctx, final String method, final String path, final JSONObject body, final Callback cb) {
        final String base = getServerUrl(ctx);
        final String token = getToken(ctx);
        final String locale = Lang.get(ctx);

        API_EXECUTOR.execute(new Runnable() {
            @Override
            public void run() {
                int maxAttempts = "GET".equals(method) ? 2 : 1;
                for (int attempt = 1; attempt <= maxAttempts; attempt++) {
                    HttpURLConnection conn = null;
                    try {
                        String fullUrl = path.startsWith("http") ? path : (base + path);
                        URL url = new URL(fullUrl);
                        conn = (HttpURLConnection) url.openConnection();
                        boolean isAiCall = path.contains("/ai/") || path.contains("auto_generate=1") || path.contains("generate");
                        conn.setRequestMethod(method);
                        conn.setUseCaches(false);
                        conn.setConnectTimeout(15000);
                        conn.setReadTimeout(isAiCall ? 75000 : 25000);
                        conn.setRequestProperty("Accept", "application/json");
                        conn.setRequestProperty("Cache-Control", "no-cache");
                        conn.setRequestProperty("X-Locale", locale);
                        conn.setRequestProperty("User-Agent", "SETIFBOOK-Native-Android/2.3");
                        if (token != null && token.length() > 0) {
                            String bearer = "Bearer " + token;
                            conn.setRequestProperty("Authorization", bearer);
                            conn.setRequestProperty("X-Authorization", bearer);
                        }

                        if (body != null && ("POST".equals(method) || "PUT".equals(method))) {
                            conn.setDoOutput(true);
                            conn.setRequestProperty("Content-Type", "application/json; charset=UTF-8");
                            byte[] payload = body.toString().getBytes("UTF-8");
                            OutputStream os = conn.getOutputStream();
                            os.write(payload);
                            os.flush();
                            os.close();
                        }

                        final int code = conn.getResponseCode();
                        InputStream is = (code >= 200 && code < 400) ? conn.getInputStream() : conn.getErrorStream();
                        String raw = is != null ? readStream(is) : "{}";
                        JSONObject parsed;
                        try {
                            parsed = (raw != null && raw.trim().startsWith("{")) ? new JSONObject(raw) : new JSONObject();
                        } catch (Exception pe) {
                            parsed = new JSONObject();
                        }

                        final JSONObject finalJson = parsed;
                        if (code >= 200 && code < 300) {
                            if (cb != null) {
                                MAIN_HANDLER.post(new Runnable() {
                                    @Override
                                    public void run() {
                                        cb.onSuccess(code, finalJson);
                                    }
                                });
                            }
                            return;
                        } else {
                            final String errMsg = extractErrorMessage(ctx, code, finalJson);
                            MAIN_HANDLER.post(new Runnable() {
                                @Override
                                public void run() {
                                    if (code == 401 && !path.startsWith("/api/mobile/login")) {
                                        handleUnauthorized(ctx);
                                    }
                                    if (cb != null) {
                                        cb.onError(code, errMsg);
                                    }
                                }
                            });
                            return;
                        }
                    } catch (final Exception ex) {
                        if (attempt < maxAttempts) {
                            try { Thread.sleep(400); } catch (InterruptedException ignored) {}
                            continue;
                        }
                        if (cb != null) {
                            MAIN_HANDLER.post(new Runnable() {
                                @Override
                                public void run() {
                                    cb.onError(0, Lang.t(ctx,
                                        "تعذّر الاتصال بالسيرفر (" + base + "). تحقق من الإنترنت أو رابط السيرفر.",
                                        "Impossible de joindre le serveur (" + base + "). Vérifiez Internet ou l'URL.",
                                        "Could not reach server (" + base + "). Check internet or server URL."));
                                }
                            });
                        }
                    } finally {
                        if (conn != null) conn.disconnect();
                    }
                }
            }
        });
    }

    private static String extractErrorMessage(Context ctx, int code, JSONObject json) {
        if (code == 401) {
            return Lang.t(ctx,
                "انتهت الجلسة، يرجى تسجيل الدخول مجدداً.",
                "Session expirée, veuillez vous reconnecter.",
                "Session expired, please sign in again.");
        }
        if (code == 403) {
            return Lang.t(ctx,
                "غير مصرح بهذه العملية.",
                "Action non autorisée.",
                "Forbidden action.");
        }
        if (json != null) {
            JSONObject errors = json.optJSONObject("errors");
            if (errors != null) {
                Iterator<String> keys = errors.keys();
                if (keys.hasNext()) {
                    JSONArray arr = errors.optJSONArray(keys.next());
                    if (arr != null && arr.length() > 0) {
                        return arr.optString(0);
                    }
                }
            }
            String msg = json.optString("message", "");
            if (msg != null && msg.length() > 0) {
                return msg;
            }
        }
        return "HTTP " + code;
    }

    private static String readStream(InputStream is) throws Exception {
        ByteArrayOutputStream bos = new ByteArrayOutputStream();
        byte[] buf = new byte[4096];
        int n;
        while ((n = is.read(buf)) != -1) {
            bos.write(buf, 0, n);
        }
        is.close();
        return bos.toString("UTF-8");
    }

    public static void loadImage(final Context ctx, final String src, final ImageView target, final boolean circular, final String fallbackName) {
        if (src == null || src.length() == 0 || "null".equals(src) || src.endsWith(".svg")) {
            target.setImageBitmap(renderInitialsAvatar(fallbackName, circular));
            return;
        }
        final String fullSrc = (src.startsWith("data:") || src.startsWith("http")) ? src : (getServerUrl(ctx) + (src.startsWith("/") ? src : ("/" + src)));
        final String cacheKey = (circular ? "C:" : "R:") + fullSrc;
        target.setTag(cacheKey);

        Bitmap cached = BITMAP_CACHE.get(cacheKey);
        if (cached != null) {
            target.setImageBitmap(cached);
            return;
        }

        if (circular) {
            target.setImageBitmap(renderInitialsAvatar(fallbackName, true));
        }

        IMAGE_EXECUTOR.execute(new Runnable() {
            @Override
            public void run() {
                Bitmap bmp = null;
                try {
                    if (fullSrc.startsWith("data:image")) {
                        int comma = fullSrc.indexOf(',');
                        if (comma > 0) {
                            byte[] bytes = Base64.decode(fullSrc.substring(comma + 1), Base64.DEFAULT);
                            bmp = decodeSampled(bytes, circular ? 220 : 900);
                        }
                    } else {
                        HttpURLConnection c = (HttpURLConnection) new URL(fullSrc).openConnection();
                        c.setConnectTimeout(8000);
                        c.setReadTimeout(12000);
                        InputStream is = c.getInputStream();
                        ByteArrayOutputStream bos = new ByteArrayOutputStream();
                        byte[] buf = new byte[4096];
                        int r;
                        while ((r = is.read(buf)) != -1) bos.write(buf, 0, r);
                        is.close();
                        c.disconnect();
                        bmp = decodeSampled(bos.toByteArray(), circular ? 220 : 900);
                    }

                    if (bmp != null) {
                        final Bitmap shaped = circular ? makeCircular(bmp) : makeRoundedRect(bmp, 22f);
                        BITMAP_CACHE.put(cacheKey, shaped);
                        MAIN_HANDLER.post(new Runnable() {
                            @Override
                            public void run() {
                                if (cacheKey.equals(target.getTag())) {
                                    target.setImageBitmap(shaped);
                                }
                            }
                        });
                    }
                } catch (Exception ignored) {}
            }
        });
    }

    private static Bitmap decodeSampled(byte[] data, int maxDim) {
        BitmapFactory.Options opts = new BitmapFactory.Options();
        opts.inJustDecodeBounds = true;
        BitmapFactory.decodeByteArray(data, 0, data.length, opts);
        int sample = 1;
        while (opts.outWidth / sample > maxDim || opts.outHeight / sample > maxDim) {
            sample *= 2;
        }
        BitmapFactory.Options loadOpts = new BitmapFactory.Options();
        loadOpts.inSampleSize = sample;
        return BitmapFactory.decodeByteArray(data, 0, data.length, loadOpts);
    }

    public static Bitmap renderInitialsAvatar(String name, boolean circular) {
        String clean = (name == null || name.trim().length() == 0) ? "S" : name.trim();
        String letter = clean.substring(0, 1).toUpperCase();
        String cacheKey = "INIT:" + circular + ":" + letter;
        Bitmap hit = BITMAP_CACHE.get(cacheKey);
        if (hit != null) return hit;

        int size = 140;
        Bitmap b = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(b);
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setColor(0xFF006B38);
        if (circular) {
            c.drawCircle(size / 2f, size / 2f, size / 2f, p);
        } else {
            c.drawRoundRect(new RectF(0, 0, size, size), 28f, 28f, p);
        }

        Paint tp = new Paint(Paint.ANTI_ALIAS_FLAG);
        tp.setColor(0xFFFFFFFF);
        tp.setTextSize(62f);
        tp.setFakeBoldText(true);
        tp.setTextAlign(Paint.Align.CENTER);
        Paint.FontMetrics fm = tp.getFontMetrics();
        float y = size / 2f - (fm.ascent + fm.descent) / 2f;
        c.drawText(letter, size / 2f, y, tp);

        BITMAP_CACHE.put(cacheKey, b);
        return b;
    }

    private static Bitmap makeCircular(Bitmap src) {
        int s = Math.min(src.getWidth(), src.getHeight());
        int x = (src.getWidth() - s) / 2;
        int y = (src.getHeight() - s) / 2;
        Bitmap sq = Bitmap.createBitmap(src, x, y, s, s);
        Bitmap out = Bitmap.createBitmap(s, s, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(out);
        Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        paint.setShader(new BitmapShader(sq, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP));
        float r = s / 2f;
        canvas.drawCircle(r, r, r, paint);
        return out;
    }

    private static Bitmap makeRoundedRect(Bitmap src, float radiusPx) {
        int w = src.getWidth();
        int h = src.getHeight();
        Bitmap out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(out);
        Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        paint.setShader(new BitmapShader(src, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP));
        canvas.drawRoundRect(new RectF(0, 0, w, h), radiusPx, radiusPx, paint);
        return out;
    }

    public static String encodeUriToDataUrl(Context ctx, Uri uri, int maxDim) {
        try {
            InputStream is = ctx.getContentResolver().openInputStream(uri);
            if (is == null) return null;
            ByteArrayOutputStream bos = new ByteArrayOutputStream();
            byte[] buf = new byte[8192];
            int r;
            while ((r = is.read(buf)) != -1) bos.write(buf, 0, r);
            is.close();

            Bitmap bmp = decodeSampled(bos.toByteArray(), maxDim);
            if (bmp == null) return null;

            int w = bmp.getWidth();
            int h = bmp.getHeight();
            if (w > maxDim || h > maxDim) {
                float ratio = Math.min((float) maxDim / w, (float) maxDim / h);
                bmp = Bitmap.createScaledBitmap(bmp, Math.max(1, Math.round(w * ratio)), Math.max(1, Math.round(h * ratio)), true);
            }

            ByteArrayOutputStream jpegOut = new ByteArrayOutputStream();
            bmp.compress(Bitmap.CompressFormat.JPEG, 78, jpegOut);
            String b64 = Base64.encodeToString(jpegOut.toByteArray(), Base64.NO_WRAP);
            return "data:image/jpeg;base64," + b64;
        } catch (Exception e) {
            return null;
        }
    }

    public static void notifyNewMessage(Context ctx, int unreadCount) {
        try {
            NotificationManager nm = (NotificationManager) ctx.getSystemService(Context.NOTIFICATION_SERVICE);
            if (nm == null) return;
            String chanId = "setifbook_messenger";
            if (Build.VERSION.SDK_INT >= 26) {
                NotificationChannel ch = new NotificationChannel(chanId, "SETIFBOOK Messenger", NotificationManager.IMPORTANCE_DEFAULT);
                nm.createNotificationChannel(ch);
            }
            Intent intent = new Intent(ctx, MainActivity.class);
            intent.putExtra("open_tab", 1);
            int flags = Build.VERSION.SDK_INT >= 23 ? (PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE) : PendingIntent.FLAG_UPDATE_CURRENT;
            PendingIntent pi = PendingIntent.getActivity(ctx, 201, intent, flags);

            Notification.Builder nb = Build.VERSION.SDK_INT >= 26
                ? new Notification.Builder(ctx, chanId)
                : new Notification.Builder(ctx);

            nb.setSmallIcon(R.mipmap.ic_launcher)
              .setContentTitle("💬 SETIFBOOK Messenger")
              .setContentText(Lang.t(ctx,
                  "لديك " + unreadCount + " رسالة جديدة غير مقروءة",
                  "Vous avez " + unreadCount + " nouveau(x) message(s)",
                  "You have " + unreadCount + " unread message(s)"))
              .setContentIntent(pi)
              .setAutoCancel(true);

            nm.notify(1901, nb.build());
        } catch (Exception ignored) {}
    }
}
