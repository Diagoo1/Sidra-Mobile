package com.sidra.mobile.designsystem;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.TextView;
import com.sidra.mobile.designsystem.glass.SidraGlassDrawable;
import com.sidra.mobile.designsystem.motion.SidraMotion;
import com.sidra.mobile.designsystem.theme.SidraTheme;
import com.sidra.mobile.designsystem.tokens.SidraTokens;

public final class SidraToast {
    private final FrameLayout host;
    private final SidraTheme theme;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private TextView view;
    private Runnable hideTask;

    public SidraToast(FrameLayout host, SidraTheme theme) {
        this.host = host;
        this.theme = theme;
    }

    public void show(String msg) {
        if (msg == null || msg.isEmpty()) return;
        Context ctx = host.getContext();
        // a sheet is its own window above this one: only the system toast shows over it
        if (!host.hasWindowFocus()) { android.widget.Toast.makeText(ctx, msg, android.widget.Toast.LENGTH_LONG).show(); return; }
        if (view == null) {
            view = new TextView(ctx);
            view.setTextColor(SidraTokens.INK);
            view.setTextSize(13f);
            view.setTypeface(theme.semibold());
            view.setGravity(Gravity.CENTER);
            int hp = SidraTokens.dp(ctx, 18), vp = SidraTokens.dp(ctx, 10);
            view.setPadding(hp, vp, hp, vp);
            view.setElevation(SidraTokens.dpf(ctx, 16));
            FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT,
                Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL);
            lp.bottomMargin = SidraTokens.dp(ctx, 102);
            host.addView(view, lp);
        }
        view.setBackground(new SidraGlassDrawable(ctx, SidraGlassDrawable.Tier.DOCK, theme.accent(), SidraTokens.R_PILL));
        boolean up = view.getVisibility() == TextView.VISIBLE && view.getAlpha() > 0.9f;
        view.setText(msg);
        view.setVisibility(TextView.VISIBLE);
        view.animate().cancel();
        if (!up) view.setAlpha(0f);
        if (!up) view.setTranslationY(20f);
        view.animate().alpha(1f).translationY(0f).setDuration(180).setInterpolator(SidraMotion.DECEL).start();

        if (hideTask != null) handler.removeCallbacks(hideTask);
        hideTask = () -> view.animate().alpha(0f).translationY(16f).setDuration(180)
            .withEndAction(() -> view.setVisibility(TextView.GONE)).start();
        handler.postDelayed(hideTask, 2300);
    }

    public void clear() {
        handler.removeCallbacksAndMessages(null);
        if (view != null) view.animate().cancel();
    }
}
