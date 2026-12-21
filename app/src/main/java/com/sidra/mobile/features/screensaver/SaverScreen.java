package com.sidra.mobile.features.screensaver;

import android.content.Context;
import android.view.View;
import android.widget.LinearLayout;
import com.sidra.mobile.app.AppController;
import com.sidra.mobile.designsystem.SidraPageHeader;
import com.sidra.mobile.designsystem.SidraSectionHeader;
import com.sidra.mobile.designsystem.controls.SidraChipGroup;
import com.sidra.mobile.designsystem.controls.SidraGlassSlider;
import com.sidra.mobile.designsystem.controls.SidraSettingsRow;
import com.sidra.mobile.designsystem.theme.SidraTheme;
import com.sidra.mobile.designsystem.tokens.SidraTokens;
import com.sidra.mobile.features.home.OfflineCard;
import org.json.JSONObject;

public final class SaverScreen {
    public static View create(Context ctx, AppController app) {
        SidraTheme theme = app.theme();
        LinearLayout root = new LinearLayout(ctx);
        root.setOrientation(LinearLayout.VERTICAL);

        LinearLayout.LayoutParams hlp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        hlp.bottomMargin = SidraTokens.dp(ctx, 18);
        root.addView(new SidraPageHeader(ctx, theme, theme.t("التوقف والأصوات", "Saver & Sound Mixer"), v -> app.closeSub()), hlp);

        LinearLayout box = new LinearLayout(ctx);
        box.setOrientation(LinearLayout.VERTICAL);
        root.addView(box, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));

