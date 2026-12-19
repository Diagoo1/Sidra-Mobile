package com.sidra.mobile.features.remote;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.drawable.Drawable;
import android.os.Handler;
import android.os.Looper;
import android.view.HapticFeedbackConstants;
import android.view.MotionEvent;
import android.view.View;
import com.sidra.mobile.designsystem.icons.SidraIcons;
import com.sidra.mobile.designsystem.theme.SidraTheme;
import com.sidra.mobile.designsystem.tokens.SidraTokens;

/**
 * Native Canvas Circular D-Pad V3 (Pro Remote):
 * - Independent directional wedge illumination (arc highlight) per zone (up/down/left/right) + OK glow
 * - Immediate haptic response on touch + reliable long-press auto-repeat (360ms delay, 150ms interval)
 * - Strictly cancels repeat on ACTION_UP, ACTION_CANCEL, or finger sliding off the pressed zone
 * - Zero allocations in onDraw()
 */
public final class SidraRemotePad extends View {
    public interface OnKey { void onKey(String key); }

    private final SidraTheme theme;
    private final OnKey listener;
    private final boolean haptics;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Paint outerPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint borderPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint dividerPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint okPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint okBorder = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint wedgePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint activeOkPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF ringArcRect = new RectF();
    private final Drawable icUp, icDown, icLeft, icRight;
    private String pressedZone = null;
    private boolean repeated = false;

    private final Runnable repeatTask = new Runnable() {
        @Override public void run() {
            if (pressedZone != null && !"ok".equals(pressedZone)) {
                repeated = true;
                fireKey(pressedZone);
                handler.postDelayed(this, 150);
            }
        }
    };

    public SidraRemotePad(Context ctx, SidraTheme theme, boolean haptics, OnKey listener) {
        super(ctx);
        this.theme = theme;
        this.haptics = haptics;
        this.listener = listener;
        setFocusable(true);
        setContentDescription(theme.t("دائرة التحكم بالاتجاهات وزر الموافقة للريموت", "Directional remote D-pad and OK button"));
        borderPaint.setStyle(Paint.Style.STROKE);
        borderPaint.setStrokeWidth(SidraTokens.dpf(ctx, 1.3f));
        borderPaint.setColor(0x38FFFFFF);

        dividerPaint.setStyle(Paint.Style.STROKE);
        dividerPaint.setStrokeWidth(SidraTokens.dpf(ctx, 1f));
        dividerPaint.setColor(0x14FFFFFF);

        okBorder.setStyle(Paint.Style.STROKE);
        okBorder.setStrokeWidth(SidraTokens.dpf(ctx, 1.5f));
        okBorder.setColor(SidraTheme.withAlpha(theme.accent(), 0.56f));

        wedgePaint.setStyle(Paint.Style.STROKE);
        wedgePaint.setColor(SidraTheme.withAlpha(theme.accent(), 0.38f));

        activeOkPaint.setStyle(Paint.Style.FILL);
        activeOkPaint.setColor(SidraTheme.withAlpha(theme.accent(), 0.44f));

        textPaint.setColor(SidraTokens.INK);
        textPaint.setTypeface(theme.bold());
        textPaint.setTextAlign(Paint.Align.CENTER);
        textPaint.setTextSize(SidraTokens.dpf(ctx, 19));

        icUp = SidraIcons.get(ctx, "caret_up", SidraTokens.INK);
        icDown = SidraIcons.get(ctx, "caret_down", SidraTokens.INK);
        icLeft = SidraIcons.get(ctx, "caret_left", SidraTokens.INK);
        icRight = SidraIcons.get(ctx, "caret_right", SidraTokens.INK);
    }

