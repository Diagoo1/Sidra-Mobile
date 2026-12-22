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
    static final String FOR = "0.1.9";

    static void showOnce(Context c, SidraTheme theme) {
        SharedPreferences sp = c.getSharedPreferences("whats_new", Context.MODE_PRIVATE);
        if (FOR.equals(sp.getString("seen", ""))) return;
        String text = theme.t(
            "• التقرير يفحص الشبكة بنفسه: عنوان الهاتف والتلفزيون، وهل يرد التلفزيون.\n"
          + "• يمكنك إرساله للمطوّر على واتساب دون أي حساب، أو نسخه، أو فتح بلاغ على GitHub.\n"
          + "• خانة اختيارية لتكتب ما حدث.",
            "• The report checks the network itself: phone and TV addresses, and whether the TV answers.\n"
          + "• Send it to the developer on WhatsApp with no account, copy it, or open a GitHub issue.\n"
          + "• An optional box to say what happened.");
        SidraGlassDialog.alert(c, theme, "sparkle", theme.t("ما الجديد في ", "What is new in ") + FOR, text,
            theme.t("حسنًا", "OK"), null);
        sp.edit().putString("seen", FOR).apply();
    }
}
