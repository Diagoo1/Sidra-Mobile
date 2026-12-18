package com.sidra.mobile.designsystem.motion;

import android.animation.ObjectAnimator;
import android.view.MotionEvent;
import android.view.View;
import android.view.animation.DecelerateInterpolator;
import android.view.animation.OvershootInterpolator;
import com.sidra.mobile.designsystem.theme.SidraTheme;

public final class SidraMotion {
    public static final DecelerateInterpolator DECEL = new DecelerateInterpolator(1.8f);
    public static final OvershootInterpolator SPRING = new OvershootInterpolator(1.05f);

    public static void attachPressScale(View v, SidraTheme theme) {
        v.setOnTouchListener((view, ev) -> {
            if (theme.reduceMotion()) return false;
            int a = ev.getActionMasked();
            if (a == MotionEvent.ACTION_DOWN) {
                view.animate().scaleX(0.965f).scaleY(0.965f).setDuration(90).setInterpolator(DECEL).start();
            } else if (a == MotionEvent.ACTION_UP || a == MotionEvent.ACTION_CANCEL) {
                view.animate().scaleX(1f).scaleY(1f).setDuration(150).setInterpolator(DECEL).start();
            }
            return false;
        });
    }

    public static void fadeIn(View v, SidraTheme theme) {
        if (theme.reduceMotion()) {
            v.setAlpha(1f);
            v.setTranslationY(0f);
            return;
        }
        v.setAlpha(0f);
        v.setTranslationY(14f);
        v.animate().alpha(1f).translationY(0f).setDuration(200).setInterpolator(DECEL).start();
    }

    public static void animateX(View v, float targetX, SidraTheme theme) {
        if (theme.reduceMotion()) {
            v.setTranslationX(targetX);
            return;
        }
        ObjectAnimator anim = ObjectAnimator.ofFloat(v, View.TRANSLATION_X, targetX);
        anim.setDuration(280);
        anim.setInterpolator(SPRING);
        anim.start();
    }
}
