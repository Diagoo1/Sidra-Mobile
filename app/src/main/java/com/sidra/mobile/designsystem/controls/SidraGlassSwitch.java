package com.sidra.mobile.designsystem.controls;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;
import android.view.View;
import com.sidra.mobile.designsystem.motion.SidraMotion;
import com.sidra.mobile.designsystem.theme.SidraTheme;
import com.sidra.mobile.designsystem.tokens.SidraTokens;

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
        borderPaint.setStrokeWidth(SidraTokens.dpf(ctx, 1f));
        thumbStroke.setStyle(Paint.Style.STROKE);
        thumbStroke.setStrokeWidth(SidraTokens.dpf(ctx, 1f));
        thumbStroke.setColor(0xA6FFFFFF);
    }

    @Override
    protected void onMeasure(int wSpec, int hSpec) {
        setMeasuredDimension(SidraTokens.dp(getContext(), 50), SidraTokens.dp(getContext(), 28));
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
        float pad = SidraTokens.dpf(getContext(), 1f);
        trackRect.set(pad, pad, w - pad, h - pad);
        float r = h * 0.5f;

        if (pos > 0.5f) {
            trackPaint.setColor(SidraTheme.withAlpha(theme.accent(), 0.28f));
            borderPaint.setColor(SidraTheme.withAlpha(theme.accent(), 0.42f));
        } else {
            trackPaint.setColor(0x1AFFFFFF);
            borderPaint.setColor(0x24FFFFFF);
        }
        canvas.drawRoundRect(trackRect, r, r, trackPaint);
        canvas.drawRoundRect(trackRect, r, r, borderPaint);

        float thumbR = (h - SidraTokens.dpf(getContext(), 8)) * 0.5f;
        float minCx = SidraTokens.dpf(getContext(), 4) + thumbR;
        float maxCx = w - SidraTokens.dpf(getContext(), 4) - thumbR;
        float visualPos = getLayoutDirection() == LAYOUT_DIRECTION_RTL ? (1f - pos) : pos;
        float cx = minCx + (maxCx - minCx) * visualPos;
        float cy = h * 0.5f;

        thumbPaint.setShader(new RadialGradient(
            cx - thumbR * 0.3f, cy - thumbR * 0.3f, thumbR * 1.4f,
            0xF5FFFFFF, 0xCCD8E8EA, Shader.TileMode.CLAMP
        ));
        canvas.drawCircle(cx, cy, thumbR, thumbPaint);
        canvas.drawCircle(cx, cy, thumbR, thumbStroke);
    }
}
