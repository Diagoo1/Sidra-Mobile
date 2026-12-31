package com.sidra.sidra_mobile;

import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.net.nsd.NsdManager;
import android.os.Handler;
import android.os.Looper;
import androidx.annotation.NonNull;
import com.sidra.mobile.core.discovery.TvDiscovery;
import com.sidra.mobile.core.installer.EditionPackageProvider;
import com.sidra.mobile.core.installer.TvInstaller;
import com.sidra.mobile.core.installer.TvPackageProvider;
import com.sidra.mobile.core.network.Reply;
import com.sidra.mobile.core.network.TvApiClient;
import com.sidra.mobile.core.storage.SidraPrefs;
import com.sidra.mobile.data.models.CustomRemoteButton;
import io.flutter.embedding.android.FlutterActivity;
import io.flutter.embedding.engine.FlutterEngine;
import io.flutter.plugin.common.MethodCall;
import io.flutter.plugin.common.MethodChannel;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

/** The Flutter face over the phone app's existing engine: every call here is one the Java app already makes. */
public class MainActivity extends FlutterActivity {
    private static final int PICK_PHOTO = 7310, SAVE_BACKUP = 7311, OPEN_BACKUP = 7312, PICK_APP = 7313;
    private final Handler main = new Handler(Looper.getMainLooper());
    private final ExecutorService work = Executors.newSingleThreadExecutor();
    private final TvPackageProvider packages = new EditionPackageProvider();
    private boolean arabic = true;
    private SidraPrefs prefs;
    private TvApiClient api;
    private MethodChannel channel;
    private volatile TvInstaller installing;
    private volatile boolean stopped;
    // the one call waiting for the phone's file or photo picker
    private MethodChannel.Result picking;
    private String pickingIp = "";

    // the app draws the same mark in the same place: Android's own must not fade out over it
    @Override protected void onCreate(android.os.Bundle saved) {
        super.onCreate(saved);
        watchCrashes();
        if (android.os.Build.VERSION.SDK_INT >= 31) getSplashScreen().setOnExitAnimationListener(v -> v.remove());
    }

    @Override public void configureFlutterEngine(@NonNull FlutterEngine engine) {
        super.configureFlutterEngine(engine);
        prefs = new SidraPrefs(this);
        api = new TvApiClient(prefs);
        channel = new MethodChannel(engine.getDartExecutor().getBinaryMessenger(), "sidra");
        channel.setMethodCallHandler(this::handle);
    }

    private static String text(MethodCall call, String key) {
        String v = call.argument(key);
        return v == null ? "" : v;
    }

    private TvApiClient.Callback answer(MethodChannel.Result result) {
        return j -> {
            try { j.put("problem", Reply.problem(arabic, j)); } catch (JSONException ignored) { }
            result.success(j.toString());
        };
    }

