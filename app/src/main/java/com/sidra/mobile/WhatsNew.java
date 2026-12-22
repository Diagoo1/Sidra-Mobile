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
    static final String FOR = "0.1.8";

    static void showOnce(Context c, SidraTheme theme) {
        SharedPreferences sp = c.getSharedPreferences("whats_new", Context.MODE_PRIVATE);
        if (FOR.equals(sp.getString("seen", ""))) return;
        String text = theme.t(
            "• رسائل مفهومة عندما لا يصل الهاتف إلى التلفزيون، بدل النص التقني.\n"
          + "• زر «الإبلاغ عن مشكلة» عند فشل الاتصال أو التثبيت أو إصلاح زر الهوم، وفي الإعدادات.\n"
          + "• يأتي مع Sidra TV 0.17.12.",
            "• Plain messages when the phone cannot reach the TV, instead of technical text.\n"
          + "• \"Report a problem\" when connecting, installing or repairing the Home button fails, and in Settings.\n"
          + "• Comes with Sidra TV 0.17.12.");
        SidraGlassDialog.alert(c, theme, "sparkle", theme.t("ما الجديد في ", "What is new in ") + FOR, text,
            theme.t("حسنًا", "OK"), null);
        sp.edit().putString("seen", FOR).apply();
    }
}
