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
    private int activeIdx = -1;

    public SidraGlassDock(Context ctx, SidraTheme theme, OnTabSelected listener) {
        super(ctx);
        this.theme = theme;
        float dens = ctx.getResources().getDisplayMetrics().density;
        int wDp = Math.round(ctx.getResources().getDisplayMetrics().widthPixels / dens);
        int hDp = Math.round(ctx.getResources().getDisplayMetrics().heightPixels / dens);
        boolean compactDock = wDp < 350 || hDp < 480;
        int pad = SidraTokens.dp(ctx, compactDock ? 4 : 6);
        setPadding(pad, pad, pad, pad);
        setBackground(new SidraGlassDrawable(ctx, SidraGlassDrawable.Tier.DOCK, theme.accent(), SidraTokens.R_DOCK));
        setElevation(SidraTokens.dpf(ctx, 14));

        lens = new View(ctx);
        lens.setBackground(new SidraGlassDrawable(ctx, SidraGlassDrawable.Tier.LENS, theme.accent(), compactDock ? 20 : 24));
        lens.setLayerType(LAYER_TYPE_HARDWARE, null);
        addView(lens, new LayoutParams(SidraTokens.dp(ctx, 80), SidraTokens.dp(ctx, compactDock ? 48 : 54), Gravity.LEFT | Gravity.CENTER_VERTICAL));

        row = new LinearLayout(ctx);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        String[] arNames = {"الرئيسية", "الريموت", "المكتبة", "الإعدادات"};
        String[] enNames = {"Home", "Remote", "Library", "Settings"};

        // Compute dynamic tab height from actual FontMetrics so 1.0x..2.0x Font Scale never clips or overlaps!
        android.graphics.Paint probePaint = new android.graphics.Paint();
        probePaint.setTypeface(theme.bold());
        probePaint.setTextSize(android.util.TypedValue.applyDimension(
            android.util.TypedValue.COMPLEX_UNIT_SP, 12f, ctx.getResources().getDisplayMetrics()));
        android.graphics.Paint.FontMetrics fm = probePaint.getFontMetrics();
        int measuredLineH = (int) Math.ceil(fm.descent - fm.ascent);
        int minTabH = SidraTokens.dp(ctx, compactDock ? 46 : 52);
        int tabH = Math.max(minTabH, SidraTokens.dp(ctx, (compactDock ? 18 : 21) + 4 + (compactDock ? 12 : 14)) + Math.min(measuredLineH, SidraTokens.dp(ctx, 24)));

        for (int i = 0; i < 4; i++) {
            final int idx = i;
            LinearLayout tab = new LinearLayout(ctx);
            tab.setOrientation(LinearLayout.VERTICAL);
            tab.setGravity(Gravity.CENTER);
            tab.setMinimumHeight(tabH);
            int hPad = SidraTokens.dp(ctx, 4);
            int vPad = SidraTokens.dp(ctx, 6);
            tab.setPadding(hPad, vPad, hPad, vPad);
            tab.setClickable(true);
            tab.setFocusable(true);
            tab.setContentDescription(theme.t(arNames[i], enNames[i]));

            ImageView iv = SidraIcons.view(ctx, REG_ICONS[i], 22, SidraTokens.INK_2);
            LinearLayout.LayoutParams ilp = (LinearLayout.LayoutParams) iv.getLayoutParams();
            ilp.bottomMargin = SidraTokens.dp(ctx, 3);
            tab.addView(iv, ilp);
            icons[i] = iv;

            TextView tv = new TextView(ctx);
            tv.setText(theme.t(arNames[i], enNames[i]));
            tv.setTextSize(11.5f);
            tv.setTypeface(theme.semibold());
            tv.setTextColor(SidraTokens.INK_2);
            tv.setGravity(Gravity.CENTER);
            tv.setMaxLines(1);
            tv.setEllipsize(android.text.TextUtils.TruncateAt.END);
            // Auto-fit text width smoothly inside each 1/4 dock column so labels NEVER collide even at 2.0x Font Scale
            tv.setAutoSizeTextTypeUniformWithConfiguration(
                9, 13, 1, android.util.TypedValue.COMPLEX_UNIT_SP);
            tab.addView(tv, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, Math.max(SidraTokens.dp(ctx, 18), Math.min(measuredLineH + 4, SidraTokens.dp(ctx, 24)))));
            labels[i] = tv;

            tab.setOnClickListener(v -> {
                setActive(idx, true);
                if (listener != null) listener.onSelect(idx);
            });
            SidraMotion.attachPressScale(tab, theme);
            row.addView(tab, new LinearLayout.LayoutParams(0, tabH, 1f));
        }
        addView(row, new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT));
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
            lens.layout(pl, pt, pl + slotW, pt + innerH);
            positionLensForWidth(innerW, false);
        }
    }

    public void setActive(int idx, boolean animate) {
        int next = Math.max(0, Math.min(3, idx));
        int prev = this.activeIdx;
        if (next == prev) return;
        this.activeIdx = next;
        for (int i = 0; i < 4; i++) {
            if (prev >= 0 && i != prev && i != next) continue;
            boolean on = (i == activeIdx);
            icons[i].setImageDrawable(SidraIcons.get(getContext(), on ? DUO_ICONS[i] : REG_ICONS[i], on ? 0xFFFFFFFF : SidraTokens.INK_2));
            labels[i].setTextColor(on ? 0xFFFFFFFF : SidraTokens.INK_2);
            labels[i].setTypeface(on ? theme.bold() : theme.semibold());
        }
        positionLens(animate);
    }

    private void positionLens(boolean animate) {
        positionLensForWidth(getWidth() - getPaddingLeft() - getPaddingRight(), animate);
    }

    private void positionLensForWidth(int innerW, boolean animate) {
        if (innerW <= 0) return;
        float slotW = innerW / 4f;
        boolean rtl = theme.isArabic();
        float targetX = rtl ? ((3 - activeIdx) * slotW) : (activeIdx * slotW);
        if (animate) SidraMotion.animateX(lens, targetX, theme);
        else lens.setTranslationX(targetX);
    }
}
