package com.sidra.mobile.core.network;

import android.net.Uri;
import android.os.Handler;
import android.os.Looper;
import com.sidra.mobile.core.storage.SidraPrefs;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.Proxy;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import org.json.JSONObject;

public final class TvApiClient {
    public interface Callback {
        void onResult(JSONObject json);
    }

    private final SidraPrefs prefs;
    private final ExecutorService executor = Executors.newFixedThreadPool(2);
    private final Handler main = new Handler(Looper.getMainLooper());
    private volatile boolean closed = false;

    public TvApiClient(SidraPrefs prefs) {
        this.prefs = prefs;
    }

    public static boolean validIp(String ip) {
        if (ip == null || !ip.matches("(10|192\\.168|172\\.(1[6-9]|2[0-9]|3[01]))(\\.(0|[1-9][0-9]{0,2})){2,3}")) {
            return false;
        }
        String[] parts = ip.split("\\.");
        if (parts.length != 4) return false;
        for (String p : parts) {
            if (Integer.parseInt(p) > 255) return false;
        }
        return true;
    }

    public void shutdown() {
        closed = true;
        main.removeCallbacksAndMessages(null);
        executor.shutdownNow();
    }

    public void pair(String ip, String pin, Callback cb) {
        callAsync(ip, "pair", pin, null, cb);
    }

    public void probe(String ip, Callback cb) {
        callAsync(ip, "key", "none", null, cb);
    }

    public void controlGet(String ip, String domain, Callback cb) {
        callAsync(ip, "control:" + domain, "", null, cb);
    }

    public void controlPost(String ip, String domain, JSONObject body, Callback cb) {
        callAsync(ip, "control:" + domain, body == null ? "" : body.toString(), null, cb);
    }

    public void designGet(String ip, Callback cb) {
        callAsync(ip, "design", "", null, cb);
    }

    public void homeLive(String ip, Callback cb) {
        callAsync(ip, "home_live", "", null, cb);
    }

    public void designPost(String ip, JSONObject body, Callback cb) {
        callAsync(ip, "design", body == null ? "" : body.toString(), null, cb);
    }

    public void layoutGet(String ip, Callback cb) {
        callAsync(ip, "layout", "", null, cb);
    }

    public void layoutPost(String ip, JSONObject body, Callback cb) {
        callAsync(ip, "layout", body == null ? "" : body.toString(), null, cb);
    }

    public void sendKey(String ip, String key, Callback cb) {
        callAsync(ip, "key", key, null, cb);
    }

    public void sendVol(String ip, String dir, Callback cb) {
        callAsync(ip, "vol", dir, null, cb);
    }

    public void readSound(String ip, Callback cb) {
        callAsync(ip, "sound", "", null, cb);
    }

    public void getApps(String ip, Callback cb) {
        callAsync(ip, "apps", "", null, cb);
    }

    public void launchApp(String ip, String pkg, Callback cb) {
        callAsync(ip, "launch", pkg, null, cb);
    }

    public void getStations(String ip, Callback cb) {
        callAsync(ip, "stations", "", null, cb);
    }

    public void playRadio(String ip, int idx, Callback cb) {
        callAsync(ip, "radio", String.valueOf(idx), null, cb);
    }

    public void stopAudio(String ip, Callback cb) {
        callAsync(ip, "stop", "", null, cb);
    }

    public void sendMessage(String ip, String name, int duration, String message, Callback cb) {
        try {
            JSONObject mj = new JSONObject().put("n", name).put("d", duration).put("m", message);
            callAsync(ip, "message", mj.toString(), null, cb);
        } catch (Exception e) {
            postOffline(cb);
        }
    }

    public void sendText(String ip, String text, Callback cb) {
        callAsync(ip, "send", text, null, cb);
    }

    public void uploadPhoto(String ip, byte[] bytes, Callback cb) {
        callAsync(ip, "photo", "", bytes, cb);
    }

    public void restoreBackup(String ip, byte[] bytes, Callback cb) {
        callAsync(ip, "restore", "", bytes, cb);
    }

    public void downloadBackup(String ip, android.content.ContentResolver files, android.net.Uri to, Callback cb) {
        if (closed || executor.isShutdown()) return;
        executor.execute(() -> {
            JSONObject res = new JSONObject();
            HttpURLConnection c = null;
            try {
                if (!validIp(ip)) throw new IOException("Invalid LAN IP");
                c = (HttpURLConnection) new URL("http://" + ip + ":8765/api/backup?t=" + Uri.encode(prefs.getAuthToken(ip))).openConnection(Proxy.NO_PROXY);
                c.setInstanceFollowRedirects(false);
                c.setConnectTimeout(3500);
                c.setReadTimeout(20000);
                // a refusal comes back as JSON, not as the archive
                if (!"application/zip".equals(c.getContentType())) throw new IOException("Refused");
                try (InputStream in = c.getInputStream(); OutputStream out = files.openOutputStream(to)) {
                    byte[] b = new byte[16384];
                    int n;
                    while ((n = in.read(b)) > 0) out.write(b, 0, n);
                }
                res.put("ok", true);
            } catch (Exception e) {
                // ok stays false; the empty file the picker made is not left behind
                try { android.provider.DocumentsContract.deleteDocument(files, to); } catch (Exception ignored) {}
            } finally {
                if (c != null) c.disconnect();
            }
            if (!closed) main.post(() -> { if (!closed) cb.onResult(res); });
        });
    }

    private void postOffline(Callback cb) {
        if (cb == null) return;
        JSONObject off = new JSONObject();
        try { off.put("offline", true); } catch (Exception ignored) {}
        main.post(() -> cb.onResult(off));
    }

