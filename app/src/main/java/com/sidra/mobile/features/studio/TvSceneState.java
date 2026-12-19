package com.sidra.mobile.features.studio;

import android.graphics.Bitmap;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.json.JSONArray;
import org.json.JSONObject;

/**
 * Unified TV Scene State shared by:
 * 1. HomeScreen miniature 16:9 TV preview
 * 2. CardStudioView interactive 16:9 TV editor
 * 3. FloatingCardsScreen 16:9 TV overlay preview stage
 *
 * Parses both /api/home_live (scene_snapshot_v=2) and /api/design responses identically.
 */
public final class TvSceneState {
    public static final class PrayerSlot {
        public String ar, en, timeAr, timeEn;
    }

    public static final class DockTile {
        public String pkg, name;
        public boolean isAddons;
    }

    public final List<PrayerSlot> livePrayers = new ArrayList<>();
    public final List<DockTile> liveDockApps = new ArrayList<>();
    public final Map<String, Bitmap> dockBitmaps = new HashMap<>();
    public final Map<String, Integer> dockTileTints = new HashMap<>();
    public Bitmap tvBackdrop;

    // Live TV content snapshot
    public boolean tvAr = true;
    public String liveClockAr = "٩:٤٣", liveClockEn = "9:43", liveAmPmAr = "ص", liveAmPmEn = "AM";
    public String liveGreetingAr = "صباح الخير", liveGreetingEn = "Good Morning";
    public String liveDateAr = "السبت، ١٩ ديسمبر – ١٠ رجب ١٤٤٨ هـ", liveDateEn = "Sat, 19 Dec – 10 Rajab 1448 AH";
    public String livePrayerRemAr = "الظهر بعد ٢ س و ٣٦ د", livePrayerRemEn = "Dhuhr in 2h 36m";
    public String liveReadingLabel = "";
    public int nextPrayerSlot = 1;
    public int mushafPage = 1;
    public String liveVerseText = "﴿وَلِرَبِّكَ فَاصْبِرْ﴾", liveVerseRef = "سورة المدثر · ٧";
    public String liveAdhkarPeriodAr = "أذكار الصباح", liveAdhkarPeriodEn = "Morning Adhkar";
    public String liveAdhkarWhenAr = "حتى الضحى", liveAdhkarWhenEn = "Until Duha";
    public String liveAdhkarText = "اللَّهُ لَا إِلَٰهَ إِلَّا هُوَ الْحَيُّ الْقَيُّومُ لَا تَأْخُذُهُ سِنَةٌ وَلَا نَوْمٌ لَهُ مَا فِي السَّمَاوَاتِ وَمَا فِي الْأَرْضِ";
    public String liveAdhkarSource = "سورة البقرة · ٢٥٥";
    public String liveAdhkarCount = "";
    public String liveWeatherDesc = "صافي", livePlaceAr = "مكة المكرمة", livePlaceEn = "Makkah";
    public String liveTempStrAr = "", liveRamLabelAr = "", liveDiskLabelAr = "";
    public int liveTemp = 25, liveHi = 32, liveLo = 20;
    public float ramUsedGb = 1.0f, ramTotalGb = 1.9f, diskUsedGb = 0.8f, diskTotalGb = 5.8f;

    // Layout & visual design settings (1:1 with PhoneDesign.java)
    public boolean depthMode = false;
    public boolean customStudio = false;
    public boolean showPrayer = true, showVerse = true, showAdhkar = true, showWeather = true, showDevice = true;
    public boolean showClock = true, showDate = true, showGreeting = true, showDock = true;
    public boolean glassBlur = true;
    public int cardsOrder = 0;
    public int dockCount = 0;
    public int clockSizePct = 100;
    public int depthSize = 100, depthDx = 0, depthDy = 0;
    public String clockStyle = "digital";
    public String tiles = "m";
    public String tvTheme = "gold";
    public String depthCards = "prayer,verse";
    public TvLayoutEngine.StudioGrid studioGrid = TvLayoutEngine.StudioGrid.defaults();

    public TvSceneState() {
        seedDefaultPrayers();
    }

