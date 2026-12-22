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
import android.app.Activity;
import android.net.ConnectivityManager;
import android.net.NetworkCapabilities;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import com.sidra.mobile.designsystem.buttons.SidraGlassButton;
import com.sidra.mobile.designsystem.dialogs.SidraBottomSheet;
import com.sidra.mobile.designsystem.glass.SidraGlassDrawable;
import com.sidra.mobile.designsystem.tokens.SidraTokens;
import com.sidra.mobile.features.about.DeveloperAboutView;
import java.net.Inet4Address;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.NetworkInterface;
import java.net.Proxy;
import java.net.Socket;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import com.sidra.mobile.designsystem.dialogs.SidraGlassDialog;
import com.sidra.mobile.designsystem.theme.SidraTheme;

/**
 * Problem reports. Nothing is sent by itself: the person reads the text and picks WhatsApp, copy or a GitHub issue. No token
 * lives in the app. A private message carries the home addresses; a public issue has them masked.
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
        String line = where + ": " + String.valueOf(what).replace('\n', ' ');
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

    /** the TV the person was trying to reach, so the report can test it */
    public static void target(Context c, String ip) { if (ip != null && !ip.isEmpty()) store(c).edit().putString("tv", ip).apply(); }

    /** what only this phone can tell: its own network and whether the TV's two doors answer. Runs off the main thread */
    private static String network(Context c) {
        StringBuilder s = new StringBuilder();
        String tv = store(c).getString("tv", "");
        ConnectivityManager cm = (ConnectivityManager) c.getSystemService(Context.CONNECTIVITY_SERVICE);
        NetworkCapabilities caps = cm.getNetworkCapabilities(cm.getActiveNetwork());
        s.append("- Phone network: ").append(caps == null ? "none"
            : (caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) ? "Wi-Fi" : caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) ? "mobile data" : "other")
              + (caps.hasTransport(NetworkCapabilities.TRANSPORT_VPN) ? " + VPN" : "")).append('\n');
        List<String> mine = new ArrayList<>();
        try {
            for (NetworkInterface n : Collections.list(NetworkInterface.getNetworkInterfaces()))
                for (InetAddress a : Collections.list(n.getInetAddresses()))
                    if (a instanceof Inet4Address && !a.isLoopbackAddress()) mine.add(a.getHostAddress());
        } catch (Exception ignored) { }
        s.append("- Phone IP: ").append(mine.isEmpty() ? "none" : String.join(", ", mine)).append('\n');
        if (tv.isEmpty()) return s.append("- TV IP: not chosen yet\n").toString();
        boolean same = false;
        int dot = tv.lastIndexOf('.');
        for (String ip : mine) if (dot > 0 && ip.startsWith(tv.substring(0, dot + 1))) same = true;
        s.append("- TV IP: ").append(tv).append('\n');
        s.append("- Same network (first 3 numbers): ").append(same ? "yes" : "NO").append('\n');
        s.append("- Sidra on TV (8765): ").append(door(tv, 8765)).append('\n');
        s.append("- TV debugging (5555): ").append(door(tv, 5555)).append('\n');
        return s.toString();
    }

    private static String door(String ip, int port) {
        try (Socket s = new Socket(Proxy.NO_PROXY)) {
            s.connect(new InetSocketAddress(ip, port), 2500);
            return "open";
        } catch (Exception e) {
            String m = String.valueOf(e.getMessage());
            return m.contains("REFUSED") || m.contains("refused") ? "refused" : m.contains("UNREACH") || m.contains("No route") ? "no route to the TV"
                : e instanceof java.net.SocketTimeoutException ? "no answer" : e.getClass().getSimpleName();
        }
    }

    private static String text(Context c, String problem, String network) {
        String log = store(c).getString("log", "");
        return "Sidra Mobile " + BuildConfig.VERSION_NAME + (BuildConfig.IS_FULL_EDITION ? "" : " Lite") + "\n"
            + "- " + Build.MANUFACTURER + " " + Build.MODEL + " · Android " + Build.VERSION.RELEASE + "\n"
            + (problem == null || problem.isEmpty() ? "" : "- Problem: " + problem.replace('\n', ' ') + "\n")
            + network
            + (log.isEmpty() ? "" : "\nRecent errors:\n" + log + "\n");
    }

    /** a failure the person can report: the report button is an ordinary one, and «حسنًا» only closes */
    public static void offer(Context c, SidraTheme theme, String title, String message, String problem) {
        SidraGlassDialog.confirm(c, theme, "house", title, message,
            theme.t("الإبلاغ عن مشكلة", "Report a problem"), () -> show(c, theme, problem),
            null, null, theme.t("حسنًا", "OK"));
    }

    /** tests the network first, then shows the whole report with the ways to send it */
    public static void show(Context c, SidraTheme theme, String problem) {
        Toast.makeText(c, theme.t("جارٍ فحص الاتصال لتجهيز التقرير...", "Checking the connection for the report..."), Toast.LENGTH_SHORT).show();
        new Thread(() -> {
            String report = text(c, problem, network(c));
            new Handler(Looper.getMainLooper()).post(() -> {
                if (!(c instanceof Activity) || !((Activity) c).isFinishing()) sheet(c, theme, report);
            });
        }, "sidra-report").start();
    }

    private static void sheet(Context c, SidraTheme theme, String report) {
        LinearLayout box = new LinearLayout(c);
        box.setOrientation(LinearLayout.VERTICAL);
        EditText said = new EditText(c);
        said.setHint(theme.t("اكتب ماذا حدث (اختياري)", "What happened? (optional)"));
        said.setTextColor(SidraTokens.INK);
        said.setHintTextColor(SidraTokens.INK_2);
        said.setTextSize(15f);
        said.setTypeface(theme.regular());
        int pad = SidraTokens.dp(c, 12);
        said.setPadding(pad, pad, pad, pad);
        said.setBackground(new SidraGlassDrawable(c, SidraGlassDrawable.Tier.SURFACE, theme.accent(), 14));
        add(c, box, said);

        button(c, theme, box, theme.t("إرسال للمطوّر على واتساب", "Send to the developer on WhatsApp"), true,
            v -> open(c, theme, "https://wa.me/" + DeveloperAboutView.WHATSAPP + "?text=" + Uri.encode(whole(said, report)), whole(said, report)));
        button(c, theme, box, theme.t("نسخ التقرير", "Copy the report"), false, v -> {
            copy(c, whole(said, report));
            Toast.makeText(c, theme.t("نُسخ التقرير", "Report copied"), Toast.LENGTH_SHORT).show();
        });
        // an issue is public, so addresses are masked there
        button(c, theme, box, theme.t("فتح بلاغ على GitHub (يحتاج حسابًا)", "Open a GitHub issue (needs an account)"), false,
            v -> open(c, theme, NEW_ISSUE + "?title=" + Uri.encode("Problem in " + BuildConfig.VERSION_NAME) + "&body=" + Uri.encode(mask(whole(said, report))), mask(whole(said, report))));

        TextView preview = new TextView(c);
        preview.setText(report);
        preview.setTextColor(SidraTokens.INK_2);
        preview.setTextSize(12f);
        preview.setTextDirection(View.TEXT_DIRECTION_LTR);
        preview.setTextAlignment(View.TEXT_ALIGNMENT_VIEW_START);
        preview.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
        add(c, box, preview);
        SidraBottomSheet.show(c, theme, theme.t("الإبلاغ عن مشكلة", "Report a problem"), box);
    }

    private static String whole(EditText said, String report) {
        String words = said.getText().toString().trim();
        return (words.isEmpty() ? "" : words + "\n\n") + report;
    }

    private static void add(Context c, LinearLayout box, View v) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = SidraTokens.dp(c, 10);
        box.addView(v, lp);
    }

    private static void button(Context c, SidraTheme theme, LinearLayout box, String label, boolean primary, View.OnClickListener on) {
        SidraGlassButton b = new SidraGlassButton(c, theme, label, null, primary);
        b.setOnClickListener(on);
        add(c, box, b);
    }

    private static void copy(Context c, String text) {
        ((ClipboardManager) c.getSystemService(Context.CLIPBOARD_SERVICE)).setPrimaryClip(ClipData.newPlainText("Sidra report", text));
    }

    /** the report is copied too, in case the page opens without it */
    private static void open(Context c, SidraTheme theme, String url, String text) {
        copy(c, text);
        try { c.startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)); }
        catch (RuntimeException e) { Toast.makeText(c, theme.t("تعذّر الفتح؛ نُسخ التقرير", "Could not open; the report was copied"), Toast.LENGTH_LONG).show(); }
    }
}