    private void fireKey(String k) {
        if (haptics) performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY);
        if (listener != null) listener.onKey(k);
    }

    @Override
    protected void onMeasure(int wSpec, int hSpec) {
        int size = SidraTokens.dp(getContext(), 202);
        setMeasuredDimension(size, size);
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        float cx = w * 0.5f, cy = h * 0.5f, r = Math.min(w, h) * 0.5f - SidraTokens.dpf(getContext(), 2);
        // Serene V10 Liquid Glass D-pad depth (calm crystal teal instead of heavy glossy ring)
        outerPaint.setShader(new RadialGradient(cx * 0.72f, cy * 0.42f, r * 1.32f,
            0x44194A52, 0xA8051419, Shader.TileMode.CLAMP));
        okPaint.setShader(new RadialGradient(cx * 0.84f, cy * 0.76f, r * 0.50f,
            0x621E5760, 0x6A092026, Shader.TileMode.CLAMP));
        float midR = r * 0.68f;
        wedgePaint.setStrokeWidth(r * 0.56f);
        ringArcRect.set(cx - midR, cy - midR, cx + midR, cy + midR);
    }

    private String hitTest(float x, float y) {
        float cx = getWidth() * 0.5f, cy = getHeight() * 0.5f;
        float r = Math.min(cx, cy);
        float dx = x - cx, dy = y - cy;
        float dist = (float) Math.hypot(dx, dy);
        if (dist > r) return null;
        if (dist <= r * 0.36f) return "ok";
        if (Math.abs(dx) > Math.abs(dy)) return dx > 0 ? "right" : "left";
        return dy > 0 ? "down" : "up";
    }

    private void cancelPress() {
        handler.removeCallbacks(repeatTask);
        if (pressedZone != null) {
            pressedZone = null;
            invalidate();
        }
    }

    @Override
    public boolean onTouchEvent(MotionEvent ev) {
        int a = ev.getActionMasked();
        if (a == MotionEvent.ACTION_DOWN) {
            String z = hitTest(ev.getX(), ev.getY());
            if (z == null) return false;
            pressedZone = z;
            repeated = false;
            if (haptics) performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK);
            handler.removeCallbacks(repeatTask);
            if (!"ok".equals(pressedZone)) {
                handler.postDelayed(repeatTask, 360);
            }
            if (getParent() != null) getParent().requestDisallowInterceptTouchEvent(true);
            invalidate();
            return true;
        } else if (a == MotionEvent.ACTION_MOVE) {
            if (pressedZone != null) {
                String nowZ = hitTest(ev.getX(), ev.getY());
                if (!pressedZone.equals(nowZ)) {
                    cancelPress();
                }
            }
            return true;
        } else if (a == MotionEvent.ACTION_UP) {
            handler.removeCallbacks(repeatTask);
            String z = hitTest(ev.getX(), ev.getY());
            if (!repeated && z != null && z.equals(pressedZone)) {
                fireKey(z);
            }
            pressedZone = null;
            if (getParent() != null) getParent().requestDisallowInterceptTouchEvent(false);
            invalidate();
            return true;
        } else if (a == MotionEvent.ACTION_CANCEL) {
            cancelPress();
            if (getParent() != null) getParent().requestDisallowInterceptTouchEvent(false);
            return true;
        }
        return super.onTouchEvent(ev);
    }

    @Override
    protected void onDetachedFromWindow() {
        super.onDetachedFromWindow();
        handler.removeCallbacks(repeatTask);
    }

    @Override
    protected void onDraw(Canvas c) {
        float cx = getWidth() * 0.5f, cy = getHeight() * 0.5f;
        float r = Math.min(cx, cy) - SidraTokens.dpf(getContext(), 2);

        // Base glass pad
        c.drawCircle(cx, cy, r, outerPaint);

        // Subtle diagonal sector hairlines separating 4 directions
        float dIn = r * 0.39f, dOut = r * 0.94f;
        float k = 0.7071f;
        c.drawLine(cx - dIn * k, cy - dIn * k, cx - dOut * k, cy - dOut * k, dividerPaint);
        c.drawLine(cx + dIn * k, cy - dIn * k, cx + dOut * k, cy - dOut * k, dividerPaint);
        c.drawLine(cx - dIn * k, cy + dIn * k, cx - dOut * k, cy + dOut * k, dividerPaint);
        c.drawLine(cx + dIn * k, cy + dIn * k, cx + dOut * k, cy + dOut * k, dividerPaint);

        // Independent illuminated directional wedge when pressed
        if (pressedZone != null && !"ok".equals(pressedZone)) {
            float startDeg = 0f;
            if ("right".equals(pressedZone)) startDeg = -43f;
            else if ("down".equals(pressedZone)) startDeg = 47f;
            else if ("left".equals(pressedZone)) startDeg = 137f;
            else if ("up".equals(pressedZone)) startDeg = 227f;
            c.drawArc(ringArcRect, startDeg, 86f, false, wedgePaint);
        }

        c.drawCircle(cx, cy, r, borderPaint);

        // Center OK button
        float okR = r * 0.35f;
        c.drawCircle(cx, cy, okR, "ok".equals(pressedZone) ? activeOkPaint : okPaint);
        c.drawCircle(cx, cy, okR, okBorder);
        Paint.FontMetrics fm = textPaint.getFontMetrics();
        c.drawText("OK", cx, cy - (fm.ascent + fm.descent) * 0.5f, textPaint);

        int sz = SidraTokens.dp(getContext(), 22);
        drawIcon(c, icUp, cx, cy - r * 0.68f, sz, "up".equals(pressedZone));
        drawIcon(c, icDown, cx, cy + r * 0.68f, sz, "down".equals(pressedZone));
        drawIcon(c, icLeft, cx - r * 0.68f, cy, sz, "left".equals(pressedZone));
        drawIcon(c, icRight, cx + r * 0.68f, cy, sz, "right".equals(pressedZone));
    }

    private void drawIcon(Canvas c, Drawable d, float cx, float cy, int sz, boolean active) {
        if (d == null) return;
        int s = active ? Math.round(sz * 1.12f) : sz;
        int half = s / 2;
        d.setAlpha(active ? 255 : 225);
        d.setBounds(Math.round(cx - half), Math.round(cy - half), Math.round(cx + half), Math.round(cy + half));
        d.draw(c);
    }
}