    public void seedDefaultPrayers() {
        if (!livePrayers.isEmpty()) return;
        String[][] defs = {
            {"الفجر", "Fajr", "٥:٢٩ ص", "5:29 AM"},
            {"الظهر", "Dhuhr", "١٢:١٩ م", "12:19 PM"},
            {"العصر", "Asr", "٣:٢٢ م", "3:22 PM"},
            {"المغرب", "Maghrib", "٥:٤٣ م", "5:43 PM"},
            {"العشاء", "Isha", "٧:١٣ م", "7:13 PM"}
        };
        for (String[] p : defs) {
            PrayerSlot s = new PrayerSlot();
            s.ar = p[0]; s.en = p[1]; s.timeAr = p[2]; s.timeEn = p[3];
            livePrayers.add(s);
        }
    }

    public void applyHomeLive(JSONObject live) {
        if (live == null) return;
        if (live.has("tv_ar")) tvAr = live.optBoolean("tv_ar", true);
        String cAr = live.optString("clock", ""), cEn = live.optString("clock_en", "");
        if (!cAr.isEmpty()) liveClockAr = cAr;
        if (!cEn.isEmpty()) liveClockEn = cEn;
        String apAr = live.optString("clock_ampm", live.optString("ampm", ""));
        String apEn = live.optString("clock_ampm_en", live.optString("ampm_en", ""));
        if (!apAr.isEmpty()) liveAmPmAr = apAr;
        if (!apEn.isEmpty()) liveAmPmEn = apEn;
        String gAr = live.optString("greeting", ""), gEn = live.optString("greeting_en", "");
        if (!gAr.isEmpty()) liveGreetingAr = gAr;
        if (!gEn.isEmpty()) liveGreetingEn = gEn;
        String gregAr = live.optString("gregorian", ""), hijAr = live.optString("hijri", "");
        if (!gregAr.isEmpty() || !hijAr.isEmpty()) liveDateAr = gregAr + (gregAr.isEmpty() || hijAr.isEmpty() ? "" : " – ") + hijAr;
        String gregEn = live.optString("gregorian_en", ""), hijEn = live.optString("hijri_en", "");
        if (!gregEn.isEmpty() || !hijEn.isEmpty()) liveDateEn = gregEn + (gregEn.isEmpty() || hijEn.isEmpty() ? "" : " – ") + hijEn;

        nextPrayerSlot = live.optInt("next_prayer_slot", nextPrayerSlot);
        String livePSum = live.optString("live_prayer_summary", "");
        String prAr = !livePSum.isEmpty() ? livePSum : live.optString("next_prayer_rem_ar", live.optString("prayer_rem", ""));
        String prEn = live.optString("next_prayer_rem_en", live.optString("prayer_rem_en", ""));
        if (!prAr.isEmpty()) livePrayerRemAr = prAr;
        if (!prEn.isEmpty()) livePrayerRemEn = prEn;

        mushafPage = live.optInt("mushaf_page", mushafPage);
        String rl = live.optString("reading_label", "");
        if (!rl.isEmpty()) liveReadingLabel = rl;
        String vt = live.optString("verse_text", live.optString("verse", ""));
        if (!vt.isEmpty()) liveVerseText = vt;
        String vr = live.optString("verse_ref", "");
        if (!vr.isEmpty()) liveVerseRef = vr;

        String adpAr = live.optString("adhkar_period_ar", live.optString("dhikr_period", ""));
        String adpEn = live.optString("adhkar_period_en", "");
        if (!adpAr.isEmpty()) liveAdhkarPeriodAr = adpAr;
        if (!adpEn.isEmpty()) liveAdhkarPeriodEn = adpEn;
        String adwAr = live.optString("adhkar_when_ar", live.optString("dhikr_when", ""));
        String adwEn = live.optString("adhkar_when_en", "");
        if (!adwAr.isEmpty()) liveAdhkarWhenAr = adwAr;
        if (!adwEn.isEmpty()) liveAdhkarWhenEn = adwEn;
        String adt = live.optString("adhkar_text", live.optString("dhikr", ""));
        if (!adt.isEmpty()) liveAdhkarText = adt;
        String ads = live.optString("adhkar_source", live.optString("dhikr_source", ""));
        if (!ads.isEmpty()) liveAdhkarSource = ads;
        String adc = live.optString("adhkar_count", "");
        if (!adc.isEmpty()) liveAdhkarCount = adc;

        JSONArray pa = live.optJSONArray("prayers");
        if (pa != null && pa.length() >= 5) {
            livePrayers.clear();
            for (int i = 0; i < 5; i++) {
                JSONObject po = pa.optJSONObject(i);
                if (po == null) continue;
                PrayerSlot ps = new PrayerSlot();
                ps.ar = po.optString("ar", "");
                ps.en = po.optString("en", ps.ar);
                ps.timeAr = po.optString("time", po.optString("time_ar", ""));
                ps.timeEn = po.optString("time_en", ps.timeAr);
                livePrayers.add(ps);
            }
        }

        JSONObject wx = live.optJSONObject("weather");
        if (wx != null) {
            liveTemp = wx.optInt("temp", liveTemp);
            liveHi = wx.optInt("hi", liveHi);
            liveLo = wx.optInt("lo", liveLo);
            String desc = wx.optString("desc", "");
            if (!desc.isEmpty()) liveWeatherDesc = desc;
            String ts = wx.optString("temp_str", "");
            if (!ts.isEmpty()) liveTempStrAr = ts;
        }
        String pAr = live.optString("place_ar", live.optString("place", ""));
        String pEn = live.optString("place_en", pAr);
        if (!pAr.isEmpty()) livePlaceAr = pAr;
        if (!pEn.isEmpty()) livePlaceEn = pEn;

        if (live.has("ram_used_mb")) ramUsedGb = live.optInt("ram_used_mb", 1024) / 1024f;
        if (live.has("ram_total_mb")) ramTotalGb = Math.max(1f, live.optInt("ram_total_mb", 1945) / 1024f);
        if (live.has("disk_used_mb")) diskUsedGb = live.optInt("disk_used_mb", 820) / 1024f;
        if (live.has("disk_total_mb")) diskTotalGb = Math.max(1f, live.optInt("disk_total_mb", 5940) / 1024f);
        String rLbl = live.optString("ram_label_ar", "");
        String dLbl = live.optString("disk_label_ar", "");
        if (!rLbl.isEmpty()) liveRamLabelAr = rLbl;
        if (!dLbl.isEmpty()) liveDiskLabelAr = dLbl;

        JSONArray dock = live.optJSONArray("dock_apps");
        if (dock == null) dock = live.optJSONArray("dock");
        if (dock != null && dock.length() > 0) {
            liveDockApps.clear();
            for (int i = 0; i < dock.length(); i++) {
                JSONObject d = dock.optJSONObject(i);
                if (d == null) continue;
                DockTile dt = new DockTile();
                dt.pkg = d.optString("pkg", d.optString("p", ""));
                dt.name = d.optString("name", d.optString("n", ""));
                dt.isAddons = d.optBoolean("is_addons", false)
                    || dt.pkg.contains("addons") || "الإضافات".equals(dt.name);
                liveDockApps.add(dt);
            }
        }
        if (live.has("tiles")) tiles = live.optString("tiles", tiles);
        if (live.has("dock_count")) dockCount = live.optInt("dock_count", dockCount);
        if (live.has("theme")) tvTheme = live.optString("theme", tvTheme);
        if (live.has("depth_cards")) depthCards = live.optString("depth_cards", depthCards);
        if (live.has("depth_home")) depthMode = !live.optString("depth_home", "").isEmpty();
        if (live.has("home_clock")) clockStyle = live.optString("home_clock", clockStyle);
        if (live.has("home_clock_size")) {
            try { clockSizePct = Integer.parseInt(live.optString("home_clock_size", "100")); } catch (Exception ignored) {}
        }
        if (live.has("glass_blur")) glassBlur = !"0".equals(live.optString("glass_blur", "1"));
        if (live.has("cards_order")) {
            try { cardsOrder = Integer.parseInt(live.optString("cards_order", "0")) & 3; } catch (Exception ignored) {}
        }
        String sh = live.optString(depthMode ? "studio_depth" : "studio_home", "");
        customStudio = !sh.isEmpty();
        if (customStudio) studioGrid = TvLayoutEngine.StudioGrid.read(sh);
    }

