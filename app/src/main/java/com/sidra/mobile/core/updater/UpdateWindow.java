package com.sidra.mobile.core.updater;

import android.app.Dialog;
import android.content.Context;
import android.graphics.drawable.ColorDrawable;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import com.sidra.mobile.designsystem.controls.SidraProgressBar;
import com.sidra.mobile.designsystem.glass.SidraGlassDrawable;
import com.sidra.mobile.designsystem.icons.SidraIcons;
import com.sidra.mobile.designsystem.theme.SidraTheme;
import com.sidra.mobile.designsystem.tokens.SidraTokens;

/** One window for the whole update: the bar moves in place from downloading to installing. */
final class UpdateWindow {
    private final Dialog dialog;
    private final SidraProgressBar bar;
    private final SidraTheme theme;

    UpdateWindow(Context ctx, SidraTheme theme) {
        this.theme = theme;
        dialog = new Dialog(ctx);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        dialog.setCancelable(false);

        LinearLayout box = new LinearLayout(ctx);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setGravity(Gravity.CENTER_HORIZONTAL);
        box.setLayoutDirection(theme.isArabic() ? View.LAYOUT_DIRECTION_RTL : View.LAYOUT_DIRECTION_LTR);
        int pad = SidraTokens.dp(ctx, 22);
        box.setPadding(pad, pad, pad, pad);
        box.setBackground(new SidraGlassDrawable(ctx, SidraGlassDrawable.Tier.MODAL, theme.accent(), 28));

        ImageView icon = new ImageView(ctx);
        icon.setImageDrawable(SidraIcons.get(ctx, "cloud_arrow_down", SidraTokens.INK));
        int badge = SidraTokens.dp(ctx, 64), in = SidraTokens.dp(ctx, 16);
        icon.setPadding(in, in, in, in);
        icon.setBackground(new SidraGlassDrawable(ctx, SidraGlassDrawable.Tier.ICON_BADGE, theme.accent(), 20));
        box.addView(icon, new LinearLayout.LayoutParams(badge, badge));

        TextView title = new TextView(ctx);
        title.setText(theme.t("تحديث سِدرة", "Updating Sidra"));
        title.setTextColor(SidraTokens.INK);
        title.setTextSize(18f);
        title.setTypeface(theme.bold());
        title.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        tlp.topMargin = SidraTokens.dp(ctx, 14);
        tlp.bottomMargin = SidraTokens.dp(ctx, 16);
        box.addView(title, tlp);

        bar = new SidraProgressBar(ctx, theme, theme.t("جارٍ التنزيل", "Downloading"), "0%",
            theme.t("اترك التطبيق مفتوحًا حتى يكتمل", "Keep the app open until it finishes"), 0);
        box.addView(bar, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        dialog.setContentView(box);
        Window w = dialog.getWindow();
        if (w != null) {
            w.setBackgroundDrawable(new ColorDrawable(0));
            w.setDimAmount(0.72f);
            w.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        }
        dialog.show();
        if (w != null) w.setLayout(Math.min(ctx.getResources().getDisplayMetrics().widthPixels - SidraTokens.dp(ctx, 40), SidraTokens.dp(ctx, 400)), ViewGroup.LayoutParams.WRAP_CONTENT);
    }

    void downloading(int percent) {
        bar.update(null, percent + "%", theme.t("اترك التطبيق مفتوحًا حتى يكتمل", "Keep the app open until it finishes"), percent);
    }

    /** the system takes over from here; the person can close the window if it never answers */
    void installing() {
        bar.update(theme.t("جارٍ التثبيت", "Installing"), "100%", theme.t("سيُغلق التطبيق ليكتمل التحديث", "The app will close to finish"), 100);
        dialog.setCancelable(true);
    }

    void close() {
        try { dialog.dismiss(); } catch (RuntimeException ignored) { }
    }
}
