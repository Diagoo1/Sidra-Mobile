package com.sidra.mobile.features.scenes;

import android.app.AlertDialog;
import android.content.Context;
import android.view.View;
import android.widget.LinearLayout;
import com.sidra.mobile.app.AppController;
import com.sidra.mobile.designsystem.SidraPageHeader;
import com.sidra.mobile.designsystem.SidraSectionHeader;
import com.sidra.mobile.designsystem.controls.SidraChipGroup;
import com.sidra.mobile.designsystem.controls.SidraSettingsRow;
import com.sidra.mobile.designsystem.theme.SidraTheme;
import com.sidra.mobile.designsystem.tokens.SidraTokens;
import com.sidra.mobile.features.home.OfflineCard;
import org.json.JSONArray;
import org.json.JSONObject;

public final class ScenesScreen {
    public static View create(Context ctx, AppController app) {
        SidraTheme theme = app.theme();
        LinearLayout root = new LinearLayout(ctx);
        root.setOrientation(LinearLayout.VERTICAL);

        LinearLayout.LayoutParams hlp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        hlp.bottomMargin = SidraTokens.dp(ctx, 18);
        root.addView(new SidraPageHeader(ctx, theme, theme.t("الخلفيات والمشاهد", "Scenes & Photos"), v -> app.closeSub()), hlp);

        LinearLayout box = new LinearLayout(ctx);
        box.setOrientation(LinearLayout.VERTICAL);
        root.addView(box, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));

        app.fetchDomain("scenes", d -> {
            box.removeAllViews();
            if (d == null || d.optBoolean("offline") || d.optBoolean("auth")) {
                box.addView(OfflineCard.create(ctx, app, d != null && d.optBoolean("auth")));
                return;
            }
            addSpaced(ctx, box, SidraSettingsRow.toggle(ctx, theme, "moon_stars", theme.t("وضع السينما", "Cinema mode"),
                theme.t("يوقف التنبيهات لمدة ٣ ساعات", "Pauses alerts for 3 hours"),
                d.optBoolean("cinema"), v -> saveKV(app, "cinema", !d.optBoolean("cinema"))), 12);
            addSpaced(ctx, box, SidraSettingsRow.toggle(ctx, theme, "sun_horizon", theme.t("الأجواء الحية", "Living atmosphere"),
                theme.t("تتغير الخلفية والإضاءة حسب الوقت والمناسبة", "Adapts look to time and occasions"),
                d.optBoolean("atmo"), v -> saveKV(app, "atmo", !d.optBoolean("atmo"))), 12);
            addSpaced(ctx, box, SidraSettingsRow.toggle(ctx, theme, "palette", theme.t("لون الزجاج التفاعلي", "Adaptive glass tint"), "",
                d.optBoolean("atmo_glass"), v -> saveKV(app, "atmo_glass", !d.optBoolean("atmo_glass"))), 12);
            addSpaced(ctx, box, SidraSettingsRow.toggle(ctx, theme, "sparkle", theme.t("تخفيف إضاءة الشاشة", "Ambient screen dimmer"), "",
                d.optBoolean("atmo_dim"), v -> saveKV(app, "atmo_dim", !d.optBoolean("atmo_dim"))), 12);

            addSpaced(ctx, box, new SidraChipGroup(ctx, theme, theme.t("اختيار الجو", "Choose mood"), d.optString("atmo_now", ""),
                new String[][]{
                    {"", theme.t("تلقائي", "Auto")}, {"dawn", theme.t("الفجر", "Dawn")}, {"day", theme.t("النهار", "Day")},
                    {"sunset", theme.t("الغروب", "Sunset")}, {"night", theme.t("الليل", "Night")},
                    {"friday", theme.t("الجمعة", "Friday")}, {"ramadan", theme.t("رمضان", "Ramadan")}
                }, val -> saveKV(app, "atmo_now", val)), 12);

            box.addView(SidraSectionHeader.create(ctx, theme, theme.t("صور البيت والكارت", "Family Photos & Photo Card"), false));
            addSpaced(ctx, box, SidraSettingsRow.action(ctx, theme, "image",
                theme.t("استيراد صورة جديدة من الهاتف", "Import New Photo from Phone"),
                theme.t("تُرسل وتُضاف مباشرة إلى صور البيت على التلفزيون", "Uploads directly to TV family photos"),
                theme.t("استيراد", "Import"), v -> app.pickPhotoForTv()), 12);
            addSpaced(ctx, box, new SidraChipGroup(ctx, theme, theme.t("عدد الصور المعروضة في الكارت", "Photos Shown in Card"),
                String.valueOf(d.optInt("photo_count", 1)),
                new String[][]{{"1", "1"}, {"2", "2"}, {"3", "3"}, {"4", "4"}, {"5", "5"}},
                val -> saveKV(app, "photo_count", Integer.parseInt(val))), 12);

            box.addView(SidraSectionHeader.create(ctx, theme, theme.t("مكتبة مشاهد العمق", "Depth Scenes Library"), false));
            JSONArray cat = d.optJSONArray("depth_catalog");
            if (cat != null) {
                for (int i = 0; i < cat.length(); i++) {
                    JSONObject sc = cat.optJSONObject(i);
                    if (sc == null) continue;
                    String id = sc.optString("id", "");
                    boolean ready = sc.optBoolean("ready", false);
                    addSpaced(ctx, box, SidraSettingsRow.action(ctx, theme, "image",
                        theme.t(sc.optString("ar", id), sc.optString("en", id)),
                        ready ? theme.t("مثبّت على التلفزيون", "Installed on TV") : theme.t("متاح للتنزيل", "Available to download"),
                        ready ? theme.t("حذف", "Remove") : theme.t("تنزيل", "Download"), v -> {
                            if (ready) {
                                new AlertDialog.Builder(ctx)
                                    .setMessage(theme.t("حذف ملفات المشهد؟", "Remove scene files?"))
                                    .setPositiveButton(theme.t("حذف", "Remove"), (dlg, w) -> saveKV(app, "depth_delete", id))
                                    .setNegativeButton(theme.t("إلغاء", "Cancel"), null).show();
                            } else {
                                try {
                                    app.saveDomain("scenes", new JSONObject().put("depth_download", id),
                                        theme.t("بدأ التنزيل على التلفزيون", "Download started on TV"), null);
                                } catch (Exception ignored) {}
                            }
                        }), 12);
                }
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
