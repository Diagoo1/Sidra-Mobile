package com.sidra.mobile.features.settings;

import android.app.Dialog;
import android.content.Context;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;
import com.sidra.mobile.BuildConfig;
import com.sidra.mobile.app.AppController;
import com.sidra.mobile.core.updater.MobileAppUpdater;
import com.sidra.mobile.designsystem.SidraPageHeader;
import com.sidra.mobile.designsystem.SidraSectionHeader;
import com.sidra.mobile.designsystem.controls.SidraChipGroup;
import com.sidra.mobile.designsystem.controls.SidraSettingsRow;
import com.sidra.mobile.designsystem.dialogs.SidraBottomSheet;
import com.sidra.mobile.designsystem.glass.SidraGlassDrawable;
import com.sidra.mobile.designsystem.icons.SidraIcons;
import com.sidra.mobile.designsystem.motion.SidraMotion;
import com.sidra.mobile.designsystem.theme.SidraTheme;
import com.sidra.mobile.designsystem.tokens.SidraTokens;

public final class SettingsScreen {
    public static View create(Context ctx, AppController app) {
        SidraTheme theme = app.theme();
        LinearLayout root = new LinearLayout(ctx);
        root.setOrientation(LinearLayout.VERTICAL);

        root.addView(SidraSectionHeader.create(ctx, theme, theme.t("تطبيق الموبايل", "Mobile App"), true));
        addSpaced(ctx, root, SidraSettingsRow.action(ctx, theme, "palette",
            theme.t("لون التمييز والمظهر", "Accent Color & Feel"),
            theme.t("تلوين زجاجي خفيف، الحركة والاهتزاز اللمسي", "Subtle glass tint, motion & haptics"),
            null, v -> app.openSub("set_accent")), 12);
        addSpaced(ctx, root, SidraSettingsRow.action(ctx, theme, "translate",
            theme.t("اللغة والاتجاه", "Language & Direction"),
            theme.isArabic() ? "العربية (RTL)" : "English (LTR)",
            null, v -> openLanguageSheet(ctx, app)), 12);

        root.addView(SidraSectionHeader.create(ctx, theme, theme.t("إدارة التلفزيون", "TV Management"), false));
        addSpaced(ctx, root, SidraSettingsRow.action(ctx, theme, "television",
            theme.t("كل خواص التلفزيون", "All TV features"),
            theme.t("التطبيقات والوضع الليلي والملفات والروتين والتحديثات", "Apps, night mode, profiles, routines, updates"),
            null, v -> app.openSub("tvx:")), 12);
        addSpaced(ctx, root, SidraSettingsRow.action(ctx, theme, "squares_four",
            theme.t("الكروت العائمة", "Floating Cards"),
            theme.t("كروت الصلاة والساعة والأذكار فوق التطبيقات بحماية OLED", "Prayer, clock & adhkar TV overlays with OLED care"),
            null, v -> app.openSub("floating_cfg")), 12);
        addSpaced(ctx, root, SidraSettingsRow.action(ctx, theme, "puzzle_piece",
            theme.t("إضافات سِدرة", "Sidra Add-ons"),
            theme.t("القرآن والذكر، العائلة، والمظهر والأدوات", "Quran & Dhikr, Family, Look & Tools"),
            null, v -> app.openSub("set_addons")), 12);
        addSpaced(ctx, root, SidraSettingsRow.action(ctx, theme, "broom",
            theme.t("المساحة والتنظيف", "Storage & Cleanup"),
            theme.t("إدارة ملفات الجهاز، النسخ الاحتياطي و ", "Device storage, backup & ") + "\u2068HDMI\u2069",
            null, v -> app.openSub("set_device")), 12);
        addSpaced(ctx, root, SidraSettingsRow.action(ctx, theme, "translate",
            theme.t("لغة التلفزيون", "TV Language"),
            theme.t("اللغة وإمكانية الوصول", "Language & accessibility"),
            null, v -> app.openSub("set_a11y")), 14);

        // Quick 3-tile Visual Swatch Picker (matches approved visual reference: equal glass cards with circular swatches!)
        root.addView(SidraSectionHeader.create(ctx, theme, theme.t("مظهر التمييز الزجاجي", "Glass Accent Preset"), false));
        String[][] presets = {
            {"#DCE1E9", theme.t("كلاسيك", "Classic"), "#CBB896"},
            {"#62C29E", theme.t("زمردي", "Emerald"), "#3B8A68"},
            {"#92B9E6", theme.t("ليلي", "Midnight"), "#2F435E"}
        };
        LinearLayout swatchRow = new LinearLayout(ctx);
        swatchRow.setOrientation(LinearLayout.HORIZONTAL);
        String curHex = theme.accentHex();
        for (int i = 0; i < presets.length; i++) {
            final String hex = presets[i][0];
            final String lbl = presets[i][1];
            final String dotCol = presets[i][2];
            boolean selected = curHex.equalsIgnoreCase(hex);

            LinearLayout tile = new LinearLayout(ctx);
            tile.setOrientation(LinearLayout.VERTICAL);
            tile.setGravity(Gravity.CENTER);
            int vp = SidraTokens.dp(ctx, 14), hp = SidraTokens.dp(ctx, 10);
            tile.setPadding(hp, vp, hp, vp);
            tile.setClickable(true);
            tile.setFocusable(true);
            tile.setBackground(new SidraGlassDrawable(ctx,
                selected ? SidraGlassDrawable.Tier.LENS : SidraGlassDrawable.Tier.SURFACE,
                theme.accent(), SidraTokens.R_CARD).selected(selected));

            View dot = new View(ctx);
            int dsz = SidraTokens.dp(ctx, 28);
            GradientDrawable dg = new GradientDrawable();
            dg.setShape(GradientDrawable.OVAL);
            dg.setColor(Color.parseColor(dotCol));
            dg.setStroke(SidraTokens.dp(ctx, selected ? 2 : 1), selected ? 0xFFFFFFFF : 0x55FFFFFF);
            dot.setBackground(dg);
            LinearLayout.LayoutParams dlp = new LinearLayout.LayoutParams(dsz, dsz);
            dlp.bottomMargin = SidraTokens.dp(ctx, 8);
            tile.addView(dot, dlp);

            TextView tv = new TextView(ctx);
            tv.setText(lbl);
            tv.setTextColor(selected ? SidraTokens.INK : SidraTokens.INK_2);
            tv.setTextSize(13f);
            tv.setTypeface(selected ? theme.bold() : theme.semibold());
            tv.setGravity(Gravity.CENTER);
            tv.setMaxLines(1);
            tile.addView(tv);

            tile.setOnClickListener(v -> {
                theme.setAccentHex(hex);
                app.toast(theme.t("تم تطبيق مظهر ", "Applied ") + lbl);
                app.refreshAllChrome();
            });
            SidraMotion.attachPressScale(tile, theme);

            LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
            if (i > 0) tlp.setMarginStart(SidraTokens.dp(ctx, 10));
            swatchRow.addView(tile, tlp);
        }
        addSpaced(ctx, root, swatchRow, 14);

        root.addView(SidraSectionHeader.create(ctx, theme, theme.t("عن التطبيق والتحديثات", "About & Updates"), false));
        addSpaced(ctx, root, SidraSettingsRow.action(ctx, theme, "user_circle",
            theme.t("عن المطوّر", "About Developer"),
            theme.t("طارق صادق · التواصل والدعم", "Tarek Sadek · Contact & support"),
            null, v -> app.openSub("about_dev")), 12);
        addSpaced(ctx, root, SidraSettingsRow.action(ctx, theme, "bug",
            theme.t("الإبلاغ عن مشكلة", "Report a problem"),
            theme.t("يُجهّز تقريرًا للمطوّر على واتساب أو GitHub", "Prepares a report to send on WhatsApp or GitHub"),
            null, v -> com.sidra.mobile.core.Report.show(ctx, theme, "")), 12);
        String verSub = theme.t("الإصدار ", "Version ") + MobileAppUpdater.currentDisplayVersion()
            + (BuildConfig.IS_FULL_EDITION ? "" : " · Lite");
        addSpaced(ctx, root, SidraSettingsRow.action(ctx, theme, "cloud_arrow_down",
            theme.t("تحديثات سِدرة للموبايل", "Sidra Mobile Updates"),
            verSub,
            theme.t("تحقق", "Check"), v -> MobileAppUpdater.checkForUpdate(ctx, theme, app::toast)), 14);

        return root;
    }

