package com.sidra.mobile.features.about;

import android.animation.AnimatorSet;
import android.animation.ObjectAnimator;
import android.animation.PropertyValuesHolder;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Outline;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewOutlineProvider;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import com.sidra.mobile.R;
import com.sidra.mobile.app.AppController;
import com.sidra.mobile.designsystem.dialogs.SidraGlassDialog;
import com.sidra.mobile.designsystem.icons.SidraIcons;
import com.sidra.mobile.designsystem.motion.SidraMotion;
import com.sidra.mobile.designsystem.theme.SidraTheme;
import com.sidra.mobile.designsystem.tokens.SidraTokens;
import java.util.Random;

/**
 * Native Developer About screen ported faithfully from Sidra TV's DevActivity,
 * adapted responsively for phone Portrait & Landscape, Arabic RTL & English LTR,
 * honoring Glass Blur and Reduce Motion preferences.
 */
public final class DeveloperAboutView extends FrameLayout {
    public static final String MAIL = "tarek.sadek44@gmail.com";
    public static final String SITE = "https://diagoo1.github.io/Sidra-Mobile/";
    public static final String SITE_FALLBACK = "https://github.com/Diagoo1/Sidra-Mobile";
    public static final String PAYPAL = "https://paypal.me/Diagoo1";
    public static final String WHATSAPP = "966533721123";
    public static final String WHATSAPP_SHOWN = "+966 53 372 1123";

    private static final int GOLD = 0xFF5FD0C8;
    private static final int GOLD2 = 0xFFC4F1EC;
    private static final int GOLD_DARK = 0xFF1D6B6E;

    private final AppController app;
    private final SidraTheme theme;
    private final Runnable onClose;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final GlobeBackdropView globeView;
    private ImageView heartIv;
    private AnimatorSet activePulse;
    private boolean running;

    private final Runnable beatTask = new Runnable() {
        @Override
        public void run() {
            if (!running || heartIv == null || app.prefs().isReduceMotion()) return;
            AnimatorSet set = new AnimatorSet();
            set.playSequentially(pulseOnce(), pulseOnce());
            activePulse = set;
            set.start();
            handler.postDelayed(this, 1500L);
        }
    };

