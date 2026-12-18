package com.sidra.mobile.core.installer;

import android.content.Context;
import java.io.IOException;
import java.io.InputStream;

/**
 * Edition-agnostic contract for obtaining a verified SIDRA TV APK package.
 * - BUY edition: BundledTvPackageProvider (streams assets/tv.bin offline).
 * - FREE edition: DownloadTvPackageProvider (downloads on-demand, caches, resumes, verifies SHA-256).
 */
public interface TvPackageProvider {
    interface ReadyPackage {
        InputStream openStream() throws IOException;
        long length();
    }

    interface PrepareListener {
        void onProgress(int percent, String statusAr, String statusEn);
        void onReady(ReadyPackage pkg);
        void onError(String msgAr, String msgEn);
    }

    boolean isOfflineReady();
    String editionBadge();
    long cachedBytes(Context ctx);
    void clearCache(Context ctx);
    void prepare(Context ctx, PrepareListener listener);
    void cancel();
}
