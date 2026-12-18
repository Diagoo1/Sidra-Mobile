package com.sidra.mobile.features.maintenance;

import android.content.Context;
import android.view.View;
import android.widget.LinearLayout;
import com.sidra.mobile.app.AppController;
import com.sidra.mobile.designsystem.SidraPageHeader;
import com.sidra.mobile.designsystem.SidraSectionHeader;
import com.sidra.mobile.designsystem.controls.SidraProgressBar;
import com.sidra.mobile.designsystem.controls.SidraSegmentedControl;
import com.sidra.mobile.designsystem.controls.SidraSettingsRow;
import com.sidra.mobile.designsystem.theme.SidraTheme;
import com.sidra.mobile.designsystem.tokens.SidraTokens;
import com.sidra.mobile.features.home.OfflineCard;
import org.json.JSONObject;

public final class MaintenanceScreens {
    public static View createAccessibility(Context ctx, AppController app) {
        SidraTheme theme = app.theme();
        LinearLayout root = new LinearLayout(ctx);
        root.setOrientation(LinearLayout.VERTICAL);

        addSpaced(ctx, root, new SidraPageHeader(ctx, theme, theme.t("لغة التلفزيون وإمكانية الوصول", "TV Language & Accessibility"), v -> app.closeSub()), 18);
        LinearLayout box = new LinearLayout(ctx);
        box.setOrientation(LinearLayout.VERTICAL);
        root.addView(box, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));

        app.fetchDomain("device", d -> {
            box.removeAllViews();
            if (d == null || d.optBoolean("offline") || d.optBoolean("auth")) {
                box.addView(OfflineCard.create(ctx, app, d != null && d.optBoolean("auth")));
                return;
            }
            box.addView(SidraSectionHeader.create(ctx, theme, theme.t("لغة التلفزيون", "TV Language"), true));
            addSpaced(ctx, box, new SidraSegmentedControl(ctx, theme, d.optString("lang", "ar"),
                new String[][]{{"ar", "العربية"}, {"en", "English"}}, val -> saveKV(app, "lang", val)), 14);

            addSpaced(ctx, box, SidraSettingsRow.toggle(ctx, theme, null, theme.t("نظام ٢٤ ساعة", "24-hour clock"), "",
                d.optBoolean("clock24"), v -> saveKV(app, "clock24", !d.optBoolean("clock24"))), 12);
            addSpaced(ctx, box, SidraSettingsRow.toggle(ctx, theme, null, theme.t("التنقل السلس", "Gliding navigation"), "",
                d.optBoolean("nav_motion"), v -> saveKV(app, "nav_motion", !d.optBoolean("nav_motion"))), 12);
            addSpaced(ctx, box, SidraSettingsRow.toggle(ctx, theme, null, theme.t("تقليل الحركة", "Reduce motion"), "",
                d.optBoolean("reduce_motion"), v -> saveKV(app, "reduce_motion", !d.optBoolean("reduce_motion"))), 12);
            addSpaced(ctx, box, SidraSettingsRow.toggle(ctx, theme, null, theme.t("تباين عالٍ", "High contrast"), "",
                d.optBoolean("high_contrast"), v -> saveKV(app, "high_contrast", !d.optBoolean("high_contrast"))), 12);
        });
        return root;
    }

    public static View createDevice(Context ctx, AppController app) {
        SidraTheme theme = app.theme();
        LinearLayout root = new LinearLayout(ctx);
        root.setOrientation(LinearLayout.VERTICAL);

        addSpaced(ctx, root, new SidraPageHeader(ctx, theme, theme.t("المساحة والتنظيف والجهاز", "Device, Storage & Backup"), v -> app.closeSub()), 18);
        LinearLayout box = new LinearLayout(ctx);
        box.setOrientation(LinearLayout.VERTICAL);
        root.addView(box, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));

        app.fetchDomain("device", d -> {
            box.removeAllViews();
            if (d == null || d.optBoolean("offline") || d.optBoolean("auth")) {
                box.addView(OfflineCard.create(ctx, app, d != null && d.optBoolean("auth")));
                return;
            }
            int total = Math.max(1, d.optInt("total_mb", 0));
            int free = Math.max(0, d.optInt("free_mb", 0));
            int usedPct = Math.min(100, Math.max(4, Math.round(((total - free) * 100f) / total)));

            addSpaced(ctx, box, new SidraProgressBar(ctx, theme,
                theme.t("مساحة التخزين على التلفزيون", "TV Storage Usage"),
                free + " / " + total + " MB",
                theme.t("المساحة الحرة المتاحة للتنزيلات والمصحف والمشاهد", "Free space available for Mushaf & scenes"),
                usedPct), 14);

            String info = d.optString("model", "Android TV") + " · API " + d.optInt("sdk", 0)
                + (app.currentIp().isEmpty() ? "" : (" · " + app.currentIp()));
            addSpaced(ctx, box, SidraSettingsRow.action(ctx, theme, "television",
                theme.t("معلومات التلفزيون", "TV Information"), "\u2068" + info + "\u2069", null,
                v -> saveKV(app, "action", "open_fix")), 12);

            addSpaced(ctx, box, SidraSettingsRow.action(ctx, theme, "hard_drives",
                theme.t("إدارة ملفات الجهاز والتنظيف", "Manage Storage & Cleanup"),
                theme.t("فتح شاشة التنظيف على التلفزيون", "Open cleanup screen on TV"), null,
                v -> saveKV(app, "action", "open_storage")), 12);

            addSpaced(ctx, box, SidraSettingsRow.action(ctx, theme, "cloud_arrow_down",
                theme.t("حفظ نسخة احتياطية الآن", "Save backup on TV"),
                d.optInt("admin_left", 0) > 0
                    ? theme.t("صلاحية النسخ مفتوحة", "Backup window open")
                    : theme.t("افتح صلاحية النسخ من التلفزيون", "Allow backup on TV settings"),
                null, v -> saveKV(app, "action", "backup_save")), 12);

            addSpaced(ctx, box, SidraSettingsRow.action(ctx, theme, "sliders_horizontal",
                theme.t("مصادر الإدخال ", "TV Inputs ") + "\u2068HDMI\u2069",
                theme.t("التبديل بين مداخل التلفزيون", "Switch between TV inputs"), null,
                v -> saveKV(app, "action", "open_sources")), 12);
        });
        return root;
    }

    private static void saveKV(AppController app, String k, Object v) {
        try { app.saveDomain("device", new JSONObject().put(k, v), null, null); } catch (Exception ignored) {}
    }

    private static void addSpaced(Context ctx, LinearLayout parent, View child, int bottomDp) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = SidraTokens.dp(ctx, bottomDp);
        parent.addView(child, lp);
    }
}
