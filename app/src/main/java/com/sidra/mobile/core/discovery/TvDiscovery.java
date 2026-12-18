package com.sidra.mobile.core.discovery;

import android.net.nsd.NsdManager;
import android.net.nsd.NsdServiceInfo;
import java.net.NetworkInterface;
import java.net.SocketException;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;

@SuppressWarnings("deprecation")
public final class TvDiscovery {
    public interface Found {
        void accept(String ip, String name);
    }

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
        for (String type : new String[]{"_androidtvremote2._tcp.", "_googlecast._tcp.", "_adb._tcp."}) {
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
        if (!closed && pending.size() < 32) {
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
                            found.accept(i.getHost().getHostAddress(), i.getServiceName());
                        }
                    } catch (SocketException ignored) {}
                    next();
                }
            });
        } catch (RuntimeException e) {
            next();
        }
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
