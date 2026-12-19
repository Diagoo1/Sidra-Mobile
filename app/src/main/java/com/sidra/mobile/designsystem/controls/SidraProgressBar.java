package com.sidra.mobile.designsystem.controls;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Shader;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;
import com.sidra.mobile.designsystem.glass.SidraGlassDrawable;
import com.sidra.mobile.designsystem.theme.SidraTheme;
import com.sidra.mobile.designsystem.tokens.SidraTokens;

/**
 * Reusable, jitter-free Liquid Glass progress bar.
 * Updates smoothly in place without recreating views or snapping backward.
 */
public final class SidraProgressBar extends LinearLayout {
    private final TextView tvTitle;
    private final TextView tvVal;
    private final TextView tvSub;
    private final SmoothBarTrack trackView;

    public SidraProgressBar(Context ctx, SidraTheme theme, String title, String valueText, String subtitle, int percent) {
        super(ctx);
        setOrientation(VERTICAL);
        int pad = SidraTokens.dp(ctx, 16);
        setPadding(pad, pad, pad, pad);
        setBackground(new SidraGlassDrawable(ctx, SidraGlassDrawable.Tier.SURFACE, theme.accent(), SidraTokens.R_CARD));

        LinearLayout top = new LinearLayout(ctx);
        top.setOrientation(HORIZONTAL);
        tvTitle = new TextView(ctx);
        tvTitle.setText(title);
        tvTitle.setTextColor(SidraTokens.INK);
        tvTitle.setTextSize(14f);
        tvTitle.setTypeface(theme.bold());
        tvTitle.setTextAlignment(TEXT_ALIGNMENT_VIEW_START);
        top.addView(tvTitle, new LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f));

        tvVal = new TextView(ctx);
        tvVal.setText("\u2068" + valueText + "\u2069");
        tvVal.setTextColor(theme.accent());
        tvVal.setTextSize(13.5f);
        tvVal.setTypeface(theme.bold());
        top.addView(tvVal);
        LayoutParams tlp = new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT);
        tlp.bottomMargin = SidraTokens.dp(ctx, 10);
        addView(top, tlp);

        int barH = SidraTokens.dp(ctx, 8);
        trackView = new SmoothBarTrack(ctx, theme.accent(), theme.reduceMotion(), percent);
        addView(trackView, new LayoutParams(LayoutParams.MATCH_PARENT, barH));

        tvSub = new TextView(ctx);
        tvSub.setTextColor(SidraTokens.INK_2);
        tvSub.setTextSize(12f);
        tvSub.setTypeface(theme.regular());
        tvSub.setTextAlignment(TEXT_ALIGNMENT_VIEW_START);
        LayoutParams slp = new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT);
        slp.topMargin = SidraTokens.dp(ctx, 8);
        addView(tvSub, slp);

        if (subtitle != null && !subtitle.isEmpty()) {
            tvSub.setText(subtitle);
            tvSub.setVisibility(VISIBLE);
        } else {
            tvSub.setVisibility(GONE);
        }
    }

    /** Updates text and smoothly interpolates progress in place with zero view recreation or flicker. */
    public void update(String title, String valueText, String subtitle, int percent) {
        if (title != null) tvTitle.setText(title);
        if (valueText != null) tvVal.setText("\u2068" + valueText + "\u2069");
        if (subtitle != null && !subtitle.isEmpty()) {
            tvSub.setText(subtitle);
            tvSub.setVisibility(VISIBLE);
        } else {
            tvSub.setVisibility(GONE);
        }
        trackView.setTargetPercent(percent);
    }

    private static final class SmoothBarTrack extends View {
        private final Paint trackPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint fillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final RectF rect = new RectF();
        private final int accent;
        private final boolean reduceMotion;
        private float current;
        private float target;
        private int lastW;

        SmoothBarTrack(Context ctx, int accentColor, boolean reduceMotion, int initialPercent) {
            super(ctx);
            this.accent = accentColor;
            this.reduceMotion = reduceMotion;
            float clamped = Math.max(0f, Math.min(100f, initialPercent));
            this.current = clamped;
            this.target = clamped;
            trackPaint.setColor(0x18FFFFFF);
        }

        void setTargetPercent(int percent) {
            float clamped = Math.max(0f, Math.min(100f, percent));
            target = clamped;
            if (reduceMotion || Math.abs(target - current) < 0.2f) {
                current = target;
                invalidate();
            } else {
                postInvalidateOnAnimation();
            }
        }

        @Override
        protected void onSizeChanged(int w, int h, int oldw, int oldh) {
            super.onSizeChanged(w, h, oldw, oldh);
            if (w > 0 && w != lastW) {
                lastW = w;
                fillPaint.setShader(new LinearGradient(0, 0, w, 0,
                    SidraTheme.withAlpha(accent, 0.55f), accent, Shader.TileMode.CLAMP));
            }
        }

        @Override
        protected void onDraw(Canvas canvas) {
            int w = getWidth(), h = getHeight();
            if (w <= 0 || h <= 0) return;

            if (!reduceMotion && Math.abs(target - current) >= 0.15f) {
                current += (target - current) * 0.22f;
                postInvalidateOnAnimation();
            } else {
                current = target;
            }

            float r = h / 2f;
            rect.set(0, 0, w, h);
            canvas.drawRoundRect(rect, r, r, trackPaint);

            float minFill = current <= 0.1f ? 0f : Math.max(h, w * (current / 100f));
            if (minFill > 0f) {
                rect.set(0, 0, Math.min(w, minFill), h);
                canvas.drawRoundRect(rect, r, r, fillPaint);
            }
        }
    }
}
