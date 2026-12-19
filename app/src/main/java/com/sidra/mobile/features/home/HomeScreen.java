package com.sidra.mobile.features.home;

import android.app.Dialog;
import android.content.Context;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import com.sidra.mobile.app.AppController;
import com.sidra.mobile.designsystem.SidraSectionHeader;
import com.sidra.mobile.designsystem.buttons.SidraGlassButton;
import com.sidra.mobile.designsystem.controls.SidraSettingsRow;
import com.sidra.mobile.designsystem.dialogs.SidraBottomSheet;
import com.sidra.mobile.designsystem.glass.SidraGlassDrawable;
import com.sidra.mobile.designsystem.icons.SidraIcons;
import com.sidra.mobile.designsystem.motion.SidraMotion;
import com.sidra.mobile.designsystem.theme.SidraTheme;
import com.sidra.mobile.designsystem.tokens.SidraTokens;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.json.JSONArray;
import org.json.JSONObject;

/**
 * Smart Home Control Center V4:
 * - Editable custom TV name (saved directly to TV Prefs tv_name)
 * - Clean status summary without IP/hardware clutter (detailed diagnostics live in Device screen)
 * - Real active TV services status pills (Adhan, Adhkar, Cinema, Guest) — zero fake data
 * - Synced Mini Audio Player bar (Play/Pause + Stop) shown live whenever TV is playing
 * - Editable Favorite TV Apps strip (Add / Remove / Reorder favorites synced to TV fav) with REAL TV icons
 * - Refined 2x2 Bento customization grid
 */
public final class HomeScreen {
    public static View create(Context ctx, AppController app) {
        SidraTheme theme = app.theme();
        LinearLayout root = new LinearLayout(ctx);
        root.setOrientation(LinearLayout.VERTICAL);

        // 1. Live TV Control Center Hero Card
        LinearLayout hero = new LinearLayout(ctx);
        hero.setOrientation(LinearLayout.VERTICAL);
        int pad = SidraTokens.dp(ctx, 16);
        hero.setPadding(pad, pad, pad, pad);
        hero.setBackground(new SidraGlassDrawable(ctx, SidraGlassDrawable.Tier.ELEVATED, theme.accent(), SidraTokens.R_HERO));

        FrameLayout tvFrame = new FrameLayout(ctx);
        tvFrame.setClipToOutline(true);
        GradientDrawable frameBg = new GradientDrawable(
            GradientDrawable.Orientation.TL_BR, new int[]{0xFF194248, 0xFF0A1D22});
        frameBg.setCornerRadius(SidraTokens.dpf(ctx, 16));
        tvFrame.setBackground(frameBg);
        tvFrame.setOutlineProvider(new android.view.ViewOutlineProvider() {
            @Override public void getOutline(View view, android.graphics.Outline outline) {
                outline.setRoundRect(0, 0, view.getWidth(), view.getHeight(), SidraTokens.dpf(ctx, 16));
            }
        });

        ImageView backdropIv = new ImageView(ctx);
        backdropIv.setScaleType(ImageView.ScaleType.CENTER_CROP);
        tvFrame.addView(backdropIv, new FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));

