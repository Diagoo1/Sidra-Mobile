package com.sidra.mobile.designsystem.tokens;

import android.content.Context;
import android.util.TypedValue;

public final class SidraTokens {
    // Approved Original SIDRA Background (Fixed Default)
    public static final int BG_BASE = 0xFF08191E;
    public static final int BG_GLOW = 0xFF164043;
    public static final int BG_GLOW_MID = 0x6B123438;
    public static final int INK = 0xFFF4F8F7;
    public static final int INK_2 = 0xFFA6BFC2;
    public static final int INK_3 = 0x80F4F8F7;

    // Semantic Colors (Independent of Accent)
    public static final int SEM_OK = 0xFF4ADE80;
    public static final int SEM_ERR = 0xFFF87171;
    public static final int GOLD_WELCOME = 0xFFEDC478;

    // Spacing Tokens (dp)
    public static final int SP_1 = 4;
    public static final int SP_2 = 8;
    public static final int SP_3 = 12;
    public static final int SP_4 = 16;
    public static final int SP_5 = 20;
    public static final int SP_6 = 24;
    public static final int SP_8 = 32;

    // Radii (dp)
    public static final int R_SM = 12;
    public static final int R_MD = 16;
    public static final int R_CARD = 18;
    public static final int R_LG = 20;
    public static final int R_HERO = 24;
    public static final int R_DOCK = 30;
    public static final int R_PILL = 999;

    // Touch & Icon Sizes (dp)
    public static final int MIN_TOUCH = 48;
    public static final int ICON_SM = 18;
    public static final int ICON_MD = 22;
    public static final int ICON_LG = 26;
    public static final int BADGE_SIZE = 42;

    public static int dp(Context ctx, float dp) {
        return Math.round(TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_DIP, dp, ctx.getResources().getDisplayMetrics()));
    }

    public static float dpf(Context ctx, float dp) {
        return TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_DIP, dp, ctx.getResources().getDisplayMetrics());
    }
}
