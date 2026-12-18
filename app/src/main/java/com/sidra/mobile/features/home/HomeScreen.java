package com.sidra.mobile.features.home;

import android.content.Context;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import com.sidra.mobile.app.AppController;
import com.sidra.mobile.designsystem.SidraSectionHeader;
import com.sidra.mobile.designsystem.buttons.SidraGlassButton;
import com.sidra.mobile.designsystem.cards.SidraHeroCard;
import com.sidra.mobile.designsystem.controls.SidraSettingsRow;
import com.sidra.mobile.designsystem.glass.SidraGlassDrawable;
import com.sidra.mobile.designsystem.icons.SidraIcons;
import com.sidra.mobile.designsystem.motion.SidraMotion;
import com.sidra.mobile.designsystem.theme.SidraTheme;
import com.sidra.mobile.designsystem.tokens.SidraTokens;
import org.json.JSONArray;
import org.json.JSONObject;

/**
 * Home Control Center V3:
 * - Live TV Preview Banner with ACTUAL TV backdrop fetched from /api/backdrop + live status & model
 * - Real Now-Playing Audio bar (when Quran/Radio/Ibtihal is active on TV)
 * - Favorite TV Apps Strip with REAL TV app icons loaded via TvAssetLoader (/api/appicon)
 * - 2x2 Bento customization grid
 */
public final class HomeScreen {
    public static View create(Context ctx, AppController app) {
        SidraTheme theme = app.theme();
        LinearLayout root = new LinearLayout(ctx);
        root.setOrientation(LinearLayout.VERTICAL);

        // 1. Live TV Control Center Hero Card (with actual TV backdrop thumbnail)
        LinearLayout hero = new LinearLayout(ctx);
        hero.setOrientation(LinearLayout.VERTICAL);
        int pad = SidraTokens.dp(ctx, 18);
        hero.setPadding(pad, pad, pad, pad);
        hero.setBackground(new SidraGlassDrawable(ctx, SidraGlassDrawable.Tier.ELEVATED, theme.accent(), SidraTokens.R_HERO));

        // Live 16:9 TV Backdrop Preview Frame
        FrameLayout tvFrame = new FrameLayout(ctx);
        tvFrame.setClipToOutline(true);
        GradientDrawable frameBg = new GradientDrawable(
            GradientDrawable.Orientation.TL_BR, new int[]{0xFF194248, 0xFF0A1D22});
        frameBg.setCornerRadius(SidraTokens.dpf(ctx, 16));
        tvFrame.setBackground(frameBg);
        tvFrame.setOutlineProvider(new android.view.ViewOutlineProvider() {
            @Override public void getOutline(View view, android.graphics.Outline outline) {
                outline.setRoundRect(0, 0, view.getWidth(), view.getHeight(), SidraTokens.dpf(ctx, 16));
            }
        });

        ImageView backdropIv = new ImageView(ctx);
        backdropIv.setScaleType(ImageView.ScaleType.CENTER_CROP);
        tvFrame.addView(backdropIv, new FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));