        View scrim = new View(ctx);
        scrim.setBackground(new GradientDrawable(
            GradientDrawable.Orientation.TOP_BOTTOM, new int[]{0x3808191E, 0xD808191E}));
        tvFrame.addView(scrim, new FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));

        // Unified vertical flow inside tvFrame (WRAP_CONTENT + minHeight 142dp):
        // Guarantees ZERO overlap between Clock, Hijri Date, TV Name, Rename pill, and Next Prayer from 1.0x to 2.0x Font Scale!
        LinearLayout heroFlow = new LinearLayout(ctx);
        heroFlow.setOrientation(LinearLayout.VERTICAL);
        heroFlow.setMinimumHeight(SidraTokens.dp(ctx, 142));
        int fp = SidraTokens.dp(ctx, 14);
        heroFlow.setPadding(fp, SidraTokens.dp(ctx, 12), fp, SidraTokens.dp(ctx, 14));

        // Top row: Live TV Clock + Hijri Date aligned cleanly to start/end without colliding with title below
        LinearLayout topOverlay = new LinearLayout(ctx);
        topOverlay.setOrientation(LinearLayout.VERTICAL);
        topOverlay.setGravity(Gravity.TOP | Gravity.END);
        TextView liveClockTv = new TextView(ctx);
        liveClockTv.setText("");
        liveClockTv.setTextColor(SidraTokens.INK);
        liveClockTv.setTextSize(20f);
        liveClockTv.setTypeface(theme.bold());
        liveClockTv.setMaxLines(1);
        liveClockTv.setVisibility(View.GONE);
        topOverlay.addView(liveClockTv);
        TextView liveDateTv = new TextView(ctx);
        liveDateTv.setText("");
        liveDateTv.setTextColor(SidraTokens.INK_2);
        liveDateTv.setTextSize(11f);
        liveDateTv.setTypeface(theme.regular());
        liveDateTv.setMaxLines(1);
        liveDateTv.setEllipsize(android.text.TextUtils.TruncateAt.END);
        liveDateTv.setVisibility(View.GONE);
        topOverlay.addView(liveDateTv);
        LinearLayout.LayoutParams tolp = new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        tolp.bottomMargin = SidraTokens.dp(ctx, 12);
        heroFlow.addView(topOverlay, tolp);

        // Flexible spacer pushes TV name to bottom cleanly at 1.0x while keeping gap at 2.0x
        View flexGap = new View(ctx);
        heroFlow.addView(flexGap, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));

        LinearLayout nameRow = new LinearLayout(ctx);
        nameRow.setOrientation(LinearLayout.HORIZONTAL);
        nameRow.setGravity(Gravity.CENTER_VERTICAL);

        String savedFriendly = app.isConnected() ? app.prefs().getSavedTvName(app.currentIp()) : "";
        final String[] currentTvName = {!savedFriendly.isEmpty() ? savedFriendly : theme.t("تلفزيون سِدرة", "Sidra TV")};
        TextView tvTitle = new TextView(ctx);
        tvTitle.setText(currentTvName[0]);
        tvTitle.setTextColor(SidraTokens.INK);
        tvTitle.setTextSize(18.5f);
        tvTitle.setTypeface(theme.bold());
        tvTitle.setMaxLines(2);
        tvTitle.setEllipsize(android.text.TextUtils.TruncateAt.END);
        tvTitle.setTextAlignment(View.TEXT_ALIGNMENT_VIEW_START);
        LinearLayout.LayoutParams tvTlp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        tvTlp.setMarginEnd(SidraTokens.dp(ctx, 8));
        nameRow.addView(tvTitle, tvTlp);

        if (app.isConnected()) {
            // Compact edit icon button (pencil/sliders) instead of bulky text pill!
            FrameLayout editBtn = new FrameLayout(ctx);
            editBtn.setBackground(new SidraGlassDrawable(ctx, SidraGlassDrawable.Tier.ICON_BADGE, theme.accent(), 11));
            editBtn.setClickable(true);
            editBtn.setFocusable(true);
            editBtn.setContentDescription(theme.t("تعديل اسم التلفزيون", "Rename TV"));
            editBtn.addView(SidraIcons.view(ctx, "sliders_horizontal", 16, SidraTokens.INK),
                new FrameLayout.LayoutParams(SidraTokens.dp(ctx, 16), SidraTokens.dp(ctx, 16), Gravity.CENTER));
            editBtn.setOnClickListener(v -> openRenameSheet(ctx, app, currentTvName[0], newName -> {
                app.prefs().setSavedTvName(app.currentIp(), newName);
                currentTvName[0] = newName.isEmpty() ? theme.t("تلفزيون سِدرة", "Sidra TV") : newName;
                tvTitle.setText(currentTvName[0]);
            }));
            SidraMotion.attachPressScale(editBtn, theme);
            nameRow.addView(editBtn, new LinearLayout.LayoutParams(SidraTokens.dp(ctx, 34), SidraTokens.dp(ctx, 34)));
        }
        heroFlow.addView(nameRow, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));

        TextView tvSub = new TextView(ctx);
        tvSub.setText(app.isConnected()
            ? theme.t("متصل وجاهز للتحكم", "Connected & ready")
            : theme.t("وضع المعاينة فقط — غير متصل بالتلفزيون", "Preview only — not connected to TV"));
        tvSub.setTextColor(SidraTokens.INK_2);
        tvSub.setTextSize(12.5f);
        tvSub.setTypeface(theme.regular());
        tvSub.setMaxLines(2);
        tvSub.setEllipsize(android.text.TextUtils.TruncateAt.END);
        tvSub.setTextAlignment(View.TEXT_ALIGNMENT_VIEW_START);
        LinearLayout.LayoutParams tslp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        tslp.topMargin = SidraTokens.dp(ctx, 4);
        heroFlow.addView(tvSub, tslp);

        tvFrame.addView(heroFlow, new FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.WRAP_CONTENT));

        LinearLayout.LayoutParams flp = new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        flp.bottomMargin = SidraTokens.dp(ctx, 12);
        hero.addView(tvFrame, flp);

        // Live TV Services Pills Strip (real active states only)
        LinearLayout serviceStrip = new LinearLayout(ctx);
        serviceStrip.setOrientation(LinearLayout.HORIZONTAL);
        serviceStrip.setVisibility(View.GONE);
        LinearLayout.LayoutParams svlp = new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        svlp.bottomMargin = SidraTokens.dp(ctx, 12);
        hero.addView(serviceStrip, svlp);

        // Primary & Secondary CTAs (adaptive row on tablets >=600dp, clean stack on narrow phones)
        int screenDp = Math.round(ctx.getResources().getDisplayMetrics().widthPixels / ctx.getResources().getDisplayMetrics().density);
        SidraGlassButton btnCustomize = new SidraGlassButton(ctx, theme,
            theme.t("تخصيص الشاشة", "Customize Screen"), "sliders_horizontal", true);
        btnCustomize.setOnClickListener(v -> app.openStudio());

        SidraGlassButton btnDevices = new SidraGlassButton(ctx, theme,
            theme.t("الأجهزة وتبديل التلفزيون", "Devices & Switch TV"), "television", false);
        btnDevices.setOnClickListener(v -> app.openDiscovery());

        if (screenDp >= 600) {
            LinearLayout ctaRow = new LinearLayout(ctx);
            ctaRow.setOrientation(LinearLayout.HORIZONTAL);
            LinearLayout.LayoutParams clp1 = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1.35f);
            clp1.setMarginEnd(SidraTokens.dp(ctx, 10));
            ctaRow.addView(btnCustomize, clp1);
            ctaRow.addView(btnDevices, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
            hero.addView(ctaRow, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
        } else {
            LinearLayout.LayoutParams clp1 = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            clp1.bottomMargin = SidraTokens.dp(ctx, 10);
            hero.addView(btnCustomize, clp1);
            hero.addView(btnDevices, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
        }

        LinearLayout.LayoutParams hlp = new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        hlp.bottomMargin = SidraTokens.dp(ctx, 16);
        root.addView(hero, hlp);

        // 2. Synced Mini Audio Player Slot (shown ONLY when TV audio is active)
        LinearLayout nowPlayingSlot = new LinearLayout(ctx);
        nowPlayingSlot.setOrientation(LinearLayout.VERTICAL);
        root.addView(nowPlayingSlot, new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));

        // 3. Favorite TV Apps Strip (Editable Add/Remove/Reorder + REAL TV icons)
        LinearLayout appsSection = new LinearLayout(ctx);
        appsSection.setOrientation(LinearLayout.VERTICAL);
        root.addView(appsSection, new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));

        if (app.isConnected()) {
            app.assets().loadBackdrop(app.currentIp(), false, bmp -> {
                if (bmp != null) backdropIv.setImageBitmap(bmp);
            });

            Runnable refreshLive = new Runnable() {
                @Override public void run() {
                    app.api().homeLive(app.currentIp(), live -> {
                        if (live == null || !live.optBoolean("ok")) return;
                        String customName = live.optString("tv_name", "").trim();
                        if (!customName.isEmpty()) {
                            currentTvName[0] = customName;
                            app.prefs().setSavedTvName(app.currentIp(), customName);
                            tvTitle.setText(customName);
                        }
                        String clk = theme.isArabic()
                            ? live.optString("clock", "")
                            : live.optString("clock_en", live.optString("clock", ""));
                        if (!clk.isEmpty()) {
                            liveClockTv.setText(clk);
                            liveClockTv.setVisibility(View.VISIBLE);
                        }
                        String hj = theme.isArabic()
                            ? live.optString("hijri", "")
                            : live.optString("hijri_en", live.optString("hijri", ""));
                        if (!hj.isEmpty()) {
                            liveDateTv.setText(hj);
                            liveDateTv.setVisibility(View.VISIBLE);
                        }
                        String nextAr = live.optString("next_prayer_ar", "");
                        String nextEn = live.optString("next_prayer_en", "");
                        String nextT = theme.isArabic()
                            ? live.optString("next_prayer_time", "")
                            : live.optString("next_prayer_time_en", live.optString("next_prayer_time", ""));
                        String place = theme.isArabic()
                            ? live.optString("place_ar", live.optString("place", ""))
                            : live.optString("place_en", live.optString("place", ""));
                        if (!nextT.isEmpty()) {
                            tvSub.setText((place.isEmpty() ? "" : (place + " · "))
                                + (theme.isArabic() ? ("القادمة: " + nextAr + " " + nextT) : ("Next: " + nextEn + " " + nextT)));
                        }

                        // Real active TV services pills
                        JSONObject svc = live.optJSONObject("services");
                        serviceStrip.removeAllViews();
                        if (svc != null) {
                            List<String> pills = new ArrayList<>();
                            if (svc.optBoolean("adhan")) pills.add(theme.t("الأذان مفعل", "Adhan On"));
                            if (svc.optBoolean("adhkar")) pills.add(theme.t("الأذكار", "Adhkar"));
                            if (svc.optBoolean("cinema")) pills.add(theme.t("وضع السينما", "Cinema"));
                            if (svc.optBoolean("guest")) pills.add(theme.t("وضع الضيف", "Guest Mode"));
                            if (!pills.isEmpty()) {
                                serviceStrip.setVisibility(View.VISIBLE);
                                for (int i = 0; i < Math.min(pills.size(), 3); i++) {
                                    TextView pill = new TextView(ctx);
                                    pill.setText(pills.get(i));
                                    pill.setTextColor(SidraTokens.INK_2);
                                    pill.setTextSize(11f);
                                    pill.setTypeface(theme.semibold());
                                    pill.setPadding(SidraTokens.dp(ctx, 10), SidraTokens.dp(ctx, 4), SidraTokens.dp(ctx, 10), SidraTokens.dp(ctx, 4));
                                    pill.setBackground(new SidraGlassDrawable(ctx, SidraGlassDrawable.Tier.SURFACE, theme.accent(), SidraTokens.R_PILL));
                                    LinearLayout.LayoutParams plp = new LinearLayout.LayoutParams(
                                        LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
                                    if (i > 0) plp.setMarginStart(SidraTokens.dp(ctx, 8));
                                    serviceStrip.addView(pill, plp);
                                }
                            } else {
                                serviceStrip.setVisibility(View.GONE);
                            }
                        }

                        // Synced Mini Audio Player
                        JSONObject play = live.optJSONObject("playing");
                        nowPlayingSlot.removeAllViews();
                        if (play != null && play.optBoolean("active")) {
                            boolean paused = play.optBoolean("paused");
                            String title = play.optString("title", "");
                            View mini = buildMiniPlayer(ctx, app, theme,
                                title.isEmpty() ? theme.t("جاري التشغيل على التلفزيون", "Playing on TV") : title,
                                paused, this);
                            LinearLayout.LayoutParams nlp = new LinearLayout.LayoutParams(
                                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
                            nlp.bottomMargin = SidraTokens.dp(ctx, 14);
                            nowPlayingSlot.addView(mini, nlp);
                        }
                    });
                }
            };
            refreshLive.run();

            // Load TV Apps + Saved Favorites Order
            loadAppsStrip(ctx, app, theme, appsSection);
        }

        // 4. 2x2 Bento Customization Grid (Adaptive 2-Column Tablet Split when >= 780dp!)
        LinearLayout bentoSection = new LinearLayout(ctx);
        bentoSection.setOrientation(LinearLayout.VERTICAL);
        bentoSection.addView(SidraSectionHeader.create(ctx, theme, theme.t("أقسام التحكم والتخصيص", "Control & Customization"), screenDp >= 780));
        String[][] cards = {
            {"home_cfg", "squares_four", theme.t("الرئيسية والكروت", "Home & Cards"), theme.t("تخصيص شاشتك", "Customize layout")},
            {"scenes_cfg", "image", theme.t("الخلفيات والمشاهد", "Scenes & Photos"), theme.t("المشاهد والأجواء", "Scenes & moods")},
            {"saver_cfg", "waveform", theme.t("التوقف والأصوات", "Saver & Sounds"), theme.t("الأجواء الهادئة", "Calm ambience")},
            {"prayer_cfg", "moon_stars", theme.t("الصلاة والأذكار", "Prayer & Adhkar"), theme.t("المواقيت والتنبيهات", "Times & alerts")}
        };

        for (int r = 0; r < 2; r++) {
            LinearLayout row = new LinearLayout(ctx);
            row.setOrientation(LinearLayout.HORIZONTAL);
            for (int c = 0; c < 2; c++) {
                String[] item = cards[r * 2 + c];
                View card = buildBentoCard(ctx, theme, item[1], item[2], item[3], v -> app.openSub(item[0]));
                LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
                if (c == 1) clp.setMarginStart(SidraTokens.dp(ctx, 12));
                row.addView(card, clp);
            }
            LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            rlp.bottomMargin = SidraTokens.dp(ctx, 12);
            bentoSection.addView(row, rlp);
        }

        if (screenDp >= 780) {
            // Re-parent hero, nowPlaying, appsSection into Left column and bentoSection into Right column
            root.removeAllViews();
            LinearLayout split = new LinearLayout(ctx);
            split.setOrientation(LinearLayout.HORIZONTAL);
            LinearLayout leftCol = new LinearLayout(ctx);
            leftCol.setOrientation(LinearLayout.VERTICAL);
            leftCol.addView(hero, hlp);
            leftCol.addView(nowPlayingSlot, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
            leftCol.addView(appsSection, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
            LinearLayout.LayoutParams lColLp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1.1f);
            lColLp.setMarginEnd(SidraTokens.dp(ctx, 16));
            split.addView(leftCol, lColLp);
            split.addView(bentoSection, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
            root.addView(split, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
        } else {
            root.addView(bentoSection, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
        }

        return root;
    }

    private static View buildMiniPlayer(Context ctx, AppController app, SidraTheme theme, String title, boolean paused, Runnable onRefresh) {
        LinearLayout card = new LinearLayout(ctx);
        card.setOrientation(LinearLayout.HORIZONTAL);
        card.setGravity(Gravity.CENTER_VERTICAL);
        int hp = SidraTokens.dp(ctx, 14), vp = SidraTokens.dp(ctx, 12);
        card.setPaddingRelative(hp, vp, hp, vp);
        card.setBackground(new SidraGlassDrawable(ctx, SidraGlassDrawable.Tier.INTERACTIVE, theme.accent(), SidraTokens.R_CARD));

        FrameLayout badge = new FrameLayout(ctx);
        badge.setBackground(new SidraGlassDrawable(ctx, SidraGlassDrawable.Tier.ICON_BADGE, theme.accent(), 12));
        badge.addView(SidraIcons.view(ctx, "waveform", 20, theme.accent()),
            new FrameLayout.LayoutParams(SidraTokens.dp(ctx, 20), SidraTokens.dp(ctx, 20), Gravity.CENTER));
        LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(SidraTokens.dp(ctx, 40), SidraTokens.dp(ctx, 40));
        blp.setMarginEnd(SidraTokens.dp(ctx, 12));
        card.addView(badge, blp);

        LinearLayout col = new LinearLayout(ctx);
        col.setOrientation(LinearLayout.VERTICAL);
        TextView t = new TextView(ctx);
        t.setText(title);
        t.setTextColor(SidraTokens.INK);
        t.setTextSize(14f);
        t.setTypeface(theme.bold());
        t.setSingleLine(true);
        t.setTextAlignment(View.TEXT_ALIGNMENT_VIEW_START);
        col.addView(t);
        TextView s = new TextView(ctx);
        s.setText(paused ? theme.t("متوقف مؤقتًا على التلفزيون", "Paused on TV") : theme.t("قيد التشغيل الآن على التلفزيون", "Playing live on TV"));
        s.setTextColor(SidraTokens.INK_2);
        s.setTextSize(11.5f);
        s.setTypeface(theme.regular());
        s.setTextAlignment(View.TEXT_ALIGNMENT_VIEW_START);
        col.addView(s);
        card.addView(col, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        FrameLayout btnPlay = miniIconBtn(ctx, theme, paused ? "play_fill" : "pause_fill", v -> {
            try {
                app.saveDomain("quran", new JSONObject().put("action", "toggle_play"),
                    paused ? theme.t("استئناف التشغيل", "Resumed") : theme.t("إيقاف مؤقت", "Paused"), onRefresh);
            } catch (Exception ignored) {}
        });
        LinearLayout.LayoutParams plp = new LinearLayout.LayoutParams(SidraTokens.dp(ctx, 40), SidraTokens.dp(ctx, 40));
        plp.setMarginStart(SidraTokens.dp(ctx, 8));
        card.addView(btnPlay, plp);

        FrameLayout btnStop = miniIconBtn(ctx, theme, "stop_fill", v -> {
            try {
                app.saveDomain("quran", new JSONObject().put("action", "stop_all"),
                    theme.t("تم إيقاف التشغيل", "Stopped"), onRefresh);
            } catch (Exception ignored) {}
        });
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(SidraTokens.dp(ctx, 40), SidraTokens.dp(ctx, 40));
        slp.setMarginStart(SidraTokens.dp(ctx, 6));
        card.addView(btnStop, slp);
        return card;
    }

    private static FrameLayout miniIconBtn(Context ctx, SidraTheme theme, String icon, View.OnClickListener click) {
        FrameLayout f = new FrameLayout(ctx);
        f.setBackground(new SidraGlassDrawable(ctx, SidraGlassDrawable.Tier.SURFACE, theme.accent(), 12));
        f.setClickable(true);
        f.addView(SidraIcons.view(ctx, icon, 18, SidraTokens.INK),
            new FrameLayout.LayoutParams(SidraTokens.dp(ctx, 18), SidraTokens.dp(ctx, 18), Gravity.CENTER));
        f.setOnClickListener(click);
        SidraMotion.attachPressScale(f, theme);
        return f;
    }

    private static void openRenameSheet(Context ctx, AppController app, String currentName, java.util.function.Consumer<String> onSaved) {
        SidraTheme theme = app.theme();
        LinearLayout box = new LinearLayout(ctx);
        box.setOrientation(LinearLayout.VERTICAL);

        EditText et = new EditText(ctx);
        et.setText(currentName);
        et.setHint(theme.t("مثال: تلفزيون الصالة", "e.g., Living Room TV"));
        et.setTextColor(SidraTokens.INK);
        et.setHintTextColor(SidraTokens.INK_2);
        et.setTextSize(15f);
        et.setTypeface(theme.semibold());
        et.setSingleLine(true);
        int hp = SidraTokens.dp(ctx, 14), vp = SidraTokens.dp(ctx, 12);
        et.setPadding(hp, vp, hp, vp);
        et.setBackground(new SidraGlassDrawable(ctx, SidraGlassDrawable.Tier.SURFACE, theme.accent(), 14));
        LinearLayout.LayoutParams elp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        elp.bottomMargin = SidraTokens.dp(ctx, 12);
        box.addView(et, elp);

        final Dialog[] dlg = {null};
        SidraGlassButton save = new SidraGlassButton(ctx, theme, theme.t("حفظ الاسم", "Save TV Name"), "check", true);
        save.setOnClickListener(v -> {
            String nm = et.getText().toString().trim();
            try {
                app.saveDomain("home", new JSONObject().put("tv_name", nm),
                    theme.t("تم تحديث اسم التلفزيون", "TV name updated"), () -> {
                        if (onSaved != null) onSaved.accept(nm);
                        if (dlg[0] != null) dlg[0].dismiss();
                    });
            } catch (Exception ignored) {}
        });
        box.addView(save);
        dlg[0] = SidraBottomSheet.show(ctx, theme, theme.t("تعديل اسم التلفزيون", "Rename TV"), box);
    }

    private static void loadAppsStrip(Context ctx, AppController app, SidraTheme theme, LinearLayout appsSection) {
        app.api().getApps(app.currentIp(), r -> {
            JSONArray items = r != null ? r.optJSONArray("items") : null;
            if (items == null || items.length() == 0) return;
            Map<String, String> allMap = new LinkedHashMap<>();
            for (int i = 0; i < items.length(); i++) {
                JSONObject it = items.optJSONObject(i);
                if (it != null && !it.optString("p", "").isEmpty()) {
                    allMap.put(it.optString("p"), it.optString("n", it.optString("p")));
                }
            }
            app.fetchDomain("home", hd -> {
                List<String> favList = new ArrayList<>();
                String favCsv = hd != null ? hd.optString("fav", "") : "";
                if (!favCsv.isEmpty()) {
                    for (String p : favCsv.split(",")) {
                        String t = p.trim();
                        if (!t.isEmpty() && allMap.containsKey(t) && !favList.contains(t)) favList.add(t);
                    }
                }
                List<String> shown = new ArrayList<>(favList);
                if (shown.isEmpty()) {
                    for (String p : allMap.keySet()) {
                        shown.add(p);
                        if (shown.size() >= 10) break;
                    }
                }
                renderAppsStrip(ctx, app, theme, appsSection, allMap, favList, shown);
            });
        });
    }

    private static void renderAppsStrip(Context ctx, AppController app, SidraTheme theme, LinearLayout appsSection,
                                        Map<String, String> allMap, List<String> favList, List<String> shown) {
        appsSection.removeAllViews();
        LinearLayout head = new LinearLayout(ctx);
        head.setOrientation(LinearLayout.HORIZONTAL);
        head.setGravity(Gravity.CENTER_VERTICAL);
        TextView title = new TextView(ctx);
        title.setText(theme.t("تطبيقات التلفزيون المفضلة", "Favorite TV Apps"));
        title.setTextColor(SidraTokens.INK_2);
        title.setTextSize(13.5f);
        title.setTypeface(theme.bold());
        title.setTextAlignment(View.TEXT_ALIGNMENT_VIEW_START);
        head.addView(title, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        TextView manage = new TextView(ctx);
        manage.setText(theme.t("ترتيب وتعديل", "Manage"));
        manage.setTextColor(theme.accent());
        manage.setTextSize(12f);
        manage.setTypeface(theme.semibold());
        manage.setPadding(SidraTokens.dp(ctx, 10), SidraTokens.dp(ctx, 4), SidraTokens.dp(ctx, 10), SidraTokens.dp(ctx, 4));
        manage.setBackground(new SidraGlassDrawable(ctx, SidraGlassDrawable.Tier.SURFACE, theme.accent(), SidraTokens.R_PILL));
        manage.setOnClickListener(v -> openFavoritesManager(ctx, app, theme, allMap, new ArrayList<>(favList), () -> loadAppsStrip(ctx, app, theme, appsSection)));
        SidraMotion.attachPressScale(manage, theme);
        head.addView(manage);

        LinearLayout.LayoutParams hlp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        hlp.bottomMargin = SidraTokens.dp(ctx, 10);
        appsSection.addView(head, hlp);

        HorizontalScrollView hsv = new HorizontalScrollView(ctx);
        hsv.setHorizontalScrollBarEnabled(false);
        LinearLayout strip = new LinearLayout(ctx);
        strip.setOrientation(LinearLayout.HORIZONTAL);
        for (int i = 0; i < shown.size(); i++) {
            String pkg = shown.get(i);
            String name = allMap.get(pkg);
            View tile = buildAppTile(ctx, app, theme, name != null ? name : pkg, pkg);
            LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(SidraTokens.dp(ctx, 82), LinearLayout.LayoutParams.WRAP_CONTENT);
            if (i > 0) tlp.setMarginStart(SidraTokens.dp(ctx, 8));
            strip.addView(tile, tlp);
        }
        hsv.addView(strip);
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        slp.bottomMargin = SidraTokens.dp(ctx, 18);
        appsSection.addView(hsv, slp);
    }

    private static void openFavoritesManager(Context ctx, AppController app, SidraTheme theme,
                                             Map<String, String> allMap, List<String> favs, Runnable onChanged) {
        LinearLayout box = new LinearLayout(ctx);
        box.setOrientation(LinearLayout.VERTICAL);
        final Dialog[] dlg = {null};
        final Runnable[] rebuild = {null};
        rebuild[0] = () -> {
            box.removeAllViews();
            if (!favs.isEmpty()) {
                box.addView(SidraSectionHeader.create(ctx, theme, theme.t("المفضلة الحالية (الترتيب)", "Current Favorites (Order)"), true));
                for (int i = 0; i < favs.size(); i++) {
                    final int idx = i;
                    String pkg = favs.get(i);
                    String nm = allMap.get(pkg);
                    LinearLayout row = new LinearLayout(ctx);
                    row.setOrientation(LinearLayout.HORIZONTAL);
                    row.setGravity(Gravity.CENTER_VERTICAL);
                    int p = SidraTokens.dp(ctx, 12);
                    row.setPaddingRelative(p, p, p, p);
                    row.setBackground(new SidraGlassDrawable(ctx, SidraGlassDrawable.Tier.SURFACE, theme.accent(), 14));
                    TextView tv = new TextView(ctx);
                    tv.setText(nm != null ? nm : pkg);
                    tv.setTextColor(SidraTokens.INK);
                    tv.setTextSize(13.5f);
                    tv.setTypeface(theme.semibold());
                    tv.setTextAlignment(View.TEXT_ALIGNMENT_VIEW_START);
                    row.addView(tv, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
                    if (idx > 0) {
                        row.addView(miniIconBtn(ctx, theme, "caret_up", v -> { Collections.swap(favs, idx, idx - 1); rebuild[0].run(); }));
                    }
                    if (idx < favs.size() - 1) {
                        FrameLayout dn = miniIconBtn(ctx, theme, "caret_down", v -> { Collections.swap(favs, idx, idx + 1); rebuild[0].run(); });
                        LinearLayout.LayoutParams dlp = new LinearLayout.LayoutParams(SidraTokens.dp(ctx, 36), SidraTokens.dp(ctx, 36));
                        dlp.setMarginStart(SidraTokens.dp(ctx, 6));
                        row.addView(dn, dlp);
                    }
                    FrameLayout del = miniIconBtn(ctx, theme, "x", v -> { favs.remove(idx); rebuild[0].run(); });
                    LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(SidraTokens.dp(ctx, 36), SidraTokens.dp(ctx, 36));
                    rlp.setMarginStart(SidraTokens.dp(ctx, 6));
                    row.addView(del, rlp);
                    LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
                    clp.bottomMargin = SidraTokens.dp(ctx, 8);
                    box.addView(row, clp);
                }
            }
            box.addView(SidraSectionHeader.create(ctx, theme, theme.t("إضافة تطبيق للمفضلة", "Add App to Favorites"), false));
            for (Map.Entry<String, String> e : allMap.entrySet()) {
                if (favs.contains(e.getKey())) continue;
                SidraSettingsRow r = SidraSettingsRow.action(ctx, theme, "squares_four", e.getValue(), "", theme.t("إضافة", "Add"), v -> {
                    favs.add(e.getKey());
                    rebuild[0].run();
                });
                LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
                clp.bottomMargin = SidraTokens.dp(ctx, 8);
                box.addView(r, clp);
            }
            SidraGlassButton save = new SidraGlassButton(ctx, theme, theme.t("حفظ ترتيب المفضلة", "Save Favorites"), "check", true);
            save.setOnClickListener(v -> {
                StringBuilder csv = new StringBuilder();
                for (int i = 0; i < favs.size(); i++) {
                    if (i > 0) csv.append(',');
                    csv.append(favs.get(i));
                }
                try {
                    app.saveDomain("home", new JSONObject().put("fav", csv.toString()),
                        theme.t("تم حفظ تطبيقات المفضلة", "Favorites saved"), () -> {
                            if (dlg[0] != null) dlg[0].dismiss();
                            if (onChanged != null) onChanged.run();
                        });
                } catch (Exception ignored) {}
            });
            LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            slp.topMargin = SidraTokens.dp(ctx, 8);
            box.addView(save, slp);
        };
        rebuild[0].run();
        dlg[0] = SidraBottomSheet.show(ctx, theme, theme.t("إدارة التطبيقات المفضلة", "Manage Favorite Apps"), box);
    }

    private static View buildAppTile(Context ctx, AppController app, SidraTheme theme, String name, String pkg) {
        LinearLayout tile = new LinearLayout(ctx);
        tile.setOrientation(LinearLayout.VERTICAL);
        tile.setGravity(Gravity.CENTER_HORIZONTAL);
        tile.setClickable(true);

        FrameLayout box = new FrameLayout(ctx);
        box.setBackground(new SidraGlassDrawable(ctx, SidraGlassDrawable.Tier.ICON_BADGE, theme.accent(), 16));
        int boxSz = SidraTokens.dp(ctx, 56);

        ImageView iv = new ImageView(ctx);
        iv.setScaleType(ImageView.ScaleType.FIT_CENTER);
        iv.setImageDrawable(SidraIcons.get(ctx, "squares_four", theme.accent()));
        int pad = SidraTokens.dp(ctx, 10);
        iv.setPadding(pad, pad, pad, pad);
        box.addView(iv, new FrameLayout.LayoutParams(boxSz, boxSz, Gravity.CENTER));

        app.assets().loadAppIcon(app.currentIp(), pkg, bmp -> {
            if (bmp != null) {
                iv.setPadding(SidraTokens.dp(ctx, 7), SidraTokens.dp(ctx, 7), SidraTokens.dp(ctx, 7), SidraTokens.dp(ctx, 7));
                iv.setImageBitmap(bmp);
            }
        });

        LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(boxSz, boxSz);
        blp.bottomMargin = SidraTokens.dp(ctx, 6);
        tile.addView(box, blp);

        TextView tv = new TextView(ctx);
        tv.setText(name);
        tv.setTextColor(SidraTokens.INK_2);
        tv.setTextSize(11.5f);
        tv.setTypeface(theme.semibold());
        tv.setGravity(Gravity.CENTER);
        tv.setMaxLines(2);
        tv.setEllipsize(android.text.TextUtils.TruncateAt.END);
        tile.addView(tv, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));

        tile.setOnClickListener(v -> app.api().launchApp(app.currentIp(), pkg, r -> {
            boolean ok = r != null && !r.optBoolean("offline") && !r.optBoolean("auth") && r.optBoolean("ok", true);
            app.toast(ok ? theme.t("تم فتح ", "Launched ") + name : theme.t("تعذّر فتح التطبيق", "Could not launch app"));
        }));
        SidraMotion.attachPressScale(tile, theme);
        return tile;
    }

    private static View buildBentoCard(Context ctx, SidraTheme theme, String iconName, String title, String sub, View.OnClickListener click) {
        LinearLayout card = new LinearLayout(ctx);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setGravity(Gravity.START);
        int pad = SidraTokens.dp(ctx, 16);
        card.setPadding(pad, pad, pad, pad);
        card.setMinimumHeight(SidraTokens.dp(ctx, 118));
        card.setClickable(true);
        card.setBackground(new SidraGlassDrawable(ctx, SidraGlassDrawable.Tier.SURFACE, theme.accent(), SidraTokens.R_CARD));

        FrameLayout badge = new FrameLayout(ctx);
        badge.setBackground(new SidraGlassDrawable(ctx, SidraGlassDrawable.Tier.ICON_BADGE, theme.accent(), 12));
        ImageView iv = new ImageView(ctx);
        int isz = SidraTokens.dp(ctx, 21);
        iv.setImageDrawable(SidraIcons.get(ctx, iconName, theme.accent()));
        badge.addView(iv, new FrameLayout.LayoutParams(isz, isz, Gravity.CENTER));
        LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(SidraTokens.dp(ctx, 40), SidraTokens.dp(ctx, 40));
        blp.bottomMargin = SidraTokens.dp(ctx, 14);
        card.addView(badge, blp);

        TextView t = new TextView(ctx);
        t.setText(title);
        t.setTextColor(SidraTokens.INK);
        t.setTextSize(15f);
        t.setTypeface(theme.bold());
        t.setTextAlignment(View.TEXT_ALIGNMENT_VIEW_START);
        card.addView(t);

        TextView s = new TextView(ctx);
        s.setText(sub);
        s.setTextColor(SidraTokens.INK_2);
        s.setTextSize(12f);
        s.setTypeface(theme.regular());
        s.setTextAlignment(View.TEXT_ALIGNMENT_VIEW_START);
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        slp.topMargin = SidraTokens.dp(ctx, 3);
        card.addView(s, slp);

        card.setOnClickListener(click);
        SidraMotion.attachPressScale(card, theme);
        return card;
    }
}
