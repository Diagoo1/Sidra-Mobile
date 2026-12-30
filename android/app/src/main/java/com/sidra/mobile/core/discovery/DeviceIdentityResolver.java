package com.sidra.mobile.core.discovery;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * Pure-Java centralized TV discovery identity & deduplication resolver.
 * Never exposes raw Cast UUID suffixes or ADB serials as primary consumer-facing names.
 */
public final class DeviceIdentityResolver {

    public enum CompatibilityState {
        UNVERIFIED_LAN,
        CHECKING,
        SIDRA_COMPATIBLE,
        SIDRA_NEEDS_UPDATE,
        SIDRA_NOT_INSTALLED,
        OFFLINE
    }

    public static final class RawDiscoverySignal {
        public final String ip;
        public final int port;
        public final String protocol;
        public final String rawServiceName;
        public final String advertisedFriendlyName;
        public final String verifiedManufacturer;
        public final String verifiedModel;
        public final String stableHardwareId;

        public RawDiscoverySignal(String ip, int port, String protocol, String rawServiceName,
                                  String advertisedFriendlyName, String verifiedManufacturer,
                                  String verifiedModel, String stableHardwareId) {
            this.ip = safe(ip);
            this.port = port;
            this.protocol = safe(protocol);
            this.rawServiceName = safe(rawServiceName);
            this.advertisedFriendlyName = safe(advertisedFriendlyName);
            this.verifiedManufacturer = safe(verifiedManufacturer);
            this.verifiedModel = safe(verifiedModel);
            this.stableHardwareId = safe(stableHardwareId);
        }
    }

    public static final class DeviceRecord {
        public final String stableId;
        public String ip;
        public String userAlias = "";
        public String authenticatedSidraName = "";
        public String advertisedFriendlyName = "";
        public String verifiedManufacturer = "";
        public String verifiedModel = "";
        public final Set<String> rawServiceNames = new LinkedHashSet<>();
        public final Set<String> protocols = new LinkedHashSet<>();
        public CompatibilityState compatibility = CompatibilityState.UNVERIFIED_LAN;
        public String sidraVersion = "";
        public long lastSeenMs = System.currentTimeMillis();

        public DeviceRecord(String stableId, String ip) {
            this.stableId = safe(stableId);
            this.ip = safe(ip);
        }

        public String bestSanitizedServiceName() {
            for (String raw : rawServiceNames) {
                String cleaned = sanitizeServiceName(raw);
                if (!cleaned.isEmpty()) return cleaned;
            }
            return "";
        }

        public String displayName(boolean arabic) {
            return resolveDisplayName(
                userAlias,
                authenticatedSidraName,
                advertisedFriendlyName,
                verifiedManufacturer,
                verifiedModel,
                bestSanitizedServiceName(),
                arabic
            );
        }