    public static void openLanguageSheet(Context ctx, AppController app) {
        SidraTheme theme = app.theme();
        LinearLayout box = new LinearLayout(ctx);
        box.setOrientation(LinearLayout.VERTICAL);
        Dialog[] dlgRef = new Dialog[1];

        View arRow = new SidraSettingsRow(ctx, theme, "globe", "العربية", "واجهة عربية كاملة من اليمين لليسار (RTL)",
            theme.isArabic() ? SidraIcons.view(ctx, "check_bold", 20, theme.accent()) : null);
        arRow.setOnClickListener(v -> {
            theme.setArabic(true);
            if (dlgRef[0] != null) dlgRef[0].dismiss();
            app.refreshAllChrome();
        });
        addSpaced(ctx, box, arRow, 10);

        View enRow = new SidraSettingsRow(ctx, theme, "globe", "English", "Left-to-right English interface (LTR)",
            !theme.isArabic() ? SidraIcons.view(ctx, "check_bold", 20, theme.accent()) : null);
        enRow.setOnClickListener(v -> {
            theme.setArabic(false);
            if (dlgRef[0] != null) dlgRef[0].dismiss();
            app.refreshAllChrome();
        });
        box.addView(enRow);

        dlgRef[0] = SidraBottomSheet.show(ctx, theme, theme.t("اختر لغة التطبيق", "Select App Language"), box);
    }

