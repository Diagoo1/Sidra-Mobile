package com.sidra.mobile.core;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.net.Uri;
import android.os.Build;

import com.sidra.mobile.BuildConfig;
import android.widget.Toast;
import com.sidra.mobile.designsystem.dialogs.SidraGlassDialog;
import com.sidra.mobile.designsystem.theme.SidraTheme;

/**
 * Problem reports. Nothing is sent by itself: the person reads the text, and GitHub opens with it filled in under their own
 * account. No token lives in the app, and addresses are masked because an issue is public.
 */
public final class Report {
    private Report() { }

    private static final String NEW_ISSUE = "https://github.com/Diagoo1/Sidra-Mobile/issues/new";
    private static final int KEEP = 8;

    private static SharedPreferences store(Context c) { return c.getSharedPreferences("report", Context.MODE_PRIVATE); }

    static String mask(String s) {
        return s == null ? "" : s.replaceAll("\\b(?:\\d{1,3}\\.){3}\\d{1,3}\\b", "x.x.x.x");
    }

    /** remembers the last few failures, newest first */
    public static void note(Context c, String where, String what) {
        String line = where + ": " + mask(what).replace('\n', ' ');
        if (line.length() > 200) line = line.substring(0, 200);
        String[] old = store(c).getString("log", "").split("\n");
        StringBuilder s = new StringBuilder(line);
        for (int i = 0, n = 1; i < old.length && n < KEEP; i++)
            if (!old[i].isEmpty() && !old[i].equals(line)) { s.append('\n').append(old[i]); n++; }
        store(c).edit().putString("log", s.toString()).apply();
    }

    /** keeps where the app crashed, for the next report; the system still handles the crash */
    public static void watchCrashes(Context c) {
        final Context app = c.getApplicationContext();
        final Thread.UncaughtExceptionHandler next = Thread.getDefaultUncaughtExceptionHandler();
        if (next != null && next.getClass().getName().startsWith(Report.class.getName())) return;
        Thread.setDefaultUncaughtExceptionHandler(new Thread.UncaughtExceptionHandler() {
            @Override public void uncaughtException(Thread t, Throwable e) {
                try {
                    StackTraceElement[] at = e.getStackTrace();
                    note(app, "crash", e.getClass().getSimpleName() + (at.length > 0 ? " at " + at[0] : ""));
                    store(app).edit().commit();
                } catch (RuntimeException ignored) { }
                if (next != null) next.uncaughtException(t, e);
            }
        });
    }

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

    private static String text(Context c, String problem) {
        String log = store(c).getString("log", "");
        return "**What happened / ماذا حدث؟**\n\n\n"
            + "---\n"
            + "- Sidra Mobile " + BuildConfig.VERSION_NAME + (BuildConfig.IS_FULL_EDITION ? "" : " Lite") + "\n"
            + "- " + Build.MANUFACTURER + " " + Build.MODEL + " · Android " + Build.VERSION.RELEASE + "\n"
            + (problem == null || problem.isEmpty() ? "" : "- " + mask(problem).replace('\n', ' ') + "\n")
            + (log.isEmpty() ? "" : "\nRecent errors:\n```\n" + log + "\n```\n");
    }

    /** a failure the person can report: the report button is an ordinary one, and «حسنًا» only closes */
    public static void offer(Context c, SidraTheme theme, String title, String message, String problem) {
        SidraGlassDialog.confirm(c, theme, "house", title, message,
            theme.t("الإبلاغ عن مشكلة", "Report a problem"), () -> show(c, theme, problem),
            null, null, theme.t("حسنًا", "OK"));
    }

    /** shows what the report holds, then opens GitHub with it filled in */
    public static void show(Context c, SidraTheme theme, String problem) {
        String body = text(c, problem);
        String url = NEW_ISSUE + "?title=" + Uri.encode("Problem in " + BuildConfig.VERSION_NAME) + "&body=" + Uri.encode(body);
        SidraGlassDialog.confirm(c, theme, "globe",
            theme.t("الإبلاغ عن مشكلة", "Report a problem"),
            theme.t("سيفتح GitHub بهذا التقرير، وتحتاج إلى حساب فيه لإرساله. التقرير علني، ويُنسخ أيضًا لترسله بأي طريقة أخرى.\n\n",
                    "GitHub opens with this report; you need an account there to send it. Reports are public. It is also copied, to send another way.\n\n") + body,
            theme.t("فتح GitHub", "Open GitHub"), () -> {
                ((ClipboardManager) c.getSystemService(Context.CLIPBOARD_SERVICE)).setPrimaryClip(ClipData.newPlainText("Sidra report", body));
                try { c.startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)); }
                catch (RuntimeException e) { Toast.makeText(c, theme.t("لا يوجد متصفح؛ نُسخ التقرير", "No browser; the report was copied"), Toast.LENGTH_LONG).show(); }
            },
            null, null, theme.t("إغلاق", "Close"));
    }
}
