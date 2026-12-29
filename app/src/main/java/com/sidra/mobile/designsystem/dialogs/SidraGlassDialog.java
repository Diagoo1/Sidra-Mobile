package com.sidra.mobile.designsystem.dialogs;

import android.app.Dialog;
import android.content.Context;
import android.graphics.drawable.ColorDrawable;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import com.sidra.mobile.designsystem.buttons.SidraGlassButton;
import com.sidra.mobile.designsystem.glass.SidraGlassDrawable;
import com.sidra.mobile.designsystem.glass.GlassBlur;
import com.sidra.mobile.designsystem.icons.SidraIcons;
import com.sidra.mobile.designsystem.motion.SidraMotion;
import com.sidra.mobile.designsystem.theme.SidraTheme;
import com.sidra.mobile.designsystem.tokens.SidraTokens;

/**
 * Unified SIDRA Liquid Glass Dialog System.
 * Replaces raw Android AlertDialog for all app-owned confirmations, unsaved-change guards,
 * deletion prompts, error/success alerts, and permission explanations with authentic
 * SIDRA Pro typography, RTL/LTR direction, Liquid Glass V8 MODAL surfaces, and motion.
 */
public final class SidraGlassDialog {

    public static Dialog confirm(
            Context ctx, SidraTheme theme,
            String iconName, String title, String message,
            String primaryLabel, Runnable onPrimary,
            String destructiveLabel, Runnable onDestructive,
            String cancelLabel) {

        Dialog dlg = new Dialog(ctx);
        dlg.requestWindowFeature(Window.FEATURE_NO_TITLE);

        LinearLayout card = new LinearLayout(ctx);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setLayoutDirection(theme.isArabic() ? View.LAYOUT_DIRECTION_RTL : View.LAYOUT_DIRECTION_LTR);
        int pad = SidraTokens.dp(ctx, 20);
        card.setPadding(pad, pad, pad, pad);
        card.setBackground(new SidraGlassDrawable(ctx, SidraGlassDrawable.Tier.MODAL, theme.accent(), 24));

        // Optional Icon Badge + Title Row
        LinearLayout header = new LinearLayout(ctx);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);
        if (iconName != null && !iconName.isEmpty()) {
            FrameLayout badge = new FrameLayout(ctx);
            int bSz = SidraTokens.dp(ctx, 40);
            badge.setBackground(new SidraGlassDrawable(ctx, SidraGlassDrawable.Tier.ICON_BADGE, theme.accent(), 13));
            ImageView iv = SidraIcons.view(ctx, iconName, 20, theme.accent());
            badge.addView(iv, new FrameLayout.LayoutParams(SidraTokens.dp(ctx, 20), SidraTokens.dp(ctx, 20), Gravity.CENTER));
            LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(bSz, bSz);
            blp.setMarginEnd(SidraTokens.dp(ctx, 12));
            header.addView(badge, blp);
        }

