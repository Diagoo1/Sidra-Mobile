package com.sidra.mobile.core.installer;

import android.security.keystore.KeyGenParameterSpec;
import android.security.keystore.KeyProperties;
import java.io.ByteArrayOutputStream;
import java.io.Closeable;
import java.io.DataInputStream;
import java.io.EOFException;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.math.BigInteger;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.security.KeyPairGenerator;
import java.security.KeyStore;
import java.security.PrivateKey;
import java.security.Signature;
import java.security.interfaces.RSAPublicKey;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Base64;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Targeted TV installer & unified Home-launcher activator over local ADB (port 5555).
 * Only sends fixed, safe commands to the selected TV — no arbitrary shell bridge.
 */
public final class TvInstaller implements Closeable {
    public interface Progress {
        void update(int phase, int percent);
    }

    public static final class ActivationResult {
        public static final int OK = 0;
        public static final int REFUSED = -1;
        public static final int WIFI_AT_RISK = -2;
        public static final int SIDRA_MISSING = -3;
        public static final int DISABLE_REFUSED = -4;
        public static final int HOME_INTERCEPTED = -5;
        public static final int ERROR = -6;

        public final int code;
        public final List<String> disabled;
        public final List<String> refused;
        public final String wifiBlocker;
        public final String actualHome;
        public final String errorDetail;
        public final boolean verifiedByKey;

        public ActivationResult(int code, List<String> disabled, List<String> refused,
                                String wifiBlocker, String actualHome, String errorDetail, boolean verifiedByKey) {
            this.code = code;
            this.disabled = disabled == null ? new ArrayList<>() : disabled;
            this.refused = refused == null ? new ArrayList<>() : refused;
            this.wifiBlocker = wifiBlocker == null ? "" : wifiBlocker;
            this.actualHome = actualHome == null ? "" : actualHome;
            this.errorDetail = errorDetail == null ? "" : errorDetail;
            this.verifiedByKey = verifiedByKey;
        }

        public boolean success() { return code == OK; }

        public String message(boolean ar) {
            switch (code) {
                case OK:
                    if (disabled.isEmpty()) {
                        return ar
                            ? (verifiedByKey ? "تم التفعيل والتحقق: زر الهوم يفتح سِدرة مباشرة." : "تم تعيين سِدرة كشاشة رئيسية افتراضية.")
                            : (verifiedByKey ? "Activated & verified: Home key opens Sidra directly." : "Sidra is set as the default home screen.");
                    }
                    return ar
                        ? ("تم التفعيل والتحقق: زر الهوم يفتح سِدرة، وعُطّل اللانشر المنافس (" + join(disabled, "، ") + ").")
                        : ("Activated & verified: Home opens Sidra. Disabled competing launcher(s): " + join(disabled, ", ") + ".");
                case WIFI_AT_RISK:
                    return ar
                        ? ("لم نغيّر الواجهة لحماية الواي فاي: معالج الإعداد (" + wifiBlocker + ") مالك الشبكة الحالية. انسَ الشبكة واتصل بها من جديد على التلفزيون ثم أعد المحاولة.")
                        : ("Home left unchanged to protect Wi-Fi: setup wizard (" + wifiBlocker + ") owns the saved network. Forget and reconnect Wi-Fi on TV, then retry.");
                case SIDRA_MISSING:
                    return ar
                        ? "لم يتم العثور على سِدرة كواجهة رئيسية صالحة على التلفزيون، فتم الإلغاء دون تعطيل أي تطبيق."
                        : "Sidra is not registered as a valid HOME activity on this TV; aborted without disabling anything.";
                case DISABLE_REFUSED:
                    return ar
                        ? ("رفض التلفزيون تعطيل اللانشر الأصلي وتم استرجاع الحالة السابقة. السبب: " + shortReason())
                        : ("The TV refused to disable the stock launcher; previous state restored. Reason: " + shortReason());
                case HOME_INTERCEPTED:
                    String act = actualHome.isEmpty() ? (ar ? "لانشر غير معروف" : "unknown launcher") : actualHome;
                    return ar
                        ? ("رغم تعيين سِدرة افتراضيًا، زر الهوم ما زال يفتح (" + act + "). تم استرجاع اللانشر القديم تلقائيًا."
                            + (errorDetail.isEmpty() ? "" : "\nالسبب: " + errorDetail))
                        : ("Even after setting Sidra default, Home still opened (" + act + "). Previous launcher restored."
                            + (errorDetail.isEmpty() ? "" : "\nReason: " + errorDetail));
                case ERROR:
                    return ar
                        ? ("تعذّر إكمال إصلاح زر الهوم. السبب: " + (errorDetail.isEmpty() ? "تأكد من تفعيل تصحيح الشبكة والموافقة على شاشة التلفزيون" : com.sidra.mobile.core.Report.explain(errorDetail, true)))
                        : ("Could not complete Home repair. Reason: " + (errorDetail.isEmpty() ? "ensure Network Debugging is enabled and approved on TV" : com.sidra.mobile.core.Report.explain(errorDetail, false)));
                default:
                    return ar
                        ? ("لم يقبل التلفزيون تغيير الشاشة الرئيسية وتم استرجاع اللانشر القديم تلقائيًا."
                            + (errorDetail.isEmpty() ? "" : " السبب: " + errorDetail))
                        : ("The TV refused to switch Home; previous launcher restored."
                            + (errorDetail.isEmpty() ? "" : " Reason: " + errorDetail));
            }
        }

