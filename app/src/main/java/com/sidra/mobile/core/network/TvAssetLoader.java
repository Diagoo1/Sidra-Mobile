package com.sidra.mobile.core.network;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;
import android.util.LruCache;
import com.sidra.mobile.core.storage.SidraPrefs;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.Proxy;
import java.net.URL;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Authenticated, memory-bounded, async TV asset loader (app icons & live TV backdrop).
 * Zero network I/O on Main Thread, zero bitmap decoding inside onDraw().
 */
public final class TvAssetLoader {
    public interface BitmapCallback {
        void onBitmap(Bitmap bmp);
    }

    private final SidraPrefs prefs;
    private final ExecutorService exec = Executors.newFixedThreadPool(3);
    private final Handler main = new Handler(Looper.getMainLooper());
    private final LruCache<String, Bitmap> cache = new LruCache<String, Bitmap>(4 * 1024 * 1024) {
        @Override protected int sizeOf(String key, Bitmap value) { return value.getByteCount(); }
    };

    public TvAssetLoader(SidraPrefs prefs) {
        this.prefs = prefs;
    }

    public Bitmap getCached(String key) {
        return cache.get(key);
    }

    public void loadAppIcon(String ip, String pkg, BitmapCallback cb) {
        if (!TvApiClient.validIp(ip) || pkg == null || pkg.isEmpty()) return;
        String key = "icon:" + ip + ":" + pkg;
        Bitmap hit = cache.get(key);
        if (hit != null && !hit.isRecycled()) {
            if (cb != null) cb.onBitmap(hit);
            return;
        }
        String token = prefs.getAuthToken(ip);
        String url = "http://" + ip + ":8765/api/appicon?pkg=" + Uri.encode(pkg) + "&t=" + Uri.encode(token);
        fetchAsync(key, url, 65536, cb);
    }

    public void loadBackdrop(String ip, boolean forceRefresh, BitmapCallback cb) {
        if (!TvApiClient.validIp(ip)) return;
        String key = "backdrop:" + ip;
        if (!forceRefresh) {
            Bitmap hit = cache.get(key);
            if (hit != null && !hit.isRecycled()) {
                if (cb != null) cb.onBitmap(hit);
                return;
            }
        }
        String token = prefs.getAuthToken(ip);
        String url = "http://" + ip + ":8765/api/backdrop?t=" + Uri.encode(token);
        fetchAsync(key, url, 262144, cb);
    }

    private void fetchAsync(String key, String urlStr, int maxBytes, BitmapCallback cb) {
        exec.execute(() -> {
            Bitmap bmp = null;
            HttpURLConnection c = null;
            try {
                c = (HttpURLConnection) new URL(urlStr).openConnection(Proxy.NO_PROXY);
                c.setConnectTimeout(3000);
                c.setReadTimeout(3500);
                c.setUseCaches(false);
                String ct = c.getContentType();
                if (c.getResponseCode() == 200 && ct != null && ct.startsWith("image/")) {
                    try (InputStream in = c.getInputStream()) {
                        byte[] buf = new byte[maxBytes];
                        int n = 0, r;
                        while (n < buf.length && (r = in.read(buf, n, buf.length - n)) > 0) n += r;
                        if (n > 0) bmp = BitmapFactory.decodeByteArray(buf, 0, n);
                    }
                }
            } catch (Exception ignored) {
            } finally {
                if (c != null) c.disconnect();
            }
            if (bmp != null) {
                cache.put(key, bmp);
                Bitmap finalBmp = bmp;
                if (cb != null) main.post(() -> cb.onBitmap(finalBmp));
            }
        });
    }

    public void shutdown() {
        exec.shutdownNow();
    }
}
