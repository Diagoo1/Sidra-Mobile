package com.sidra.mobile.designsystem.controls;

import android.content.Context;
import android.view.Gravity;
import android.widget.LinearLayout;
import android.widget.TextView;
import com.sidra.mobile.designsystem.glass.SidraGlassDrawable;
import com.sidra.mobile.designsystem.motion.SidraMotion;
import com.sidra.mobile.designsystem.theme.SidraTheme;
import com.sidra.mobile.designsystem.tokens.SidraTokens;

public final class SidraSegmentedControl extends LinearLayout {
    public interface OnPick { void onPick(String value); }

    public SidraSegmentedControl(Context ctx, SidraTheme theme, String currentVal, String[][] options, OnPick listener) {
        super(ctx);
        setOrientation(HORIZONTAL);
        int pad = SidraTokens.dp(ctx, 5);
        setPadding(pad, pad, pad, pad);
        setBackground(new SidraGlassDrawable(ctx, SidraGlassDrawable.Tier.TRACK, theme.accent(), SidraTokens.R_MD));

        final TextView[] pills = new TextView[options.length];
        for (int i = 0; i < options.length; i++) {
            final int idx = i;
            String val = options[i][0];
            String label = options[i][1];
            boolean on = String.valueOf(currentVal).equals(String.valueOf(val));
            TextView btn = new TextView(ctx);
            pills[i] = btn;
            btn.setText(label);
            btn.setGravity(Gravity.CENTER);
            btn.setTextSize(13f);
            btn.setTypeface(on ? theme.bold() : theme.semibold());
            btn.setTextColor(on ? SidraTokens.INK : SidraTokens.INK_2);
            btn.setMinimumHeight(SidraTokens.dp(ctx, 42));
            btn.setClickable(true);
            btn.setFocusable(true);
            if (on) {
                btn.setBackground(new SidraGlassDrawable(ctx, SidraGlassDrawable.Tier.LENS, theme.accent(), 12));
            }
            LayoutParams lp = new LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f);
            if (i > 0) lp.setMarginStart(SidraTokens.dp(ctx, 4));
            btn.setOnClickListener(v -> {
                for (int j = 0; j < pills.length; j++) {
                    boolean active = (j == idx);
                    pills[j].setTypeface(active ? theme.bold() : theme.semibold());
                    pills[j].setTextColor(active ? SidraTokens.INK : SidraTokens.INK_2);
                    pills[j].setBackground(active
                        ? new SidraGlassDrawable(ctx, SidraGlassDrawable.Tier.LENS, theme.accent(), 12)
                        : null);
                }
                if (listener != null) listener.onPick(val);
            });
            SidraMotion.attachPressScale(btn, theme);
            addView(btn, lp);
        }
    }
}
