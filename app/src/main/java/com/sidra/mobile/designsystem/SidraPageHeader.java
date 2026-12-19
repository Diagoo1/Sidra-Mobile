package com.sidra.mobile.designsystem;

import android.content.Context;
import android.view.Gravity;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import com.sidra.mobile.designsystem.glass.SidraGlassDrawable;
import com.sidra.mobile.designsystem.icons.SidraIcons;
import com.sidra.mobile.designsystem.motion.SidraMotion;
import com.sidra.mobile.designsystem.theme.SidraTheme;
import com.sidra.mobile.designsystem.tokens.SidraTokens;

public final class SidraPageHeader extends LinearLayout {
    public SidraPageHeader(Context ctx, SidraTheme theme, String title, OnClickListener onBack) {
        super(ctx);
        setOrientation(HORIZONTAL);
        setGravity(Gravity.CENTER_VERTICAL);

        int bSize = SidraTokens.dp(ctx, 44);
        FrameLayout backBtn = new FrameLayout(ctx);
        backBtn.setClickable(true);
        backBtn.setFocusable(true);
        backBtn.setContentDescription(theme.t("رجوع", "Back"));
        backBtn.setBackground(new SidraGlassDrawable(ctx, SidraGlassDrawable.Tier.SURFACE, theme.accent(), 14));
        ImageView iv = new ImageView(ctx);
        int iSize = SidraTokens.dp(ctx, 20);
        iv.setImageDrawable(SidraIcons.get(ctx, theme.isArabic() ? "caret_right" : "caret_left", SidraTokens.INK));
        backBtn.addView(iv, new FrameLayout.LayoutParams(iSize, iSize, Gravity.CENTER));
        backBtn.setOnClickListener(onBack);
        SidraMotion.attachPressScale(backBtn, theme);

        LayoutParams blp = new LayoutParams(bSize, bSize);
        blp.setMarginEnd(SidraTokens.dp(ctx, 12));
        addView(backBtn, blp);

        TextView tv = new TextView(ctx);
        tv.setText(title);
        tv.setTextColor(SidraTokens.INK);
        tv.setTextSize(17.5f);
        tv.setTypeface(theme.bold());
        tv.setMaxLines(1);
        tv.setEllipsize(android.text.TextUtils.TruncateAt.END);
        tv.setTextAlignment(TEXT_ALIGNMENT_VIEW_START);
        addView(tv, new LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f));
    }
}
