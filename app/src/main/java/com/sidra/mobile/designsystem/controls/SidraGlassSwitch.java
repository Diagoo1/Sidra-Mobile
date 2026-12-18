package com.sidra.mobile.designsystem.controls;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;
import android.view.View;
import com.sidra.mobile.designsystem.motion.SidraMotion;
import com.sidra.mobile.designsystem.theme.SidraTheme;
import com.sidra.mobile.designsystem.tokens.SidraTokens;

/**
 * Liquid Glass V2 Toggle Switch with unmistakable ON vs OFF visual contrast:
 * - ON: Luminous emerald-accent gradient glass fill + glowing rim + bright pearl thumb.
 * - OFF: Deep recessed smoked glass track + muted rim + dimmer frosted thumb.
 */
public final class SidraGlassSwitch extends View {
    private final SidraTheme theme;
    private final Paint trackPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint borderPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint thumbPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint thumbStroke = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF trackRect = new RectF();
    private boolean checked;
    private float pos;

    public SidraGlassSwitch(Context ctx, SidraTheme theme, boolean initial) {
        super(ctx);
        this.theme = theme;
        this.checked = initial;
        this.pos = initial ? 1f : 0f;
        borderPaint.setStyle(Paint.Style.STROKE);
        borderPaint.setStrokeWidth(SidraTokens.dpf(ctx, 1.15f));
        thumbStroke.setStyle(Paint.Style.STROKE);
        thumbStroke.setStrokeWidth(SidraTokens.dpf(ctx, 1f));
    }

    @Override
    protected void onMeasure(int wSpec, int hSpec) {
        setMeasuredDimension(SidraTokens.dp(getContext(), 52), SidraTokens.dp(getContext(), 30));
    }

    public void setChecked(boolean on, boolean animate) {
        this.checked = on;
        float target = on ? 1f : 0f;
        if (!animate || theme.reduceMotion()) {
            pos = target;
            invalidate();
            return;
        }
        ValueAnimator va = ValueAnimator.ofFloat(pos, target);
        va.setDuration(220);
        va.setInterpolator(SidraMotion.SPRING);
        va.addUpdateListener(a -> { pos = (float) a.getAnimatedValue(); invalidate(); });
        va.start();
    }

    public boolean isChecked() { return checked; }

    @Override
    protected void onDraw(Canvas canvas) {
        float w = getWidth(), h = getHeight();
        float pad = SidraTokens.dpf(getContext(), 1.2f);
        trackRect.set(pad, pad, w - pad, h - pad);
        float r = h * 0.5f;

        if (pos >= 0.5f) {
            int onStart = blendColor(0xFF2CB67D, theme.accent(), 0.25f);
            int onEnd = blendColor(0xFF1F8F6A, theme.accent(), 0.35f);
            trackPaint.setShader(new LinearGradient(0, 0, w, h,
                SidraTheme.withAlpha(onStart, 0.85f), SidraTheme.withAlpha(onEnd, 0.72f), Shader.TileMode.CLAMP));
            borderPaint.setColor(0x708EF2C8);
        } else {
            trackPaint.setShader(null);
            trackPaint.setColor(0x52041014);
            borderPaint.setColor(0x28FFFFFF);
        }
        canvas.drawRoundRect(trackRect, r, r, trackPaint);
        canvas.drawRoundRect(trackRect, r, r, borderPaint);

        float thumbR = (h - SidraTokens.dpf(getContext(), 8)) * 0.5f;
        float minCx = SidraTokens.dpf(getContext(), 4) + thumbR;
        float maxCx = w - SidraTokens.dpf(getContext(), 4) - thumbR;
        float visualPos = getLayoutDirection() == LAYOUT_DIRECTION_RTL ? (1f - pos) : pos;
        float cx = minCx + (maxCx - minCx) * visualPos;
        float cy = h * 0.5f;

        int tTop = pos >= 0.5f ? 0xFFFFFFFF : 0xB8DDE8EA;
        int tBot = pos >= 0.5f ? 0xE8E2F6F0 : 0x889AB2B6;
        thumbPaint.setShader(new RadialGradient(
            cx - thumbR * 0.3f, cy - thumbR * 0.3f, thumbR * 1.4f,
            tTop, tBot, Shader.TileMode.CLAMP
        ));
        thumbStroke.setColor(pos >= 0.5f ? 0xCCFFFFFF : 0x44FFFFFF);
        canvas.drawCircle(cx, cy, thumbR, thumbPaint);
        canvas.drawCircle(cx, cy, thumbR, thumbStroke);
    }

    private static int blendColor(int c1, int c2, float ratio) {
        float inv = 1f - ratio;
        int r = Math.round(Color.red(c1) * inv + Color.red(c2) * ratio);
        int g = Math.round(Color.green(c1) * inv + Color.green(c2) * ratio);
        int b = Math.round(Color.blue(c1) * inv + Color.blue(c2) * ratio);
        return Color.rgb(r, g, b);
    }
}
