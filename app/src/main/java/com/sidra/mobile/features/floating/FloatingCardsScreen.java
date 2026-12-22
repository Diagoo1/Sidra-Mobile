package com.sidra.mobile.features.floating;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;
import com.sidra.mobile.app.AppController;
import com.sidra.mobile.designsystem.SidraPageHeader;
import com.sidra.mobile.designsystem.SidraSectionHeader;
import com.sidra.mobile.designsystem.buttons.SidraGlassButton;
import com.sidra.mobile.designsystem.controls.SidraChipGroup;
import com.sidra.mobile.designsystem.controls.SidraGlassSlider;
import com.sidra.mobile.designsystem.controls.SidraSettingsRow;
import com.sidra.mobile.core.network.Reply;
import com.sidra.mobile.designsystem.dialogs.SidraGlassDialog;
import com.sidra.mobile.designsystem.glass.SidraGlassDrawable;
import com.sidra.mobile.designsystem.motion.SidraMotion;
import com.sidra.mobile.designsystem.theme.SidraTheme;
import com.sidra.mobile.designsystem.tokens.SidraTokens;
import com.sidra.mobile.features.studio.TvSceneCanvasView;
import com.sidra.mobile.features.studio.TvSceneState;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import org.json.JSONArray;
import org.json.JSONObject;

/**
 * SIDRA Mobile V11 — Native Floating Cards Editor & Live 16:9 TV Overlay Studio.
 *
 * - Shares Unified TvSceneCanvasView (real 16:9 TV backdrop + layout) with an interactive
 *   draggable Floating Cards overlay canvas on top.
 * - Full editing for all 8 card types (including Composite element selection & ordering),
 *   free positioning, size, opacity, font scale, colors, glass/solid/minimal backgrounds,
 *   padding, 5 display schedules, optional Usage-Access app rules, OLED burn-in protection,
 *   on-demand show/hide, Undo stack, Apply/Sync, Reset, and TV Backup/Restore integration.
 */
public final class FloatingCardsScreen {
    private static final int MAX_CARDS = 3;

    public static View create(Context ctx, AppController app) {
        SidraTheme theme = app.theme();
        LinearLayout root = new LinearLayout(ctx);
        root.setOrientation(LinearLayout.VERTICAL);

        addSpaced(ctx, root, new SidraPageHeader(ctx, theme,
            theme.t("الكروت العائمة", "Floating Cards"), v -> app.closeSub()), 10);

        final TvSceneState sceneState = new TvSceneState();
        final JSONObject[] configRef = {defaultConfig()};
        final JSONObject[] previewDataRef = {new JSONObject()};
        final boolean[] permsRef = {true, false, false}; // [canOverlay, canUsage, serviceRunning]
        final int[] activeWinRef = {0};
        final int[] selectedIdx = {0};
        final String[] synced = {null};   // what the TV has; null until it has been read, so defaults never overwrite it
        final Deque<String> undoStack = new ArrayDeque<>();

        // 1. Live 16:9 Unified TV Preview + Draggable Floating Cards Overlay Stage
        FrameLayout stageWrap = new FrameLayout(ctx);
        int sp = SidraTokens.dp(ctx, 10);
        stageWrap.setPadding(sp, sp, sp, sp);
        stageWrap.setBackground(new SidraGlassDrawable(ctx, SidraGlassDrawable.Tier.ELEVATED, theme.accent(), SidraTokens.R_CARD));

        FrameLayout stage = new FrameLayout(ctx);
        final TvSceneCanvasView tvStage = new TvSceneCanvasView(ctx, theme, sceneState);
        tvStage.setConnected(app.isConnected());
        tvStage.setInteractive(false, null);
        tvStage.setMaxPortraitHeightDp(206);
        stage.addView(tvStage, new FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.WRAP_CONTENT, Gravity.CENTER));

        final Runnable[] rebuildControls = {null};

