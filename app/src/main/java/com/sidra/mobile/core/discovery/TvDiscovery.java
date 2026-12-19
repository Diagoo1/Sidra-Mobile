package com.sidra.mobile.core.discovery;

import android.net.nsd.NsdManager;
import android.net.nsd.NsdServiceInfo;
import java.net.NetworkInterface;
import java.net.SocketException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@SuppressWarnings("deprecation")
public final class TvDiscovery {
    public interface Found {
        void accept(DeviceIdentityResolver.RawDiscoverySignal signal);
    }

    private static final String[] SERVICE_TYPES = {
        "_androidtvremote2._tcp.",
        "_googlecast._tcp.",
        "_adb._tcp."
    };

    private final NsdManager manager;
    private final Found found;
    private final List<NsdManager.DiscoveryListener> listeners = new ArrayList<>();
    private final ArrayDeque<NsdServiceInfo> pending = new ArrayDeque<>();
    private boolean resolving, closed;

    public TvDiscovery(NsdManager m, Found f) {
        this.manager = m;
        this.found = f;
    }

    public void start() {
        if (manager == null) return;
        for (String type : SERVICE_TYPES) {
            NsdManager.DiscoveryListener l = new NsdManager.DiscoveryListener() {
                public void onDiscoveryStarted(String s) {}
                public void onDiscoveryStopped(String s) {}
                public void onStartDiscoveryFailed(String s, int e) {}
                public void onStopDiscoveryFailed(String s, int e) {}
                public void onServiceLost(NsdServiceInfo i) {}
                public void onServiceFound(NsdServiceInfo i) { enqueue(i); }
            };
            try {
                manager.discoverServices(type, NsdManager.PROTOCOL_DNS_SD, l);
                listeners.add(l);
            } catch (RuntimeException ignored) {}
        }
    }

    private synchronized void enqueue(NsdServiceInfo i) {
        if (!closed && pending.size() < 48) {
            pending.add(i);
            if (!resolving) next();
        }
    }

    private synchronized void next() {
        resolving = false;
        if (closed || pending.isEmpty()) return;
        resolving = true;
        try {
            manager.resolveService(pending.remove(), new NsdManager.ResolveListener() {
                public void onResolveFailed(NsdServiceInfo i, int e) { next(); }
                public void onServiceResolved(NsdServiceInfo i) {
                    try {
                        if (i.getHost() != null && NetworkInterface.getByInetAddress(i.getHost()) == null) {
                            Map<String, byte[]> attrs = i.getAttributes();
                            String fn = attr(attrs, "fn");
                            String md = attr(attrs, "md");
                            String mfg = attr(attrs, "mf");
                            if (mfg.isEmpty()) mfg = attr(attrs, "manufacturer");
                            String id = attr(attrs, "id");
                            if (id.isEmpty()) id = attr(attrs, "bt");
                            if (id.isEmpty()) id = attr(attrs, "deviceid");
                            String ip = i.getHost().getHostAddress();
                            String proto = i.getServiceType() == null ? "" : i.getServiceType();
                            String rawName = i.getServiceName() == null ? "" : i.getServiceName();
                            found.accept(new DeviceIdentityResolver.RawDiscoverySignal(
                                ip, i.getPort(), proto, rawName, fn, mfg, md, id
                            ));
                        }
                    } catch (SocketException ignored) {}
                    next();
                }
            });
        } catch (RuntimeException e) {
            next();
        }
    }

    private static String attr(Map<String, byte[]> map, String key) {
        if (map == null || key == null) return "";
        byte[] b = map.get(key);
        if (b == null || b.length == 0) return "";
        return new String(b, StandardCharsets.UTF_8).trim();
    }

    public synchronized void stop() {
        closed = true;
        if (manager != null) {
            for (NsdManager.DiscoveryListener l : listeners) {
                try { manager.stopServiceDiscovery(l); } catch (RuntimeException ignored) {}
            }
        }
        listeners.clear();
    }
}
