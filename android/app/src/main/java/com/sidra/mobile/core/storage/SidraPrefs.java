package com.sidra.mobile.core.storage;

import android.content.Context;
import android.content.SharedPreferences;
import com.sidra.mobile.data.models.CustomRemoteButton;
import java.util.ArrayList;
import java.util.List;
import org.json.JSONArray;
import org.json.JSONObject;

public final class SidraPrefs {
    private static final String DEFAULT_ACCENT = "#DCE1E9";
    private final SharedPreferences sp;

    public static final class SavedTv {
        public final String stableId;
        public final String ip;
        public final String alias;
        public final String sidraName;
        public final long lastConnectedMs;

        public SavedTv(String stableId, String ip, String alias, String sidraName, long lastConnectedMs) {
            this.stableId = stableId == null ? "" : stableId;
            this.ip = ip == null ? "" : ip;
            this.alias = alias == null ? "" : alias;
            this.sidraName = sidraName == null ? "" : sidraName;
            this.lastConnectedMs = lastConnectedMs;
        }

        public String bestLabel(boolean arabic) {
            if (!alias.isEmpty()) return alias;
            if (!sidraName.isEmpty()) return sidraName;
            return arabic ? "تلفزيون سِدرة" : "Sidra TV";
        }
    }

    public SidraPrefs(Context ctx) {
        // Use MainActivity prefs file so existing paired TVs & auth tokens are preserved seamlessly.
        this.sp = ctx.getApplicationContext().getSharedPreferences("MainActivity", Context.MODE_PRIVATE);
    }

    public String getSavedTvIp() { return sp.getString("tv", ""); }
    public void setSavedTvIp(String ip) {
        String clean = ip == null ? "" : ip.trim();
        sp.edit().putString("tv", clean).apply();
        if (!clean.isEmpty()) upsertSavedTv("", clean, null, null);
    }

    public String getSavedTvName(String ip) {
        if (ip == null || ip.isEmpty()) return "";
        String alias = sp.getString("tv_alias." + ip, "");
        if (!alias.isEmpty()) return alias;
        return sp.getString("tv_name." + ip, "");
    }

    public void setSavedTvName(String ip, String name) {
        if (ip == null || ip.isEmpty()) return;
        String clean = name == null ? "" : name.trim();
        sp.edit().putString("tv_name." + ip, clean).putString("tv_alias." + ip, clean).apply();
        upsertSavedTv("", ip, clean, null);
    }

    public String getDeviceAlias(String stableId, String ip) {
        if (stableId != null && !stableId.isEmpty()) {
            String byId = sp.getString("tv_alias_id." + stableId, "");
            if (!byId.isEmpty()) return byId;
        }
        if (ip != null && !ip.isEmpty()) {
            String byIp = sp.getString("tv_alias." + ip, "");
            if (!byIp.isEmpty()) return byIp;
            return sp.getString("tv_name." + ip, "");
        }
        return "";
    }

    public void setDeviceAlias(String stableId, String ip, String alias) {
        String clean = alias == null ? "" : alias.trim();
        SharedPreferences.Editor ed = sp.edit();
        if (stableId != null && !stableId.isEmpty()) ed.putString("tv_alias_id." + stableId, clean);
        if (ip != null && !ip.isEmpty()) ed.putString("tv_alias." + ip, clean).putString("tv_name." + ip, clean);
        ed.apply();
        if (ip != null && !ip.isEmpty()) upsertSavedTv(stableId, ip, clean, null);
    }

    public void setAuthenticatedSidraName(String stableId, String ip, String sidraName) {
        String clean = sidraName == null ? "" : sidraName.trim();
        if (ip != null && !ip.isEmpty() && !clean.isEmpty()) {
            sp.edit().putString("tv_sidra_name." + ip, clean).apply();
            upsertSavedTv(stableId, ip, null, clean);
        }
    }

    public String getAuthenticatedSidraName(String ip) {
        if (ip == null || ip.isEmpty()) return "";
        return sp.getString("tv_sidra_name." + ip, "");
    }

    public List<SavedTv> getSavedTvs() {
        List<SavedTv> out = new ArrayList<>();
        String raw = sp.getString("saved_tvs_v9", "");
        if (!raw.isEmpty()) {
            try {
                JSONArray arr = new JSONArray(raw);
                for (int i = 0; i < arr.length(); i++) {
                    JSONObject o = arr.getJSONObject(i);
                    String ip = o.optString("ip", "");
                    if (ip.isEmpty()) continue;
                    out.add(new SavedTv(
                        o.optString("id", "ip:" + ip),
                        ip,
                        o.optString("alias", ""),
                        o.optString("sidra_name", ""),
                        o.optLong("last_ms", 0L)
                    ));
                }
            } catch (Exception ignored) {}
        }
        // Migrate legacy single saved TV if list is empty
        String legacyIp = getSavedTvIp();
        if (out.isEmpty() && !legacyIp.isEmpty()) {
            out.add(new SavedTv("ip:" + legacyIp, legacyIp, getSavedTvName(legacyIp), "", System.currentTimeMillis()));
        }
        return out;
    }

