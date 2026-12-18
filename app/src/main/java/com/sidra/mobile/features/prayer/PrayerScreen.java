package com.sidra.mobile.features.prayer;

import android.app.Dialog;
import android.content.Context;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import com.sidra.mobile.app.AppController;
import com.sidra.mobile.designsystem.SidraPageHeader;
import com.sidra.mobile.designsystem.SidraSectionHeader;
import com.sidra.mobile.designsystem.buttons.SidraGlassButton;
import com.sidra.mobile.designsystem.cards.SidraHeroCard;
import com.sidra.mobile.designsystem.controls.SidraChipGroup;
import com.sidra.mobile.designsystem.controls.SidraGlassSlider;
import com.sidra.mobile.designsystem.controls.SidraSegmentedControl;
import com.sidra.mobile.designsystem.controls.SidraSettingsRow;
import com.sidra.mobile.designsystem.dialogs.SidraBottomSheet;
import com.sidra.mobile.designsystem.glass.SidraGlassDrawable;
import com.sidra.mobile.designsystem.theme.SidraTheme;
import com.sidra.mobile.designsystem.tokens.SidraTokens;
import com.sidra.mobile.features.home.OfflineCard;
import org.json.JSONArray;
import org.json.JSONObject;

public final class PrayerScreen {
    public static View create(Context ctx, AppController app) {
        SidraTheme theme = app.theme();
        LinearLayout root = new LinearLayout(ctx);
        root.setOrientation(LinearLayout.VERTICAL);

        LinearLayout.LayoutParams hlp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        hlp.bottomMargin = SidraTokens.dp(ctx, 18);
        root.addView(new SidraPageHeader(ctx, theme, theme.t("الصلاة والأذكار", "Prayer & Adhkar"), v -> app.closeSub()), hlp);

        LinearLayout box = new LinearLayout(ctx);
        box.setOrientation(LinearLayout.VERTICAL);
        root.addView(box, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));

