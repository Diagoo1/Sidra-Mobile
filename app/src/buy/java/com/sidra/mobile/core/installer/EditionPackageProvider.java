package com.sidra.mobile.core.installer;

import android.content.Context;
import android.content.res.AssetFileDescriptor;
import com.sidra.mobile.BuildConfig;
import java.io.IOException;
import java.io.InputStream;

/**
 * BUY Edition Provider (BundledTvPackageProvider):
 * Streams the verified, offline-ready SIDRA TV APK directly from assets/tv.bin with zero internet needed.
 */
public final class EditionPackageProvider implements TvPackageProvider {
    private volatile boolean cancelled = false;

    @Override public boolean isOfflineReady() { return true; }
    @Override public String editionBadge() { return "BUY"; }
    @Override public long cachedBytes(Context ctx) {
        try (AssetFileDescriptor fd = ctx.getAssets().openFd("tv.bin")) {
            return fd.getLength();
        } catch (Exception e) {
            return 0;
        }
    }
    @Override public void clearCache(Context ctx) { /* Bundled asset is read-only */ }
    @Override public void cancel() { cancelled = true; }

    @Override
    public void prepare(Context ctx, PrepareListener listener) {
        cancelled = false;
        listener.onProgress(10, "جارٍ التحقق من حزمة سِدرة المدمجة (SHA-256)...", "Verifying bundled Sidra TV package (SHA-256)...");
        try (AssetFileDescriptor fd = ctx.getAssets().openFd("tv.bin");
             InputStream verifyStream = fd.createInputStream()) {
            long len = fd.getLength();
            if (!TvPackageVerifier.verifyStreamSha256(verifyStream, BuildConfig.TV_EXPECTED_SHA256)) {
                listener.onError("فشل التحقق من سلامة الحزمة المدمجة", "Bundled package SHA-256 verification failed");
                return;
            }
            if (cancelled) return;
            listener.onProgress(100, "الحزمة المدمجة جاهزة للتثبيت دون إنترنت", "Bundled offline package verified & ready");
            listener.onReady(new ReadyPackage() {
                @Override public InputStream openStream() throws IOException {
                    return ctx.getAssets().openFd("tv.bin").createInputStream();
                }
                @Override public long length() { return len; }
            });
        } catch (Exception e) {
            listener.onError("تعذّر قراءة حزمة التلفزيون المدمجة", "Could not read bundled TV package");
        }
    }
}
