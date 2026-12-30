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
    static final String FOR = "0.4.5";

    static void showOnce(Context c, SidraTheme theme) {
        SharedPreferences sp = c.getSharedPreferences("whats_new", Context.MODE_PRIVATE);
        if (FOR.equals(sp.getString("seen", ""))) return;
        String text = theme.t(
            "• التثبيت من الهاتف يأتي الآن بأحدث إصدار: Sidra TV 0.23.3. على التلفزيون: تحكّم في إظهار الساعة والكروت وإخفائها، وصفحة جديدة للداعمين.",
            "• Installing from the phone now brings Sidra TV 0.23.3. On the TV: show or hide the clock and the cards, and a new Supporters page.");
        SidraGlassDialog.alert(c, theme, "sparkle", theme.t("ما الجديد في ", "What is new in ") + FOR, text,
            theme.t("حسنًا", "OK"), null);
        sp.edit().putString("seen", FOR).apply();
    }
}
