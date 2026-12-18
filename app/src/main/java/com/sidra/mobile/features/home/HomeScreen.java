package com.sidra.mobile.features.home;

import android.content.Context;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import com.sidra.mobile.app.AppController;
import com.sidra.mobile.designsystem.buttons.SidraGlassButton;
import com.sidra.mobile.designsystem.cards.SidraHeroCard;
import com.sidra.mobile.designsystem.glass.SidraGlassDrawable;
import com.sidra.mobile.designsystem.icons.SidraIcons;
import com.sidra.mobile.designsystem.motion.SidraMotion;
import com.sidra.mobile.designsystem.theme.SidraTheme;
import com.sidra.mobile.designsystem.tokens.SidraTokens;

public final class HomeScreen {
    public static View create(Context ctx, AppController app) {
        SidraTheme theme = app.theme();
        LinearLayout root = new LinearLayout(ctx);
        root.setOrientation(LinearLayout.VERTICAL);

        // Hero Connected TV Card (Matches Reference Image 2)
        SidraHeroCard hero = new SidraHeroCard(
            ctx, theme, "television",
            theme.t("تلفزيون سِدرة", "Sidra TV"),
            app.isConnected()
                ? theme.t("جهازك متصل وجاهز للتحكم", "Your TV is connected and ready")
                : theme.t("وضع المعاينة المحلية", "Local preview mode")
        );

        SidraGlassButton btnCustomize = new SidraGlassButton(ctx, theme,
            theme.t("تخصيص الشاشة", "Customize Screen"), "sliders_horizontal", true);
        btnCustomize.setOnClickListener(v -> app.openStudio());
        hero.addAction(btnCustomize, 16);

        SidraGlassButton btnDevices = new SidraGlassButton(ctx, theme,
            theme.t("إدارة الأجهزة والاقتران", "Manage Devices & Pairing"), null, false);
        btnDevices.setOnClickListener(v -> app.openOnboarding(false));
        hero.addAction(btnDevices, 10);

        LinearLayout.LayoutParams hlp = new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        hlp.bottomMargin = SidraTokens.dp(ctx, 18);
        root.addView(hero, hlp);

        // 2x2 Bento Grid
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
