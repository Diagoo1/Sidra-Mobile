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
    static final String FOR = "0.1.4";

    static void showOnce(Context c, SidraTheme theme) {
        SharedPreferences sp = c.getSharedPreferences("whats_new", Context.MODE_PRIVATE);
        if (FOR.equals(sp.getString("seen", ""))) return;
        String text = theme.t(
            "• يُنزَّل التحديث ويُثبَّت من داخل التطبيق دون فتح المتصفح.\n"
          + "• شريط التنقل يتمطّط ويمكن سحبه بالإصبع، وتنزلق الصفحات عند الانتقال، وتظهر خلفية مغبّشة على أندرويد ١٢ فأحدث.\n"
          + "• خلطة الأصوات تعرض جميع أصوات التلفزيون، ولا يظهر سهم بجانب ما لا يُفتح.\n"
          + "• صفحة «كل خواص التلفزيون»: التطبيقات، والوضع الليلي، والملفات الشخصية، والروتين، والتحديثات وغيرها (تتطلب أحدث إصدار من سِدرة على التلفزيون).\n"
          + "• أصبحت أسماء أوضاع التكرار ومفاتيح محرر الكروت مطابقة لما تفعله.\n"
          + "• يعمل مفتاح العمق ويستعيد المشهد السابق، ويصل الكارت العائم إلى حافة الشاشة.\n"
          + "• يمكنك اختيار التطبيقات التي تُستثنى من الكروت العائمة.\n"
          + "• تظهر رسالة واضحة عند تعذّر الحفظ أو الإرسال، حتى فوق النوافذ.\n"
          + "• أُضيفت أصوات التنبيهات، وإدارة الختمة، وقارئ المصحف.\n"
          + "• يمكنك إرسال رابط، وجدولة رسالة، واختيار تطبيقات الضيوف.\n"
          + "• صفحة جديدة للخلفيات وشاشة التوقف، وإخفاء التطبيقات، ونقل النسخة الاحتياطية.\n"
          + "• إنشاء قوائم القرآن والابتهالات وتعديلها من الهاتف.",
            "• Updates download and install inside the app, without opening the browser.\n"
          + "• The bottom bar stretches and can be dragged, pages slide, and Android 12 and up gets blurred glass.\n"
          + "• The sound mixer lists every sound on the TV, and rows that open nothing have no arrow.\n"
          + "• A new All TV features page: apps, night mode, profiles, routines, updates and more (needs the latest Sidra on the TV).\n"
          + "• Repeat modes and card editor switches now say what they do.\n"
          + "• The depth switch works and brings back the last scene, and a floating card reaches the screen edge.\n"
          + "• You can choose the apps the floating cards leave out.\n"
          + "• You are told why saving or sending failed, above open sheets too.\n"
          + "• Alert sounds, khatma management and the mushaf reciter are here.\n"
          + "• Send a link, schedule a message and choose guest apps.\n"
          + "• A new page for backgrounds and the screensaver, hiding apps, and moving backups.\n"
          + "• Making and editing Quran and ibtihal playlists from the phone.");
        SidraGlassDialog.alert(c, theme, "sparkle", theme.t("ما الجديد في ", "What is new in ") + FOR, text,
            theme.t("حسنًا", "OK"), null);
        sp.edit().putString("seen", FOR).apply();
    }
}
