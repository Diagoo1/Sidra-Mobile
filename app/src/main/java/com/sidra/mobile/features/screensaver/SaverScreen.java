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

            addSpaced(ctx, box, new SidraChipGroup(ctx, theme, theme.t("تبدأ شاشة التوقف بعد", "Saver starts after"),
                String.valueOf(d.optInt("saver_after", 0)),
                new String[][]{{"0", theme.t("أبدًا", "Never")}, {"5", theme.t("٥ دقائق", "5m")}, {"10", theme.t("١٠ دقائق", "10m")}, {"15", theme.t("١٥ دقيقة", "15m")}, {"30", theme.t("٣٠ دقيقة", "30m")}},
                val -> saveKV(app, "saver_after", Integer.parseInt(val))), 12);

            box.addView(SidraSectionHeader.create(ctx, theme, theme.t("خلطة الأصوات الهادئة", "Ambient Sound Mixer"), false));
            JSONObject mx = d.optJSONObject("mix");
            if (mx == null) mx = new JSONObject();
            JSONObject finalMx = mx;
            String[][] tracks = {
                {"rain", theme.t("صوت المطر", "Rain")},
                {"sea", theme.t("أمواج البحر", "Ocean waves")},
                {"birds", theme.t("زقزقة الطيور", "Birds")},
                {"fire", theme.t("المدفأة", "Fireplace")},
                {"wind", theme.t("نسيم هادئ", "Gentle wind")},
                {"night", theme.t("سكون الليل", "Night breeze")}
            };
            for (String[] tr : tracks) {
                int cur = finalMx.optInt(tr[0], 0);
                addSpaced(ctx, box, new SidraGlassSlider(ctx, theme, tr[1], cur, 0, 100, 10, "%", val -> {
                    try {
                        JSONObject next = new JSONObject(finalMx.toString());
                        if (val > 0) next.put(tr[0], val);
                        else next.remove(tr[0]);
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
