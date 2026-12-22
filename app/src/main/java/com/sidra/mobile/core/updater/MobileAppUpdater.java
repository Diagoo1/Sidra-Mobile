package com.sidra.mobile.core.updater;

import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.pm.PackageInstaller;
import android.os.Build;
import android.provider.Settings;
import android.widget.Toast;
import com.sidra.mobile.designsystem.controls.SidraProgressBar;
import com.sidra.mobile.designsystem.dialogs.SidraBottomSheet;
import java.io.OutputStream;
import java.security.MessageDigest;
import android.content.Intent;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;
import com.sidra.mobile.BuildConfig;
import com.sidra.mobile.designsystem.dialogs.SidraGlassDialog;
import com.sidra.mobile.designsystem.theme.SidraTheme;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import org.json.JSONArray;
import org.json.JSONObject;

/**
 * Checks Sidra Mobile's own GitHub Releases (Diagoo1/Sidra-Mobile) — never Sidra-TV.
 * Selects Sidra-Mobile.apk for Full edition and Sidra-Mobile-Lite.apk for Lite edition.
 */
public final class MobileAppUpdater {
    public static final String REPO = "Diagoo1/Sidra-Mobile";
    public static final String LATEST_API = "https://api.github.com/repos/" + REPO + "/releases/latest";
    public static final String RELEASES_URL = "https://github.com/" + REPO + "/releases/latest";

    private static final Handler MAIN = new Handler(Looper.getMainLooper());

    private static volatile boolean busy;

    private MobileAppUpdater() {}

    public static String expectedApkName() {
        return BuildConfig.IS_FULL_EDITION ? "Sidra-Mobile.apk" : "Sidra-Mobile-Lite.apk";
    }

    public static String currentDisplayVersion() {
        return BuildConfig.VERSION_NAME + " (Beta)";
    }

    public static void checkForUpdate(Context ctx, SidraTheme theme, java.util.function.Consumer<String> onToast) {
        onToast.accept(theme.t("جارٍ التحقق من تحديثات سِدرة للموبايل…", "Checking Sidra Mobile updates…"));
        new Thread(() -> {
            HttpURLConnection c = null;
            try {
                c = (HttpURLConnection) new URL(LATEST_API).openConnection();
                c.setConnectTimeout(10_000);
                c.setReadTimeout(12_000);
                c.setRequestProperty("Accept", "application/vnd.github+json");
                c.setRequestProperty("User-Agent", "SidraMobile/" + BuildConfig.VERSION_NAME);
                int code = c.getResponseCode();
                if (code != 200) {
                    MAIN.post(() -> onToast.accept(theme.t("تعذر التحقق الآن (رمز " + code + ")", "Update check failed (" + code + ")")));
                    return;
                }
                String body = readAll(c.getInputStream());
                JSONObject rel = new JSONObject(body);
                String tag = rel.optString("tag_name", "").trim();
                String cleanTag = tag.startsWith("v") || tag.startsWith("V") ? tag.substring(1) : tag;
                String releaseTitle = rel.optString("name", tag);
                                String wantedAsset = expectedApkName();
                String downloadUrl = "", digest = "";
                JSONArray assets = rel.optJSONArray("assets");
                if (assets != null) {
                    for (int i = 0; i < assets.length(); i++) {
                        JSONObject a = assets.optJSONObject(i);
                        if (a != null && wantedAsset.equalsIgnoreCase(a.optString("name", ""))) {
                            downloadUrl = a.optString("browser_download_url", "");
                            digest = a.optString("digest", "");
                            break;
                        }
                    }
                }
                final boolean newer = compareSemVer(cleanTag, BuildConfig.VERSION_NAME) > 0;
                final String finalUrl = downloadUrl, finalDigest = digest;
                final String finalTitle = releaseTitle.isEmpty() ? tag : releaseTitle;
                MAIN.post(() -> {
                    if (newer && finalUrl.isEmpty()) {
                        onToast.accept(theme.t("الإصدار الجديد لا يحوي ملف هذه النسخة", "The release has no file for this edition"));
                    } else if (newer) {
                        SidraGlassDialog.confirm(ctx, theme,
                            "cloud_arrow_down",
                            theme.t("تحديث جديد متاح", "New Update Available"),
                            theme.t("الإصدار المتاح: ", "Available release: ") + finalTitle
                                + "\n" + theme.t("الإصدار الحالي: ", "Installed: ") + currentDisplayVersion()
                                + "\n\n" + theme.t("يُنزَّل ويُثبَّت من داخل التطبيق، ثم يُغلق التطبيق ليكتمل التحديث.", "It downloads and installs inside the app, which then closes to finish."),
                            theme.t("تحديث الآن", "Update now"),
                            () -> install(ctx, theme, finalUrl, finalDigest, onToast),
                            null, null,
                            theme.t("لاحقاً", "Later"));
                    } else {
                        onToast.accept(theme.t("لديك أحدث إصدار من سِدرة للموبايل (" + currentDisplayVersion() + ")",
                            "You are on the latest Sidra Mobile (" + currentDisplayVersion() + ")"));
                    }
                });
            } catch (Exception e) {
                MAIN.post(() -> onToast.accept(theme.t("تعذر الاتصال بـ GitHub للتحقق من التحديثات", "Could not reach GitHub for updates")));
            } finally {
                if (c != null) c.disconnect();
            }
        }, "sidra-mobile-updater").start();
    }

