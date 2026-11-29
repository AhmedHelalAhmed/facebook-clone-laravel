package dz.setifbook.lite;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.DialogInterface;
import android.view.View;

import org.json.JSONObject;

public class Lang {
    public static String get(Context ctx) {
        String code = ApiClient.prefs(ctx).getString("app_locale", "ar");
        if (!"fr".equals(code) && !"en".equals(code)) {
            return "ar";
        }
        return code;
    }

    public static void set(Context ctx, String code) {
        if (!"fr".equals(code) && !"en".equals(code)) {
            code = "ar";
        }
        ApiClient.prefs(ctx).edit().putString("app_locale", code).apply();
        if (ApiClient.getToken(ctx).length() > 0) {
            try {
                JSONObject body = new JSONObject();
                body.put("locale", code);
                ApiClient.put(ctx, "/api/profile", body, null);
            } catch (Exception ignored) {}
        }
    }

    public static boolean isRtl(Context ctx) {
        return "ar".equals(get(ctx));
    }

    public static void applyDirection(Activity act) {
        act.getWindow().getDecorView().setLayoutDirection(
            isRtl(act) ? View.LAYOUT_DIRECTION_RTL : View.LAYOUT_DIRECTION_LTR
        );
    }

    public static String badgeLabel(Context ctx) {
        String c = get(ctx);
        if ("fr".equals(c)) return "🌐 FR";
        if ("en".equals(c)) return "🌐 EN";
        return "🌐 ع";
    }

    public static String t(Context ctx, String ar, String fr, String en) {
        String c = get(ctx);
        if ("fr".equals(c)) return fr;
        if ("en".equals(c)) return en;
        return ar;
    }

    public static void showPicker(final Activity act, final Runnable onChanged) {
        final String[] codes = new String[]{"ar", "fr", "en"};
        String cur = get(act);
        int checked = "fr".equals(cur) ? 1 : ("en".equals(cur) ? 2 : 0);
        String[] labels = new String[]{
            "🇩🇿 العربية (Arabic)",
            "🇫🇷 Français (French)",
            "🇬🇧 English (الإنجليزية)"
        };

        new AlertDialog.Builder(act)
            .setTitle(t(act, "🌐 اختر لغة التطبيق", "🌐 Choisir la langue", "🌐 Select Language"))
            .setSingleChoiceItems(labels, checked, new DialogInterface.OnClickListener() {
                @Override
                public void onClick(DialogInterface dialog, int which) {
                    dialog.dismiss();
                    set(act, codes[which]);
                    applyDirection(act);
                    if (onChanged != null) {
                        onChanged.run();
                    }
                }
            })
            .setNegativeButton(t(act, "إلغاء", "Annuler", "Cancel"), null)
            .show();
    }
}