    private void callAsync(String ip, String op, String arg, byte[] rawBody, Callback cb) {
        if (closed || executor.isShutdown()) return;
        try {
            executor.execute(() -> {
                if (closed) return;
                JSONObject res;
                try {
                    res = callSync(ip, op, arg == null ? "" : arg, rawBody);
                } catch (Exception e) {
                    res = new JSONObject();
                    try { res.put("offline", true); } catch (Exception ignored) {}
                }
                JSONObject finalRes = res;
                if (cb != null && !closed) {
                    main.post(() -> { if (!closed) cb.onResult(finalRes); });
                }
            });
        } catch (java.util.concurrent.RejectedExecutionException ignored) {}
    }

    private JSONObject callSync(String ip, String op, String arg, byte[] rawBody) throws Exception {
        if (!validIp(ip)) throw new IOException("Invalid LAN IP");
        String path;
        boolean design = op.equals("design");
        boolean layout = design || op.equals("layout");
        boolean ctrl = op.startsWith("control:");
        boolean list = ctrl || op.equals("apps") || op.equals("stations") || op.equals("home_live");
        boolean postText = op.equals("send") || op.equals("message") || op.equals("photo") || op.equals("restore");
        boolean save = ((layout || ctrl) && !arg.isEmpty()) || postText;
        byte[] postBody = rawBody;

        if (save && rawBody == null && arg.getBytes(StandardCharsets.UTF_8).length > 32768) {
            throw new IOException("Payload too large");
        }

        if (op.equals("pair") && arg.matches("[0-9]{4}")) {
            path = "pair?code=" + arg;
        } else {
            String token = prefs.getAuthToken(ip);
            if (op.equals("sound") && arg.isEmpty()) path = "sound?read=1";
            else if (design) path = "design?mobile=1";
            else if (layout) path = "layout?mobile=1";
            else if (ctrl) path = "control?domain=" + Uri.encode(op.substring(8));
            else if (op.equals("apps")) path = "apps?mobile=1";
            else if (op.equals("home_live")) path = "home_live?mobile=1";
            else if (op.equals("stations")) path = "stations?mobile=1";
            else if (op.equals("launch") && !arg.isEmpty()) path = "launch?pkg=" + Uri.encode(arg);
            else if (op.equals("radio") && arg.matches("[0-9]+")) path = "radio?i=" + arg;
            else if (op.equals("stop")) path = "stop?mobile=1";
            else if (op.equals("send") && !arg.isEmpty()) {
                path = "send?mobile=1";
                postBody = arg.getBytes(StandardCharsets.UTF_8);
            } else if (op.equals("photo") && rawBody != null) {
                path = "photo?mobile=1";
            } else if (op.equals("restore") && rawBody != null) {
                path = "restore?mobile=1";
            } else if (op.equals("message") && !arg.isEmpty()) {
                JSONObject mj = new JSONObject(arg);
                path = "message?d=" + mj.optInt("d", 0) + "&n=" + Uri.encode(mj.optString("n", ""));
                postBody = mj.optString("m", "").getBytes(StandardCharsets.UTF_8);
            } else if (op.equals("key") && arg.equals("none")) {
                path = "admin?probe=1";
            } else if (op.equals("key") && arg.matches("left|right|up|down|ok|back|home|menu")) {
                path = "key?k=" + arg;
            } else if (op.equals("vol") && arg.matches("up|down|mute")) {
                path = "vol?d=" + arg;
            } else {
                throw new IOException("Unsupported op");
            }
            path += "&t=" + Uri.encode(token);
        }

        HttpURLConnection c = (HttpURLConnection) new URL("http://" + ip + ":8765/api/" + path).openConnection(Proxy.NO_PROXY);
        c.setInstanceFollowRedirects(false);
        c.setConnectTimeout(3500);
        // the all-features pages may fetch a library or measure the downloads before answering
        c.setReadTimeout(op.startsWith("control:extra:") ? 30000 : 3500);
        c.setUseCaches(false);
        try {
            if (save) {
                byte[] body = postBody != null ? postBody : arg.getBytes(StandardCharsets.UTF_8);
                c.setRequestMethod("POST");
                c.setDoOutput(true);
                c.setFixedLengthStreamingMode(body.length);
                c.setRequestProperty("Content-Type", postBody != null ? "text/plain; charset=utf-8" : "application/json");
                try (OutputStream out = c.getOutputStream()) { out.write(body); }
            }
            try (InputStream in = c.getInputStream()) {
                byte[] bytes = new byte[(layout || list) ? 262144 : 4096];
                int n = 0, r;
                while (n < bytes.length && (r = in.read(bytes, n, bytes.length - n)) > 0) n += r;
                JSONObject j = new JSONObject(new String(bytes, 0, n, StandardCharsets.UTF_8));
                if (design || list || postText) return j;
                if (layout) {
                    return new JSONObject()
                        .put("ok", j.optBoolean("ok"))
                        .put("auth", j.optBoolean("auth"))
                        .put("locked", j.optBoolean("locked"))
                        .put("items", j.optJSONArray("items"));
                }
                boolean ok = j.optBoolean("ok") || (op.equals("key") && arg.equals("none") && j.optBoolean("admin"));
                if (ok && op.equals("pair")) {
                    String token = j.getString("token");
                    if (token.isEmpty()) throw new IOException("Empty token");
                    prefs.setAuthToken(ip, token);
                }
                return new JSONObject()
                    .put("ok", ok)
                    .put("auth", j.optBoolean("auth"))
                    .put("wait", j.optBoolean("wait"))
                    .put("unavailable", j.optBoolean("unavailable"))
                    .put("fixed", j.optBoolean("fixed"))
                    .put("level", j.optInt("level", -1))
                    .put("muted", j.optBoolean("muted"));
            }
        } finally {
            c.disconnect();
        }
    }
}
