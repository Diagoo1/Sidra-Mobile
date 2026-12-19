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
 * SIDRA Liquid Glass V5 Material Engine (Optical Depth, Zero Metallic Silver, 60fps Cached Shaders).
 * - Background-aware translucent teal-emerald glass across every tier (SURFACE, ELEVATED, INTERACTIVE, LENS, DOCK, MODAL)
 * - Eliminates metallic silver wash on selected controls (LENS / INTERACTIVE / selected SURFACE)
 * - Single-pass vertical gradient rim stroke (subtle top optical highlight + crisp hairline side + gentle bottom bounce)
 * - Zero allocations and zero canvas save/clip/restore calls inside draw()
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
        this.strokePx = Math.max(1f, SidraTokens.dpf(ctx, 1f));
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
                basePaint.setShader(new LinearGradient(0, t, 0, b,
                    blend(0xB40C252B, accent, 0.05f), 0xD6051419, Shader.TileMode.CLAMP));
                hasSheen = true;
                sheenPaint.setShader(new LinearGradient(0, t, 0, t + h * 0.36f,
                    0x12FFFFFF, 0x00FFFFFF, Shader.TileMode.CLAMP));
                rimPaint.setShader(new LinearGradient(0, t, 0, b,
                    new int[]{0x48FFFFFF, 0x1EFFFFFF, 0x12FFFFFF},
                    new float[]{0f, 0.25f, 1f}, Shader.TileMode.CLAMP));
                break;

            case MODAL:
                basePaint.setShader(new LinearGradient(0, t, 0, b,
                    blend(0xEC0D262C, accent, 0.04f), 0xF606151A, Shader.TileMode.CLAMP));
                rimPaint.setShader(new LinearGradient(0, t, 0, b,
                    new int[]{0x44FFFFFF, 0x1EFFFFFF, 0x0AFFFFFF},
                    new float[]{0f, 0.22f, 1f}, Shader.TileMode.CLAMP));
                break;

            case ELEVATED:
                basePaint.setShader(new LinearGradient(l, t, r, b,
                    blend(0x64143940, accent, 0.06f), blend(0x46081C22, accent, 0.02f), Shader.TileMode.CLAMP));
                hasSheen = true;
                sheenPaint.setShader(new LinearGradient(l, t, l + w * 0.45f, t + h * 0.42f,
                    0x10FFFFFF, 0x00FFFFFF, Shader.TileMode.CLAMP));
                rimPaint.setShader(new LinearGradient(0, t, 0, b,
                    new int[]{0x46FFFFFF, 0x20FFFFFF, 0x14FFFFFF},
                    new float[]{0f, 0.24f, 1f}, Shader.TileMode.CLAMP));
                break;

            case INTERACTIVE:
                // Deep translucent emerald-glass CTA (no metallic silver wash)
                basePaint.setShader(new LinearGradient(0, t, 0, b,
                    blend(0x8E1D535B, accent, 0.14f), blend(0x740F3138, accent, 0.06f), Shader.TileMode.CLAMP));
                hasSheen = true;
                sheenPaint.setShader(new LinearGradient(0, t, 0, t + h * 0.44f,
                    0x18FFFFFF, 0x00FFFFFF, Shader.TileMode.CLAMP));
                rimPaint.setShader(new LinearGradient(0, t, 0, b,
                    new int[]{0x5CFFFFFF, SidraTheme.withAlpha(accent, 0.38f), 0x1EFFFFFF},
                    new float[]{0f, 0.28f, 1f}, Shader.TileMode.CLAMP));
                break;

            case LENS:
                // Luminous translucent jewel-glass pill for active Dock tab & segmented control
                basePaint.setShader(new LinearGradient(0, t, 0, b,
                    blend(0x78215D66, accent, 0.16f), blend(0x4E103239, accent, 0.08f), Shader.TileMode.CLAMP));
                hasSheen = true;
                sheenPaint.setShader(new LinearGradient(0, t, 0, t + h * 0.42f,
                    0x1CFFFFFF, 0x00FFFFFF, Shader.TileMode.CLAMP));
                rimPaint.setShader(new LinearGradient(0, t, 0, b,
                    new int[]{0x64FFFFFF, SidraTheme.withAlpha(accent, 0.44f), 0x20FFFFFF},
                    new float[]{0f, 0.30f, 1f}, Shader.TileMode.CLAMP));
                break;

            case ICON_BADGE:
                basePaint.setShader(new LinearGradient(l, t, r, b,
                    blend(0x5E173E45, accent, 0.10f), blend(0x3C0B2127, accent, 0.03f), Shader.TileMode.CLAMP));
                rimPaint.setShader(new LinearGradient(0, t, 0, b,
                    new int[]{0x40FFFFFF, 0x1DFFFFFF, 0x10FFFFFF},
                    new float[]{0f, 0.28f, 1f}, Shader.TileMode.CLAMP));
                break;

            case TRACK:
                basePaint.setShader(null);
                basePaint.setColor(0x46051318);
                rimPaint.setShader(null);
                rimPaint.setColor(0x1EFFFFFF);
                break;

            case SURFACE:
            default:
                basePaint.setShader(new LinearGradient(l, t, r, b,
                    selected ? blend(0x7C1E555E, accent, 0.15f) : blend(0x4C112F35, accent, 0.04f),
                    selected ? blend(0x560E2C33, accent, 0.06f) : 0x32071A1F,
                    Shader.TileMode.CLAMP));
                if (selected) {
                    hasSheen = true;
                    sheenPaint.setShader(new LinearGradient(0, t, 0, t + h * 0.44f,
                        0x16FFFFFF, 0x00FFFFFF, Shader.TileMode.CLAMP));
                }
                rimPaint.setShader(new LinearGradient(0, t, 0, b,
                    new int[]{selected ? 0x58FFFFFF : 0x34FFFFFF,
                              selected ? SidraTheme.withAlpha(accent, 0.42f) : 0x1AFFFFFF,
                              selected ? 0x1CFFFFFF : 0x10FFFFFF},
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