    public DeveloperAboutView(Context ctx, AppController app, Runnable onClose) {
        super(ctx);
        this.app = app;
        this.theme = app.theme();
        this.onClose = onClose;

        boolean ar = theme.isArabic();
        setLayoutDirection(ar ? LAYOUT_DIRECTION_RTL : LAYOUT_DIRECTION_LTR);
        setBackgroundColor(0xFF113139);

        globeView = new GlobeBackdropView(ctx, app.prefs().isReduceMotion());
        addView(globeView, new LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        View scrim = new View(ctx);
        scrim.setBackgroundColor(0x1F000000);
        addView(scrim, new LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        buildBody(ctx, ar);
    }

    private void buildBody(Context ctx, boolean ar) {
        int topInset = statusBarHeight(ctx);

        ScrollView scroll = new ScrollView(ctx);
        scroll.setFillViewport(true);
        scroll.setOverScrollMode(OVER_SCROLL_NEVER);
        scroll.setVerticalScrollBarEnabled(false);

        FrameLayout container = new FrameLayout(ctx);
        int hp = SidraTokens.dp(ctx, 18);
        int topPad = topInset + SidraTokens.dp(ctx, 56);
        int botPad = SidraTokens.dp(ctx, 28);
        container.setPadding(hp, topPad, hp, botPad);

        LuxuryGoldGlassCard card = new LuxuryGoldGlassCard(ctx, globeView, app.prefs().isGlassBlurEnabled());
        card.setOrientation(LinearLayout.VERTICAL);
        card.setGravity(Gravity.CENTER_HORIZONTAL);
        int cpH = SidraTokens.dp(ctx, 22);
        int cpTop = SidraTokens.dp(ctx, 24);
        int cpBot = SidraTokens.dp(ctx, 24);
        card.setPadding(cpH, cpTop, cpH, cpBot);
        card.setClipChildren(false);
        card.setClipToPadding(false);

        // 1. APP DEVELOPER badge
        TextView badge = new TextView(ctx);
        badge.setText(ar ? "‹/›  مطوّر التطبيق" : "‹/›  APP DEVELOPER");
        badge.setTextColor(GOLD2);
        badge.setTextSize(12.5f);
        badge.setTypeface(theme.bold());
        badge.setLetterSpacing(ar ? 0f : 0.14f);
        badge.setPadding(SidraTokens.dp(ctx, 16), SidraTokens.dp(ctx, 6), SidraTokens.dp(ctx, 16), SidraTokens.dp(ctx, 6));
        GradientDrawable badgeBg = new GradientDrawable();
        badgeBg.setCornerRadius(SidraTokens.dp(ctx, 24));
        badgeBg.setColor(tone(0x22));
        badgeBg.setStroke(SidraTokens.dp(ctx, 1), tone(0x99));
        badge.setBackground(badgeBg);
        card.addView(badge, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        // 2. Developer photo with gold ring
        FrameLayout ringBox = new FrameLayout(ctx);
        GradientDrawable ring = new GradientDrawable(GradientDrawable.Orientation.TL_BR, new int[]{GOLD2, GOLD, GOLD_DARK});
        ring.setShape(GradientDrawable.OVAL);
        ringBox.setBackground(ring);
        int ringPad = SidraTokens.dp(ctx, 3);
        ringBox.setPadding(ringPad, ringPad, ringPad, ringPad);
        ringBox.setElevation(SidraTokens.dp(ctx, 8));

        ImageView photo = new ImageView(ctx);
        photo.setImageResource(R.drawable.dev_photo);
        photo.setScaleType(ImageView.ScaleType.CENTER_CROP);
        photo.setClipToOutline(true);
        photo.setOutlineProvider(new ViewOutlineProvider() {
            @Override
            public void getOutline(View view, Outline outline) {
                outline.setOval(0, 0, view.getWidth(), view.getHeight());
            }
        });
        int photoSz = SidraTokens.dp(ctx, 114);
        ringBox.addView(photo, new FrameLayout.LayoutParams(photoSz, photoSz));
        LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        rlp.topMargin = SidraTokens.dp(ctx, 18);
        card.addView(ringBox, rlp);

        // 3. "Made with ❤️ love by"
        LinearLayout madeLine = new LinearLayout(ctx);
        madeLine.setOrientation(LinearLayout.HORIZONTAL);
        madeLine.setGravity(Gravity.CENTER_VERTICAL);
        madeLine.setLayoutDirection(ar ? LAYOUT_DIRECTION_RTL : LAYOUT_DIRECTION_LTR);

        TextView t1 = new TextView(ctx);
        t1.setText(ar ? "صُنع بكل" : "Made with");
        t1.setTextColor(0xFFE4F3F2);
        t1.setTextSize(15.5f);
        t1.setTypeface(theme.semibold());
        madeLine.addView(t1);

        heartIv = new ImageView(ctx);
        heartIv.setImageResource(R.drawable.ic_dev_heart);
        int hSz = SidraTokens.dp(ctx, 22);
        LinearLayout.LayoutParams hlp = new LinearLayout.LayoutParams(hSz, hSz);
        hlp.setMargins(SidraTokens.dp(ctx, 7), 0, SidraTokens.dp(ctx, 7), 0);
        madeLine.addView(heartIv, hlp);

        TextView t2 = new TextView(ctx);
        t2.setText(ar ? "حب بواسطة" : "love by");
        t2.setTextColor(0xFFE4F3F2);
        t2.setTextSize(15.5f);
        t2.setTypeface(theme.semibold());
        madeLine.addView(t2);

        LinearLayout.LayoutParams mlp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        mlp.topMargin = SidraTokens.dp(ctx, 16);
        card.addView(madeLine, mlp);

        // 4. Developer Name
        TextView nameTv = new TextView(ctx);
        nameTv.setText(ar ? "طارق صادق" : "Tarek Sadek");
        nameTv.setTextColor(0xFFFFFFFF);
        nameTv.setTextSize(28f);
        nameTv.setTypeface(theme.bold());
        nameTv.setShadowLayer(SidraTokens.dp(ctx, 8), 0, 0, tone(0x88));
        LinearLayout.LayoutParams nlp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        nlp.topMargin = SidraTokens.dp(ctx, 4);
        card.addView(nameTv, nlp);

        // 5. Gold gradient rule
        View rule = new View(ctx);
        rule.setBackground(new GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT, new int[]{tone(0x00), GOLD, tone(0x00)}));
        LinearLayout.LayoutParams ruleLp = new LinearLayout.LayoutParams(SidraTokens.dp(ctx, 210), Math.max(2, SidraTokens.dp(ctx, 1)));
        ruleLp.topMargin = SidraTokens.dp(ctx, 14);
        card.addView(rule, ruleLp);

        // 6. Three round link buttons (Email, Website, WhatsApp)
        LinearLayout iconsRow = new LinearLayout(ctx);
        iconsRow.setOrientation(LinearLayout.HORIZONTAL);
        iconsRow.setGravity(Gravity.CENTER);
        iconsRow.setLayoutDirection(ar ? LAYOUT_DIRECTION_RTL : LAYOUT_DIRECTION_LTR);

        addLinkIcon(ctx, iconsRow, R.drawable.ic_dev_mail, ar ? "راسلني" : "Email", true, () -> {
            Intent m = new Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:" + MAIL));
            m.putExtra(Intent.EXTRA_SUBJECT, "Sidra Mobile");
            openIntent(m, ar ? "لا يوجد تطبيق بريد لفتحه" : "No email app installed");
        });
        addLinkIcon(ctx, iconsRow, R.drawable.ic_dev_globe, ar ? "موقع سِدرة" : "Website", false, () -> {
            Intent w = new Intent(Intent.ACTION_VIEW, Uri.parse(SITE));
            if (!tryStart(w)) {
                openIntent(new Intent(Intent.ACTION_VIEW, Uri.parse(SITE_FALLBACK)),
                    ar ? "لا يوجد متصفح لفتح الرابط" : "No browser available");
            }
        });
        addLinkIcon(ctx, iconsRow, R.drawable.ic_dev_whatsapp, ar ? "واتساب" : "WhatsApp", false, this::openWhatsApp);

        LinearLayout.LayoutParams ilp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        ilp.topMargin = SidraTokens.dp(ctx, 18);
        card.addView(iconsRow, ilp);

        // 7. Support me button (PayPal)
        LinearLayout sup = new LinearLayout(ctx);
        sup.setOrientation(LinearLayout.HORIZONTAL);
        sup.setGravity(Gravity.CENTER_VERTICAL);
        sup.setLayoutDirection(ar ? LAYOUT_DIRECTION_RTL : LAYOUT_DIRECTION_LTR);
        sup.setPadding(SidraTokens.dp(ctx, 18), SidraTokens.dp(ctx, 13), SidraTokens.dp(ctx, 18), SidraTokens.dp(ctx, 13));
        sup.setClickable(true);
        sup.setFocusable(true);

        final GradientDrawable supBg = new GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT, new int[]{tone(0x30), tone(0x18)});
        supBg.setCornerRadius(SidraTokens.dp(ctx, 26));
        supBg.setStroke(SidraTokens.dp(ctx, 1), tone(0x66));
        sup.setBackground(supBg);

        ImageView supHeart = new ImageView(ctx);
        supHeart.setImageResource(R.drawable.ic_dev_heart);
        int shSz = SidraTokens.dp(ctx, 20);
        sup.addView(supHeart, new LinearLayout.LayoutParams(shSz, shSz));

        TextView supTitle = new TextView(ctx);
        supTitle.setText(ar ? "ادعمني" : "Support me");
        supTitle.setTextColor(0xFFFFFFFF);
        supTitle.setTextSize(15f);
        supTitle.setTypeface(theme.semibold());
        LinearLayout.LayoutParams stlp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        stlp.setMarginStart(SidraTokens.dp(ctx, 10));
        stlp.setMarginEnd(SidraTokens.dp(ctx, 8));
        sup.addView(supTitle, stlp);

        TextView supHandle = new TextView(ctx);
        supHandle.setText("paypal.me/Diagoo1");
        supHandle.setTextColor(0xB3FFFFFF);
        supHandle.setTextSize(12.5f);
        supHandle.setTypeface(theme.regular());
        supHandle.setTextDirection(TEXT_DIRECTION_LTR);
        sup.addView(supHandle);

        sup.setOnClickListener(v -> openIntent(new Intent(Intent.ACTION_VIEW, Uri.parse(PAYPAL)),
            ar ? "لا يوجد متصفح لفتح الرابط" : "No browser available"));
        SidraMotion.attachPressScale(sup, theme);

        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        slp.topMargin = SidraTokens.dp(ctx, 18);
        card.addView(sup, slp);

        int maxW = Math.min(SidraTokens.dp(ctx, 430), getResources().getDisplayMetrics().widthPixels - hp * 2);
        FrameLayout.LayoutParams clp = new FrameLayout.LayoutParams(maxW, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.CENTER);
        container.addView(card, clp);

        scroll.addView(container, new LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        addView(scroll, new LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        // Floating glass Back button at top-start
        FrameLayout backBtn = new FrameLayout(ctx);
        GradientDrawable backBg = new GradientDrawable();
        backBg.setShape(GradientDrawable.OVAL);
        backBg.setColor(0x55143C44);
        backBg.setStroke(SidraTokens.dp(ctx, 1), tone(0x70));
        backBtn.setBackground(backBg);
        backBtn.setClickable(true);
        backBtn.setFocusable(true);
        backBtn.setContentDescription(ar ? "رجوع" : "Back");
        ImageView backIv = new ImageView(ctx);
        backIv.setImageDrawable(SidraIcons.get(ctx, ar ? "caret_right" : "caret_left", GOLD2));
        int biSz = SidraTokens.dp(ctx, 20);
        backBtn.addView(backIv, new FrameLayout.LayoutParams(biSz, biSz, Gravity.CENTER));
        backBtn.setOnClickListener(v -> { if (onClose != null) onClose.run(); });
        SidraMotion.attachPressScale(backBtn, theme);

        int bSz = SidraTokens.dp(ctx, 42);
        FrameLayout.LayoutParams blp = new FrameLayout.LayoutParams(bSz, bSz, Gravity.TOP | Gravity.START);
        blp.topMargin = topInset + SidraTokens.dp(ctx, 12);
        blp.setMarginStart(SidraTokens.dp(ctx, 16));
        addView(backBtn, blp);
    }

    private void addLinkIcon(Context ctx, LinearLayout row, int resId, String label, boolean primaryGold, Runnable onClick) {
        LinearLayout col = new LinearLayout(ctx);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setGravity(Gravity.CENTER_HORIZONTAL);
        col.setClickable(true);
        col.setFocusable(true);

        final FrameLayout disc = new FrameLayout(ctx);
        final GradientDrawable g = new GradientDrawable();
        g.setShape(GradientDrawable.OVAL);
        g.setColor(primaryGold ? GOLD : 0x1FFFFFFF);
        g.setStroke(SidraTokens.dp(ctx, 1), primaryGold ? GOLD2 : tone(0x66));
        disc.setBackground(g);

        final ImageView iv = new ImageView(ctx);
        iv.setImageResource(resId);
        iv.setColorFilter(primaryGold ? 0xFF06272A : GOLD2);
        int icSz = SidraTokens.dp(ctx, 24);
        disc.addView(iv, new FrameLayout.LayoutParams(icSz, icSz, Gravity.CENTER));

        int dSz = SidraTokens.dp(ctx, 54);
        col.addView(disc, new LinearLayout.LayoutParams(dSz, dSz));

        TextView tv = new TextView(ctx);
        tv.setText(label);
        tv.setTextColor(primaryGold ? 0xFFFFFFFF : 0xC8FFFFFF);
        tv.setTextSize(12.5f);
        tv.setTypeface(theme.semibold());
        tv.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        tlp.topMargin = SidraTokens.dp(ctx, 7);
        col.addView(tv, tlp);

        col.setOnTouchListener((v, ev) -> {
            if (ev.getAction() == MotionEvent.ACTION_DOWN) {
                g.setColor(GOLD);
                iv.setColorFilter(0xFF06272A);
            } else if (ev.getAction() == MotionEvent.ACTION_UP || ev.getAction() == MotionEvent.ACTION_CANCEL) {
                g.setColor(primaryGold ? GOLD : 0x1FFFFFFF);
                iv.setColorFilter(primaryGold ? 0xFF06272A : GOLD2);
            }
            return false;
        });
        col.setOnClickListener(v -> onClick.run());
        SidraMotion.attachPressScale(col, theme);

        LinearLayout.LayoutParams cp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        row.addView(col, cp);
    }

    private void openWhatsApp() {
        Uri uri = Uri.parse("https://wa.me/" + WHATSAPP);
        for (String pkg : new String[]{"com.whatsapp", "com.whatsapp.w4b"}) {
            if (tryStart(new Intent(Intent.ACTION_VIEW, uri).setPackage(pkg))) return;
        }
        if (tryStart(new Intent(Intent.ACTION_VIEW, uri))) return;
        SidraGlassDialog.confirm(getContext(), theme,
            theme.t("راسلني على واتساب", "Message on WhatsApp"),
            theme.t("رقم واتساب: ", "WhatsApp number: ") + WHATSAPP_SHOWN,
            "chat_circle_text",
            theme.t("حسناً", "OK"), () -> {},
            null, null, null);
    }

    private boolean tryStart(Intent intent) {
        try {
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            getContext().startActivity(intent);
            return true;
        } catch (RuntimeException e) {
            return false;
        }
    }

    private void openIntent(Intent intent, String fallbackMsg) {
        if (!tryStart(intent)) {
            app.toast(fallbackMsg);
        }
    }

    private ObjectAnimator pulseOnce() {
        PropertyValuesHolder sx = PropertyValuesHolder.ofFloat(SCALE_X, 1f, 1.3f, 1f);
        PropertyValuesHolder sy = PropertyValuesHolder.ofFloat(SCALE_Y, 1f, 1.3f, 1f);
        ObjectAnimator anim = ObjectAnimator.ofPropertyValuesHolder(heartIv, sx, sy);
        anim.setDuration(240L);
        return anim;
    }

    public void onOrientationChanged(boolean landscape) {
        removeAllViews();
        addView(globeView, new LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        View scrim = new View(getContext());
        scrim.setBackgroundColor(0x1F000000);
        addView(scrim, new LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        buildBody(getContext(), theme.isArabic());
    }

    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        running = true;
        if (!app.prefs().isReduceMotion()) {
            handler.postDelayed(beatTask, 500L);
        }
    }

    @Override
    protected void onDetachedFromWindow() {
        running = false;
        handler.removeCallbacksAndMessages(null);
        if (activePulse != null) {
            activePulse.cancel();
            activePulse = null;
        }
        super.onDetachedFromWindow();
    }

    private static int tone(int alpha) {
        return (GOLD & 0x00FFFFFF) | (alpha << 24);
    }

    private static int statusBarHeight(Context ctx) {
        int id = ctx.getResources().getIdentifier("status_bar_height", "dimen", "android");
        return id > 0 ? ctx.getResources().getDimensionPixelSize(id) : SidraTokens.dp(ctx, 24);
    }

    /**
     * Native Canvas glowing blue Earth globe backdrop matching Sidra TV's Developer About visual reference.
     * Pre-renders crisp backdrop + cached downscaled frosted blur bitmap once per size for 60fps zero-cost drawing.
     */
    private static final class GlobeBackdropView extends View {
        private Bitmap crispBmp;
        private Bitmap blurredBmp;
        private int lastW, lastH;
        private final boolean reduceMotion;

        GlobeBackdropView(Context ctx, boolean reduceMotion) {
            super(ctx);
            this.reduceMotion = reduceMotion;
        }

        Bitmap getBlurredBitmap() {
            return blurredBmp;
        }

        @Override
        protected void onSizeChanged(int w, int h, int oldw, int oldh) {
            super.onSizeChanged(w, h, oldw, oldh);
            if (w <= 0 || h <= 0 || (w == lastW && h == lastH && crispBmp != null)) return;
            lastW = w;
            lastH = h;
            rebuildBitmaps(w, h);
        }

        private void rebuildBitmaps(int w, int h) {
            if (crispBmp != null) { crispBmp.recycle(); crispBmp = null; }
            if (blurredBmp != null) { blurredBmp.recycle(); blurredBmp = null; }

            // Render at half-res for sharp crispness with minimal RAM (< 1.5 MB)
            int rw = Math.max(320, Math.min(w, 720));
            int rh = Math.max(320, Math.round(rw * (h / (float) w)));
            Bitmap bmp = Bitmap.createBitmap(rw, rh, Bitmap.Config.ARGB_8888);
            Canvas c = new Canvas(bmp);
            drawGlobeScene(c, rw, rh);
            crispBmp = bmp;

            // Create cached frosted blur bitmap (1/6 scale + multi-pass box blur)
            int bw = Math.max(64, rw / 6);
            int bh = Math.max(64, rh / 6);
            Bitmap small = Bitmap.createScaledBitmap(bmp, bw, bh, true);
            boxBlurInPlace(small, 5);
            boxBlurInPlace(small, 4);
            blurredBmp = small;
        }

        private void drawGlobeScene(Canvas c, int w, int h) {
            Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);

            // 1. Deep space gradient
            p.setShader(new RadialGradient(w * 0.72f, h * 0.52f, Math.max(w, h) * 0.95f,
                new int[]{0xFF245F65, 0xFF15414A, 0xFF0D2A32}, new float[]{0f, 0.45f, 1f}, Shader.TileMode.CLAMP));
            c.drawRect(0, 0, w, h, p);
            p.setShader(null);

            // 2. Starfield
            Random rng = new Random(4207L);
            for (int i = 0; i < 160; i++) {
                float sx = rng.nextFloat() * w;
                float sy = rng.nextFloat() * h;
                float r = 0.6f + rng.nextFloat() * 1.4f;
                int a = 70 + rng.nextInt(160);
                p.setColor(Color.argb(a, 190 + rng.nextInt(50), 235 + rng.nextInt(20), 232 + rng.nextInt(20)));
                c.drawCircle(sx, sy, r, p);
            }

            // 3. Earth globe geometry (positioned right-center like DevActivity reference)
            float cx = w * 0.78f;
            float cy = h * 0.54f;
            float radius = Math.min(w, h) * 0.56f;

            // Outer atmospheric glow halo
            p.setShader(new RadialGradient(cx, cy, radius * 1.38f,
                new int[]{0x0044D0C8, 0x262A9A98, 0x665FD0C8, 0xAA9CEBE4, 0x00000000},
                new float[]{0.62f, 0.72f, 0.77f, 0.80f, 1.0f}, Shader.TileMode.CLAMP));
            c.drawCircle(cx, cy, radius * 1.38f, p);

            // Planetary sphere base
            c.save();
            Path clip = new Path();
            clip.addCircle(cx, cy, radius, Path.Direction.CW);
            c.clipPath(clip);

            p.setShader(new RadialGradient(cx - radius * 0.25f, cy - radius * 0.22f, radius * 1.25f,
                new int[]{0xFF2F8285, 0xFF1C555C, 0xFF12383F, 0xFF0D2A32},
                new float[]{0f, 0.42f, 0.78f, 1f}, Shader.TileMode.CLAMP));
            c.drawCircle(cx, cy, radius, p);
            p.setShader(null);

            // Latitude / longitude subtle luminous mesh
            p.setStyle(Paint.Style.STROKE);
            p.setColor(0x285FD0C8);
            p.setStrokeWidth(Math.max(1f, w * 0.0018f));
            for (int i = -3; i <= 3; i++) {
                float yOff = cy + i * radius * 0.24f;
                c.drawOval(new RectF(cx - radius, yOff - radius * 0.18f, cx + radius, yOff + radius * 0.18f), p);
                float xSpan = radius * (0.28f + Math.abs(i) * 0.22f);
                c.drawOval(new RectF(cx - xSpan, cy - radius, cx + xSpan, cy + radius), p);
            }

            // Glowing city-light hubs & warm continent clusters
            p.setStyle(Paint.Style.FILL);
            float[][] hubs = {
                {-0.42f, -0.35f}, {-0.18f, -0.22f}, {0.06f, -0.32f}, {-0.30f, 0.05f},
                {-0.08f, 0.12f}, {0.18f, -0.04f}, {-0.52f, 0.28f}, {0.10f, 0.34f},
                {-0.22f, -0.52f}, {0.32f, 0.18f}
            };
            for (float[] hub : hubs) {
                float hx = cx + hub[0] * radius;
                float hy = cy + hub[1] * radius;
                // Cyan node flare
                p.setShader(new RadialGradient(hx, hy, radius * 0.14f,
                    new int[]{0xCCE0FFFB, 0x665FD0C8, 0x00000000},
                    new float[]{0f, 0.35f, 1f}, Shader.TileMode.CLAMP));
                c.drawCircle(hx, hy, radius * 0.14f, p);
                p.setShader(null);

                // Warm golden-white city cluster dots around hub
                for (int k = 0; k < 22; k++) {
                    float dx = (float) (rng.nextGaussian() * radius * 0.075f);
                    float dy = (float) (rng.nextGaussian() * radius * 0.06f);
                    p.setColor(k % 3 == 0 ? 0xDDD6FFF8 : 0xCC8EE6DE);
                    c.drawCircle(hx + dx, hy + dy, 0.9f + rng.nextFloat() * 1.4f, p);
                }
            }
            c.restore();

            // 4. Luminous orbital network arcs connecting hubs across the globe
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeCap(Paint.Cap.ROUND);
            int[][] links = {{0, 1}, {1, 2}, {0, 3}, {1, 4}, {2, 5}, {3, 4}, {4, 5}, {3, 6}, {4, 7}, {8, 1}, {5, 9}};
            for (int[] lk : links) {
                float x1 = cx + hubs[lk[0]][0] * radius;
                float y1 = cy + hubs[lk[0]][1] * radius;
                float x2 = cx + hubs[lk[1]][0] * radius;
                float y2 = cy + hubs[lk[1]][1] * radius;
                float mx = (x1 + x2) * 0.5f;
                float my = (y1 + y2) * 0.5f - radius * 0.22f;

                Path arc = new Path();
                arc.moveTo(x1, y1);
                arc.quadTo(mx, my, x2, y2);

                p.setColor(0x385FD0C8);
                p.setStrokeWidth(Math.max(2.5f, w * 0.0055f));
                c.drawPath(arc, p);

                p.setColor(0xB8B8F4EE);
                p.setStrokeWidth(Math.max(1f, w * 0.0018f));
                c.drawPath(arc, p);
            }

            // 5. Crisp bright atmospheric rim along Earth's horizon
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(Math.max(2f, radius * 0.012f));
            p.setShader(new LinearGradient(cx - radius, cy - radius, cx + radius, cy + radius,
                new int[]{0xEEC4F6F0, 0xAA45B8B2, 0x331D5A60}, null, Shader.TileMode.CLAMP));
            c.drawCircle(cx, cy, radius, p);
        }

        @Override
        protected void onDraw(Canvas canvas) {
            if (crispBmp != null) {
                canvas.drawBitmap(crispBmp, null, new RectF(0, 0, getWidth(), getHeight()), null);
            }
        }

        @Override
        protected void onDetachedFromWindow() {
            super.onDetachedFromWindow();
            if (crispBmp != null) { crispBmp.recycle(); crispBmp = null; }
            if (blurredBmp != null) { blurredBmp.recycle(); blurredBmp = null; }
        }

        private static void boxBlurInPlace(Bitmap bmp, int radius) {
            int w = bmp.getWidth(), h = bmp.getHeight();
            int[] src = new int[w * h];
            int[] dst = new int[w * h];
            bmp.getPixels(src, 0, w, 0, 0, w, h);
            int div = radius * 2 + 1;
            // Horizontal pass
            for (int y = 0; y < h; y++) {
                int row = y * w;
                for (int x = 0; x < w; x++) {
                    int r = 0, g = 0, b = 0;
                    for (int k = -radius; k <= radius; k++) {
                        int px = src[row + Math.max(0, Math.min(w - 1, x + k))];
                        r += (px >> 16) & 0xFF;
                        g += (px >> 8) & 0xFF;
                        b += px & 0xFF;
                    }
                    dst[row + x] = 0xFF000000 | ((r / div) << 16) | ((g / div) << 8) | (b / div);
                }
            }
            // Vertical pass
            for (int x = 0; x < w; x++) {
                for (int y = 0; y < h; y++) {
                    int r = 0, g = 0, b = 0;
                    for (int k = -radius; k <= radius; k++) {
                        int px = dst[Math.max(0, Math.min(h - 1, y + k)) * w + x];
                        r += (px >> 16) & 0xFF;
                        g += (px >> 8) & 0xFF;
                        b += px & 0xFF;
                    }
                    src[y * w + x] = 0xFF000000 | ((r / div) << 16) | ((g / div) << 8) | (b / div);
                }
            }
            bmp.setPixels(src, 0, w, 0, 0, w, h);
        }
    }

    /**
     * Luxury glass card with optional live frosted backdrop sampling (when Glass Blur ON)
     * and Sidra TV's exact diagonal gold hairline frame.
     */
    private static final class LuxuryGoldGlassCard extends LinearLayout {
        private final GlobeBackdropView backdrop;
        private final boolean blurOn;
        private final float radiusPx;
        private final float strokePx;
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Path clipPath = new Path();
        private final RectF rect = new RectF();
        private final int[] myLoc = new int[2];
        private final int[] bgLoc = new int[2];

        LuxuryGoldGlassCard(Context ctx, GlobeBackdropView backdrop, boolean blurOn) {
            super(ctx);
            this.backdrop = backdrop;
            this.blurOn = blurOn;
            this.radiusPx = SidraTokens.dp(ctx, 28);
            this.strokePx = Math.max(2f, SidraTokens.dp(ctx, 1.5f));
            setWillNotDraw(false);
        }

        @Override
        protected void onDraw(Canvas canvas) {
            int w = getWidth(), h = getHeight();
            if (w <= 0 || h <= 0) return;

            rect.set(0, 0, w, h);
            clipPath.reset();
            clipPath.addRoundRect(rect, radiusPx, radiusPx, Path.Direction.CW);

            canvas.save();
            canvas.clipPath(clipPath);

            // 1. Frosted blurred globe background when Glass Blur is enabled
            if (blurOn && backdrop != null) {
                Bitmap blur = backdrop.getBlurredBitmap();
                if (blur != null && !blur.isRecycled() && backdrop.getWidth() > 0 && backdrop.getHeight() > 0) {
                    getLocationInWindow(myLoc);
                    backdrop.getLocationInWindow(bgLoc);
                    float dx = bgLoc[0] - myLoc[0];
                    float dy = bgLoc[1] - myLoc[1];
                    canvas.drawBitmap(blur, null,
                        new RectF(dx, dy, dx + backdrop.getWidth(), dy + backdrop.getHeight()), null);
                }
            }

            // 2. Sidra dark glass tint (lighter when blurred so frost shines through)
            paint.setStyle(Paint.Style.FILL);
            paint.setShader(null);
            paint.setColor(blurOn ? 0x52123A42 : 0x7A123A42);
            canvas.drawRect(rect, paint);

            // 3. Soft upper specular sheen
            paint.setShader(new LinearGradient(0, 0, 0, h * 0.45f,
                new int[]{0x1FFFFFFF, 0x00FFFFFF}, null, Shader.TileMode.CLAMP));
            canvas.drawRect(0, 0, w, h * 0.45f, paint);
            paint.setShader(null);
            canvas.restore();

            // 4. Exact Sidra TV diagonal gold hairline border
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(strokePx);
            paint.setShader(new LinearGradient(0, 0, w, h,
                new int[]{(GOLD2 & 0xE6FFFFFF), tone(0x45), tone(0xB8)}, null, Shader.TileMode.CLAMP));
            float half = strokePx * 0.5f;
            canvas.drawRoundRect(half, half, w - half, h - half, radiusPx - half, radiusPx - half, paint);
            paint.setShader(null);
        }
    }
}
