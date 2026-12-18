package com.sidra.mobile.core.installer;

import android.content.Context;
import com.sidra.mobile.BuildConfig;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;

/**
 * Lite Edition Provider (DownloadTvPackageProvider):
 * - Zero bundled tv.bin (keeps SIDRA Mobile Lite ~0.5 MiB).
 * - Never auto-downloads on launch; only fetches on explicit user TV install/update.
 * - Checks free storage (>= 64 MB) before downloading.
 * - Supports HTTP Range resume with ETag / If-Range server-change detection & HTTP 416 recovery.
 * - Verifies SHA-256 + com.sidra.tv identity + downgrade guard + trusted signing cert SHA-256.
 */
public final class EditionPackageProvider implements TvPackageProvider {
    private static final long MIN_FREE_BYTES = 64L * 1024L * 1024L;
    private volatile boolean cancelled = false;
    private volatile HttpURLConnection activeConn;

    private static File cacheDir(Context ctx) {
        File dir = new File(ctx.getFilesDir(), "tv_cache");
        if (!dir.exists()) dir.mkdirs();
        return dir;
    }

    private static File cachedApk(Context ctx) { return new File(cacheDir(ctx), "sidra_tv.apk"); }
    private static File partApk(Context ctx) { return new File(cacheDir(ctx), "sidra_tv.apk.part"); }
    private static File etagFile(Context ctx) { return new File(cacheDir(ctx), "sidra_tv.apk.etag"); }

    @Override public boolean isOfflineReady() { return false; }
    @Override public String editionBadge() { return "LITE"; }
    @Override public String editionTitle(boolean ar) { return ar ? "النسخة الخفيفة" : "Lite Edition"; }

    @Override
    public long cachedBytes(Context ctx) {
        File f = cachedApk(ctx);
        return f.isFile() ? f.length() : 0;
    }

    @Override
    public void clearCache(Context ctx) {
        File dir = cacheDir(ctx);
        File[] files = dir.listFiles();
        if (files != null) for (File f : files) f.delete();
    }

    @Override
    public void cancel() {
        cancelled = true;
        HttpURLConnection c = activeConn;
        if (c != null) try { c.disconnect(); } catch (Exception ignored) {}
    }

