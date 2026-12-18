package com.sidra.mobile.core.installer;

import android.content.Context;
import java.io.IOException;
import java.io.InputStream;

/**
 * Edition-agnostic contract for obtaining a verified SIDRA TV APK package.
 * - Full Edition: BundledTvPackageProvider (streams verified assets/tv.bin offline).
 * - Lite Edition: DownloadTvPackageProvider (downloads on-demand, resumes with ETag/Range, verifies SHA-256 + cert).
 */
public interface TvPackageProvider {
    interface ReadyPackage {
        InputStream openStream() throws IOException;
        long length();
        long versionCode();
    }

    interface PrepareListener {
        void onProgress(int percent, String statusAr, String statusEn);
        void onReady(ReadyPackage pkg);
        void onError(String msgAr, String msgEn);
    }

    boolean isOfflineReady();
    String editionBadge();
    String editionTitle(boolean ar);
    long cachedBytes(Context ctx);
    void clearCache(Context ctx);
    void prepare(Context ctx, long installedTvVersionCode, PrepareListener listener);
    void cancel();
}
