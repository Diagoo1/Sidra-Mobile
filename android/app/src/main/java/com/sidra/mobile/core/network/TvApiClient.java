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
    private final ExecutorService executor = Executors.newFixedThreadPool(4);
    // keys and volume never wait behind a page that is still loading
    private final ExecutorService keys = Executors.newSingleThreadExecutor();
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
        keys.shutdownNow();
    }

    /** told after every exchange with a paired television: whether it answered, and whether it still knows this phone */
    public interface Link { void state(String ip, boolean reachable, boolean pairingLost); }
    private volatile Link link;
    public void setLink(Link l) { link = l; }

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

    public interface Sent { void at(int percent); }

    /** Sends one APK and waits for the answer given on the television. Blocks: not for the main thread. */
    public JSONObject sendApp(String ip, java.io.File apk, java.util.function.BooleanSupplier stopped, Sent sent) throws Exception {
        long size = apk.length();
        JSONObject r = app(ip, "size=" + size, null, stopped, sent);
        // a Sidra from before this knows no such request
        if (!r.optBoolean("ok")) return r.has("why") || r.has("reason") || r.has("auth") ? r : r.put("why", "old");
        r = app(ip, "mobile=1", apk, stopped, sent);
        for (int i = 0; r.optBoolean("ok") && i < 120; i++) {
            r = app(ip, "mobile=1", null, stopped, sent);
            if (!r.optBoolean("wait")) return r;
            Thread.sleep(1500);
            if (stopped.getAsBoolean()) throw new IOException("stopped");   // not done: the file is kept for another try
        }
        return r.optBoolean("ok") ? new JSONObject().put("ok", false).put("why", "waiting") : r;
    }

    private JSONObject app(String ip, String query, java.io.File apk, java.util.function.BooleanSupplier stopped, Sent sent) throws Exception {
        if (!validIp(ip)) throw new IOException("Invalid LAN IP");
        HttpURLConnection c = (HttpURLConnection) new URL("http://" + ip + ":8765/api/app?" + query + "&t=" + Uri.encode(prefs.getAuthToken(ip))).openConnection(Proxy.NO_PROXY);
        c.setInstanceFollowRedirects(false);
        c.setConnectTimeout(3500);
        c.setReadTimeout(apk == null ? 15000 : 60000);   // the television writes the last of it down before answering
        try {
            if (apk != null) {
                c.setRequestMethod("POST");
                c.setDoOutput(true);
                c.setFixedLengthStreamingMode(apk.length());
                try (InputStream in = new java.io.FileInputStream(apk); OutputStream out = c.getOutputStream()) {
                    byte[] b = new byte[65536];
                    long done = 0;
                    for (int n, at = -1; (n = in.read(b)) > 0; ) {
                        if (stopped.getAsBoolean()) throw new IOException("stopped");
                        out.write(b, 0, n);
                        done += n;
                        int now = (int) (done * 100 / apk.length());
                        if (now != at) sent.at(at = now);
                    }
                }
            }
            try (InputStream in = c.getInputStream(); java.util.Scanner all = new java.util.Scanner(in, "UTF-8").useDelimiter("\\A")) {
                return new JSONObject(all.hasNext() ? all.next() : "{}");
            }
        } finally {
            c.disconnect();
        }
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
            (op.equals("key") || op.equals("vol") ? keys : executor).execute(() -> {
                if (closed) return;
                JSONObject res;
                try {
                    res = callSync(ip, op, arg == null ? "" : arg, rawBody);
                } catch (Exception e) {
                    res = new JSONObject();
                    try { res.put("offline", true); } catch (Exception ignored) {}
                }
                JSONObject finalRes = res;
                if (!closed) main.post(() -> {
                    if (closed) return;
                    if (cb != null) cb.onResult(finalRes);
                    Link l = link;
                    // a slow answer is not a missing television, and pairing has its own screen
                    if (l != null && !op.equals("pair") && !finalRes.optBoolean("slow"))
                        l.state(ip, !finalRes.optBoolean("offline"), finalRes.optBoolean("auth") && !(op.equals("key") && "none".equals(arg)));
                });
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

        if (save && rawBody == null && arg.getBytes(StandardCharsets.UTF_8).length > 262144) {
            return new JSONObject().put("ok", false).put("why", "big");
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
        // saving, cleaning and measuring take the television longer than a key press does
        c.setReadTimeout(op.startsWith("control:extra:") ? 30000 : save || list ? 15000 : 8000);
        c.setUseCaches(false);
        boolean reached = false;
        try {
            byte[] body = !save ? null : postBody != null ? postBody : arg.getBytes(StandardCharsets.UTF_8);
            // the request is described first: nothing about it can change once connected
            if (save) {
                c.setRequestMethod("POST");
                c.setDoOutput(true);
                c.setFixedLengthStreamingMode(body.length);
                c.setRequestProperty("Content-Type", postBody != null ? "text/plain; charset=utf-8" : "application/json");
            }
            c.connect();
            reached = true;
            if (save) try (OutputStream out = c.getOutputStream()) { out.write(body); }
            try (InputStream in = c.getInputStream()) {
                // grows with the answer: a large library cut short would read as a television that is off
                java.io.ByteArrayOutputStream got = new java.io.ByteArrayOutputStream();
                byte[] chunk = new byte[8192];
                for (int r; (r = in.read(chunk)) > 0; ) {
                    got.write(chunk, 0, r);
                    if (got.size() > 4 * 1024 * 1024) throw new IOException("Answer too large");
                }
                JSONObject j = new JSONObject(new String(got.toByteArray(), StandardCharsets.UTF_8));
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
                    .put("muted", j.optBoolean("muted"))
                    .put("why", j.optString("why"))
                    .put("perm", j.optBoolean("perm"))
                    .put("off", j.optBoolean("off"));
            }
        } catch (java.net.SocketTimeoutException late) {
            // reached but not answered is not the same as not there
            return new JSONObject().put("offline", true).put("slow", reached);   // answered the door, not the question
        } finally {
            c.disconnect();
        }
    }
}
