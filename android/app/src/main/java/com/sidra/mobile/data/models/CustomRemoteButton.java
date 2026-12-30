package com.sidra.mobile.data.models;

import java.util.ArrayList;
import java.util.List;
import org.json.JSONException;
import org.json.JSONObject;

public final class CustomRemoteButton {
    public final String id;
    public final String labelAr;
    public final String labelEn;
    public final String kind; // "sidra", "app", "radio"
    public final String target;
    public final String icon;

    public CustomRemoteButton(String id, String labelAr, String labelEn, String kind, String target, String icon) {
        this.id = id;
        this.labelAr = labelAr;
        this.labelEn = labelEn;
        this.kind = kind;
        this.target = target;
        this.icon = icon;
    }

    public String label(boolean ar) { return ar ? labelAr : labelEn; }

    public JSONObject toJson() throws JSONException {
        return new JSONObject()
            .put("id", id).put("labelAr", labelAr).put("labelEn", labelEn)
            .put("kind", kind).put("target", target).put("icon", icon);
    }

    public static CustomRemoteButton fromJson(JSONObject j) {
        return new CustomRemoteButton(
            j.optString("id", ""),
            j.optString("labelAr", ""),
            j.optString("labelEn", ""),
            j.optString("kind", "sidra"),
            j.optString("target", ""),
            j.optString("icon", "sparkle")
        );
    }

    public static List<CustomRemoteButton> defaults() {
        List<CustomRemoteButton> l = new ArrayList<>();
        l.add(new CustomRemoteButton("c_mushaf", "المصحف", "Mushaf", "sidra", "mushaf", "book_open_text"));
        l.add(new CustomRemoteButton("c_saver", "شاشة التوقف", "Screen Saver", "sidra", "saver", "moon_stars"));
        l.add(new CustomRemoteButton("c_sources", "المصادر HDMI", "HDMI Sources", "sidra", "sources", "television"));
        l.add(new CustomRemoteButton("c_stop", "إيقاف الصوت", "Stop Audio", "sidra", "stop", "stop_fill"));
        return l;
    }
}
