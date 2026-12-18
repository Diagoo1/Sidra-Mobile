package com.sidra.mobile.features.remote;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RadialGradient;
import android.graphics.Shader;
import android.graphics.drawable.Drawable;
import android.view.HapticFeedbackConstants;
import android.view.MotionEvent;
import android.view.View;
import com.sidra.mobile.designsystem.icons.SidraIcons;
import com.sidra.mobile.designsystem.theme.SidraTheme;
import com.sidra.mobile.designsystem.tokens.SidraTokens;

public final class SidraRemotePad extends View {
    public interface OnKey { void onKey(String key); }

    private final SidraTheme theme;
    private final OnKey listener;
    private final Paint outerPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint borderPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint okPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint okBorder = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint activePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Drawable icUp, icDown, icLeft, icRight;
    private String pressedZone = null;

    public SidraRemotePad(Context ctx, SidraTheme theme, OnKey listener) {
        super(ctx);
        this.theme = theme;
        this.listener = listener;
        borderPaint.setStyle(Paint.Style.STROKE);
        borderPaint.setStrokeWidth(SidraTokens.dpf(ctx, 1.2f));
        borderPaint.setColor(0x28FFFFFF);

        okBorder.setStyle(Paint.Style.STROKE);
        okBorder.setStrokeWidth(SidraTokens.dpf(ctx, 1.4f));
        okBorder.setColor(SidraTheme.withAlpha(theme.accent(), 0.42f));

        activePaint.setColor(SidraTheme.withAlpha(theme.accent(), 0.24f));

        textPaint.setColor(SidraTokens.INK);
        textPaint.setTypeface(theme.bold());
        textPaint.setTextAlign(Paint.Align.CENTER);
        textPaint.setTextSize(SidraTokens.dpf(ctx, 19));

        icUp = SidraIcons.get(ctx, "caret_up", SidraTokens.INK);
        icDown = SidraIcons.get(ctx, "caret_down", SidraTokens.INK);
        icLeft = SidraIcons.get(ctx, "caret_left", SidraTokens.INK);
        icRight = SidraIcons.get(ctx, "caret_right", SidraTokens.INK);
    }

    @Override
    protected void onMeasure(int wSpec, int hSpec) {
        int size = SidraTokens.dp(getContext(), 224);
        setMeasuredDimension(size, size);
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        float cx = w * 0.5f, cy = h * 0.5f, r = Math.min(w, h) * 0.5f;
        outerPaint.setShader(new RadialGradient(cx, cy * 0.55f, r * 1.15f,
            0x26FFFFFF, 0xE20A1E24, Shader.TileMode.CLAMP));
        okPaint.setShader(new RadialGradient(cx, cy * 0.88f, r * 0.42f,
            SidraTheme.withAlpha(theme.accent(), 0.26f), 0x22FFFFFF, Shader.TileMode.CLAMP));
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
            invalidate();
            return pressedZone != null;
        } else if (a == MotionEvent.ACTION_UP) {
            String z = hitTest(ev.getX(), ev.getY());
            if (z != null && z.equals(pressedZone)) {
                performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY);
                if (listener != null) listener.onKey(z);
            }
            pressedZone = null;
            invalidate();
            return true;
        } else if (a == MotionEvent.ACTION_CANCEL) {
            pressedZone = null;
            invalidate();
            return true;
        }
        return super.onTouchEvent(ev);
    }

    @Override
    protected void onDraw(Canvas c) {
        float cx = getWidth() * 0.5f, cy = getHeight() * 0.5f;
        float r = Math.min(cx, cy) - SidraTokens.dpf(getContext(), 2);

        // Outer glass wheel
        c.drawCircle(cx, cy, r, outerPaint);
        c.drawCircle(cx, cy, r, borderPaint);

        // Pressed direction highlight
        if (pressedZone != null && !"ok".equals(pressedZone)) {
            float hx = cx, hy = cy;
            if ("up".equals(pressedZone)) hy -= r * 0.66f;
            else if ("down".equals(pressedZone)) hy += r * 0.66f;
            else if ("left".equals(pressedZone)) hx -= r * 0.66f;
            else if ("right".equals(pressedZone)) hx += r * 0.66f;
            c.drawCircle(hx, hy, r * 0.24f, activePaint);
        }

        // Center OK button
        float okR = r * 0.34f;
        c.drawCircle(cx, cy, okR, "ok".equals(pressedZone) ? activePaint : okPaint);
        c.drawCircle(cx, cy, okR, okBorder);
        Paint.FontMetrics fm = textPaint.getFontMetrics();
        c.drawText("OK", cx, cy - (fm.ascent + fm.descent) * 0.5f, textPaint);

        // Phosphor directional chevrons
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