    public void upsertSavedTv(String stableId, String ip, String aliasUpdate, String sidraNameUpdate) {
        if (ip == null || ip.trim().isEmpty()) return;
        String cleanIp = ip.trim();
        String sid = (stableId == null || stableId.trim().isEmpty()) ? ("ip:" + cleanIp) : stableId.trim();
        List<SavedTv> list = getSavedTvs();
        List<SavedTv> next = new ArrayList<>();
        String alias = aliasUpdate != null ? aliasUpdate.trim() : getDeviceAlias(sid, cleanIp);
        String sname = sidraNameUpdate != null ? sidraNameUpdate.trim() : getAuthenticatedSidraName(cleanIp);
        for (SavedTv t : list) {
            if (cleanIp.equals(t.ip) || (!sid.startsWith("ip:") && sid.equals(t.stableId))) {
                if (alias.isEmpty()) alias = t.alias;
                if (sname.isEmpty()) sname = t.sidraName;
                if (sid.startsWith("ip:") && !t.stableId.startsWith("ip:")) sid = t.stableId;
            } else {
                next.add(t);
            }
        }
        next.add(0, new SavedTv(sid, cleanIp, alias, sname, System.currentTimeMillis()));
        while (next.size() > 8) next.remove(next.size() - 1);
        saveTvList(next);
    }

    public void removeSavedTv(String ip) {
        if (ip == null || ip.isEmpty()) return;
        List<SavedTv> list = getSavedTvs();
        List<SavedTv> next = new ArrayList<>();
        for (SavedTv t : list) {
            if (!ip.equals(t.ip)) next.add(t);
        }
        saveTvList(next);
        clearAuth(ip);
        if (ip.equals(getSavedTvIp())) {
            sp.edit().putString("tv", next.isEmpty() ? "" : next.get(0).ip).apply();
        }
    }

    private void saveTvList(List<SavedTv> list) {
        JSONArray arr = new JSONArray();
        for (SavedTv t : list) {
            try {
                JSONObject o = new JSONObject();
                o.put("id", t.stableId);
                o.put("ip", t.ip);
                o.put("alias", t.alias);
                o.put("sidra_name", t.sidraName);
                o.put("last_ms", t.lastConnectedMs);
                arr.put(o);
            } catch (Exception ignored) {}
        }
        sp.edit().putString("saved_tvs_v9", arr.toString()).apply();
    }

    public String getAuthToken(String ip) { return sp.getString("auth." + ip, ""); }
    public void setAuthToken(String ip, String token) {
        sp.edit().putString("auth." + ip, token).putString("tv", ip).apply();
        upsertSavedTv("", ip, null, null);
    }
    public void clearAuth(String ip) {
        sp.edit().remove("auth." + ip).apply();
    }

    public String getAccentHex() {
        String hex = sp.getString("mobile.accent", DEFAULT_ACCENT);
        return (hex != null && hex.matches("#[0-9a-fA-F]{6}")) ? hex.toUpperCase() : DEFAULT_ACCENT;
    }
    public void setAccentHex(String hex) {
        if (hex != null && hex.matches("#[0-9a-fA-F]{6}")) {
            sp.edit().putString("mobile.accent", hex.toUpperCase()).apply();
        }
    }

    public boolean isArabic() { return !"en".equals(sp.getString("mobile.lang", "ar")); }
    public void setArabic(boolean ar) { sp.edit().putString("mobile.lang", ar ? "ar" : "en").apply(); }

    public boolean isReduceMotion() { return sp.getBoolean("mobile.reduce_motion", false); }
    public void setReduceMotion(boolean v) { sp.edit().putBoolean("mobile.reduce_motion", v).apply(); }

    public boolean isGlassBlurEnabled() { return sp.getBoolean("mobile.glass_blur", true); }
    public void setGlassBlurEnabled(boolean v) { sp.edit().putBoolean("mobile.glass_blur", v).apply(); }

    public boolean isHapticsEnabled() { return sp.getBoolean("mobile.haptics", true); }
    public void setHapticsEnabled(boolean v) { sp.edit().putBoolean("mobile.haptics", v).apply(); }

    public String getSenderName() { return sp.getString("mobile.who", ""); }
    public void setSenderName(String who) { sp.edit().putString("mobile.who", who == null ? "" : who).apply(); }

    public List<CustomRemoteButton> getCustomButtons(String ip) {
        String key = "custom_btns_" + (ip == null || ip.isEmpty() ? "default" : ip);
        String raw = sp.getString(key, null);
        if (raw != null) {
            try {
                JSONArray arr = new JSONArray(raw);
                List<CustomRemoteButton> out = new ArrayList<>();
                for (int i = 0; i < arr.length(); i++) {
                    out.add(CustomRemoteButton.fromJson(arr.getJSONObject(i)));
                }
                return out;
            } catch (Exception ignored) {}
        }
        return CustomRemoteButton.defaults();
    }

    public void saveCustomButtons(String ip, List<CustomRemoteButton> list) {
        String key = "custom_btns_" + (ip == null || ip.isEmpty() ? "default" : ip);
        JSONArray arr = new JSONArray();
        for (CustomRemoteButton b : list) {
            try { arr.put(b.toJson()); } catch (Exception ignored) {}
        }
        sp.edit().putString(key, arr.toString()).apply();
    }

    public String getStudioDraft() { return sp.getString("studio_draft_v7", ""); }
    public void setStudioDraft(String json) { sp.edit().putString("studio_draft_v7", json == null ? "" : json).apply(); }
    public void clearStudioDraft() { sp.edit().remove("studio_draft_v7").apply(); }
}
