package com.sidra.mobile.designsystem.controls;

import android.content.Context;
import android.graphics.drawable.GradientDrawable;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;
import com.sidra.mobile.designsystem.glass.SidraGlassDrawable;
import com.sidra.mobile.designsystem.theme.SidraTheme;
import com.sidra.mobile.designsystem.tokens.SidraTokens;

public final class SidraProgressBar extends LinearLayout {
    public SidraProgressBar(Context ctx, SidraTheme theme, String title, String valueText, String subtitle, int percent) {
        super(ctx);
        setOrientation(VERTICAL);
        int pad = SidraTokens.dp(ctx, 16);
        setPadding(pad, pad, pad, pad);
        setBackground(new SidraGlassDrawable(ctx, SidraGlassDrawable.Tier.SURFACE, theme.accent(), SidraTokens.R_CARD));

        LinearLayout top = new LinearLayout(ctx);
        top.setOrientation(HORIZONTAL);
        TextView tvTitle = new TextView(ctx);
        tvTitle.setText(title);
        tvTitle.setTextColor(SidraTokens.INK);
        tvTitle.setTextSize(14f);
        tvTitle.setTypeface(theme.bold());
        tvTitle.setTextAlignment(TEXT_ALIGNMENT_VIEW_START);
        top.addView(tvTitle, new LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f));

        TextView tvVal = new TextView(ctx);
        tvVal.setText("\u2068" + valueText + "\u2069");
        tvVal.setTextColor(theme.accent());
        tvVal.setTextSize(13.5f);
        tvVal.setTypeface(theme.bold());
        top.addView(tvVal);
        LayoutParams tlp = new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT);
        tlp.bottomMargin = SidraTokens.dp(ctx, 10);
        addView(top, tlp);

        int barH = SidraTokens.dp(ctx, 8);
        FrameLayout track = new FrameLayout(ctx);
        track.setLayoutDirection(LAYOUT_DIRECTION_LTR);
        GradientDrawable trBg = new GradientDrawable();
        trBg.setCornerRadius(barH);
        trBg.setColor(0x18FFFFFF);
        track.setBackground(trBg);

        int clamped = Math.max(4, Math.min(100, percent));
        View fill = new View(ctx);
        GradientDrawable fBg = new GradientDrawable(
            GradientDrawable.Orientation.LEFT_RIGHT,
            new int[]{SidraTheme.withAlpha(theme.accent(), 0.45f), theme.accent()}
        );
        fBg.setCornerRadius(barH);
        fill.setBackground(fBg);
        track.post(() -> {
            int w = Math.max(barH, (track.getWidth() * clamped) / 100);
            fill.setLayoutParams(new FrameLayout.LayoutParams(w, barH));
        });
        track.addView(fill, new FrameLayout.LayoutParams(barH, barH));
        addView(track, new LayoutParams(LayoutParams.MATCH_PARENT, barH));

        if (subtitle != null && !subtitle.isEmpty()) {
            TextView tvSub = new TextView(ctx);
            tvSub.setText(subtitle);
            tvSub.setTextColor(SidraTokens.INK_2);
            tvSub.setTextSize(12f);
            tvSub.setTypeface(theme.regular());
            tvSub.setTextAlignment(TEXT_ALIGNMENT_VIEW_START);
            LayoutParams slp = new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT);
            slp.topMargin = SidraTokens.dp(ctx, 8);
            addView(tvSub, slp);
        }
    }
}
