package com.sidra.mobile.designsystem.controls;

import android.content.Context;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import com.sidra.mobile.designsystem.glass.SidraGlassDrawable;
import com.sidra.mobile.designsystem.icons.SidraIcons;
import com.sidra.mobile.designsystem.motion.SidraMotion;
import com.sidra.mobile.designsystem.theme.SidraTheme;
import com.sidra.mobile.designsystem.tokens.SidraTokens;

public final class SidraSettingsRow extends LinearLayout {
    public SidraSettingsRow(Context ctx, SidraTheme theme, String iconName, String title, String subtitle, View trailing) {
        super(ctx);
        setOrientation(HORIZONTAL);
        setGravity(Gravity.CENTER_VERTICAL);
        setClickable(true);
        setFocusable(true);
        int hPad = SidraTokens.dp(ctx, 16);
        int vPad = SidraTokens.dp(ctx, 14);
        setPaddingRelative(hPad, vPad, hPad, vPad);
        setMinimumHeight(SidraTokens.dp(ctx, 66));
        setBackground(new SidraGlassDrawable(ctx, SidraGlassDrawable.Tier.SURFACE, theme.accent(), SidraTokens.R_CARD));

        if (iconName != null && !iconName.isEmpty()) {
            FrameLayout badge = new FrameLayout(ctx);
            int bSize = SidraTokens.dp(ctx, SidraTokens.BADGE_SIZE);
            LayoutParams blp = new LayoutParams(bSize, bSize);
            blp.setMarginEnd(SidraTokens.dp(ctx, 14));
            badge.setBackground(new SidraGlassDrawable(ctx, SidraGlassDrawable.Tier.ICON_BADGE, theme.accent(), 13));
            ImageView iv = new ImageView(ctx);
            int iSize = SidraTokens.dp(ctx, SidraTokens.ICON_MD);
            iv.setImageDrawable(SidraIcons.get(ctx, iconName, theme.accent()));
            FrameLayout.LayoutParams flp = new FrameLayout.LayoutParams(iSize, iSize, Gravity.CENTER);
            badge.addView(iv, flp);
            addView(badge, blp);
        }

        LinearLayout textCol = new LinearLayout(ctx);
        textCol.setOrientation(VERTICAL);
        LayoutParams tlp = new LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f);
        tlp.setMarginEnd(SidraTokens.dp(ctx, 12));

        TextView tvTitle = new TextView(ctx);
        tvTitle.setText(title);
        tvTitle.setTextColor(SidraTokens.INK);
        tvTitle.setTextSize(15f);
        tvTitle.setTypeface(theme.semibold());
        tvTitle.setTextAlignment(TEXT_ALIGNMENT_VIEW_START);
        textCol.addView(tvTitle);

        if (subtitle != null && !subtitle.isEmpty()) {
            TextView tvSub = new TextView(ctx);
            tvSub.setText(subtitle);
            tvSub.setTextColor(SidraTokens.INK_2);
            tvSub.setTextSize(12.5f);
            tvSub.setTypeface(theme.regular());
            tvSub.setTextAlignment(TEXT_ALIGNMENT_VIEW_START);
            LayoutParams slp = new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT);
            slp.topMargin = SidraTokens.dp(ctx, 4);
            textCol.addView(tvSub, slp);
        }
        addView(textCol, tlp);

        if (trailing != null) {
            addView(trailing);
        }
        SidraMotion.attachPressScale(this, theme);
    }

    public static SidraSettingsRow action(Context ctx, SidraTheme theme, String iconName, String title, String subtitle, String rightText, OnClickListener click) {
        View trailing;
        if (rightText != null && !rightText.isEmpty()) {
            TextView rt = new TextView(ctx);
            rt.setText(rightText);
            rt.setTextColor(theme.accent());
            rt.setTextSize(13f);
            rt.setTypeface(theme.semibold());
            trailing = rt;
        } else if (click == null) {   // nothing opens: no arrow promising that something does
            trailing = new View(ctx);
        } else {
            trailing = SidraIcons.view(ctx, theme.isArabic() ? "caret_left" : "caret_right", 18, SidraTokens.INK_2);
        }
        SidraSettingsRow row = new SidraSettingsRow(ctx, theme, iconName, title, subtitle, trailing);
        row.setOnClickListener(click);
        return row;
    }

    public static SidraSettingsRow toggle(Context ctx, SidraTheme theme, String iconName, String title, String subtitle, boolean checked, OnClickListener click) {
        SidraGlassSwitch sw = new SidraGlassSwitch(ctx, theme, checked);
        SidraSettingsRow row = new SidraSettingsRow(ctx, theme, iconName, title, subtitle, sw);
        row.setOnClickListener(v -> {
            sw.setChecked(!sw.isChecked(), true);
            if (click != null) click.onClick(v);
        });
        return row;
    }
}
