package com.sidra.mobile.designsystem.cards;

import android.content.Context;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import com.sidra.mobile.designsystem.glass.SidraGlassDrawable;
import com.sidra.mobile.designsystem.icons.SidraIcons;
import com.sidra.mobile.designsystem.theme.SidraTheme;
import com.sidra.mobile.designsystem.tokens.SidraTokens;

public final class SidraHeroCard extends LinearLayout {
    public SidraHeroCard(Context ctx, SidraTheme theme, String iconName, String title, String subtitle) {
        super(ctx);
        setOrientation(VERTICAL);
        int pad = SidraTokens.dp(ctx, 20);
        setPadding(pad, pad, pad, pad);
        setBackground(new SidraGlassDrawable(ctx, SidraGlassDrawable.Tier.ELEVATED, theme.accent(), SidraTokens.R_HERO));

        LinearLayout row = new LinearLayout(ctx);
        row.setOrientation(HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);

        int bSize = SidraTokens.dp(ctx, 52);
        FrameLayout badge = new FrameLayout(ctx);
        badge.setBackground(new SidraGlassDrawable(ctx, SidraGlassDrawable.Tier.INTERACTIVE, theme.accent(), 16));
        ImageView iv = new ImageView(ctx);
        int iSz = SidraTokens.dp(ctx, 26);
        iv.setImageDrawable(SidraIcons.get(ctx, iconName, theme.accent()));
        badge.addView(iv, new FrameLayout.LayoutParams(iSz, iSz, Gravity.CENTER));
        LayoutParams blp = new LayoutParams(bSize, bSize);
        blp.setMarginEnd(SidraTokens.dp(ctx, 16));
        row.addView(badge, blp);

        LinearLayout txt = new LinearLayout(ctx);
        txt.setOrientation(VERTICAL);
        TextView tvTitle = new TextView(ctx);
        tvTitle.setText(title);
        tvTitle.setTextColor(SidraTokens.INK);
        tvTitle.setTextSize(20f);
        tvTitle.setTypeface(theme.bold());
        tvTitle.setTextAlignment(TEXT_ALIGNMENT_VIEW_START);
        txt.addView(tvTitle);

        TextView tvSub = new TextView(ctx);
        tvSub.setText(subtitle);
        tvSub.setTextColor(SidraTokens.INK_2);
        tvSub.setTextSize(13f);
        tvSub.setTypeface(theme.regular());
        tvSub.setTextAlignment(TEXT_ALIGNMENT_VIEW_START);
        LayoutParams slp = new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT);
        slp.topMargin = SidraTokens.dp(ctx, 4);
        txt.addView(tvSub, slp);

        row.addView(txt, new LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f));
        addView(row, new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT));
    }

    public void addAction(View v, int topMarginDp) {
        LayoutParams lp = new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT);
        lp.topMargin = SidraTokens.dp(getContext(), topMarginDp);
        addView(v, lp);
    }
}
