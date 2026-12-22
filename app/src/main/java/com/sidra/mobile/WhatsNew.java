package com.sidra.mobile;

import android.content.Context;
import android.content.SharedPreferences;

import com.sidra.mobile.designsystem.dialogs.SidraGlassDialog;
import com.sidra.mobile.designsystem.theme.SidraTheme;

/** Shown once after an update. Rewrite the lines with every release, in Modern Standard Arabic;
 *  the build fails until FOR names the new version. */
final class WhatsNew {
    private WhatsNew() { }

    /** the version these lines were written for; app/build.gradle compares it with versionName */
    static final String FOR = "0.1.10";

    static void showOnce(Context c, SidraTheme theme) {
        SharedPreferences sp = c.getSharedPreferences("whats_new", Context.MODE_PRIVATE);
        if (FOR.equals(sp.getString("seen", ""))) return;
        String text = theme.t(
            "• أيقونات جديدة في التطبيق كله (Hugeicons).\n"
          + "• درجة تركوازي أفتح وزجاج أوضح، بدون شريط اللمعة فوق الأزرار.\n"
          + "• صفحة «عن المطوّر» بهوية سِدرة.\n"
          + "• تنزيل التحديث في لوحة واحدة بشريط تقدّم، بدون وميض.",
            "• New icons across the app (Hugeicons).\n"
          + "• A lighter teal and clearer glass, without the gleam line on buttons.\n"
          + "• The developer page now wears Sidra colours.\n"
          + "• Updates download in one sheet with a progress bar, without flicker.");
        SidraGlassDialog.alert(c, theme, "sparkle", theme.t("ما الجديد في ", "What is new in ") + FOR, text,
            theme.t("حسنًا", "OK"), null);
        sp.edit().putString("seen", FOR).apply();
    }
}
