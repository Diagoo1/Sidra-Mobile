package com.sidra.mobile.designsystem.icons;

import android.content.Context;
import android.graphics.PorterDuff;
import android.graphics.drawable.Drawable;
import android.util.LruCache;
import android.widget.ImageView;
import com.sidra.mobile.designsystem.tokens.SidraTokens;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Cached Phosphor VectorDrawable provider.
 * Caches resource IDs and ConstantStates in memory to eliminate repeated XML inflation
 * and resource reflection during tab switches, scrolling, and Canvas redraws.
 */
public final class SidraIcons {
    private static final ConcurrentHashMap<String, Integer> ID_CACHE = new ConcurrentHashMap<>();
    private static final LruCache<Integer, Drawable.ConstantState> STATE_CACHE = new LruCache<>(64);
    private static volatile int fallbackId = -1;

    private static int resolveId(Context ctx, String name) {
        if (name == null || name.isEmpty()) return resolveFallback(ctx);
        Integer cached = ID_CACHE.get(name);
        if (cached != null) return cached;
        String resName = "sidra_logo".equals(name) ? "ic_sidra_logo" : ("ic_ph_" + name.replace('-', '_'));
        int id = ctx.getResources().getIdentifier(resName, "drawable", ctx.getPackageName());
        if (id == 0) id = resolveFallback(ctx);
        if (id != 0) ID_CACHE.put(name, id);
        return id;
    }

    private static int resolveFallback(Context ctx) {
        if (fallbackId < 0) {
            fallbackId = ctx.getResources().getIdentifier("ic_ph_sparkle", "drawable", ctx.getPackageName());
        }
        return fallbackId;
    }

    public static Drawable get(Context ctx, String name, int tintColor) {
        int id = resolveId(ctx, name);
        if (id == 0) return null;
        Drawable d = null;
        Drawable.ConstantState cs = STATE_CACHE.get(id);
        if (cs != null) {
            d = cs.newDrawable(ctx.getResources());
        } else {
            d = ctx.getDrawable(id);
            if (d != null && d.getConstantState() != null) {
                STATE_CACHE.put(id, d.getConstantState());
            }
        }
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
