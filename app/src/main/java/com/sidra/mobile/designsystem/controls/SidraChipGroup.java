package com.sidra.mobile.designsystem.controls;

import android.content.Context;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;
import com.sidra.mobile.designsystem.glass.SidraGlassDrawable;
import com.sidra.mobile.designsystem.motion.SidraMotion;
import com.sidra.mobile.designsystem.theme.SidraTheme;
import com.sidra.mobile.designsystem.tokens.SidraTokens;

public final class SidraChipGroup extends LinearLayout {
    public interface OnPick { void onPick(String value); }

    public SidraChipGroup(Context ctx, SidraTheme theme, String title, String currentVal, String[][] options, OnPick listener) {
        super(ctx);
        setOrientation(VERTICAL);
        int hPad = SidraTokens.dp(ctx, 16);
        int vPad = SidraTokens.dp(ctx, 14);
        setPadding(hPad, vPad, hPad, vPad);
        setBackground(new SidraGlassDrawable(ctx, SidraGlassDrawable.Tier.SURFACE, theme.accent(), SidraTokens.R_CARD));

        if (title != null && !title.isEmpty()) {
            TextView tv = new TextView(ctx);
            tv.setText(title);
            tv.setTextColor(SidraTokens.INK_2);
            tv.setTextSize(13f);
            tv.setTypeface(theme.semibold());
            tv.setTextAlignment(TEXT_ALIGNMENT_VIEW_START);
            LayoutParams tlp = new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT);
            tlp.bottomMargin = SidraTokens.dp(ctx, 10);
            addView(tv, tlp);
        }

        FlowLayout flow = new FlowLayout(ctx, SidraTokens.dp(ctx, 8), SidraTokens.dp(ctx, 8));
        for (String[] opt : options) {
            String val = opt[0];
            String label = opt[1];
            boolean on = String.valueOf(currentVal).equals(String.valueOf(val));
            TextView chip = new TextView(ctx);
            chip.setText(label);
            chip.setTextColor(SidraTokens.INK);
            chip.setTextSize(13f);
            chip.setTypeface(on ? theme.bold() : theme.semibold());
            chip.setGravity(Gravity.CENTER);
            chip.setMinimumHeight(SidraTokens.dp(ctx, 38));
            int cp = SidraTokens.dp(ctx, 14);
            chip.setPadding(cp, 0, cp, 0);
            chip.setClickable(true);
            chip.setFocusable(true);
            chip.setBackground(new SidraGlassDrawable(
                ctx,
                on ? SidraGlassDrawable.Tier.LENS : SidraGlassDrawable.Tier.SURFACE,
                theme.accent(),
                12
            ).selected(on));
            chip.setOnClickListener(v -> { if (listener != null) listener.onPick(val); });
            SidraMotion.attachPressScale(chip, theme);
            flow.addView(chip);
        }
        addView(flow, new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT));
    }

    public static final class FlowLayout extends ViewGroup {
        private final int hGap, vGap;
        public FlowLayout(Context ctx, int hGap, int vGap) {
            super(ctx);
            this.hGap = hGap;
            this.vGap = vGap;
        }

        @Override
        protected void onMeasure(int wSpec, int hSpec) {
            int maxW = MeasureSpec.getSize(wSpec);
            int curW = 0, totalH = 0, rowH = 0;
            for (int i = 0; i < getChildCount(); i++) {
                View c = getChildAt(i);
                measureChild(c, MeasureSpec.makeMeasureSpec(maxW, MeasureSpec.AT_MOST),
                    MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED));
                int cw = c.getMeasuredWidth(), ch = c.getMeasuredHeight();
                if (curW > 0 && curW + hGap + cw > maxW) {
                    totalH += rowH + vGap;
                    curW = cw;
                    rowH = ch;
                } else {
                    curW = (curW == 0 ? cw : curW + hGap + cw);
                    rowH = Math.max(rowH, ch);
                }
            }
            totalH += rowH;
            setMeasuredDimension(maxW, totalH);
        }

        @Override
        protected void onLayout(boolean changed, int l, int t, int r, int b) {
            int maxW = r - l;
            boolean rtl = getLayoutDirection() == LAYOUT_DIRECTION_RTL;
            int x = 0, y = 0, rowH = 0;
            for (int i = 0; i < getChildCount(); i++) {
                View c = getChildAt(i);
                int cw = c.getMeasuredWidth(), ch = c.getMeasuredHeight();
                if (x > 0 && x + hGap + cw > maxW) {
                    y += rowH + vGap;
                    x = 0;
                    rowH = 0;
                }
                int drawX = rtl ? (maxW - x - cw) : x;
                c.layout(drawX, y, drawX + cw, y + ch);
                x += cw + hGap;
                rowH = Math.max(rowH, ch);
            }
        }
    }
}
