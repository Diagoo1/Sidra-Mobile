package com.sidra.mobile.designsystem.navigation;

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

/**
 * Floating Liquid Glass Bottom Dock V2.
 * Deterministic onLayout lens sizing & positioning fixes initial Home tab lens visibility in RTL/LTR.
 */
public final class SidraGlassDock extends FrameLayout {
    public interface OnTabSelected { void onSelect(int index); }

    private static final String[] REG_ICONS = {"house", "remote", "book_open_text", "gear_six"};
    private static final String[] DUO_ICONS = {"house_duotone", "remote_duotone", "book_open_text_duotone", "gear_six_duotone"};

    private final SidraTheme theme;
    private final View lens;
    private final LinearLayout row;
    private final ImageView[] icons = new ImageView[4];
    private final TextView[] labels = new TextView[4];
    private int activeIdx = 0;

    public SidraGlassDock(Context ctx, SidraTheme theme, OnTabSelected listener) {
        super(ctx);
        this.theme = theme;
        int pad = SidraTokens.dp(ctx, 6);
        setPadding(pad, pad, pad, pad);
        setBackground(new SidraGlassDrawable(ctx, SidraGlassDrawable.Tier.DOCK, theme.accent(), SidraTokens.R_DOCK));
        setElevation(SidraTokens.dpf(ctx, 14));

        lens = new View(ctx);
        lens.setBackground(new SidraGlassDrawable(ctx, SidraGlassDrawable.Tier.LENS, theme.accent(), 24));
        addView(lens, new LayoutParams(SidraTokens.dp(ctx, 80), SidraTokens.dp(ctx, 56), Gravity.LEFT | Gravity.CENTER_VERTICAL));

        row = new LinearLayout(ctx);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        String[] arNames = {"الرئيسية", "الريموت", "المكتبة", "الإعدادات"};
        String[] enNames = {"Home", "Remote", "Library", "Settings"};

        for (int i = 0; i < 4; i++) {
            final int idx = i;
            LinearLayout tab = new LinearLayout(ctx);
            tab.setOrientation(LinearLayout.VERTICAL);
            tab.setGravity(Gravity.CENTER);
            tab.setMinimumHeight(SidraTokens.dp(ctx, 56));
            tab.setClickable(true);
            tab.setFocusable(true);
            tab.setContentDescription(theme.t(arNames[i], enNames[i]));

            ImageView iv = SidraIcons.view(ctx, REG_ICONS[i], 22, SidraTokens.INK_2);
            LinearLayout.LayoutParams ilp = (LinearLayout.LayoutParams) iv.getLayoutParams();
            ilp.bottomMargin = SidraTokens.dp(ctx, 4);
            tab.addView(iv, ilp);
            icons[i] = iv;

            TextView tv = new TextView(ctx);
            tv.setText(theme.t(arNames[i], enNames[i]));
            tv.setTextSize(11.5f);
            tv.setTypeface(theme.semibold());
            tv.setTextColor(SidraTokens.INK_2);
            tv.setGravity(Gravity.CENTER);
            tv.setSingleLine(true);
            tab.addView(tv, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT));
            labels[i] = tv;

            tab.setOnClickListener(v -> {
                setActive(idx, true);
                if (listener != null) listener.onSelect(idx);
            });
            SidraMotion.attachPressScale(tab, theme);
            row.addView(tab, new LinearLayout.LayoutParams(0, SidraTokens.dp(ctx, 56), 1f));
        }
        addView(row, new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT));
        setActive(0, false);
    }

    @Override
    protected void onLayout(boolean changed, int left, int top, int right, int bottom) {
        super.onLayout(changed, left, top, right, bottom);
        int innerW = (right - left) - getPaddingLeft() - getPaddingRight();
        int innerH = (bottom - top) - getPaddingTop() - getPaddingBottom();
        if (innerW > 0 && innerH > 0) {
            int slotW = innerW / 4;
            int pl = getPaddingLeft();
            int pt = getPaddingTop();
            // Always lay out lens at slot 0 (leftmost) with exact slotW, then position via translationX
            lens.layout(pl, pt, pl + slotW, pt + innerH);
            positionLens(false);
        }
    }

    public void setActive(int idx, boolean animate) {
        this.activeIdx = Math.max(0, Math.min(3, idx));
        for (int i = 0; i < 4; i++) {
            boolean on = (i == activeIdx);
            icons[i].setImageDrawable(SidraIcons.get(getContext(), on ? DUO_ICONS[i] : REG_ICONS[i], on ? theme.accent() : SidraTokens.INK_2));
            labels[i].setTextColor(on ? SidraTokens.INK : SidraTokens.INK_2);
            labels[i].setTypeface(on ? theme.bold() : theme.semibold());
        }
        positionLens(animate);
    }

    private void positionLens(boolean animate) {
        int innerW = getWidth() - getPaddingLeft() - getPaddingRight();
        if (innerW <= 0) return;
        float slotW = innerW / 4f;
        boolean rtl = theme.isArabic();
        float targetX = rtl ? ((3 - activeIdx) * slotW) : (activeIdx * slotW);
        if (animate) SidraMotion.animateX(lens, targetX, theme);
        else lens.setTranslationX(targetX);
    }
}
