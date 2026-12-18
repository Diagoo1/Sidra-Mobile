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

/**
 * FREE Edition Provider (DownloadTvPackageProvider):
 * - Zero bundled tv.bin (keeps FREE APK < 1 MiB).
 * - Never auto-downloads on launch; only fetches when user explicitly requests TV installation.
 * - Reuses verified local cached APK if present & matching SHA-256.
 * - Supports HTTP Range resume, live progress, cancellation, and full SHA-256 + package + signature verification.
 */
public final class EditionPackageProvider implements TvPackageProvider {
    private volatile boolean cancelled = false;
    private volatile HttpURLConnection activeConn;

    private static File cacheDir(Context ctx) {
        File dir = new File(ctx.getFilesDir(), "tv_cache");
        if (!dir.exists()) dir.mkdirs();
        return dir;
    }

    private static File cachedApk(Context ctx) {
        return new File(cacheDir(ctx), "sidra_tv.apk");
    }

    @Override public boolean isOfflineReady() { return false; }
    @Override public String editionBadge() { return "FREE"; }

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
    public void prepare(Context ctx, PrepareListener listener) {
        cancelled = false;
        File target = cachedApk(ctx);

        // 1. Reuse locally cached APK if already valid & verified
        if (target.isFile() && target.length() > 1024) {
            listener.onProgress(50, "جارٍ التحقق من النسخة المحفوظة محليًا...", "Verifying locally cached TV package...");
            TvPackageVerifier.VerificationResult vr = TvPackageVerifier.verifyArchive(
                ctx, target, BuildConfig.TV_EXPECTED_SHA256, BuildConfig.TV_MIN_VERSION_CODE);
            if (vr.ok) {
                listener.onProgress(100, "النسخة المحفوظة جاهزة للتثبيت", "Cached TV package verified & ready");
                listener.onReady(filePackage(target));
                return;
            }
            target.delete();
        }

        // 2. Check official release URL (never invent fake URLs)
        String urlStr = BuildConfig.TV_RELEASE_URL;
        if (urlStr == null || urlStr.trim().isEmpty()) {
            listener.onError(
                "رابط التنزيل الرسمي لحزمة التلفزيون قيد الإعداد — يمكنك الاتصال بأي تلفزيون مثبّت عليه سِدرة، أو استخدام نسخة BUY المدمجة.",
                "Official TV download URL is pending release setup — you can connect to any TV with Sidra installed, or use BUY edition."
            );
            return;
        }

        // 3. Resumable HTTPS download with live progress & SHA-256 verification
        File part = new File(cacheDir(ctx), "sidra_tv.apk.part");
        long existing = part.isFile() ? part.length() : 0;
        HttpURLConnection c = null;
        try {
            c = (HttpURLConnection) new URL(urlStr).openConnection();
            activeConn = c;
            c.setConnectTimeout(10000);
            c.setReadTimeout(20000);
            if (existing > 0) c.setRequestProperty("Range", "bytes=" + existing + "-");
            int code = c.getResponseCode();
            boolean resumed = (code == 206 && existing > 0);
            if (code != 200 && !resumed) {
                listener.onError("تعذّر تنزيل حزمة التلفزيون (رمز " + code + ")", "Download failed (HTTP " + code + ")");
                return;
            }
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
                    int pct = total > 0 ? (int) Math.min(99, (downloaded * 100L) / total) : 0;
                    if (pct != lastPct) {
                        lastPct = pct;
                        String mb = String.format(java.util.Locale.US, "%.1f MB", downloaded / 1048576.0);
                        listener.onProgress(pct, "جارٍ تنزيل سِدرة TV (" + mb + ")...", "Downloading Sidra TV (" + mb + ")...");
                    }
                }
            }
            if (cancelled) return;

            listener.onProgress(99, "جارٍ التحقق من SHA-256 وتوقيع الحزمة...", "Verifying SHA-256 & package signature...");
            TvPackageVerifier.VerificationResult vr = TvPackageVerifier.verifyArchive(
                ctx, part, BuildConfig.TV_EXPECTED_SHA256, BuildConfig.TV_MIN_VERSION_CODE);
            if (!vr.ok) {
                part.delete();
                listener.onError(vr.errorAr, vr.errorEn);
                return;
            }
            if (!part.renameTo(target)) {
                listener.onError("تعذّر حفظ الحزمة محليًا", "Could not save verified package");
                return;
            }
            listener.onProgress(100, "تم التحقق من الحزمة بنجاح", "Package verified & ready");
            listener.onReady(filePackage(target));
        } catch (Exception e) {
            if (!cancelled) {
                listener.onError("انقطع التنزيل — يمكنك إعادة المحاولة للاستئناف", "Download interrupted — tap retry to resume");
            }
        } finally {
            activeConn = null;
            if (c != null) try { c.disconnect(); } catch (Exception ignored) {}
        }
    }

    private static ReadyPackage filePackage(File f) {
        return new ReadyPackage() {
            @Override public InputStream openStream() throws IOException { return new FileInputStream(f); }
            @Override public long length() { return f.length(); }
        };
    }
}
