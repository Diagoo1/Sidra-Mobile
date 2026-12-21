package com.sidra.mobile.designsystem.glass;

import android.graphics.Canvas;
import android.graphics.Path;
import android.graphics.RenderEffect;
import android.graphics.RenderNode;
import android.graphics.Shader;
import android.view.View;
import android.view.ViewTreeObserver;
import com.sidra.mobile.designsystem.SidraBackgroundView;
import com.sidra.mobile.designsystem.tokens.SidraTokens;

/** A blurred copy of what lies under one view, redrawn only when the page scrolls or lays out. */
public final class DockBackdrop implements ViewTreeObserver.OnScrollChangedListener,
        ViewTreeObserver.OnGlobalLayoutListener, ViewTreeObserver.OnPreDrawListener {
    private final View over;
    private final SidraBackgroundView ground;
    private final View page;
    private final float radius;
    private final RenderNode node = new RenderNode("dockBackdrop");
    private final Path clip = new Path();
    private boolean dirty = true;

    public DockBackdrop(View over, SidraBackgroundView ground, View page, float radiusDp) {
        this.over = over;
        this.ground = ground;
        this.page = page;
        this.radius = SidraTokens.dpf(over.getContext(), radiusDp);
        float blur = SidraTokens.dpf(over.getContext(), 18);
        node.setRenderEffect(RenderEffect.createBlurEffect(blur, blur, Shader.TileMode.CLAMP));
    }

    public void attach() {
        ViewTreeObserver o = over.getViewTreeObserver();
        o.addOnScrollChangedListener(this);
        o.addOnGlobalLayoutListener(this);
        o.addOnPreDrawListener(this);
        refresh();
    }

    public void detach() {
        ViewTreeObserver o = over.getViewTreeObserver();
        o.removeOnScrollChangedListener(this);
        o.removeOnGlobalLayoutListener(this);
        o.removeOnPreDrawListener(this);
    }

    public void refresh() {
        dirty = true;
        over.invalidate();
    }

    @Override public void onScrollChanged() { refresh(); }
    @Override public void onGlobalLayout() { refresh(); }

    @Override public boolean onPreDraw() {
        int w = over.getWidth(), h = over.getHeight();
        if (!dirty || w == 0 || h == 0) return true;
        dirty = false;
        int[] a = new int[2], g = new int[2], p = new int[2];
        over.getLocationInWindow(a);
        ground.getLocationInWindow(g);
        page.getLocationInWindow(p);
        node.setPosition(0, 0, w, h);
        Canvas c = node.beginRecording(w, h);
        try {
            c.drawColor(SidraTokens.BG_BASE);
            c.save();
            c.translate(g[0] - a[0], g[1] - a[1]);
            ground.paintGlows(c);
            c.restore();
            c.translate(p[0] - a[0], p[1] - a[1]);
            page.draw(c);
        } finally {
            node.endRecording();
        }
        return true;
    }

    /** under the view's own glass */
    public void draw(Canvas canvas) {
        if (!canvas.isHardwareAccelerated() || !node.hasDisplayList()) return;
        clip.rewind();
        clip.addRoundRect(0, 0, over.getWidth(), over.getHeight(), radius, radius, Path.Direction.CW);
        canvas.save();
        canvas.clipPath(clip);
        canvas.drawRenderNode(node);
        canvas.restore();
    }
}