    /** downloads this edition's APK into a system install session; the same app signed with the same key, so settings stay */
    private static void install(Context ctx, SidraTheme theme, String url, String digest, java.util.function.Consumer<String> onToast) {
        Context c = ctx.getApplicationContext();
        if (!c.getPackageManager().canRequestPackageInstalls()) {
            onToast.accept(theme.t("اسمح لسِدرة بتثبيت التحديثات ثم أعد المحاولة", "Allow Sidra to install updates, then try again"));
            ctx.startActivity(new Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:" + c.getPackageName()))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
            return;
        }
        if (busy) return;
        busy = true;
        final SidraProgressBar bar = new SidraProgressBar(ctx, theme, theme.t("تنزيل التحديث", "Downloading the update"), "0%",
            theme.t("اترك التطبيق مفتوحًا حتى يكتمل", "Keep the app open until it finishes"), 0);
        final android.app.Dialog sheet = SidraBottomSheet.show(ctx, theme, theme.t("تحديث سِدرة", "Updating Sidra"), bar);

        new Thread(() -> {
            PackageInstaller.Session s = null;
            try {
                HttpURLConnection h = (HttpURLConnection) new URL(url).openConnection();
                h.setConnectTimeout(12_000);
                h.setReadTimeout(20_000);
                h.setRequestProperty("User-Agent", "SidraMobile/" + BuildConfig.VERSION_NAME);
                if (h.getResponseCode() != 200) throw new java.io.IOException("http " + h.getResponseCode());
                long total = h.getContentLengthLong();
                PackageInstaller pi = c.getPackageManager().getPackageInstaller();
                PackageInstaller.SessionParams sp = new PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL);
                sp.setAppPackageName(c.getPackageName());
                if (Build.VERSION.SDK_INT >= 31) sp.setRequireUserAction(PackageInstaller.SessionParams.USER_ACTION_NOT_REQUIRED);
                int id = pi.createSession(sp);
                s = pi.openSession(id);
                MessageDigest sum = MessageDigest.getInstance("SHA-256");
                long done = 0;
                int said = 0;
                try (InputStream in = h.getInputStream(); OutputStream out = s.openWrite("update.apk", 0, total > 0 ? total : -1)) {
                    byte[] buf = new byte[64 * 1024];
                    int n;
                    while ((n = in.read(buf)) > 0) {
                        out.write(buf, 0, n);
                        sum.update(buf, 0, n);
                        done += n;
                        int step = total > 0 ? (int) (done * 100 / total) : 0;
                        if (step > said) {
                            said = step;
                            final int pc = step;
                            MAIN.post(() -> bar.update(null, pc + "%", theme.t("اترك التطبيق مفتوحًا حتى يكتمل", "Keep the app open until it finishes"), pc));
                        }
                    }
                    s.fsync(out);
                }
                if (digest.startsWith("sha256:")) {
                    StringBuilder hex = new StringBuilder();
                    for (byte x : sum.digest()) hex.append(String.format(java.util.Locale.ROOT, "%02x", x));
                    if (!digest.substring(7).equalsIgnoreCase(hex.toString())) throw new java.io.IOException("damaged");
                }
                MAIN.post(() -> bar.update(theme.t("جارٍ التثبيت…", "Installing…"), "100%", theme.t("سيُغلق التطبيق ليكتمل التحديث", "The app will close to finish"), 100));
                PendingIntent done2 = PendingIntent.getBroadcast(c, id, new Intent(c, InstallResult.class),
                    PendingIntent.FLAG_UPDATE_CURRENT | (Build.VERSION.SDK_INT >= 31 ? PendingIntent.FLAG_MUTABLE : 0));
                s.commit(done2.getIntentSender());
                s.close();
            } catch (Exception e) {
                if (s != null) try { s.abandon(); } catch (RuntimeException ignored) {}
                MAIN.post(() -> sheet.dismiss());
                MAIN.post(() -> onToast.accept(theme.t("تعذّر التحديث، تأكد من الاتصال بالإنترنت", "Update failed, check the internet")));
            } finally {
                busy = false;
            }
        }, "sidra-mobile-install").start();
    }