        /** the technical reason, for a problem report */
        public String detail() { return errorDetail; }

        private String shortReason() {
            if (!errorDetail.isEmpty()) return errorDetail;
            if (!refused.isEmpty()) return join(refused, " | ");
            return actualHome;
        }

        private static String join(List<String> list, String sep) {
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < list.size(); i++) {
                if (i > 0) sb.append(sep);
                sb.append(list.get(i));
            }
            return sb.toString();
        }
    }

    private static final String PKG = "com.sidra.tv.app";
    private static final String MAIN_ACT = PKG + "/com.sidra.tv.MainActivity";
    private static final String SERVICE = PKG + "/com.sidra.tv.RemoteAccess";
    private static final String HOME_QUERY = " -a android.intent.action.MAIN -c android.intent.category.HOME";
    private static final Pattern KEEP_HOME = Pattern.compile(
        "^(android|com\\.sidra\\..*|com\\.cvte\\..*|.*settings.*|.*fallback.*|com\\.android\\.systemui|.*packageinstaller.*|.*permissioncontroller.*)$",
        Pattern.CASE_INSENSITIVE
    );
    private static final Pattern WIZARD = Pattern.compile(".*(setup|wraith|provision).*", Pattern.CASE_INSENSITIVE);
    private static final Pattern COMPONENT_LINE = Pattern.compile("([A-Za-z0-9_.-]+/[A-Za-z0-9_.$]+)");

    private final Socket socket = new Socket();
    private final Progress progress;
    private InputStream in;
    private OutputStream out;
    private int channel, limit;
    private boolean keptNewer;
    private static final String ALIAS = "sidra.tv.install";
    private static final byte[] EMPTY = new byte[0];

    public TvInstaller(Progress p) { this.progress = p; }
    @Override public void close() { try { socket.close(); } catch (IOException ignored) {} }

    private static int tag(String s) {
        return ByteBuffer.wrap(s.getBytes(StandardCharsets.US_ASCII)).order(ByteOrder.LITTLE_ENDIAN).getInt();
    }
    private static int sum(byte[] data) {
        int s = 0; for (byte b : data) s += b & 255; return s;
    }
    private void write(String cmd, int a, int b, byte[] data) throws IOException {
        int c = tag(cmd);
        out.write(ByteBuffer.allocate(24).order(ByteOrder.LITTLE_ENDIAN)
            .putInt(c).putInt(a).putInt(b).putInt(data.length).putInt(sum(data)).putInt(~c).array());
        out.write(data);
        out.flush();
    }

    private int command, arg, local;
    private byte[] data;
    private void read() throws IOException {
        byte[] h = new byte[24];
        DataInputStream d = new DataInputStream(in);
        d.readFully(h);
        ByteBuffer b = ByteBuffer.wrap(h).order(ByteOrder.LITTLE_ENDIAN);
        command = b.getInt(); arg = b.getInt(); local = b.getInt();
        int n = b.getInt(), check = b.getInt();
        if (b.getInt() != ~command || n < 0 || n > 1 << 20) throw new IOException("bad header");
        data = new byte[n];
        d.readFully(data);
        if (check != sum(data)) throw new IOException("checksum mismatch");
    }

    private static void little(ByteBuffer b, BigInteger x) {
        for (int i = 0; i < 256; i++) { b.put(x.byteValue()); x = x.shiftRight(8); }
    }
    private static byte[] publicKey(RSAPublicKey key) throws Exception {
        BigInteger n = key.getModulus(), r = BigInteger.ONE.shiftLeft(4096);
        ByteBuffer b = ByteBuffer.allocate(524).order(ByteOrder.LITTLE_ENDIAN);
        b.putInt(64).putInt(n.modInverse(BigInteger.ONE.shiftLeft(32)).negate().intValue());
        little(b, n); little(b, r.mod(n)); b.putInt(key.getPublicExponent().intValue());
        return (Base64.getEncoder().encodeToString(b.array()) + " Sidra@Mobile\0").getBytes(StandardCharsets.UTF_8);
    }

    private void connectAndAuthorize(String ip) throws Exception {
        socket.connect(new InetSocketAddress(ip, 5555), 6000);
        socket.setTcpNoDelay(true);
        socket.setSoTimeout(12000);
        in = socket.getInputStream();
        out = socket.getOutputStream();
        authorize();
    }

    private void authorize() throws Exception {
        write("CNXN", 0x01000000, 1 << 20, "host::\0".getBytes(StandardCharsets.UTF_8));
        read();
        if (command == tag("AUTH")) {
            if (arg != 1 || data.length != 20) throw new IOException("bad auth");
            KeyStore store = KeyStore.getInstance("AndroidKeyStore");
            store.load(null);
            if (!store.containsAlias(ALIAS)) {
                KeyPairGenerator g = KeyPairGenerator.getInstance("RSA", "AndroidKeyStore");
                g.initialize(new KeyGenParameterSpec.Builder(ALIAS, KeyProperties.PURPOSE_SIGN)
                    .setKeySize(2048).setDigests(KeyProperties.DIGEST_NONE)
                    .setSignaturePaddings(KeyProperties.SIGNATURE_PADDING_RSA_PKCS1).build());
                g.generateKeyPair();
            }
            Signature sig = Signature.getInstance("NONEwithRSA");
            sig.initSign((PrivateKey) store.getKey(ALIAS, null));
            sig.update(new byte[]{48, 33, 48, 9, 6, 5, 43, 14, 3, 2, 26, 5, 0, 4, 20});
            sig.update(data);
            write("AUTH", 2, 0, sig.sign());
            read();
            if (command == tag("AUTH")) {
                if (progress != null) progress.update(1, 0);
                write("AUTH", 3, 0, publicKey((RSAPublicKey) store.getCertificate(ALIAS).getPublicKey()));
                socket.setSoTimeout(90000);
                read();
            }
        }
        if (command != tag("CNXN") || local < 4096) throw new IOException("auth refused");
        limit = Math.min(1 << 20, local);   // large pieces, as adb itself sends: with thousands of small ones Android's side at times stops answering
        socket.setSoTimeout(60000);
    }

    private String execute(String service, InputStream apk, long size) throws Exception {
        int id = ++channel;
        write("OPEN", id, 0, (service + "\0").getBytes(StandardCharsets.UTF_8));
        for (int stale = 0; ; stale++) {
            read();
            if (command != tag("CLSE") || local != id - 1 || id == 1 || stale >= 2) break;
        }
        if (command != tag("OKAY") || local != id) throw new IOException("open failed");
        int remote = arg, last = -1;
        long sent = 0;
        byte[] chunk = new byte[limit];
        ByteArrayOutputStream result = new ByteArrayOutputStream();
        while (true) {
            if (command == tag("OKAY") && sent < size) {
                int n = apk.read(chunk, 0, (int) Math.min(size - sent, limit));
                if (n <= 0) throw new EOFException();
                write("WRTE", id, remote, n == limit ? chunk : Arrays.copyOf(chunk, n));
                sent += n;
            }
            read();
            if (local != id || arg != remote) throw new IOException("channel mismatch");
            if (command == tag("CLSE")) { write("CLSE", id, remote, EMPTY); break; }
            if (command == tag("WRTE")) {
                if (result.size() + data.length > 131072) throw new IOException("output too large");
                result.write(data);
                write("OKAY", id, remote, EMPTY);
            } else if (command == tag("OKAY")) {
                if (size > 0 && progress != null) {
                    int pct = (int) (100 * sent / size);
                    if (pct != last) { progress.update(pct == 100 ? 3 : 2, pct); last = pct; }
                }
            } else throw new IOException("unexpected cmd");
        }
        if (sent != size) throw new IOException("incomplete transfer");
        return result.toString("UTF-8").trim();
    }

    private String shell(String cmd) throws Exception {
        return execute("shell:" + cmd, null, 0);
    }

    private void grantPermissionsAndService() {
        String[] cmds = {
            "appops set " + PKG + " SYSTEM_ALERT_WINDOW allow",
            "appops set " + PKG + " REQUEST_INSTALL_PACKAGES allow",
            "appops set " + PKG + " SCHEDULE_EXACT_ALARM allow",
            "pm grant " + PKG + " android.permission.POST_NOTIFICATIONS",
            "dumpsys deviceidle whitelist +" + PKG,
            "pm grant " + PKG + " android.permission.WRITE_SECURE_SETTINGS",
            "cmd notification allow_listener " + PKG + "/com.sidra.tv.Keeper"
        };
        for (String c : cmds) {
            try { shell(c); } catch (Exception ignored) {}
        }
        try {
            String cur = shell("settings get secure enabled_accessibility_services").trim();
            if (!cur.contains(SERVICE)) {
                String next = (cur.isEmpty() || "null".equals(cur)) ? SERVICE : (cur + ":" + SERVICE);
                shell("settings put secure enabled_accessibility_services '" + next + "'");
                shell("settings put secure accessibility_enabled 1");
            }
        } catch (Exception ignored) {}
    }

    private String claimHome() throws Exception {
        String r1 = shell("cmd role add-role-holder --user 0 android.app.role.HOME " + PKG);
        String r2 = shell("cmd package set-home-activity " + MAIN_ACT);
        StringBuilder sb = new StringBuilder();
        if (r1.contains("Error") || r1.contains("Exception") || r1.contains("denied")) {
            sb.append("role:").append(compact(r1));
        }
        if (r2.contains("Error") || r2.contains("Exception") || r2.contains("denied")) {
            if (sb.length() > 0) sb.append(" ");
            sb.append("set-home:").append(compact(r2));
        }
        return sb.toString();
    }

    private String resolveHomeComponent() throws Exception {
        String out = shell("cmd package resolve-activity --brief" + HOME_QUERY);
        String found = "";
        for (String line : out.split("\n")) {
            String c = extractComponent(line);
            if (!c.isEmpty()) found = c;
        }
        return found;
    }

    private boolean homeResolvesToSidra() throws Exception {
        return resolveHomeComponent().contains(PKG + "/");
    }

    private String topComponent() throws Exception {
        String out = shell("dumpsys activity activities | grep -E 'topResumedActivity|mResumedActivity|ResumedActivity|mFocusedActivity' | head -n 6");
        for (String line : out.split("\n")) {
            String c = extractComponent(line);
            if (!c.isEmpty()) return c;
        }
        String win = shell("dumpsys window windows | grep -E 'mCurrentFocus|mFocusedApp' | head -n 6");
        for (String line : win.split("\n")) {
            String c = extractComponent(line);
            if (!c.isEmpty()) return c;
        }
        return "";
    }

    private String testHomeKey() throws Exception {
        // If already on Sidra MainActivity, step into Android Settings first so KEYCODE_HOME is a real test.
        String before = topComponent();
        if (before.contains(PKG + "/com.sidra.tv.MainActivity") || before.contains(PKG + "/" + PKG + ".MainActivity")) {
            try { shell("am start -a android.settings.SETTINGS"); Thread.sleep(600L); } catch (Exception ignored) {}
        }
        shell("input keyevent KEYCODE_HOME");
        String lastSeen = "";
        for (int i = 0; i < 6; i++) {
            try { Thread.sleep(450L); } catch (InterruptedException e) { Thread.currentThread().interrupt(); break; }
            String act = topComponent();
            if (!act.isEmpty()) lastSeen = act;
            if (act.contains(PKG + "/com.sidra.tv.MainActivity") || act.contains(PKG + "/" + PKG + ".MainActivity")) {
                return act;
            }
            if (i >= 2 && !act.isEmpty() && !act.contains(PKG + "/")) {
                return act;
            }
        }
        return lastSeen;
    }

    private boolean safeForWifi(String pkg) throws Exception {
        String dump = shell("dumpsys wifi | grep -E 'mWifiInfo|ID: [0-9]+ SSID|cname=' | head -n 80");
        if (!dump.contains("cname=" + pkg)) return true;
        Matcher now = Pattern.compile("mWifiInfo.*Net ID: (-?\\d+)").matcher(dump);
        if (!now.find() || "-1".equals(now.group(1))) {
            return shell("ip route").contains("dev eth");
        }
        Matcher saved = Pattern.compile("\\bID: " + now.group(1) + " SSID[\\s\\S]*?cname=(\\S+)").matcher(dump);
        return saved.find() && !saved.group(1).equals(pkg);
    }

    private void rollback(List<String> disabledNow, String prevHome) {
        for (String p : disabledNow) {
            try { shell("pm enable --user 0 " + p); } catch (Exception ignored) {}
        }
        String prevPkg = pkgOf(prevHome);
        if (!prevPkg.isEmpty() && !prevPkg.equals(PKG) && !KEEP_HOME.matcher(prevPkg).matches()
                && !prevHome.contains("ResolverActivity")) {
            try {
                shell("cmd role add-role-holder --user 0 android.app.role.HOME " + prevPkg);
                shell("cmd package set-home-activity " + prevHome);
            } catch (Exception ignored) {}
        }
    }

    private ActivationResult activateHomeAndVerify() throws Exception {
        List<String> launchers = new ArrayList<>();
        List<String> wizards = new ArrayList<>();
        List<String> disabledNow = new ArrayList<>();
        List<String> refused = new ArrayList<>();
        StringBuilder reasons = new StringBuilder();

        String queryOut = shell("cmd package query-activities --brief" + HOME_QUERY);
        if (!queryOut.contains(PKG + "/")) {
            return new ActivationResult(ActivationResult.SIDRA_MISSING, disabledNow, refused, "", "",
                "query-activities missing " + PKG, false);
        }

        String prevHome = resolveHomeComponent();
        for (String raw : queryOut.split("\n")) {
            String comp = extractComponent(raw);
            if (comp.isEmpty()) continue;
            String p = pkgOf(comp);
            if (p.isEmpty() || KEEP_HOME.matcher(p).matches()) continue;
            if (WIZARD.matcher(p).matches()) {
                if (!wizards.contains(p)) wizards.add(p);
            } else {
                if (!launchers.contains(p)) launchers.add(p);
            }
        }

        if (shell("pm path com.smartdevice.global.service").contains("package:")) {
            launchers.remove("com.google.android.apps.tv.launcherx");
        }

        String claimErr = claimHome();
        String wakeOut = shell("dumpsys power | grep -E 'mWakefulness=' | head -n 2");
        boolean screenAwake = wakeOut.isEmpty() || wakeOut.contains("Awake");

        if (homeResolvesToSidra()) {
            String opened = screenAwake ? testHomeKey() : MAIN_ACT;
            if (opened.contains(PKG + "/")) {
                return new ActivationResult(ActivationResult.OK, disabledNow, refused, "", opened, "", screenAwake);
            }
            if (!opened.isEmpty()) {
                appendReason(reasons, "before_disable_opened=" + opened);
                String openedPkg = pkgOf(opened);
                if (!openedPkg.isEmpty() && !KEEP_HOME.matcher(openedPkg).matches()
                        && !WIZARD.matcher(openedPkg).matches() && !launchers.contains(openedPkg)) {
                    launchers.add(0, openedPkg);
                }
            }
        }

        for (String p : launchers) {
            String out = shell("pm disable-user --user 0 " + p);
            if (out.contains("disabled")) disabledNow.add(p);
            else {
                String clean = compact(out);
                refused.add(p + (clean.isEmpty() ? "" : ": " + clean));
                appendReason(reasons, p + "=>" + (clean.isEmpty() ? "refused" : clean));
            }
        }
        String claimErr2 = claimHome();
        if (!claimErr2.isEmpty()) appendReason(reasons, claimErr2);
        else if (!claimErr.isEmpty() && disabledNow.isEmpty()) appendReason(reasons, claimErr);

        boolean wifiRisk = false;
        String wifiBlocker = "";
        if (!homeResolvesToSidra()) {
            for (String p : wizards) {
                if (!safeForWifi(p)) {
                    wifiRisk = true;
                    wifiBlocker = p;
                } else {
                    String out = shell("pm disable-user --user 0 " + p);
                    if (out.contains("disabled")) disabledNow.add(p);
                    else {
                        String clean = compact(out);
                        refused.add(p + (clean.isEmpty() ? "" : ": " + clean));
                        appendReason(reasons, p + "=>" + (clean.isEmpty() ? "refused" : clean));
                    }
                }
            }
            claimHome();
        }

        boolean finalResolved = homeResolvesToSidra();
        String actualOpened = finalResolved ? (screenAwake ? testHomeKey() : MAIN_ACT) : resolveHomeComponent();
        boolean keyOk = finalResolved && actualOpened.contains(PKG + "/");

        if (keyOk) {
            return new ActivationResult(ActivationResult.OK, disabledNow, refused, "", actualOpened, "", screenAwake);
        }

        rollback(disabledNow, prevHome);
        int code;
        if (wifiRisk && !finalResolved) code = ActivationResult.WIFI_AT_RISK;
        else if (finalResolved) code = ActivationResult.HOME_INTERCEPTED;
        else if (!refused.isEmpty() && disabledNow.isEmpty()) code = ActivationResult.DISABLE_REFUSED;
        else code = ActivationResult.REFUSED;
        return new ActivationResult(code, disabledNow, refused, wifiBlocker, actualOpened, reasons.toString(), screenAwake);
    }

    /** Installs Sidra TV, grants permissions, enables RemoteAccess, activates & verifies Home (with rollback), then launches pairing. */
    public ActivationResult installAndActivate(String ip, InputStream apk, long size, long version) throws Exception {
        connectAndAuthorize(ip);
        if (!shell("pm list features").contains("android.software.leanback")) {
            throw new IOException("Not Android TV");
        }
        // a TV that already has a later Sidra keeps it: Android refuses the older file, and everything after still helps
        keptNewer = installedVersion() > version;
        if (!keptNewer) {
            if (progress != null) progress.update(2, 0);
            String response = execute("exec:cmd package install -r -S " + size, apk, size);
            if (!response.equals("Success")) throw new IOException("install failed: " + compact(response));
        }
        if (progress != null) progress.update(4, 95);
        grantPermissionsAndService();
        ActivationResult homeRes = activateHomeAndVerify();
        // Always open Sidra TV with pairing prompt so the user can connect immediately.
        String launched = shell("am start -W -n " + PKG + "/com.sidra.tv.MainActivity --ez sidra_pair true");
        if (!launched.contains("Status: ok")) throw new IOException("launch failed");
        if (progress != null) progress.update(5, 100);
        return homeRes;
    }

    /** Puts any single APK on the television over debugging; it needs neither Sidra there nor an answer on the screen. */
    public void installApp(String ip, InputStream apk, long size) throws Exception {
        connectAndAuthorize(ip);
        if (progress != null) progress.update(2, 0);
        String response = execute("exec:cmd package install -r -S " + size, apk, size);
        if (!response.equals("Success")) throw new IOException("install failed: " + compact(response));
    }

    /** true when the last install left the TV's own, later Sidra in place */
    public boolean keptNewer() { return keptNewer; }

    /** the version code of Sidra on the TV, 0 if it is not installed */
    private long installedVersion() throws Exception {
        Matcher m = Pattern.compile("versionCode=(\\d+)").matcher(shell("dumpsys package " + PKG + " | grep versionCode"));
        return m.find() ? Long.parseLong(m.group(1)) : 0;
    }

    /** Runs the full unified Home repair & verification directly over ADB without reinstalling the APK. */
    public ActivationResult repairHome(String ip) {
        try {
            connectAndAuthorize(ip);
            if (progress != null) progress.update(4, 50);
            grantPermissionsAndService();
            ActivationResult res = activateHomeAndVerify();
            if (progress != null) progress.update(5, 100);
            return res;
        } catch (Exception e) {
            return new ActivationResult(ActivationResult.ERROR, null, null, "", "", compact(e.getMessage()), false);
        }
    }

    private static String extractComponent(String line) {
        if (line == null) return "";
        Matcher m = COMPONENT_LINE.matcher(line.trim());
        while (m.find()) {
            String cand = m.group(1);
            if (cand.startsWith("http") || cand.startsWith("android.intent.")) continue;
            return cand;
        }
        return "";
    }

    private static String pkgOf(String comp) {
        if (comp == null) return "";
        int slash = comp.indexOf('/');
        return slash > 0 ? comp.substring(0, slash) : "";
    }

    private static String compact(String out) {
        if (out == null) return "";
        String s = out.replace('\r', ' ').replace('\n', ' ').trim();
        return s.length() > 300 ? s.substring(0, 300) : s;
    }

    private static void appendReason(StringBuilder sb, String part) {
        if (part == null || part.trim().isEmpty()) return;
        if (sb.length() > 0) sb.append(" · ");
        sb.append(part.trim());
    }
}
