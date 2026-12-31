package com.sidra.mobile.core.network;

import org.json.JSONObject;

/** What to tell the person when the television did not do what was asked: one wording for every screen. */
public final class Reply {
    private Reply() {}

    /** the short reason behind what Android's installer printed over debugging */
    public static String installReason(String said) {
        if (said == null || !said.contains("INSTALL_")) return said != null && said.startsWith("install failed") ? "refused" : "debug";
        if (said.contains("STORAGE")) return "space";
        if (said.contains("SPLIT")) return "split";
        if (said.contains("ABIS") || said.contains("OLDER_SDK") || said.contains("MISSING_FEATURE") || said.contains("MISSING_SHARED_LIBRARY")) return "incompatible";
        if (said.contains("DOWNGRADE") || said.contains("UPDATE_INCOMPATIBLE")) return "conflict";
        if (said.contains("PARSE_FAILED") || said.contains("INVALID_APK")) return "notapk";
        return "refused";
    }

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
        if ("allow".equals(why)) return ar ? "اسمح لسِدرة بتثبيت التطبيقات من الصفحة التي ظهرت على التلفزيون، ثم أرسل مرة أخرى" : "Allow Sidra to install apps on the page now open on the TV, then send again";
        if ("store".equals(why)) return ar ? "نسخة سِدرة على التلفزيون من المتجر ولا تثبّت تطبيقات. جرّب الطريقة المباشرة" : "Sidra on the TV is the store edition, which installs nothing. Try the direct way";
        if ("old".equals(why)) return ar ? "حدّث سِدرة على التلفزيون أولًا، أو جرّب الطريقة المباشرة" : "Update Sidra on the TV first, or try the direct way";
        if ("space".equals(why)) return ar ? "لا توجد مساحة كافية على التلفزيون" : "Not enough space on the TV";
        if ("notapk".equals(why)) return ar ? "هذا ليس ملف APK صالحًا. ملفات XAPK وAPKS لا تعمل هنا" : "This is not a valid APK. XAPK and APKS files do not work here";
        if ("split".equals(why)) return ar ? "هذا التطبيق مقسّم على عدة ملفات. نزّل نسخته الكاملة بصيغة APK واحدة" : "This app is split into several files. Get its full version as one APK";
        if ("incompatible".equals(why)) return ar ? "هذا التطبيق لا يناسب هذا التلفزيون" : "This app does not suit this TV";
        if ("conflict".equals(why)) return ar ? "على التلفزيون نسخة أحدث من هذا التطبيق أو بتوقيع مختلف. احذفها أولًا" : "The TV has a newer copy of this app or one signed differently. Remove it first";
        if ("declined".equals(why)) return ar ? "لم تتم الموافقة على التثبيت من التلفزيون" : "The install was not approved on the TV";
        if ("busy".equals(why)) return ar ? "التلفزيون يستقبل تطبيقًا آخر الآن" : "The TV is receiving another app now";
        if ("cut".equals(why)) return ar ? "انقطع الإرسال قبل أن يكتمل. أعد المحاولة" : "Sending stopped before the end. Try again";
        if ("waiting".equals(why)) return ar ? "وصل التطبيق، ولم تصلنا الموافقة بعد. أكمل التثبيت من شاشة التلفزيون" : "The app arrived but is not approved yet. Finish the install on the TV screen";
        if ("debug".equals(why)) return ar ? "تعذّر الدخول إلى التلفزيون. فعّل «تصحيح الأخطاء» من خيارات المطوّر ووافق على الرسالة على الشاشة" : "Could not get into the TV. Turn on debugging in its developer options and accept the prompt on the screen";
        if ("refused".equals(why)) return ar ? "رفض نظام التلفزيون تثبيت هذا التطبيق" : "The TV's system refused to install this app";
        // no "ok" at all is a television that stumbled, not one that did it
        if (!r.optBoolean("ok")) return ar ? "لم ينفّذ التلفزيون الأمر" : "The TV did not do that";
        return null;
    }
}
