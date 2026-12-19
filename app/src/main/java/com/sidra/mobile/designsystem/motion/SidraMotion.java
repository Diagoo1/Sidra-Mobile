package com.sidra.mobile.designsystem.motion;

import android.view.MotionEvent;
import android.view.View;
import android.view.animation.DecelerateInterpolator;
import android.view.animation.OvershootInterpolator;
import com.sidra.mobile.designsystem.glass.SidraGlassDrawable;
import com.sidra.mobile.designsystem.theme.SidraTheme;

/**
 * Interruptible, hardware-layered, reduced-motion-aware native view motion helpers.
 * Triggers Liquid Glass optical press illumination automatically on SidraGlassDrawable views.
 */
public final class SidraMotion {
    public static final DecelerateInterpolator DECEL = new DecelerateInterpolator(1.8f);
    public static final OvershootInterpolator SPRING = new OvershootInterpolator(0.90f);

    public static void attachPressScale(View v, SidraTheme theme) {
        v.setOnTouchListener((view, ev) -> {
            int a = ev.getActionMasked();
            SidraGlassDrawable glass = (view.getBackground() instanceof SidraGlassDrawable)
                ? (SidraGlassDrawable) view.getBackground() : null;
            if (a == MotionEvent.ACTION_DOWN) {
                if (glass != null) glass.setPressedState(true);
                view.animate().cancel();
                if (theme.reduceMotion()) {
                    view.setAlpha(0.86f);
                } else {
                    view.animate().scaleX(0.968f).scaleY(0.968f).alpha(0.92f)
                        .setDuration(75).setInterpolator(DECEL).start();
                }
            } else if (a == MotionEvent.ACTION_UP || a == MotionEvent.ACTION_CANCEL) {
                if (glass != null) glass.setPressedState(false);
                view.animate().cancel();
                if (theme.reduceMotion()) {
                    view.setAlpha(1f);
                } else {
                    view.animate().scaleX(1f).scaleY(1f).alpha(1f)
                        .setDuration(130).setInterpolator(DECEL).start();
                }
            }
            return false;
        });
    }

    public static void fadeIn(View v, SidraTheme theme) {
        v.animate().cancel();
        if (theme.reduceMotion()) {
            v.setAlpha(1f);
            v.setTranslationY(0f);
            return;
        }
        v.setAlpha(0.78f);
        v.setTranslationY(4f);
        v.animate().alpha(1f).translationY(0f)
            .setDuration(90).setInterpolator(DECEL).start();
    }

    public static void animateX(View v, float targetX, SidraTheme theme) {
        v.animate().cancel();
        if (theme.reduceMotion()) {
            v.setTranslationX(targetX);
            return;
        }
        android.view.ViewPropertyAnimator anim = v.animate().translationX(targetX)
            .setDuration(200).setInterpolator(SPRING);
        if (v.getLayerType() == View.LAYER_TYPE_NONE) anim.withLayer();
        anim.start();
    }
}
