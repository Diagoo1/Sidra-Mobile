package com.sidra.mobile.designsystem.glass;

import android.app.ActivityManager;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.ColorFilter;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.graphics.RadialGradient;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.drawable.Drawable;
import android.os.Build;
import com.sidra.mobile.designsystem.theme.SidraTheme;
import com.sidra.mobile.designsystem.tokens.SidraTokens;

/**
 * Sidra Liquid Glass V10 — Serene Optical Glass Material Engine.
 *
 * Eliminates heavy silver/plastic vertical gradients in favor of calm, natural crystal translucency:
 * - Quiet translucent glass fills letting the deep Sidra backdrop breathe naturally.
 * - Delicate directional specular rim (bright micro-gleam at top-left curve, whisper-quiet edges).
 * - Subtle localized radial light bloom on primary INTERACTIVE controls (matching approved reference).
 * - Automatic lightweight fallback on low-RAM or older Android devices (skips secondary optical pass).
 * - ZERO allocations inside draw(); all shaders precomputed in onBoundsChange().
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

    private static volatile Boolean lowSpecCached = null;

    private final Tier tier;
    private final int accent;
    private final float radiusPx;
    private final float strokePx;
    private final boolean lowSpec;
    private final Paint basePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint bloomPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint rimPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint pressPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF rect = new RectF();
    private boolean hasBloom;
    private boolean selected;
    private boolean pressed;
    private boolean disabled;
    private float cachedW = -1f, cachedH = -1f;

    public SidraGlassDrawable(Context ctx, Tier tier, int accent, float radiusDp) {
        this.tier = tier;
        this.accent = accent;
        this.radiusPx = SidraTokens.dpf(ctx, radiusDp);
        this.lowSpec = isLowSpecDevice(ctx);
        float stDp = (tier == Tier.INTERACTIVE || tier == Tier.LENS || tier == Tier.MODAL) ? 0.90f : 0.80f;
        this.strokePx = Math.max(1f, SidraTokens.dpf(ctx, stDp));
        rimPaint.setStyle(Paint.Style.STROKE);
        rimPaint.setStrokeWidth(strokePx);
        pressPaint.setStyle(Paint.Style.FILL);
        pressPaint.setColor(0x16FFFFFF);
    }

    private boolean overBlur;

    /** the dock over a real blurred backdrop: thinner tint, so the blur shows */
    public SidraGlassDrawable overBlur() {
        overBlur = true;
        cachedW = -1f;
        rebuildShaders();
        invalidateSelf();
        return this;
    }

    static boolean isLowSpecDevice(Context ctx) {
        Boolean c = lowSpecCached;
        if (c != null) return c;
        boolean low = Build.VERSION.SDK_INT < Build.VERSION_CODES.Q;
        try {
            ActivityManager am = (ActivityManager) ctx.getApplicationContext().getSystemService(Context.ACTIVITY_SERVICE);
            if (am != null && am.isLowRamDevice()) low = true;
        } catch (Throwable ignored) {}
        lowSpecCached = low;
        return low;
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
        rebuildShaders();
    }

    private static int blend(int base, int tint, float ratio) {
        int a = Color.alpha(base);
        int r = Math.round(Color.red(base) * (1f - ratio) + Color.red(tint) * ratio);
        int g = Math.round(Color.green(base) * (1f - ratio) + Color.green(tint) * ratio);
        int bl = Math.round(Color.blue(base) * (1f - ratio) + Color.blue(tint) * ratio);
        return Color.argb(a, r, g, bl);
    }

    /** Delicate diagonal specular rim: bright micro-highlight at top-left, calm transparent edge elsewhere. */
    private static LinearGradient calmRim(float l, float t, float r, float b, int topLeft, int mid, int botRight) {
        return new LinearGradient(l, t, r, b,
            new int[]{topLeft, mid, 0x0AFFFFFF, mid, botRight},
            new float[]{0f, 0.24f, 0.54f, 0.82f, 1f},
            Shader.TileMode.CLAMP);
    }

    private void rebuildShaders() {
        float w = rect.width(), h = rect.height();
        if (w <= 0 || h <= 0) return;
        if (Math.abs(w - cachedW) < 0.5f && Math.abs(h - cachedH) < 0.5f) return;
        cachedW = w;
        cachedH = h;

        float l = rect.left, t = rect.top, r = rect.right, b = rect.bottom;
        hasBloom = false;
        bloomPaint.setShader(null);

        switch (tier) {
            case DOCK:
                // Deep serene obsidian-teal floating capsule
                basePaint.setShader(new LinearGradient(0, t, 0, b,
                    blend(overBlur ? 0x52102A30 : 0xBA0C2A31, accent, 0.02f), overBlur ? 0x7A061318 : 0xD2082027, Shader.TileMode.CLAMP));
                rimPaint.setShader(calmRim(l, t, r, b, 0x52FFFFFF, 0x16FFFFFF, 0x2EFFFFFF));
                break;

            case LENS:
                // Calm translucent crystal pill for active Dock tab & active segment (1-pass diagonal crystal shader -> ultra-fast!)
                basePaint.setShader(new LinearGradient(l, t, r, b,
                    new int[]{blend(0x32FFFFFF, accent, 0.16f), blend(0x1CFFFFFF, accent, 0.10f), blend(0x10183C42, accent, 0.06f)},
                    new float[]{0f, 0.42f, 1f}, Shader.TileMode.CLAMP));
                rimPaint.setShader(calmRim(l, t, r, b, 0x86FFFFFF, 0x22FFFFFF, 0x42FFFFFF));
                break;

            case MODAL:
                // High-clarity smoked optical modal glass
                basePaint.setShader(new LinearGradient(l, t, r, b,
                    blend(0xEC14404A, accent, 0.04f), 0xF60E2C34, Shader.TileMode.CLAMP));
                rimPaint.setShader(calmRim(l, t, r, b, 0x5EFFFFFF, 0x18FFFFFF, 0x34FFFFFF));
                break;

            case ELEVATED:
                // Serene architectural hero glass (no milky white glare bar!)
                basePaint.setShader(new LinearGradient(l, t, r, b,
                    blend(0x24D6FAF6, accent, 0.05f), 0x0ED6FAF6, Shader.TileMode.CLAMP));
                rimPaint.setShader(calmRim(l, t, r, b, 0x7AFFFFFF, 0x26FFFFFF, 0x46FFFFFF));
                break;

            case INTERACTIVE:
                // Primary CTA matching approved V10 visual reference:
                // calm translucent teal crystal + soft localized top-left light bloom
                basePaint.setShader(new LinearGradient(l, t, r, b,
                    blend(0x4A8FE3DC, accent, 0.12f), blend(0x2A6CC7C2, accent, 0.05f), Shader.TileMode.CLAMP));
                if (!lowSpec) {
                    hasBloom = true;
                    bloomPaint.setShader(new RadialGradient(
                        l + w * 0.22f, t + h * 0.30f, Math.max(w * 0.44f, h * 1.15f),
                        blend(0x267AD0CC, accent, 0.18f), 0x001B545D, Shader.TileMode.CLAMP));
                }
                rimPaint.setShader(calmRim(l, t, r, b, 0xB4FFFFFF, SidraTheme.withAlpha(accent, 0.34f), 0x66FFFFFF));
                break;

            case DESTRUCTIVE:
                basePaint.setShader(new LinearGradient(l, t, r, b,
                    0x5C8E2232, 0x44440E17, Shader.TileMode.CLAMP));
                rimPaint.setShader(calmRim(l, t, r, b, 0x6EFF9AA8, 0x22FF7A8C, 0x3CFF9AA8));
                break;

            case ICON_BADGE:
                // Quiet recessed dark-crystal icon tile
                basePaint.setShader(new LinearGradient(l, t, r, b,
                    blend(0x2CFFFFFF, accent, 0.07f), 0x12D6FAF6, Shader.TileMode.CLAMP));
                rimPaint.setShader(calmRim(l, t, r, b, 0x60FFFFFF, 0x22FFFFFF, 0x38FFFFFF));
                break;

            case TRACK:
                basePaint.setShader(null);
                basePaint.setColor(0x46030E13);
                rimPaint.setShader(calmRim(l, t, r, b, 0x22FFFFFF, 0x0CFFFFFF, 0x16FFFFFF));
                break;

            case SURFACE:
            default:
                // Ultra-calm transparent glass card/secondary button (zero heavy silver wash!)
                basePaint.setShader(new LinearGradient(l, t, r, b,
                    selected ? blend(0x3CBFF3EE, accent, 0.14f) : blend(0x22D6FAF6, accent, 0.03f),
                    selected ? blend(0x22BFF3EE, accent, 0.06f) : 0x0CD6FAF6,
                    Shader.TileMode.CLAMP));
                rimPaint.setShader(calmRim(l, t, r, b,
                    selected ? 0xA0FFFFFF : 0x74FFFFFF,
                    selected ? SidraTheme.withAlpha(accent, 0.28f) : 0x24FFFFFF,
                    selected ? 0x5CFFFFFF : 0x44FFFFFF));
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
        if (hasBloom && !disabled) {
            canvas.drawRoundRect(rect, r, r, bloomPaint);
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
