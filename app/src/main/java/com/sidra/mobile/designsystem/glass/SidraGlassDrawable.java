package com.sidra.mobile.designsystem.glass;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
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
 * SIDRA Liquid Glass V8 Material Engine (Optical Dual-Corner Specular Glass).
 *
 * - Diagonal dual-corner specular rim (razor-thin 0.8dp stroke catching crisp light at
 *   top-left and secondary caustic refraction at bottom-right, whisper-quiet along mid edges).
 * - Pure translucent optical interiors (eliminates cloudy gray wash and thick outlines).
 * - Consistent pressed, selected, and disabled states without per-frame allocations.
 * - ZERO object allocations inside draw(); all gradients precomputed in onBoundsChange().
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
        TRACK,
        DESTRUCTIVE
    }

    private final Tier tier;
    private final int accent;
    private final float radiusPx;
    private final float strokePx;
    private final float insetPx;
    private final Paint basePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint sheenPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint rimPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint pressPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF rect = new RectF();
    private final RectF innerRect = new RectF();
    private boolean hasSheen;
    private boolean selected;
    private boolean pressed;
    private boolean disabled;
    private float cachedW = -1f, cachedH = -1f;

    public SidraGlassDrawable(Context ctx, Tier tier, int accent, float radiusDp) {
        this.tier = tier;
        this.accent = accent;
        this.radiusPx = SidraTokens.dpf(ctx, radiusDp);
        // Razor-thin optical glass edge (0.8dp - 1.0dp, never heavy thick borders)
        float stDp = (tier == Tier.LENS || tier == Tier.MODAL) ? 0.95f : 0.80f;
        this.strokePx = Math.max(1f, SidraTokens.dpf(ctx, stDp));
        this.insetPx = SidraTokens.dpf(ctx, 1.0f);
        rimPaint.setStyle(Paint.Style.STROKE);
        rimPaint.setStrokeWidth(strokePx);
        pressPaint.setStyle(Paint.Style.FILL);
        pressPaint.setColor(0x18FFFFFF);
    }

    public SidraGlassDrawable selected(boolean s) {
        if (this.selected == s) return this;
        this.selected = s;
        cachedW = -1f;
        rebuildShaders();
        invalidateSelf();
        return this;
    }

    public void setPressedState(boolean p) {
        if (this.pressed == p) return;
        this.pressed = p;
        invalidateSelf();
    }

    public void setDisabledState(boolean d) {
        if (this.disabled == d) return;
        this.disabled = d;
        invalidateSelf();
    }

    @Override
    protected void onBoundsChange(Rect b) {
        super.onBoundsChange(b);
        float half = strokePx * 0.5f;
        rect.set(b.left + half, b.top + half, b.right - half, b.bottom - half);
        innerRect.set(rect.left + insetPx, rect.top + insetPx, rect.right - insetPx, rect.bottom - insetPx);
        rebuildShaders();
    }

    private static int blend(int base, int tint, float ratio) {
        int a = Color.alpha(base);
        int r = Math.round(Color.red(base) * (1f - ratio) + Color.red(tint) * ratio);
        int g = Math.round(Color.green(base) * (1f - ratio) + Color.green(tint) * ratio);
        int bl = Math.round(Color.blue(base) * (1f - ratio) + Color.blue(tint) * ratio);
        return Color.argb(a, r, g, bl);
    }

    /** Diagonal dual-corner specular rim catching light at top-left (0.0) and bottom-right (1.0). */
    private static LinearGradient specularRim(float l, float t, float r, float b, int topLeft, int mid, int botRight) {
        return new LinearGradient(l, t, r, b,
            new int[]{topLeft, mid, 0x06FFFFFF, mid, botRight},
            new float[]{0f, 0.22f, 0.50f, 0.78f, 1f},
            Shader.TileMode.CLAMP);
    }

    private void rebuildShaders() {
        float w = rect.width(), h = rect.height();
        if (w <= 0 || h <= 0) return;
        if (Math.abs(w - cachedW) < 0.5f && Math.abs(h - cachedH) < 0.5f) return;
        cachedW = w;
        cachedH = h;

        float l = rect.left, t = rect.top, r = rect.right, b = rect.bottom;
        hasSheen = false;
        sheenPaint.setShader(null);

        switch (tier) {
            case DOCK:
                // Deep translucent floating iOS-style obsidian-teal dock capsule
                basePaint.setShader(new LinearGradient(0, t, 0, b,
                    blend(0xA407181E, accent, 0.03f), 0xC2030C10, Shader.TileMode.CLAMP));
                hasSheen = true;
                sheenPaint.setShader(new LinearGradient(0, t, 0, t + h * 0.28f,
                    0x12FFFFFF, 0x00FFFFFF, Shader.TileMode.CLAMP));
                rimPaint.setShader(specularRim(l, t, r, b, 0x52FFFFFF, 0x16FFFFFF, 0x34FFFFFF));
                break;

            case LENS:
                // Luminous optical floating crystal pill for active Dock tab & active segment
                basePaint.setShader(new LinearGradient(l, t, r, b,
                    blend(0x3CFFFFFF, accent, 0.22f), blend(0x18D2EAEE, accent, 0.14f), Shader.TileMode.CLAMP));
                hasSheen = true;
                sheenPaint.setShader(new LinearGradient(0, t, 0, t + h * 0.45f,
                    0x24FFFFFF, 0x00FFFFFF, Shader.TileMode.CLAMP));
                rimPaint.setShader(specularRim(l, t, r, b, 0x9CFFFFFF, 0x22FFFFFF, 0x58FFFFFF));
                break;

            case MODAL:
                // Smoked high-clarity frosted modal glass for unified SIDRA dialogs & sheets
                basePaint.setShader(new LinearGradient(l, t, r, b,
                    blend(0xE20B232A, accent, 0.05f), 0xF2041116, Shader.TileMode.CLAMP));
                hasSheen = true;
                sheenPaint.setShader(new LinearGradient(l, t, l + w * 0.55f, t + h * 0.30f,
                    0x14FFFFFF, 0x00FFFFFF, Shader.TileMode.CLAMP));
                rimPaint.setShader(specularRim(l, t, r, b, 0x6CFFFFFF, 0x1AFFFFFF, 0x3CFFFFFF));
                break;

            case ELEVATED:
                // Architectural translucent hero card — lets SIDRA emerald depth breathe through
                basePaint.setShader(new LinearGradient(l, t, r, b,
                    blend(0x46153F48, accent, 0.08f), blend(0x2A071A20, accent, 0.02f), Shader.TileMode.CLAMP));
                hasSheen = true;
                sheenPaint.setShader(new LinearGradient(l, t, l + w * 0.48f, t + h * 0.40f,
                    0x18FFFFFF, 0x00FFFFFF, Shader.TileMode.CLAMP));
                rimPaint.setShader(specularRim(l, t, r, b, 0x62FFFFFF, 0x18FFFFFF, 0x36FFFFFF));
                break;

            case INTERACTIVE:
                // Crystal-clear primary CTA button with luminous diagonal specular corners
                basePaint.setShader(new LinearGradient(l, t, r, b,
                    blend(0x741D5F6A, accent, 0.16f), blend(0x520D323A, accent, 0.08f), Shader.TileMode.CLAMP));
                hasSheen = true;
                sheenPaint.setShader(new LinearGradient(0, t, 0, t + h * 0.46f,
                    0x22FFFFFF, 0x00FFFFFF, Shader.TileMode.CLAMP));
                rimPaint.setShader(specularRim(l, t, r, b, 0x88FFFFFF, SidraTheme.withAlpha(accent, 0.32f), 0x4EFFFFFF));
                break;

            case DESTRUCTIVE:
                // Refined smoked-ruby glass for delete / discard actions
                basePaint.setShader(new LinearGradient(l, t, r, b,
                    0x6E8E2332, 0x524A111A, Shader.TileMode.CLAMP));
                hasSheen = true;
                sheenPaint.setShader(new LinearGradient(0, t, 0, t + h * 0.45f,
                    0x1CFFFFFF, 0x00FFFFFF, Shader.TileMode.CLAMP));
                rimPaint.setShader(specularRim(l, t, r, b, 0x70FF9AA8, 0x22FF7A8C, 0x42FF9AA8));
                break;

            case ICON_BADGE:
                // Crisp recessed glass tile behind icons
                basePaint.setShader(new LinearGradient(l, t, r, b,
                    blend(0x3C17424B, accent, 0.12f), blend(0x24091D23, accent, 0.04f), Shader.TileMode.CLAMP));
                rimPaint.setShader(specularRim(l, t, r, b, 0x52FFFFFF, 0x16FFFFFF, 0x2EFFFFFF));
                break;

            case TRACK:
                basePaint.setShader(null);
                basePaint.setColor(0x42041015);
                rimPaint.setShader(specularRim(l, t, r, b, 0x2AFFFFFF, 0x0EFFFFFF, 0x1AFFFFFF));
                break;

            case SURFACE:
            default:
                // Ultra-clean transparent glass card (minimal gray wash, sharp optical corners)
                basePaint.setShader(new LinearGradient(l, t, r, b,
                    selected ? blend(0x5821606B, accent, 0.16f) : blend(0x2E113138, accent, 0.05f),
                    selected ? blend(0x3A0E2F37, accent, 0.07f) : 0x1D06161C,
                    Shader.TileMode.CLAMP));
                if (selected) {
                    hasSheen = true;
                    sheenPaint.setShader(new LinearGradient(0, t, 0, t + h * 0.42f,
                        0x1CFFFFFF, 0x00FFFFFF, Shader.TileMode.CLAMP));
                }
                rimPaint.setShader(specularRim(l, t, r, b,
                    selected ? 0x7AFFFFFF : 0x46FFFFFF,
                    selected ? SidraTheme.withAlpha(accent, 0.30f) : 0x12FFFFFF,
                    selected ? 0x44FFFFFF : 0x24FFFFFF));
                break;
        }
    }

    @Override
    public void draw(Canvas canvas) {
        if (rect.width() <= 0 || rect.height() <= 0) return;
        float r = Math.min(radiusPx, Math.min(rect.width(), rect.height()) * 0.5f);
        int oldAlpha = basePaint.getAlpha();
        if (disabled) {
            basePaint.setAlpha(Math.round(oldAlpha * 0.48f));
            rimPaint.setAlpha(110);
        }
        canvas.drawRoundRect(rect, r, r, basePaint);
        if (hasSheen && !disabled) {
            canvas.drawRoundRect(innerRect, Math.max(0f, r - insetPx), Math.max(0f, r - insetPx), sheenPaint);
        }
        if (pressed && !disabled) {
            canvas.drawRoundRect(rect, r, r, pressPaint);
        }
        canvas.drawRoundRect(rect, r, r, rimPaint);
        if (disabled) {
            basePaint.setAlpha(oldAlpha);
            rimPaint.setAlpha(255);
        }
    }

    @Override public void setAlpha(int alpha) { basePaint.setAlpha(alpha); invalidateSelf(); }
    @Override public void setColorFilter(ColorFilter cf) { basePaint.setColorFilter(cf); }
    @Override public int getOpacity() { return PixelFormat.TRANSLUCENT; }
}
