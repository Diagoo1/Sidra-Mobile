package com.sidra.mobile.features.maintenance;

import android.content.Context;
import android.view.View;
import android.widget.LinearLayout;
import com.sidra.mobile.BuildConfig;
import com.sidra.mobile.app.AppController;
import com.sidra.mobile.core.installer.EditionPackageProvider;
import com.sidra.mobile.core.installer.TvPackageProvider;
import com.sidra.mobile.designsystem.SidraPageHeader;
import com.sidra.mobile.designsystem.SidraSectionHeader;
import com.sidra.mobile.designsystem.controls.SidraChipGroup;
import com.sidra.mobile.designsystem.controls.SidraProgressBar;
import com.sidra.mobile.designsystem.controls.SidraSegmentedControl;
import com.sidra.mobile.designsystem.controls.SidraSettingsRow;
import com.sidra.mobile.designsystem.theme.SidraTheme;
import com.sidra.mobile.designsystem.tokens.SidraTokens;
import com.sidra.mobile.features.home.OfflineCard;
import org.json.JSONArray;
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
            box.addView(SidraSectionHeader.create(ctx, theme, theme.t("لغة التلفزيون والأرقام", "TV Language & Numerals"), true));
            addSpaced(ctx, box, new SidraSegmentedControl(ctx, theme, d.optString("lang", "ar"),
                new String[][]{{"ar", "العربية"}, {"en", "English"}}, val -> saveKV(app, "lang", val)), 10);

            addSpaced(ctx, box, new SidraSegmentedControl(ctx, theme, d.optString("digits", ""),
                new String[][]{{"", theme.t("أرقام عربية (١٢٣)", "Arabic Digits")}, {"en", theme.t("أرقام غربية (123)", "Western Digits")}},
                val -> saveKV(app, "digits", val)), 12);

            addSpaced(ctx, box, new SidraChipGroup(ctx, theme, theme.t("حجم خط التلفزيون", "TV Font Scale"),
                String.valueOf(d.optInt("font_size", 100)),
                new String[][]{{"85", "85%"}, {"90", "90%"}, {"95", "95%"}, {"100", "100%"}, {"105", "105%"}, {"110", "110%"}},
                val -> saveKV(app, "font_size", Integer.parseInt(val))), 12);

            addSpaced(ctx, box, SidraSettingsRow.toggle(ctx, theme, null, theme.t("نظام ٢٤ ساعة", "24-hour clock"), "",
                d.optBoolean("clock24"), v -> saveKV(app, "clock24", !d.optBoolean("clock24"))), 10);
            addSpaced(ctx, box, SidraSettingsRow.toggle(ctx, theme, null, theme.t("زر الرجوع يعيد للرئيسية", "Back key returns to Home"), "",
                d.optBoolean("back_home"), v -> saveKV(app, "back_home", !d.optBoolean("back_home"))), 10);
            addSpaced(ctx, box, SidraSettingsRow.toggle(ctx, theme, null, theme.t("التنقل السلس", "Gliding navigation"), "",
                d.optBoolean("nav_motion"), v -> saveKV(app, "nav_motion", !d.optBoolean("nav_motion"))), 10);
            addSpaced(ctx, box, SidraSettingsRow.toggle(ctx, theme, null, theme.t("تقليل الحركة", "Reduce motion"), "",
                d.optBoolean("reduce_motion"), v -> saveKV(app, "reduce_motion", !d.optBoolean("reduce_motion"))), 10);
            addSpaced(ctx, box, SidraSettingsRow.toggle(ctx, theme, null, theme.t("تباين عالٍ", "High contrast"), "",
                d.optBoolean("high_contrast"), v -> saveKV(app, "high_contrast", !d.optBoolean("high_contrast"))), 10);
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
                addEditionCard(ctx, app, theme, box);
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

            String tvVer = d.optString("tv_version_name", "");
            String info = d.optString("model", "Android TV") + " · API " + d.optInt("sdk", 0)
                + (tvVer.isEmpty() ? "" : (" · Sidra " + tvVer))
                + (app.currentIp().isEmpty() ? "" : (" · " + app.currentIp()));
            addSpaced(ctx, box, SidraSettingsRow.action(ctx, theme, "television",
                theme.t("معلومات التلفزيون والتشخيص", "TV Information & Diagnostics"), "\u2068" + info + "\u2069", null,
                v -> saveKV(app, "action", "open_fix")), 12);

            // Profiles Switcher (respecting TV PIN security boundary)
            JSONArray profs = d.optJSONArray("profiles");
            if (profs != null && profs.length() > 1) {
                boolean hasPin = d.optBoolean("has_pin");
                int curProf = d.optInt("profile", 0);
                String[][] pOpts = new String[profs.length()][2];
                for (int i = 0; i < profs.length(); i++) {
                    pOpts[i][0] = String.valueOf(i);
                    pOpts[i][1] = profs.optString(i, "Profile " + (i + 1));
                }
                addSpaced(ctx, box, new SidraChipGroup(ctx, theme,
                    theme.t("الملفات الشخصية على التلفزيون", "TV Profiles")
                        + (hasPin ? theme.t(" (محمية بـ PIN)", " (PIN Protected)") : ""),
                    String.valueOf(curProf), pOpts, val -> {
                        if (hasPin) app.toast(theme.t("تبديل البروفايل محمي برمز PIN على التلفزيون", "Profile switch requires TV PIN"));
                        else saveKV(app, "profile_switch", Integer.parseInt(val));
                    }), 12);
            }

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
                v -> saveKV(app, "action", "open_sources")), 14);

            addEditionCard(ctx, app, theme, box);
        });
        return root;
    }

    private static void addEditionCard(Context ctx, AppController app, SidraTheme theme, LinearLayout box) {
        TvPackageProvider prov = new EditionPackageProvider();
        box.addView(SidraSectionHeader.create(ctx, theme, theme.t("إصدار تطبيق الموبايل وحزمة التلفزيون", "Mobile Edition & TV Package"), false));
        long cached = prov.cachedBytes(ctx);
        String mb = String.format(java.util.Locale.US, "%.1f MB", cached / 1048576.0);
        String sub = prov.isOfflineReady()
            ? theme.t("النسخة المتكاملة — حزمة التلفزيون مدمجة وموثّقة دون إنترنت (", "Full Edition — verified offline TV package bundled (") + mb + ")"
            : (cached > 0
                ? theme.t("النسخة الخفيفة — نسخة تلفزيون موثّقة محفوظة محليًا (", "Lite Edition — verified cached TV package (") + mb + ")"
                : theme.t("النسخة الخفيفة — تنزيل حزمة التلفزيون عند الحاجة فقط", "Lite Edition — downloads TV package only on demand"));
        addSpaced(ctx, box, SidraSettingsRow.action(ctx, theme, "cloud_arrow_down",
            "SIDRA Mobile " + prov.editionTitle(theme.isArabic()) + " (" + prov.editionBadge() + ") · v" + BuildConfig.VERSION_NAME,
            sub,
            (!prov.isOfflineReady() && cached > 0) ? theme.t("مسح الكاش", "Clear") : null,
            v -> {
                if (!prov.isOfflineReady() && cached > 0) {
                    prov.clearCache(ctx);
                    app.toast(theme.t("تم مسح ملف حزمة التلفزيون المؤقت", "Cleared cached TV package"));
                    app.openSub("set_device");
                }
            }), 12);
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
