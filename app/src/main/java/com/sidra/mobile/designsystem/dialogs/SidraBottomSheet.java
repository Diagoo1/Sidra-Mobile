package com.sidra.mobile.designsystem.dialogs;

import android.app.Dialog;
import android.content.Context;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import com.sidra.mobile.designsystem.glass.SidraGlassDrawable;
import com.sidra.mobile.designsystem.glass.GlassBlur;
import com.sidra.mobile.designsystem.icons.SidraIcons;
import com.sidra.mobile.designsystem.motion.SidraMotion;
import com.sidra.mobile.designsystem.theme.SidraTheme;
import com.sidra.mobile.designsystem.tokens.SidraTokens;

public final class SidraBottomSheet {
    public static Dialog show(Context ctx, SidraTheme theme, String title, View content) {
        Dialog dlg = new Dialog(ctx);
        dlg.requestWindowFeature(Window.FEATURE_NO_TITLE);

        LinearLayout sheet = new LinearLayout(ctx);
        sheet.setOrientation(LinearLayout.VERTICAL);
        sheet.setLayoutDirection(theme.isArabic() ? View.LAYOUT_DIRECTION_RTL : View.LAYOUT_DIRECTION_LTR);
        int pad = SidraTokens.dp(ctx, 20);
        sheet.setPadding(pad, SidraTokens.dp(ctx, 12), pad, SidraTokens.dp(ctx, 24));
        sheet.setBackground(new SidraGlassDrawable(ctx, SidraGlassDrawable.Tier.MODAL, theme.accent(), 26));

        // Subtle iOS-style top grab pill
        View grab = new View(ctx);
        GradientDrawable gd = new GradientDrawable();
        gd.setColor(0x44FFFFFF);
        gd.setCornerRadius(SidraTokens.dpf(ctx, 3));
        grab.setBackground(gd);
        LinearLayout.LayoutParams glp = new LinearLayout.LayoutParams(SidraTokens.dp(ctx, 38), SidraTokens.dp(ctx, 4));
        glp.gravity = Gravity.CENTER_HORIZONTAL;
        glp.bottomMargin = SidraTokens.dp(ctx, 14);
        sheet.addView(grab, glp);

        LinearLayout head = new LinearLayout(ctx);
        head.setOrientation(LinearLayout.HORIZONTAL);
        head.setGravity(Gravity.CENTER_VERTICAL);
        TextView tvTitle = new TextView(ctx);
        tvTitle.setText(title);
        tvTitle.setTextColor(SidraTokens.INK);
        tvTitle.setTextSize(16.5f);
        tvTitle.setTypeface(theme.bold());
        tvTitle.setTextAlignment(View.TEXT_ALIGNMENT_VIEW_START);
        head.addView(tvTitle, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        int cSize = SidraTokens.dp(ctx, 40);
        FrameLayout closeBtn = new FrameLayout(ctx);
        closeBtn.setClickable(true);
        closeBtn.setContentDescription(theme.t("إغلاق", "Close"));
        closeBtn.setBackground(new SidraGlassDrawable(ctx, SidraGlassDrawable.Tier.SURFACE, theme.accent(), 12));
        ImageView xIv = new ImageView(ctx);
        int xSz = SidraTokens.dp(ctx, 18);
        xIv.setImageDrawable(SidraIcons.get(ctx, "x", SidraTokens.INK));
        closeBtn.addView(xIv, new FrameLayout.LayoutParams(xSz, xSz, Gravity.CENTER));
        closeBtn.setOnClickListener(v -> dlg.dismiss());
        SidraMotion.attachPressScale(closeBtn, theme);
        head.addView(closeBtn, new LinearLayout.LayoutParams(cSize, cSize));

        LinearLayout.LayoutParams hlp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        hlp.bottomMargin = SidraTokens.dp(ctx, 14);
        sheet.addView(head, hlp);

        ScrollView sc = new ScrollView(ctx);
        sc.setVerticalScrollBarEnabled(false);
        sc.addView(content, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        int maxContentH = Math.round(ctx.getResources().getDisplayMetrics().heightPixels * 0.72f);
        LinearLayout.LayoutParams sclp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        sheet.addView(sc, sclp);
        sheet.addOnLayoutChangeListener((v, l, t, r, b, ol, ot, or, ob) -> {
            if (sc.getHeight() > maxContentH) {
                ViewGroup.LayoutParams lp = sc.getLayoutParams();
                if (lp.height != maxContentH) {
                    lp.height = maxContentH;
                    sc.setLayoutParams(lp);
                }
            }
        });
        sheet.setOnApplyWindowInsetsListener((v, insets) -> {
            int nav = insets.getSystemWindowInsetBottom();
            v.setPadding(pad, SidraTokens.dp(ctx, 12), pad, SidraTokens.dp(ctx, 24) + nav);
            return insets;
        });

        GlassBlur.watch(sheet);
        dlg.setContentView(sheet);
        Window w = dlg.getWindow();
        if (w != null) {
            w.setBackgroundDrawable(new ColorDrawable(0x00000000));
            w.setDimAmount(GlassBlur.supported(ctx) ? 0.42f : 0.68f);
            int maxW = Math.min(ctx.getResources().getDisplayMetrics().widthPixels, SidraTokens.dp(ctx, 560));
            w.setLayout(maxW, ViewGroup.LayoutParams.WRAP_CONTENT);
            w.setGravity(Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL);
        }
        if (!theme.reduceMotion()) {
            sheet.setAlpha(0f);
            sheet.setTranslationY(SidraTokens.dpf(ctx, 28));
            sheet.animate().alpha(1f).translationY(0f).withLayer()
                .setDuration(180).setInterpolator(SidraMotion.DECEL).start();
        }
        dlg.show();
        return dlg;
    }
}
