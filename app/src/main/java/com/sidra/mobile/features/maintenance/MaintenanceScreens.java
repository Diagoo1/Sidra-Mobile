package com.sidra.mobile.features.maintenance;

import java.util.HashSet;
import java.util.Set;
import android.content.Context;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;
import com.sidra.mobile.BuildConfig;
import com.sidra.mobile.app.AppController;
import com.sidra.mobile.core.installer.EditionPackageProvider;
import com.sidra.mobile.core.installer.TvInstaller;
import com.sidra.mobile.core.installer.TvPackageProvider;
import com.sidra.mobile.designsystem.SidraPageHeader;
import com.sidra.mobile.designsystem.SidraSectionHeader;
import com.sidra.mobile.designsystem.controls.SidraChipGroup;
import com.sidra.mobile.designsystem.controls.SidraProgressBar;
import com.sidra.mobile.designsystem.controls.SidraSegmentedControl;
import com.sidra.mobile.designsystem.controls.SidraSettingsRow;
import com.sidra.mobile.designsystem.dialogs.SidraBottomSheet;
import com.sidra.mobile.designsystem.dialogs.SidraGlassDialog;
import com.sidra.mobile.designsystem.theme.SidraTheme;
import com.sidra.mobile.designsystem.tokens.SidraTokens;
import com.sidra.mobile.features.home.OfflineCard;
import java.util.Locale;
import org.json.JSONArray;
import org.json.JSONObject;

