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
import com.sidra.mobile.designsystem.glass.SidraGlassDrawable;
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
        sheet.setPadding(pad, pad, pad, SidraTokens.dp(ctx, 26));
        sheet.setBackground(new SidraGlassDrawable(ctx, SidraGlassDrawable.Tier.MODAL, theme.accent(), 26));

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
        closeBtn.setBackground(new SidraGlassDrawable(ctx, SidraGlassDrawable.Tier.SURFACE, theme.accent(), 12));
        ImageView xIv = new ImageView(ctx);
        int xSz = SidraTokens.dp(ctx, 18);
        xIv.setImageDrawable(SidraIcons.get(ctx, "x", SidraTokens.INK));
        closeBtn.addView(xIv, new FrameLayout.LayoutParams(xSz, xSz, Gravity.CENTER));
        closeBtn.setOnClickListener(v -> dlg.dismiss());
        SidraMotion.attachPressScale(closeBtn, theme);
        head.addView(closeBtn, new LinearLayout.LayoutParams(cSize, cSize));

        LinearLayout.LayoutParams hlp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        hlp.bottomMargin = SidraTokens.dp(ctx, 16);
        sheet.addView(head, hlp);

        ScrollView sc = new ScrollView(ctx);
        sc.setVerticalScrollBarEnabled(false);
        sc.addView(content, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        sheet.addView(sc, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        dlg.setContentView(sheet);
        Window w = dlg.getWindow();
        if (w != null) {
            w.setBackgroundDrawable(new ColorDrawable(0x00000000));
            w.setDimAmount(0.68f);
            w.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            w.setGravity(Gravity.BOTTOM);
        }
        dlg.show();
        return dlg;
    }
}
