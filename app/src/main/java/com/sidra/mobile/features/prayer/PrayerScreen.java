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

/**
 * Prayer, Adhkar, Weather & Occasions V4:
 * - Searchable Liquid Glass Bottom Sheet pickers for Cities (34) and Calculation Methods (15)
 * - Clean grouped Bottom Sheets for Alert Duration, Pre-Prayer, Iqama Delay, Adhkar Interval, and Per-Prayer Offsets
 * - Zero cluttered chip walls; every single TV setting preserved and synced directly
 */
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
            // 1. City & Location Hero + Searchable City Picker
            String cityDisplay = theme.isArabic()
                ? d.optString("place_ar", d.optString("place", theme.t("المدينة", "City")))
                : d.optString("place_en", d.optString("place", theme.t("المدينة", "City")));
            SidraHeroCard hero = new SidraHeroCard(ctx, theme, "mosque",
                cityDisplay,
                theme.t("الموقع وطريقة الحساب والأذان والإقامة والأذكار والمناسبات", "City, calculation, adhan, iqama, adhkar & occasions"));
            JSONArray cities = d.optJSONArray("cities");
            if (cities != null && cities.length() > 0) {
                SidraGlassButton pickCity = new SidraGlassButton(ctx, theme, theme.t("تغيير المدينة", "Change City"), "globe", true);
                pickCity.setOnClickListener(v -> openCityPicker(ctx, app, cities, d.optString("city", "makkah")));
                hero.addAction(pickCity, 14);
            }
            addSpaced(ctx, box, hero, 16);

            // 2. Calculation & Calendar (Bottom Sheet Picker for all 15 Methods — zero chip clutter!)
            box.addView(SidraSectionHeader.create(ctx, theme, theme.t("الحساب والتقويم", "Calculation & Calendar"), true));
            JSONArray methods = d.optJSONArray("methods");
            String curMethod = d.optString("method", "auto");
            String[][] mOpts;
            if (methods != null && methods.length() > 0) {
                mOpts = new String[methods.length() + 1][2];
                mOpts[0] = new String[]{"auto", theme.t("تلقائي حسب المدينة", "Auto by City")};
                for (int i = 0; i < methods.length(); i++) {
                    JSONObject mo = methods.optJSONObject(i);
                    mOpts[i + 1] = new String[]{mo.optString("id", String.valueOf(i)), theme.t(mo.optString("ar"), mo.optString("en"))};
                }
            } else {
                mOpts = new String[][]{{"auto", theme.t("تلقائي", "Auto")}, {"0", theme.t("أم القرى", "Umm al-Qura")}, {"1", theme.t("الرابطة", "MWL")}, {"2", theme.t("مصر", "Egypt")}};
            }
            addSpaced(ctx, box, SidraSettingsRow.action(ctx, theme, "sliders_horizontal",
                theme.t("طريقة حساب المواقيت", "Calculation Method"),
                labelFor(mOpts, curMethod), theme.t("تغيير", "Select"),
                v -> openOptionSheet(ctx, app, theme.t("طريقة حساب المواقيت", "Calculation Method"), true, mOpts, curMethod, val -> saveKV(app, "method", val))), 10);

            // the TV sends these only from the version that knows custom angles
            if (curMethod.equals("custom") && d.has("angle_fajr")) {
                boolean byMin = d.optString("isha_by", "angle").equals("min");
                addSpaced(ctx, box, angleSlider(ctx, app, d, "angle_fajr", theme.t("زاوية الفجر", "Fajr angle")), 10);
                addSpaced(ctx, box, new SidraSegmentedControl(ctx, theme, byMin ? "min" : "angle",
                    new String[][]{{"angle", theme.t("العشاء بالزاوية", "Isha by angle")}, {"min", theme.t("العشاء بالدقائق", "Isha by minutes")}},
                    val -> saveKV(app, "isha_by", val)), 10);
                addSpaced(ctx, box, byMin
                    ? new SidraGlassSlider(ctx, theme, theme.t("العشاء بعد المغرب", "Isha after Maghrib"), d.optInt("isha_min", 90), 30, 150, 5, theme.t(" د", " m"), val -> saveKV(app, "isha_min", val))
                    : angleSlider(ctx, app, d, "angle_isha", theme.t("زاوية العشاء", "Isha angle")), 10);
            }

            addSpaced(ctx, box, new SidraSegmentedControl(ctx, theme, d.optString("asr", "1"),
                new String[][]{{"1", theme.t("العصر (الجمهور)", "Asr (Standard)")}, {"2", theme.t("العصر (الحنفي)", "Asr (Hanafi)")}},
                val -> saveKV(app, "asr", val)), 10);

            addSpaced(ctx, box, new SidraGlassSlider(ctx, theme, theme.t("تصحيح التاريخ الهجري", "Hijri Date Adjustment"),
                d.optInt("hijri_adj", 0), -2, 2, 1, theme.t(" يوم", " d"), val -> saveKV(app, "hijri_adj", val)), 10);

            addSpaced(ctx, box, SidraSettingsRow.action(ctx, theme, "sliders_horizontal",
                theme.t("تعديل فروق المواقيت (دقائق)", "Per-Prayer Minute Offsets"),
                theme.t("الفجر · الظهر · العصر · المغرب · العشاء", "Fajr · Dhuhr · Asr · Maghrib · Isha"),
                theme.t("ضبط", "Adjust"), v -> openOffsetsSheet(ctx, app, d)), 10);

            // the TV sends these only from the version that knows a fixed Jumu'ah
            if (d.has("jumua_on")) {
                boolean fixed = d.optBoolean("jumua_on"), two = d.optBoolean("jumua_two");
                addSpaced(ctx, box, SidraSettingsRow.toggle(ctx, theme, "mosque", theme.t("وقت ثابت للجمعة", "Fixed Jumu'ah time"),
                    theme.t("يحل محل الظهر يوم الجمعة", "Replaces Dhuhr on Fridays"), fixed, v -> saveKV(app, "jumua_on", !fixed)), 10);
                if (fixed) {
                    addSpaced(ctx, box, jumuaSlider(ctx, app, d, "jumua_winter", two ? theme.t("الجمعة شتاءً", "Jumu'ah in winter") : theme.t("وقت الجمعة", "Jumu'ah")), 10);
                    if (two) addSpaced(ctx, box, jumuaSlider(ctx, app, d, "jumua_summer", theme.t("الجمعة صيفًا", "Jumu'ah in summer")), 10);
                }
            }

            // 3. Prayer Alerts & Adhan (Linked cleanly to master alert_on toggle)
            box.addView(SidraSectionHeader.create(ctx, theme, theme.t("التنبيهات والأذان", "Prayer Alerts & Adhan"), false));
            boolean alertOn = d.optBoolean("alert_on");
            addSpaced(ctx, box, SidraSettingsRow.toggle(ctx, theme, "mosque", theme.t("تفعيل تنبيه الصلاة", "Prayer alerts"),
                alertOn ? theme.t("التنبيهات مفعّلة على التلفزيون", "Alerts active on TV") : theme.t("التنبيهات متوقفة", "Alerts paused"),
                alertOn, v -> saveKV(app, "alert_on", !alertOn)), 10);

            addSpaced(ctx, box, SidraSettingsRow.action(ctx, theme, "list",
                theme.t("الصلوات المفعّلة للتنبيه", "Enabled Prayers"),
                countEnabledPrayers(theme, d), theme.t("تخصيص", "Edit"),
                v -> openPerPrayerSheet(ctx, app, d)), 10);

            String[][] muezzins = {
                {"0", theme.t("أذان المدينة المنورة", "Madinah")}, {"1", theme.t("أذان مكة المكرمة", "Makkah")},
                {"2", theme.t("أذان مصر", "Egypt")}, {"3", theme.t("أذان المسجد الأقصى", "Al-Aqsa")}, {"4", theme.t("أذان عُمان", "Oman")}
            };
            String curVoice = String.valueOf(d.optInt("adhan_voice", 0));
            addSpaced(ctx, box, SidraSettingsRow.action(ctx, theme, "waveform",
                theme.t("صوت المؤذن", "Muezzin Voice"), labelFor(muezzins, curVoice), theme.t("اختيار", "Pick"),
                v -> openOptionSheet(ctx, app, theme.t("صوت المؤذن", "Muezzin Voice"), false, muezzins, curVoice, val -> saveKV(app, "adhan_voice", val))), 10);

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

            String[][] durOpts = {{"5", "5 s"}, {"10", "10 s"}, {"15", "15 s"}, {"20", "20 s"}, {"30", "30 s"}, {"45", "45 s"}, {"60", "60 s"}};
            String curDur = d.optString("alert_secs", "15");
            addSpaced(ctx, box, SidraSettingsRow.action(ctx, theme, "sparkle",
                theme.t("مدة ظهور التنبيه", "Alert Duration"), labelFor(durOpts, curDur), theme.t("تغيير", "Change"),
                v -> openOptionSheet(ctx, app, theme.t("مدة ظهور التنبيه", "Alert Duration"), false, durOpts, curDur, val -> saveKV(app, "alert_secs", val))), 14);

            // 4. Pre-Prayer & Iqama
            box.addView(SidraSectionHeader.create(ctx, theme, theme.t("التذكير قبل الصلاة والإقامة", "Pre-Prayer & Iqama"), false));
            String[][] preOpts = {{"0", theme.t("إيقاف", "Off")}, {"5", theme.t("٥ دقائق", "5 min")}, {"10", theme.t("١٠ دقائق", "10 min")}, {"15", theme.t("١٥ دقيقة", "15 min")}, {"20", theme.t("٢٠ دقيقة", "20 min")}, {"30", theme.t("٣٠ دقيقة", "30 min")}};
            String curPre = d.optString("alert_pre", "0");
            addSpaced(ctx, box, SidraSettingsRow.action(ctx, theme, "moon_stars",
                theme.t("تذكير قبل الصلاة", "Pre-Prayer Reminder"), labelFor(preOpts, curPre), theme.t("تغيير", "Change"),
                v -> openOptionSheet(ctx, app, theme.t("تذكير قبل الصلاة", "Pre-Prayer Reminder"), false, preOpts, curPre, val -> saveKV(app, "alert_pre", val))), 10);

            boolean iqOn = d.optBoolean("alert_iqama");
            addSpaced(ctx, box, SidraSettingsRow.toggle(ctx, theme, "waveform", theme.t("تذكير الإقامة", "Iqama reminder"), "",
                iqOn, v -> saveKV(app, "alert_iqama", !iqOn)), 10);

            String[][] iqOpts = {{"0", theme.t("افتراضي", "Default")}, {"5", theme.t("٥ دقائق", "5 min")}, {"10", theme.t("١٠ دقائق", "10 min")}, {"15", theme.t("١٥ دقيقة", "15 min")}, {"20", theme.t("٢٠ دقيقة", "20 min")}, {"25", theme.t("٢٥ دقيقة", "25 min")}, {"30", theme.t("٣٠ دقيقة", "30 min")}};
            String curIq = d.optString("alert_iqama_min", "0");
            addSpaced(ctx, box, SidraSettingsRow.action(ctx, theme, "sliders_horizontal",
                theme.t("دقائق الإقامة بعد الأذان", "Iqama Delay After Adhan"), labelFor(iqOpts, curIq), theme.t("تغيير", "Change"),
                v -> openOptionSheet(ctx, app, theme.t("دقائق الإقامة بعد الأذان", "Iqama Delay"), false, iqOpts, curIq, val -> saveKV(app, "alert_iqama_min", val))), 14);

            addSpaced(ctx, box, new SidraChipGroup(ctx, theme, theme.t("صوت التنبيه", "Alert sound"), d.optString("alert_sound", "1"),
                new String[][]{{"0", theme.t("بدون", "Off")}, {"1", theme.t("نغمة قصيرة", "Short tone")}, {"2", theme.t("الأذان", "Adhan")}}, val -> saveKV(app, "alert_sound", val)), 10);
            addSpaced(ctx, box, new SidraChipGroup(ctx, theme, theme.t("صوت الأذان القصير", "Short adhan sound"), d.optString("reminder_voice", "jazi"),
                new String[][]{{"jazi", theme.t("محمد جازي", "Muhammad Jazi")}, {"short", theme.t("التذكير القصير", "The short call")}}, val -> saveKV(app, "reminder_voice", val)), 10);
            addSpaced(ctx, box, new SidraChipGroup(ctx, theme, theme.t("صوت ما قبل الصلاة", "Before-prayer sound"), d.optString("alert_pre_sound", "jazi"),
                new String[][]{{"jazi", theme.t("محمد جازي", "Muhammad Jazi")}, {"short", theme.t("قصير", "Short")}, {"tone", theme.t("نغمة", "Tone")}, {"off", theme.t("بدون", "Off")}}, val -> saveKV(app, "alert_pre_sound", val)), 10);
            addSpaced(ctx, box, new SidraChipGroup(ctx, theme, theme.t("صوت الإقامة", "Iqama sound"), d.optString("alert_iqama_sound", "jazi"),
                new String[][]{{"jazi", theme.t("محمد جازي", "Muhammad Jazi")}, {"short", theme.t("قصير", "Short")}, {"tone", theme.t("نغمة", "Tone")}, {"off", theme.t("بدون", "Off")}}, val -> saveKV(app, "alert_iqama_sound", val)), 10);
            addSpaced(ctx, box, new SidraChipGroup(ctx, theme, theme.t("زجاج التنبيه", "Alert glass"), d.optString("notice_glass", "0"),
                new String[][]{{"0", theme.t("شفاف", "Clear")}, {"1", theme.t("متوسط", "Medium")}, {"2", theme.t("معتم", "Solid")}}, val -> saveKV(app, "notice_glass", val)), 10);
            addSpaced(ctx, box, SidraSettingsRow.toggle(ctx, theme, null, theme.t("إضاءة التنبيه", "Alert glow"), "",
                d.optBoolean("notice_light", true), v -> saveKV(app, "notice_light", !d.optBoolean("notice_light", true))), 14);

            // 5. Periodic Adhkar & Hisn al-Muslim
            box.addView(SidraSectionHeader.create(ctx, theme, theme.t("الأذكار الدورية وحصن المسلم", "Periodic Adhkar & Hisn"), false));
            addSpaced(ctx, box, SidraSettingsRow.toggle(ctx, theme, "sparkle", theme.t("الأذكار الدورية", "Periodic adhkar"), "",
                d.optBoolean("dhikr_on"), v -> saveKV(app, "dhikr_on", !d.optBoolean("dhikr_on"))), 10);

            String[][] dhOpts = {{"15", theme.t("كل ١٥ دقيقة", "Every 15 min")}, {"30", theme.t("كل ٣٠ دقيقة", "Every 30 min")}, {"60", theme.t("كل ساعة", "Every 1 hour")}, {"120", theme.t("كل ساعتين", "Every 2 hours")}, {"180", theme.t("كل ٣ ساعات", "Every 3 hours")}};
            String curDh = d.optString("dhikr_every", "60");
            addSpaced(ctx, box, SidraSettingsRow.action(ctx, theme, "sliders_horizontal",
                theme.t("تكرار الأذكار", "Adhkar Interval"), labelFor(dhOpts, curDh), theme.t("تغيير", "Change"),
                v -> openOptionSheet(ctx, app, theme.t("تكرار الأذكار", "Adhkar Interval"), false, dhOpts, curDh, val -> saveKV(app, "dhikr_every", val))), 10);

            addSpaced(ctx, box, SidraSettingsRow.toggle(ctx, theme, null, theme.t("صوت مع الأذكار", "Adhkar sound"), "",
                d.optBoolean("dhikr_sound", true), v -> saveKV(app, "dhikr_sound", !d.optBoolean("dhikr_sound", true))), 8);
            addSpaced(ctx, box, SidraSettingsRow.toggle(ctx, theme, null, theme.t("تذكير الصلاة على النبي ﷺ", "Salat ala al-Nabi reminder"), "",
                d.optBoolean("dhikr_salat", true), v -> saveKV(app, "dhikr_salat", !d.optBoolean("dhikr_salat", true))), 8);
            addSpaced(ctx, box, SidraSettingsRow.toggle(ctx, theme, null, theme.t("التسبيح والاستغفار", "Tasbeeh & Istighfar"), "",
                d.optBoolean("dhikr_tasbeeh", true), v -> saveKV(app, "dhikr_tasbeeh", !d.optBoolean("dhikr_tasbeeh", true))), 8);
            addSpaced(ctx, box, SidraSettingsRow.toggle(ctx, theme, null, theme.t("الاستماع لأذكار حصن المسلم", "Spoken Hisn al-Muslim"), "",
                d.optBoolean("husn_listen"), v -> saveKV(app, "husn_listen", !d.optBoolean("husn_listen"))), 14);

            addSpaced(ctx, box, new SidraChipGroup(ctx, theme, theme.t("مدة ظهور الذكر", "How long a dhikr stays"), d.optString("dhikr_secs", "6"),
                new String[][]{{"4", theme.t("٤ ث", "4s")}, {"6", theme.t("٦ ث", "6s")}, {"8", theme.t("٨ ث", "8s")}, {"10", theme.t("١٠ ث", "10s")}}, val -> saveKV(app, "dhikr_secs", val)), 10);
            addSpaced(ctx, box, new SidraChipGroup(ctx, theme, theme.t("الذكر أثناء الفيديو", "During video"), d.optString("dhikr_media", "silent"),
                new String[][]{{"pause", theme.t("إيقاف مؤقت", "Pause")}, {"silent", theme.t("بدون صوت", "Silent")}, {"hide", theme.t("إخفاء", "Hide")}}, val -> saveKV(app, "dhikr_media", val)), 10);

            // 6. Weather & Occasions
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
            String[][] mVals = {{"auto", theme.t("تلقائي", "Auto")}, {"on", theme.t("مفعّل", "On")}, {"off", theme.t("متوقف", "Off")}};
            for (String[] m : modes) {
                String cur = d.optString(m[0], "auto");
                addSpaced(ctx, box, SidraSettingsRow.action(ctx, theme, "sparkle", m[1], labelFor(mVals, cur), theme.t("تغيير", "Change"),
                    v -> openOptionSheet(ctx, app, m[1], false, mVals, cur, val -> saveKV(app, m[0], val))), 8);
            }
        });
        return root;
    }

    private static String labelFor(String[][] opts, String val) {
        for (String[] o : opts) if (o[0].equals(val)) return o[1];
        return opts.length > 0 ? opts[0][1] : val;
    }

    private static String countEnabledPrayers(SidraTheme theme, JSONObject d) {
        int cnt = 0;
        for (String k : new String[]{"alert_fajr","alert_dhuhr","alert_asr","alert_maghrib","alert_isha"}) {
            if (d.optBoolean(k, true)) cnt++;
        }
        return cnt + " / 5 " + theme.t("صلوات مفعّلة", "prayers active");
    }

    private static void openPerPrayerSheet(Context ctx, AppController app, JSONObject d) {
        SidraTheme theme = app.theme();
        LinearLayout box = new LinearLayout(ctx);
        box.setOrientation(LinearLayout.VERTICAL);
        String[][] perPrayers = {
            {"alert_fajr", theme.t("تنبيه الفجر", "Fajr alert")}, {"alert_dhuhr", theme.t("تنبيه الظهر", "Dhuhr alert")},
            {"alert_asr", theme.t("تنبيه العصر", "Asr alert")}, {"alert_maghrib", theme.t("تنبيه المغرب", "Maghrib alert")},
            {"alert_isha", theme.t("تنبيه العشاء", "Isha alert")}
        };
        for (String[] pp : perPrayers) {
            boolean cur = d.optBoolean(pp[0], true);
            addSpaced(ctx, box, SidraSettingsRow.toggle(ctx, theme, "mosque", pp[1], "", cur, v -> saveKV(app, pp[0], !cur)), 10);
        }
        SidraBottomSheet.show(ctx, theme, theme.t("الصلوات المفعّلة للتنبيه", "Enabled Prayers"), box);
    }

    /** minutes of the day, shown as a clock */
    private static SidraGlassSlider jumuaSlider(Context ctx, AppController app, JSONObject d, String key, String title) {
        return new SidraGlassSlider(ctx, app.theme(), title, d.optInt(key, 780), 690, 930, 5,
            v -> "\u2068" + ((v / 60 + 11) % 12 + 1) + ":" + (v % 60 < 10 ? "0" : "") + v % 60 + app.theme().t(v < 720 ? " ص" : " م", v < 720 ? " AM" : " PM") + "\u2069", val -> saveKV(app, key, val));
    }

    /** an angle below the horizon; the TV keeps it in tenths of a degree */
    private static SidraGlassSlider angleSlider(Context ctx, AppController app, JSONObject d, String key, String title) {
        return new SidraGlassSlider(ctx, app.theme(), title, d.optInt(key, 180), 100, 220, 1,
            v -> "\u2068" + v / 10 + "." + v % 10 + "°\u2069", val -> saveKV(app, key, val));
    }

    private static void openOffsetsSheet(Context ctx, AppController app, JSONObject d) {
        SidraTheme theme = app.theme();
        LinearLayout box = new LinearLayout(ctx);
        box.setOrientation(LinearLayout.VERTICAL);
        String[][] prayers = {
            {"adj_0", theme.t("الفجر", "Fajr")}, {"adj_2", theme.t("الظهر", "Dhuhr")},
            {"adj_3", theme.t("العصر", "Asr")}, {"adj_4", theme.t("المغرب", "Maghrib")}, {"adj_5", theme.t("العشاء", "Isha")}
        };
        for (String[] pr : prayers) {
            addSpaced(ctx, box, new SidraGlassSlider(ctx, theme, pr[1], d.optInt(pr[0], 0), -30, 30, 1, theme.t(" د", " m"),
                val -> saveKV(app, pr[0], val)), 10);
        }
        SidraBottomSheet.show(ctx, theme, theme.t("تعديل فروق المواقيت", "Prayer Time Offsets"), box);
    }

    private static void openOptionSheet(Context ctx, AppController app, String title, boolean searchable,
                                        String[][] opts, String current, java.util.function.Consumer<String> onPick) {
        SidraTheme theme = app.theme();
        LinearLayout wrap = new LinearLayout(ctx);
        wrap.setOrientation(LinearLayout.VERTICAL);
        EditText search = null;
        if (searchable) {
            search = new EditText(ctx);
            search.setHint(theme.t("ابحث...", "Search..."));
            search.setTextColor(SidraTokens.INK); search.setHintTextColor(SidraTokens.INK_2);
            search.setTextSize(14f); search.setTypeface(theme.regular()); search.setSingleLine(true);
            int hp = SidraTokens.dp(ctx, 14), vp = SidraTokens.dp(ctx, 12);
            search.setPadding(hp, vp, hp, vp);
            search.setBackground(new SidraGlassDrawable(ctx, SidraGlassDrawable.Tier.SURFACE, theme.accent(), 14));
            addSpaced(ctx, wrap, search, 12);
        }
        LinearLayout list = new LinearLayout(ctx);
        list.setOrientation(LinearLayout.VERTICAL);
        wrap.addView(list);

        Dialog dlg = SidraBottomSheet.show(ctx, theme, title, wrap);
        final EditText finalSearch = search;
        Runnable render = () -> {
            list.removeAllViews();
            String q = finalSearch != null ? finalSearch.getText().toString().trim().toLowerCase() : "";
            for (String[] o : opts) {
                if (!q.isEmpty() && !o[1].toLowerCase().contains(q)) continue;
                boolean on = o[0].equals(current);
                addSpaced(ctx, list, SidraSettingsRow.action(ctx, theme, null, o[1], "",
                    on ? "✓" : theme.t("اختيار", "Select"), v -> { onPick.accept(o[0]); dlg.dismiss(); }), 8);
            }
        };
        render.run();
        if (search != null) {
            search.addTextChangedListener(new TextWatcher() {
                @Override public void beforeTextChanged(CharSequence s, int a, int b, int c) {}
                @Override public void onTextChanged(CharSequence s, int a, int b, int c) { render.run(); }
                @Override public void afterTextChanged(Editable s) {}
            });
        }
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
            for (int i = 0; i < cities.length() && shown < 40; i++) {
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
