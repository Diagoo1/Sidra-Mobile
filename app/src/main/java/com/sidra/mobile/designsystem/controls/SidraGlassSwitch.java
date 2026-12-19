package com.sidra.mobile.designsystem.controls;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Shader;
import android.view.View;
import android.view.accessibility.AccessibilityNodeInfo;
import com.sidra.mobile.designsystem.motion.SidraMotion;
import com.sidra.mobile.designsystem.theme.SidraTheme;
import com.sidra.mobile.designsystem.tokens.SidraTokens;

/**
 * 60 FPS Optimized Liquid Glass Switch:
 * Pre-computes track shaders in onSizeChanged() so onDraw() performs ZERO allocations.
 */
public final class SidraGlassSwitch extends View {
    private final SidraTheme theme;
    private final Paint trackOnPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint trackOffPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint borderPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint thumbPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint thumbStroke = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF trackRect = new RectF();
    private final float padPx, thumbPadPx;
    private boolean checked;
    private float pos;
    private ValueAnimator slideAnim;

    public SidraGlassSwitch(Context ctx, SidraTheme theme, boolean initial) {
        super(ctx);
        this.theme = theme;
        this.checked = initial;
        this.pos = initial ? 1f : 0f;
        this.padPx = SidraTokens.dpf(ctx, 1.2f);
        this.thumbPadPx = SidraTokens.dpf(ctx, 4f);
        trackOffPaint.setColor(0x52041014);
        borderPaint.setStyle(Paint.Style.STROKE);
        borderPaint.setStrokeWidth(SidraTokens.dpf(ctx, 1.15f));
        thumbStroke.setStyle(Paint.Style.STROKE);
        thumbStroke.setStrokeWidth(SidraTokens.dpf(ctx, 1f));
        setFocusable(true);
    }

    @Override
    public void onInitializeAccessibilityNodeInfo(AccessibilityNodeInfo info) {
        super.onInitializeAccessibilityNodeInfo(info);
        info.setClassName("android.widget.Switch");
        info.setCheckable(true);
        info.setChecked(checked);
    }

    @Override
    protected void onMeasure(int wSpec, int hSpec) {
        setMeasuredDimension(SidraTokens.dp(getContext(), 52), SidraTokens.dp(getContext(), 30));
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        trackRect.set(padPx, padPx, w - padPx, h - padPx);
        int onStart = blendColor(0xFF2CB67D, theme.accent(), 0.25f);
        int onEnd = blendColor(0xFF1F8F6A, theme.accent(), 0.35f);
        trackOnPaint.setShader(new LinearGradient(0, 0, w, h,
            SidraTheme.withAlpha(onStart, 0.85f), SidraTheme.withAlpha(onEnd, 0.72f), Shader.TileMode.CLAMP));
    }

    public void setChecked(boolean on, boolean animate) {
        this.checked = on;
        if (slideAnim != null) { slideAnim.cancel(); slideAnim = null; }
        float target = on ? 1f : 0f;
        if (!animate || theme.reduceMotion()) {
            pos = target;
            invalidate();
            return;
        }
        slideAnim = ValueAnimator.ofFloat(pos, target);
        slideAnim.setDuration(200);
        slideAnim.setInterpolator(SidraMotion.SPRING);
        slideAnim.addUpdateListener(a -> { pos = (float) a.getAnimatedValue(); invalidate(); });
        slideAnim.start();
    }

    public boolean isChecked() { return checked; }

    @Override
    protected void onDetachedFromWindow() {
        super.onDetachedFromWindow();
        if (slideAnim != null) { slideAnim.cancel(); slideAnim = null; }
    }

    @Override
    protected void onDraw(Canvas canvas) {
        float w = getWidth(), h = getHeight();
        float r = h * 0.5f;
        boolean on = pos >= 0.5f;

        canvas.drawRoundRect(trackRect, r, r, on ? trackOnPaint : trackOffPaint);
        borderPaint.setColor(on ? 0x708EF2C8 : 0x28FFFFFF);
        canvas.drawRoundRect(trackRect, r, r, borderPaint);

        float thumbR = (h - thumbPadPx * 2f) * 0.5f;
        float minCx = thumbPadPx + thumbR;
        float maxCx = w - thumbPadPx - thumbR;
        float visualPos = getLayoutDirection() == LAYOUT_DIRECTION_RTL ? (1f - pos) : pos;
        float cx = minCx + (maxCx - minCx) * visualPos;
        float cy = h * 0.5f;

        thumbPaint.setColor(on ? 0xFFF4FDF9 : 0xB8C8D8DC);
        thumbStroke.setColor(on ? 0xCCFFFFFF : 0x44FFFFFF);
        canvas.drawCircle(cx, cy, thumbR, thumbPaint);
        canvas.drawCircle(cx, cy, thumbR, thumbStroke);
    }

    private static int blendColor(int c1, int c2, float ratio) {
        float inv = 1f - ratio;
        return Color.rgb(
            Math.round(Color.red(c1) * inv + Color.red(c2) * ratio),
            Math.round(Color.green(c1) * inv + Color.green(c2) * ratio),
            Math.round(Color.blue(c1) * inv + Color.blue(c2) * ratio));
    }
}