    @Override
    public void prepare(Context ctx, long installedTvVersionCode, PrepareListener listener) {
        cancelled = false;
        File target = cachedApk(ctx);

        // 1. Reuse locally cached APK if already verified (SHA-256 + cert + version)
        if (target.isFile() && target.length() > 4096) {
            listener.onProgress(50, "جارٍ التحقق من النسخة المحفوظة محليًا...", "Verifying locally cached TV package...");
            TvPackageVerifier.VerificationResult vr = TvPackageVerifier.verifyArchive(
                ctx, target, BuildConfig.TV_EXPECTED_SHA256, BuildConfig.TV_TRUSTED_CERT_SHA256,
                BuildConfig.TV_MIN_VERSION_CODE, installedTvVersionCode);
            if (vr.ok) {
                listener.onProgress(100, "النسخة المحفوظة موثّقة وجاهزة للتثبيت", "Cached TV package verified & ready");
                listener.onReady(filePackage(target, vr.versionCode));
                return;
            }
            target.delete();
        }

        // 2. Check official release URL (never invent a fake URL)
        String urlStr = BuildConfig.TV_RELEASE_URL;
        if (urlStr == null || urlStr.trim().isEmpty()) {
            listener.onError(
                "رابط التنزيل الرسمي لحزمة التلفزيون قيد الإعداد — يمكنك الاتصال مباشرة بأي تلفزيون مثبّت عليه سِدرة، أو استخدام النسخة المتكاملة Full.",
                "Official TV download URL is pending release setup — connect directly to any TV with Sidra installed, or use SIDRA Mobile Full."
            );
            return;
        }

        // 3. Verify free phone storage before downloading
        if (cacheDir(ctx).getUsableSpace() < MIN_FREE_BYTES) {
            listener.onError("مساحة الهاتف الحرة غير كافية لتنزيل حزمة التلفزيون (يلزم 64 ميجابايت)",
                "Not enough free phone storage to download TV package (64 MB required)");
            return;
        }

        // 4. Resumable HTTPS download with ETag/If-Range validation & HTTP 416 recovery
        File part = partApk(ctx);
        File etagF = etagFile(ctx);
        long existing = part.isFile() ? part.length() : 0;
        String savedEtag = readText(etagF);

        HttpURLConnection c = null;
        try {
            c = (HttpURLConnection) new URL(urlStr).openConnection();
            activeConn = c;
            c.setConnectTimeout(10000);
            c.setReadTimeout(20000);
            if (existing > 0) {
                c.setRequestProperty("Range", "bytes=" + existing + "-");
                if (!savedEtag.isEmpty()) c.setRequestProperty("If-Range", savedEtag);
            }
            int code = c.getResponseCode();
            if (code == 416) {
                // Range invalid (file shrunk or changed on server): wipe stale part cleanly
                part.delete();
                etagF.delete();
                listener.onError("تغيّرت حزمة التلفزيون على الخادم — اضغط إعادة المحاولة للتنزيل من جديد",
                    "Server file changed (HTTP 416) — tap retry to download fresh");
                return;
            }
            boolean resumed = (code == 206 && existing > 0);
            if (code == 200 && existing > 0) {
                // Server ignored Range or ETag changed -> discard stale partial file
                part.delete();
                existing = 0;
            }
            if (code != 200 && !resumed) {
                listener.onError("تعذّر تنزيل حزمة التلفزيون (رمز " + code + ")", "Download failed (HTTP " + code + ")");
                return;
            }
            String newEtag = c.getHeaderField("ETag");
            if (newEtag != null && !newEtag.isEmpty()) writeText(etagF, newEtag);

            long contentLen = c.getContentLengthLong();
            long total = resumed ? (existing + contentLen) : contentLen;
            long downloaded = resumed ? existing : 0;

            try (InputStream in = c.getInputStream();
                 FileOutputStream fos = new FileOutputStream(part, resumed)) {
                byte[] buf = new byte[16384];
                int n, lastPct = -1;
                while ((n = in.read(buf)) > 0) {
                    if (cancelled) return;
                    fos.write(buf, 0, n);
                    downloaded += n;
                    int pct = total > 0 ? (int) Math.min(98, (downloaded * 100L) / total) : 0;
                    if (pct != lastPct) {
                        lastPct = pct;
                        String mb = String.format(java.util.Locale.US, "%.1f MB", downloaded / 1048576.0);
                        listener.onProgress(pct, "جارٍ تنزيل سِدرة TV (" + mb + ")...", "Downloading Sidra TV (" + mb + ")...");
                    }
                }
            }
            if (cancelled) return;

            listener.onProgress(99, "جارٍ التحقق من SHA-256 وشهادة التوقيع الرسمية...", "Verifying SHA-256 & trusted signing certificate...");
            TvPackageVerifier.VerificationResult vr = TvPackageVerifier.verifyArchive(
                ctx, part, BuildConfig.TV_EXPECTED_SHA256, BuildConfig.TV_TRUSTED_CERT_SHA256,
                BuildConfig.TV_MIN_VERSION_CODE, installedTvVersionCode);
            if (!vr.ok) {
                part.delete();
                etagF.delete();
                listener.onError(vr.errorAr, vr.errorEn);
                return;
            }
            if (target.exists()) target.delete();
            if (!part.renameTo(target)) {
                listener.onError("تعذّر حفظ الحزمة محليًا", "Could not save verified package");
                return;
            }
            etagF.delete();
            listener.onProgress(100, "تم التحقق الأمني من الحزمة بنجاح", "Package security verification passed");
            listener.onReady(filePackage(target, vr.versionCode));
        } catch (Exception e) {
            if (!cancelled) {
                listener.onError("انقطع التنزيل — يمكنك إعادة المحاولة للاستئناف", "Download interrupted — tap retry to resume");
            }
        } finally {
            activeConn = null;
            if (c != null) try { c.disconnect(); } catch (Exception ignored) {}
        }
    }

    private static String readText(File f) {
        if (!f.isFile()) return "";
        try (FileInputStream fis = new FileInputStream(f)) {
            byte[] b = new byte[(int) Math.min(f.length(), 256)];
            int n = fis.read(b);
            return n > 0 ? new String(b, 0, n, StandardCharsets.UTF_8).trim() : "";
        } catch (Exception e) { return ""; }
    }

    private static void writeText(File f, String s) {
        try (FileOutputStream fos = new FileOutputStream(f)) {
            fos.write(s.getBytes(StandardCharsets.UTF_8));
        } catch (Exception ignored) {}
    }

    private static ReadyPackage filePackage(File f, long vc) {
        return new ReadyPackage() {
            @Override public InputStream openStream() throws IOException { return new FileInputStream(f); }
            @Override public long length() { return f.length(); }
            @Override public long versionCode() { return vc; }
        };
    }
}
