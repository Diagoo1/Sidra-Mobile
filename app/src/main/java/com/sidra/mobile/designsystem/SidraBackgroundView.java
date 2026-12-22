package com.sidra.mobile.designsystem;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RadialGradient;
import android.graphics.Shader;
import android.widget.FrameLayout;
import com.sidra.mobile.designsystem.tokens.SidraTokens;

/**
 * Multi-layered deep Sidra ambient backdrop.
 * Precomputes optical depth pools in onSizeChanged() (zero per-frame allocations)
 * so translucent Liquid Glass V9 cards and the floating dock exhibit real optical depth.
 */
public final class SidraBackgroundView extends FrameLayout {
    private final Paint glowTop = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint glowLower = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint glowEdge = new Paint(Paint.ANTI_ALIAS_FLAG);

    public SidraBackgroundView(Context ctx) {
        super(ctx);
        setWillNotDraw(false);
        setBackgroundColor(SidraTokens.BG_BASE);
        setLayerType(LAYER_TYPE_HARDWARE, null);
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        if (w > 0 && h > 0) {
            // Primary Sidra upper canopy glow (#164043)
            glowTop.setShader(new RadialGradient(
                w * 0.52f, h * 0.16f, Math.max(w * 0.85f, h * 0.46f),
                new int[]{0xFF1A4B4E, 0xCC113236, 0x0008191E},
                new float[]{0f, 0.46f, 1f},
                Shader.TileMode.CLAMP
            ));
            // Subtle lower-left emerald refraction pool behind dock & lower cards
            glowLower.setShader(new RadialGradient(
                w * 0.14f, h * 0.84f, Math.max(w * 0.68f, h * 0.36f),
                new int[]{0x7A16474A, 0x300D2A2E, 0x0008191E},
                new float[]{0f, 0.52f, 1f},
                Shader.TileMode.CLAMP
            ));
            // Soft upper-right cool mist accent
            glowEdge.setShader(new RadialGradient(
                w * 0.90f, h * 0.44f, Math.max(w * 0.54f, h * 0.28f),
                new int[]{0x521C555B, 0x1E0F3036, 0x0008191E},
                new float[]{0f, 0.55f, 1f},
                Shader.TileMode.CLAMP
            ));
        }
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        paintGlows(canvas);
    }

    public void paintGlows(Canvas canvas) {
        int w = getWidth(), h = getHeight();
        if (glowTop.getShader() != null) canvas.drawRect(0, 0, w, h, glowTop);
        if (glowLower.getShader() != null) canvas.drawRect(0, 0, w, h, glowLower);
        if (glowEdge.getShader() != null) canvas.drawRect(0, 0, w, h, glowEdge);
    }
}