    public static View createAccent(Context ctx, AppController app) {
        SidraTheme theme = app.theme();
        LinearLayout root = new LinearLayout(ctx);
        root.setOrientation(LinearLayout.VERTICAL);

        addSpaced(ctx, root, new SidraPageHeader(ctx, theme, theme.t("لون التمييز والمظهر", "Accent Color & Feel"), v -> app.closeSub()), 18);

        LinearLayout barCard = new LinearLayout(ctx);
        barCard.setOrientation(LinearLayout.VERTICAL);
        int pad = SidraTokens.dp(ctx, 16);
        barCard.setPadding(pad, pad, pad, pad);
        barCard.setBackground(new SidraGlassDrawable(ctx, SidraGlassDrawable.Tier.SURFACE, theme.accent(), SidraTokens.R_CARD));

        SidraChipGroup.FlowLayout flow = new SidraChipGroup.FlowLayout(ctx, SidraTokens.dp(ctx, 14), SidraTokens.dp(ctx, 14));
        String curHex = theme.accentHex();
        for (String[] a : SidraTheme.ACCENTS) {
            String hex = a[0];
            boolean on = curHex.equalsIgnoreCase(hex);
            View dot = new View(ctx);
            int sz = SidraTokens.dp(ctx, 42);
            dot.setLayoutParams(new LinearLayout.LayoutParams(sz, sz));
            GradientDrawable dg = new GradientDrawable();
            dg.setShape(GradientDrawable.OVAL);
            dg.setColor(Color.parseColor(hex));
            dg.setStroke(SidraTokens.dp(ctx, on ? 3 : 2), on ? 0xFFFFFFFF : 0x42FFFFFF);
            dot.setBackground(dg);
            dot.setClickable(true);
            dot.setOnClickListener(v -> {
                theme.setAccentHex(hex);
                app.toast(theme.t("تم تطبيق اللون ", "Applied ") + theme.t(a[1], a[2]));
                app.refreshAllChrome();
            });
            SidraMotion.attachPressScale(dot, theme);
            flow.addView(dot);
        }
        barCard.addView(flow, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
        addSpaced(ctx, root, barCard, 14);

        if (!SidraTheme.DEFAULT_ACCENT.equalsIgnoreCase(curHex)) {
            addSpaced(ctx, root, SidraSettingsRow.action(ctx, theme, "palette",
                theme.t("استعادة اللون الافتراضي", "Reset to Default Accent"),
                theme.t("الفضي الزجاجي المحايد", "Neutral Glass Silver"),
                theme.t("استعادة", "Reset"), v -> {
                    theme.setAccentHex(SidraTheme.DEFAULT_ACCENT);
                    app.toast(theme.t("تمت استعادة الفضي الزجاجي", "Restored Glass Silver"));
                    app.refreshAllChrome();
                }), 12);
        }

        addSpaced(ctx, root, SidraSettingsRow.toggle(ctx, theme, "remote",
            theme.t("الاهتزاز اللمسي للريموت", "Remote Haptic Feedback"),
            theme.t("اهتزاز خفيف عند الضغط على أزرار الريموت", "Subtle vibration on remote key taps"),
            app.prefs().isHapticsEnabled(), v -> {
                app.prefs().setHapticsEnabled(!app.prefs().isHapticsEnabled());
                app.toast(app.prefs().isHapticsEnabled() ? theme.t("تم تفعيل الاهتزاز", "Haptics enabled") : theme.t("تم إيقاف الاهتزاز", "Haptics disabled"));
            }), 12);

        addSpaced(ctx, root, SidraSettingsRow.toggle(ctx, theme, "sparkle",
            theme.t("تمويه الزجاج (Glass Blur)", "Glass Blur"),
            theme.t("تمويه خلفية الكروت الزجاجية حيثما يدعم الجهاز", "Frosted blur behind glass surfaces where supported"),
            app.prefs().isGlassBlurEnabled(), v -> {
                app.prefs().setGlassBlurEnabled(!app.prefs().isGlassBlurEnabled());
                app.refreshAllChrome();
            }), 12);

        addSpaced(ctx, root, SidraSettingsRow.toggle(ctx, theme, "sparkle",
            theme.t("تقليل الحركة في تطبيق الموبايل", "Reduce Motion in Mobile App"),
            theme.t("تعطيل الانتقالات المتحركة لتجربة أهدأ", "Disable animated transitions"),
            app.prefs().isReduceMotion(), v -> {
                app.prefs().setReduceMotion(!app.prefs().isReduceMotion());
                app.refreshAllChrome();
            }), 12);

        return root;
    }

    public static View createLanguage(Context ctx, AppController app) {
        return create(ctx, app);
    }

    private static void addSpaced(Context ctx, LinearLayout parent, View child, int bottomDp) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = SidraTokens.dp(ctx, bottomDp);
        parent.addView(child, lp);
    }
}
