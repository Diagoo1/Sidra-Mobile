package com.sidra.mobile.features.remote;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RadialGradient;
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
 * Native Canvas Circular D-Pad V2:
 * - Independent directional press highlight & OK elevation glow
 * - Long-press auto-repeat (380ms initial delay, 160ms repeat interval for arrows)
 * - Optional haptic feedback
 */
public final class SidraRemotePad extends View {
    public interface OnKey { void onKey(String key); }

    private final SidraTheme theme;
    private final OnKey listener;
    private final boolean haptics;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Paint outerPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint borderPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint okPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint okBorder = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint activePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Drawable icUp, icDown, icLeft, icRight;
    private String pressedZone = null;
    private boolean repeated = false;

    private final Runnable repeatTask = new Runnable() {
        @Override public void run() {
            if (pressedZone != null && !"ok".equals(pressedZone)) {
                repeated = true;
                fireKey(pressedZone);
                handler.postDelayed(this, 160);
            }
        }
    };

    public SidraRemotePad(Context ctx, SidraTheme theme, boolean haptics, OnKey listener) {
        super(ctx);
        this.theme = theme;
        this.haptics = haptics;
        this.listener = listener;
        borderPaint.setStyle(Paint.Style.STROKE);
        borderPaint.setStrokeWidth(SidraTokens.dpf(ctx, 1.3f));
        borderPaint.setColor(0x32FFFFFF);

        okBorder.setStyle(Paint.Style.STROKE);
        okBorder.setStrokeWidth(SidraTokens.dpf(ctx, 1.5f));
        okBorder.setColor(SidraTheme.withAlpha(theme.accent(), 0.48f));

        activePaint.setColor(SidraTheme.withAlpha(theme.accent(), 0.30f));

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
        int size = SidraTokens.dp(getContext(), 224);
        setMeasuredDimension(size, size);
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        float cx = w * 0.5f, cy = h * 0.5f, r = Math.min(w, h) * 0.5f;
        outerPaint.setShader(new RadialGradient(cx, cy * 0.52f, r * 1.18f,
            0x2CFFFFFF, 0xE6091C22, Shader.TileMode.CLAMP));
        okPaint.setShader(new RadialGradient(cx, cy * 0.85f, r * 0.42f,
            SidraTheme.withAlpha(theme.accent(), 0.30f), 0x26FFFFFF, Shader.TileMode.CLAMP));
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

    @Override
    public boolean onTouchEvent(MotionEvent ev) {
        int a = ev.getActionMasked();
        if (a == MotionEvent.ACTION_DOWN) {
            pressedZone = hitTest(ev.getX(), ev.getY());
            repeated = false;
            handler.removeCallbacks(repeatTask);
            if (pressedZone != null && !"ok".equals(pressedZone)) {
                handler.postDelayed(repeatTask, 380);
            }
            invalidate();
            return pressedZone != null;
        } else if (a == MotionEvent.ACTION_UP) {
            handler.removeCallbacks(repeatTask);
            String z = hitTest(ev.getX(), ev.getY());
            if (!repeated && z != null && z.equals(pressedZone)) {
                fireKey(z);
            }
            pressedZone = null;
            invalidate();
            return true;
        } else if (a == MotionEvent.ACTION_CANCEL) {
            handler.removeCallbacks(repeatTask);
            pressedZone = null;
            invalidate();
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

        c.drawCircle(cx, cy, r, outerPaint);
        c.drawCircle(cx, cy, r, borderPaint);

        if (pressedZone != null && !"ok".equals(pressedZone)) {
            float hx = cx, hy = cy;
            if ("up".equals(pressedZone)) hy -= r * 0.66f;
            else if ("down".equals(pressedZone)) hy += r * 0.66f;
            else if ("left".equals(pressedZone)) hx -= r * 0.66f;
            else if ("right".equals(pressedZone)) hx += r * 0.66f;
            c.drawCircle(hx, hy, r * 0.25f, activePaint);
        }

        float okR = r * 0.34f;
        c.drawCircle(cx, cy, okR, "ok".equals(pressedZone) ? activePaint : okPaint);
        c.drawCircle(cx, cy, okR, okBorder);
        Paint.FontMetrics fm = textPaint.getFontMetrics();
        c.drawText("OK", cx, cy - (fm.ascent + fm.descent) * 0.5f, textPaint);

        int sz = SidraTokens.dp(getContext(), 22);
        drawIcon(c, icUp, cx, cy - r * 0.68f, sz);
        drawIcon(c, icDown, cx, cy + r * 0.68f, sz);
        drawIcon(c, icLeft, cx - r * 0.68f, cy, sz);
        drawIcon(c, icRight, cx + r * 0.68f, cy, sz);
    }

    private static void drawIcon(Canvas c, Drawable d, float cx, float cy, int sz) {
        if (d == null) return;
        int half = sz / 2;
        d.setBounds(Math.round(cx - half), Math.round(cy - half), Math.round(cx + half), Math.round(cy + half));
        d.draw(c);
    }
}
