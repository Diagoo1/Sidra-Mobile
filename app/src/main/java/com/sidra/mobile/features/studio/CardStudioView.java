package com.sidra.mobile.features.studio;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.drawable.Drawable;
import android.view.HapticFeedbackConstants;
import android.view.MotionEvent;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import com.sidra.mobile.app.AppController;
import com.sidra.mobile.designsystem.SidraPageHeader;
import com.sidra.mobile.designsystem.SidraSectionHeader;
import com.sidra.mobile.designsystem.buttons.SidraGlassButton;
import com.sidra.mobile.designsystem.controls.SidraChipGroup;
import com.sidra.mobile.designsystem.controls.SidraSegmentedControl;
import com.sidra.mobile.designsystem.controls.SidraSettingsRow;
import com.sidra.mobile.designsystem.glass.SidraGlassDrawable;
import com.sidra.mobile.designsystem.icons.SidraIcons;
import com.sidra.mobile.designsystem.theme.SidraTheme;
import com.sidra.mobile.designsystem.tokens.SidraTokens;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Deque;
import java.util.List;
import org.json.JSONArray;
import org.json.JSONObject;

/**
 * SIDRA TV Visual Card Studio V2 (100% Native Canvas):
 * - Authentic 16:9 SIDRA TV preview (scenic backdrop, greeting, real clock, rich icon cards, colored app dock)
 * - Direct touch Drag-and-Drop reordering right on the TV Canvas
 * - Interactive Resize Handle + 1x/2x span + Row 1/Row 2 assignment
 * - Full Undo / Redo history stack + Reset + Live Sync to /api/design & /api/layout
 */
public final class CardStudioView extends LinearLayout {
    private static final class CardSlot {
        String id, labelAr, labelEn, subAr, subEn, icon;
        boolean visible;
        int span; // 1 or 2
        int row;  // 0 or 1

        CardSlot(String id, String ar, String en, String sAr, String sEn, String icon, boolean visible, int span, int row) {
            this.id = id; this.labelAr = ar; this.labelEn = en;
            this.subAr = sAr; this.subEn = sEn; this.icon = icon;
            this.visible = visible; this.span = span; this.row = row;
        }
        CardSlot copy() { return new CardSlot(id, labelAr, labelEn, subAr, subEn, icon, visible, span, row); }
    }

    private static final class Snapshot {
        final List<CardSlot> cards;
        final boolean depthMode;
        final String clockSize;
        final int dockMax;
        Snapshot(List<CardSlot> c, boolean d, String clk, int dm) {
            this.cards = new ArrayList<>();
            for (CardSlot s : c) this.cards.add(s.copy());
            this.depthMode = d; this.clockSize = clk; this.dockMax = dm;
        }
    }

    private final AppController app;
    private final SidraTheme theme;
    private final List<CardSlot> cards = new ArrayList<>();
    private final List<String> dockAppNames = new ArrayList<>();
    private final List<String> dockAppPkgs = new ArrayList<>();
    private final java.util.Map<String, Bitmap> dockBitmaps = new java.util.HashMap<>();
    private Bitmap liveBackdrop = null;
    private boolean landscapeMode = false;
    private final Deque<Snapshot> undoStack = new ArrayDeque<>();
    private final Deque<Snapshot> redoStack = new ArrayDeque<>();
    private final TvPreviewCanvas previewCanvas;
    private final android.widget.FrameLayout previewHolder;
    private final ScrollView controlsScroll;
    private final LinearLayout controlsBox;
    private final LinearLayout workspaceRow;
    private final LinearLayout stickyApplyBar;
    private final SidraGlassButton btnExitFullscreen;

    private int selectedIdx = 0;
    private boolean depthMode = false;
    private boolean fullscreenPreview = false;
    private boolean showClock = true;
    private boolean showDate = true;
    private boolean showGreeting = true;
    private boolean showDock = true;
    private boolean showBanner = true;
    private boolean showQuick = true;
    private boolean showRecent = false;
    private String clockSize = "m";
    private int dockMax = 6;
    private boolean hasDraft = false;
    private boolean applying = false;
    private TextView syncPill;
    private String designRevision = "";
    private String liveClock = "12:30";
    private String liveGreeting = "";
    private String liveDateLine = "";

