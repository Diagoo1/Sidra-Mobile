package com.sidra.mobile.features.prayer;

import android.content.Context;
import android.view.View;
import android.widget.LinearLayout;
import com.sidra.mobile.app.AppController;
import com.sidra.mobile.designsystem.SidraPageHeader;
import com.sidra.mobile.designsystem.SidraSectionHeader;
import com.sidra.mobile.designsystem.cards.SidraHeroCard;
import com.sidra.mobile.designsystem.controls.SidraChipGroup;
import com.sidra.mobile.designsystem.controls.SidraGlassSlider;
import com.sidra.mobile.designsystem.controls.SidraSettingsRow;
import com.sidra.mobile.designsystem.theme.SidraTheme;
import com.sidra.mobile.designsystem.tokens.SidraTokens;
import com.sidra.mobile.features.home.OfflineCard;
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
            addSpaced(ctx, box, new SidraHeroCard(ctx, theme, "mosque",
                d.optString("place", theme.t("المدينة", "City")),
                theme.t("إعدادات المواقيت والأذان والإقامة والأذكار الدورية", "Prayer times, adhan voice, iqama & adhkar")), 16);

            addSpaced(ctx, box, SidraSettingsRow.toggle(ctx, theme, "mosque", theme.t("تفعيل تنبيه الصلاة", "Prayer alerts"), "",
                d.optBoolean("alert_on"), v -> saveKV(app, "alert_on", !d.optBoolean("alert_on"))), 12);
            addSpaced(ctx, box, SidraSettingsRow.toggle(ctx, theme, "waveform", theme.t("تذكير الإقامة", "Iqama reminder"), "",
                d.optBoolean("alert_iqama"), v -> saveKV(app, "alert_iqama", !d.optBoolean("alert_iqama"))), 12);
            addSpaced(ctx, box, SidraSettingsRow.toggle(ctx, theme, "sparkle", theme.t("الأذكار الدورية", "Periodic adhkar"), "",
                d.optBoolean("dhikr_on"), v -> saveKV(app, "dhikr_on", !d.optBoolean("dhikr_on"))), 12);
            addSpaced(ctx, box, SidraSettingsRow.toggle(ctx, theme, "moon_stars", theme.t("تنبيه السحور في رمضان", "Ramadan Suhoor alert"), "",
                d.optBoolean("suhoor_alert"), v -> saveKV(app, "suhoor_alert", !d.optBoolean("suhoor_alert"))), 12);

            addSpaced(ctx, box, new SidraChipGroup(ctx, theme, theme.t("صوت المؤذن", "Muezzin voice"),
                String.valueOf(d.optInt("adhan_voice", 0)),
                new String[][]{{"0", theme.t("المدينة", "Madinah")}, {"1", theme.t("مكة", "Makkah")}, {"2", theme.t("مصر", "Egypt")}, {"3", theme.t("الأقصى", "Al-Aqsa")}, {"4", theme.t("عُمان", "Oman")}},
                val -> saveKV(app, "adhan_voice", Integer.parseInt(val))), 12);

            addSpaced(ctx, box, new SidraChipGroup(ctx, theme, theme.t("طريقة الحساب", "Calculation method"),
                d.optString("method", "auto"),
                new String[][]{{"auto", theme.t("تلقائي", "Auto")}, {"0", theme.t("أم القرى", "Umm al-Qura")}, {"1", theme.t("مصر", "Egypt")}, {"2", theme.t("الرابطة", "MWL")}, {"3", theme.t("كراتشي", "Karachi")}, {"4", theme.t("أمريكا الشمالية", "ISNA")}},
                val -> saveKV(app, "method", val)), 12);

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

    private static void saveKV(AppController app, String k, Object v) {
        try { app.saveDomain("prayer", new JSONObject().put(k, v), null, null); } catch (Exception ignored) {}
    }

    private static void addSpaced(Context ctx, LinearLayout parent, View child, int bottomDp) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = SidraTokens.dp(ctx, bottomDp);
        parent.addView(child, lp);
    }
}
