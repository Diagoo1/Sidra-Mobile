package com.sidra.mobile.core.installer;

import android.content.Context;
import android.content.res.AssetFileDescriptor;
import com.sidra.mobile.BuildConfig;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;

/**
 * Full Edition Provider (BundledTvPackageProvider):
 * - 100% offline-ready using bundled assets/tv.bin.
 * - Verifies file SHA-256, com.sidra.tv identity, downgrade guard, AND pinned signing certificate SHA-256.
 */
public final class EditionPackageProvider implements TvPackageProvider {
    private volatile boolean cancelled = false;

    private static File stagedApk(Context ctx) {
        File dir = new File(ctx.getCacheDir(), "tv_bundled");
        if (!dir.exists()) dir.mkdirs();
        return new File(dir, "sidra_tv_verified.apk");
    }

    @Override public boolean isOfflineReady() { return true; }
    @Override public String editionBadge() { return "FULL"; }
    @Override public String editionTitle(boolean ar) { return ar ? "النسخة المتكاملة" : "Full Edition"; }

    @Override
    public long cachedBytes(Context ctx) {
        try (AssetFileDescriptor fd = ctx.getAssets().openFd("tv.bin")) {
            return fd.getLength();
        } catch (Exception e) {
            return 0;
        }
    }

    @Override
    public void clearCache(Context ctx) {
        File f = stagedApk(ctx);
        if (f.exists()) f.delete();
    }

    @Override public void cancel() { cancelled = true; }

    @Override
    public void prepare(Context ctx, long installedTvVersionCode, PrepareListener listener) {
        cancelled = false;
        listener.onProgress(15, "جارٍ تجهيز حزمة سِدرة المدمجة للتحقق الأمني...", "Staging bundled Sidra TV package for verification...");
        File staged = stagedApk(ctx);
        try {
            long expectedLen;
            try (AssetFileDescriptor fd = ctx.getAssets().openFd("tv.bin")) {
                expectedLen = fd.getLength();
            }
            if (!staged.isFile() || staged.length() != expectedLen) {
                if (ctx.getCacheDir().getUsableSpace() < expectedLen + (16L << 20)) {
                    listener.onError("مساحة الهاتف غير كافية لتجهيز الحزمة", "Not enough free phone storage to stage package");
                    return;
                }
                try (AssetFileDescriptor fd = ctx.getAssets().openFd("tv.bin");
                     InputStream is = fd.createInputStream();
                     FileOutputStream fos = new FileOutputStream(staged)) {
                    byte[] buf = new byte[32768];
                    int n;
                    while ((n = is.read(buf)) > 0) {
                        if (cancelled) return;
                        fos.write(buf, 0, n);
                    }
                }
            }
            if (cancelled) return;

            listener.onProgress(70, "جارٍ التحقق من SHA-256 وشهادة التوقيع...", "Verifying SHA-256 & trusted certificate...");
            TvPackageVerifier.VerificationResult vr = TvPackageVerifier.verifyArchive(
                ctx, staged,
                BuildConfig.TV_EXPECTED_SHA256,
                BuildConfig.TV_TRUSTED_CERT_SHA256,
                BuildConfig.TV_MIN_VERSION_CODE,
                installedTvVersionCode
            );
            if (!vr.ok) {
                staged.delete();
                listener.onError(vr.errorAr, vr.errorEn);
                return;
            }
            listener.onProgress(100, "الحزمة المتكاملة موثّقة وجاهزة للتثبيت دون إنترنت", "Offline Full package verified & ready");
            long len = staged.length();
            listener.onReady(new ReadyPackage() {
                @Override public InputStream openStream() throws IOException { return new FileInputStream(staged); }
                @Override public long length() { return len; }
                @Override public long versionCode() { return vr.versionCode; }
            });
        } catch (Exception e) {
            listener.onError("تعذّر قراءة أو التحقق من حزمة التلفزيون المدمجة", "Could not read or verify bundled TV package");
        }
    }
}