    /** the installer's answer: passes on the system's confirmation when it wants one, and says when it failed */
    public static final class InstallResult extends BroadcastReceiver {
        @Override public void onReceive(Context c, Intent i) {
            int status = i.getIntExtra(PackageInstaller.EXTRA_STATUS, PackageInstaller.STATUS_FAILURE);
            if (status == PackageInstaller.STATUS_PENDING_USER_ACTION) {
                Intent go = i.getParcelableExtra(Intent.EXTRA_INTENT);
                if (go != null) c.startActivity(go.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
            } else if (status != PackageInstaller.STATUS_SUCCESS && status != PackageInstaller.STATUS_FAILURE_ABORTED) {
                Toast.makeText(c, "تعذّر تثبيت التحديث · Update not installed", Toast.LENGTH_LONG).show();
            }
        }
    }

    public static int compareSemVer(String a, String b) {
        int[] pa = parseSemVer(a);
        int[] pb = parseSemVer(b);
        for (int i = 0; i < 3; i++) {
            if (pa[i] != pb[i]) return Integer.compare(pa[i], pb[i]);
        }
        return 0;
    }

    private static int[] parseSemVer(String v) {
        int[] out = new int[3];
        if (v == null) return out;
        String clean = v.trim();
        int sp = clean.indexOf(' ');
        if (sp > 0) clean = clean.substring(0, sp);
        int dash = clean.indexOf('-');
        if (dash > 0) clean = clean.substring(0, dash);
        String[] parts = clean.split("\\.");
        for (int i = 0; i < Math.min(3, parts.length); i++) {
            try { out[i] = Integer.parseInt(parts[i].replaceAll("[^0-9]", "")); }
            catch (NumberFormatException ignored) {}
        }
        return out;
    }

    private static String readAll(InputStream in) throws Exception {
        ByteArrayOutputStream bos = new ByteArrayOutputStream();
        byte[] buf = new byte[4096];
        int n;
        while ((n = in.read(buf)) > 0) bos.write(buf, 0, n);
        return bos.toString(StandardCharsets.UTF_8.name());
    }
}
