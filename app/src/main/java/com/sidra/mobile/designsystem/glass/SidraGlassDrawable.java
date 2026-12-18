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

/**
 * SIDRA Liquid Glass V2 Material Engine.
 * Multi-layer specular glass renderer using Native Canvas shaders:
 * 1. Base translucent depth fill (distinct per material tier)
 * 2. Diagonal glass refraction sheen (135 deg)
 * 3. Subtle accent tint layer
 * 4. Top specular inner-edge highlight + bottom soft bounce reflection
 * 5. Crisp 1dp hairline glass rim
 */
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
    private final float strokePx;
    private final Paint basePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint sheenPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint tintPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint borderPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint specTopPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint specBotPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF rect = new RectF();
    private final RectF innerRect = new RectF();
    private boolean selected;

    public SidraGlassDrawable(Context ctx, Tier tier, int accent, float radiusDp) {
        this.tier = tier;
        this.accent = accent;
        this.radiusPx = SidraTokens.dpf(ctx, radiusDp);
        this.strokePx = Math.max(1f, SidraTokens.dpf(ctx, 1f));
        borderPaint.setStyle(Paint.Style.STROKE);
        borderPaint.setStrokeWidth(strokePx);
        specTopPaint.setStyle(Paint.Style.STROKE);
        specTopPaint.setStrokeWidth(strokePx * 1.15f);
        specBotPaint.setStyle(Paint.Style.STROKE);
        specBotPaint.setStrokeWidth(strokePx * 0.9f);
    }

    public SidraGlassDrawable selected(boolean s) {
        this.selected = s;
        rebuildShaders();
        invalidateSelf();
        return this;
    }

    @Override
    protected void onBoundsChange(Rect b) {
        super.onBoundsChange(b);
        float half = strokePx * 0.5f;
        rect.set(b.left + half, b.top + half, b.right - half, b.bottom - half);
        innerRect.set(rect.left + strokePx, rect.top + strokePx, rect.right - strokePx, rect.bottom - strokePx);
        rebuildShaders();
    }

    private void rebuildShaders() {
        if (rect.width() <= 0 || rect.height() <= 0) return;
        float l = rect.left, t = rect.top, r = rect.right, b = rect.bottom;

        // Subtle diagonal glass refraction sheen
        sheenPaint.setShader(new LinearGradient(l, t, r * 0.72f, b * 0.65f,
            new int[]{0x18FFFFFF, 0x05FFFFFF, 0x00FFFFFF},
            new float[]{0f, 0.42f, 1f}, Shader.TileMode.CLAMP));

        switch (tier) {
            case DOCK:
                basePaint.setShader(new LinearGradient(0, t, 0, b,
                    0xE6122E35, 0xF507171C, Shader.TileMode.CLAMP));
                tintPaint.setShader(new LinearGradient(0, t, 0, b,
                    SidraTheme.withAlpha(accent, 0.09f), 0x00000000, Shader.TileMode.CLAMP));
                borderPaint.setColor(0x30FFFFFF);
                specTopPaint.setColor(0x52FFFFFF);
                specBotPaint.setColor(0x14FFFFFF);
                break;
            case MODAL:
                basePaint.setShader(new LinearGradient(0, t, 0, b,
                    0xF6112C33, 0xFC07161B, Shader.TileMode.CLAMP));
                tintPaint.setShader(null);
                tintPaint.setColor(0x00000000);
                borderPaint.setColor(0x2CFFFFFF);
                specTopPaint.setColor(0x46FFFFFF);
                specBotPaint.setColor(0x00000000);
                break;
            case ELEVATED:
                basePaint.setShader(new LinearGradient(l, t, r, b,
                    0x241B464B, 0xCC0D2329, Shader.TileMode.CLAMP));
                tintPaint.setShader(new LinearGradient(l, t, r, b,
                    SidraTheme.withAlpha(accent, 0.13f), SidraTheme.withAlpha(accent, 0.02f), Shader.TileMode.CLAMP));
                borderPaint.setColor(0x2BFFFFFF);
                specTopPaint.setColor(0x48FFFFFF);
                specBotPaint.setColor(0x16FFFFFF);
                break;
            case INTERACTIVE:
                basePaint.setShader(new LinearGradient(l, t, r, b,
                    0x34FFFFFF, 0x12FFFFFF, Shader.TileMode.CLAMP));
                tintPaint.setShader(new LinearGradient(l, t, r, b,
                    SidraTheme.withAlpha(accent, 0.24f), SidraTheme.withAlpha(accent, 0.08f), Shader.TileMode.CLAMP));
                borderPaint.setColor(SidraTheme.withAlpha(accent, 0.42f));
                specTopPaint.setColor(0x60FFFFFF);
                specBotPaint.setColor(0x1CFFFFFF);
                break;
            case LENS:
                basePaint.setShader(new LinearGradient(l, t, r, b,
                    0x36FFFFFF, 0x12FFFFFF, Shader.TileMode.CLAMP));
                tintPaint.setShader(new LinearGradient(l, t, r, b,
                    SidraTheme.withAlpha(accent, 0.28f), SidraTheme.withAlpha(accent, 0.06f), Shader.TileMode.CLAMP));
                borderPaint.setColor(SidraTheme.withAlpha(accent, 0.48f));
                specTopPaint.setColor(0x66FFFFFF);
                specBotPaint.setColor(0x1EFFFFFF);
                break;
            case ICON_BADGE:
                basePaint.setShader(new LinearGradient(l, t, r, b,
                    0x24FFFFFF, 0x0AFFFFFF, Shader.TileMode.CLAMP));
                tintPaint.setShader(new LinearGradient(l, t, r, b,
                    SidraTheme.withAlpha(accent, 0.18f), SidraTheme.withAlpha(accent, 0.04f), Shader.TileMode.CLAMP));
                borderPaint.setColor(0x24FFFFFF);
                specTopPaint.setColor(0x40FFFFFF);
                specBotPaint.setColor(0x0EFFFFFF);
                break;
            case TRACK:
                basePaint.setShader(null);
                basePaint.setColor(0x2E041014);
                sheenPaint.setShader(null);
                sheenPaint.setColor(0x00000000);
                tintPaint.setShader(null);
                tintPaint.setColor(0x00000000);
                borderPaint.setColor(0x1EFFFFFF);
                specTopPaint.setColor(0x00000000);
                specBotPaint.setColor(0x14FFFFFF);
                break;
            case SURFACE:
            default:
                basePaint.setShader(new LinearGradient(l, t, r, b,
                    selected ? 0x2EFFFFFF : 0x19FFFFFF, selected ? 0x10FFFFFF : 0x07FFFFFF, Shader.TileMode.CLAMP));
                tintPaint.setShader(new LinearGradient(l, t, r, b,
                    SidraTheme.withAlpha(accent, selected ? 0.24f : 0.06f), 0x00000000, Shader.TileMode.CLAMP));
                borderPaint.setColor(selected ? SidraTheme.withAlpha(accent, 0.48f) : 0x1DFFFFFF);
                specTopPaint.setColor(selected ? 0x56FFFFFF : 0x36FFFFFF);
                specBotPaint.setColor(0x10FFFFFF);
                break;
        }
    }

    @Override
    public void draw(Canvas canvas) {
        if (rect.width() <= 0 || rect.height() <= 0) return;
        float r = Math.min(radiusPx, Math.min(rect.width(), rect.height()) * 0.5f);

        canvas.drawRoundRect(rect, r, r, basePaint);
        if (sheenPaint.getShader() != null) canvas.drawRoundRect(rect, r, r, sheenPaint);
        if (tintPaint.getShader() != null || tintPaint.getColor() != 0) canvas.drawRoundRect(rect, r, r, tintPaint);

        float ir = Math.max(0f, r - strokePx);
        // Top specular rim reflection
        if (specTopPaint.getColor() != 0) {
            canvas.save();
            canvas.clipRect(rect.left, rect.top, rect.right, rect.top + Math.max(r * 0.52f, 5f));
            canvas.drawRoundRect(innerRect, ir, ir, specTopPaint);
            canvas.restore();
        }
        // Subtle bottom bounce reflection
        if (specBotPaint.getColor() != 0) {
            canvas.save();
            canvas.clipRect(rect.left, rect.bottom - Math.max(r * 0.4f, 4f), rect.right, rect.bottom);
            canvas.drawRoundRect(innerRect, ir, ir, specBotPaint);
            canvas.restore();
        }
        // Crisp hairline outer glass border
        canvas.drawRoundRect(rect, r, r, borderPaint);
    }

    @Override public void setAlpha(int alpha) { basePaint.setAlpha(alpha); invalidateSelf(); }
    @Override public void setColorFilter(ColorFilter cf) { basePaint.setColorFilter(cf); invalidateSelf(); }
    @Override public int getOpacity() { return PixelFormat.TRANSLUCENT; }
}
