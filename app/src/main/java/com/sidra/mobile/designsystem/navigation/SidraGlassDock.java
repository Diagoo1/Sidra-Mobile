package com.sidra.mobile.designsystem.navigation;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.os.Build;
import android.view.HapticFeedbackConstants;
import android.view.MotionEvent;
import android.view.ViewConfiguration;
import android.view.animation.OvershootInterpolator;
import com.sidra.mobile.designsystem.SidraBackgroundView;
import com.sidra.mobile.designsystem.glass.DockBackdrop;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import com.sidra.mobile.designsystem.glass.SidraGlassDrawable;
import com.sidra.mobile.designsystem.icons.SidraIcons;
import com.sidra.mobile.designsystem.motion.SidraMotion;
import com.sidra.mobile.designsystem.theme.SidraTheme;
import com.sidra.mobile.designsystem.tokens.SidraTokens;

/**
 * Floating Liquid Glass Bottom Dock V2.
 * Deterministic onLayout lens sizing & positioning fixes initial Home tab lens visibility in RTL/LTR.
 */
public final class SidraGlassDock extends FrameLayout {
    public interface OnTabSelected { void onSelect(int index); }

    private static final String[] REG_ICONS = {"house", "remote", "book_open_text", "gear_six"};
    private static final String[] DUO_ICONS = {"house_duotone", "remote_duotone", "book_open_text_duotone", "gear_six_duotone"};

    private final SidraTheme theme;
    private final View lens;
    private final LinearLayout row;
    private final ImageView[] icons = new ImageView[4];
    private final TextView[] labels = new TextView[4];
    private int activeIdx = -1;
    private DockBackdrop backdrop;
    private ValueAnimator slide;
    private boolean dragging;
    private float downX;
    private int hover = -1;
    private final OnTabSelected listener;