        app.fetchDomain("prayer", d -> {
            box.removeAllViews();
            if (d == null || d.optBoolean("offline") || d.optBoolean("auth")) {
                box.addView(OfflineCard.create(ctx, app, d != null && d.optBoolean("auth")));
                return;
            }
            // City & Location Hero + Searchable City Picker
            SidraHeroCard hero = new SidraHeroCard(ctx, theme, "mosque",
                d.optString("place", theme.t("المدينة", "City")),
                theme.t("الموقع وطريقة الحساب والأذان والإقامة والأذكار والمناسبات", "City, calculation, adhan, iqama, adhkar & occasions"));
            JSONArray cities = d.optJSONArray("cities");
            if (cities != null && cities.length() > 0) {
                SidraGlassButton pickCity = new SidraGlassButton(ctx, theme, theme.t("تغيير المدينة", "Change City"), "globe", true);
                pickCity.setOnClickListener(v -> openCityPicker(ctx, app, cities, d.optString("city", "makkah")));
                hero.addAction(pickCity, 14);
            }
            addSpaced(ctx, box, hero, 16);

            // Calculation Method (all 15 TV methods), Asr School, Hijri Offset
            box.addView(SidraSectionHeader.create(ctx, theme, theme.t("الحساب والتقويم", "Calculation & Calendar"), true));
            JSONArray methods = d.optJSONArray("methods");
            String[][] mOpts;
            if (methods != null && methods.length() > 0) {
                mOpts = new String[methods.length() + 1][2];
                mOpts[0] = new String[]{"auto", theme.t("تلقائي", "Auto")};
                for (int i = 0; i < methods.length(); i++) {
                    JSONObject mo = methods.optJSONObject(i);
                    mOpts[i + 1] = new String[]{mo.optString("id", String.valueOf(i)), theme.t(mo.optString("ar"), mo.optString("en"))};
                }
            } else {
                mOpts = new String[][]{{"auto", theme.t("تلقائي", "Auto")}, {"0", theme.t("أم القرى", "Umm al-Qura")}, {"1", theme.t("الرابطة", "MWL")}, {"2", theme.t("مصر", "Egypt")}};
            }
            addSpaced(ctx, box, new SidraChipGroup(ctx, theme, theme.t("طريقة الحساب", "Calculation Method"), d.optString("method", "auto"), mOpts, val -> saveKV(app, "method", val)), 12);

            addSpaced(ctx, box, new SidraSegmentedControl(ctx, theme, d.optString("asr", "1"),
                new String[][]{{"1", theme.t("العصر (الجمهور)", "Asr (Standard)")}, {"2", theme.t("العصر (الحنفي)", "Asr (Hanafi)")}},
                val -> saveKV(app, "asr", val)), 12);

            addSpaced(ctx, box, new SidraGlassSlider(ctx, theme, theme.t("تصحيح التاريخ الهجري", "Hijri Date Adjustment"),
                d.optInt("hijri_adj", 0), -2, 2, 1, theme.t(" يوم", "d"), val -> saveKV(app, "hijri_adj", val)), 14);

            // Prayer Alerts, Adhan & Style
            box.addView(SidraSectionHeader.create(ctx, theme, theme.t("التنبيهات والأذان", "Prayer Alerts & Adhan"), false));
            addSpaced(ctx, box, SidraSettingsRow.toggle(ctx, theme, "mosque", theme.t("تفعيل تنبيه الصلاة", "Prayer alerts"), "",
                d.optBoolean("alert_on"), v -> saveKV(app, "alert_on", !d.optBoolean("alert_on"))), 10);

            String[][] perPrayers = {
                {"alert_fajr", theme.t("تنبيه الفجر", "Fajr alert")}, {"alert_dhuhr", theme.t("تنبيه الظهر", "Dhuhr alert")},
                {"alert_asr", theme.t("تنبيه العصر", "Asr alert")}, {"alert_maghrib", theme.t("تنبيه المغرب", "Maghrib alert")},
                {"alert_isha", theme.t("تنبيه العشاء", "Isha alert")}
            };
            for (String[] pp : perPrayers) {
                addSpaced(ctx, box, SidraSettingsRow.toggle(ctx, theme, null, pp[1], "",
                    d.optBoolean(pp[0], true), v -> saveKV(app, pp[0], !d.optBoolean(pp[0], true))), 8);
            }

            addSpaced(ctx, box, new SidraChipGroup(ctx, theme, theme.t("صوت المؤذن", "Muezzin Voice"),
                String.valueOf(d.optInt("adhan_voice", 0)),
                new String[][]{{"0", theme.t("المدينة", "Madinah")}, {"1", theme.t("مكة", "Makkah")}, {"2", theme.t("مصر", "Egypt")}, {"3", theme.t("الأقصى", "Al-Aqsa")}, {"4", theme.t("عُمان", "Oman")}},
                val -> saveKV(app, "adhan_voice", val)), 10);

            addSpaced(ctx, box, new SidraSegmentedControl(ctx, theme, d.optString("adhan_len", "full"),
                new String[][]{{"full", theme.t("أذان كامل", "Full Adhan")}, {"short", theme.t("أذان مختصر", "Short Adhan")}},
                val -> saveKV(app, "adhan_len", val)), 10);

            addSpaced(ctx, box, new SidraSegmentedControl(ctx, theme, d.optString("alert_style", "banner"),
                new String[][]{{"banner", theme.t("إشعار علوي", "Top Banner")}, {"full", theme.t("ملء الشاشة", "Full Screen")}},
                val -> saveKV(app, "alert_style", val)), 10);

            addSpaced(ctx, box, new SidraChipGroup(ctx, theme, theme.t("أثناء تشغيل الفيديو أو الصوت", "During Media Playback"),
                d.optString("alert_media", "silent"),
                new String[][]{{"pause", theme.t("إيقاف مؤقت", "Pause")}, {"silent", theme.t("صامت", "Silent")}, {"hide", theme.t("إخفاء", "Hide")}},
                val -> saveKV(app, "alert_media", val)), 10);

            addSpaced(ctx, box, new SidraChipGroup(ctx, theme, theme.t("مدة ظهور التنبيه", "Alert Duration"),
                d.optString("alert_secs", "15"),
                new String[][]{{"5", "5s"}, {"10", "10s"}, {"15", "15s"}, {"20", "20s"}, {"30", "30s"}, {"45", "45s"}, {"60", "60s"}},
                val -> saveKV(app, "alert_secs", val)), 12);

            // Pre-Prayer & Iqama
            box.addView(SidraSectionHeader.create(ctx, theme, theme.t("التنبيه قبل الصلاة والإقامة", "Pre-Prayer & Iqama"), false));
            addSpaced(ctx, box, new SidraChipGroup(ctx, theme, theme.t("تذكير قبل الصلاة", "Remind Before Prayer"),
                d.optString("alert_pre", "0"),
                new String[][]{{"0", theme.t("إيقاف", "Off")}, {"5", "5m"}, {"10", "10m"}, {"15", "15m"}, {"20", "20m"}, {"30", "30m"}},
                val -> saveKV(app, "alert_pre", val)), 10);
            addSpaced(ctx, box, SidraSettingsRow.toggle(ctx, theme, "waveform", theme.t("تذكير الإقامة", "Iqama reminder"), "",
                d.optBoolean("alert_iqama"), v -> saveKV(app, "alert_iqama", !d.optBoolean("alert_iqama"))), 10);
            addSpaced(ctx, box, new SidraChipGroup(ctx, theme, theme.t("دقائق الإقامة بعد الأذان", "Iqama Delay After Adhan"),
                d.optString("alert_iqama_min", "0"),
                new String[][]{{"0", theme.t("افتراضي", "Default")}, {"5", "5m"}, {"10", "10m"}, {"15", "15m"}, {"20", "20m"}, {"25", "25m"}, {"30", "30m"}},
                val -> saveKV(app, "alert_iqama_min", val)), 12);

            // Periodic Adhkar
            box.addView(SidraSectionHeader.create(ctx, theme, theme.t("الأذكار الدورية وحصن المسلم", "Periodic Adhkar & Hisn"), false));
            addSpaced(ctx, box, SidraSettingsRow.toggle(ctx, theme, "sparkle", theme.t("الأذكار الدورية", "Periodic adhkar"), "",
                d.optBoolean("dhikr_on"), v -> saveKV(app, "dhikr_on", !d.optBoolean("dhikr_on"))), 10);
            addSpaced(ctx, box, new SidraChipGroup(ctx, theme, theme.t("تكرار الأذكار كل", "Adhkar Interval"),
                d.optString("dhikr_every", "60"),
                new String[][]{{"15", "15m"}, {"30", "30m"}, {"60", "1h"}, {"120", "2h"}, {"180", "3h"}},
                val -> saveKV(app, "dhikr_every", val)), 10);
            addSpaced(ctx, box, SidraSettingsRow.toggle(ctx, theme, null, theme.t("صوت مع الأذكار", "Adhkar sound"), "",
                d.optBoolean("dhikr_sound", true), v -> saveKV(app, "dhikr_sound", !d.optBoolean("dhikr_sound", true))), 8);
            addSpaced(ctx, box, SidraSettingsRow.toggle(ctx, theme, null, theme.t("تذكير الصلاة على النبي ﷺ", "Salat ala al-Nabi reminder"), "",
                d.optBoolean("dhikr_salat", true), v -> saveKV(app, "dhikr_salat", !d.optBoolean("dhikr_salat", true))), 8);
            addSpaced(ctx, box, SidraSettingsRow.toggle(ctx, theme, null, theme.t("التسبيح والاستغفار", "Tasbeeh & Istighfar"), "",
                d.optBoolean("dhikr_tasbeeh", true), v -> saveKV(app, "dhikr_tasbeeh", !d.optBoolean("dhikr_tasbeeh", true))), 8);
            addSpaced(ctx, box, SidraSettingsRow.toggle(ctx, theme, null, theme.t("الاستماع لأذكار حصن المسلم", "Spoken Hisn al-Muslim"), "",
                d.optBoolean("husn_listen"), v -> saveKV(app, "husn_listen", !d.optBoolean("husn_listen"))), 12);

            // Weather & Occasions (Ramadan, Friday, Eid, Hajj)
            box.addView(SidraSectionHeader.create(ctx, theme, theme.t("المناسبات والطقس", "Occasions & Weather"), false));
            addSpaced(ctx, box, SidraSettingsRow.toggle(ctx, theme, "moon_stars", theme.t("تنبيه السحور في رمضان", "Ramadan Suhoor alert"), "",
                d.optBoolean("suhoor_alert"), v -> saveKV(app, "suhoor_alert", !d.optBoolean("suhoor_alert"))), 10);
            addSpaced(ctx, box, SidraSettingsRow.toggle(ctx, theme, "sun_horizon", theme.t("أيقونات الطقس على الرئيسية", "Weather icons on home"), "",
                d.optBoolean("wx_icons", true), v -> saveKV(app, "wx_icons", !d.optBoolean("wx_icons", true))), 10);
            addSpaced(ctx, box, SidraSettingsRow.toggle(ctx, theme, null, theme.t("حركة مؤثرات الطقس", "Weather icon motion"), "",
                d.optBoolean("wx_motion", true), v -> saveKV(app, "wx_motion", !d.optBoolean("wx_motion", true))), 10);

            String[][] modes = {
                {"mode_friday", theme.t("وضع الجمعة", "Friday Mode")},
                {"mode_ramadan", theme.t("وضع رمضان", "Ramadan Mode")},
                {"mode_eid", theme.t("وضع العيد", "Eid Mode")},
                {"mode_hajj", theme.t("وضع ذي الحجة والحج", "Hajj Mode")}
            };
            for (String[] m : modes) {
                addSpaced(ctx, box, new SidraChipGroup(ctx, theme, m[1], d.optString(m[0], "auto"),
                    new String[][]{{"auto", theme.t("تلقائي", "Auto")}, {"on", theme.t("مفعّل", "On")}, {"off", theme.t("متوقف", "Off")}},
                    val -> saveKV(app, m[0], val)), 10);
            }

            // 5 Prayer Time Offsets
            box.addView(SidraSectionHeader.create(ctx, theme, theme.t("تعديل فروق المواقيت", "Prayer Time Offsets"), false));
            String[][] prayers = {
                {"adj_0", theme.t("الفجر", "Fajr")}, {"adj_2", theme.t("الظهر", "Dhuhr")},
                {"adj_3", theme.t("العصر", "Asr")}, {"adj_4", theme.t("المغرب", "Maghrib")}, {"adj_5", theme.t("العشاء", "Isha")}
            };
            for (String[] pr : prayers) {
                addSpaced(ctx, box, new SidraGlassSlider(ctx, theme, pr[1], d.optInt(pr[0], 0), -30, 30, 1, theme.t(" د", "m"),
                    val -> saveKV(app, pr[0], val)), 10);
            }
        });
        return root;
    }

    private static void openCityPicker(Context ctx, AppController app, JSONArray cities, String curCity) {
        SidraTheme theme = app.theme();
        LinearLayout wrap = new LinearLayout(ctx);
        wrap.setOrientation(LinearLayout.VERTICAL);

        EditText search = new EditText(ctx);
        search.setHint(theme.t("ابحث باسم المدينة...", "Search city name..."));
        search.setTextColor(SidraTokens.INK); search.setHintTextColor(SidraTokens.INK_2);
        search.setTextSize(14f); search.setTypeface(theme.regular()); search.setSingleLine(true);
        int hp = SidraTokens.dp(ctx, 14), vp = SidraTokens.dp(ctx, 12);
        search.setPadding(hp, vp, hp, vp);
        search.setBackground(new SidraGlassDrawable(ctx, SidraGlassDrawable.Tier.SURFACE, theme.accent(), 14));
        addSpaced(ctx, wrap, search, 12);

        LinearLayout list = new LinearLayout(ctx);
        list.setOrientation(LinearLayout.VERTICAL);
        wrap.addView(list);

        Dialog dlg = SidraBottomSheet.show(ctx, theme, theme.t("اختيار المدينة", "Select City"), wrap);
        Runnable render = () -> {
            list.removeAllViews();
            String q = search.getText().toString().trim().toLowerCase();
            int shown = 0;
            for (int i = 0; i < cities.length() && shown < 25; i++) {
                JSONObject c = cities.optJSONObject(i);
                if (c == null) continue;
                String id = c.optString("id", ""), ar = c.optString("ar", ""), en = c.optString("en", "");
                if (!q.isEmpty() && !ar.toLowerCase().contains(q) && !en.toLowerCase().contains(q)) continue;
                shown++;
                SidraSettingsRow row = SidraSettingsRow.action(ctx, theme, "globe", theme.t(ar, en), "",
                    id.equals(curCity) ? "✓" : theme.t("اختيار", "Select"), v -> {
                        saveKV(app, "city", id);
                        dlg.dismiss();
                    });
                addSpaced(ctx, list, row, 8);
            }
        };
        render.run();
        search.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a, int b, int c) {}
            @Override public void onTextChanged(CharSequence s, int a, int b, int c) { render.run(); }
            @Override public void afterTextChanged(Editable s) {}
        });
    }

    private static void saveKV(AppController app, String k, Object v) {
        try { app.saveDomain("prayer", new JSONObject().put(k, v), null, null); } catch (Exception ignored) {}
    }

    private static void addSpaced(Context ctx, LinearLayout parent, View child, int bottomDp) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = SidraTokens.dp(ctx, bottomDp);
        parent.addView(child, lp);
    }
}