    public void applyDesignValues(JSONObject vals) {
        if (vals == null) return;
        depthMode = !vals.optString("depth_home", "").isEmpty();
        showPrayer = !"0".equals(vals.optString("show_prayer", "1"));
        showVerse = !"0".equals(vals.optString("show_verse", "1"));
        showAdhkar = !"0".equals(vals.optString("show_adhkar", "1"));
        showWeather = !"0".equals(vals.optString("show_weather", "1"));
        showDevice = !"0".equals(vals.optString("show_device", "1"));
        showClock = !"0".equals(vals.optString("show_clock", "1"));
        showDate = !"0".equals(vals.optString("show_date", "1"));
        showGreeting = !"0".equals(vals.optString("show_greeting", "1"));
        showDock = !"0".equals(vals.optString("show_dock", "1"));
        glassBlur = !"0".equals(vals.optString("glass_blur", "1"));
        try { cardsOrder = Integer.parseInt(vals.optString("cards_order", "0")) & 3; } catch (Exception ignored) {}
        try { dockCount = Integer.parseInt(vals.optString("dock_count", "0")); } catch (Exception ignored) {}
        try { clockSizePct = Integer.parseInt(vals.optString("home_clock_size", vals.optString("clock_size", "100"))); } catch (Exception ignored) {}
        try { depthSize = Integer.parseInt(vals.optString("depth_home_size", vals.optString("depth_size", "100"))); } catch (Exception ignored) {}
        try { depthDx = Integer.parseInt(vals.optString("depth_home_dx", vals.optString("depth_dx", "0"))); } catch (Exception ignored) {}
        try { depthDy = Integer.parseInt(vals.optString("depth_home_dy", vals.optString("depth_dy", "0"))); } catch (Exception ignored) {}
        clockStyle = vals.optString("home_clock", vals.optString("clock_style", "digital"));
        tiles = vals.optString("tiles", "m");
        tvTheme = vals.optString("theme", "gold");
        depthCards = vals.optString("depth_cards", "prayer,verse");
        String sk = depthMode ? vals.optString("studio_depth", "") : vals.optString("studio_home", "");
        customStudio = !sk.isEmpty();
        studioGrid = customStudio ? TvLayoutEngine.StudioGrid.read(sk) : TvLayoutEngine.StudioGrid.defaults();
    }

