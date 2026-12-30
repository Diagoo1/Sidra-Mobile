package com.sidra.mobile.core.network;

import org.json.JSONObject;

/** What to tell the person when the television did not do what was asked: one wording for every screen. */
public final class Reply {
    private Reply() {}

    /** null when the television did it */
    public static String problem(boolean ar, JSONObject r) {
        if (r != null && r.optBoolean("slow")) return ar ? "تأخّر التلفزيون في الرد، تأكّد من النتيجة على الشاشة" : "The TV took too long; check the screen for the result";
        if (r == null || r.optBoolean("offline")) return ar ? "التلفزيون غير متصل" : "TV is offline";
        if (r.optBoolean("auth")) return ar ? "انتهى ربط الهاتف، اربطه بالتلفزيون من جديد" : "Pairing ended; pair this phone with the TV again";
        if ("guests".equals(r.optString("reason"))) return ar ? "وضع الضيوف مفعّل على التلفزيون" : "Guest mode is on at the TV";
        if (r.optBoolean("locked")) return ar ? "افتح إذن التعديل من التلفزيون أولًا" : "Allow editing on the TV first";
        String why = r.optString("why");
        if (r.optBoolean("perm") || "perm".equals(why)) return ar ? "امنح سِدرة على التلفزيون إذن «الظهور فوق التطبيقات» أولًا" : "First allow Sidra on the TV to display over other apps";
        if (r.optBoolean("off")) return ar ? "استقبال الروابط متوقف على التلفزيون" : "Link receiving is off on the TV";
        if ("front".equals(why)) return ar ? "افتح سِدرة على شاشة التلفزيون ثم اضغط مرة أخرى" : "Bring Sidra up on the TV, then press again";
        if ("big".equals(why)) return ar ? "القائمة كبيرة جدًا على الإرسال من الهاتف" : "That list is too large to send from the phone";
        if ("blocked".equals(why)) return ar ? "هذا التطبيق غير متاح للملف الحالي" : "The current profile cannot open that app";
        if ("missing".equals(why)) return ar ? "لم يعد هذا موجودًا على التلفزيون" : "That is no longer on the TV";
        if ("full".equals(why)) return ar ? "يوجد اختصاران بالفعل — أزل أحدهما أولًا" : "Two shortcuts already — remove one first";
        if ("pin".equals(why)) return ar ? "غيّر الملف من التلفزيون لأنه محمي برمز" : "Switch profiles on the TV; they are protected by a PIN";
        // no "ok" at all is a television that stumbled, not one that did it
        if (!r.optBoolean("ok")) return ar ? "لم ينفّذ التلفزيون الأمر" : "The TV did not do that";
        return null;
    }
}