    private void handle(MethodCall call, MethodChannel.Result result) {
        String ip = text(call, "ip"), arg = text(call, "arg");
        try {
            JSONObject body = arg.startsWith("{") ? new JSONObject(arg) : null;
            switch (call.method) {
                case "haptics": {
                    boolean on = !"false".equals(arg);
                    getWindow().getDecorView().setHapticFeedbackEnabled(on);
                    android.view.View flutter = findViewById(FLUTTER_VIEW_ID);
                    if (flutter != null) flutter.setHapticFeedbackEnabled(on);
                    result.success(null);
                    break;
                }
                case "lang": arabic = !"en".equals(arg); result.success(null); break;
                case "oldLook": result.success(oldLook()); break;
                case "deviceInfo": result.success(deviceInfo()); break;
                case "cacheBytes": result.success((int) bytes(getCacheDir())); break;
                case "clearCache": clear(getCacheDir()); result.success(null); break;
                case "installedVersion": result.success(installedVersion()); break;
                case "update": update(arg, text(call, "digest"), result); break;
                case "current": result.success(prefs.getSavedTvIp()); break;
                case "use":
                    prefs.setSavedTvIp(arg);
                    if (!arg.isEmpty()) prefs.upsertSavedTv("ip:" + arg, arg, null, null);
                    result.success(null);
                    break;
                case "token": result.success(prefs.getAuthToken(ip)); break;
                case "discover": discover(result); break;
                case "pair": api.pair(ip, arg, answer(result)); break;
                case "probe": api.probe(ip, answer(result)); break;
                case "key": api.sendKey(ip, arg, answer(result)); break;
                case "vol": api.sendVol(ip, arg, answer(result)); break;
                case "sound": api.readSound(ip, answer(result)); break;
                case "get": api.controlGet(ip, arg, answer(result)); break;
                case "post": api.controlPost(ip, text(call, "domain"), body, answer(result)); break;
                case "design": if (body == null) api.designGet(ip, answer(result)); else api.designPost(ip, body, answer(result)); break;
                case "layout": if (body == null) api.layoutGet(ip, answer(result)); else api.layoutPost(ip, body, answer(result)); break;
                case "homeLive": api.homeLive(ip, answer(result)); break;
                case "apps": api.getApps(ip, answer(result)); break;
                case "launch": api.launchApp(ip, arg, answer(result)); break;
                case "stations": api.getStations(ip, answer(result)); break;
                case "radio": api.playRadio(ip, Integer.parseInt(arg), answer(result)); break;
                case "stop": api.stopAudio(ip, answer(result)); break;
                case "message": api.sendMessage(ip, body.optString("n"), body.optInt("d"), body.optString("m"), answer(result)); break;
                case "send": api.sendText(ip, arg, answer(result)); break;
                case "buttons": result.success(buttons(ip)); break;
                case "saveButtons": saveButtons(ip, arg); result.success(null); break;
                case "savedTvs": result.success(savedTvs()); break;
                case "renameTv": prefs.upsertSavedTv("ip:" + ip, ip, arg, null); prefs.setDeviceAlias("ip:" + ip, ip, arg); result.success(null); break;
                case "removeTv":
                    prefs.removeSavedTv(ip);
                    prefs.clearAuth(ip);
                    if (ip.equals(prefs.getSavedTvIp())) prefs.setSavedTvIp("");
                    result.success(null);
                    break;
                case "open": startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(arg))); result.success(null); break;
                case "version": result.success(getPackageManager().getPackageInfo(getPackageName(), 0).versionName); break;
                case "install": install(ip, result); break;
                case "cancelInstall": cancelInstall(); result.success(null); break;
                case "repairHome": repairHome(ip, result); break;
                case "pickPhoto": pick(PICK_PHOTO, ip, new Intent(Intent.ACTION_GET_CONTENT).setType("image/*"), result); break;
                case "pickApp":
                    // many file apps do not know the APK type, so every file is offered and the chosen one is checked
                    pick(PICK_APP, ip, new Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("*/*"), result);
                    break;
                case "sendApp": sendApp(ip, "direct".equals(arg), result); break;
                case "saveBackup":
                    pick(SAVE_BACKUP, ip, new Intent(Intent.ACTION_CREATE_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE)
                        .setType("application/zip").putExtra(Intent.EXTRA_TITLE, "Sidra-backup.zip"), result);
                    break;
                case "restoreBackup":
                    pick(OPEN_BACKUP, ip, new Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("application/zip"), result);
                    break;
                default: result.notImplemented();
            }
        } catch (Exception e) {
            result.error("sidra", e.getMessage(), null);
        }
    }

    private String buttons(String ip) throws JSONException {
        JSONArray out = new JSONArray();
        for (CustomRemoteButton b : prefs.getCustomButtons(ip)) out.put(b.toJson());
        return out.toString();
    }

    private void saveButtons(String ip, String json) throws JSONException {
        List<CustomRemoteButton> list = new ArrayList<>();
        JSONArray in = new JSONArray(json);
        for (int i = 0; i < in.length(); i++) list.add(CustomRemoteButton.fromJson(in.getJSONObject(i)));
        prefs.saveCustomButtons(ip, list);
    }

    private String savedTvs() throws JSONException {
        JSONArray out = new JSONArray();
        for (SidraPrefs.SavedTv t : prefs.getSavedTvs()) {
            out.put(new JSONObject().put("ip", t.ip).put("name", t.bestLabel(arabic)));
        }
        return out.toString();
    }

    /** listens on the home network for a few seconds and answers with the screens it heard */
    private void discover(MethodChannel.Result result) {
        final Map<String, String> seen = new LinkedHashMap<>();
        TvDiscovery d = new TvDiscovery((NsdManager) getSystemService(Context.NSD_SERVICE), s -> {
            synchronized (seen) {
                String name = !s.advertisedFriendlyName.isEmpty() ? s.advertisedFriendlyName : !s.verifiedModel.isEmpty() ? s.verifiedModel : s.rawServiceName;
                if (TvApiClient.validIp(s.ip) && (!seen.containsKey(s.ip) || !s.advertisedFriendlyName.isEmpty())) seen.put(s.ip, name);
            }
        });
        d.start();
        main.postDelayed(() -> {
            d.stop();
            JSONArray out = new JSONArray();
            synchronized (seen) {
                for (Map.Entry<String, String> e : seen.entrySet()) {
                    try { out.put(new JSONObject().put("ip", e.getKey()).put("name", e.getValue())); } catch (JSONException ignored) { }
                }
            }
            result.success(out.toString());
        }, 5000);
    }

    private void progress(int percent, String text) {
        main.post(() -> {
            Map<String, Object> at = new LinkedHashMap<>();
            at.put("percent", percent);
            at.put("text", text);
            channel.invokeMethod("progress", at);
        });
    }

    private static String outcome(boolean ok, String message, String detail) {
        try { return new JSONObject().put("ok", ok).put("message", message).put("detail", detail).toString(); }
        catch (JSONException e) { return "{}"; }
    }

    /** the same steps the Java app takes: staged and verified package, then installed over the network */
    private void install(String ip, MethodChannel.Result result) {
        final String[] step = arabic
            ? new String[]{"جارٍ تجهيز حزمة التلفزيون…", "وافق على رسالة السماح على شاشة التلفزيون", "جارٍ نقل حزمة سِدرة إلى التلفزيون…",
                "جارٍ التثبيت على التلفزيون…", "جارٍ تعيين سِدرة واختبار زر الرئيسية…", "تم التثبيت"}
            : new String[]{"Preparing the TV package…", "Accept the prompt on the TV screen", "Sending Sidra to the TV…",
                "Installing on the TV…", "Setting Sidra as home and testing the home button…", "Installed"};
        work.execute(() -> packages.prepare(this, 0, new TvPackageProvider.PrepareListener() {
            @Override public void onProgress(int percent, String ar, String en) { progress(percent * 30 / 100, arabic ? ar : en); }

            @Override public void onError(String ar, String en) { main.post(() -> result.success(outcome(false, arabic ? ar : en, ""))); }

            @Override public void onReady(TvPackageProvider.ReadyPackage pkg) {
                TvInstaller job = new TvInstaller((phase, pct) -> {
                    int at = phase <= 1 ? 32 : phase == 2 ? 32 + 60 * Math.max(0, Math.min(100, pct)) / 100 : phase == 3 ? 94 : phase == 4 ? 97 : 100;
                    progress(at, step[Math.max(0, Math.min(5, phase))]);
                });
                installing = job;
                String out;
                try (TvInstaller tv = job; InputStream in = pkg.openStream()) {
                    TvInstaller.ActivationResult r = tv.installAndActivate(ip, in, pkg.length(), pkg.versionCode());
                    String kept = !job.keptNewer() ? "" : arabic ? "التلفزيون عليه نسخة أحدث من سِدرة، فأبقيناها.\n" : "The TV has a newer Sidra, so it was kept.\n";
                    out = outcome(true, kept + (r == null ? (arabic ? "تم التثبيت" : "Installed") : r.message(arabic)), r == null || r.success() ? "" : "home");
                    prefs.setSavedTvIp(ip);
                } catch (Exception e) {
                    out = outcome(false, arabic ? "تعذّر التثبيت. تأكد من تفعيل تصحيح الشبكة على التلفزيون." : "Could not install. Make sure network debugging is on at the TV.", String.valueOf(e.getMessage()));
                }
                installing = null;
                final String done = out;
                main.post(() -> result.success(done));
            }
        }));
    }

    private java.io.File apk() { return new java.io.File(getCacheDir(), "to-tv.apk"); }

    /** keeps a copy of the chosen file and answers with what it is; it is read as an app before anything is sent */
    private String chosenApp(Uri file) throws Exception {
        java.io.File to = apk();
        try (InputStream in = getContentResolver().openInputStream(file); java.io.OutputStream out = new java.io.FileOutputStream(to)) {
            byte[] b = new byte[65536];
            for (int n; (n = in.read(b)) > 0; ) out.write(b, 0, n);
        } catch (Exception e) {
            to.delete();
            throw e;
        }
        android.content.pm.PackageInfo p = getPackageManager().getPackageArchiveInfo(to.getPath(), 0);
        if (p == null || p.applicationInfo == null) {
            to.delete();
            JSONObject no = new JSONObject().put("ok", false).put("why", "notapk");
            return no.put("problem", Reply.problem(arabic, no)).toString();
        }
        p.applicationInfo.sourceDir = p.applicationInfo.publicSourceDir = to.getPath();   // where its name is read from
        return new JSONObject().put("ok", true).put("name", String.valueOf(p.applicationInfo.loadLabel(getPackageManager())))
            .put("version", p.versionName == null ? "" : p.versionName).put("size", to.length()).toString();
    }

    /** direct: over debugging, nothing to approve. Otherwise through Sidra there, and Android asks on the television */
    private void sendApp(String ip, boolean direct, MethodChannel.Result result) {
        final String sending = arabic ? "جارٍ إرسال التطبيق إلى التلفزيون…" : "Sending the app to the TV…";
        final String accept = arabic ? "وافق على الرسالة على شاشة التلفزيون" : "Accept the prompt on the TV screen";
        work.execute(() -> {
            stopped = false;   // here, so a cancelled one still finishing is not woken up
            JSONObject r = new JSONObject();
            try {
                if (direct) {
                    final boolean[] in = {false};
                    TvInstaller job = new TvInstaller((phase, pct) -> {
                        in[0] |= phase > 1;
                        progress(phase <= 1 ? 0 : pct, phase <= 1 ? accept : phase == 2 ? sending : arabic ? "جارٍ التثبيت على التلفزيون…" : "Installing on the TV…");
                    });
                    installing = job;
                    try (TvInstaller tv = job; InputStream file = new java.io.FileInputStream(apk())) {
                        tv.installApp(ip, file, apk().length());
                        r.put("ok", true);
                    } catch (Exception e) {
                        r.put("ok", false).put("why", in[0] && !String.valueOf(e.getMessage()).startsWith("install failed") ? "cut" : Reply.installReason(e.getMessage())).put("detail", String.valueOf(e.getMessage()));
                    }
                    installing = null;
                } else {
                    try { r = api.sendApp(ip, apk(), () -> stopped, pct -> progress(pct, pct < 100 ? sending : accept)); }
                    catch (java.net.ConnectException | java.net.SocketTimeoutException | java.net.NoRouteToHostException e) { r.put("offline", true); }
                    catch (Exception e) { r.put("ok", false).put("why", "cut").put("detail", String.valueOf(e.getMessage())); }
                }
                r.put("problem", Reply.problem(arabic, r));
            } catch (JSONException ignored) { }
            if (r.optBoolean("ok")) apk().delete();
            final String done = r.toString();
            main.post(() -> result.success(done));
        });
    }

    private void cancelInstall() {
        stopped = true;
        packages.cancel();
        TvInstaller job = installing;
        if (job != null) job.close();
    }

    private void repairHome(String ip, MethodChannel.Result result) {
        work.execute(() -> {
            String out;
            try (TvInstaller tv = new TvInstaller(null)) {
                TvInstaller.ActivationResult r = tv.repairHome(ip);
                out = outcome(r.success(), r.message(arabic), r.detail());
            } catch (Exception e) {
                out = outcome(false, arabic ? "تعذّر الإصلاح" : "Repair failed", String.valueOf(e.getMessage()));
            }
            final String done = out;
            main.post(() -> result.success(done));
        });
    }

    private void pick(int code, String ip, Intent intent, MethodChannel.Result result) {
        if (picking != null) picking.success(null);
        picking = result;
        pickingIp = ip;
        startActivityForResult(intent, code);
    }

    /** what only this phone can tell, for a problem report */
    private String deviceInfo() throws JSONException {
        android.net.ConnectivityManager cm = (android.net.ConnectivityManager) getSystemService(Context.CONNECTIVITY_SERVICE);
        android.net.NetworkCapabilities caps = cm.getNetworkCapabilities(cm.getActiveNetwork());
        String net = caps == null ? "none" : (caps.hasTransport(android.net.NetworkCapabilities.TRANSPORT_WIFI) ? "Wi-Fi"
            : caps.hasTransport(android.net.NetworkCapabilities.TRANSPORT_CELLULAR) ? "mobile data" : "other")
            + (caps.hasTransport(android.net.NetworkCapabilities.TRANSPORT_VPN) ? " + VPN" : "");
        return new JSONObject().put("phone", android.os.Build.MANUFACTURER + " " + android.os.Build.MODEL)
            .put("android", android.os.Build.VERSION.RELEASE).put("network", net)
            .put("crash", getSharedPreferences("report", MODE_PRIVATE).getString("crash", "")).toString();
    }

    /** keeps where the app crashed, for the next report; the system still handles the crash */
    private void watchCrashes() {
        final Context app = getApplicationContext();
        final Thread.UncaughtExceptionHandler next = Thread.getDefaultUncaughtExceptionHandler();
        Thread.setDefaultUncaughtExceptionHandler((thread, e) -> {
            StackTraceElement[] at = e.getStackTrace();
            app.getSharedPreferences("report", MODE_PRIVATE).edit()
                .putString("crash", e.getClass().getSimpleName() + (at.length > 0 ? " at " + at[0] : "")).commit();
            if (next != null) next.uncaughtException(thread, e);
        });
    }

    private static long bytes(java.io.File f) {
        if (f.isFile()) return f.length();
        long sum = 0;
        java.io.File[] in = f.listFiles();
        if (in != null) for (java.io.File c : in) sum += bytes(c);
        return sum;
    }

    private static void clear(java.io.File dir) {
        java.io.File[] in = dir.listFiles();
        if (in != null) for (java.io.File c : in) { clear(c); c.delete(); }
    }

    private String installedVersion() throws Exception {
        return getPackageManager().getPackageInfo(getPackageName(), 0).versionName;
    }

    /** downloads the newer APK into a system install session, as the phone app's updater does */
    private void update(String url, String digest, MethodChannel.Result result) {
        if (!getPackageManager().canRequestPackageInstalls()) {
            startActivity(new Intent(android.provider.Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:" + getPackageName())));
            result.success("permission");
            return;
        }
        work.execute(() -> {
            android.content.pm.PackageInstaller.Session session = null;
            String out = "";
            try {
                java.net.HttpURLConnection http = (java.net.HttpURLConnection) new java.net.URL(url).openConnection();
                http.setConnectTimeout(10_000);
                http.setReadTimeout(20_000);
                long total = http.getContentLengthLong();
                android.content.pm.PackageInstaller installer = getPackageManager().getPackageInstaller();
                android.content.pm.PackageInstaller.SessionParams params = new android.content.pm.PackageInstaller.SessionParams(
                    android.content.pm.PackageInstaller.SessionParams.MODE_FULL_INSTALL);
                params.setAppPackageName(getPackageName());
                int id = installer.createSession(params);
                session = installer.openSession(id);
                java.security.MessageDigest sum = java.security.MessageDigest.getInstance("SHA-256");
                try (InputStream in = http.getInputStream(); java.io.OutputStream to = session.openWrite("update.apk", 0, total > 0 ? total : -1)) {
                    byte[] b = new byte[64 * 1024];
                    long done = 0;
                    int said = 0;
                    for (int n; (n = in.read(b)) > 0; ) {
                        to.write(b, 0, n);
                        sum.update(b, 0, n);
                        done += n;
                        int at = total > 0 ? (int) (done * 100 / total) : 0;
                        if (at > said) progress(said = at, "");
                    }
                    session.fsync(to);
                }
                if (digest.startsWith("sha256:")) {
                    StringBuilder hex = new StringBuilder();
                    for (byte x : sum.digest()) hex.append(String.format(java.util.Locale.ROOT, "%02x", x));
                    if (!digest.substring(7).equalsIgnoreCase(hex.toString())) throw new java.io.IOException("damaged");
                }
                android.app.PendingIntent answer = android.app.PendingIntent.getBroadcast(this, id, new Intent(this, InstallResult.class),
                    android.app.PendingIntent.FLAG_UPDATE_CURRENT | (android.os.Build.VERSION.SDK_INT >= 31 ? android.app.PendingIntent.FLAG_MUTABLE : 0));
                session.commit(answer.getIntentSender());
                session.close();
                out = "ok";
            } catch (Exception e) {
                if (session != null) try { session.abandon(); } catch (RuntimeException ignored) { }
                out = String.valueOf(e.getMessage());
            }
            final String done = out;
            main.post(() -> result.success(done));
        });
    }

    /** the choices made in the Java edition, for the first start after the update from it */
    private String oldLook() {
        java.util.Map<String, ?> old = getSharedPreferences("MainActivity", MODE_PRIVATE).getAll();
        org.json.JSONObject o = new org.json.JSONObject();
        try {
            if (old.get("mobile.lang") != null) o.put("english", "en".equals(old.get("mobile.lang")));
            if (old.get("mobile.haptics") != null) o.put("haptics", old.get("mobile.haptics"));
            if (old.get("mobile.reduce_motion") != null) o.put("reduce_motion", old.get("mobile.reduce_motion"));
        } catch (org.json.JSONException ignored) { }
        return o.toString();
    }

    /** the installer's answer: passes on the system's confirmation when it wants one, and says when it failed */
    public static final class InstallResult extends android.content.BroadcastReceiver {
        @Override public void onReceive(Context c, Intent i) {
            int status = i.getIntExtra(android.content.pm.PackageInstaller.EXTRA_STATUS, android.content.pm.PackageInstaller.STATUS_FAILURE);
            if (status == android.content.pm.PackageInstaller.STATUS_PENDING_USER_ACTION) {
                Intent go = i.getParcelableExtra(Intent.EXTRA_INTENT);
                if (go != null) c.startActivity(go.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
            } else if (status != android.content.pm.PackageInstaller.STATUS_SUCCESS && status != android.content.pm.PackageInstaller.STATUS_FAILURE_ABORTED) {
                android.widget.Toast.makeText(c, "تعذّر تثبيت التحديث · Update not installed", android.widget.Toast.LENGTH_LONG).show();
            }
        }
    }

    @Override protected void onActivityResult(int code, int res, Intent data) {
        super.onActivityResult(code, res, data);
        if (code != PICK_PHOTO && code != SAVE_BACKUP && code != OPEN_BACKUP && code != PICK_APP) return;
        MethodChannel.Result result = picking;
        picking = null;
        if (result == null) return;
        Uri file = res == RESULT_OK && data != null ? data.getData() : null;
        if (file == null) { result.success(null); return; }
        final String ip = pickingIp;
        if (code == SAVE_BACKUP) { api.downloadBackup(ip, getContentResolver(), file, answer(result)); return; }
        if (code == PICK_APP) {
            work.execute(() -> {
                String got;
                try { got = chosenApp(file); }
                catch (Exception e) {
                    try { got = new JSONObject().put("ok", false).put("problem", arabic ? "تعذّر قراءة الملف" : "Could not read the file").toString(); }
                    catch (JSONException never) { got = "{}"; }
                }
                final String done = got;
                main.post(() -> result.success(done));
            });
            return;
        }
        work.execute(() -> {
            try (InputStream in = getContentResolver().openInputStream(file)) {
                final byte[] bytes;
                if (code == PICK_PHOTO) {
                    Bitmap raw = BitmapFactory.decodeStream(in);
                    Bitmap small = raw.getWidth() > 1920
                        ? Bitmap.createScaledBitmap(raw, 1920, Math.round(raw.getHeight() * (1920f / raw.getWidth())), true) : raw;
                    ByteArrayOutputStream out = new ByteArrayOutputStream();
                    small.compress(Bitmap.CompressFormat.JPEG, 86, out);
                    bytes = out.toByteArray();
                } else {
                    ByteArrayOutputStream all = new ByteArrayOutputStream();
                    byte[] b = new byte[16384];
                    for (int n; (n = in.read(b)) > 0 && all.size() <= 80 << 20; ) all.write(b, 0, n);
                    bytes = all.toByteArray();
                }
                main.post(() -> {
                    if (code == PICK_PHOTO) api.uploadPhoto(ip, bytes, answer(result));
                    else api.restoreBackup(ip, bytes, answer(result));
                });
            } catch (Exception e) {
                main.post(() -> result.success(outcome(false, arabic ? "تعذّر قراءة الملف" : "Could not read the file", "")));
            }
        });
    }

    @Override protected void onDestroy() {
        cancelInstall();
        if (api != null) api.shutdown();
        work.shutdownNow();
        super.onDestroy();
    }
}
