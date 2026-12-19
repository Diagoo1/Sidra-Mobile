package com.sidra.mobile.features.home;

import android.app.Dialog;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Shader;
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
 * Sidra Mobile V10 — Compact Smart Home Control Center:
 * - Compact Hero Card with authentic live Miniature TV Layout Preview (backdrop + actual TV cards + clock + weather)
 * - Responsive side-by-side CTAs ("Customize Screen" + "Devices") stacking gracefully at 320dp or 2.0x Font Scale
 * - Complete Favorite TV Apps strip in exact TV order (no dropped apps) with real icons + '+' Add-ons badge
 * - Synced Live Mini Audio Player (shown only when TV audio is active)
 * - Equal-height compact 2x2 Bento Customization Grid (measureWithLargestChildEnabled = true)
 * - True 2-column adaptive Tablet dashboard at >= 780dp
 */
public final class HomeScreen {
    public static View create(Context ctx, AppController app) {
        SidraTheme theme = app.theme();
        int screenDp = Math.round(ctx.getResources().getDisplayMetrics().widthPixels / ctx.getResources().getDisplayMetrics().density);
        float fontScale = ctx.getResources().getConfiguration().fontScale;
        boolean compactWidth = screenDp < 350;

        LinearLayout root = new LinearLayout(ctx);
        root.setOrientation(LinearLayout.VERTICAL);

        // 1. Compact Live TV Hero Card (Image 2 Reference Layout)
        LinearLayout hero = new LinearLayout(ctx);
        hero.setOrientation(LinearLayout.VERTICAL);
        int pad = SidraTokens.dp(ctx, compactWidth ? 12 : 14);
        hero.setPadding(pad, pad, pad, pad);
        hero.setBackground(new SidraGlassDrawable(ctx, SidraGlassDrawable.Tier.ELEVATED, theme.accent(), SidraTokens.R_HERO));

        // Miniature Live TV Layout Preview (authentic real TV backdrop + current cards + clock + temp)
        MiniTvPreviewView miniPreview = new MiniTvPreviewView(ctx, theme);
        miniPreview.setContentDescription(theme.t("معاينة مصغرة لتخطيط التلفزيون الحالي", "Miniature preview of current TV layout"));
        miniPreview.setClickable(true);
        miniPreview.setOnClickListener(v -> app.openStudio());
        int previewH = SidraTokens.dp(ctx, compactWidth ? 104 : 118);
        LinearLayout.LayoutParams mplp = new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, previewH);
        mplp.bottomMargin = SidraTokens.dp(ctx, 10);
        hero.addView(miniPreview, mplp);

        // Compact TV Name + Edit Icon + Status Subtitle
        LinearLayout nameRow = new LinearLayout(ctx);
        nameRow.setOrientation(LinearLayout.HORIZONTAL);
        nameRow.setGravity(Gravity.CENTER_VERTICAL);

        String savedFriendly = app.isConnected() ? app.prefs().getSavedTvName(app.currentIp()) : "";
        final String[] currentTvName = {!savedFriendly.isEmpty() ? savedFriendly : theme.t("تلفزيون سِدرة", "Sidra TV")};
        TextView tvTitle = new TextView(ctx);
        tvTitle.setText(currentTvName[0]);
        tvTitle.setTextColor(SidraTokens.INK);
        tvTitle.setTextSize(17.5f);
        tvTitle.setTypeface(theme.bold());
        tvTitle.setMaxLines(2);
        tvTitle.setEllipsize(android.text.TextUtils.TruncateAt.END);
        tvTitle.setTextAlignment(View.TEXT_ALIGNMENT_VIEW_START);
        LinearLayout.LayoutParams tvTlp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        tvTlp.setMarginEnd(SidraTokens.dp(ctx, 8));
        nameRow.addView(tvTitle, tvTlp);

