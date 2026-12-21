package com.sidra.mobile.designsystem.glass;

import android.content.Context;
import android.graphics.RenderEffect;
import android.graphics.Shader;
import android.os.Build;
import android.view.View;
import java.lang.ref.WeakReference;

/** Real backdrop blur, Android 12 and up on devices that can afford it; everything else keeps the tinted glass. */
public final class GlassBlur {
    private GlassBlur() {}

    private static WeakReference<View>[] pages;
    private static int modals;

    public static boolean supported(Context c) {
        return Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !SidraGlassDrawable.isLowSpecDevice(c);
    }

    /** what goes soft while a sheet or a dialog is open (the toast is not part of it) */
    @SuppressWarnings("unchecked")
    public static void behindModals(View... views) {
        pages = new WeakReference[views.length];
        for (int i = 0; i < views.length; i++) pages[i] = new WeakReference<>(views[i]);
    }

    /** blurs the pages for as long as this view of a modal is on screen */
    public static void watch(View modal) {
        if (!supported(modal.getContext())) return;
        modal.addOnAttachStateChangeListener(new View.OnAttachStateChangeListener() {
            @Override public void onViewAttachedToWindow(View v) { if (++modals == 1) apply(true); }
            @Override public void onViewDetachedFromWindow(View v) { if (--modals == 0) apply(false); }
        });
    }

    private static void apply(boolean on) {
        if (pages == null || Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return;
        float r = pages.length == 0 || pages[0].get() == null ? 0
            : 14f * pages[0].get().getResources().getDisplayMetrics().density;
        for (WeakReference<View> ref : pages) {
            View v = ref.get();
            if (v != null) v.setRenderEffect(on && r > 0 ? RenderEffect.createBlurEffect(r, r, Shader.TileMode.CLAMP) : null);
        }
    }
}