    public static int sampleDominantTileTint(Bitmap bmp) {
        if (bmp == null || bmp.isRecycled()) return 0x99424A56;
        int w = bmp.getWidth(), h = bmp.getHeight();
        if (w <= 0 || h <= 0) return 0x99424A56;
        long rSum = 0, gSum = 0, bSum = 0, cnt = 0;
        int stepX = Math.max(1, w / 8), stepY = Math.max(1, h / 8);
        for (int y = stepY; y < h - stepY; y += stepY) {
            for (int x = stepX; x < w - stepX; x += stepX) {
                int px = bmp.getPixel(x, y);
                int a = (px >>> 24) & 0xFF;
                if (a < 140) continue;
                int r = (px >>> 16) & 0xFF, g = (px >>> 8) & 0xFF, b = px & 0xFF;
                if (r > 235 && g > 235 && b > 235) continue;
                if (r < 22 && g < 22 && b < 22) continue;
                rSum += r; gSum += g; bSum += b; cnt++;
            }
        }
        if (cnt == 0) return 0x994A545E;
        int r = (int) Math.min(200, Math.max(46, (rSum / cnt) * 0.72f));
        int g = (int) Math.min(200, Math.max(46, (gSum / cnt) * 0.72f));
        int b = (int) Math.min(200, Math.max(46, (bSum / cnt) * 0.72f));
        return (0x99 << 24) | (r << 16) | (g << 8) | b;
    }

    public static String toArabicDigits(String s) {
        if (s == null || s.isEmpty()) return "";
        StringBuilder sb = new StringBuilder(s.length());
        for (int i = 0; i < s.length(); i++) {
            char ch = s.charAt(i);
            if (ch >= '0' && ch <= '9') sb.append((char) ('\u0660' + (ch - '0')));
            else sb.append(ch);
        }
        return sb.toString();
    }
}