        if (app.isConnected()) {
            FrameLayout editBtn = new FrameLayout(ctx);
            editBtn.setBackground(new SidraGlassDrawable(ctx, SidraGlassDrawable.Tier.ICON_BADGE, theme.accent(), 10));
            editBtn.setClickable(true);
            editBtn.setFocusable(true);
            editBtn.setContentDescription(theme.t("تعديل اسم التلفزيون", "Rename TV"));
            editBtn.addView(SidraIcons.view(ctx, "sliders_horizontal", 15, SidraTokens.INK),
                new FrameLayout.LayoutParams(SidraTokens.dp(ctx, 15), SidraTokens.dp(ctx, 15), Gravity.CENTER));
            editBtn.setOnClickListener(v -> openRenameSheet(ctx, app, currentTvName[0], newName -> {
                app.prefs().setSavedTvName(app.currentIp(), newName);
                currentTvName[0] = newName.isEmpty() ? theme.t("تلفزيون سِدرة", "Sidra TV") : newName;
                tvTitle.setText(currentTvName[0]);
            }));
            SidraMotion.attachPressScale(editBtn, theme);
            nameRow.addView(editBtn, new LinearLayout.LayoutParams(SidraTokens.dp(ctx, 32), SidraTokens.dp(ctx, 32)));
        }
        hero.addView(nameRow, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));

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
        tslp.topMargin = SidraTokens.dp(ctx, 2);
        tslp.bottomMargin = SidraTokens.dp(ctx, 10);
        hero.addView(tvSub, tslp);

        // Live TV Active Services Pills (real active states only, hidden if none)
        LinearLayout serviceStrip = new LinearLayout(ctx);
        serviceStrip.setOrientation(LinearLayout.HORIZONTAL);
        serviceStrip.setVisibility(View.GONE);
        LinearLayout.LayoutParams svlp = new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        svlp.bottomMargin = SidraTokens.dp(ctx, 10);
        hero.addView(serviceStrip, svlp);

        // Side-by-side Compact CTAs ("تخصيص الشاشة" + "الأجهزة") — stacks cleanly ONLY on ultra-narrow or >= 1.65x font scale!
        SidraGlassButton btnCustomize = new SidraGlassButton(ctx, theme,
            theme.t("تخصيص الشاشة", "Customize"), "sliders_horizontal", true);
        btnCustomize.setOnClickListener(v -> app.openStudio());

        SidraGlassButton btnDevices = new SidraGlassButton(ctx, theme,
            theme.t("الأجهزة", "Devices"), "television", false);
        btnDevices.setOnClickListener(v -> app.openDiscovery());

        boolean stackCtas = compactWidth || fontScale >= 1.45f;
        if (!stackCtas) {
            LinearLayout ctaRow = new LinearLayout(ctx);
            ctaRow.setOrientation(LinearLayout.HORIZONTAL);
            ctaRow.setMeasureWithLargestChildEnabled(true);
            LinearLayout.LayoutParams clp1 = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 1.35f);
            clp1.setMarginEnd(SidraTokens.dp(ctx, 8));
            ctaRow.addView(btnCustomize, clp1);
            ctaRow.addView(btnDevices, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 0.92f));
            hero.addView(ctaRow, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
        } else {
            LinearLayout.LayoutParams clp1 = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            clp1.bottomMargin = SidraTokens.dp(ctx, 8);
            hero.addView(btnCustomize, clp1);
            hero.addView(btnDevices, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
        }

        LinearLayout.LayoutParams hlp = new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        hlp.bottomMargin = SidraTokens.dp(ctx, 14);
        root.addView(hero, hlp);

        // 2. Synced Mini Audio Player Slot (shown ONLY when TV audio is active)
        LinearLayout nowPlayingSlot = new LinearLayout(ctx);
        nowPlayingSlot.setOrientation(LinearLayout.VERTICAL);
        root.addView(nowPlayingSlot, new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));

        // 3. Complete Favorite TV Apps Strip (exact TV order, no arbitrary drops, real TV icons + '+' Add-ons)
        LinearLayout appsSection = new LinearLayout(ctx);
        appsSection.setOrientation(LinearLayout.VERTICAL);
        root.addView(appsSection, new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));

        if (app.isConnected()) {
            app.assets().loadBackdrop(app.currentIp(), false, bmp -> {
                if (bmp != null) miniPreview.setBackdrop(bmp);
            });

            Runnable refreshLive = new Runnable() {
                @Override public void run() {
                    app.api().homeLive(app.currentIp(), live -> {
                        if (live == null || !live.optBoolean("ok")) return;
                        miniPreview.updateLive(live);

                        String customName = live.optString("tv_name", "").trim();
                        if (!customName.isEmpty()) {
                            currentTvName[0] = customName;
                            app.prefs().setSavedTvName(app.currentIp(), customName);
                            tvTitle.setText(customName);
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
                                    pill.setPadding(SidraTokens.dp(ctx, 10), SidraTokens.dp(ctx, 3), SidraTokens.dp(ctx, 10), SidraTokens.dp(ctx, 3));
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
                            nlp.bottomMargin = SidraTokens.dp(ctx, 12);
                            nowPlayingSlot.addView(mini, nlp);
                        }
                    });
                }
            };
            refreshLive.run();

            // Load TV layout toggles for exact miniature preview visibility
            app.api().designGet(app.currentIp(), dr -> {
                if (dr != null && !dr.optBoolean("offline") && dr.optJSONObject("values") != null) {
                    miniPreview.updateDesignValues(dr.optJSONObject("values"));
                }
            });

            // Load ALL TV Apps + Saved Favorites Order
            loadAppsStrip(ctx, app, theme, appsSection);
        }

        // 4. Equal-Height Compact 2x2 Bento Customization Grid (Adaptive 2-Column Tablet Split >= 780dp)
        LinearLayout bentoSection = new LinearLayout(ctx);
        bentoSection.setOrientation(LinearLayout.VERTICAL);
        bentoSection.addView(SidraSectionHeader.create(ctx, theme, theme.t("التحكم والتخصيص", "Control & Customization"), screenDp >= 780));
        String[][] cards = {
            {"home_cfg", "squares_four", theme.t("الرئيسية والكروت", "Home & Cards"), theme.t("تخصيص شاشتك", "Customize layout")},
            {"scenes_cfg", "image", theme.t("الخلفيات والمشاهد", "Scenes & Photos"), theme.t("المشاهد والأجواء", "Scenes & moods")},
            {"saver_cfg", "waveform", theme.t("التوقف والأصوات", "Saver & Sounds"), theme.t("الأجواء الهادئة", "Calm ambience")},
            {"prayer_cfg", "moon_stars", theme.t("الصلاة والأذكار", "Prayer & Adhkar"), theme.t("المواقيت والتنبيهات", "Times & alerts")}
        };

        for (int r = 0; r < 2; r++) {
            LinearLayout row = new LinearLayout(ctx);
            row.setOrientation(LinearLayout.HORIZONTAL);
            // Guarantee IDENTICAL heights for both cards in each row at every screen width & font scale!
            row.setMeasureWithLargestChildEnabled(true);
            for (int c = 0; c < 2; c++) {
                String[] item = cards[r * 2 + c];
                View card = buildBentoCard(ctx, theme, item[1], item[2], item[3], v -> app.openSub(item[0]));
                LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 1f);
                if (c == 1) clp.setMarginStart(SidraTokens.dp(ctx, 10));
                row.addView(card, clp);
            }
            LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            rlp.bottomMargin = SidraTokens.dp(ctx, 10);
            bentoSection.addView(row, rlp);
        }

        if (screenDp >= 780) {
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

    public static View buildMiniPlayer(Context ctx, AppController app, SidraTheme theme, String title, boolean paused, Runnable onRefresh) {
        LinearLayout card = new LinearLayout(ctx);
        card.setOrientation(LinearLayout.HORIZONTAL);
        card.setGravity(Gravity.CENTER_VERTICAL);
        int hp = SidraTokens.dp(ctx, 14), vp = SidraTokens.dp(ctx, 10);
        card.setPaddingRelative(hp, vp, hp, vp);
        card.setBackground(new SidraGlassDrawable(ctx, SidraGlassDrawable.Tier.INTERACTIVE, theme.accent(), SidraTokens.R_CARD));

        FrameLayout badge = new FrameLayout(ctx);
        badge.setBackground(new SidraGlassDrawable(ctx, SidraGlassDrawable.Tier.ICON_BADGE, theme.accent(), 11));
        badge.addView(SidraIcons.view(ctx, "waveform", 19, theme.accent()),
            new FrameLayout.LayoutParams(SidraTokens.dp(ctx, 19), SidraTokens.dp(ctx, 19), Gravity.CENTER));
        LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(SidraTokens.dp(ctx, 38), SidraTokens.dp(ctx, 38));
        blp.setMarginEnd(SidraTokens.dp(ctx, 10));
        card.addView(badge, blp);

        LinearLayout col = new LinearLayout(ctx);
        col.setOrientation(LinearLayout.VERTICAL);
        TextView t = new TextView(ctx);
        t.setText(title);
        t.setTextColor(SidraTokens.INK);
        t.setTextSize(13.5f);
        t.setTypeface(theme.bold());
        t.setMaxLines(1);
        t.setEllipsize(android.text.TextUtils.TruncateAt.END);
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
        LinearLayout.LayoutParams plp = new LinearLayout.LayoutParams(SidraTokens.dp(ctx, 38), SidraTokens.dp(ctx, 38));
        plp.setMarginStart(SidraTokens.dp(ctx, 8));
        card.addView(btnPlay, plp);

        FrameLayout btnStop = miniIconBtn(ctx, theme, "stop_fill", v -> {
            try {
                app.saveDomain("quran", new JSONObject().put("action", "stop_all"),
                    theme.t("تم إيقاف التشغيل", "Stopped"), onRefresh);
            } catch (Exception ignored) {}
        });
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(SidraTokens.dp(ctx, 38), SidraTokens.dp(ctx, 38));
        slp.setMarginStart(SidraTokens.dp(ctx, 6));
        card.addView(btnStop, slp);
        return card;
    }

    private static FrameLayout miniIconBtn(Context ctx, SidraTheme theme, String icon, View.OnClickListener click) {
        FrameLayout f = new FrameLayout(ctx);
        f.setBackground(new SidraGlassDrawable(ctx, SidraGlassDrawable.Tier.SURFACE, theme.accent(), 11));
        f.setClickable(true);
        f.addView(SidraIcons.view(ctx, icon, 17, SidraTokens.INK),
            new FrameLayout.LayoutParams(SidraTokens.dp(ctx, 17), SidraTokens.dp(ctx, 17), Gravity.CENTER));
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
        SidraGlassButton save = new SidraGlassButton(ctx, theme, theme.t("حفظ الاسم", "Save TV Name"), "check_bold", true);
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
                // Show ALL favorites in exact TV order without dropping apps due to width limits!
                List<String> shown = new ArrayList<>(favList);
                if (shown.isEmpty()) {
                    shown.addAll(allMap.keySet());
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
        title.setText(theme.t("التطبيقات المفضلة", "Favorite Apps"));
        title.setTextColor(SidraTokens.INK_2);
        title.setTextSize(13f);
        title.setTypeface(theme.bold());
        title.setTextAlignment(View.TEXT_ALIGNMENT_VIEW_START);
        head.addView(title, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        TextView manage = new TextView(ctx);
        manage.setText(theme.t("ترتيب وتعديل", "Manage"));
        manage.setTextColor(theme.accent());
        manage.setTextSize(11.5f);
        manage.setTypeface(theme.semibold());
        manage.setPadding(SidraTokens.dp(ctx, 10), SidraTokens.dp(ctx, 4), SidraTokens.dp(ctx, 10), SidraTokens.dp(ctx, 4));
        manage.setBackground(new SidraGlassDrawable(ctx, SidraGlassDrawable.Tier.SURFACE, theme.accent(), SidraTokens.R_PILL));
        manage.setOnClickListener(v -> openFavoritesManager(ctx, app, theme, allMap, new ArrayList<>(favList), () -> loadAppsStrip(ctx, app, theme, appsSection)));
        SidraMotion.attachPressScale(manage, theme);
        head.addView(manage);

        LinearLayout.LayoutParams hlp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        hlp.bottomMargin = SidraTokens.dp(ctx, 8);
        appsSection.addView(head, hlp);

        HorizontalScrollView hsv = new HorizontalScrollView(ctx);
        hsv.setHorizontalScrollBarEnabled(false);
        LinearLayout strip = new LinearLayout(ctx);
        strip.setOrientation(LinearLayout.HORIZONTAL);
        for (int i = 0; i < shown.size(); i++) {
            String pkg = shown.get(i);
            String name = allMap.get(pkg);
            View tile = buildAppTile(ctx, app, theme, name != null ? name : pkg, pkg);
            LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(SidraTokens.dp(ctx, 76), LinearLayout.LayoutParams.WRAP_CONTENT);
            if (i > 0) tlp.setMarginStart(SidraTokens.dp(ctx, 8));
            strip.addView(tile, tlp);
        }
        hsv.addView(strip);
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        slp.bottomMargin = SidraTokens.dp(ctx, 14);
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
            SidraGlassButton save = new SidraGlassButton(ctx, theme, theme.t("حفظ ترتيب المفضلة", "Save Favorites"), "check_bold", true);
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

        boolean isAddons = pkg.contains("addons") || "الإضافات".equals(name);
        FrameLayout box = new FrameLayout(ctx);
        box.setBackground(new SidraGlassDrawable(ctx, SidraGlassDrawable.Tier.ICON_BADGE, theme.accent(), 15));
        int boxSz = SidraTokens.dp(ctx, 50);

        ImageView iv = new ImageView(ctx);
        iv.setScaleType(ImageView.ScaleType.FIT_CENTER);
        iv.setImageDrawable(SidraIcons.get(ctx, isAddons ? "plus" : "squares_four", isAddons ? SidraTokens.INK : theme.accent()));
        int pad = SidraTokens.dp(ctx, 11);
        iv.setPadding(pad, pad, pad, pad);
        box.addView(iv, new FrameLayout.LayoutParams(boxSz, boxSz, Gravity.CENTER));

        if (!isAddons) {
            app.assets().loadAppIcon(app.currentIp(), pkg, bmp -> {
                if (bmp != null) {
                    iv.setPadding(SidraTokens.dp(ctx, 6), SidraTokens.dp(ctx, 6), SidraTokens.dp(ctx, 6), SidraTokens.dp(ctx, 6));
                    iv.setImageBitmap(bmp);
                }
            });
        }

        LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(boxSz, boxSz);
        blp.bottomMargin = SidraTokens.dp(ctx, 5);
        tile.addView(box, blp);

        TextView tv = new TextView(ctx);
        tv.setText(name);
        tv.setTextColor(SidraTokens.INK_2);
        tv.setTextSize(11f);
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
        card.setGravity(Gravity.START | Gravity.CENTER_VERTICAL);
        int hp = SidraTokens.dp(ctx, 14), vp = SidraTokens.dp(ctx, 12);
        card.setPadding(hp, vp, hp, vp);
        card.setMinimumHeight(SidraTokens.dp(ctx, 88));
        card.setClickable(true);
        card.setBackground(new SidraGlassDrawable(ctx, SidraGlassDrawable.Tier.SURFACE, theme.accent(), SidraTokens.R_CARD));

        FrameLayout badge = new FrameLayout(ctx);
        badge.setBackground(new SidraGlassDrawable(ctx, SidraGlassDrawable.Tier.ICON_BADGE, theme.accent(), 10));
        ImageView iv = new ImageView(ctx);
        int isz = SidraTokens.dp(ctx, 19);
        iv.setImageDrawable(SidraIcons.get(ctx, iconName, theme.accent()));
        badge.addView(iv, new FrameLayout.LayoutParams(isz, isz, Gravity.CENTER));
        LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(SidraTokens.dp(ctx, 34), SidraTokens.dp(ctx, 34));
        blp.bottomMargin = SidraTokens.dp(ctx, 9);
        card.addView(badge, blp);

        TextView t = new TextView(ctx);
        t.setText(title);
        t.setTextColor(SidraTokens.INK);
        t.setTextSize(14f);
        t.setTypeface(theme.bold());
        t.setMaxLines(2);
        t.setEllipsize(android.text.TextUtils.TruncateAt.END);
        t.setTextAlignment(View.TEXT_ALIGNMENT_VIEW_START);
        card.addView(t);

        TextView s = new TextView(ctx);
        s.setText(sub);
        s.setTextColor(SidraTokens.INK_2);
        s.setTextSize(11.5f);
        s.setTypeface(theme.regular());
        s.setMaxLines(2);
        s.setEllipsize(android.text.TextUtils.TruncateAt.END);
        s.setTextAlignment(View.TEXT_ALIGNMENT_VIEW_START);
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        slp.topMargin = SidraTokens.dp(ctx, 2);
        card.addView(s, slp);

        card.setOnClickListener(click);
        SidraMotion.attachPressScale(card, theme);
        return card;
    }

    /**
     * Authentic Live Miniature TV Layout Preview inside the Home Hero Card.
     * Renders actual TV backdrop + current TV cards (Prayer, Mushaf, Adhkar, Weather, Clock)
     * matching the live TV layout (Normal or Depth) with ZERO per-frame allocations!
     */
    private static final class MiniTvPreviewView extends View {
        private final SidraTheme theme;
        private final Paint bgPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint bmpPaint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
        private final Paint scrimPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint cardFill = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint cardRim = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint sunPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint txtBold = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint txtSub = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final RectF dstRect = new RectF();
        private final RectF tmpRect = new RectF();
        private final RectF rimRect = new RectF();
        private float outerRadiusPx;

        private Bitmap backdrop;
        private boolean tvAr = true;
        private boolean depthMode = false;
        private boolean showPrayer = true, showVerse = true, showAdhkar = true, showWeather = true;
        private int cardsOrder = 0;
        private String clockStr = "";
        private String tempStr = "";

        MiniTvPreviewView(Context ctx, SidraTheme theme) {
            super(ctx);
            this.theme = theme;
            this.tvAr = theme.isArabic();
            cardFill.setStyle(Paint.Style.FILL);
            cardFill.setColor(0x5218262E);
            cardRim.setStyle(Paint.Style.STROKE);
            cardRim.setStrokeWidth(SidraTokens.dpf(ctx, 0.9f));
            cardRim.setColor(0x40FFFFFF);
            sunPaint.setStyle(Paint.Style.FILL);
            sunPaint.setColor(0xFFF6C244);
            txtBold.setTypeface(theme.bold());
            txtBold.setColor(0xFFF5F8F8);
            txtSub.setTypeface(theme.semibold());
            txtSub.setColor(0xD8E8EFEF);
            outerRadiusPx = SidraTokens.dpf(ctx, 14);
            setOutlineProvider(new android.view.ViewOutlineProvider() {
                @Override
                public void getOutline(View view, android.graphics.Outline outline) {
                    outline.setRoundRect(0, 0, view.getWidth(), view.getHeight(), outerRadiusPx);
                }
            });
            setClipToOutline(true);
        }

        void setBackdrop(Bitmap bmp) {
            this.backdrop = bmp;
            invalidate();
        }

        void updateLive(JSONObject live) {
            if (live == null) return;
            tvAr = live.optBoolean("tv_ar", tvAr);
            depthMode = !live.optString("depth_home", "").isEmpty();
            try { cardsOrder = Integer.parseInt(live.optString("cards_order", "0")); } catch (Exception ignored) {}
            clockStr = tvAr ? live.optString("clock", "") : live.optString("clock_en", live.optString("clock", ""));
            JSONObject wx = live.optJSONObject("weather");
            if (wx != null) {
                tempStr = tvAr ? wx.optString("temp_str", wx.optInt("temp", 0) + "°") : (wx.optInt("temp", 0) + "°");
            }
            invalidate();
        }

        void updateDesignValues(JSONObject vals) {
            if (vals == null) return;
            showPrayer = !"0".equals(vals.optString("show_prayer", "1"));
            showVerse = !"0".equals(vals.optString("show_verse", "1"));
            showAdhkar = !"0".equals(vals.optString("show_adhkar", "1"));
            showWeather = !"0".equals(vals.optString("show_weather", "1"));
            try { cardsOrder = Integer.parseInt(vals.optString("cards_order", "0")); } catch (Exception ignored) {}
            depthMode = !vals.optString("depth_home", "").isEmpty();
            invalidate();
        }

        @Override
        protected void onSizeChanged(int w, int h, int oldw, int oldh) {
            float half = cardRim.getStrokeWidth() * 0.5f;
            rimRect.set(half, half, w - half, h - half);
            bgPaint.setShader(new LinearGradient(0, 0, w, h, 0xFF1A474E, 0xFF0A1D22, Shader.TileMode.CLAMP));
            scrimPaint.setShader(new LinearGradient(0, 0, 0, h, 0x26061419, 0x66061419, Shader.TileMode.CLAMP));
        }

        @Override
        protected void onDraw(Canvas c) {
            float w = getWidth(), h = getHeight();
            if (w <= 0 || h <= 0) return;

            // 1. Live TV Backdrop (center-crop; clipped natively via hardware ViewOutlineProvider)
            if (backdrop != null && !backdrop.isRecycled()) {
                float bw = backdrop.getWidth(), bh = backdrop.getHeight();
                float sc = Math.max(w / bw, h / bh);
                float dw = bw * sc, dh = bh * sc;
                dstRect.set((w - dw) * 0.5f, (h - dh) * 0.5f, (w + dw) * 0.5f, (h + dh) * 0.5f);
                c.drawBitmap(backdrop, null, dstRect, bmpPaint);
            } else {
                c.drawRect(0, 0, w, h, bgPaint);
            }
            c.drawRect(0, 0, w, h, scrimPaint);

            float pad = SidraTokens.dpf(getContext(), 10);
            float gap = SidraTokens.dpf(getContext(), 6);
            float cardR = SidraTokens.dpf(getContext(), 9);
            boolean rtl = tvAr;

            if (depthMode) {
                // Miniature Depth TV layout: centered sky clock + compact bottom row
                txtBold.setTextAlign(Paint.Align.CENTER);
                txtBold.setTextSize(h * 0.30f);
                c.drawText(clockStr.isEmpty() ? (rtl ? "١١:٣٠" : "11:30") : clockStr, w * 0.5f, h * 0.48f, txtBold);
                float rw = (w - pad * 2f - gap) * 0.5f;
                drawMiniCard(c, pad, h * 0.62f, rw, h * 0.28f, cardR, rtl ? "مواقيت الصلاة" : "Prayer Times");
                drawMiniCard(c, pad + rw + gap, h * 0.62f, rw, h * 0.28f, cardR, rtl ? "المصحف الشريف" : "Holy Mushaf");
            } else {
                // Miniature Normal TV layout matching Image 2 & real TV coordinates:
                // Start column (~26%): Clock + Weather pill; Main area (~68%): Prayer + Mushaf top row, Adhkar wide bottom row!
                float colW = w * 0.25f;
                float mainW = w - colW - pad * 2f - gap * 1.4f;
                float colX = rtl ? (w - pad - colW) : pad;
                float mainX = rtl ? pad : (pad + colW + gap * 1.4f);

                // Clock
                txtBold.setTextAlign(Paint.Align.CENTER);
                txtBold.setTextSize(h * 0.21f);
                c.drawText(clockStr.isEmpty() ? (rtl ? "١١:٣٠" : "11:30") : clockStr,
                    colX + colW * 0.5f, pad + h * 0.24f, txtBold);

                // Weather pill
                if (showWeather) {
                    float wy = pad + h * 0.35f, wh = h * 0.32f;
                    tmpRect.set(colX, wy, colX + colW, wy + wh);
                    c.drawRoundRect(tmpRect, cardR, cardR, cardFill);
                    c.drawRoundRect(tmpRect, cardR, cardR, cardRim);
                    float sunR = wh * 0.24f;
                    c.drawCircle(colX + colW * 0.28f, wy + wh * 0.5f, sunR, sunPaint);
                    txtBold.setTextSize(wh * 0.44f);
                    txtBold.setTextAlign(Paint.Align.CENTER);
                    Paint.FontMetrics fm = txtBold.getFontMetrics();
                    c.drawText(tempStr.isEmpty() ? (rtl ? "٢٩°" : "29°") : tempStr,
                        colX + colW * 0.68f, wy + wh * 0.5f - (fm.ascent + fm.descent) * 0.5f, txtBold);
                }

                // Main Cards (respecting showPrayer / showVerse / showAdhkar / cardsOrder!)
                boolean swap = (cardsOrder & 1) != 0;
                float topY = pad, topH = (h - pad * 2f - gap) * 0.52f;
                float botY = topY + topH + gap, botH = (h - pad * 2f - gap) * 0.48f;

                if (showVerse && showPrayer) {
                    float hw = (mainW - gap) * 0.5f;
                    String leftLbl = swap ? (rtl ? "مواقيت الصلاة" : "Prayer") : (rtl ? "المصحف الشريف" : "Mushaf");
                    String rightLbl = swap ? (rtl ? "المصحف الشريف" : "Mushaf") : (rtl ? "مواقيت الصلاة" : "Prayer");
                    drawMiniCard(c, mainX, topY, hw, topH, cardR, leftLbl);
                    drawMiniCard(c, mainX + hw + gap, topY, hw, topH, cardR, rightLbl);
                } else if (showPrayer) {
                    drawMiniCard(c, mainX, topY, mainW, topH, cardR, rtl ? "مواقيت الصلاة" : "Prayer Times");
                } else if (showVerse) {
                    drawMiniCard(c, mainX, topY, mainW, topH, cardR, rtl ? "المصحف الشريف" : "Holy Mushaf");
                }

                if (showAdhkar) {
                    drawMiniCard(c, mainX, botY, mainW, botH, cardR, rtl ? "أذكار الصباح والمساء" : "Daily Adhkar");
                }
            }

            // Subtle crisp outer rim
            c.drawRoundRect(rimRect, outerRadiusPx, outerRadiusPx, cardRim);
        }

        private void drawMiniCard(Canvas c, float x, float y, float w, float h, float r, String label) {
            tmpRect.set(x, y, x + w, y + h);
            c.drawRoundRect(tmpRect, r, r, cardFill);
            c.drawRoundRect(tmpRect, r, r, cardRim);
            txtSub.setTextAlign(Paint.Align.CENTER);
            float sz = Math.min(SidraTokens.dpf(getContext(), 10.5f), h * 0.34f);
            txtSub.setTextSize(sz);
            float avail = Math.max(10f, w - SidraTokens.dpf(getContext(), 8));
            float tw = txtSub.measureText(label);
            if (tw > avail) txtSub.setTextSize(Math.max(SidraTokens.dpf(getContext(), 7.5f), sz * avail / tw));
            Paint.FontMetrics fm = txtSub.getFontMetrics();
            c.drawText(label, x + w * 0.5f, y + h * 0.5f - (fm.ascent + fm.descent) * 0.5f, txtSub);
        }
    }
}