        public String subtitle(boolean arabic) {
            List<String> parts = new ArrayList<>();
            if (!ip.isEmpty()) parts.add("\u2068" + ip + "\u2069");
            if (compatibility == CompatibilityState.SIDRA_COMPATIBLE) {
                parts.add(arabic ? "سِدرة جاهزة" : "Sidra Ready");
            } else if (compatibility == CompatibilityState.SIDRA_NOT_INSTALLED) {
                parts.add(arabic ? "جاهز لتثبيت سِدرة" : "Ready to Install Sidra");
            } else if (compatibility == CompatibilityState.SIDRA_NEEDS_UPDATE) {
                parts.add(arabic ? "يتطلب تحديث سِدرة" : "Sidra Update Needed");
            } else if (compatibility == CompatibilityState.OFFLINE) {
                parts.add(arabic ? "غير متصل" : "Offline");
            } else {
                parts.add(arabic ? "جهاز على الشبكة" : "Discovered on Wi-Fi");
            }
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < parts.size(); i++) {
                if (i > 0) sb.append(" · ");
                sb.append(parts.get(i));
            }
            return sb.toString();
        }
    }

    private static final Set<String> UPPERCASE_TOKENS = new HashSet<>(Arrays.asList(
        "TV", "HD", "4K", "8K", "UHD", "FHD", "OLED", "QLED", "LED", "LCD",
        "LG", "TCL", "JBL", "ONN", "MI", "OS", "AI", "HDMI", "HDR", "AVR", "PRO"
    ));

    private static final Pattern TRAILING_HEX_UUID = Pattern.compile(
        "(?i)[-_ .]([0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}|[0-9a-f]{12,64})$"
    );
    private static final Pattern RAW_ADB_SERIAL = Pattern.compile("(?i)^adb[-_ ][0-9a-zA-Z]{6,}.*$");
    private static final Pattern RAW_MAC = Pattern.compile("(?i)^([0-9a-f]{2}[:\\-]){5}[0-9a-f]{2}$");
    private static final Pattern RAW_HEX_ONLY = Pattern.compile("(?i)^[0-9a-f]{8,}$");
    private static final Pattern RAW_IPV4 = Pattern.compile("^\\d{1,3}(\\.\\d{1,3}){3}$");
    private static final Pattern TECHNICAL_PREFIX = Pattern.compile(
        "(?i)^(_googlecast|_androidtvremote2?|_adb|cast-|android-[0-9a-f]{8,}).*$"
    );

    private final Map<String, DeviceRecord> byStableId = new LinkedHashMap<>();

    public synchronized DeviceRecord ingest(RawDiscoverySignal signal, String savedAlias, String savedSidraName) {
        if (signal == null || signal.ip.isEmpty()) return null;

        DeviceRecord existing = findMatch(signal);
        if (existing == null) {
            String key = computeStableId(signal);
            existing = new DeviceRecord(key, signal.ip);
            byStableId.put(key, existing);
        } else {
            if (!signal.ip.isEmpty()) existing.ip = signal.ip;
            // Upgrade stable key if we previously only had an IP-based key and now received a real hardware ID.
            if (existing.stableId.startsWith("ip:") && !signal.stableHardwareId.isEmpty()) {
                String upgradedKey = "hw:" + signal.stableHardwareId.toLowerCase(Locale.ROOT);
                if (!byStableId.containsKey(upgradedKey)) {
                    DeviceRecord upgraded = new DeviceRecord(upgradedKey, existing.ip);
                    upgraded.userAlias = existing.userAlias;
                    upgraded.authenticatedSidraName = existing.authenticatedSidraName;
                    upgraded.advertisedFriendlyName = existing.advertisedFriendlyName;
                    upgraded.verifiedManufacturer = existing.verifiedManufacturer;
                    upgraded.verifiedModel = existing.verifiedModel;
                    upgraded.rawServiceNames.addAll(existing.rawServiceNames);
                    upgraded.protocols.addAll(existing.protocols);
                    upgraded.compatibility = existing.compatibility;
                    upgraded.sidraVersion = existing.sidraVersion;
                    byStableId.remove(existing.stableId);
                    byStableId.put(upgradedKey, upgraded);
                    existing = upgraded;
                }
            }
        }

        existing.lastSeenMs = System.currentTimeMillis();
        if (!signal.protocol.isEmpty()) existing.protocols.add(signal.protocol);
        if (!signal.rawServiceName.isEmpty()) existing.rawServiceNames.add(signal.rawServiceName);

        String cleanFn = cleanFriendlyCandidate(signal.advertisedFriendlyName);
        if (!cleanFn.isEmpty() && existing.advertisedFriendlyName.isEmpty()) {
            existing.advertisedFriendlyName = cleanFn;
        }
        String cleanMfg = cleanFriendlyCandidate(signal.verifiedManufacturer);
        if (!cleanMfg.isEmpty() && existing.verifiedManufacturer.isEmpty()) {
            existing.verifiedManufacturer = cleanMfg;
        }
        String cleanModel = cleanFriendlyCandidate(signal.verifiedModel);
        if (!cleanModel.isEmpty() && existing.verifiedModel.isEmpty()) {
            existing.verifiedModel = cleanModel;
        }
        if (savedAlias != null && !savedAlias.trim().isEmpty()) {
            existing.userAlias = savedAlias.trim();
        }
        if (savedSidraName != null && !savedSidraName.trim().isEmpty()) {
            existing.authenticatedSidraName = savedSidraName.trim();
        }
        return existing;
    }

    public synchronized void clear() {
        byStableId.clear();
    }

    public synchronized List<DeviceRecord> list() {
        return new ArrayList<>(byStableId.values());
    }

    public synchronized DeviceRecord findByIp(String ip) {
        String target = safe(ip);
        for (DeviceRecord r : byStableId.values()) {
            if (target.equals(r.ip)) return r;
        }
        return null;
    }

    private DeviceRecord findMatch(RawDiscoverySignal signal) {
        if (!signal.stableHardwareId.isEmpty()) {
            DeviceRecord byHw = byStableId.get("hw:" + signal.stableHardwareId.toLowerCase(Locale.ROOT));
            if (byHw != null) return byHw;
        }
        for (DeviceRecord r : byStableId.values()) {
            if (!signal.ip.isEmpty() && signal.ip.equals(r.ip)) return r;
        }
        return null;
    }

    private static String computeStableId(RawDiscoverySignal s) {
        if (!s.stableHardwareId.isEmpty()) {
            return "hw:" + s.stableHardwareId.toLowerCase(Locale.ROOT);
        }
        return "ip:" + s.ip;
    }

    /**
     * Strict 6-tier consumer display name priority:
     * 1. User-defined device alias
     * 2. Authenticated Sidra TV name
     * 3. Advertised friendly name (mDNS TXT fn)
     * 4. Verified manufacturer + model (never invented)
     * 5. Sanitized discovery service name
     * 6. Localized generic device name
     */
    public static String resolveDisplayName(
            String userAlias,
            String authenticatedSidraName,
            String advertisedFriendlyName,
            String verifiedManufacturer,
            String verifiedModel,
            String rawOrSanitizedServiceName,
            boolean arabic) {
        // 1. User-defined device alias
        String t1 = safe(userAlias);
        if (!t1.isEmpty()) return t1;

        // 2. Authenticated Sidra device name
        String t2 = cleanFriendlyCandidate(authenticatedSidraName);
        if (!t2.isEmpty()) return t2;

        // 3. Advertised friendly name (TXT fn)
        String t3 = cleanFriendlyCandidate(advertisedFriendlyName);
        if (!t3.isEmpty()) return t3;

        // 4. Verified manufacturer + model (only when explicitly verified)
        String mfg = cleanFriendlyCandidate(verifiedManufacturer);
        String mdl = cleanFriendlyCandidate(verifiedModel);
        if (!mfg.isEmpty() && !mdl.isEmpty()) {
            if (mdl.toLowerCase(Locale.ROOT).startsWith(mfg.toLowerCase(Locale.ROOT))) {
                return mdl;
            }
            return mfg + " " + mdl;
        }
        if (!mdl.isEmpty()) return mdl;
        if (!mfg.isEmpty()) return mfg + " TV";

        // 5. Sanitized discovery service name
        String t5 = sanitizeServiceName(rawOrSanitizedServiceName);
        if (!t5.isEmpty()) return t5;

        // 6. Localized generic device name
        return arabic ? "تلفزيون Android" : "Android TV";
    }

    /**
     * Cleans an already-friendly candidate (like mDNS TXT `fn` or `md`) while rejecting
     * raw ADB serials, MACs, IPs, or opaque hashes.
     */
    public static String cleanFriendlyCandidate(String candidate) {
        String s = safe(candidate);
        if (s.isEmpty()) return "";
        if (isOpaqueTechnicalId(s)) return "";
        // Strip trailing UUID suffix if a device stuffed it into fn/md.
        s = TRAILING_HEX_UUID.matcher(s).replaceFirst("").trim();
        if (s.isEmpty() || isOpaqueTechnicalId(s)) return "";
        return s.replaceAll("\\s+", " ");
    }

    /**
     * Sanitizes raw mDNS / Cast / ADB service names into clean consumer-facing titles.
     * Examples:
     *   "JAWWY-TV-2.0-84790ef5e1705f7a8205f4fd63f6f659" -> "Jawwy TV 2.0"
     *   "Smart-TV-Pro-8d7a45b996ee3bedfbb85d31ed4432cb"  -> "Smart TV Pro"
     *   "adb-205A8F14338D"                               -> "" (triggers localized generic fallback)
     */
    public static String sanitizeServiceName(String raw) {
        String s = safe(raw);
        if (s.isEmpty()) return "";

        // Reject raw ADB serials, MACs, IPs, bare hashes, or protocol-only strings immediately.
        if (isOpaqueTechnicalId(s)) return "";

        // Strip trailing Cast/UUID hex suffixes (repeat once in case of double suffix).
        String stripped = TRAILING_HEX_UUID.matcher(s).replaceFirst("").trim();
        stripped = TRAILING_HEX_UUID.matcher(stripped).replaceFirst("").trim();
        if (stripped.isEmpty() || isOpaqueTechnicalId(stripped)) return "";

        // Replace delimiters with spaces, preserving decimal version numbers like "2.0".
        stripped = stripped.replace('_', ' ').replace('-', ' ');
        stripped = stripped.replaceAll("\\s+", " ").trim();
        if (stripped.isEmpty() || isOpaqueTechnicalId(stripped)) return "";

        String[] words = stripped.split(" ");
        StringBuilder out = new StringBuilder();
        int meaningfulTokens = 0;
        for (String w : words) {
            if (w.isEmpty()) continue;
            // Drop stray long hex tokens embedded anywhere.
            if (RAW_HEX_ONLY.matcher(w).matches() && w.length() >= 8) continue;
            if (out.length() > 0) out.append(' ');
            out.append(formatToken(w));
            meaningfulTokens++;
        }
        String result = out.toString().trim();
        if (meaningfulTokens == 0 || result.length() < 2 || isOpaqueTechnicalId(result)) {
            return "";
        }
        return result;
    }

    private static String formatToken(String token) {
        String upper = token.toUpperCase(Locale.ROOT);
        if ("PRO".equals(upper)) return "Pro";
        if (UPPERCASE_TOKENS.contains(upper)) return upper;
        // Preserve numbers / versions like "2.0" or "4K"
        if (token.matches("^[0-9]+(\\.[0-9]+)*$")) return token;
        // Preserve mixed-case brand tokens (e.g. "GoogleTV", "MiBox", "AndroidTV")
        boolean hasLower = false, hasUpper = false;
        for (int i = 0; i < token.length(); i++) {
            char ch = token.charAt(i);
            if (Character.isLowerCase(ch)) hasLower = true;
            if (Character.isUpperCase(ch)) hasUpper = true;
        }
        if (hasLower && hasUpper) return token;
        // Normalize ALL-CAPS or all-lower words into clean Title Case.
        String lower = token.toLowerCase(Locale.ROOT);
        return Character.toUpperCase(lower.charAt(0)) + lower.substring(1);
    }

    private static boolean isOpaqueTechnicalId(String s) {
        if (RAW_ADB_SERIAL.matcher(s).matches()) return true;
        if (RAW_MAC.matcher(s).matches()) return true;
        if (RAW_HEX_ONLY.matcher(s).matches()) return true;
        if (RAW_IPV4.matcher(s).matches()) return true;
        if (TECHNICAL_PREFIX.matcher(s).matches()) return true;
        // Reject strings with zero letters (e.g. pure digits/symbols)
        boolean hasLetter = false;
        for (int i = 0; i < s.length(); i++) {
            if (Character.isLetter(s.charAt(i))) {
                hasLetter = true;
                break;
            }
        }
        return !hasLetter;
    }

    private static String safe(String s) {
        return s == null ? "" : s.trim();
    }
}
