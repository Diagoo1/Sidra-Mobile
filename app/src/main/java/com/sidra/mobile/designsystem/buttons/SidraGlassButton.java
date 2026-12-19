package com.sidra.mobile.designsystem.buttons;

import android.content.Context;
import android.view.Gravity;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import com.sidra.mobile.designsystem.glass.SidraGlassDrawable;
import com.sidra.mobile.designsystem.icons.SidraIcons;
import com.sidra.mobile.designsystem.motion.SidraMotion;
import com.sidra.mobile.designsystem.theme.SidraTheme;
import com.sidra.mobile.designsystem.tokens.SidraTokens;

public final class SidraGlassButton extends LinearLayout {
    private final TextView labelTv;

    public SidraGlassButton(Context ctx, SidraTheme theme, String label, String iconName, boolean primary) {
        super(ctx);
        setOrientation(HORIZONTAL);
        setGravity(Gravity.CENTER);
        setClickable(true);
        setFocusable(true);
        float fontScale = ctx.getResources().getConfiguration().fontScale;
        int hPad = SidraTokens.dp(ctx, fontScale >= 1.5f ? 12 : (primary ? 16 : 13));
        int vPad = SidraTokens.dp(ctx, fontScale >= 1.5f ? 10 : 8);
        setPaddingRelative(hPad, vPad, hPad, vPad);
        setMinimumHeight(SidraTokens.dp(ctx, SidraTokens.MIN_TOUCH));
        setBackground(new SidraGlassDrawable(
            ctx,
            primary ? SidraGlassDrawable.Tier.INTERACTIVE : SidraGlassDrawable.Tier.SURFACE,
            theme.accent(),
            SidraTokens.R_PILL
        ));

        if (iconName != null && !iconName.isEmpty()) {
            ImageView iv = SidraIcons.view(ctx, iconName, 19, primary ? theme.accent() : SidraTokens.INK);
            LayoutParams ilp = (LayoutParams) iv.getLayoutParams();
            ilp.setMarginEnd(SidraTokens.dp(ctx, 8));
            addView(iv, ilp);
        }

        labelTv = new TextView(ctx);
        labelTv.setText(label);
        labelTv.setTextColor(SidraTokens.INK);
        labelTv.setTextSize(primary ? 14.5f : 13.5f);
        labelTv.setTypeface(primary ? theme.bold() : theme.semibold());
        labelTv.setGravity(Gravity.CENTER);
        // Never truncate critical labels at 320dp or 1.5x-2.0x Font Scale: allow graceful 2-line wrap!
        labelTv.setMaxLines(fontScale >= 1.35f ? 2 : 1);
        labelTv.setEllipsize(android.text.TextUtils.TruncateAt.END);
        addView(labelTv, new LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT));

        SidraMotion.attachPressScale(this, theme);
    }

    public void setLabel(String text) {
        labelTv.setText(text);
    }

    @Override
    public void setEnabled(boolean enabled) {
        super.setEnabled(enabled);
        if (getBackground() instanceof SidraGlassDrawable) {
            ((SidraGlassDrawable) getBackground()).setDisabledState(!enabled);
        }
        labelTv.setAlpha(enabled ? 1f : 0.48f);
    }

    public void setLoading(boolean loading, String loadingText) {
        setEnabled(!loading);
        if (loading && loadingText != null) labelTv.setText(loadingText);
    }
}
