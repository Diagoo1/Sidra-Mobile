package com.sidra.mobile.core;

/** Only the sentence-maker the installer asks for; the phone app's Report draws its own screens. */
public final class Report {
    private Report() {}

    /** a sentence a person can act on, for the usual network failures; other text is returned as it is */
    public static String explain(String raw, boolean ar) {
        if (raw == null) return "";
        if (raw.contains("EHOSTUNREACH") || raw.contains("ENETUNREACH") || raw.contains("No route to host") || raw.contains("unreachable"))
            return ar ? "الموبايل لا يصل إلى التلفزيون. تأكد أن التلفزيون يعمل وأنهما على نفس شبكة الواي فاي، وأن عنوانه لم يتغيّر (ابحث من جديد)."
                      : "The phone cannot reach the TV. Check that the TV is on, both are on the same Wi-Fi, and its address has not changed (search again).";
        if (raw.contains("ECONNREFUSED") || raw.contains("Connection refused"))
            return ar ? "التلفزيون رفض الاتصال. فعّل «تصحيح الأخطاء» من خيارات المطوّر على التلفزيون ثم أعد المحاولة."
                      : "The TV refused the connection. Turn on debugging in the TV's developer options and try again.";
        if (raw.contains("timed out") || raw.contains("ETIMEDOUT") || raw.contains("failed to connect"))
            return ar ? "التلفزيون لا يرد. تأكد أنه يعمل وعلى نفس الشبكة، ووافق على أي رسالة تظهر على شاشته."
                      : "The TV did not answer. Check that it is on and on the same network, and accept any prompt on its screen.";
        return raw;
    }
}