    public CardStudioView(Context ctx, AppController app, Runnable onClose) {
        super(ctx);
        this.app = app;
        this.theme = app.theme();
        setOrientation(VERTICAL);
        setLayoutDirection(theme.isArabic() ? LAYOUT_DIRECTION_RTL : LAYOUT_DIRECTION_LTR);
        int pad = SidraTokens.dp(ctx, 14);
        setPadding(pad, SidraTokens.dp(ctx, 10), pad, SidraTokens.dp(ctx, 12));

        // Header + Draft Status Row
        LinearLayout topRow = new LinearLayout(ctx);
        topRow.setOrientation(HORIZONTAL);
        topRow.setGravity(android.view.Gravity.CENTER_VERTICAL);
        SidraPageHeader hdr = new SidraPageHeader(ctx, theme, theme.t("محرر شاشة التلفزيون", "Visual TV Card Studio"), v -> {
            if (landscapeMode) { landscapeMode = false; app.setLandscape(false); }
            onClose.run();
        });
        topRow.addView(hdr, new LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f));
        LayoutParams tlp = new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT);
        tlp.bottomMargin = SidraTokens.dp(ctx, 6);
        addView(topRow, tlp);

        // Status Pill + Exit Fullscreen CTA
        LinearLayout statusRow = new LinearLayout(ctx);
        statusRow.setOrientation(HORIZONTAL);
        statusRow.setGravity(android.view.Gravity.CENTER_VERTICAL);
        syncPill = new TextView(ctx);
        syncPill.setTextSize(11.5f);
        syncPill.setTypeface(theme.semibold());
        syncPill.setPadding(SidraTokens.dp(ctx, 12), SidraTokens.dp(ctx, 5), SidraTokens.dp(ctx, 12), SidraTokens.dp(ctx, 5));
        statusRow.addView(syncPill, new LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT));

        btnExitFullscreen = new SidraGlassButton(ctx, theme, theme.t("إظهار الأدوات", "Show Controls"), "sliders_horizontal", false);
        btnExitFullscreen.setMinimumHeight(SidraTokens.dp(ctx, 36));
        btnExitFullscreen.setVisibility(GONE);
        btnExitFullscreen.setOnClickListener(v -> { fullscreenPreview = false; applyWorkspaceLayout(); rebuildControls(); });
        LayoutParams eflp = new LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT);
        eflp.setMarginStart(SidraTokens.dp(ctx, 10));
        statusRow.addView(btnExitFullscreen, eflp);

        LayoutParams splp = new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT);
        splp.bottomMargin = SidraTokens.dp(ctx, 8);
        addView(statusRow, splp);

        initDefaults();

        // Independent Portrait / Side-by-Side Landscape Workspace Container
        workspaceRow = new LinearLayout(ctx);
        previewHolder = new android.widget.FrameLayout(ctx);
        previewCanvas = new TvPreviewCanvas(ctx);
        previewHolder.addView(previewCanvas, new android.widget.FrameLayout.LayoutParams(
            LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT, android.view.Gravity.CENTER));

        controlsScroll = new ScrollView(ctx);
        controlsScroll.setVerticalScrollBarEnabled(false);
        controlsBox = new LinearLayout(ctx);
        controlsBox.setOrientation(VERTICAL);
        controlsScroll.addView(controlsBox, new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT));

        workspaceRow.addView(previewHolder);
        workspaceRow.addView(controlsScroll);
        addView(workspaceRow, new LayoutParams(LayoutParams.MATCH_PARENT, 0, 1f));

        // Sticky Pinned Apply Bar (always visible when unsaved draft exists!)
        stickyApplyBar = new LinearLayout(ctx);
        stickyApplyBar.setOrientation(HORIZONTAL);
        stickyApplyBar.setPadding(0, SidraTokens.dp(ctx, 8), 0, 0);
        SidraGlassButton stickySave = new SidraGlassButton(ctx, theme,
            theme.t("تطبيق التغييرات على التلفزيون", "Apply Changes to TV"), "check_bold", true);
        stickySave.setOnClickListener(v -> saveToTv());
        stickyApplyBar.addView(stickySave, new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT));
        stickyApplyBar.setVisibility(GONE);
        addView(stickyApplyBar, new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT));

        landscapeMode = getResources().getConfiguration().orientation == android.content.res.Configuration.ORIENTATION_LANDSCAPE;
        applyWorkspaceLayout();
        updateSyncBadge();
        rebuildControls();
        loadFromTv();
    }

    public void onOrientationChanged(boolean isLandscape) {
        this.landscapeMode = isLandscape;
        applyWorkspaceLayout();
        rebuildControls();
    }

    private void applyWorkspaceLayout() {
        Context ctx = getContext();
        btnExitFullscreen.setVisibility(fullscreenPreview ? VISIBLE : GONE);
        if (fullscreenPreview) {
            workspaceRow.setOrientation(VERTICAL);
            controlsScroll.setVisibility(GONE);
            LayoutParams plp = new LayoutParams(LayoutParams.MATCH_PARENT, 0, 1f);
            previewHolder.setLayoutParams(plp);
            previewCanvas.setLayoutParams(new android.widget.FrameLayout.LayoutParams(
                LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT, android.view.Gravity.CENTER));
        } else if (landscapeMode) {
            // Side-by-side Landscape Workspace: Exact locked 16:9 preview on start, controls beside it!
            workspaceRow.setOrientation(HORIZONTAL);
            controlsScroll.setVisibility(VISIBLE);
            LayoutParams plp = new LayoutParams(0, LayoutParams.MATCH_PARENT, 1.32f);
            plp.setMarginEnd(SidraTokens.dp(ctx, 14));
            previewHolder.setLayoutParams(plp);
            previewCanvas.setLayoutParams(new android.widget.FrameLayout.LayoutParams(
                LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT, android.view.Gravity.CENTER));
            controlsScroll.setLayoutParams(new LayoutParams(0, LayoutParams.MATCH_PARENT, 1f));
        } else {
            // Portrait Workspace: Exact locked 16:9 preview on top, controls below
            workspaceRow.setOrientation(VERTICAL);
            controlsScroll.setVisibility(VISIBLE);
            LayoutParams plp = new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT);
            plp.bottomMargin = SidraTokens.dp(ctx, 10);
            previewHolder.setLayoutParams(plp);
            previewCanvas.setLayoutParams(new android.widget.FrameLayout.LayoutParams(
                LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT, android.view.Gravity.CENTER));
            controlsScroll.setLayoutParams(new LayoutParams(LayoutParams.MATCH_PARENT, 0, 1f));
        }
        previewCanvas.requestLayout();
        previewCanvas.invalidate();
    }

    private void initDefaults() {
        cards.clear();
        cards.add(new CardSlot("prayer", "مواقيت الصلاة", "Prayer Times", "الفجر · الظهر · العصر", "Prayer Schedule", "mosque", true, 1, 0));
        cards.add(new CardSlot("verse", "المصحف الشريف", "Holy Mushaf", "تابع القراءة", "Continue Reading", "book_open_text", true, 1, 0));
        cards.add(new CardSlot("adhkar", "الأذكار اليومية", "Daily Adhkar", "أذكار الصباح والمساء", "Morning & Evening", "sun_horizon", true, 2, 1));
        cards.add(new CardSlot("weather", "حالة الطقس", "Weather", "الطقس والحرارة", "Local Forecast", "cloud_sun", true, 1, 0));
        cards.add(new CardSlot("device", "حالة الجهاز", "Device Health", "الذاكرة والمساحة", "RAM & Storage", "hard_drives", true, 1, 1));
        selectedIdx = 0;
    }

    private void updateSyncBadge() {
        if (syncPill == null) return;
        Context ctx = getContext();
        if (!app.isConnected()) {
            syncPill.setText(theme.t("وضع المعاينة المحلية (بدون اتصال)", "Local Preview Mode (Offline)"));
            syncPill.setTextColor(SidraTokens.GOLD_WELCOME);
        } else if (applying) {
            syncPill.setText(theme.t("جارٍ تطبيق التعديلات على التلفزيون…", "Applying changes to TV…"));
            syncPill.setTextColor(theme.accent());
        } else if (hasDraft) {
            syncPill.setText(theme.t("مسودة غير محفوظة — اضغط تطبيق للحفظ", "Unsaved Draft — Tap Apply to sync"));
            syncPill.setTextColor(SidraTokens.GOLD_WELCOME);
        } else {
            syncPill.setText(theme.t("متزامن مع حالة التلفزيون المؤكدة ✓", "Synced with confirmed TV state ✓"));
            syncPill.setTextColor(SidraTokens.SEM_OK);
        }
        syncPill.setBackground(new SidraGlassDrawable(ctx, SidraGlassDrawable.Tier.SURFACE, theme.accent(), SidraTokens.R_PILL));
        if (stickyApplyBar != null) {
            stickyApplyBar.setVisibility((hasDraft && app.isConnected() && !fullscreenPreview) ? VISIBLE : GONE);
        }
    }

    private void pushUndo() {
        hasDraft = true;
        updateSyncBadge();
        undoStack.push(new Snapshot(cards, depthMode, clockSize, dockMax));
        if (undoStack.size() > 25) undoStack.removeLast();
        redoStack.clear();
    }

    private void applySnapshot(Snapshot s) {
        cards.clear();
        for (CardSlot c : s.cards) cards.add(c.copy());
        depthMode = s.depthMode;
        clockSize = s.clockSize;
        dockMax = s.dockMax;
        if (selectedIdx >= cards.size()) selectedIdx = 0;
        previewCanvas.invalidate();
        rebuildControls();
    }

    private void loadFromTv() {
        if (!app.isConnected()) return;
        app.api().designGet(app.currentIp(), r -> {
            if (r == null || r.optBoolean("offline") || r.optBoolean("auth") || r.optBoolean("locked")) return;
            designRevision = r.optString("revision", "");
            hasDraft = false;
            applying = false;
            updateSyncBadge();
            JSONObject vals = r.optJSONObject("values");
            if (vals != null) {
                depthMode = !vals.optString("depth_home", "").isEmpty();
                showClock = !"0".equals(vals.optString("show_clock", "1"));
                showDate = !"0".equals(vals.optString("show_date", "1"));
                showGreeting = !"0".equals(vals.optString("show_greeting", "1"));
                showDock = !"0".equals(vals.optString("show_dock", "1"));
                showBanner = !"0".equals(vals.optString("show_banner", "1"));
                showQuick = !"0".equals(vals.optString("show_quick", "1"));
                showRecent = "1".equals(vals.optString("show_recent", "0"));
                int cs = 100;
                try { cs = Integer.parseInt(vals.optString("home_clock_size", "100")); } catch (NumberFormatException ignored) {}
                clockSize = cs <= 80 ? "s" : (cs >= 140 ? "l" : "m");
                int dc = 0;
                try { dc = Integer.parseInt(vals.optString("dock_count", "0")); } catch (NumberFormatException ignored) {}
                dockMax = (dc >= 4 && dc <= 8) ? dc : 6;
                for (CardSlot c : cards) {
                    String key = "show_" + c.id;
                    if (vals.has(key)) c.visible = "1".equals(vals.optString(key, "1"));
                }
            }
            previewCanvas.invalidate();
            rebuildControls();
        });
        app.api().homeLive(app.currentIp(), live -> {
            if (live == null || !live.optBoolean("ok")) return;
            String clk = theme.isArabic() ? live.optString("clock", "") : live.optString("clock_en", live.optString("clock", ""));
            if (!clk.isEmpty()) liveClock = clk;
            liveGreeting = theme.isArabic() ? live.optString("greeting", "") : live.optString("greeting_en", live.optString("greeting", ""));
            String g = theme.isArabic() ? live.optString("gregorian", "") : live.optString("gregorian_en", live.optString("gregorian", ""));
            String hj = theme.isArabic() ? live.optString("hijri", "") : live.optString("hijri_en", live.optString("hijri", ""));
            liveDateLine = g.isEmpty() ? hj : (hj.isEmpty() ? g : (g + " · " + hj));

            String nextAr = live.optString("next_prayer_ar", ""), nextEn = live.optString("next_prayer_en", "");
            String nextTAr = live.optString("next_prayer_time", "");
            String nextTEn = live.optString("next_prayer_time_en", nextTAr);
            JSONObject wx = live.optJSONObject("weather");
            String vTxt = live.optString("verse_text", ""), vRef = live.optString("verse_ref", "");
            String dhTxt = live.optString("adhkar_text", "");
            int ramU = live.optInt("ram_used_mb", 0), ramT = live.optInt("ram_total_mb", 0);

            for (CardSlot slot : cards) {
                if ("prayer".equals(slot.id)) {
                    if (!nextTAr.isEmpty()) {
                        slot.subAr = "القادمة: " + nextAr + " " + nextTAr;
                        slot.subEn = "Next: " + nextEn + " " + nextTEn;
                    }
                } else if ("verse".equals(slot.id) && !vTxt.isEmpty()) {
                    slot.subAr = vTxt.length() > 26 ? vTxt.substring(0, 25) + "…" : vTxt;
                    slot.subEn = !vRef.isEmpty() ? vRef : slot.subAr;
                } else if ("adhkar".equals(slot.id) && !dhTxt.isEmpty()) {
                    String sh = dhTxt.length() > 30 ? dhTxt.substring(0, 29) + "…" : dhTxt;
                    slot.subAr = sh; slot.subEn = sh;
                } else if ("weather".equals(slot.id) && wx != null) {
                    String wStr = wx.optInt("temp", 0) + "° " + wx.optString("desc", "");
                    slot.subAr = wStr; slot.subEn = wStr;
                } else if ("device".equals(slot.id) && ramT > 0) {
                    String dStr = String.format(java.util.Locale.US, "RAM %.1f / %.1f GB", ramU / 1024f, ramT / 1024f);
                    slot.subAr = dStr; slot.subEn = dStr;
                }
            }
            previewCanvas.invalidate();
        });
        app.api().getApps(app.currentIp(), r -> {
            if (r == null) return;
            JSONArray items = r.optJSONArray("items");
            if (items != null) {
                dockAppNames.clear();
                dockAppPkgs.clear();
                for (int i = 0; i < Math.min(items.length(), 8); i++) {
                    JSONObject a = items.optJSONObject(i);
                    if (a != null) {
                        String pkg = a.optString("p", "");
                        dockAppNames.add(a.optString("n", ""));
                        dockAppPkgs.add(pkg);
                        app.assets().loadAppIcon(app.currentIp(), pkg, bmp -> {
                            if (bmp != null) {
                                dockBitmaps.put(pkg, bmp);
                                previewCanvas.invalidate();
                            }
                        });
                    }
                }
                previewCanvas.invalidate();
            }
        });
        app.assets().loadBackdrop(app.currentIp(), true, bmp -> {
            if (bmp != null) {
                liveBackdrop = bmp;
                previewCanvas.invalidate();
            }
        });
    }

    private static String iconForCard(String id) {
        if (id.contains("pray")) return "mosque";
        if (id.contains("quran") || id.contains("mushaf") || id.contains("verse")) return "book_open_text";
        if (id.contains("photo") || id.contains("pic")) return "image";
        if (id.contains("weather")) return "cloud_sun";
        if (id.contains("device")) return "hard_drives";
        if (id.contains("khatma")) return "users_three";
        return "sun_horizon";
    }

    private void saveToTv() {
        if (!app.isConnected()) {
            app.toast(theme.t("تم تحديث المعاينة (وضع المعاينة)", "Preview updated (preview mode)"));
            return;
        }
        applying = true;
        updateSyncBadge();
        try {
            JSONObject changes = new JSONObject();
            String clkNum = "s".equals(clockSize) ? "80" : ("l".equals(clockSize) ? "140" : "100");
            changes.put("home_clock_size", clkNum);
            changes.put("dock_count", String.valueOf(Math.max(4, Math.min(8, dockMax))));
            changes.put("show_clock", showClock ? "1" : "0");
            changes.put("show_date", showDate ? "1" : "0");
            changes.put("show_greeting", showGreeting ? "1" : "0");
            changes.put("show_dock", showDock ? "1" : "0");
            changes.put("show_banner", showBanner ? "1" : "0");
            changes.put("show_quick", showQuick ? "1" : "0");
            changes.put("show_recent", showRecent ? "1" : "0");
            for (CardSlot c : cards) {
                changes.put("show_" + c.id, c.visible ? "1" : "0");
            }
            JSONObject dPayload = new JSONObject()
                .put("revision", designRevision)
                .put("changes", changes);
            app.api().designPost(app.currentIp(), dPayload, r -> {
                applying = false;
                if (r != null && r.optBoolean("ok")) {
                    hasDraft = false;
                    updateSyncBadge();
                    app.toast(theme.t("تم حفظ وتطبيق تصميم التلفزيون بنجاح", "TV design saved & applied live"));
                    loadFromTv();
                } else if (r != null && r.optBoolean("stale")) {
                    updateSyncBadge();
                    app.toast(theme.t("تغيّر التصميم على التلفزيون، جارٍ التحديث…", "TV design changed; refreshing…"));
                    loadFromTv();
                } else if (r != null && r.optBoolean("locked")) {
                    updateSyncBadge();
                    app.toast(theme.t("افتح صلاحية التعديل من التلفزيون أولًا", "Allow editing on TV first"));
                } else {
                    updateSyncBadge();
                    app.toast(theme.t("تعذّر حفظ التصميم على التلفزيون", "Could not sync design to TV"));
                }
            });
        } catch (Exception ignored) { applying = false; updateSyncBadge(); }
    }

    private void rebuildControls() {
        controlsBox.removeAllViews();
        Context ctx = getContext();

        // Undo / Redo / Reset Toolbar
        LinearLayout histBar = new LinearLayout(ctx);
        histBar.setOrientation(HORIZONTAL);
        SidraGlassButton bUndo = new SidraGlassButton(ctx, theme, theme.t("تراجع", "Undo"), "arrow_u_up_left", false);
        bUndo.setAlpha(undoStack.isEmpty() ? 0.45f : 1f);
        bUndo.setOnClickListener(v -> {
            if (undoStack.isEmpty()) return;
            redoStack.push(new Snapshot(cards, depthMode, clockSize, dockMax));
            applySnapshot(undoStack.pop());
        });
        SidraGlassButton bRedo = new SidraGlassButton(ctx, theme, theme.t("إعادة", "Redo"), "caret_left", false);
        bRedo.setAlpha(redoStack.isEmpty() ? 0.45f : 1f);
        bRedo.setOnClickListener(v -> {
            if (redoStack.isEmpty()) return;
            undoStack.push(new Snapshot(cards, depthMode, clockSize, dockMax));
            applySnapshot(redoStack.pop());
        });
        SidraGlassButton bReset = new SidraGlassButton(ctx, theme, theme.t("افتراضي", "Reset"), "sparkle", false);
        bReset.setOnClickListener(v -> {
            pushUndo();
            initDefaults();
            depthMode = false; clockSize = "m"; dockMax = 6;
            previewCanvas.invalidate();
            rebuildControls();
            app.toast(theme.t("تمت استعادة التصميم الافتراضي", "Reset to default layout"));
        });
        LayoutParams hp1 = new LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f); hp1.setMarginEnd(SidraTokens.dp(ctx, 8));
        histBar.addView(bUndo, hp1);
        histBar.addView(bRedo, new LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f));
        addSpaced(ctx, controlsBox, histBar, 8);

        // Landscape + Fullscreen Preview row (2 spacious buttons -> zero text clipping in Portrait or Landscape!)
        LinearLayout extraBar = new LinearLayout(ctx);
        extraBar.setOrientation(HORIZONTAL);
        SidraGlassButton bLand = new SidraGlassButton(ctx, theme,
            landscapeMode ? theme.t("وضع عمودي", "Portrait") : theme.t("وضع أفقي", "Landscape"), "television", false);
        bLand.setOnClickListener(v -> {
            landscapeMode = !landscapeMode;
            app.setLandscape(landscapeMode);
            applyWorkspaceLayout();
            rebuildControls();
        });
        SidraGlassButton bFull = new SidraGlassButton(ctx, theme,
            theme.t("ملء الشاشة", "Fullscreen"), "sparkle", false);
        bFull.setOnClickListener(v -> {
            fullscreenPreview = !fullscreenPreview;
            applyWorkspaceLayout();
            rebuildControls();
        });
        LayoutParams ep1 = new LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f); ep1.setMarginEnd(SidraTokens.dp(ctx, 8));
        extraBar.addView(bLand, ep1);
        extraBar.addView(bFull, new LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f));
        addSpaced(ctx, controlsBox, extraBar, 8);

        // Import Family Photo + Reset Default row (2 spacious buttons -> zero clipping!)
        LinearLayout utilBar = new LinearLayout(ctx);
        utilBar.setOrientation(HORIZONTAL);
        SidraGlassButton bPhoto = new SidraGlassButton(ctx, theme,
            theme.t("صورة للبيت", "TV Photo"), "image", false);
        bPhoto.setOnClickListener(v -> app.pickPhotoForTv());
        LayoutParams up1 = new LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f); up1.setMarginEnd(SidraTokens.dp(ctx, 8));
        utilBar.addView(bPhoto, up1);
        utilBar.addView(bReset, new LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f));
        addSpaced(ctx, controlsBox, utilBar, 12);

        // Selected Card Toolbar
        if (!cards.isEmpty()) {
            CardSlot sel = cards.get(selectedIdx);
            controlsBox.addView(SidraSectionHeader.create(ctx, theme,
                theme.t("الكارت المحدد (اسحب على المعاينة للترتيب): ", "Selected Card (Drag on preview to reorder): ")
                    + (theme.isArabic() ? sel.labelAr : sel.labelEn), true));

            LinearLayout bar = new LinearLayout(ctx);
            bar.setOrientation(HORIZONTAL);
            SidraGlassButton bSize = new SidraGlassButton(ctx, theme,
                sel.span == 2 ? theme.t("حجم عادي 1x", "1x Width") : theme.t("حجم عريض 2x", "2x Wide"), "sliders_horizontal", false);
            bSize.setOnClickListener(v -> {
                pushUndo();
                sel.span = (sel.span == 2) ? 1 : 2;
                previewCanvas.invalidate();
                rebuildControls();
            });
            SidraGlassButton bRow = new SidraGlassButton(ctx, theme,
                sel.row == 0 ? theme.t("انقل للصف ٢", "Move Row 2") : theme.t("انقل للصف ١", "Move Row 1"), "squares_four", false);
            bRow.setOnClickListener(v -> {
                pushUndo();
                sel.row = (sel.row == 0) ? 1 : 0;
                previewCanvas.invalidate();
                rebuildControls();
            });
            LayoutParams bp1 = new LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f); bp1.setMarginEnd(SidraTokens.dp(ctx, 8));
            bar.addView(bSize, bp1);
            bar.addView(bRow, new LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f));
            addSpaced(ctx, controlsBox, bar, 10);

            // All cards quick add/remove chips
            String[][] cardOpts = new String[cards.size()][2];
            for (int i = 0; i < cards.size(); i++) {
                CardSlot c = cards.get(i);
                cardOpts[i][0] = String.valueOf(i);
                cardOpts[i][1] = (c.visible ? "✓ " : "+ ") + (theme.isArabic() ? c.labelAr : c.labelEn);
            }
            addSpaced(ctx, controlsBox, new SidraChipGroup(ctx, theme,
                theme.t("إضافة أو إخفاء الكروت", "Add / Toggle Cards"), String.valueOf(selectedIdx), cardOpts, val -> {
                    int idx = Integer.parseInt(val);
                    if (idx == selectedIdx) {
                        pushUndo();
                        cards.get(idx).visible = !cards.get(idx).visible;
                    } else {
                        selectedIdx = idx;
                        if (!cards.get(idx).visible) {
                            pushUndo();
                            cards.get(idx).visible = true;
                        }
                    }
                    previewCanvas.invalidate();
                    rebuildControls();
                }), 12);
        }

        // Layout Mode: Normal vs Depth
        controlsBox.addView(SidraSectionHeader.create(ctx, theme, theme.t("نمط التخطيط", "Layout Style"), false));
        addSpaced(ctx, controlsBox, new SidraSegmentedControl(ctx, theme, depthMode ? "depth" : "normal",
            new String[][]{{"normal", theme.t("عادي", "Normal")}, {"depth", theme.t("عمق (Depth)", "Depth")}},
            val -> { pushUndo(); depthMode = "depth".equals(val); previewCanvas.invalidate(); rebuildControls(); }), 12);

        // Clock Size
        addSpaced(ctx, controlsBox, new SidraChipGroup(ctx, theme, theme.t("حجم الساعة", "Clock Size"), clockSize,
            new String[][]{{"s", theme.t("صغيرة", "Small")}, {"m", theme.t("متوسطة", "Medium")}, {"l", theme.t("كبيرة", "Large")}},
            val -> { pushUndo(); clockSize = val; previewCanvas.invalidate(); rebuildControls(); }), 12);

        // Dock Capacity
        addSpaced(ctx, controlsBox, new SidraChipGroup(ctx, theme, theme.t("سعة الدوك السفلي", "TV Dock Capacity"), String.valueOf(dockMax),
            new String[][]{{"5", "5"}, {"6", "6"}, {"7", "7"}, {"8", "8"}},
            val -> { pushUndo(); dockMax = Integer.parseInt(val); previewCanvas.invalidate(); rebuildControls(); }), 12);

        // All Real TV Home Screen Elements Visibility
        controlsBox.addView(SidraSectionHeader.create(ctx, theme, theme.t("عناصر شاشة التلفزيون", "TV Screen Elements"), false));
        addSpaced(ctx, controlsBox, SidraSettingsRow.toggle(ctx, theme, null,
            theme.t("إظهار الساعة", "Show TV Clock"), "", showClock, v -> { pushUndo(); showClock = !showClock; previewCanvas.invalidate(); rebuildControls(); }), 8);
        addSpaced(ctx, controlsBox, SidraSettingsRow.toggle(ctx, theme, null,
            theme.t("إظهار التاريخ الهجري والميلادي", "Show Date"), "", showDate, v -> { pushUndo(); showDate = !showDate; previewCanvas.invalidate(); rebuildControls(); }), 8);
        addSpaced(ctx, controlsBox, SidraSettingsRow.toggle(ctx, theme, null,
            theme.t("إظهار رسالة الترحيب", "Show Greeting"), "", showGreeting, v -> { pushUndo(); showGreeting = !showGreeting; previewCanvas.invalidate(); rebuildControls(); }), 8);
        addSpaced(ctx, controlsBox, SidraSettingsRow.toggle(ctx, theme, null,
            theme.t("إظهار شريط التطبيقات السفلي (الدوك)", "Show Bottom App Dock"), "", showDock, v -> { pushUndo(); showDock = !showDock; previewCanvas.invalidate(); rebuildControls(); }), 8);
        addSpaced(ctx, controlsBox, SidraSettingsRow.toggle(ctx, theme, null,
            theme.t("إظهار شريط الإشعارات والبنر", "Show Status Banner"), "", showBanner, v -> { pushUndo(); showBanner = !showBanner; rebuildControls(); }), 8);
        addSpaced(ctx, controlsBox, SidraSettingsRow.toggle(ctx, theme, null,
            theme.t("إظهار الاختصارات السريعة", "Show Quick Bar"), "", showQuick, v -> { pushUndo(); showQuick = !showQuick; rebuildControls(); }), 8);
        addSpaced(ctx, controlsBox, SidraSettingsRow.toggle(ctx, theme, null,
            theme.t("إظهار التطبيقات الأخيرة", "Show Recent Apps"), "", showRecent, v -> { pushUndo(); showRecent = !showRecent; rebuildControls(); }), 14);

        // Save CTA
        SidraGlassButton saveBtn = new SidraGlassButton(ctx, theme,
            theme.t("تطبيق وحفظ على التلفزيون", "Apply & Sync to TV"), "check_bold", true);
        saveBtn.setOnClickListener(v -> saveToTv());
        addSpaced(ctx, controlsBox, saveBtn, 16);
    }

    private static void addSpaced(Context ctx, LinearLayout parent, View v, int bottomDp) {
        LayoutParams lp = new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = SidraTokens.dp(ctx, bottomDp);
        parent.addView(v, lp);
    }

    /* Authentic Locked 16:9 SIDRA TV Interactive Canvas V4 with Live Card Data, Drag-and-Drop & Resize Handle */
    private final class TvPreviewCanvas extends View {
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint txt = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final List<RectF> cardRects = new ArrayList<>();
        private final List<Integer> cardIndices = new ArrayList<>();
        private final RectF resizeHandleRect = new RectF();
        private final RectF fullRect = new RectF();
        private final RectF rimRect = new RectF();
        private final RectF tmpRect = new RectF();
        private final Path clipPath = new Path();
        private boolean dragging = false;
        private float dragX = 0f;

        TvPreviewCanvas(Context ctx) {
            super(ctx);
            txt.setTypeface(theme.bold());
            txt.setTextAlign(Paint.Align.CENTER);
            setFocusable(true);
            setContentDescription(theme.t("معاينة تفاعلية لشاشة تلفزيون سِدرة بنسبة 16 إلى 9؛ اسحب لترتيب الكروت", "Interactive 16:9 Sidra TV screen preview; drag cards to reorder"));
        }

        @Override
        protected void onMeasure(int wSpec, int hSpec) {
            int availW = MeasureSpec.getSize(wSpec);
            int availH = MeasureSpec.getSize(hSpec);
            int hMode = MeasureSpec.getMode(hSpec);
            int w = availW;
            int h = Math.round(w * 9f / 16f);
            // Strictly enforce true 16:9 aspect ratio in BOTH Portrait and Landscape (zero 4:1 stretching!)
            if (hMode != MeasureSpec.UNSPECIFIED && availH > 0 && h > availH) {
                h = availH;
                w = Math.round(h * 16f / 9f);
            }
            setMeasuredDimension(Math.max(SidraTokens.dp(getContext(), 160), w), Math.max(SidraTokens.dp(getContext(), 90), h));
        }

        @Override
        protected void onSizeChanged(int w, int h, int oldw, int oldh) {
            float rad = SidraTokens.dpf(getContext(), 16);
            fullRect.set(0, 0, w, h);
            rimRect.set(1, 1, w - 1, h - 1);
            clipPath.reset();
            clipPath.addRoundRect(fullRect, rad, rad, Path.Direction.CW);
        }

        @Override
        public boolean onTouchEvent(MotionEvent ev) {
            float x = ev.getX(), y = ev.getY();
            int a = ev.getActionMasked();
            if (a == MotionEvent.ACTION_DOWN) {
                if (resizeHandleRect.contains(x, y) && selectedIdx < cards.size()) {
                    pushUndo();
                    CardSlot sel = cards.get(selectedIdx);
                    sel.span = (sel.span == 2) ? 1 : 2;
                    performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY);
                    invalidate();
                    rebuildControls();
                    return true;
                }
                for (int i = 0; i < cardRects.size(); i++) {
                    if (cardRects.get(i).contains(x, y)) {
                        selectedIdx = cardIndices.get(i);
                        dragging = true;
                        dragX = x;
                        getParent().requestDisallowInterceptTouchEvent(true);
                        invalidate();
                        rebuildControls();
                        return true;
                    }
                }
            } else if (a == MotionEvent.ACTION_MOVE && dragging) {
                dragX = x;
                for (int i = 0; i < cardRects.size(); i++) {
                    int targetIdx = cardIndices.get(i);
                    if (targetIdx != selectedIdx && cardRects.get(i).contains(x, cardRects.get(i).centerY())) {
                        pushUndo();
                        Collections.swap(cards, selectedIdx, targetIdx);
                        selectedIdx = targetIdx;
                        performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK);
                        rebuildControls();
                        break;
                    }
                }
                invalidate();
                return true;
            } else if (a == MotionEvent.ACTION_UP || a == MotionEvent.ACTION_CANCEL) {
                if (dragging) {
                    dragging = false;
                    getParent().requestDisallowInterceptTouchEvent(false);
                    invalidate();
                }
                return true;
            }
            return true;
        }

        @Override
        protected void onDraw(Canvas c) {
            float w = getWidth(), h = getHeight();
            if (w <= 0 || h <= 0) return;
            float rad = SidraTokens.dpf(getContext(), 16);

            // 1. ACTUAL TV Backdrop Bitmap (fetched from /api/backdrop) with cached clipPath
            c.save();
            c.clipPath(clipPath);
            if (liveBackdrop != null && !liveBackdrop.isRecycled()) {
                c.drawBitmap(liveBackdrop, null, fullRect, p);
                p.setStyle(Paint.Style.FILL);
                p.setColor(depthMode ? 0x3C08191E : 0x5408191E);
                c.drawRect(fullRect, p);
            } else {
                p.setStyle(Paint.Style.FILL);
                p.setShader(new LinearGradient(0, 0, w, h,
                    depthMode ? 0xFF1D4D54 : 0xFF14353B, 0xFF07161B, Shader.TileMode.CLAMP));
                c.drawRect(fullRect, p);
                p.setShader(null);
            }
            c.restore();

            // Outer TV frame rim
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(SidraTokens.dpf(getContext(), 1.4f));
            p.setColor(0x42FFFFFF);
            c.drawRoundRect(rimRect, rad, rad, p);

            // 2. Greeting + Authentic SIDRA TV Live Clock (Right-aligned in RTL, Left in LTR, Centered in Depth)
            p.setStyle(Paint.Style.FILL);
            float clkX = depthMode ? (w * 0.5f) : (theme.isArabic() ? (w * 0.83f) : (w * 0.17f));
            txt.setTextAlign(Paint.Align.CENTER);
            if (showGreeting) {
                txt.setTypeface(theme.regular());
                txt.setColor(0xD8F4F8F7);
                txt.setTextSize(SidraTokens.dpf(getContext(), 8.5f));
                String greet = !liveGreeting.isEmpty() ? liveGreeting : theme.t("السلام عليكم", "Peace be upon you");
                c.drawText(greet, clkX, h * 0.12f, txt);
            }
            if (showClock) {
                txt.setTypeface(theme.bold());
                txt.setColor(0xFFF5F9F9);
                float clkScale = "l".equals(clockSize) ? 0.21f : ("s".equals(clockSize) ? 0.13f : 0.17f);
                txt.setTextSize(h * clkScale);
                c.drawText(liveClock, clkX, h * (depthMode ? 0.34f : 0.28f), txt);
                if (showDate && !liveDateLine.isEmpty()) {
                    txt.setTypeface(theme.regular());
                    txt.setColor(0xB8D4E4E6);
                    txt.setTextSize(SidraTokens.dpf(getContext(), 7.5f));
                    c.drawText(liveDateLine, clkX, h * (depthMode ? 0.42f : 0.35f), txt);
                }
            }

            // 3. Multi-row Live Content Glass Cards
            cardRects.clear();
            cardIndices.clear();
            resizeHandleRect.setEmpty();
            boolean hasRow2 = hasVisibleInRow(1);
            float cardsTop = depthMode ? h * 0.47f : h * 0.39f;
            float cardsBot = showDock ? h * 0.77f : h * 0.92f;
            if (hasRow2) {
                float mid = (cardsTop + cardsBot) * 0.5f;
                drawCardRow(c, 0, w, cardsTop, mid - h * 0.015f);
                drawCardRow(c, 1, w, mid + h * 0.015f, cardsBot);
            } else {
                drawCardRow(c, 0, w, cardsTop, cardsBot);
            }

            // 4. Authentic TV Glass App Dock at Bottom (respects showDock)
            if (!showDock) return;
            float dockW = w * 0.74f, dockH = h * 0.15f;
            float dl = (w - dockW) * 0.5f, dt = h * 0.81f;
            tmpRect.set(dl, dt, dl + dockW, dt + dockH);
            p.setStyle(Paint.Style.FILL);
            p.setColor(0x66051318);
            c.drawRoundRect(tmpRect, dockH * 0.5f, dockH * 0.5f, p);
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(1f);
            p.setColor(0x32FFFFFF);
            c.drawRoundRect(tmpRect, dockH * 0.5f, dockH * 0.5f, p);

            int[] appColors = {0xFFE8B86D, 0xFF62C8B0, 0xFF7FA6F6, 0xFFB695F4, 0xFFEA7C8C, 0xFF68BBE3, 0xFF8CD790, 0xFFF29C6B};
            float slot = dockW / (dockMax + 0.6f);
            float tile = Math.min(dockH * 0.70f, slot * 0.72f);
            float startX = dl + (dockW - (dockMax * slot)) * 0.5f + (slot - tile) * 0.5f;
            float ty = dt + (dockH - tile) * 0.5f;
            p.setStyle(Paint.Style.FILL);
            for (int i = 0; i < dockMax; i++) {
                float tx = startX + i * slot;
                tmpRect.set(tx, ty, tx + tile, ty + tile);
                Bitmap appBmp = (i < dockAppPkgs.size()) ? dockBitmaps.get(dockAppPkgs.get(i)) : null;
                if (appBmp != null && !appBmp.isRecycled()) {
                    c.drawBitmap(appBmp, null, tmpRect, p);
                } else {
                    p.setStyle(Paint.Style.FILL);
                    p.setColor(0x46153C43);
                    c.drawRoundRect(tmpRect, 7f, 7f, p);
                    p.setStyle(Paint.Style.STROKE);
                    p.setStrokeWidth(1f);
                    p.setColor(0x38FFFFFF);
                    c.drawRoundRect(tmpRect, 7f, 7f, p);
                    Drawable fallbackIc = SidraIcons.get(getContext(), "squares_four", SidraTokens.INK);
                    if (fallbackIc != null) {
                        int padI = Math.round(tile * 0.22f);
                        fallbackIc.setBounds(Math.round(tx) + padI, Math.round(ty) + padI,
                            Math.round(tx + tile) - padI, Math.round(ty + tile) - padI);
                        fallbackIc.draw(c);
                    }
                }
            }
        }

        private boolean hasVisibleInRow(int row) {
            for (CardSlot s : cards) if (s.visible && s.row == row) return true;
            return false;
        }

        private void drawCardRow(Canvas c, int row, float w, float topY, float botY) {
            int totalSpan = 0, count = 0;
            for (CardSlot s : cards) if (s.visible && s.row == row) { totalSpan += s.span; count++; }
            if (totalSpan == 0) return;
            float padX = w * 0.055f, gap = w * 0.022f;
            float availW = w - padX * 2 - gap * Math.max(0, count - 1);
            float curX = padX;

            for (int i = 0; i < cards.size(); i++) {
                CardSlot s = cards.get(i);
                if (!s.visible || s.row != row) continue;
                float cw = availW * ((float) s.span / totalSpan);
                RectF r = new RectF(curX, topY, curX + cw, botY);
                cardRects.add(r);
                cardIndices.add(i);

                boolean sel = (i == selectedIdx);
                RectF drawR = (sel && dragging) ? new RectF(dragX - cw * 0.5f, topY - 4f, dragX + cw * 0.5f, botY - 4f) : r;

                p.setStyle(Paint.Style.FILL);
                p.setColor(sel ? 0x42EDC478 : 0x24FFFFFF);
                c.drawRoundRect(drawR, 12f, 12f, p);
                p.setStyle(Paint.Style.STROKE);
                p.setStrokeWidth(SidraTokens.dpf(getContext(), sel ? 2f : 1f));
                p.setColor(sel ? 0xFFEDC478 : 0x36FFFFFF);
                c.drawRoundRect(drawR, 12f, 12f, p);

                // Card Phosphor Icon + Title + Live Sub-info (proportional to card height -> zero overlap in Portrait or Landscape)
                float ch = drawR.height();
                Drawable ic = SidraIcons.get(getContext(), s.icon, sel ? 0xFFEDC478 : 0xFFDCE1E9);
                int isz = Math.max(SidraTokens.dp(getContext(), 9), Math.round(Math.min(SidraTokens.dpf(getContext(), 12.5f), ch * 0.24f)));
                if (ic != null) {
                    int ix = Math.round(drawR.centerX() - isz * 0.5f);
                    int iy = Math.round(drawR.top + ch * 0.08f);
                    ic.setBounds(ix, iy, ix + isz, iy + isz);
                    ic.draw(c);
                }
                p.setStyle(Paint.Style.FILL);
                txt.setTypeface(theme.bold());
                txt.setColor(0xFFF4F8F7);
                txt.setTextSize(Math.min(SidraTokens.dpf(getContext(), 9.2f), ch * 0.22f));
                c.drawText(theme.isArabic() ? s.labelAr : s.labelEn, drawR.centerX(), drawR.top + ch * 0.62f, txt);

                String sub = theme.isArabic() ? s.subAr : s.subEn;
                if (sub != null && !sub.isEmpty() && ch > SidraTokens.dpf(getContext(), 32)) {
                    txt.setTypeface(theme.regular());
                    txt.setColor(0xD8D4E6E8);
                    txt.setTextSize(Math.min(SidraTokens.dpf(getContext(), 7.3f), ch * 0.17f));
                    String trimmed = sub.length() > 26 ? sub.substring(0, 25) + "…" : sub;
                    c.drawText(trimmed, drawR.centerX(), drawR.bottom - ch * 0.11f, txt);
                }

                // Interactive Resize Handle on selected card's right edge
                if (sel && !dragging) {
                    float hSz = SidraTokens.dpf(getContext(), 7);
                    resizeHandleRect.set(drawR.right - hSz * 2, drawR.centerY() - hSz * 2, drawR.right + hSz, drawR.centerY() + hSz * 2);
                    p.setColor(0xFFEDC478);
                    c.drawRoundRect(new RectF(drawR.right - hSz * 0.8f, drawR.centerY() - hSz, drawR.right + hSz * 0.3f, drawR.centerY() + hSz), 4f, 4f, p);
                }
                curX += cw + gap;
            }
        }
    }
}
