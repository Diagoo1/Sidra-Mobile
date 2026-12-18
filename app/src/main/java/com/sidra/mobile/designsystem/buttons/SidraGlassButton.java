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
    public SidraGlassButton(Context ctx, SidraTheme theme, String label, String iconName, boolean primary) {
        super(ctx);
        setOrientation(HORIZONTAL);
        setGravity(Gravity.CENTER);
        setClickable(true);
        setFocusable(true);
        int hPad = SidraTokens.dp(ctx, primary ? 20 : 16);
        setPaddingRelative(hPad, 0, hPad, 0);
        setMinimumHeight(SidraTokens.dp(ctx, SidraTokens.MIN_TOUCH));
        setBackground(new SidraGlassDrawable(
            ctx,
            primary ? SidraGlassDrawable.Tier.INTERACTIVE : SidraGlassDrawable.Tier.SURFACE,
            theme.accent(),
            SidraTokens.R_PILL
        ));

        if (iconName != null && !iconName.isEmpty()) {
            ImageView iv = SidraIcons.view(ctx, iconName, 20, primary ? theme.accent() : SidraTokens.INK);
            LayoutParams ilp = (LayoutParams) iv.getLayoutParams();
            ilp.setMarginEnd(SidraTokens.dp(ctx, 10));
            addView(iv, ilp);
        }

        TextView tv = new TextView(ctx);
        tv.setText(label);
        tv.setTextColor(SidraTokens.INK);
        tv.setTextSize(primary ? 14.5f : 13.5f);
        tv.setTypeface(primary ? theme.bold() : theme.semibold());
        tv.setSingleLine(true);
        addView(tv);

        SidraMotion.attachPressScale(this, theme);
    }
}
