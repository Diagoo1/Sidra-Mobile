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
    static final String FOR = "0.4.0";

    static void showOnce(Context c, SidraTheme theme) {
        SharedPreferences sp = c.getSharedPreferences("whats_new", Context.MODE_PRIVATE);
        if (FOR.equals(sp.getString("seen", ""))) return;
        String text = theme.t(
            "• وقت ثابت للجمعة: فعّله من صفحة الصلاة، وحدّد وقت الشتاء ووقت الصيف.\n"
          + "• يحتاج إلى Sidra TV 0.20.0 على التلفزيون.",
            "• A fixed Jumu'ah time: turn it on from the prayer page and set the winter and summer hours.\n"
          + "• Needs Sidra TV 0.20.0 on the television.");
        SidraGlassDialog.alert(c, theme, "sparkle", theme.t("ما الجديد في ", "What is new in ") + FOR, text,
            theme.t("حسنًا", "OK"), null);
        sp.edit().putString("seen", FOR).apply();
    }
}
