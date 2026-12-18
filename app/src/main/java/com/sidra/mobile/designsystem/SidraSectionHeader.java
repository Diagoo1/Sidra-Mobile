package com.sidra.mobile.designsystem;

import android.content.Context;
import android.widget.LinearLayout;
import android.widget.TextView;
import com.sidra.mobile.designsystem.theme.SidraTheme;
import com.sidra.mobile.designsystem.tokens.SidraTokens;

public final class SidraSectionHeader {
    public static TextView create(Context ctx, SidraTheme theme, String title, boolean first) {
        TextView tv = new TextView(ctx);
        tv.setText(title);
        tv.setTextColor(SidraTokens.INK_2);
        tv.setTextSize(13.5f);
        tv.setTypeface(theme.bold());
        tv.setTextAlignment(TextView.TEXT_ALIGNMENT_VIEW_START);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.topMargin = SidraTokens.dp(ctx, first ? 6 : 22);
        lp.bottomMargin = SidraTokens.dp(ctx, 10);
        lp.setMarginStart(SidraTokens.dp(ctx, 4));
        tv.setLayoutParams(lp);
        return tv;
    }
}