        TextView tvTitle = new TextView(ctx);
        tvTitle.setText(title);
        tvTitle.setTextColor(SidraTokens.INK);
        tvTitle.setTextSize(17f);
        tvTitle.setTypeface(theme.bold());
        tvTitle.setTextAlignment(View.TEXT_ALIGNMENT_VIEW_START);
        header.addView(tvTitle, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        LinearLayout.LayoutParams hlp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        hlp.bottomMargin = SidraTokens.dp(ctx, 12);
        card.addView(header, hlp);

        // Scrollable message body (safe at 2.0x Font Scale & 320dp screens!)
        if (message != null && !message.isEmpty()) {
            ScrollView sc = new ScrollView(ctx);
            sc.setVerticalScrollBarEnabled(false);
            // with a keyboard or a remote the scrolling area takes the focus, and the system painted a grey box behind the words
            if (android.os.Build.VERSION.SDK_INT >= 26) sc.setDefaultFocusHighlightEnabled(false);
            TextView tvMsg = new TextView(ctx);
            tvMsg.setText(message);
            tvMsg.setTextColor(SidraTokens.INK_2);
            tvMsg.setTextSize(14f);
            tvMsg.setTypeface(theme.regular());
            tvMsg.setLineSpacing(SidraTokens.dpf(ctx, 3), 1f);
            tvMsg.setTextAlignment(View.TEXT_ALIGNMENT_VIEW_START);
            sc.addView(tvMsg);
            LinearLayout.LayoutParams mlp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            mlp.bottomMargin = SidraTokens.dp(ctx, 18);
            mlp.weight = 1f;   // a long message gives way, so the buttons stay on screen
            card.addView(sc, mlp);
        }

        // Stacked full-width glass action buttons -> zero truncation even at 320dp & 2.0x Font Scale!
        if (primaryLabel != null && !primaryLabel.isEmpty()) {
            SidraGlassButton bPri = new SidraGlassButton(ctx, theme, primaryLabel, "check_bold", true);
            bPri.setOnClickListener(v -> { dlg.dismiss(); if (onPrimary != null) onPrimary.run(); });
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.bottomMargin = SidraTokens.dp(ctx, 8);
            card.addView(bPri, lp);
        }

        if (destructiveLabel != null && !destructiveLabel.isEmpty()) {
            SidraGlassButton bDes = new SidraGlassButton(ctx, theme, destructiveLabel, "x", false);
            bDes.setBackground(new SidraGlassDrawable(ctx, SidraGlassDrawable.Tier.DESTRUCTIVE, theme.accent(), SidraTokens.R_PILL));
            bDes.setOnClickListener(v -> { dlg.dismiss(); if (onDestructive != null) onDestructive.run(); });
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.bottomMargin = SidraTokens.dp(ctx, 8);
            card.addView(bDes, lp);
        }

        if (cancelLabel != null && !cancelLabel.isEmpty()) {
            SidraGlassButton bCan = new SidraGlassButton(ctx, theme, cancelLabel, null, false);
            bCan.setOnClickListener(v -> dlg.dismiss());
            card.addView(bCan, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        }

        FrameLayout wrapper = new FrameLayout(ctx);
        int margin = SidraTokens.dp(ctx, 20);
        wrapper.setPadding(margin, margin, margin, margin);
        int screenW = ctx.getResources().getDisplayMetrics().widthPixels;
        int maxW = Math.min(screenW - margin * 2, SidraTokens.dp(ctx, 400));
        wrapper.addView(card, new FrameLayout.LayoutParams(maxW, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.CENTER));

        GlassBlur.watch(wrapper);
        dlg.setContentView(wrapper);
        Window w = dlg.getWindow();
        if (w != null) {
            w.setBackgroundDrawable(new ColorDrawable(0x00000000));
            w.setDimAmount(GlassBlur.supported(ctx) ? 0.45f : 0.70f);
            w.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            w.setGravity(Gravity.CENTER);
        }
        if (!theme.reduceMotion()) {
            card.setAlpha(0f);
            card.setScaleX(0.94f);
            card.setScaleY(0.94f);
            card.animate().alpha(1f).scaleX(1f).scaleY(1f).withLayer()
                .setDuration(160).setInterpolator(SidraMotion.DECEL).start();
        }
        dlg.show();
        return dlg;
    }

    public static Dialog alert(Context ctx, SidraTheme theme, String iconName, String title, String message, String okLabel, Runnable onOk) {
        return confirm(ctx, theme, iconName, title, message,
            okLabel != null ? okLabel : theme.t("حسنًا", "OK"), onOk, null, null, null);
    }

    public static Dialog showInput(
            Context ctx, SidraTheme theme,
            String title, String hint, String initialValue,
            String confirmLabel, java.util.function.Consumer<String> onConfirm) {
        Dialog dlg = new Dialog(ctx);
        dlg.requestWindowFeature(Window.FEATURE_NO_TITLE);

        LinearLayout card = new LinearLayout(ctx);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setLayoutDirection(theme.isArabic() ? View.LAYOUT_DIRECTION_RTL : View.LAYOUT_DIRECTION_LTR);
        int pad = SidraTokens.dp(ctx, 20);
        card.setPadding(pad, pad, pad, pad);
        card.setBackground(new SidraGlassDrawable(ctx, SidraGlassDrawable.Tier.MODAL, theme.accent(), 24));

        TextView tvTitle = new TextView(ctx);
        tvTitle.setText(title);
        tvTitle.setTextColor(SidraTokens.INK);
        tvTitle.setTextSize(17f);
        tvTitle.setTypeface(theme.bold());
        tvTitle.setTextAlignment(View.TEXT_ALIGNMENT_VIEW_START);
        LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        tlp.bottomMargin = SidraTokens.dp(ctx, 12);
        card.addView(tvTitle, tlp);

        android.widget.EditText et = new android.widget.EditText(ctx);
        et.setHint(hint);
        et.setText(initialValue == null ? "" : initialValue);
        et.setTextColor(SidraTokens.INK);
        et.setHintTextColor(SidraTokens.INK_2);
        et.setTextSize(15f);
        et.setTypeface(theme.semibold());
        et.setSingleLine(true);
        int hp = SidraTokens.dp(ctx, 14), vp = SidraTokens.dp(ctx, 12);
        et.setPadding(hp, vp, hp, vp);
        et.setBackground(new SidraGlassDrawable(ctx, SidraGlassDrawable.Tier.SURFACE, theme.accent(), 14));
        LinearLayout.LayoutParams elp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        elp.bottomMargin = SidraTokens.dp(ctx, 14);
        card.addView(et, elp);

        SidraGlassButton bOk = new SidraGlassButton(ctx, theme, confirmLabel, "check_bold", true);
        bOk.setOnClickListener(v -> {
            dlg.dismiss();
            if (onConfirm != null) onConfirm.accept(et.getText().toString().trim());
        });
        LinearLayout.LayoutParams okLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        okLp.bottomMargin = SidraTokens.dp(ctx, 8);
        card.addView(bOk, okLp);

        SidraGlassButton bCan = new SidraGlassButton(ctx, theme, theme.t("إلغاء", "Cancel"), null, false);
        bCan.setOnClickListener(v -> dlg.dismiss());
        card.addView(bCan, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        FrameLayout wrapper = new FrameLayout(ctx);
        int margin = SidraTokens.dp(ctx, 20);
        wrapper.setPadding(margin, margin, margin, margin);
        int screenW = ctx.getResources().getDisplayMetrics().widthPixels;
        int maxW = Math.min(screenW - margin * 2, SidraTokens.dp(ctx, 400));
        wrapper.addView(card, new FrameLayout.LayoutParams(maxW, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.CENTER));

        GlassBlur.watch(wrapper);
        dlg.setContentView(wrapper);
        Window w = dlg.getWindow();
        if (w != null) {
            w.setBackgroundDrawable(new ColorDrawable(0x00000000));
            w.setDimAmount(GlassBlur.supported(ctx) ? 0.45f : 0.70f);
            w.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            w.setGravity(Gravity.CENTER);
        }
        dlg.show();
        return dlg;
    }
}