    public SidraGlassDock(Context ctx, SidraTheme theme, OnTabSelected listener) {
        super(ctx);
        this.theme = theme;
        this.listener = listener;
        float dens = ctx.getResources().getDisplayMetrics().density;
        int wDp = Math.round(ctx.getResources().getDisplayMetrics().widthPixels / dens);
        int hDp = Math.round(ctx.getResources().getDisplayMetrics().heightPixels / dens);
        boolean compactDock = wDp < 350 || hDp < 480;
        int pad = SidraTokens.dp(ctx, compactDock ? 4 : 6);
        setPadding(pad, pad, pad, pad);
        setBackground(new SidraGlassDrawable(ctx, SidraGlassDrawable.Tier.DOCK, theme.accent(), SidraTokens.R_DOCK));
        setElevation(SidraTokens.dpf(ctx, 14));

        lens = new View(ctx);
        lens.setBackground(new SidraGlassDrawable(ctx, SidraGlassDrawable.Tier.LENS, theme.accent(), compactDock ? 20 : 24));
        lens.setLayerType(LAYER_TYPE_HARDWARE, null);
        addView(lens, new LayoutParams(SidraTokens.dp(ctx, 80), SidraTokens.dp(ctx, compactDock ? 48 : 54), Gravity.LEFT | Gravity.CENTER_VERTICAL));

        row = new LinearLayout(ctx);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        String[] arNames = {"الرئيسية", "الريموت", "المكتبة", "الإعدادات"};
        String[] enNames = {"Home", "Remote", "Library", "Settings"};

        // Compute dynamic tab height from actual FontMetrics so 1.0x..2.0x Font Scale never clips or overlaps!
        android.graphics.Paint probePaint = new android.graphics.Paint();
        probePaint.setTypeface(theme.bold());
        probePaint.setTextSize(android.util.TypedValue.applyDimension(
            android.util.TypedValue.COMPLEX_UNIT_SP, 12f, ctx.getResources().getDisplayMetrics()));
        android.graphics.Paint.FontMetrics fm = probePaint.getFontMetrics();
        int measuredLineH = (int) Math.ceil(fm.descent - fm.ascent);
        int minTabH = SidraTokens.dp(ctx, compactDock ? 46 : 52);
        int tabH = Math.max(minTabH, SidraTokens.dp(ctx, (compactDock ? 18 : 21) + 4 + (compactDock ? 12 : 14)) + Math.min(measuredLineH, SidraTokens.dp(ctx, 24)));

        for (int i = 0; i < 4; i++) {
            final int idx = i;
            LinearLayout tab = new LinearLayout(ctx);
            tab.setOrientation(LinearLayout.VERTICAL);
            tab.setGravity(Gravity.CENTER);
            tab.setMinimumHeight(tabH);
            int hPad = SidraTokens.dp(ctx, 4);
            int vPad = SidraTokens.dp(ctx, 6);
            tab.setPadding(hPad, vPad, hPad, vPad);
            tab.setClickable(true);
            tab.setFocusable(true);
            tab.setContentDescription(theme.t(arNames[i], enNames[i]));

            ImageView iv = SidraIcons.view(ctx, REG_ICONS[i], 22, SidraTokens.INK_2);
            LinearLayout.LayoutParams ilp = (LinearLayout.LayoutParams) iv.getLayoutParams();
            ilp.bottomMargin = SidraTokens.dp(ctx, 3);
            tab.addView(iv, ilp);
            icons[i] = iv;

            TextView tv = new TextView(ctx);
            tv.setText(theme.t(arNames[i], enNames[i]));
            tv.setTextSize(11.5f);
            tv.setTypeface(theme.semibold());
            tv.setTextColor(SidraTokens.INK_2);
            tv.setGravity(Gravity.CENTER);
            tv.setMaxLines(1);
            tv.setEllipsize(android.text.TextUtils.TruncateAt.END);
            // Auto-fit text width smoothly inside each 1/4 dock column so labels NEVER collide even at 2.0x Font Scale
            tv.setAutoSizeTextTypeUniformWithConfiguration(
                9, 13, 1, android.util.TypedValue.COMPLEX_UNIT_SP);
            tab.addView(tv, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, Math.max(SidraTokens.dp(ctx, 18), Math.min(measuredLineH + 4, SidraTokens.dp(ctx, 24)))));
            labels[i] = tv;

            tab.setOnClickListener(v -> {
                tick(v);
                setActive(idx, true);
                if (listener != null) listener.onSelect(idx);
            });
            SidraMotion.attachPressScale(tab, theme);
            row.addView(tab, new LinearLayout.LayoutParams(0, tabH, 1f));
        }
        addView(row, new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT));
        setActive(0, false);
    }

    @Override
    protected void onLayout(boolean changed, int left, int top, int right, int bottom) {
        super.onLayout(changed, left, top, right, bottom);
        int innerW = (right - left) - getPaddingLeft() - getPaddingRight();
        int innerH = (bottom - top) - getPaddingTop() - getPaddingBottom();
        if (innerW > 0 && innerH > 0) {
            int slotW = innerW / 4;
            int pl = getPaddingLeft();
            int pt = getPaddingTop();
            lens.layout(pl, pt, pl + slotW, pt + innerH);
            if (!dragging && (slide == null || !slide.isRunning())) positionLensForWidth(innerW, false);
        }
    }

    public void setActive(int idx, boolean animate) {
        int next = Math.max(0, Math.min(3, idx));
        int prev = this.activeIdx;
        if (next == prev) return;
        this.activeIdx = next;
        for (int i = 0; i < 4; i++) {
            if (prev >= 0 && i != prev && i != next) continue;
            paint(i, i == activeIdx);
        }
        positionLens(animate);
    }

    private void paint(int i, boolean on) {
        icons[i].setImageDrawable(SidraIcons.get(getContext(), on ? DUO_ICONS[i] : REG_ICONS[i], on ? 0xFFFFFFFF : SidraTokens.INK_2));
        labels[i].setTextColor(on ? 0xFFFFFFFF : SidraTokens.INK_2);
        labels[i].setTypeface(on ? theme.bold() : theme.semibold());
    }

    private void tick(View v) {
        if (theme.haptics()) v.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK);
    }

    /** blurs what scrolls under the dock; call once, on a device that supports it */
    public void blurOver(SidraBackgroundView ground, View page) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return;
        backdrop = new DockBackdrop(this, ground, page, SidraTokens.R_DOCK);
        ((SidraGlassDrawable) getBackground()).overBlur();
        if (isAttachedToWindow()) backdrop.attach();
    }

    public void refreshBlur() {
        if (backdrop != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) backdrop.refresh();
    }

    @Override protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        if (backdrop != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) backdrop.attach();
    }

    @Override protected void onDetachedFromWindow() {
        if (backdrop != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) backdrop.detach();
        super.onDetachedFromWindow();
    }

    @Override public void draw(Canvas canvas) {
        if (backdrop != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) backdrop.draw(canvas);
        super.draw(canvas);
    }

    @Override public boolean onInterceptTouchEvent(MotionEvent e) {
        if (e.getActionMasked() == MotionEvent.ACTION_DOWN) {
            downX = e.getX();
            dragging = false;
        } else if (e.getActionMasked() == MotionEvent.ACTION_MOVE
                && Math.abs(e.getX() - downX) > ViewConfiguration.get(getContext()).getScaledTouchSlop()) {
            dragging = true;
            hover = activeIdx;
            if (slide != null) slide.cancel();
            getParent().requestDisallowInterceptTouchEvent(true);
        }
        return dragging;
    }

    @Override public boolean onTouchEvent(MotionEvent e) {
        float slot = (getWidth() - getPaddingLeft() - getPaddingRight()) / 4f;
        if (!dragging || slot <= 0) return super.onTouchEvent(e);
        int a = e.getActionMasked();
        float x = Math.max(0, Math.min(3 * slot, e.getX() - getPaddingLeft() - slot / 2));
        if (a == MotionEvent.ACTION_MOVE) {
            place(x, slot, theme.reduceMotion() ? 1f : 1.14f);
            int at = tabAt(Math.round(x / slot));
            if (at != hover) {
                paint(hover, false);
                paint(at, true);
                hover = at;
                tick(this);
            }
        } else if (a == MotionEvent.ACTION_UP || a == MotionEvent.ACTION_CANCEL) {
            dragging = false;
            int to = a == MotionEvent.ACTION_UP ? hover : activeIdx;
            paint(hover, false);
            paint(to, true);
            boolean changed = to != activeIdx;
            activeIdx = to;
            positionLens(true);
            if (changed && listener != null) listener.onSelect(to);
        }
        return true;
    }

    /**
     * Puts the lens at x, stretched sideways, without ever crossing the dock's ends:
     * at an end the outer edge stays put and the stretch or bounce is taken up inwards.
     */
    private void place(float x, float slot, float scale) {
        float half = slot * scale / 2f, centre = x + slot / 2f;
        float left = Math.max(0f, centre - half), right = Math.min(4f * slot, centre + half);
        lens.setTranslationX((left + right) / 2f - slot / 2f);
        lens.setScaleX((right - left) / slot);
    }

    /** the tab shown in a slot, counted from the left */
    private int tabAt(int slot) { return theme.isArabic() ? 3 - slot : slot; }

    private void positionLens(boolean animate) {
        positionLensForWidth(getWidth() - getPaddingLeft() - getPaddingRight(), animate);
    }

    private void positionLensForWidth(int innerW, boolean animate) {
        if (innerW <= 0) return;
        float slotW = innerW / 4f;
        boolean rtl = theme.isArabic();
        float targetX = rtl ? ((3 - activeIdx) * slotW) : (activeIdx * slotW);
        if (slide != null) slide.cancel();
        if (!animate || theme.reduceMotion()) {
            lens.setTranslationX(targetX);
            return;
        }
        // the lens stretches while it travels and settles with a small bounce
        final float from = lens.getTranslationX();
        final float stretch = 0.28f * Math.min(1f, Math.abs(targetX - from) / (2 * slotW));
        final OvershootInterpolator spring = new OvershootInterpolator(1.1f);
        slide = ValueAnimator.ofFloat(0f, 1f).setDuration(320);
        slide.setInterpolator(null);
        slide.addUpdateListener(an -> {
            float f = (float) an.getAnimatedValue();
            float bulge = (float) Math.sin(Math.PI * f) * stretch;
            place(from + (targetX - from) * spring.getInterpolation(f), slotW, 1f + bulge);
            lens.setScaleY(1f - bulge * 0.35f);
        });
        slide.addListener(new AnimatorListenerAdapter() {
            @Override public void onAnimationCancel(Animator an) { lens.setScaleX(1f); lens.setScaleY(1f); }
            @Override public void onAnimationEnd(Animator an) { lens.setScaleY(1f); }
        });
        slide.start();
    }
}
