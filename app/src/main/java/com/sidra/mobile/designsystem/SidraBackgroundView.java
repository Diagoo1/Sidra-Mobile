package com.sidra.mobile.designsystem;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RadialGradient;
import android.graphics.Shader;
import android.widget.FrameLayout;
import com.sidra.mobile.designsystem.tokens.SidraTokens;

public final class SidraBackgroundView extends FrameLayout {
    private final Paint glowPaint = new Paint(Paint.ANTI_ALIAS_FLAG);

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
            float cx = w * 0.5f;
            float cy = h * 0.22f;
            float radius = Math.max(w * 0.78f, h * 0.44f);
            glowPaint.setShader(new RadialGradient(
                cx, cy, radius,
                new int[]{SidraTokens.BG_GLOW, SidraTokens.BG_GLOW_MID, 0x0008191E},
                new float[]{0f, 0.48f, 1f},
                Shader.TileMode.CLAMP
            ));
        }
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        if (glowPaint.getShader() != null) {
            canvas.drawRect(0, 0, getWidth(), getHeight(), glowPaint);
        }
    }
}