        final FloatingOverlayPreview overlayCanvas = new FloatingOverlayPreview(ctx, theme, configRef, previewDataRef, selectedIdx,
            (idx, newX, newY, done) -> {
                selectedIdx[0] = idx;
                JSONArray cards = configRef[0].optJSONArray("cards");
                if (cards != null && idx >= 0 && idx < cards.length()) {
                    JSONObject cObj = cards.optJSONObject(idx);
                    if (cObj != null) {
                        if (!done) {
                            try { cObj.put("x_pct", newX); cObj.put("y_pct", newY); } catch (Exception ignored) {}
                        } else {
                            if (rebuildControls[0] != null) rebuildControls[0].run();
                        }
                    }
                }
            });
        stage.addView(overlayCanvas, new FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));

        stageWrap.addView(stage, new FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.WRAP_CONTENT));
        LinearLayout.LayoutParams stLp = new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        stLp.bottomMargin = SidraTokens.dp(ctx, 10);
        root.addView(stageWrap, stLp);

        // Quick drag hint
        TextView hint = new TextView(ctx);
        hint.setText(theme.t("اسحب الكارت العائم مباشرة على الشاشة أعلاه لتحديد موقعه بحرية", "Drag any floating card directly on the 16:9 screen above to position it freely"));
        hint.setTextColor(SidraTokens.INK_2);
        hint.setTextSize(11.5f);
        hint.setTypeface(theme.regular());
        hint.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams hlp = new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        hlp.bottomMargin = SidraTokens.dp(ctx, 10);
        root.addView(hint, hlp);

        // Controls host rebuilt cleanly on state change
        LinearLayout body = new LinearLayout(ctx);
        body.setOrientation(LinearLayout.VERTICAL);
        root.addView(body, new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));

        Runnable pushUndo = () -> {
            if (undoStack.size() >= 15) undoStack.removeLast();
            undoStack.push(configRef[0].toString());
        };

        // Every change reaches the TV by itself: watched here, so no control has to remember to send.
        final String[] seen = {null};
        final boolean[] sending = {false};
        final Runnable[] load = {null};
        final int[] rev = {0};
        final Runnable send = () -> {
            String now = configRef[0].toString();
            if (synced[0] == null || now.equals(synced[0]) || sending[0] || !app.isConnected()) return;
            synced[0] = now;
            sending[0] = true;
            try {
                app.api().controlPost(app.currentIp(), "floating", floatingPost(new JSONObject(now), rev[0]), r -> {
                    sending[0] = false;
                    if (r != null && r.has("rev")) rev[0] = r.optInt("rev");
                    if (r != null && r.optBoolean("stale")) {
                        app.toast(theme.t("تغيّرت الكروت على التلفزيون، حُمّلت النسخة الأحدث", "The cards changed on the TV; the newer ones are loaded"));
                        if (load[0] != null) load[0].run();
                        return;
                    }
                    if (r != null && r.optBoolean("ok")) {
                        boolean allowed = r.optBoolean("can_overlay", true);
                        boolean changed = allowed != permsRef[0];
                        permsRef[0] = allowed;
                        if (changed && rebuildControls[0] != null) rebuildControls[0].run();
                        app.toast(!allowed
                            ? theme.t("حُفظ التعديل، لكن الكروت لن تظهر حتى تمنح إذن الظهور فوق التطبيقات على التلفزيون",
                                      "Saved, but cards stay hidden until the TV allows display over other apps")
                            : !configRef[0].optBoolean("enabled")
                            ? theme.t("حُفظ التعديل، والكروت العائمة متوقفة — فعّلها لتظهر", "Saved; floating cards are off — turn them on to see them")
                            : theme.t("طُبِّق التعديل، ويظهر كل كارت في موعده", "Applied; each card shows at its scheduled time"));
                    } else {
                        app.toast(Reply.problem(theme.isArabic(), r));
                    }
                });
            } catch (Exception e) { sending[0] = false; }
        };
        final Runnable watch = new Runnable() {
            @Override public void run() {
                String now = configRef[0].toString();
                if (now.equals(seen[0])) send.run();   // only once it has stopped changing (slider, drag)
                seen[0] = now;
                root.postDelayed(this, 600);
            }
        };
        root.addOnAttachStateChangeListener(new View.OnAttachStateChangeListener() {
            @Override public void onViewAttachedToWindow(View v) { root.postDelayed(watch, 600); }
            @Override public void onViewDetachedFromWindow(View v) { root.removeCallbacks(watch); send.run(); }
        });

        Runnable applyToTv = () -> {
            if (!app.isConnected()) {
                app.toast(theme.t("تم تحديث المعاينة المحلية (التلفزيون غير متصل)", "Local preview updated (TV offline)"));
                return;
            }
            // never write the phone's starting defaults over cards it has not read
            if (synced[0] == null) {
                app.toast(theme.t("لم تُقرأ كروت التلفزيون بعد — جارٍ المحاولة", "The TV's cards are not read yet — trying again"));
                if (load[0] != null) load[0].run();
                return;
            }
            try {
                JSONObject post = floatingPost(configRef[0], rev[0]);
                app.api().controlPost(app.currentIp(), "floating", post, r -> {
                    if (r != null && r.has("rev")) rev[0] = r.optInt("rev");
                    if (r != null && r.optBoolean("stale")) {
                        app.toast(theme.t("تغيّرت الكروت على التلفزيون، حُمّلت النسخة الأحدث", "The cards changed on the TV; the newer ones are loaded"));
                        if (load[0] != null) load[0].run();
                        return;
                    }
                    if (r != null && r.optBoolean("ok")) {
                        if (r.optJSONObject("config") != null) configRef[0] = r.optJSONObject("config");
                        if (r.optJSONObject("preview_data") != null) previewDataRef[0] = r.optJSONObject("preview_data");
                        permsRef[0] = r.optBoolean("can_overlay", true);
                        permsRef[1] = r.optBoolean("can_usage", false);
                        permsRef[2] = r.optBoolean("service_running", false);
                        activeWinRef[0] = r.optInt("active_windows", 0);
                        synced[0] = configRef[0].toString();
                        overlayCanvas.invalidate();
                        if (rebuildControls[0] != null) rebuildControls[0].run();
                        app.toast(permsRef[0]
                            ? theme.t("تم حفظ ومزامنة الكروت العائمة على التلفزيون", "Floating Cards saved & synced to TV")
                            : theme.t("حُفظ، لكن إذن الظهور فوق التطبيقات غير ممنوح على التلفزيون", "Saved, but the TV has not allowed display over other apps"));
                    } else {
                        app.toast(Reply.problem(theme.isArabic(), r));
                    }
                });
            } catch (Exception ignored) {}
        };

        rebuildControls[0] = () -> {
            body.removeAllViews();
            JSONObject cfg = configRef[0];
            boolean enabled = cfg.optBoolean("enabled", false);
            JSONArray cards = cfg.optJSONArray("cards");
            if (cards == null) {
                cards = new JSONArray();
                try { cfg.put("cards", cards); } catch (Exception ignored) {}
            }
            if (selectedIdx[0] >= cards.length()) selectedIdx[0] = Math.max(0, cards.length() - 1);

            // 2. Primary Action Bar: Apply/Sync + Undo + Show Now
            LinearLayout actRow = new LinearLayout(ctx);
            actRow.setOrientation(LinearLayout.HORIZONTAL);
            actRow.setMeasureWithLargestChildEnabled(true);
            SidraGlassButton btnApply = new SidraGlassButton(ctx, theme, theme.t("حفظ وتطبيق", "Save & Apply"), "check_bold", true);
            btnApply.setOnClickListener(v -> applyToTv.run());
            LinearLayout.LayoutParams alp1 = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 1.35f);
            alp1.setMarginEnd(SidraTokens.dp(ctx, 8));
            actRow.addView(btnApply, alp1);

            SidraGlassButton btnUndo = new SidraGlassButton(ctx, theme, theme.t("تراجع", "Undo"), "arrow_u_up_left", false);
            btnUndo.setOnClickListener(v -> {
                if (undoStack.isEmpty()) {
                    app.toast(theme.t("لا توجد تعديلات للتراجع عنها", "Nothing to undo"));
                    return;
                }
                try {
                    configRef[0] = new JSONObject(undoStack.pop());
                    overlayCanvas.invalidate();
                    rebuildControls[0].run();
                } catch (Exception ignored) {}
            });
            actRow.addView(btnUndo, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 0.85f));
            addSpaced(ctx, body, actRow, 10);

            // 3. Master Switch + Permission & Service Status
            body.addView(SidraSectionHeader.create(ctx, theme, theme.t("التشغيل والصلاحيات", "Activation & Permissions"), true));
            String stSub = enabled
                ? theme.t("مفعّلة · نوافذ نشطة: " + activeWinRef[0] + " / " + MAX_CARDS, "Enabled · Active windows: " + activeWinRef[0] + " / " + MAX_CARDS)
                : theme.t("معطّلة افتراضيًا — لا توجد نوافذ أو خدمات خلفية", "Disabled by default — zero overlay windows or background ticks");
            addSpaced(ctx, body, SidraSettingsRow.toggle(ctx, theme, "squares_four",
                theme.t("تفعيل الكروت العائمة على التلفزيون", "Enable Floating Cards on TV"), stSub, enabled, v -> {
                    pushUndo.run();
                    boolean next = !enabled;
                    try {
                        cfg.put("enabled", next);
                        JSONArray arr = cfg.optJSONArray("cards");
                        if (next && (arr == null || arr.length() == 0)) {
                            JSONArray na = new JSONArray();
                            na.put(defaultCard(1, "next_prayer", 82, 8));
                            cfg.put("cards", na);
                            selectedIdx[0] = 0;
                        }
                    } catch (Exception ignored) {}
                    overlayCanvas.invalidate();
                    rebuildControls[0].run();
                }), 8);

            if (!permsRef[0]) {
                addSpaced(ctx, body, SidraSettingsRow.action(ctx, theme, "gear_six",
                    theme.t("إذن الظهور فوق التطبيقات مطلوب على التلفزيون", "Overlay permission needed on TV"),
                    theme.t("صلاحية النظام الرسمية TYPE_APPLICATION_OVERLAY", "Official Android TYPE_APPLICATION_OVERLAY permission"),
                    theme.t("فتح على التلفزيون", "Open on TV"), v -> sendFloatingAction(app, theme, "open_overlay_perm", null)), 8);
            }

            // On-Demand Show / Hide controls
            LinearLayout odRow = new LinearLayout(ctx);
            odRow.setOrientation(LinearLayout.HORIZONTAL);
            odRow.setMeasureWithLargestChildEnabled(true);
            SidraGlassButton btnShowNow = new SidraGlassButton(ctx, theme, theme.t("إظهار مؤقت الآن", "Show Now (25s)"), "play_fill", false);
            btnShowNow.setOnClickListener(v -> sendFloatingAction(app, theme, "show_now", null));
            LinearLayout.LayoutParams olp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 1f);
            olp.setMarginEnd(SidraTokens.dp(ctx, 8));
            odRow.addView(btnShowNow, olp);
            SidraGlassButton btnHideNow = new SidraGlassButton(ctx, theme, theme.t("إخفاء الآن", "Hide Now"), "stop_fill", false);
            btnHideNow.setOnClickListener(v -> sendFloatingAction(app, theme, "hide_now", null));
            odRow.addView(btnHideNow, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 1f));
            addSpaced(ctx, body, odRow, 10);

            // 4. Cards Selector (1..3 concurrent cards)
            body.addView(SidraSectionHeader.create(ctx, theme,
                theme.t("الكروت النشطة (" + cards.length() + " / " + MAX_CARDS + ")", "Active Cards (" + cards.length() + " / " + MAX_CARDS + ")"), false));

            LinearLayout tabsRow = new LinearLayout(ctx);
            tabsRow.setOrientation(LinearLayout.HORIZONTAL);
            for (int i = 0; i < cards.length(); i++) {
                final int idx = i;
                JSONObject cObj = cards.optJSONObject(i);
                String lbl = cardTypeLabel(theme, cObj != null ? cObj.optString("type", "next_prayer") : "next_prayer");
                boolean sel = (idx == selectedIdx[0]);
                TextView pill = new TextView(ctx);
                pill.setText((idx + 1) + ". " + lbl);
                pill.setTextColor(sel ? 0xFFFFFFFF : SidraTokens.INK_2);
                pill.setTextSize(12f);
                pill.setTypeface(sel ? theme.bold() : theme.semibold());
                pill.setGravity(Gravity.CENTER);
                pill.setMaxLines(1);
                pill.setEllipsize(android.text.TextUtils.TruncateAt.END);
                int hp = SidraTokens.dp(ctx, 10), vp = SidraTokens.dp(ctx, 8);
                pill.setPadding(hp, vp, hp, vp);
                pill.setBackground(new SidraGlassDrawable(ctx, sel ? SidraGlassDrawable.Tier.LENS : SidraGlassDrawable.Tier.SURFACE, theme.accent(), 14));
                pill.setOnClickListener(v -> { selectedIdx[0] = idx; overlayCanvas.invalidate(); rebuildControls[0].run(); });
                SidraMotion.attachPressScale(pill, theme);
                LinearLayout.LayoutParams plp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
                if (i > 0) plp.setMarginStart(SidraTokens.dp(ctx, 6));
                tabsRow.addView(pill, plp);
            }
            if (cards.length() < MAX_CARDS) {
                TextView addPill = new TextView(ctx);
                addPill.setText("+ " + theme.t("إضافة", "Add"));
                addPill.setTextColor(theme.accent());
                addPill.setTextSize(12f);
                addPill.setTypeface(theme.bold());
                addPill.setGravity(Gravity.CENTER);
                addPill.setPadding(SidraTokens.dp(ctx, 12), SidraTokens.dp(ctx, 8), SidraTokens.dp(ctx, 12), SidraTokens.dp(ctx, 8));
                addPill.setBackground(new SidraGlassDrawable(ctx, SidraGlassDrawable.Tier.SURFACE, theme.accent(), 14));
                addPill.setOnClickListener(v -> {
                    pushUndo.run();
                    try {
                        JSONArray arr = cfg.optJSONArray("cards");
                        if (arr == null) { arr = new JSONArray(); cfg.put("cards", arr); }
                        if (arr.length() < MAX_CARDS) {
                            int n = arr.length() + 1;
                            String defType = n == 2 ? "clock_date" : "adhkar_verse";
                            int defX = n == 2 ? 8 : 50;
                            int defY = n == 2 ? 8 : 82;
                            arr.put(defaultCard(n, defType, defX, defY));
                            selectedIdx[0] = arr.length() - 1;
                            overlayCanvas.invalidate();
                            rebuildControls[0].run();
                        }
                    } catch (Exception ignored) {}
                });
                SidraMotion.attachPressScale(addPill, theme);
                LinearLayout.LayoutParams apl = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
                if (cards.length() > 0) apl.setMarginStart(SidraTokens.dp(ctx, 6));
                tabsRow.addView(addPill, apl);
            }
            addSpaced(ctx, body, tabsRow, 10);

            // 5. Selected Card Detailed Editor
            JSONObject curCard = (cards.length() > 0 && selectedIdx[0] < cards.length()) ? cards.optJSONObject(selectedIdx[0]) : null;
            if (curCard != null) {
                buildCardEditor(ctx, app, theme, body, cfg, cards, curCard, selectedIdx[0], pushUndo, () -> {
                    overlayCanvas.invalidate();
                    rebuildControls[0].run();
                });
            }

            // 6. OLED Burn-In Protection
            body.addView(SidraSectionHeader.create(ctx, theme, theme.t("حماية شاشات OLED", "OLED Burn-In Protection"), false));
            boolean oledShift = cfg.optBoolean("oled_shift", true);
            addSpaced(ctx, body, SidraSettingsRow.toggle(ctx, theme, "sparkle",
                theme.t("تحريك طفيف دوري للبكسلات", "Subtle Periodic Pixel Shift"),
                theme.t("يحرك الكارت ±٤dp كل ٣ دقائق لمنع آثار التثبيت", "Drifts cards ±4dp every 3 min to prevent burn-in"),
                oledShift, v -> {
                    pushUndo.run();
                    try { cfg.put("oled_shift", !oledShift); } catch (Exception ignored) {}
                    rebuildControls[0].run();
                }), 8);

            addSpaced(ctx, body, new SidraChipGroup(ctx, theme, theme.t("إخفاء دوري للراحة (٢٥ ثانية)", "Periodic Rest-Hide (25s)"),
                String.valueOf(cfg.optInt("oled_hide_every_min", 0)),
                new String[][]{
                    {"0", theme.t("متوقف", "Off")},
                    {"15", theme.t("كل ١٥ د", "Every 15m")},
                    {"30", theme.t("كل ٣٠ د", "Every 30m")},
                    {"60", theme.t("كل ٦٠ د", "Every 60m")}
                }, val -> {
                    pushUndo.run();
                    try { cfg.put("oled_hide_every_min", Integer.parseInt(val)); } catch (Exception ignored) {}
                }), 8);

            addSpaced(ctx, body, new SidraChipGroup(ctx, theme, theme.t("سطوع الكروت العائمة (OLED)", "OLED Brightness Level"),
                String.valueOf(cfg.optInt("oled_dim_pct", 100)),
                new String[][]{{"100", "100%"}, {"80", "80%"}, {"60", "60%"}, {"45", "45%"}},
                val -> {
                    pushUndo.run();
                    try { cfg.put("oled_dim_pct", Integer.parseInt(val)); } catch (Exception ignored) {}
                    overlayCanvas.invalidate();
                }), 10);

            // 7. App Rules & Exceptions (Official UsageStatsManager with explicit user consent)
            body.addView(SidraSectionHeader.create(ctx, theme, theme.t("قواعد التطبيقات والاستثناءات", "App Rules & Exceptions"), false));
            addSpaced(ctx, body, new SidraChipGroup(ctx, theme, theme.t("نطاق الظهور على التطبيقات", "App Visibility Rule"),
                cfg.optString("app_rule_mode", "all"),
                new String[][]{
                    {"all", theme.t("كل التطبيقات", "All Apps")},
                    {"exclude", theme.t("استثناء تطبيقات", "Exclude Selected")},
                    {"only", theme.t("تطبيقات محددة فقط", "Only Selected")}
                }, val -> {
                    pushUndo.run();
                    try { cfg.put("app_rule_mode", val); } catch (Exception ignored) {}
                    rebuildControls[0].run();
                }), 8);

            if (!"all".equals(cfg.optString("app_rule_mode", "all"))) {
                addSpaced(ctx, body, SidraSettingsRow.action(ctx, theme, "gear_six",
                    theme.t("إذن Usage Access على التلفزيون", "TV Usage Access Permission"),
                    permsRef[1]
                        ? theme.t("ممنوح — قواعد التطبيقات تعمل رسميًا بدون Root أو Accessibility", "Granted — app rules active via official Usage Access")
                        : theme.t("غير ممنوح — امنح الإذن على التلفزيون لتفعيل استثناء التطبيقات", "Not granted — grant on TV to enable per-app rules"),
                    permsRef[1] ? theme.t("مفعّل", "Active") : theme.t("فتح الإذن", "Grant on TV"),
                    v -> sendFloatingAction(app, theme, "open_usage_perm", null)), 8);
                LinearLayout ruleApps = new LinearLayout(ctx);
                ruleApps.setOrientation(LinearLayout.VERTICAL);
                addSpaced(ctx, body, ruleApps, 8);
                app.api().getApps(app.currentIp(), r -> {
                    JSONArray items = r != null ? r.optJSONArray("items") : null;
                    if (items == null) return;
                    for (int i = 0; i < items.length(); i++) {
                        JSONObject it = items.optJSONObject(i);
                        if (it == null) continue;
                        String pkg = it.optString("p", "");
                        boolean on = listed(cfg.optJSONArray("app_rule_packages"), pkg);
                        addSpaced(ctx, ruleApps, SidraSettingsRow.toggle(ctx, theme, null, it.optString("n", pkg), "", on, v -> {
                            pushUndo.run();
                            JSONArray old = cfg.optJSONArray("app_rule_packages"), next = new JSONArray();
                            boolean had = listed(old, pkg);
                            for (int j = 0; old != null && j < old.length(); j++)
                                if (!pkg.equals(old.optString(j))) next.put(old.optString(j));
                            if (!had) next.put(pkg);
                            try { cfg.put("app_rule_packages", next); } catch (Exception ignored) {}
                            rebuildControls[0].run();
                        }), 6);
                    }
                });
            }

            // 8. Backup & Reset
            body.addView(SidraSectionHeader.create(ctx, theme, theme.t("النسخ الاحتياطي والاستعادة", "Backup & Reset"), false));
            addSpaced(ctx, body, SidraSettingsRow.action(ctx, theme, "hard_drives",
                theme.t("نسخ احتياطي واستعادة شاملة", "Full TV Backup & Restore"),
                theme.t("تشمل إعدادات الكروت العائمة تلقائيًا ضمن نسخة التلفزيون", "Floating Cards are automatically backed up & restored with TV settings"),
                null, v -> app.openSub("set_device")), 8);

            SidraGlassButton btnReset = new SidraGlassButton(ctx, theme, theme.t("إعادة الكروت العائمة للافتراضي", "Reset Floating Cards"), "x", false);
            btnReset.setOnClickListener(v -> SidraGlassDialog.confirm(ctx, theme,
                "x",
                theme.t("إعادة الضبط", "Reset Floating Cards"),
                theme.t("سيتم إيقاف الكروت العائمة وإزالة كل التخصيصات.", "This will disable Floating Cards and reset all customizations."),
                theme.t("إعادة الضبط", "Reset"), () -> {
                    pushUndo.run();
                    configRef[0] = defaultConfig();
                    selectedIdx[0] = 0;
                    overlayCanvas.invalidate();
                    rebuildControls[0].run();
                    if (synced[0] != null) synced[0] = configRef[0].toString();   // the reset below already sends this
                    if (app.isConnected()) sendFloatingAction(app, theme, "reset", null);
                },
                null, null,
                theme.t("إلغاء", "Cancel")));
            addSpaced(ctx, body, btnReset, 10);
        };

        rebuildControls[0].run();

        // Fetch live TV scene + Floating Cards state when connected
        if (app.isConnected()) {
            app.assets().loadBackdrop(app.currentIp(), false, bmp -> {
                if (bmp != null) { sceneState.tvBackdrop = bmp; tvStage.invalidate(); }
            });
            app.api().homeLive(app.currentIp(), live -> {
                if (live != null && live.optBoolean("ok")) {
                    sceneState.applyHomeLive(live);
                    for (TvSceneState.DockTile dt : sceneState.liveDockApps) {
                        if (dt.pkg != null && !dt.pkg.isEmpty() && !dt.isAddons && !sceneState.dockBitmaps.containsKey(dt.pkg)) {
                            final String pkgKey = dt.pkg;
                            app.assets().loadAppIcon(app.currentIp(), pkgKey, iconBmp -> {
                                if (iconBmp != null) {
                                    sceneState.dockBitmaps.put(pkgKey, iconBmp);
                                    sceneState.dockTileTints.put(pkgKey, TvSceneState.sampleDominantTileTint(iconBmp));
                                    tvStage.invalidate();
                                }
                            });
                        }
                    }
                    tvStage.invalidate();
                }
            });
            app.api().designGet(app.currentIp(), dr -> {
                if (dr != null && dr.optJSONObject("values") != null) {
                    sceneState.applyDesignValues(dr.optJSONObject("values"));
                    tvStage.invalidate();
                }
            });
            load[0] = () -> app.api().controlGet(app.currentIp(), "floating", r -> {
                if (r != null && r.optBoolean("ok")) {
                    rev[0] = r.optInt("rev");
                    if (r.optJSONObject("config") != null) configRef[0] = r.optJSONObject("config");
                    if (r.optJSONObject("preview_data") != null) previewDataRef[0] = r.optJSONObject("preview_data");
                    permsRef[0] = r.optBoolean("can_overlay", true);
                    permsRef[1] = r.optBoolean("can_usage", false);
                    permsRef[2] = r.optBoolean("service_running", false);
                    activeWinRef[0] = r.optInt("active_windows", 0);
                    synced[0] = configRef[0].toString();
                    overlayCanvas.invalidate();
                    rebuildControls[0].run();
                } else {
                    app.toast(Reply.problem(theme.isArabic(), r));
                }
            });
            load[0].run();
        }

        return root;
    }

    /** older televisions send no version and take the cards as they come */
    private static JSONObject floatingPost(JSONObject config, int rev) throws org.json.JSONException {
        JSONObject post = new JSONObject().put("config", config);
        if (rev != 0) post.put("rev", rev);
        return post;
    }

    private static void buildCardEditor(Context ctx, AppController app, SidraTheme theme, LinearLayout body,
                                        JSONObject cfg, JSONArray cards, JSONObject card, int idx,
                                        Runnable pushUndo, Runnable onChanged) {
        LinearLayout box = new LinearLayout(ctx);
        box.setOrientation(LinearLayout.VERTICAL);
        int p = SidraTokens.dp(ctx, 12);
        box.setPadding(p, p, p, p);
        box.setBackground(new SidraGlassDrawable(ctx, SidraGlassDrawable.Tier.SURFACE, theme.accent(), SidraTokens.R_CARD));

        String curType = card.optString("type", "next_prayer");
        addSpaced(ctx, box, new SidraChipGroup(ctx, theme, theme.t("نوع الكارت", "Card Type"), curType,
            new String[][]{
                {"next_prayer", theme.t("الصلاة القادمة", "Next Prayer")},
                {"prayer_times", theme.t("مواقيت الصلاة", "Prayer Times")},
                {"clock_date", theme.t("الساعة والتاريخ", "Clock & Date")},
                {"adhkar_verse", theme.t("الأذكار والآيات", "Adhkar & Verses")},
                {"weather", theme.t("الطقس", "Weather")},
                {"device_status", theme.t("حالة الجهاز", "Device Status")},
                {"custom_text", theme.t("نص مخصص", "Custom Text")},
                {"composite", theme.t("كارت مركّب", "Composite")}
            }, val -> {
                pushUndo.run();
                try { card.put("type", val); } catch (Exception ignored) {}
                onChanged.run();
            }), 10);

        if ("custom_text".equals(curType)) {
            addSpaced(ctx, box, SidraSettingsRow.action(ctx, theme, "sliders_horizontal",
                theme.t("النص المخصص", "Custom Note Text"),
                card.optString("custom_title", "").isEmpty()
                    ? theme.t("اضغط لكتابة العنوان والرسالة", "Tap to edit title and message")
                    : (card.optString("custom_title") + " — " + card.optString("custom_body")),
                theme.t("تعديل", "Edit"), v -> openCustomTextDialog(ctx, theme, card, pushUndo, onChanged)), 10);
        }

        if ("composite".equals(curType)) {
            JSONArray els = card.optJSONArray("elements");
            List<String> curEls = new ArrayList<>();
            if (els != null) for (int i = 0; i < els.length(); i++) curEls.add(els.optString(i));
            if (curEls.isEmpty()) { curEls.add("clock_date"); curEls.add("next_prayer"); }

            String[][] avail = {
                {"clock_date", theme.t("الساعة والتاريخ", "Clock & Date")},
                {"next_prayer", theme.t("الصلاة القادمة", "Next Prayer")},
                {"weather", theme.t("الطقس", "Weather")},
                {"adhkar_verse", theme.t("الأذكار والآيات", "Adhkar & Verses")},
                {"device_status", theme.t("حالة الجهاز", "Device Status")},
                {"custom_text", theme.t("نص مخصص", "Custom Text")}
            };
            for (String[] item : avail) {
                boolean has = curEls.contains(item[0]);
                int pos = curEls.indexOf(item[0]);
                addSpaced(ctx, box, SidraSettingsRow.toggle(ctx, theme, "squares_four",
                    item[1], has ? theme.t("مُضمّن · الترتيب #" + (pos + 1), "Included · Order #" + (pos + 1)) : theme.t("غير مضمّن", "Not included"),
                    has, v -> {
                        pushUndo.run();
                        if (has && curEls.size() > 1) curEls.remove(item[0]);
                        else if (!has) curEls.add(item[0]);
                        try { card.put("elements", new JSONArray(curEls)); } catch (Exception ignored) {}
                        onChanged.run();
                    }), 6);
            }
        }

        addSpaced(ctx, box, new SidraChipGroup(ctx, theme, theme.t("موضع سريع (أو اسحب بالمعاينة)", "Quick Anchor (or drag above)"),
            anchorKey(card.optInt("x_pct", 82), card.optInt("y_pct", 8)),
            new String[][]{
                {"tr", theme.t("أعلى يمين", "Top Right")},
                {"tl", theme.t("أعلى يسار", "Top Left")},
                {"tc", theme.t("أعلى وسط", "Top Center")},
                {"br", theme.t("أسفل يمين", "Bottom Right")},
                {"bl", theme.t("أسفل يسار", "Bottom Left")}
            }, val -> {
                pushUndo.run();
                int x = 100, y = 0;
                if ("tl".equals(val)) { x = 0; y = 0; }
                else if ("tc".equals(val)) { x = 50; y = 0; }
                else if ("br".equals(val)) { x = 100; y = 100; }
                else if ("bl".equals(val)) { x = 0; y = 100; }
                try { card.put("x_pct", x); card.put("y_pct", y); } catch (Exception ignored) {}
                onChanged.run();
            }), 8);

        int scalePct = Math.round((float) card.optDouble("scale", 0.75) * 100f);
        addSpaced(ctx, box, new SidraGlassSlider(ctx, theme, theme.t("حجم الكارت", "Card Size"), scalePct, 55, 160, 5, "%", val -> {
            try { card.put("scale", val / 100.0); } catch (Exception ignored) {}
            onChanged.run();
        }), 8);

        addSpaced(ctx, box, new SidraGlassSlider(ctx, theme, theme.t("الشفافية", "Opacity"), card.optInt("opacity", 88), 20, 100, 5, "%", val -> {
            try { card.put("opacity", val); } catch (Exception ignored) {}
            onChanged.run();
        }), 8);

        int fontPct = Math.round((float) card.optDouble("font_scale", 1.0) * 100f);
        addSpaced(ctx, box, new SidraGlassSlider(ctx, theme, theme.t("حجم الخط", "Font Size"), fontPct, 80, 150, 5, "%", val -> {
            try { card.put("font_scale", val / 100.0); } catch (Exception ignored) {}
            onChanged.run();
        }), 8);

        addSpaced(ctx, box, new SidraGlassSlider(ctx, theme, theme.t("المسافات الداخلية", "Padding & Spacing"), card.optInt("padding_dp", 14), 8, 28, 2, "dp", val -> {
            try { card.put("padding_dp", val); } catch (Exception ignored) {}
            onChanged.run();
        }), 8);

        addSpaced(ctx, box, new SidraChipGroup(ctx, theme, theme.t("خلفية الكارت", "Card Background"),
            card.optString("bg_style", "glass"),
            new String[][]{
                {"glass", theme.t("زجاج سِدرة", "Sidra Glass")},
                {"solid", theme.t("داكن واضح", "Dark Solid")},
                {"minimal", theme.t("شفاف خفيف", "Minimal")}
            }, val -> {
                pushUndo.run();
                try { card.put("bg_style", val); } catch (Exception ignored) {}
                onChanged.run();
            }), 8);

        addSpaced(ctx, box, new SidraChipGroup(ctx, theme, theme.t("لون التمييز والنص", "Accent Palette"),
            card.optString("accent_color", "#D9B25F"),
            new String[][]{
                {"#D9B25F", theme.t("ذهبي سِدرة", "Sidra Gold")},
                {"#7DD3AE", theme.t("زمردي", "Emerald")},
                {"#92CBFA", theme.t("سماوي", "Sky")},
                {"#F5F1E8", theme.t("عاجي", "Ivory")}
            }, val -> {
                pushUndo.run();
                try { card.put("accent_color", val); } catch (Exception ignored) {}
                onChanged.run();
            }), 10);

        String sm = card.optString("schedule_mode", "always");
        addSpaced(ctx, box, new SidraChipGroup(ctx, theme, theme.t("توقيت ونمط الظهور", "Display Schedule"), sm,
            new String[][]{
                {"always", theme.t("دائم", "Always")},
                {"before_prayer", theme.t("قبل الصلاة", "Before Prayer")},
                {"periodic", theme.t("دوري", "Periodic")},
                {"scheduled", theme.t("مجدول", "Scheduled")},
                {"on_demand", theme.t("عند الطلب", "On Demand")}
            }, val -> {
                pushUndo.run();
                try { card.put("schedule_mode", val); } catch (Exception ignored) {}
                onChanged.run();
            }), 8);

        if ("before_prayer".equals(sm)) {
            addSpaced(ctx, box, new SidraGlassSlider(ctx, theme, theme.t("يظهر قبل الصلاة بـ", "Show before prayer"),
                card.optInt("before_prayer_min", 15), 5, 60, 5, theme.t(" د", "m"), val -> {
                    try { card.put("before_prayer_min", val); } catch (Exception ignored) {}
                }), 8);
        } else if ("periodic".equals(sm)) {
            addSpaced(ctx, box, new SidraGlassSlider(ctx, theme, theme.t("يتكرر كل", "Repeat every"),
                card.optInt("periodic_every_min", 30), 5, 120, 5, theme.t(" د", "m"), val -> {
                    try { card.put("periodic_every_min", val); } catch (Exception ignored) {}
                }), 6);
            addSpaced(ctx, box, new SidraGlassSlider(ctx, theme, theme.t("مدة الظهور", "Show duration"),
                card.optInt("periodic_show_sec", 20), 5, 120, 5, theme.t(" ث", "s"), val -> {
                    try { card.put("periodic_show_sec", val); } catch (Exception ignored) {}
                }), 8);
        } else if ("scheduled".equals(sm)) {
            int startHr = card.optInt("sched_start_min", 1080) / 60;
            int endHr = card.optInt("sched_end_min", 1380) / 60;
            addSpaced(ctx, box, new SidraGlassSlider(ctx, theme, theme.t("من الساعة", "Start Hour"), startHr, 0, 23, 1, ":00", val -> {
                try { card.put("sched_start_min", val * 60); } catch (Exception ignored) {}
            }), 6);
            addSpaced(ctx, box, new SidraGlassSlider(ctx, theme, theme.t("إلى الساعة", "End Hour"), endHr, 0, 23, 1, ":00", val -> {
                try { card.put("sched_end_min", val * 60); } catch (Exception ignored) {}
            }), 8);
        }

        if (cards.length() > 0) {
            SidraGlassButton del = new SidraGlassButton(ctx, theme, theme.t("حذف هذا الكارت", "Delete This Card"), "x", false);
            del.setOnClickListener(v -> {
                pushUndo.run();
                JSONArray next = new JSONArray();
                for (int i = 0; i < cards.length(); i++) {
                    if (i != idx) next.put(cards.optJSONObject(i));
                }
                try { cfg.put("cards", next); } catch (Exception ignored) {}
                onChanged.run();
            });
            addSpaced(ctx, box, del, 2);
        }

        addSpaced(ctx, body, box, 12);
    }

    private static void openCustomTextDialog(Context ctx, SidraTheme theme, JSONObject card, Runnable pushUndo, Runnable onChanged) {
        SidraGlassDialog.showInput(ctx, theme,
            theme.t("تعديل النص المخصص", "Edit Custom Text"),
            theme.t("مثال: لا تنسَ أذكار المساء", "e.g., Evening adhkar reminder"),
            card.optString("custom_body", ""),
            theme.t("حفظ", "Save"),
            val -> {
                pushUndo.run();
                try {
                    if (card.optString("custom_title", "").isEmpty()) {
                        card.put("custom_title", theme.t("تذكير سِدرة", "Sidra Note"));
                    }
                    card.put("custom_body", val);
                } catch (Exception ignored) {}
                onChanged.run();
            });
    }

    private static void sendFloatingAction(AppController app, SidraTheme theme, String action, Runnable done) {
        if (!app.isConnected()) {
            app.toast(theme.t("التلفزيون غير متصل", "TV is offline"));
            return;
        }
        try {
            app.api().controlPost(app.currentIp(), "floating", new JSONObject().put("action", action), r -> {
                String problem = Reply.problem(theme.isArabic(), r);
                app.toast(problem != null ? problem : theme.t("تم إرسال الأمر للتلفزيون", "Command sent to TV"));
                if (problem == null && done != null) done.run();
            });
        } catch (Exception ignored) {}
    }

    private static boolean listed(JSONArray a, String s) {
        for (int i = 0; a != null && i < a.length(); i++) if (s.equals(a.optString(i))) return true;
        return false;
    }

    private static String anchorKey(int x, int y) {
        if (y > 55) return x < 50 ? "bl" : "br";
        if (x > 30 && x < 65) return "tc";
        return x < 50 ? "tl" : "tr";
    }

    private static String cardTypeLabel(SidraTheme theme, String type) {
        switch (type) {
            case "prayer_times": return theme.t("مواقيت الصلاة", "Prayers");
            case "clock_date": return theme.t("الساعة", "Clock");
            case "adhkar_verse": return theme.t("الأذكار", "Adhkar");
            case "weather": return theme.t("الطقس", "Weather");
            case "device_status": return theme.t("الجهاز", "Device");
            case "custom_text": return theme.t("نص مخصص", "Note");
            case "composite": return theme.t("مركّب", "Composite");
            default: return theme.t("الصلاة القادمة", "Next Prayer");
        }
    }

    private static JSONObject defaultConfig() {
        JSONObject cfg = new JSONObject();
        try {
            cfg.put("enabled", false);
            cfg.put("oled_shift", true);
            cfg.put("oled_hide_every_min", 0);
            cfg.put("oled_dim_pct", 100);
            cfg.put("app_rule_mode", "all");
            cfg.put("app_rule_packages", new JSONArray());
            JSONArray cards = new JSONArray();
            cards.put(defaultCard(1, "next_prayer", 82, 8));
            cfg.put("cards", cards);
        } catch (Exception ignored) {}
        return cfg;
    }

    private static JSONObject defaultCard(int num, String type, int x, int y) {
        JSONObject c = new JSONObject();
        try {
            c.put("id", "fc_" + num);
            c.put("enabled", true);
            c.put("type", type);
            c.put("x_pct", x);
            c.put("y_pct", y);
            c.put("scale", 0.75);
            c.put("opacity", 88);
            c.put("font_scale", 1.0);
            c.put("text_color", "#F5F1E8");
            c.put("accent_color", "#D9B25F");
            c.put("bg_color", "#0A1C22");
            c.put("bg_style", "glass");
            c.put("padding_dp", 14);
            c.put("corner_dp", 18);
            c.put("schedule_mode", "always");
            c.put("before_prayer_min", 15);
            c.put("periodic_every_min", 30);
            c.put("periodic_show_sec", 20);
            c.put("sched_start_min", 1080);
            c.put("sched_end_min", 1380);
            c.put("elements", new JSONArray().put("clock_date").put("next_prayer").put("weather"));
        } catch (Exception ignored) {}
        return c;
    }

    private static void addSpaced(Context ctx, LinearLayout parent, View v, int dpBottom) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = SidraTokens.dp(ctx, dpBottom);
        parent.addView(v, lp);
    }

    /**
     * Interactive 16:9 Floating Cards Overlay Canvas layered directly over TvSceneCanvasView.
     * Supports smooth direct-manipulation dragging & tap selection with zero onDraw() allocations.
     */
    private static final class FloatingOverlayPreview extends View {
        interface DragCallback { void onDrag(int idx, int xPct, int yPct, boolean done); }

        private final SidraTheme theme;
        private final JSONObject[] configRef;
        private final JSONObject[] previewDataRef;
        private final int[] selectedIdx;
        private final DragCallback cb;
        private final Paint fillP = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint rimP = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint txtP = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final RectF[] rects = {new RectF(), new RectF(), new RectF()};
        private int dragCard = -1;

        FloatingOverlayPreview(Context ctx, SidraTheme theme, JSONObject[] configRef, JSONObject[] previewDataRef,
                               int[] selectedIdx, DragCallback cb) {
            super(ctx);
            this.theme = theme;
            this.configRef = configRef;
            this.previewDataRef = previewDataRef;
            this.selectedIdx = selectedIdx;
            this.cb = cb;
            rimP.setStyle(Paint.Style.STROKE);
        }

        @Override
        public boolean onTouchEvent(MotionEvent e) {
            JSONArray cards = configRef[0].optJSONArray("cards");
            if (cards == null || cards.length() == 0) return false;
            float x = e.getX(), y = e.getY();
            float w = Math.max(1f, getWidth()), h = Math.max(1f, getHeight());
            switch (e.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    for (int i = Math.min(cards.length(), MAX_CARDS) - 1; i >= 0; i--) {
                        if (rects[i].contains(x, y)) {
                            dragCard = i;
                            if (getParent() != null) getParent().requestDisallowInterceptTouchEvent(true);
                            cb.onDrag(i, Math.round(x * 100f / w), Math.round(y * 100f / h), false);
                            invalidate();
                            return true;
                        }
                    }
                    break;
                case MotionEvent.ACTION_MOVE:
                    if (dragCard >= 0) {
                        int xp = Math.max(0, Math.min(100, Math.round((x - rects[dragCard].width() * 0.5f) * 100f / w)));
                        int yp = Math.max(0, Math.min(100, Math.round((y - rects[dragCard].height() * 0.5f) * 100f / h)));
                        cb.onDrag(dragCard, xp, yp, false);
                        invalidate();
                        return true;
                    }
                    break;
                case MotionEvent.ACTION_UP:
                case MotionEvent.ACTION_CANCEL:
                    if (dragCard >= 0) {
                        int idx = dragCard;
                        dragCard = -1;
                        if (getParent() != null) getParent().requestDisallowInterceptTouchEvent(false);
                        JSONObject cObj = cards.optJSONObject(idx);
                        cb.onDrag(idx, cObj != null ? cObj.optInt("x_pct", 50) : 50, cObj != null ? cObj.optInt("y_pct", 10) : 10, true);
                        invalidate();
                        return true;
                    }
                    break;
            }
            return false;
        }

        @Override
        protected void onDraw(Canvas c) {
            float w = getWidth(), h = getHeight();
            if (w <= 0 || h <= 0) return;
            JSONObject cfg = configRef[0];
            JSONArray cards = cfg.optJSONArray("cards");
            boolean isGhostDefault = (cards == null || cards.length() == 0);
            if (isGhostDefault) {
                cards = new JSONArray();
                cards.put(defaultCard(1, "next_prayer", 82, 8));
            }
            float dimMul = (cfg.optInt("oled_dim_pct", 100) / 100f) * (isGhostDefault ? 0.65f : 1.0f);
            float u = w / 360f;

            for (int i = 0; i < Math.min(cards.length(), MAX_CARDS); i++) {
                JSONObject card = cards.optJSONObject(i);
                if (card == null) continue;
                float scale = (float) card.optDouble("scale", 1.0);
                int opacity = card.optInt("opacity", 88);
                float alphaMul = Math.max(0.20f, Math.min(1f, (opacity / 100f) * dimMul));
                String type = card.optString("type", "next_prayer");
                String bgStyle = card.optString("bg_style", "glass");
                int accent = parseHex(card.optString("accent_color", "#D9B25F"), 0xFFD9B25F);

                float cw = Math.min(w * 0.46f, ("prayer_times".equals(type) || "composite".equals(type) ? 142f : 112f) * u * scale);
                float ch = Math.min(h * 0.46f, ("composite".equals(type) ? 56f : 38f) * u * scale);
                float cx = Math.max(4f * u, Math.min(w - cw - 4f * u, (w - cw) * (card.optInt("x_pct", 82) / 100f)));
                float cy = Math.max(4f * u, Math.min(h - ch - 4f * u, (h - ch) * (card.optInt("y_pct", 8) / 100f)));
                rects[i].set(cx, cy, cx + cw, cy + ch);

                float rad = Math.min(ch * 0.38f, 9f * u * scale);
                if (!"minimal".equals(bgStyle)) {
                    int baseA = Math.round(("solid".equals(bgStyle) ? 235 : 192) * alphaMul);
                    fillP.setColor((baseA << 24) | 0x0A1C22);
                    c.drawRoundRect(rects[i], rad, rad, fillP);
                }
                boolean sel = (i == selectedIdx[0]);
                rimP.setStrokeWidth(sel ? (1.8f * u) : (0.9f * u));
                rimP.setColor(sel ? accent : ((Math.round(130 * alphaMul) << 24) | (accent & 0xFFFFFF)));
                c.drawRoundRect(rects[i], rad, rad, rimP);

                // Content preview text using real TV preview_data when available
                String line1 = cardTypeLabel(theme, type);
                String line2 = previewLineFor(type);
                txtP.setTextAlign(Paint.Align.CENTER);
                txtP.setTypeface(theme.bold());
                txtP.setTextSize(Math.max(7.5f * u, 8.2f * u * scale));
                txtP.setColor((Math.round(240 * alphaMul) << 24) | (accent & 0xFFFFFF));
                c.drawText(line1, cx + cw * 0.5f, cy + ch * 0.42f, txtP);

                txtP.setTypeface(theme.semibold());
                txtP.setTextSize(Math.max(7f * u, 7.6f * u * scale));
                txtP.setColor((Math.round(245 * alphaMul) << 24) | 0xF5F1E8);
                c.drawText(line2, cx + cw * 0.5f, cy + ch * 0.78f, txtP);
            }
        }

        private String previewLineFor(String type) {
            JSONObject pd = previewDataRef[0];
            switch (type) {
                case "next_prayer": {
                    String n = pd.optString("next_prayer_name", theme.t("العصر", "Asr"));
                    String t = pd.optString("next_prayer_time", theme.t("٣:٢٢ م", "3:22 PM"));
                    return n + " · " + t;
                }
                case "clock_date": return pd.optString("clock", theme.t("١٢:٣٠ م", "12:30 PM"));
                case "weather": return pd.optString("temp", theme.t("٣٢°", "32°")) + " · " + pd.optString("place", theme.t("مكة", "Makkah"));
                case "device_status": return pd.optString("ram", "1.1/1.9 GB");
                case "prayer_times": return theme.t("الفجر · الظهر · العصر", "Fajr · Dhuhr · Asr");
                case "adhkar_verse": return theme.t("سُبْحَانَ اللَّهِ وَبِحَمْدِهِ", "SubhanAllah");
                case "composite": return theme.t("الساعة · الصلاة · الطقس", "Clock · Prayer · Weather");
                default: return theme.t("تذكير سِدرة", "Sidra Note");
            }
        }

        private static int parseHex(String s, int def) {
            if (s == null) return def;
            String t = s.trim();
            if (t.startsWith("#")) t = t.substring(1);
            if (t.length() == 6) {
                try { return 0xFF000000 | Integer.parseInt(t, 16); } catch (Exception ignored) {}
            }
            return def;
        }
    }
}
