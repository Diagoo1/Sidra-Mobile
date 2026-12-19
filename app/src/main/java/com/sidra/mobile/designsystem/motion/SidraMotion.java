package com.sidra.mobile.designsystem.motion;

import android.view.MotionEvent;
import android.view.View;
import android.view.animation.DecelerateInterpolator;
import android.view.animation.OvershootInterpolator;
import com.sidra.mobile.designsystem.theme.SidraTheme;

/**
 * Interruptible, reduced-motion-aware native view motion helpers.
 */
public final class SidraMotion {
    public static final DecelerateInterpolator DECEL = new DecelerateInterpolator(1.8f);
    public static final OvershootInterpolator SPRING = new OvershootInterpolator(0.95f);

    public static void attachPressScale(View v, SidraTheme theme) {
        v.setOnTouchListener((view, ev) -> {
            int a = ev.getActionMasked();
            if (a == MotionEvent.ACTION_DOWN) {
                view.animate().cancel();
                if (theme.reduceMotion()) {
                    view.setAlpha(0.84f);
                } else {
                    view.animate().scaleX(0.968f).scaleY(0.968f).alpha(0.88f)
                        .setDuration(85).setInterpolator(DECEL).start();
                }
            } else if (a == MotionEvent.ACTION_UP || a == MotionEvent.ACTION_CANCEL) {
                view.animate().cancel();
                if (theme.reduceMotion()) {
                    view.setAlpha(1f);
                } else {
                    view.animate().scaleX(1f).scaleY(1f).alpha(1f)
                        .setDuration(140).setInterpolator(DECEL).start();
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
        v.setAlpha(0f);
        v.setTranslationY(10f);
        v.animate().alpha(1f).translationY(0f).setDuration(170).setInterpolator(DECEL).start();
    }

    public static void animateX(View v, float targetX, SidraTheme theme) {
        v.animate().cancel();
        if (theme.reduceMotion()) {
            v.setTranslationX(targetX);
            return;
        }
        v.animate().translationX(targetX).setDuration(240).setInterpolator(SPRING).start();
    }
}
