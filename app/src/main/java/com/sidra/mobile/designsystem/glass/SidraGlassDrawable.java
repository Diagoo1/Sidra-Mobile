package com.sidra.mobile.designsystem.glass;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.drawable.Drawable;
import com.sidra.mobile.designsystem.theme.SidraTheme;
import com.sidra.mobile.designsystem.tokens.SidraTokens;

public final class SidraGlassDrawable extends Drawable {
    public enum Tier {
        SURFACE,
        ELEVATED,
        INTERACTIVE,
        LENS,
        DOCK,
        MODAL,
        ICON_BADGE,
        TRACK
    }

    private final Tier tier;
    private final int accent;
    private final float radiusPx;
    private final Paint fillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint tintPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint borderPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint specPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF rect = new RectF();
    private final float strokePx;
    private boolean selected;

    public SidraGlassDrawable(Context ctx, Tier tier, int accent, float radiusDp) {
        this.tier = tier;
        this.accent = accent;
        this.radiusPx = SidraTokens.dpf(ctx, radiusDp);
        this.strokePx = Math.max(1f, SidraTokens.dpf(ctx, 1f));
        borderPaint.setStyle(Paint.Style.STROKE);
        borderPaint.setStrokeWidth(strokePx);
        specPaint.setStyle(Paint.Style.STROKE);
        specPaint.setStrokeWidth(strokePx);
    }

    public SidraGlassDrawable selected(boolean s) {
        this.selected = s;
        invalidateSelf();
        return this;
    }

    @Override
    protected void onBoundsChange(Rect b) {
        super.onBoundsChange(b);
        float half = strokePx * 0.5f;
        rect.set(b.left + half, b.top + half, b.right - half, b.bottom - half);
        rebuildShaders();
    }

    private void rebuildShaders() {
        if (rect.width() <= 0 || rect.height() <= 0) return;
        float top = rect.top, bot = rect.bottom, left = rect.left, right = rect.right;
        switch (tier) {
            case DOCK:
                fillPaint.setShader(new LinearGradient(0, top, 0, bot,
                    0xD6142C32, 0xEC09191E, Shader.TileMode.CLAMP));
                tintPaint.setShader(new LinearGradient(0, top, 0, bot,
                    SidraTheme.withAlpha(accent, 0.06f), 0x00000000, Shader.TileMode.CLAMP));
                borderPaint.setColor(0x26FFFFFF);
                specPaint.setColor(0x38FFFFFF);
                break;
            case MODAL:
                fillPaint.setShader(new LinearGradient(0, top, 0, bot,
                    0xF410282E, 0xFA08181D, Shader.TileMode.CLAMP));
                tintPaint.setShader(null);
                tintPaint.setColor(0x00000000);
                borderPaint.setColor(0x24FFFFFF);
                specPaint.setColor(0x30FFFFFF);
                break;
            case ELEVATED:
                fillPaint.setShader(new LinearGradient(left, top, right, bot,
                    0x1AFFFFFF, 0x08FFFFFF, Shader.TileMode.CLAMP));
                tintPaint.setShader(new LinearGradient(left, top, right, bot,
                    SidraTheme.withAlpha(accent, 0.10f), 0x00000000, Shader.TileMode.CLAMP));
                borderPaint.setColor(0x22FFFFFF);
                specPaint.setColor(0x30FFFFFF);
                break;
            case INTERACTIVE:
                fillPaint.setShader(new LinearGradient(left, top, right, bot,
                    0x26FFFFFF, 0x0EFFFFFF, Shader.TileMode.CLAMP));
                tintPaint.setShader(new LinearGradient(left, top, right, bot,
                    SidraTheme.withAlpha(accent, 0.18f), SidraTheme.withAlpha(accent, 0.06f), Shader.TileMode.CLAMP));
                borderPaint.setColor(SidraTheme.withAlpha(accent, 0.30f));
                specPaint.setColor(0x44FFFFFF);
                break;
            case LENS:
                fillPaint.setShader(new LinearGradient(left, top, right, bot,
                    0x2BFFFFFF, 0x0DFFFFFF, Shader.TileMode.CLAMP));
                tintPaint.setShader(new LinearGradient(left, top, right, bot,
                    SidraTheme.withAlpha(accent, 0.20f), 0x00000000, Shader.TileMode.CLAMP));
                borderPaint.setColor(SidraTheme.withAlpha(accent, 0.34f));
                specPaint.setColor(0x4DFFFFFF);
                break;
            case ICON_BADGE:
                fillPaint.setShader(new LinearGradient(left, top, right, bot,
                    0x1EFFFFFF, 0x0AFFFFFF, Shader.TileMode.CLAMP));
                tintPaint.setShader(new LinearGradient(left, top, right, bot,
                    SidraTheme.withAlpha(accent, 0.14f), SidraTheme.withAlpha(accent, 0.04f), Shader.TileMode.CLAMP));
                borderPaint.setColor(0x1EFFFFFF);
                specPaint.setColor(0x2EFFFFFF);
                break;
            case TRACK:
                fillPaint.setShader(null);
                fillPaint.setColor(0x0EFFFFFF);
                tintPaint.setShader(null);
                tintPaint.setColor(0x00000000);
                borderPaint.setColor(0x18FFFFFF);
                specPaint.setColor(0x00000000);
                break;
            case SURFACE:
            default:
                fillPaint.setShader(new LinearGradient(left, top, right, bot,
                    selected ? 0x26FFFFFF : 0x13FFFFFF, selected ? 0x0CFFFFFF : 0x06FFFFFF, Shader.TileMode.CLAMP));
                tintPaint.setShader(new LinearGradient(left, top, right, bot,
                    SidraTheme.withAlpha(accent, selected ? 0.18f : 0.05f), 0x00000000, Shader.TileMode.CLAMP));
                borderPaint.setColor(selected ? SidraTheme.withAlpha(accent, 0.38f) : 0x18FFFFFF);
                specPaint.setColor(selected ? 0x42FFFFFF : 0x28FFFFFF);
                break;
        }
    }

    @Override
    public void draw(Canvas canvas) {
        if (rect.width() <= 0 || rect.height() <= 0) return;
        float r = Math.min(radiusPx, Math.min(rect.width(), rect.height()) * 0.5f);
        canvas.drawRoundRect(rect, r, r, fillPaint);
        if (tintPaint.getShader() != null || tintPaint.getColor() != 0) {
            canvas.drawRoundRect(rect, r, r, tintPaint);
        }
        // Soft top specular highlight line
        if (specPaint.getColor() != 0) {
            canvas.save();
            canvas.clipRect(rect.left, rect.top, rect.right, rect.top + Math.max(r * 0.5f, 4f));
            RectF inner = new RectF(rect.left + strokePx, rect.top + strokePx, rect.right - strokePx, rect.bottom - strokePx);
            canvas.drawRoundRect(inner, Math.max(0f, r - strokePx), Math.max(0f, r - strokePx), specPaint);
            canvas.restore();
        }
        canvas.drawRoundRect(rect, r, r, borderPaint);
    }

    @Override public void setAlpha(int alpha) { fillPaint.setAlpha(alpha); invalidateSelf(); }
    @Override public void setColorFilter(ColorFilter cf) { fillPaint.setColorFilter(cf); invalidateSelf(); }
    @Override public int getOpacity() { return PixelFormat.TRANSLUCENT; }
}
