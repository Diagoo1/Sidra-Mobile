package com.sidra.mobile.core.storage;

import android.content.Context;
import android.content.SharedPreferences;
import com.sidra.mobile.data.models.CustomRemoteButton;
import java.util.ArrayList;
import java.util.List;
import org.json.JSONArray;

public final class SidraPrefs {
    private static final String DEFAULT_ACCENT = "#DCE1E9";
    private final SharedPreferences sp;

    public SidraPrefs(Context ctx) {
        // Use MainActivity prefs file so existing paired TVs & auth tokens are preserved seamlessly.
        this.sp = ctx.getApplicationContext().getSharedPreferences("MainActivity", Context.MODE_PRIVATE);
    }

    public String getSavedTvIp() { return sp.getString("tv", ""); }
    public void setSavedTvIp(String ip) { sp.edit().putString("tv", ip == null ? "" : ip).apply(); }

    public String getSavedTvName(String ip) {
        if (ip == null || ip.isEmpty()) return "";
        return sp.getString("tv_name." + ip, "");
    }
    public void setSavedTvName(String ip, String name) {
        if (ip == null || ip.isEmpty()) return;
        sp.edit().putString("tv_name." + ip, name == null ? "" : name.trim()).apply();
    }

    public String getAuthToken(String ip) { return sp.getString("auth." + ip, ""); }
    public void setAuthToken(String ip, String token) {
        sp.edit().putString("auth." + ip, token).putString("tv", ip).apply();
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
