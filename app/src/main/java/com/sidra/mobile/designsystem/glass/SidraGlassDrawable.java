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
 * Sidra Liquid Glass V9 Optical Material Engine.
 *
 * Designed for genuine iOS-class optical depth without muddy gray fills or heavy borders:
 * - High-clarity translucent crystal interiors letting the Sidra ambient depth breathe through.
 * - Top-lip inner refraction caustic + diagonal dual-corner specular rim highlight.
 * - Distinct optical tiers: DOCK (obsidian floating pill), LENS (crystal active bubble),
 *   ELEVATED (hero glass), SURFACE (clean translucent card), ICON_BADGE (recessed icon crystal),
 *   INTERACTIVE (primary frosted CTA), MODAL (smoked overlay glass).
 * - ZERO allocations inside draw(); all shaders precomputed once in onBoundsChange().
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
    private final Paint innerRimPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint rimPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint pressPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF rect = new RectF();
    private final RectF innerRect = new RectF();
    private boolean hasSheen;
    private boolean hasInnerRim;
    private boolean selected;
    private boolean pressed;
    private boolean disabled;
    private float cachedW = -1f, cachedH = -1f;

    public SidraGlassDrawable(Context ctx, Tier tier, int accent, float radiusDp) {
        this.tier = tier;
        this.accent = accent;
        this.radiusPx = SidraTokens.dpf(ctx, radiusDp);
        // Razor-crisp optical specular rim (0.85dp - 1.05dp)
        float stDp = (tier == Tier.LENS || tier == Tier.DOCK || tier == Tier.MODAL) ? 1.0f : 0.85f;
        this.strokePx = Math.max(1f, SidraTokens.dpf(ctx, stDp));
        this.insetPx = SidraTokens.dpf(ctx, 1.1f);
        rimPaint.setStyle(Paint.Style.STROKE);
        rimPaint.setStrokeWidth(strokePx);
        innerRimPaint.setStyle(Paint.Style.STROKE);
        innerRimPaint.setStrokeWidth(Math.max(1f, SidraTokens.dpf(ctx, 0.7f)));
        pressPaint.setStyle(Paint.Style.FILL);
        pressPaint.setColor(0x1CFFFFFF);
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

    /** Diagonal dual-corner specular rim catching bright refraction at top-left & soft caustic at bottom-right. */
    private static LinearGradient specularRim(float l, float t, float r, float b, int topLeft, int mid, int botRight) {
        return new LinearGradient(l, t, r, b,
            new int[]{topLeft, mid, 0x0AFFFFFF, mid, botRight},
            new float[]{0f, 0.20f, 0.50f, 0.80f, 1f},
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
        hasInnerRim = false;
        sheenPaint.setShader(null);
        innerRimPaint.setShader(null);

        switch (tier) {
            case DOCK:
                // Deep obsidian-teal floating capsule matching iOS Liquid Glass Dock reference
                basePaint.setShader(new LinearGradient(0, t, 0, b,
                    blend(0xB4041015, accent, 0.03f), 0xCE02080C, Shader.TileMode.CLAMP));
                hasSheen = true;
                sheenPaint.setShader(new LinearGradient(0, t, 0, t + h * 0.26f,
                    0x1AFFFFFF, 0x00FFFFFF, Shader.TileMode.CLAMP));
                hasInnerRim = true;
                innerRimPaint.setShader(new LinearGradient(0, t, 0, b,
                    0x2AFFFFFF, 0x08FFFFFF, Shader.TileMode.CLAMP));
                rimPaint.setShader(specularRim(l, t, r, b, 0x72FFFFFF, 0x1EFFFFFF, 0x44FFFFFF));
                break;

            case LENS:
                // Luminous crystal active bubble — pure translucent glass refraction, zero gray mud
                basePaint.setShader(new LinearGradient(0, t, 0, b,
                    blend(0x3AFFFFFF, accent, 0.14f), blend(0x14E4F4F6, accent, 0.08f), Shader.TileMode.CLAMP));
                hasSheen = true;
                sheenPaint.setShader(new LinearGradient(0, t, 0, t + h * 0.42f,
                    0x30FFFFFF, 0x00FFFFFF, Shader.TileMode.CLAMP));
                hasInnerRim = true;
                innerRimPaint.setShader(new LinearGradient(0, t, 0, b,
                    0x44FFFFFF, 0x10FFFFFF, Shader.TileMode.CLAMP));
                rimPaint.setShader(specularRim(l, t, r, b, 0xC8FFFFFF, 0x2CFFFFFF, 0x6CFFFFFF));
                break;

            case MODAL:
                // High-clarity smoked liquid glass for unified dialogs & bottom sheets
                basePaint.setShader(new LinearGradient(l, t, r, b,
                    blend(0xE0091E24, accent, 0.04f), 0xF0030D12, Shader.TileMode.CLAMP));
                hasSheen = true;
                sheenPaint.setShader(new LinearGradient(0, t, 0, t + h * 0.22f,
                    0x1CFFFFFF, 0x00FFFFFF, Shader.TileMode.CLAMP));
                rimPaint.setShader(specularRim(l, t, r, b, 0x78FFFFFF, 0x1EFFFFFF, 0x44FFFFFF));
                break;

            case ELEVATED:
                // Translucent architectural hero crystal card — bright top refraction + clear deep interior
                basePaint.setShader(new LinearGradient(0, t, 0, b,
                    blend(0x28FFFFFF, accent, 0.06f), blend(0x2C06191F, accent, 0.02f), Shader.TileMode.CLAMP));
                hasSheen = true;
                sheenPaint.setShader(new LinearGradient(0, t, 0, t + h * 0.32f,
                    0x1EFFFFFF, 0x00FFFFFF, Shader.TileMode.CLAMP));
                hasInnerRim = true;
                innerRimPaint.setShader(new LinearGradient(0, t, 0, b,
                    0x22FFFFFF, 0x06FFFFFF, Shader.TileMode.CLAMP));
                rimPaint.setShader(specularRim(l, t, r, b, 0x7AFFFFFF, 0x1CFFFFFF, 0x42FFFFFF));
                break;

            case INTERACTIVE:
                // Frosted crystal primary CTA button with luminous top bevel & specular corners
                basePaint.setShader(new LinearGradient(0, t, 0, b,
                    blend(0x4CFFFFFF, accent, 0.16f), blend(0x360C3038, accent, 0.08f), Shader.TileMode.CLAMP));
                hasSheen = true;
                sheenPaint.setShader(new LinearGradient(0, t, 0, t + h * 0.44f,
                    0x2CFFFFFF, 0x00FFFFFF, Shader.TileMode.CLAMP));
                rimPaint.setShader(specularRim(l, t, r, b, 0x9EFFFFFF, SidraTheme.withAlpha(accent, 0.36f), 0x58FFFFFF));
                break;

            case DESTRUCTIVE:
                // Smoked ruby optical glass
                basePaint.setShader(new LinearGradient(l, t, r, b,
                    0x72962234, 0x544A101A, Shader.TileMode.CLAMP));
                hasSheen = true;
                sheenPaint.setShader(new LinearGradient(0, t, 0, t + h * 0.42f,
                    0x20FFFFFF, 0x00FFFFFF, Shader.TileMode.CLAMP));
                rimPaint.setShader(specularRim(l, t, r, b, 0x78FF9AA8, 0x24FF7A8C, 0x48FF9AA8));
                break;

            case ICON_BADGE:
                // Recessed frosted white-mist rounded square badge behind icons (matches reference cards!)
                basePaint.setShader(new LinearGradient(l, t, r, b,
                    blend(0x22FFFFFF, accent, 0.08f), blend(0x0EFFFFFF, accent, 0.03f), Shader.TileMode.CLAMP));
                rimPaint.setShader(specularRim(l, t, r, b, 0x54FFFFFF, 0x18FFFFFF, 0x30FFFFFF));
                break;

            case TRACK:
                basePaint.setShader(null);
                basePaint.setColor(0x46030E13);
                rimPaint.setShader(specularRim(l, t, r, b, 0x2CFFFFFF, 0x0EFFFFFF, 0x1CFFFFFF));
                break;

            case SURFACE:
            default:
                // Ultra-clear translucent glass card — eliminates cloudy gray wash, crisp optical sheen!
                basePaint.setShader(new LinearGradient(0, t, 0, b,
                    selected ? blend(0x3CFFFFFF, accent, 0.16f) : blend(0x1AFFFFFF, accent, 0.04f),
                    selected ? blend(0x280D323A, accent, 0.08f) : 0x24041318,
                    Shader.TileMode.CLAMP));
                hasSheen = true;
                sheenPaint.setShader(new LinearGradient(0, t, 0, t + h * 0.28f,
                    selected ? 0x24FFFFFF : 0x12FFFFFF, 0x00FFFFFF, Shader.TileMode.CLAMP));
                rimPaint.setShader(specularRim(l, t, r, b,
                    selected ? 0x90FFFFFF : 0x62FFFFFF,
                    selected ? SidraTheme.withAlpha(accent, 0.34f) : 0x16FFFFFF,
                    selected ? 0x54FFFFFF : 0x34FFFFFF));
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
            float ir = Math.max(0f, r - insetPx);
            canvas.drawRoundRect(innerRect, ir, ir, sheenPaint);
        }
        if (hasInnerRim && !disabled) {
            float ir = Math.max(0f, r - insetPx);
            canvas.drawRoundRect(innerRect, ir, ir, innerRimPaint);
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
