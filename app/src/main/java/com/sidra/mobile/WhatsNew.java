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
    static final String FOR = "0.1.5";

    static void showOnce(Context c, SidraTheme theme) {
        SharedPreferences sp = c.getSharedPreferences("whats_new", Context.MODE_PRIVATE);
        if (FOR.equals(sp.getString("seen", ""))) return;
        String text = theme.t(
            "• بقيت فقاعة شريط التنقل داخل الشريط عند طرفيه أثناء حركتها وسحبها.\n"
          + "• لم تعد البطاقات تكبر عن حجمها بعد الضغط عليها، فلا تُقصّ أطرافها.\n"
          + "• لا تتحرك البطاقة عند اللمس بقصد التمرير.",
            "• The bottom bar bubble stays inside the bar at both ends.\n"
          + "• Cards no longer grow past their size after a press, so their edges are not cut.\n"
          + "• A card no longer moves when you touch it only to scroll.");
        SidraGlassDialog.alert(c, theme, "sparkle", theme.t("ما الجديد في ", "What is new in ") + FOR, text,
            theme.t("حسنًا", "OK"), null);
        sp.edit().putString("seen", FOR).apply();
    }
}
