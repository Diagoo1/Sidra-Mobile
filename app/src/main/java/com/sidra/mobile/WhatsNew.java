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
    static final String FOR = "0.1.7";

    static void showOnce(Context c, SidraTheme theme) {
        SharedPreferences sp = c.getSharedPreferences("whats_new", Context.MODE_PRIVATE);
        if (FOR.equals(sp.getString("seen", ""))) return;
        String text = theme.t(
            "• تظهر رسالة واضحة بسبب تعذّر أي أمر، بدل أن يبدو كأنه نُفّذ.\n"
          + "• يُظهر التطبيق «لا يرد» إذا انقطع الاتصال بالتلفزيون، ويطلب الإقران من جديد إذا لزم.\n"
          + "• لا تحلّ القيم القديمة في الهاتف محل ما غيّرته من التلفزيون.\n"
          + "• لا تضيع آخر تعديلاتك في استوديو الكروت عند الخروج.\n"
          + "• يأتي مع Sidra TV 0.17.11.",
            "• A clear message says why a command could not run, instead of looking as if it did.\n"
          + "• The app shows when the TV is not answering, and asks to pair again when needed.\n"
          + "• Old values on the phone no longer replace what you changed on the TV.\n"
          + "• Your last change in the card studio is no longer lost when you leave.\n"
          + "• Comes with Sidra TV 0.17.11.");
        SidraGlassDialog.alert(c, theme, "sparkle", theme.t("ما الجديد في ", "What is new in ") + FOR, text,
            theme.t("حسنًا", "OK"), null);
        sp.edit().putString("seen", FOR).apply();
    }
}
