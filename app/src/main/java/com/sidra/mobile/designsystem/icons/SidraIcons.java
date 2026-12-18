package com.sidra.mobile.designsystem.icons;

import android.content.Context;
import android.graphics.PorterDuff;
import android.graphics.drawable.Drawable;
import android.widget.ImageView;
import com.sidra.mobile.designsystem.tokens.SidraTokens;

public final class SidraIcons {
    public static Drawable get(Context ctx, String name, int tintColor) {
        String resName = "sidra_logo".equals(name) ? "ic_sidra_logo" : ("ic_ph_" + name.replace('-', '_'));
        int id = ctx.getResources().getIdentifier(resName, "drawable", ctx.getPackageName());
        if (id == 0) {
            id = ctx.getResources().getIdentifier("ic_ph_sparkle", "drawable", ctx.getPackageName());
        }
        if (id == 0) return null;
        Drawable d = ctx.getDrawable(id);
        if (d != null) {
            d = d.mutate();
            d.setColorFilter(tintColor, PorterDuff.Mode.SRC_IN);
        }
        return d;
    }

    public static ImageView view(Context ctx, String name, int sizeDp, int tintColor) {
        ImageView iv = new ImageView(ctx);
        int px = SidraTokens.dp(ctx, sizeDp);
        iv.setScaleType(ImageView.ScaleType.FIT_CENTER);
        iv.setImageDrawable(get(ctx, name, tintColor));
        iv.setLayoutParams(new android.widget.LinearLayout.LayoutParams(px, px));
        return iv;
    }
}
