package com.sidra.mobile.core.updater;

import android.content.Context;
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
                String htmlUrl = rel.optString("html_url", RELEASES_URL);
                String wantedAsset = expectedApkName();
                String downloadUrl = htmlUrl;
                JSONArray assets = rel.optJSONArray("assets");
                if (assets != null) {
                    for (int i = 0; i < assets.length(); i++) {
                        JSONObject a = assets.optJSONObject(i);
                        if (a != null && wantedAsset.equalsIgnoreCase(a.optString("name", ""))) {
                            downloadUrl = a.optString("browser_download_url", htmlUrl);
                            break;
                        }
                    }
                }
                final boolean newer = compareSemVer(cleanTag, BuildConfig.VERSION_NAME) > 0;
                final String finalUrl = downloadUrl;
                final String finalTitle = releaseTitle.isEmpty() ? tag : releaseTitle;
                MAIN.post(() -> {
                    if (newer) {
                        SidraGlassDialog.confirm(ctx, theme,
                            theme.t("تحديث جديد متاح", "New Update Available"),
                            theme.t("الإصدار المتاح: ", "Available release: ") + finalTitle
                                + "\n" + theme.t("الإصدار الحالي: ", "Installed: ") + currentDisplayVersion()
                                + "\n\n" + theme.t("الحزمة المطابقة: ", "Matching APK: ") + wantedAsset,
                            "cloud_arrow_down",
                            theme.t("تنزيل التحديث", "Download Update"),
                            () -> {
                                try {
                                    ctx.startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(finalUrl))
                                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
                                } catch (RuntimeException e) {
                                    onToast.accept(theme.t("تعذر فتح رابط التنزيل", "Could not open download link"));
                                }
                            },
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
