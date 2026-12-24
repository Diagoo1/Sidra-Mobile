package com.sidra.mobile.designsystem.controls;

import android.content.Context;
import android.content.res.ColorStateList;
import android.widget.LinearLayout;
import android.widget.SeekBar;
import android.widget.TextView;
import com.sidra.mobile.designsystem.glass.SidraGlassDrawable;
import com.sidra.mobile.designsystem.theme.SidraTheme;
import com.sidra.mobile.designsystem.tokens.SidraTokens;

public final class SidraGlassSlider extends LinearLayout {
    public interface OnChange { void onChange(int value); }

    public SidraGlassSlider(Context ctx, SidraTheme theme, String title, int val, int min, int max, int step, String unit, OnChange listener) {
        this(ctx, theme, title, val, min, max, step, v -> fmt(v, min, unit), listener);
    }

    /** the value written the way the caller says, such as tenths of a degree */
    public SidraGlassSlider(Context ctx, SidraTheme theme, String title, int val, int min, int max, int step, java.util.function.IntFunction<String> show, OnChange listener) {
        super(ctx);
        setOrientation(VERTICAL);
        int hPad = SidraTokens.dp(ctx, 16);
        int vPad = SidraTokens.dp(ctx, 14);
        setPadding(hPad, vPad, hPad, vPad);
        setBackground(new SidraGlassDrawable(ctx, SidraGlassDrawable.Tier.SURFACE, theme.accent(), SidraTokens.R_CARD));

        LinearLayout head = new LinearLayout(ctx);
        head.setOrientation(HORIZONTAL);
        TextView tvTitle = new TextView(ctx);
        tvTitle.setText(title);
        tvTitle.setTextColor(SidraTokens.INK);
        tvTitle.setTextSize(13.5f);
        tvTitle.setTypeface(theme.semibold());
        tvTitle.setTextAlignment(TEXT_ALIGNMENT_VIEW_START);
        head.addView(tvTitle, new LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f));

        TextView tvVal = new TextView(ctx);
        tvVal.setText(show.apply(val));
        tvVal.setTextColor(theme.accent());
        tvVal.setTextSize(13.5f);
        tvVal.setTypeface(theme.bold());
        head.addView(tvVal);
        LayoutParams hlp = new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT);
        hlp.bottomMargin = SidraTokens.dp(ctx, 8);
        addView(head, hlp);

        SeekBar sb = new SeekBar(ctx);
        int steps = Math.max(1, (max - min) / Math.max(1, step));
        sb.setMax(steps);
        sb.setProgress(Math.max(0, Math.min(steps, (val - min) / Math.max(1, step))));
        sb.setProgressTintList(ColorStateList.valueOf(theme.accent()));
        sb.setThumbTintList(ColorStateList.valueOf(theme.accent()));
        sb.setProgressBackgroundTintList(ColorStateList.valueOf(0x28FFFFFF));
        sb.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar s, int p, boolean fromUser) {
                tvVal.setText(show.apply(min + p * step));
            }
            @Override public void onStartTrackingTouch(SeekBar s) {}
            @Override public void onStopTrackingTouch(SeekBar s) {
                if (listener != null) listener.onChange(min + s.getProgress() * step);
            }
        });
        addView(sb, new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT));
    }

    private static String fmt(int v, int min, String unit) {
        return "\u2068" + (v > 0 && min < 0 ? "+" : "") + v + unit + "\u2069";
    }
}
