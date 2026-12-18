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
 * SIDRA Liquid Glass V3 Material Engine (High-Clarity + 60fps Cached Shaders).
 * Eliminates heavy metallic gray gradients and per-frame clipRect saves:
 * 1. Airy translucent teal-tinted glass body (lets ambient SIDRA background glow through)
 * 2. Optional top crystal refraction sheen (for elevated/interactive/lens/dock tiers only)
 * 3. Single-pass vertical gradient rim stroke (top specular highlight + hairline sides + soft bottom bounce)
 * Zero allocations and zero canvas save/clip/restore calls in draw().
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
                    blend(0xBC102D33, accent, 0.07f), 0xDC06171C, Shader.TileMode.CLAMP));
                hasSheen = true;
                sheenPaint.setShader(new LinearGradient(0, t, 0, t + h * 0.42f,
                    0x1AFFFFFF, 0x00FFFFFF, Shader.TileMode.CLAMP));
                rimPaint.setShader(new LinearGradient(0, t, 0, b,
                    new int[]{0x5CFFFFFF, 0x26FFFFFF, 0x16FFFFFF},
                    new float[]{0f, 0.28f, 1f}, Shader.TileMode.CLAMP));
                break;

            case MODAL:
                basePaint.setShader(new LinearGradient(0, t, 0, b,
                    blend(0xEB0F2A30, accent, 0.05f), 0xF507161B, Shader.TileMode.CLAMP));
                rimPaint.setShader(new LinearGradient(0, t, 0, b,
                    new int[]{0x4CFFFFFF, 0x22FFFFFF, 0x0AFFFFFF},
                    new float[]{0f, 0.22f, 1f}, Shader.TileMode.CLAMP));
                break;

            case ELEVATED:
                basePaint.setShader(new LinearGradient(l, t, r, b,
                    blend(0x6E153C42, accent, 0.09f), blend(0x4E091E24, accent, 0.03f), Shader.TileMode.CLAMP));
                hasSheen = true;
                sheenPaint.setShader(new LinearGradient(l, t, l + w * 0.5f, t + h * 0.48f,
                    0x14FFFFFF, 0x00FFFFFF, Shader.TileMode.CLAMP));
                rimPaint.setShader(new LinearGradient(0, t, 0, b,
                    new int[]{0x52FFFFFF, 0x24FFFFFF, 0x16FFFFFF},
                    new float[]{0f, 0.25f, 1f}, Shader.TileMode.CLAMP));
                break;

            case INTERACTIVE:
                basePaint.setShader(new LinearGradient(l, t, r, b,
                    blend(0x8A1E4D54, accent, 0.24f), blend(0x64102D34, accent, 0.12f), Shader.TileMode.CLAMP));
                hasSheen = true;
                sheenPaint.setShader(new LinearGradient(0, t, 0, t + h * 0.52f,
                    0x22FFFFFF, 0x00FFFFFF, Shader.TileMode.CLAMP));
                rimPaint.setShader(new LinearGradient(0, t, 0, b,
                    new int[]{0x70FFFFFF, SidraTheme.withAlpha(accent, 0.44f), 0x22FFFFFF},
                    new float[]{0f, 0.30f, 1f}, Shader.TileMode.CLAMP));
                break;

            case LENS:
                basePaint.setShader(new LinearGradient(0, t, 0, b,
                    blend(0x52FFFFFF, accent, 0.34f), blend(0x1CFFFFFF, accent, 0.14f), Shader.TileMode.CLAMP));
                hasSheen = true;
                sheenPaint.setShader(new LinearGradient(0, t, 0, t + h * 0.45f,
                    0x26FFFFFF, 0x00FFFFFF, Shader.TileMode.CLAMP));
                rimPaint.setShader(new LinearGradient(0, t, 0, b,
                    new int[]{0x7AFFFFFF, SidraTheme.withAlpha(accent, 0.52f), 0x24FFFFFF},
                    new float[]{0f, 0.32f, 1f}, Shader.TileMode.CLAMP));
                break;

            case ICON_BADGE:
                basePaint.setShader(new LinearGradient(l, t, r, b,
                    blend(0x66194249, accent, 0.14f), blend(0x420C242A, accent, 0.04f), Shader.TileMode.CLAMP));
                rimPaint.setShader(new LinearGradient(0, t, 0, b,
                    new int[]{0x48FFFFFF, 0x20FFFFFF, 0x12FFFFFF},
                    new float[]{0f, 0.30f, 1f}, Shader.TileMode.CLAMP));
                break;

            case TRACK:
                basePaint.setShader(null);
                basePaint.setColor(0x46051318);
                rimPaint.setShader(null);
                rimPaint.setColor(0x20FFFFFF);
                break;

            case SURFACE:
            default:
                basePaint.setShader(new LinearGradient(l, t, r, b,
                    selected ? blend(0x7C1C4950, accent, 0.24f) : blend(0x52123238, accent, 0.06f),
                    selected ? blend(0x560F2A30, accent, 0.10f) : 0x36081B20,
                    Shader.TileMode.CLAMP));
                if (selected) {
                    hasSheen = true;
                    sheenPaint.setShader(new LinearGradient(0, t, 0, t + h * 0.48f,
                        0x1CFFFFFF, 0x00FFFFFF, Shader.TileMode.CLAMP));
                }
                rimPaint.setShader(new LinearGradient(0, t, 0, b,
                    new int[]{selected ? 0x66FFFFFF : 0x3CFFFFFF,
                              selected ? SidraTheme.withAlpha(accent, 0.50f) : 0x1DFFFFFF,
                              selected ? 0x20FFFFFF : 0x12FFFFFF},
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
