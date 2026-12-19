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
 * Authenticated, memory-bounded, async TV asset loader:
 * - TV app icons (/api/appicon)
 * - Live TV backdrop (/api/backdrop)
 * - Real Mushaf previews (/api/mushaf_preview)
 * - Imported family photo thumbnails (/api/photo_thumb)
 * - Reciter portraits (verified HTTPS raw URLs from TV photos.json)
 * Isolated per TV IP with session invalidation; zero network on UI thread.
 */
public final class TvAssetLoader {
    public interface BitmapCallback {
        void onBitmap(Bitmap bmp);
    }

    private final SidraPrefs prefs;
    private final ExecutorService exec = Executors.newFixedThreadPool(3);
    private final Handler main = new Handler(Looper.getMainLooper());
    private volatile boolean closed = false;
    private final LruCache<String, Bitmap> cache = new LruCache<String, Bitmap>(6 * 1024 * 1024) {
        @Override protected int sizeOf(String key, Bitmap value) { return value.getByteCount(); }
    };

    public TvAssetLoader(SidraPrefs prefs) {
        this.prefs = prefs;
    }

    public void clearCache() {
        cache.evictAll();
    }

    public void loadAppIcon(String ip, String pkg, BitmapCallback cb) {
        if (!TvApiClient.validIp(ip) || pkg == null || pkg.isEmpty()) return;
        String key = "icon:" + ip + ":" + pkg;
        if (deliverCached(key, cb)) return;
        String token = prefs.getAuthToken(ip);
        fetchAsync(key, "http://" + ip + ":8765/api/appicon?pkg=" + Uri.encode(pkg) + "&t=" + Uri.encode(token), true, 65536, cb);
    }

    public void loadBackdrop(String ip, boolean forceRefresh, BitmapCallback cb) {
        if (!TvApiClient.validIp(ip)) return;
        String key = "backdrop:" + ip;
        if (!forceRefresh && deliverCached(key, cb)) return;
        String token = prefs.getAuthToken(ip);
        fetchAsync(key, "http://" + ip + ":8765/api/backdrop?t=" + Uri.encode(token), true, 262144, cb);
    }

    public void loadMushafPreview(String ip, String style, BitmapCallback cb) {
        if (!TvApiClient.validIp(ip)) return;
        String st = "print".equals(style) ? "print" : "plain";
        String key = "mushaf_prev:" + ip + ":" + st;
        if (deliverCached(key, cb)) return;
        String token = prefs.getAuthToken(ip);
        fetchAsync(key, "http://" + ip + ":8765/api/mushaf_preview?style=" + st + "&t=" + Uri.encode(token), true, 524288, cb);
    }

    public void loadPhotoThumb(String ip, String name, BitmapCallback cb) {
        if (!TvApiClient.validIp(ip) || name == null || name.isEmpty()) return;
        String key = "photo:" + ip + ":" + name;
        if (deliverCached(key, cb)) return;
        String token = prefs.getAuthToken(ip);
        fetchAsync(key, "http://" + ip + ":8765/api/photo_thumb?name=" + Uri.encode(name) + "&t=" + Uri.encode(token), true, 131072, cb);
    }

    public void loadSceneThumb(String ip, String id, BitmapCallback cb) {
        if (!TvApiClient.validIp(ip) || id == null || id.isEmpty()) return;
        String key = "scene:" + ip + ":" + id;
        if (deliverCached(key, cb)) return;
        String token = prefs.getAuthToken(ip);
        fetchAsync(key, "http://" + ip + ":8765/api/scene_thumb?id=" + Uri.encode(id) + "&t=" + Uri.encode(token), true, 163840, cb);
    }

    public void loadReciterPortrait(String urlStr, BitmapCallback cb) {
        if (urlStr == null || !urlStr.startsWith("https://")) return;
        String key = "reciter:" + urlStr;
        if (deliverCached(key, cb)) return;
        fetchAsync(key, urlStr, false, 262144, cb);
    }

    private boolean deliverCached(String key, BitmapCallback cb) {
        Bitmap hit = cache.get(key);
        if (hit != null && !hit.isRecycled()) {
            if (cb != null) cb.onBitmap(hit);
            return true;
        }
        return false;
    }

    private void fetchAsync(String key, String urlStr, boolean noProxy, int maxBytes, BitmapCallback cb) {
        if (closed || exec.isShutdown()) return;
        try {
            exec.execute(() -> {
                if (closed) return;
                Bitmap bmp = null;
                HttpURLConnection c = null;
                try {
                    URL url = new URL(urlStr);
                    c = (HttpURLConnection) (noProxy ? url.openConnection(Proxy.NO_PROXY) : url.openConnection());
                    c.setConnectTimeout(3500);
                    c.setReadTimeout(4500);
                    c.setUseCaches(false);
                    String ct = c.getContentType();
                    if (c.getResponseCode() == 200 && (ct == null || ct.startsWith("image/") || ct.contains("octet-stream"))) {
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
                if (bmp != null && !closed) {
                    cache.put(key, bmp);
                    Bitmap finalBmp = bmp;
                    if (cb != null) main.post(() -> { if (!closed) cb.onBitmap(finalBmp); });
                }
            });
        } catch (java.util.concurrent.RejectedExecutionException ignored) {}
    }

    public void shutdown() {
        closed = true;
        main.removeCallbacksAndMessages(null);
        exec.shutdownNow();
    }
}