        // Subtle dark gradient overlay so TV title & status stay crisp over any real TV photo
        View scrim = new View(ctx);
        scrim.setBackground(new GradientDrawable(
            GradientDrawable.Orientation.TOP_BOTTOM, new int[]{0x3808191E, 0xCC08191E}));
        tvFrame.addView(scrim, new FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));

        LinearLayout tvInfo = new LinearLayout(ctx);
        tvInfo.setOrientation(LinearLayout.VERTICAL);
        tvInfo.setGravity(Gravity.BOTTOM);
        int ip = SidraTokens.dp(ctx, 14);
        tvInfo.setPadding(ip, ip, ip, ip);

        TextView tvTitle = new TextView(ctx);
        tvTitle.setText(theme.t("تلفزيون سِدرة", "Sidra TV"));
        tvTitle.setTextColor(SidraTokens.INK);
        tvTitle.setTextSize(19f);
        tvTitle.setTypeface(theme.bold());
        tvTitle.setTextAlignment(View.TEXT_ALIGNMENT_VIEW_START);
        tvInfo.addView(tvTitle);

        TextView tvSub = new TextView(ctx);
        tvSub.setText(app.isConnected()
            ? theme.t("متصل الآن · ", "Connected · ") + "\u2068" + app.currentIp() + "\u2069"
            : theme.t("وضع المعاينة المحلية", "Local preview mode"));
        tvSub.setTextColor(SidraTokens.INK_2);
        tvSub.setTextSize(12.5f);
        tvSub.setTypeface(theme.regular());
        tvSub.setTextAlignment(View.TEXT_ALIGNMENT_VIEW_START);
        tvInfo.addView(tvSub);

        tvFrame.addView(tvInfo, new FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));

        LinearLayout.LayoutParams flp = new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, SidraTokens.dp(ctx, 128));
        flp.bottomMargin = SidraTokens.dp(ctx, 14);
        hero.addView(tvFrame, flp);

        // Primary & Secondary CTAs
        SidraGlassButton btnCustomize = new SidraGlassButton(ctx, theme,
            theme.t("تخصيص الشاشة", "Customize Screen"), "sliders_horizontal", true);
        btnCustomize.setOnClickListener(v -> app.openStudio());
        LinearLayout.LayoutParams clp1 = new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        clp1.bottomMargin = SidraTokens.dp(ctx, 10);
        hero.addView(btnCustomize, clp1);

        SidraGlassButton btnDevices = new SidraGlassButton(ctx, theme,
            theme.t("إدارة الأجهزة والاقتران", "Manage Devices & Pairing"), "television", false);
        btnDevices.setOnClickListener(v -> app.openOnboarding(false));
        hero.addView(btnDevices, new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));

        LinearLayout.LayoutParams hlp = new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        hlp.bottomMargin = SidraTokens.dp(ctx, 16);
        root.addView(hero, hlp);

        // Live Audio Now-Playing Slot (only shown when real audio is active on TV)
        LinearLayout nowPlayingSlot = new LinearLayout(ctx);
        nowPlayingSlot.setOrientation(LinearLayout.VERTICAL);
        root.addView(nowPlayingSlot, new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));

        // 2. Real Favorite TV Apps Strip (Loaded with real app icons from /api/appicon)
        LinearLayout appsSection = new LinearLayout(ctx);
        appsSection.setOrientation(LinearLayout.VERTICAL);
        root.addView(appsSection, new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));

        if (app.isConnected()) {
            app.assets().loadBackdrop(app.currentIp(), false, bmp -> {
                if (bmp != null) backdropIv.setImageBitmap(bmp);
            });
            app.fetchDomain("device", d -> {
                if (d != null && d.optBoolean("ok")) {
                    String model = d.optString("model", "");
                    if (!model.isEmpty()) {
                        tvSub.setText(theme.t("متصل · ", "Connected · ") + "\u2068" + model + " · " + app.currentIp() + "\u2069");
                    }
                }
            });
            app.fetchDomain("quran", q -> {
                if (q == null || !q.optBoolean("ok")) return;
                boolean playing = q.optBoolean("quran_active") || q.optBoolean("ibtihal_active");
                if (!playing) return;
                nowPlayingSlot.removeAllViews();
                String label = q.optBoolean("quran_active") ? q.optString("quran_label", "") : q.optString("ibtihal_title", "");
                SidraSettingsRow np = SidraSettingsRow.action(ctx, theme, "waveform",
                    label.isEmpty() ? theme.t("جاري التشغيل على التلفزيون", "Playing on TV") : label,
                    theme.t("المشغّل الصوتي النشط الآن", "Live audio playback on TV"),
                    theme.t("إيقاف", "Stop"), v -> {
                        try { app.saveDomain("quran", new JSONObject().put("action", "stop_all"), theme.t("تم الإيقاف", "Stopped"), null); }
                        catch (Exception ignored) {}
                    });
                LinearLayout.LayoutParams nlp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
                nlp.bottomMargin = SidraTokens.dp(ctx, 14);
                nowPlayingSlot.addView(np, nlp);
            });
            app.api().getApps(app.currentIp(), r -> {
                JSONArray items = r != null ? r.optJSONArray("items") : null;
                if (items == null || items.length() == 0) return;
                appsSection.removeAllViews();
                appsSection.addView(SidraSectionHeader.create(ctx, theme, theme.t("تطبيقات التلفزيون السريعة", "Quick TV Apps"), true));
                HorizontalScrollView hsv = new HorizontalScrollView(ctx);
                hsv.setHorizontalScrollBarEnabled(false);
                LinearLayout strip = new LinearLayout(ctx);
                strip.setOrientation(LinearLayout.HORIZONTAL);
                int count = Math.min(items.length(), 10);
                for (int i = 0; i < count; i++) {
                    JSONObject it = items.optJSONObject(i);
                    if (it == null) continue;
                    String name = it.optString("n", ""), pkg = it.optString("p", "");
                    View tile = buildAppTile(ctx, app, theme, name, pkg);
                    LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(SidraTokens.dp(ctx, 76), LinearLayout.LayoutParams.WRAP_CONTENT);
                    if (i > 0) tlp.setMarginStart(SidraTokens.dp(ctx, 10));
                    strip.addView(tile, tlp);
                }
                hsv.addView(strip);
                LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
                slp.bottomMargin = SidraTokens.dp(ctx, 18);
                appsSection.addView(hsv, slp);
            });
        }

        // 3. 2x2 Bento Customization Grid
        root.addView(SidraSectionHeader.create(ctx, theme, theme.t("أقسام التحكم والتخصيص", "Control & Customization"), false));
        String[][] cards = {
            {"home_cfg", "squares_four", theme.t("الرئيسية والكروت", "Home & Cards"), theme.t("تخصيص شاشتك", "Customize layout")},
            {"scenes_cfg", "image", theme.t("الخلفيات والمشاهد", "Scenes & Photos"), theme.t("المشاهد والأجواء", "Scenes & moods")},
            {"saver_cfg", "waveform", theme.t("التوقف والأصوات", "Saver & Sounds"), theme.t("الأجواء الهادئة", "Calm ambience")},
            {"prayer_cfg", "moon_stars", theme.t("الصلاة والأذكار", "Prayer & Adhkar"), theme.t("المواقيت والتنبيهات", "Times & alerts")}
        };

        for (int r = 0; r < 2; r++) {
            LinearLayout row = new LinearLayout(ctx);
            row.setOrientation(LinearLayout.HORIZONTAL);
            for (int c = 0; c < 2; c++) {
                String[] item = cards[r * 2 + c];
                View card = buildBentoCard(ctx, theme, item[1], item[2], item[3], v -> app.openSub(item[0]));
                LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
                if (c == 1) clp.setMarginStart(SidraTokens.dp(ctx, 12));
                row.addView(card, clp);
            }
            LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            rlp.bottomMargin = SidraTokens.dp(ctx, 12);
            root.addView(row, rlp);
        }

        return root;
    }

    private static View buildAppTile(Context ctx, AppController app, SidraTheme theme, String name, String pkg) {
        LinearLayout tile = new LinearLayout(ctx);
        tile.setOrientation(LinearLayout.VERTICAL);
        tile.setGravity(Gravity.CENTER_HORIZONTAL);
        tile.setClickable(true);

        int bSize = SidraTokens.dp(ctx, 56);
        FrameLayout iconBox = new FrameLayout(ctx);
        iconBox.setBackground(new SidraGlassDrawable(ctx, SidraGlassDrawable.Tier.SURFACE, theme.accent(), 16));
        ImageView iv = new ImageView(ctx);
        int iSz = SidraTokens.dp(ctx, 36);
        iv.setScaleType(ImageView.ScaleType.FIT_CENTER);
        iv.setImageDrawable(SidraIcons.get(ctx, "squares_four", theme.accent()));
        iconBox.addView(iv, new FrameLayout.LayoutParams(iSz, iSz, Gravity.CENTER));
        LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(bSize, bSize);
        blp.bottomMargin = SidraTokens.dp(ctx, 6);
        tile.addView(iconBox, blp);

        TextView tv = new TextView(ctx);
        tv.setText(name);
        tv.setTextColor(SidraTokens.INK_2);
        tv.setTextSize(11.5f);
        tv.setTypeface(theme.semibold());
        tv.setGravity(Gravity.CENTER);
        tv.setSingleLine(true);
        tile.addView(tv, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));

        app.assets().loadAppIcon(app.currentIp(), pkg, bmp -> {
            if (bmp != null) {
                iv.setColorFilter(null);
                iv.setImageBitmap(bmp);
            }
        });
        tile.setOnClickListener(v -> app.api().launchApp(app.currentIp(), pkg, res ->
            app.toast(theme.t("تم تشغيل ", "Launched ") + name)));
        SidraMotion.attachPressScale(tile, theme);
        return tile;
    }

    private static View buildBentoCard(Context ctx, SidraTheme theme, String iconName, String title, String subtitle, View.OnClickListener click) {
        LinearLayout card = new LinearLayout(ctx);
        card.setOrientation(LinearLayout.VERTICAL);
        int pad = SidraTokens.dp(ctx, 18);
        card.setPadding(pad, pad, pad, pad);
        card.setClickable(true);
        card.setFocusable(true);
        card.setBackground(new SidraGlassDrawable(ctx, SidraGlassDrawable.Tier.SURFACE, theme.accent(), SidraTokens.R_LG));

        int bSize = SidraTokens.dp(ctx, SidraTokens.BADGE_SIZE);
        FrameLayout badge = new FrameLayout(ctx);
        badge.setBackground(new SidraGlassDrawable(ctx, SidraGlassDrawable.Tier.ICON_BADGE, theme.accent(), 13));
        ImageView iv = new ImageView(ctx);
        int iSz = SidraTokens.dp(ctx, SidraTokens.ICON_MD);
        iv.setImageDrawable(SidraIcons.get(ctx, iconName, theme.accent()));
        badge.addView(iv, new FrameLayout.LayoutParams(iSz, iSz, Gravity.CENTER));
        LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(bSize, bSize);
        blp.bottomMargin = SidraTokens.dp(ctx, 14);
        card.addView(badge, blp);

        TextView tvTitle = new TextView(ctx);
        tvTitle.setText(title);
        tvTitle.setTextColor(SidraTokens.INK);
        tvTitle.setTextSize(14.5f);
        tvTitle.setTypeface(theme.bold());
        tvTitle.setTextAlignment(View.TEXT_ALIGNMENT_VIEW_START);
        card.addView(tvTitle);

        TextView tvSub = new TextView(ctx);
        tvSub.setText(subtitle);
        tvSub.setTextColor(SidraTokens.INK_2);
        tvSub.setTextSize(12.5f);
        tvSub.setTypeface(theme.regular());
        tvSub.setTextAlignment(View.TEXT_ALIGNMENT_VIEW_START);
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        slp.topMargin = SidraTokens.dp(ctx, 4);
        card.addView(tvSub, slp);

        card.setOnClickListener(click);
        SidraMotion.attachPressScale(card, theme);
        return card;
    }
}