/**
 * TV Accessibility, Direct Device Storage/RAM Cleanup, Backup, Profiles & Edition Manager V4:
 * - Unified MB units across Used / Free / Total storage, RAM, Sidra footprint, and Edition cache
 * - Direct mobile cleanup actions (clean_temp via Storage.cleanTemporary, clean_ram via DeviceStatus.clean)
 * - Direct TV downloads breakdown sheet without forcing TV Activity navigation
 */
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
            addSpaced(ctx, box, SidraSettingsRow.toggle(ctx, theme, null, theme.t("الرجوع من الرئيسية يفتح اللانشر الآخر", "Back on Home opens the other launcher"), "",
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

        final Runnable[] reload = {null};
        reload[0] = () -> app.fetchDomain("device", d -> {
            box.removeAllViews();
            if (d == null || d.optBoolean("offline") || d.optBoolean("auth")) {
                box.addView(OfflineCard.create(ctx, app, d != null && d.optBoolean("auth")));
                addEditionCard(ctx, app, theme, box);
                return;
            }
            int total = Math.max(1, d.optInt("total_mb", 0));
            int free = Math.max(0, d.optInt("free_mb", 0));
            int used = Math.max(0, d.optInt("used_mb", total - free));
            int usedPct = Math.min(100, Math.max(4, Math.round((used * 100f) / total)));
            int ramU = d.optInt("ram_used_mb", 0), ramT = d.optInt("ram_total_mb", 0);
            int tempKb = d.optInt("temp_kb", 0);
            int sidraMb = d.optInt("sidra_mb", 0);

            String storageBreakdown = theme.t("المستخدم: ", "Used: ") + "\u2068" + used + " MB\u2069 · "
                + theme.t("المتاح: ", "Free: ") + "\u2068" + free + " MB\u2069 · "
                + theme.t("الإجمالي: ", "Total: ") + "\u2068" + total + " MB\u2069";

            addSpaced(ctx, box, new SidraProgressBar(ctx, theme,
                theme.t("مساحة التخزين على التلفزيون", "TV Storage Usage"),
                "\u2068" + usedPct + "%\u2069",
                storageBreakdown,
                usedPct), 12);

            if (ramT > 0) {
                int ramPct = Math.min(100, Math.max(4, Math.round((ramU * 100f) / ramT)));
                addSpaced(ctx, box, new SidraProgressBar(ctx, theme,
                    theme.t("الذاكرة العشوائية (RAM)", "TV Memory (RAM)"),
                    "\u2068" + ramU + " / " + ramT + " MB\u2069",
                    theme.t("حجم ملفات سِدرة: ", "SIDRA data: ") + "\u2068" + sidraMb + " MB\u2069",
                    ramPct), 14);
            }

            // Direct Mobile Cleanup & File Breakdown (No need to open TV Activity)
            box.addView(SidraSectionHeader.create(ctx, theme, theme.t("التنظيف المباشر وإدارة الملفات", "Direct Cleanup & Files"), false));
            addSpaced(ctx, box, SidraSettingsRow.action(ctx, theme, "sparkle",
                theme.t("تنظيف الملفات المؤقتة والكاش", "Clean Temporary Cache"),
                theme.t("الملفات المؤقتة الحالية: ", "Current temp files: ") + "\u2068" + formatKbToMb(tempKb) + "\u2069",
                theme.t("تنظيف الآن", "Clean"), v -> {
                    try {
                        app.saveDomain("device", new JSONObject().put("action", "clean_temp"),
                            theme.t("تم تنظيف الملفات المؤقتة على التلفزيون", "TV temp cache cleaned"), () -> reload[0].run());
                    } catch (Exception ignored) {}
                }), 10);

            addSpaced(ctx, box, SidraSettingsRow.action(ctx, theme, "waveform",
                theme.t("تحرير ذاكرة التلفزيون (RAM)", "Free TV Memory (RAM)"),
                theme.t("إغلاق العمليات الخلفية غير المستخدمة", "Close idle background processes"),
                theme.t("تحرير", "Boost"), v -> {
                    try {
                        app.saveDomain("device", new JSONObject().put("action", "clean_ram"),
                            theme.t("تم تحرير الذاكرة على التلفزيون", "TV RAM freed"), () -> reload[0].run());
                    } catch (Exception ignored) {}
                }), 10);

            JSONArray dls = d.optJSONArray("downloads");
            addSpaced(ctx, box, SidraSettingsRow.action(ctx, theme, "hard_drives",
                theme.t("ملفات وتنزيلات سِدرة", "SIDRA Downloads & Files"),
                (dls != null ? dls.length() : 0) + " " + theme.t("حزم محفوظة على التلفزيون", "downloaded packs on TV"),
                theme.t("عرض", "Inspect"), v -> openDownloadsSheet(ctx, app, dls)), 14);

            // TV Info, Profiles, Backup, Inputs
            box.addView(SidraSectionHeader.create(ctx, theme, theme.t("الجهاز والنسخ الاحتياطي", "Device, Profiles & Backup"), false));
            String tvVer = d.optString("tv_version_name", "");
            String info = d.optString("model", "Android TV") + " · API " + d.optInt("sdk", 0)
                + (tvVer.isEmpty() ? "" : (" · Sidra " + tvVer))
                + (app.currentIp().isEmpty() ? "" : (" · " + app.currentIp()));
            addSpaced(ctx, box, SidraSettingsRow.action(ctx, theme, "house",
                theme.t("إصلاح وتأكيد زر الهوم (ADB)", "Fix & Verify Home Button (ADB)"),
                theme.t("يعيّن سِدرة، يعطّل اللانشر المنافس بأمان، ويختبر زر الهوم مع استرجاع تلقائي", "Sets Sidra, disables competing launcher safely & verifies Home key with rollback"),
                theme.t("إصلاح", "Repair"), v -> runHomeRepair(ctx, app, theme)), 10);

            addSpaced(ctx, box, SidraSettingsRow.action(ctx, theme, "television",
                theme.t("فتح صفحة الإصلاح على التلفزيون", "Open the Fix page on the TV"), "\u2068" + info + "\u2069", null,
                v -> saveKV(app, "action", "open_fix")), 10);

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
                    }), 10);
            }

            addSpaced(ctx, box, SidraSettingsRow.action(ctx, theme, "cloud_arrow_down",
                theme.t("حفظ نسخة احتياطية الآن", "Save Backup on TV"),
                d.optInt("admin_left", 0) > 0
                    ? theme.t("صلاحية النسخ مفتوحة وجاهزة", "Backup window open")
                    : theme.t("افتح صلاحية النسخ من إعدادات التلفزيون", "Allow backup in TV settings"),
                theme.t("نسخ", "Backup"), v -> {
                    if (d.optInt("admin_left", 0) > 0) saveKV(app, "action", "backup_save");
                    else app.toast(theme.t("افتح صلاحية النسخ من إعدادات التلفزيون أولًا", "Allow backup in TV settings first"));
                }), 10);

            addSpaced(ctx, box, SidraSettingsRow.action(ctx, theme, "cloud_arrow_down",
                theme.t("تنزيل النسخة إلى الهاتف", "Download a copy to the phone"),
                d.optInt("admin_left", 0) > 0
                    ? theme.t("صلاحية النسخ مفتوحة وجاهزة", "Backup window open")
                    : theme.t("يلزم فتح صلاحية النسخ من التلفزيون", "Backup must be allowed on the TV"), theme.t("تنزيل", "Save"),
                v -> app.saveBackupToPhone()), 10);
            addSpaced(ctx, box, SidraSettingsRow.action(ctx, theme, "hard_drives",
                theme.t("إرسال نسخة من الهاتف", "Send a copy from the phone"),
                theme.t("تُطبَّق من التلفزيون بعد وصولها", "It is applied on the TV"), theme.t("اختيار", "Choose"),
                v -> app.sendBackupToTv()), 10);

            addSpaced(ctx, box, SidraSettingsRow.action(ctx, theme, "squares_four",
                theme.t("إخفاء تطبيقات من الرئيسية", "Hide apps from home"), "", theme.t("اختيار", "Choose"),
                v -> com.sidra.mobile.features.design.DesignScreen.hiddenApps(ctx, app)), 10);

            addSpaced(ctx, box, SidraSettingsRow.action(ctx, theme, "gear_six",
                theme.t("معالج الإعداد على التلفزيون", "Setup wizard on the TV"), "", theme.t("فتح", "Open"),
                v -> saveKV(app, "action", "open_setup")), 10);

            addSpaced(ctx, box, SidraSettingsRow.action(ctx, theme, "users_three",
                theme.t("تطبيقات الضيوف", "Guest apps"), theme.t("التطبيقات المتاحة في وضع الضيافة", "Apps left open in guest mode"),
                theme.t("اختيار", "Choose"), v -> {
                    LinearLayout sheet = new LinearLayout(ctx);
                    sheet.setOrientation(LinearLayout.VERTICAL);
                    Set<String> guest = new HashSet<>();
                    JSONArray g = d.optJSONArray("guest_apps");
                    for (int i = 0; g != null && i < g.length(); i++) guest.add(g.optString(i));
                    app.api().getApps(app.currentIp(), r -> {
                        JSONArray items = r != null ? r.optJSONArray("items") : null;
                        for (int i = 0; items != null && i < items.length(); i++) {
                            JSONObject it = items.optJSONObject(i);
                            if (it == null) continue;
                            String pkg = it.optString("p", "");
                            addSpaced(ctx, sheet, SidraSettingsRow.toggle(ctx, theme, null, it.optString("n", pkg), "",
                                guest.contains(pkg), x -> saveKV(app, "guest_app_toggle", pkg)), 6);
                        }
                    });
                    SidraBottomSheet.show(ctx, theme, theme.t("تطبيقات الضيوف", "Guest apps"), sheet);
                }), 10);

            addSpaced(ctx, box, SidraSettingsRow.action(ctx, theme, "sliders_horizontal",
                theme.t("مصادر الإدخال ", "TV Inputs ") + "\u2068HDMI\u2069",
                theme.t("التبديل بين مداخل التلفزيون", "Switch between TV inputs"), null,
                v -> saveKV(app, "action", "open_sources")), 14);

            addEditionCard(ctx, app, theme, box);
        });
        reload[0].run();
        return root;
    }

    private static void openDownloadsSheet(Context ctx, AppController app, JSONArray dls) {
        SidraTheme theme = app.theme();
        LinearLayout box = new LinearLayout(ctx);
        box.setOrientation(LinearLayout.VERTICAL);
        if (dls == null || dls.length() == 0) {
            TextView tv = new TextView(ctx);
            tv.setText(theme.t("لا توجد حزم إضافية منزّلة حاليًا على التلفزيون.", "No downloaded packs on TV currently."));
            tv.setTextColor(SidraTokens.INK_2);
            tv.setTextSize(14f);
            tv.setTypeface(theme.regular());
            addSpaced(ctx, box, tv, 12);
        } else {
            for (int i = 0; i < dls.length(); i++) {
                JSONObject it = dls.optJSONObject(i);
                if (it == null) continue;
                addSpaced(ctx, box, SidraSettingsRow.action(ctx, theme, "hard_drives",
                    it.optString("name", ""), it.optString("note", "") + " · \u2068" + formatKbToMb(it.optInt("kb", 0)) + "\u2069",
                    null, v -> {}), 8);
            }
        }
        addSpaced(ctx, box, SidraSettingsRow.action(ctx, theme, "sliders_horizontal",
            theme.t("فتح مدير التخزين الكامل على التلفزيون", "Open Full TV Storage Manager"),
            theme.t("لإزالة التطبيقات أو ملفات النظام التي تتطلب صلاحية التلفزيون", "For OS-level app/file removal on TV"),
            theme.t("فتح", "Open"), v -> saveKV(app, "action", "open_storage")), 8);
        SidraBottomSheet.show(ctx, theme, theme.t("ملفات وتنزيلات سِدرة", "SIDRA Downloads & Files"), box);
    }

    private static String formatKbToMb(int kb) {
        if (kb < 1024) return kb + " KB";
        return String.format(Locale.US, "%.1f MB", kb / 1024.0);
    }

    private static void addEditionCard(Context ctx, AppController app, SidraTheme theme, LinearLayout box) {
        TvPackageProvider prov = new EditionPackageProvider();
        box.addView(SidraSectionHeader.create(ctx, theme, theme.t("إصدار تطبيق الموبايل وحزمة التلفزيون", "Mobile Edition & TV Package"), false));
        long cached = prov.cachedBytes(ctx);
        String mb = String.format(Locale.US, "%.1f MB", cached / 1048576.0);
        String sub = prov.isOfflineReady()
            ? theme.t("حزمة التلفزيون مدمجة وموثّقة دون إنترنت (", "Verified offline TV package bundled (") + mb + ")"
            : (cached > 0
                ? theme.t("سدرة لايت — نسخة تلفزيون موثّقة محفوظة محليًا (", "Sidra Lite — verified cached TV package (") + mb + ")"
                : theme.t("سدرة لايت — خفيفة الحجم (تُنزّل حزمة التلفزيون عند الحاجة فقط)", "Sidra Lite — ultra-light (downloads TV package on demand)"));
        String actionTxt = (!prov.isOfflineReady() && cached > 0) ? theme.t("مسح الكاش", "Clear Cache") : null;
        String appTitle = BuildConfig.IS_FULL_EDITION
            ? theme.t("سدرة", "Sidra")
            : theme.t("سدرة لايت", "Sidra Lite");
        String signTag = BuildConfig.IS_PRODUCTION_SIGNED ? "" : theme.t(" · نسخة اختبار محلية", " · Local Test Build");
        addSpaced(ctx, box, SidraSettingsRow.action(ctx, theme, "cloud_arrow_down",
            appTitle + " · v" + BuildConfig.VERSION_NAME + signTag,
            sub, actionTxt, v -> {
                if (!prov.isOfflineReady() && cached > 0) {
                    prov.clearCache(ctx);
                    app.toast(theme.t("تم مسح حزمة التلفزيون المؤقتة", "Cached TV package cleared"));
                    app.openSub("set_device");
                }
            }), 16);
    }

    private static void runHomeRepair(Context ctx, AppController app, SidraTheme theme) {
        String ip = app.currentIp();
        if (ip == null || ip.isEmpty()) {
            app.toast(theme.t("اتصل بالتلفزيون أولًا", "Connect to TV first"));
            return;
        }
        com.sidra.mobile.core.Report.target(ctx, ip);
        app.toast(theme.t("جارٍ إصلاح واختبار زر الهوم عبر ADB — وافق على شاشة التلفزيون إن طُلب", "Repairing & verifying Home via ADB — approve TV prompt if shown"));
        new Thread(() -> {
            TvInstaller.ActivationResult res;
            try (TvInstaller tv = new TvInstaller(null)) {
                res = tv.repairHome(ip);
            }
            if (!res.success()) com.sidra.mobile.core.Report.note(ctx, "home", res.detail());
            new android.os.Handler(android.os.Looper.getMainLooper()).post(() -> {
                if (!res.success()) {
                    com.sidra.mobile.core.Report.offer(ctx, theme, theme.t("لم ينجح إصلاح زر الهوم", "Home Button Repair Failed"),
                        res.message(theme.isArabic()), "Home repair: " + res.detail());
                    return;
                }
                SidraGlassDialog.confirm(ctx, theme,
                    res.success()
                        ? theme.t("تم إصلاح زر الهوم بنجاح", "Home Button Verified")
                        : theme.t("لم ينجح إصلاح زر الهوم", "Home Button Repair Failed"),
                    res.message(theme.isArabic()),
                    res.success() ? "check_bold" : "house",
                    theme.t("حسنًا", "OK"),
                    () -> {},
                    null, null, null);
            });
        }, "sidra-mobile-fix-home").start();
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