        app.fetchDomain("scenes", d -> {
            box.removeAllViews();
            if (d == null || d.optBoolean("offline") || d.optBoolean("auth")) {
                box.addView(OfflineCard.create(ctx, app, d != null && d.optBoolean("auth")));
                return;
            }
            addSpaced(ctx, box, SidraSettingsRow.action(ctx, theme, "television",
                theme.t("معاينة شاشة التوقف الآن", "Preview Screen Saver"),
                theme.t("تفتح مباشرة على شاشة التلفزيون", "Opens live on TV"),
                theme.t("تشغيل", "Start"), v -> saveKV(app, "action", "saver_preview")), 12);
            addSpaced(ctx, box, SidraSettingsRow.action(ctx, theme, "moon_stars",
                theme.t("بدء النوم الهادئ", "Start Calm Sleep"),
                theme.t("تعتيم وصوت خافت تدريجيًا", "Gradual dim and quiet sound"),
                theme.t("بدء", "Start"), v -> saveKV(app, "action", "sleep")), 12);
            addSpaced(ctx, box, SidraSettingsRow.action(ctx, theme, "book_open_text",
                theme.t("بدء جو القرآن الهادئ", "Start Quran Ambience"),
                theme.t("خلفية هادئة وتلاوة مباشرة على التلفزيون", "Calm backdrop with live recitation"),
                theme.t("تشغيل", "Start"), v -> saveKV(app, "action", "quran")), 12);

            addSpaced(ctx, box, new SidraChipGroup(ctx, theme, theme.t("تبدأ شاشة التوقف بعد", "Saver starts after"),
                String.valueOf(d.optInt("saver_after", 15)),
                new String[][]{{"0", theme.t("أبدًا", "Never")}, {"5", theme.t("٥ د", "5m")}, {"10", theme.t("١٠ د", "10m")}, {"15", theme.t("١٥ د", "15m")}, {"30", theme.t("٣٠ د", "30m")}},
                val -> saveKV(app, "saver_after", val)), 12);

            addSpaced(ctx, box, new SidraChipGroup(ctx, theme, theme.t("مدة تشغيل شاشة التوقف", "Saver Run Duration"),
                String.valueOf(d.optInt("saver_run", 30)),
                new String[][]{{"0", theme.t("مفتوح", "Unlimited")}, {"5", "5m"}, {"15", "15m"}, {"30", "30m"}, {"60", "1h"}, {"120", "2h"}},
                val -> saveKV(app, "saver_run", val)), 12);

            // Calm Sleep Full Controls
            addSpaced(ctx, box, com.sidra.mobile.designsystem.controls.SidraSettingsRow.action(ctx, theme, "image",
                theme.t("الخلفيات وشاشة التوقف", "Backgrounds and screensaver"),
                theme.t("المصدر والترتيب، وصوت التوقف وساعته وصوره", "Source and order, screensaver sound, clock and photos"),
                theme.t("فتح", "Open"), v -> app.openSub("design_cfg")), 12);
            box.addView(SidraSectionHeader.create(ctx, theme, theme.t("إعدادات النوم الهادئ", "Calm Sleep Settings"), false));
            addSpaced(ctx, box, new SidraChipGroup(ctx, theme, theme.t("مؤقت النوم الهادئ", "Sleep Timer"),
                d.optString("sleep_min", "30"),
                new String[][]{{"15", "15m"}, {"30", "30m"}, {"60", "1h"}, {"120", "2h"}},
                val -> saveKV(app, "sleep_min", val)), 12);
            addSpaced(ctx, box, new SidraChipGroup(ctx, theme, theme.t("صوت النوم الهادئ", "Sleep Audio Source"),
                d.optString("sleep_sound", "nature"),
                new String[][]{
                    {"off", theme.t("صامت", "Off")}, {"nature", theme.t("الطبيعة", "Nature")},
                    {"mix", theme.t("الخلطة", "Mixer")}, {"radio", theme.t("الإذاعة", "Radio")}, {"reciter", theme.t("القارئ", "Reciter")}
                }, val -> saveKV(app, "sleep_sound", val)), 12);
            addSpaced(ctx, box, SidraSettingsRow.toggle(ctx, theme, null, theme.t("خفض الصوت تدريجيًا", "Gradual audio fade-out"), "",
                d.optBoolean("sleep_fade", true), v -> saveKV(app, "sleep_fade", !d.optBoolean("sleep_fade", true))), 10);
            addSpaced(ctx, box, SidraSettingsRow.toggle(ctx, theme, null, theme.t("تعتيم الشاشة تدريجيًا", "Gradual screen dim"), "",
                d.optBoolean("sleep_dim", true), v -> saveKV(app, "sleep_dim", !d.optBoolean("sleep_dim", true))), 10);
            addSpaced(ctx, box, SidraSettingsRow.toggle(ctx, theme, null, theme.t("إيقاف الصوت عند انتهاء المؤقت", "Stop audio on timer end"), "",
                d.optBoolean("sleep_stop", true), v -> saveKV(app, "sleep_stop", !d.optBoolean("sleep_stop", true))), 10);
            addSpaced(ctx, box, SidraSettingsRow.toggle(ctx, theme, null, theme.t("إغلاق الشاشة عند الانتهاء", "Sleep display when done"), "",
                d.optBoolean("sleep_off", false), v -> saveKV(app, "sleep_off", !d.optBoolean("sleep_off", false))), 12);

            // 6-Channel Ambient Sound Mixer
            box.addView(SidraSectionHeader.create(ctx, theme, theme.t("خلطة الأصوات الهادئة", "Ambient Sound Mixer"), false));
            JSONObject mx = d.optJSONObject("mix");
            if (mx == null) mx = new JSONObject();
            JSONObject finalMx = mx;
            String[][] tracks = {
                {"rain", theme.t("صوت المطر", "Rain")},
                {"sea", theme.t("أمواج البحر", "Ocean waves")},
                {"birds", theme.t("زقزقة الطيور", "Birds")},
                {"fire", theme.t("المدفأة", "Fireplace")},
                {"wind", theme.t("نسيم هادئ", "Gentle wind")}
            };
            // a newer TV sends its whole list of sounds; the five above are what an older one is known to have
            org.json.JSONArray sounds = d.optJSONArray("sounds");
            if (sounds != null && sounds.length() > 0) {
                tracks = new String[sounds.length()][];
                for (int i = 0; i < sounds.length(); i++) {
                    org.json.JSONArray one = sounds.optJSONArray(i);
                    tracks[i] = new String[] {one.optString(0), one.optString(1)};
                }
            }
            for (String[] tr : tracks) {
                int cur = finalMx.optInt(tr[0], 0);
                addSpaced(ctx, box, new SidraGlassSlider(ctx, theme, tr[1], cur, 0, 100, 10, "%", val -> {
                    try {
                        JSONObject next = new JSONObject(finalMx.toString());
                        if (val > 0) next.put(tr[0], val);
                        else next.remove(tr[0]);
                        if (next.length() > 5) { app.toast(theme.t("الخلطة تتسع لخمسة أصوات", "A mix holds five sounds")); return; }
                        app.saveDomain("scenes", new JSONObject().put("mix", next), null, null);
                    } catch (Exception ignored) {}
                }), 10);
            }
        });
        return root;
    }

    private static void saveKV(AppController app, String k, Object v) {
        try { app.saveDomain("scenes", new JSONObject().put(k, v), null, null); } catch (Exception ignored) {}
    }

    private static void addSpaced(Context ctx, LinearLayout parent, View child, int bottomDp) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = SidraTokens.dp(ctx, bottomDp);
        parent.addView(child, lp);
    }
}
