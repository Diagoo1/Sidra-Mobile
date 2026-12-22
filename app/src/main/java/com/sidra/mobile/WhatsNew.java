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
    static final String FOR = "0.1.6";

    static void showOnce(Context c, SidraTheme theme) {
        SharedPreferences sp = c.getSharedPreferences("whats_new", Context.MODE_PRIVATE);
        if (FOR.equals(sp.getString("seen", ""))) return;
        String text = theme.t(
            "• تُطبَّق تعديلات الكروت العائمة على التلفزيون تلقائيًا، وتظهر رسالة واضحة إذا كان إذن الظهور غير ممنوح.\n"
          + "• لا يُرسل الهاتف إلا ما غيّرته، وإذا تعذّر شيء طُبّق الباقي وأُخبرت به.\n"
          + "• تظهر مدة «عدم الإزعاج» بالساعات، وتُنبَّه عند محاولة إضافة اختصار ثالث في مركز التحكم.\n"
          + "• يأتي مع Sidra TV 0.17.10.",
            "• Floating card changes reach the TV by themselves, with a clear message if it has not allowed them to show.\n"
          + "• The phone sends only what you changed; if something cannot be applied, the rest is and you are told.\n"
          + "• Do not disturb shows its length in hours, and a third control centre shortcut is explained.\n"
          + "• Comes with Sidra TV 0.17.10.");
        SidraGlassDialog.alert(c, theme, "sparkle", theme.t("ما الجديد في ", "What is new in ") + FOR, text,
            theme.t("حسنًا", "OK"), null);
        sp.edit().putString("seen", FOR).apply();
    }
}
