package com.sidra.mobile.designsystem.theme;

import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
import android.provider.Settings;
import com.sidra.mobile.R;
import com.sidra.mobile.core.storage.SidraPrefs;

public final class SidraTheme {
    public static final String DEFAULT_ACCENT = "#DCE1E9";
    public static final String[][] ACCENTS = {
        {"#DCE1E9", "فضي زجاجي", "Glass Silver"},
        {"#64A8FF", "أزرق", "Blue"},
        {"#A882F5", "بنفسجي", "Purple"},
        {"#56CCF2", "سماوي", "Cyan"},
        {"#4ADE80", "أخضر", "Green"},
        {"#F472B6", "وردي", "Pink"},
        {"#FB923C", "برتقالي", "Orange"},
        {"#F87171", "أحمر", "Red"}
    };

    private final Context ctx;
    private final SidraPrefs prefs;
    private int accentColor;
    private Typeface tfRegular, tfSemiBold, tfBold;

    public SidraTheme(Context ctx, SidraPrefs prefs) {
        this.ctx = ctx.getApplicationContext();
        this.prefs = prefs;
        this.accentColor = parseHex(prefs.getAccentHex());
        loadFonts();
    }

    private void loadFonts() {
        try { tfRegular = ctx.getResources().getFont(R.font.sidra_pro_regular); } catch (Exception e) { tfRegular = Typeface.SANS_SERIF; }
        try { tfSemiBold = ctx.getResources().getFont(R.font.sidra_pro_semibold); } catch (Exception e) { tfSemiBold = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD); }
        try { tfBold = ctx.getResources().getFont(R.font.sidra_pro_bold); } catch (Exception e) { tfBold = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD); }
    }

    public Typeface regular() { return tfRegular; }
    public Typeface semibold() { return tfSemiBold; }
    public Typeface bold() { return tfBold; }

    public int accent() { return accentColor; }
    public String accentHex() { return prefs.getAccentHex(); }

    public void setAccentHex(String hex) {
        prefs.setAccentHex(hex);
        accentColor = parseHex(prefs.getAccentHex());
    }

    public boolean isArabic() { return prefs.isArabic(); }
    public void setArabic(boolean ar) { prefs.setArabic(ar); }

    public String t(String ar, String en) { return isArabic() ? ar : en; }

    public boolean haptics() { return prefs.isHapticsEnabled(); }

    public boolean reduceMotion() {
        if (prefs.isReduceMotion()) return true;
        try {
            float scale = Settings.Global.getFloat(ctx.getContentResolver(), Settings.Global.ANIMATOR_DURATION_SCALE, 1f);
            return scale == 0f;
        } catch (Exception ignored) {
            return false;
        }
    }

    public static int withAlpha(int color, float alpha) {
        int a = Math.max(0, Math.min(255, Math.round(alpha * 255f)));
        return (color & 0x00FFFFFF) | (a << 24);
    }

    private static int parseHex(String hex) {
        try { return Color.parseColor(hex); } catch (Exception e) { return 0xFFDCE1E9; }
    }
}
