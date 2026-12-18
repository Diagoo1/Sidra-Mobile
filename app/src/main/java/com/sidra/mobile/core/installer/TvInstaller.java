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
import java.util.Arrays;
import java.util.Base64;

// Only the selected TV and the bundled Sidra release. No general shell bridge.
public final class TvInstaller implements Closeable {
    public interface Progress {
        void update(int phase, int percent);
    }

    private final Socket socket = new Socket();
    private final Progress progress;
    private InputStream in;
    private OutputStream out;
    private int channel, limit;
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
        if (b.getInt() != ~command || n < 0 || n > 262144) throw new IOException();
        data = new byte[n];
        d.readFully(data);
        if (check != sum(data)) throw new IOException();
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

    private void authorize() throws Exception {
        write("CNXN", 0x01000000, 262144, "host::\0".getBytes(StandardCharsets.UTF_8));
        read();
        if (command == tag("AUTH")) {
            if (arg != 1 || data.length != 20) throw new IOException();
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
                progress.update(1, 0);
                write("AUTH", 3, 0, publicKey((RSAPublicKey) store.getCertificate(ALIAS).getPublicKey()));
                socket.setSoTimeout(90000);
                read();
            }
        }
        if (command != tag("CNXN") || local < 4096) throw new IOException();
        limit = Math.min(65536, local);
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
                if (result.size() + data.length > 32768) throw new IOException();
                result.write(data);
                write("OKAY", id, remote, EMPTY);
            } else if (command == tag("OKAY") && size > 0) {
                int pct = (int) (100 * sent / size);
                if (pct != last) { progress.update(pct == 100 ? 3 : 2, pct); last = pct; }
            } else throw new IOException();
        }
        if (sent != size) throw new IOException();
        return result.toString("UTF-8").trim();
    }

    public void install(String ip, InputStream apk, long size) throws Exception {
        socket.connect(new InetSocketAddress(ip, 5555), 6000);
        socket.setTcpNoDelay(true);
        socket.setSoTimeout(12000);
        in = socket.getInputStream();
        out = socket.getOutputStream();
        authorize();
        if (!execute("shell:pm list features", null, 0).contains("android.software.leanback")) {
            throw new IOException("Not Android TV");
        }
        progress.update(2, 0);
        String response = execute("exec:cmd package install -r -S " + size, apk, size);
        if (!response.equals("Success")) throw new IOException("install failed");
        progress.update(4, 100);
        String launched = execute("shell:am start -W -n com.sidra.tv/.MainActivity --ez sidra_pair true", null, 0);
        if (!launched.contains("Status: ok")) throw new IOException("launch failed");
        progress.update(5, 100);
    }
}
