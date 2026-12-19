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
 * SIDRA Liquid Glass V6 Material Engine.
 * - Distinct optical refraction geometry, translucency depth, and edge luminance per tier
 *   (SURFACE != ELEVATED != INTERACTIVE != LENS != DOCK != MODAL != ICON_BADGE)
 * - Zero metallic silver wash on selected controls; deep emerald-teal optical glass
 * - Single-pass vertical gradient rim stroke (zero save/clipRect calls, zero onDraw allocations)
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
    private final Paint rimPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF rect = new RectF();
    private boolean hasSheen;
    private boolean selected;
    private float cachedW = -1f, cachedH = -1f;

    public SidraGlassDrawable(Context ctx, Tier tier, int accent, float radiusDp) {
        this.tier = tier;
        this.accent = accent;
        this.radiusPx = SidraTokens.dpf(ctx, radiusDp);
        this.strokePx = Math.max(1f, SidraTokens.dpf(ctx, tier == Tier.LENS || tier == Tier.INTERACTIVE ? 1.15f : 0.95f));
        rimPaint.setStyle(Paint.Style.STROKE);
        rimPaint.setStrokeWidth(strokePx);
    }

    public SidraGlassDrawable selected(boolean s) {
        if (this.selected == s) return this;
        this.selected = s;
        cachedW = -1f;
        rebuildShaders();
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

    private static int blend(int base, int tint, float ratio) {
        int a = Color.alpha(base);
        int r = Math.round(Color.red(base) * (1f - ratio) + Color.red(tint) * ratio);
        int g = Math.round(Color.green(base) * (1f - ratio) + Color.green(tint) * ratio);
        int bl = Math.round(Color.blue(base) * (1f - ratio) + Color.blue(tint) * ratio);
        return Color.argb(a, r, g, bl);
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
                // Deep obsidian-emerald floating capsule so the active LENS stands out unmistakably
                basePaint.setShader(new LinearGradient(0, t, 0, b,
                    blend(0xC20A2127, accent, 0.04f), 0xE0041216, Shader.TileMode.CLAMP));
                hasSheen = true;
                sheenPaint.setShader(new LinearGradient(0, t, 0, t + h * 0.30f,
                    0x10FFFFFF, 0x00FFFFFF, Shader.TileMode.CLAMP));
                rimPaint.setShader(new LinearGradient(0, t, 0, b,
                    new int[]{0x42FFFFFF, 0x19FFFFFF, 0x10FFFFFF},
                    new float[]{0f, 0.24f, 1f}, Shader.TileMode.CLAMP));
                break;

            case MODAL:
                // Rich frosted modal sheet with crisp top lip
                basePaint.setShader(new LinearGradient(0, t, 0, b,
                    blend(0xF00D272E, accent, 0.04f), 0xFA051318, Shader.TileMode.CLAMP));
                rimPaint.setShader(new LinearGradient(0, t, 0, b,
                    new int[]{0x48FFFFFF, 0x1AFFFFFF, 0x08FFFFFF},
                    new float[]{0f, 0.18f, 1f}, Shader.TileMode.CLAMP));
                break;

            case ELEVATED:
                // Hero architectural card: diagonal 135 deg refraction + soft corner glow
                basePaint.setShader(new LinearGradient(l, t, r, b,
                    blend(0x6A164048, accent, 0.07f), blend(0x4A081D23, accent, 0.02f), Shader.TileMode.CLAMP));
                hasSheen = true;
                sheenPaint.setShader(new LinearGradient(l, t, l + w * 0.52f, t + h * 0.46f,
                    0x14FFFFFF, 0x00FFFFFF, Shader.TileMode.CLAMP));
                rimPaint.setShader(new LinearGradient(0, t, 0, b,
                    new int[]{0x4CFFFFFF, 0x20FFFFFF, 0x14FFFFFF},
                    new float[]{0f, 0.24f, 1f}, Shader.TileMode.CLAMP));
                break;

            case INTERACTIVE:
                // Primary tactile emerald-glass CTA (vertical crown highlight, zero silver wash)
                basePaint.setShader(new LinearGradient(0, t, 0, b,
                    blend(0x961F5B64, accent, 0.14f), blend(0x7A0E3138, accent, 0.06f), Shader.TileMode.CLAMP));
                hasSheen = true;
                sheenPaint.setShader(new LinearGradient(0, t, 0, t + h * 0.46f,
                    0x1DFFFFFF, 0x00FFFFFF, Shader.TileMode.CLAMP));
                rimPaint.setShader(new LinearGradient(0, t, 0, b,
                    new int[]{0x66FFFFFF, SidraTheme.withAlpha(accent, 0.44f), 0x20FFFFFF},
                    new float[]{0f, 0.28f, 1f}, Shader.TileMode.CLAMP));
                break;

            case LENS:
                // Luminous optical floating pill for active Dock tab & active segment
                basePaint.setShader(new LinearGradient(0, t, 0, b,
                    blend(0x88246771, accent, 0.16f), blend(0x58113740, accent, 0.08f), Shader.TileMode.CLAMP));
                hasSheen = true;
                sheenPaint.setShader(new LinearGradient(0, t, 0, t + h * 0.44f,
                    0x20FFFFFF, 0x00FFFFFF, Shader.TileMode.CLAMP));
                rimPaint.setShader(new LinearGradient(0, t, 0, b,
                    new int[]{0x72FFFFFF, SidraTheme.withAlpha(accent, 0.50f), 0x24FFFFFF},
                    new float[]{0f, 0.30f, 1f}, Shader.TileMode.CLAMP));
                break;

            case ICON_BADGE:
                // Subtle inset frosted icon tile
                basePaint.setShader(new LinearGradient(l, t, r, b,
                    blend(0x58163C44, accent, 0.10f), blend(0x380A1F25, accent, 0.03f), Shader.TileMode.CLAMP));
                rimPaint.setShader(new LinearGradient(0, t, 0, b,
                    new int[]{0x3CFFFFFF, 0x1AFFFFFF, 0x0EFFFFFF},
                    new float[]{0f, 0.28f, 1f}, Shader.TileMode.CLAMP));
                break;

            case TRACK:
                basePaint.setShader(null);
                basePaint.setColor(0x4C041116);
                rimPaint.setShader(null);
                rimPaint.setColor(0x1CFFFFFF);
                break;

            case SURFACE:
            default:
                // Quiet recessed content card (lighter rim than ELEVATED/INTERACTIVE)
                basePaint.setShader(new LinearGradient(l, t, r, b,
                    selected ? blend(0x80205A64, accent, 0.14f) : blend(0x46102C32, accent, 0.04f),
                    selected ? blend(0x5A0F3038, accent, 0.06f) : 0x2C06171C,
                    Shader.TileMode.CLAMP));
                if (selected) {
                    hasSheen = true;
                    sheenPaint.setShader(new LinearGradient(0, t, 0, t + h * 0.42f,
                        0x18FFFFFF, 0x00FFFFFF, Shader.TileMode.CLAMP));
                }
                rimPaint.setShader(new LinearGradient(0, t, 0, b,
                    new int[]{selected ? 0x5EFFFFFF : 0x2EFFFFFF,
                              selected ? SidraTheme.withAlpha(accent, 0.44f) : 0x16FFFFFF,
                              selected ? 0x1CFFFFFF : 0x0EFFFFFF},
                    new float[]{0f, 0.28f, 1f}, Shader.TileMode.CLAMP));
                break;
        }
    }

    @Override
    public void draw(Canvas canvas) {
        if (rect.width() <= 0 || rect.height() <= 0) return;
        float r = Math.min(radiusPx, Math.min(rect.width(), rect.height()) * 0.5f);
        canvas.drawRoundRect(rect, r, r, basePaint);
        if (hasSheen) canvas.drawRoundRect(rect, r, r, sheenPaint);
        canvas.drawRoundRect(rect, r, r, rimPaint);
    }

    @Override public void setAlpha(int alpha) { basePaint.setAlpha(alpha); invalidateSelf(); }
    @Override public void setColorFilter(ColorFilter cf) { basePaint.setColorFilter(cf); }
    @Override public int getOpacity() { return PixelFormat.TRANSLUCENT; }
}
