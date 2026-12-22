package com.sidra.mobile.features.studio;

import android.content.Context;
import com.sidra.mobile.designsystem.dialogs.SidraGlassDialog;
import android.content.res.Configuration;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.drawable.Drawable;
import android.text.Layout;
import android.text.StaticLayout;
import android.text.TextPaint;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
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
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.json.JSONArray;
import org.json.JSONObject;

/**
 * SIDRA Mobile V7 — Exact TV Visual Parity Card Studio & Professional Landscape Workspace.
 *
 * Uses TvLayoutEngine's exact 1280x720 coordinate plane from SIDRA TV's MainActivity,
 * CardStudio, StudioLayout, and Glass so every card, clock, weather tile, device status
 * widget, and wide rounded-rectangle dock app tile mirrors the real TV 1:1.
 */
public final class CardStudioView extends LinearLayout {

    // 6 Sidebar Categories matching the professional studio structure
    private static final int CAT_CARDS    = 0;
    private static final int CAT_ELEMENTS = 1;
    private static final int CAT_BACKDROP = 2;
    private static final int CAT_CLOCK    = 3;
    private static final int CAT_APPS     = 4;
    private static final int CAT_LOOK     = 5;

    private static final class Snapshot {
        final boolean depthMode, customStudio, showPrayer, showVerse, showAdhkar, showWeather, showDevice;
        final boolean showClock, showDate, showGreeting, showDock, showBanner, showQuick, showRecent, glassBlur;
        final int cardsOrder, dockCount, clockSizePct, depthSize, depthDx, depthDy;
        final String clockStyle, tiles, tvTheme, depthCards;
        final TvLayoutEngine.StudioGrid grid;

        Snapshot(CardStudioView v) {
            depthMode = v.depthMode; customStudio = v.customStudio;
            showPrayer = v.showPrayer; showVerse = v.showVerse; showAdhkar = v.showAdhkar;
            showWeather = v.showWeather; showDevice = v.showDevice;
            showClock = v.showClock; showDate = v.showDate; showGreeting = v.showGreeting;
            showDock = v.showDock; showBanner = v.showBanner; showQuick = v.showQuick;
            showRecent = v.showRecent; glassBlur = v.glassBlur;
            cardsOrder = v.cardsOrder; dockCount = v.dockCount; clockSizePct = v.clockSizePct;
            depthSize = v.depthSize; depthDx = v.depthDx; depthDy = v.depthDy;
            clockStyle = v.clockStyle; tiles = v.tiles; tvTheme = v.tvTheme; depthCards = v.depthCards;
            grid = v.studioGrid.copy();
        }
    }

    private static final class PrayerSlot {
        String ar, en, timeAr, timeEn;
    }

    private static final class DockTile {
        String pkg, name;
        boolean isAddons;
    }

    private final AppController app;
    private final SidraTheme theme;
    private final Runnable onClose;

    private final TvSceneState scene = new TvSceneState();
    private final TvSceneCanvasView previewCanvas;
    private final FrameLayout previewHolder;
    private final LinearLayout workspaceRow;
    private final LinearLayout sidebarPanel;
    private final LinearLayout categoryRail;
    private final ScrollView controlsScroll;
    private final LinearLayout controlsBox;
    private final LinearLayout bottomBar;
    private final LinearLayout topHeaderRow;
    private final TextView syncPill;
    private final SidraGlassButton btnToggleTools;
    private final SidraGlassButton btnBottomUndo, btnBottomRedo, btnBottomApply;
    private final LinearLayout fsFloatBar;
    private final SidraGlassButton btnFsApply;

    private final List<Snapshot> undoStack = new ArrayList<>();
    private final List<Snapshot> redoStack = new ArrayList<>();

    // Live TV state & visual parity data
    private final List<PrayerSlot> livePrayers = new ArrayList<>();
    private final List<DockTile> liveDockApps = new ArrayList<>();
    private final Map<String, Bitmap> dockBitmaps = new HashMap<>();
    private final Map<String, Integer> dockTileTints = new HashMap<>();
    private Bitmap tvBackdrop;

    private String designRevision = "";
    private JSONObject tvValues;          // what the television holds, so only what differs is sent
    private org.json.JSONArray tvScenes;  // the depth scenes it really has
    private String liveClockAr = "٩:٤٣", liveClockEn = "9:43", liveAmPmAr = "ص", liveAmPmEn = "AM";
    private String liveGreetingAr = "صباح الخير", liveGreetingEn = "Good Morning";
    private String liveDateAr = "السبت، ١٩ ديسمبر – ١٠ رجب ١٤٤٨ هـ", liveDateEn = "Sat, 19 Dec – 10 Rajab 1448 AH";
    private String livePrayerRemAr = "الظهر بعد ٢ س و ٣٦ د", livePrayerRemEn = "Dhuhr in 2h 36m";
    private String liveReadingLabel = "";
    private int nextPrayerSlot = 1;
    private int mushafPage = 1;
    private String liveVerseText = "﴿وَلِرَبِّكَ فَاصْبِرْ﴾", liveVerseRef = "سورة المدثر · ٧";
    private String liveAdhkarPeriodAr = "أذكار الصباح", liveAdhkarPeriodEn = "Morning Adhkar";
    private String liveAdhkarWhenAr = "حتى الضحى", liveAdhkarWhenEn = "Until Duha";
    private String liveAdhkarText = "اللَّهُ لَا إِلَٰهَ إِلَّا هُوَ الْحَيُّ الْقَيُّومُ لَا تَأْخُذُهُ سِنَةٌ وَلَا نَوْمٌ لَهُ مَا فِي السَّمَاوَاتِ وَمَا فِي الْأَرْضِ";
    private String liveAdhkarSource = "سورة البقرة · ٢٥٥";
    private String liveAdhkarCount = "";
    private String liveWeatherDesc = "صافي", livePlaceAr = "مكة المكرمة", livePlaceEn = "Makkah";
    private String liveTempStrAr = "", liveHiLoStrAr = "", liveHiLoStrEn = "";
    private String liveRamLabelAr = "", liveDiskLabelAr = "";
    private int liveTemp = 25, liveHi = 32, liveLo = 20;
    private float ramUsedGb = 1.0f, ramTotalGb = 1.9f, diskUsedGb = 0.8f, diskTotalGb = 5.8f;

    // Editable TV Design Settings (synced 1:1 with PhoneDesign.java)
    private boolean tvAr = true; // Respects TV's own language & RTL/LTR direction independently from mobile UI!
    private boolean depthMode = false;
    private boolean customStudio = false;
    private boolean showPrayer = true, showVerse = true, showAdhkar = true, showWeather = true, showDevice = true;
    private boolean showClock = true, showDate = true, showGreeting = true, showDock = true;
    private boolean showBanner = false, showQuick = false, showRecent = false, glassBlur = true;
    private int cardsOrder = 0; // bit0: swap prayer/verse, bit1: dhikrFirst
    private int dockCount = 0;  // 0 = auto from tiles, or 4..12
    private int clockSizePct = 100;
    private int depthSize = 100, depthDx = 0, depthDy = 0;
    private String clockStyle = "digital";
    private String tiles = "m"; // s | m | l
    private String tvTheme = "gold"; // gold | silver | emerald | rose
    private String depthCards = "prayer,verse";
    private String depthSceneId = "";
    private TvLayoutEngine.StudioGrid studioGrid = TvLayoutEngine.StudioGrid.defaults();

    // Editor UI state
    private int activeCategory = CAT_CARDS;
    private int selectedStdCard = 0; // 0=prayer, 1=verse, 2=adhkar, 3=weather, 4=device
    private int selectedStudioId = 0;
    private boolean landscapeMode = false;
    private boolean toolsHidden = false;
    private boolean cleanPreview = false;
    private boolean hasDraft = false;
    private boolean saving = false;
    private SidraGlassButton btnCleanPreview;

    public CardStudioView(Context ctx, AppController app, Runnable onClose) {
        super(ctx);
        this.app = app;
        this.theme = app.theme();
        this.onClose = onClose;
        setOrientation(VERTICAL);
        setLayoutDirection(theme.isArabic() ? LAYOUT_DIRECTION_RTL : LAYOUT_DIRECTION_LTR);
        int pad = SidraTokens.dp(ctx, 12);
        setPadding(pad, SidraTokens.dp(ctx, 8), pad, SidraTokens.dp(ctx, 8));

        initDefaultLiveData();

        // Compact Top Bar: Back + Compact Title ("محرر الشاشة" / "TV Studio") + Sync Pill + Fullscreen Toggle
        topHeaderRow = new LinearLayout(ctx);
        topHeaderRow.setOrientation(HORIZONTAL);
        topHeaderRow.setGravity(Gravity.CENTER_VERTICAL);
        SidraPageHeader hdr = new SidraPageHeader(ctx, theme, theme.t("محرر الشاشة", "TV Studio"), v -> requestClose());
        topHeaderRow.addView(hdr, new LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f));

        syncPill = new TextView(ctx);
        syncPill.setTextSize(11f);
        syncPill.setTypeface(theme.semibold());
        syncPill.setMaxLines(1);
        syncPill.setPadding(SidraTokens.dp(ctx, 10), SidraTokens.dp(ctx, 5), SidraTokens.dp(ctx, 10), SidraTokens.dp(ctx, 5));
        LayoutParams splp = new LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT);
        splp.setMarginStart(SidraTokens.dp(ctx, 8));
        topHeaderRow.addView(syncPill, splp);

        btnToggleTools = new SidraGlassButton(ctx, theme, theme.t("إخفاء الأدوات", "Hide Tools"), "sliders_horizontal", false);
        btnToggleTools.setMinimumHeight(SidraTokens.dp(ctx, 36));
        btnToggleTools.setOnClickListener(v -> {
            toolsHidden = !toolsHidden;
            applyWorkspaceLayout();
            rebuildSidebar();
        });
        LayoutParams ttlp = new LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT);
        ttlp.setMarginStart(SidraTokens.dp(ctx, 8));
        topHeaderRow.addView(btnToggleTools, ttlp);

        LayoutParams thlp = new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT);
        thlp.bottomMargin = SidraTokens.dp(ctx, 6);
        addView(topHeaderRow, thlp);

        // Main Workspace Row (Vertical in Portrait, Side-by-Side in Landscape!)
        workspaceRow = new LinearLayout(ctx);

        // Preview Holder — Unified 16:9 TvSceneCanvasView shared with HomeScreen & FloatingCardsScreen!
        previewHolder = new FrameLayout(ctx);
        previewCanvas = new TvSceneCanvasView(ctx, theme, scene);
        previewCanvas.setConnected(app.isConnected());
        previewCanvas.setInteractive(true, new TvSceneCanvasView.InteractionListener() {
            @Override public void onSelectCard(boolean custom, int id) {
                if (custom) selectedStudioId = id; else selectedStdCard = id;
                redrawPreview();
                rebuildSidebar();
            }
            @Override public void onReorderCustom(int id, int dir) {
                if (studioGrid.move(id, dir, 0)) pushUndo();
                redrawPreview();
                rebuildSidebar();
            }
            @Override public void onSwapStandardPair() {
                pushUndo();
                cardsOrder ^= 1;
                redrawPreview();
                rebuildSidebar();
            }
        });
        previewHolder.addView(previewCanvas, new FrameLayout.LayoutParams(
            LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT, Gravity.CENTER));

        // Floating compact glass pill shown ONLY in Genuine Immersive Fullscreen mode (positioned bottom-start, clear of TV clock/cards!)
        fsFloatBar = new LinearLayout(ctx);
        fsFloatBar.setOrientation(HORIZONTAL);
        fsFloatBar.setGravity(Gravity.CENTER_VERTICAL);
        fsFloatBar.setVisibility(GONE);
        SidraGlassButton btnFsExit = new SidraGlassButton(ctx, theme, theme.t("إظهار الأدوات", "Show Tools"), "sliders_horizontal", false);
        btnFsExit.setMinimumHeight(SidraTokens.dp(ctx, 36));
        btnFsExit.setOnClickListener(v -> { toolsHidden = false; cleanPreview = false; applyWorkspaceLayout(); rebuildSidebar(); });
        btnCleanPreview = new SidraGlassButton(ctx, theme, theme.t("معاينة نقية", "Clean View"), "sparkle", false);
        btnCleanPreview.setMinimumHeight(SidraTokens.dp(ctx, 36));
        btnCleanPreview.setOnClickListener(v -> {
            cleanPreview = !cleanPreview;
            btnCleanPreview.setLabel(cleanPreview ? theme.t("إظهار التحديد", "Show Guides") : theme.t("معاينة نقية", "Clean View"));
            redrawPreview();
        });
        btnFsApply = new SidraGlassButton(ctx, theme, theme.t("تطبيق", "Apply"), "check_bold", true);
        btnFsApply.setMinimumHeight(SidraTokens.dp(ctx, 36));
        btnFsApply.setOnClickListener(v -> saveToTv());
        LayoutParams fcp = new LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT);
        fcp.setMarginStart(SidraTokens.dp(ctx, 8));
        LayoutParams fap = new LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT);
        fap.setMarginStart(SidraTokens.dp(ctx, 8));
        fsFloatBar.addView(btnFsExit);
        fsFloatBar.addView(btnCleanPreview, fcp);
        fsFloatBar.addView(btnFsApply, fap);
        FrameLayout.LayoutParams fflp = new FrameLayout.LayoutParams(
            LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT, Gravity.BOTTOM | Gravity.START);
        int fm = SidraTokens.dp(ctx, 10);
        fflp.setMargins(fm, fm, fm, fm);
        previewHolder.addView(fsFloatBar, fflp);

        // Categorized Controls Panel
        sidebarPanel = new LinearLayout(ctx);
        sidebarPanel.setOrientation(VERTICAL);
        categoryRail = new LinearLayout(ctx);
        controlsScroll = new ScrollView(ctx);
        controlsScroll.setVerticalScrollBarEnabled(false);
        controlsBox = new LinearLayout(ctx);
        controlsBox.setOrientation(VERTICAL);
        controlsScroll.addView(controlsBox, new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT));
        sidebarPanel.addView(categoryRail);
        sidebarPanel.addView(controlsScroll, new LayoutParams(LayoutParams.MATCH_PARENT, 0, 1f));

        workspaceRow.addView(previewHolder);
        workspaceRow.addView(sidebarPanel);
        addView(workspaceRow, new LayoutParams(LayoutParams.MATCH_PARENT, 0, 1f));

        // Compact Bottom Action Bar: Undo | Redo | Apply Changes
        bottomBar = new LinearLayout(ctx);
        bottomBar.setOrientation(HORIZONTAL);
        bottomBar.setGravity(Gravity.CENTER_VERTICAL);
        bottomBar.setPadding(0, SidraTokens.dp(ctx, 6), 0, 0);

        btnBottomUndo = new SidraGlassButton(ctx, theme, theme.t("تراجع", "Undo"), "arrow_u_up_left", false);
        btnBottomUndo.setMinimumHeight(SidraTokens.dp(ctx, 40));
        btnBottomUndo.setOnClickListener(v -> undo());

        btnBottomRedo = new SidraGlassButton(ctx, theme, theme.t("إعادة", "Redo"), "caret_right", false);
        btnBottomRedo.setMinimumHeight(SidraTokens.dp(ctx, 40));
        btnBottomRedo.setOnClickListener(v -> redo());

        btnBottomApply = new SidraGlassButton(ctx, theme, theme.t("تطبيق التغييرات", "Apply Changes"), "check_bold", true);
        btnBottomApply.setMinimumHeight(SidraTokens.dp(ctx, 40));
        btnBottomApply.setOnClickListener(v -> saveToTv());

        LayoutParams uLp = new LayoutParams(0, LayoutParams.WRAP_CONTENT, 0.85f); uLp.setMarginEnd(SidraTokens.dp(ctx, 6));
        LayoutParams rLp = new LayoutParams(0, LayoutParams.WRAP_CONTENT, 0.85f); rLp.setMarginEnd(SidraTokens.dp(ctx, 8));
        LayoutParams aLp = new LayoutParams(0, LayoutParams.WRAP_CONTENT, 1.5f);
        bottomBar.addView(btnBottomUndo, uLp);
        bottomBar.addView(btnBottomRedo, rLp);
        bottomBar.addView(btnBottomApply, aLp);
        addView(bottomBar, new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT));

        landscapeMode = getResources().getConfiguration().orientation == Configuration.ORIENTATION_LANDSCAPE;
        restorePersistedDraftIfAny();
        applyWorkspaceLayout();
        updateStatusChrome();
        rebuildSidebar();
        redrawPreview();
        loadFromTv();
    }

    public boolean hasUnsavedDraft() { return hasDraft; }

    /** Unsaved changes exit guard using unified SIDRA Liquid Glass Dialog (zero raw AlertDialog!). */
    public void requestClose() {
        if (!hasDraft) {
            exitStudioNow();
            return;
        }
        SidraGlassDialog.confirm(
            getContext(), theme,
            "sliders_horizontal",
            theme.t("تغييرات غير محفوظة", "Unsaved Changes"),
            theme.t("لديك تعديلات لم تُطبَّق على التلفزيون بعد. هل تريد تطبيقها قبل الخروج؟",
                "You have unapplied changes to your TV layout. Apply them before leaving?"),
            theme.t("تطبيق وحفظ", "Apply & Save"), this::saveToTvThenClose,
            theme.t("تجاهل والخروج", "Discard"), () -> {
                app.prefs().clearStudioDraft();
                hasDraft = false;
                exitStudioNow();
            },
            theme.t("البقاء", "Cancel")
        );
    }

    private void exitStudioNow() {
        app.setImmersive(false);
        if (landscapeMode) { landscapeMode = false; app.setLandscape(false); }
        onClose.run();
    }

    /** Preserves unsaved draft cleanly when phone rotates without destroying state! */
    public void onOrientationChanged(boolean isLandscape) {
        if (this.landscapeMode == isLandscape) return;
        this.landscapeMode = isLandscape;
        applyWorkspaceLayout();
        rebuildSidebar();
        previewCanvas.requestLayout();
        redrawPreview();
    }

    private void initDefaultLiveData() {
        livePrayers.clear();
        String[][] defP = {
            {"الفجر", "Fajr", "٥:٣١ ص", "5:31 AM"},
            {"الظهر", "Dhuhr", "١٢:١٩ م", "12:19 PM"},
            {"العصر", "Asr", "٣:٢٢ م", "3:22 PM"},
            {"المغرب", "Maghrib", "٥:٤٣ م", "5:43 PM"},
            {"العشاء", "Isha", "٧:١٣ م", "7:13 PM"}
        };
        for (String[] row : defP) {
            PrayerSlot ps = new PrayerSlot();
            ps.ar = row[0]; ps.en = row[1]; ps.timeAr = row[2]; ps.timeEn = row[3];
            livePrayers.add(ps);
        }
        liveDockApps.clear();
        String[][] defD = {
            {"com.google.android.katniss", "البحث الصوتي"},
            {"com.android.settings", "الإعدادات"},
            {"sidra.addons", "الإضافات"},
            {"com.google.android.videos", "أفلام Play"},
            {"com.android.chrome", "Chrome"}
        };
        for (String[] row : defD) {
            DockTile dt = new DockTile();
            dt.pkg = row[0]; dt.name = row[1];
            dt.isAddons = "sidra.addons".equals(row[0]);
            liveDockApps.add(dt);
        }
    }

    /**
     * Responsive Workspace Layout:
     * - Tools Hidden (Fullscreen): Preview expands to 100% of available workspace at exact 16:9!
     * - Landscape: Compact Categorized Sidebar (~31% width) + Maximum 16:9 TV Preview (~69% width)!
     * - Portrait: Full-width exact 16:9 Preview on top + Categorized Controls below!
     */
    private void applyWorkspaceLayout() {
        Context ctx = getContext();
        int pad = SidraTokens.dp(ctx, toolsHidden ? 6 : 12);
        setPadding(pad, SidraTokens.dp(ctx, toolsHidden ? 4 : 8), pad, SidraTokens.dp(ctx, toolsHidden ? 4 : 8));

        btnToggleTools.setLabel(toolsHidden
            ? theme.t("إظهار الأدوات", "Show Tools")
            : theme.t("ملء الشاشة", "Fullscreen"));
        btnBottomApply.setLabel(landscapeMode
            ? theme.t("تطبيق التغييرات", "Apply Changes")
            : theme.t("تطبيق", "Apply"));

        app.setImmersive(toolsHidden);
        if (toolsHidden) {
            // Genuine Immersive Fullscreen: hide system bars, collapse header & bottom bar, float compact corner pill!
            topHeaderRow.setVisibility(GONE);
            bottomBar.setVisibility(GONE);
            fsFloatBar.setVisibility(VISIBLE);
            btnFsApply.setVisibility(hasDraft ? VISIBLE : GONE);
            workspaceRow.setOrientation(VERTICAL);
            sidebarPanel.setVisibility(GONE);
            LayoutParams pLp = new LayoutParams(LayoutParams.MATCH_PARENT, 0, 1f);
            pLp.setMargins(0, 0, 0, 0);
            previewHolder.setLayoutParams(pLp);
            previewCanvas.setFillAvailable(true);
            previewHolder.requestLayout();
            return;
        }

        topHeaderRow.setVisibility(VISIBLE);
        bottomBar.setVisibility(VISIBLE);
        fsFloatBar.setVisibility(GONE);
        sidebarPanel.setVisibility(VISIBLE);
        if (landscapeMode) {
            workspaceRow.setOrientation(HORIZONTAL);
            // Put preview on the main visual area (weight 2.25f) and compact sidebar beside it (weight 1f)
            LayoutParams pLp = new LayoutParams(0, LayoutParams.MATCH_PARENT, 2.25f);
            pLp.setMarginEnd(SidraTokens.dp(ctx, 10));
            previewHolder.setLayoutParams(pLp);
            previewCanvas.setFillAvailable(true);

            LayoutParams sLp = new LayoutParams(0, LayoutParams.MATCH_PARENT, 1.0f);
            sidebarPanel.setLayoutParams(sLp);
            sidebarPanel.setBackground(new SidraGlassDrawable(ctx, SidraGlassDrawable.Tier.SURFACE, theme.accent(), SidraTokens.R_MD));
            sidebarPanel.setPadding(SidraTokens.dp(ctx, 8), SidraTokens.dp(ctx, 8), SidraTokens.dp(ctx, 8), SidraTokens.dp(ctx, 8));
        } else {
            workspaceRow.setOrientation(VERTICAL);
            LayoutParams pLp = new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT);
            pLp.bottomMargin = SidraTokens.dp(ctx, 8);
            previewHolder.setLayoutParams(pLp);
            previewCanvas.setFillAvailable(false);

            LayoutParams sLp = new LayoutParams(LayoutParams.MATCH_PARENT, 0, 1f);
            sidebarPanel.setLayoutParams(sLp);
            sidebarPanel.setBackground(null);
            sidebarPanel.setPadding(0, 0, 0, 0);
        }
        previewHolder.requestLayout();
        previewCanvas.requestLayout();
    }

    private void updateStatusChrome() {
        Context ctx = getContext();
        if (saving) {
            syncPill.setText(theme.t("جارٍ التطبيق...", "Applying..."));
            syncPill.setTextColor(0xFFF3C969);
            syncPill.setBackground(new SidraGlassDrawable(ctx, SidraGlassDrawable.Tier.TRACK, 0xFFF3C969, SidraTokens.R_PILL));
        } else if (hasDraft) {
            syncPill.setText(theme.t("مسودة غير محفوظة", "Unsaved Draft"));
            syncPill.setTextColor(0xFFF3C969);
            syncPill.setBackground(new SidraGlassDrawable(ctx, SidraGlassDrawable.Tier.TRACK, 0xFFF3C969, SidraTokens.R_PILL));
        } else {
            syncPill.setText(theme.t("متزامن ✓", "Synced ✓"));
            syncPill.setTextColor(0xFF56E39F);
            syncPill.setBackground(new SidraGlassDrawable(ctx, SidraGlassDrawable.Tier.TRACK, 0xFF56E39F, SidraTokens.R_PILL));
        }
        btnBottomUndo.setEnabled(!undoStack.isEmpty());
        btnBottomUndo.setAlpha(undoStack.isEmpty() ? 0.42f : 1f);
        btnBottomRedo.setEnabled(!redoStack.isEmpty());
        btnBottomRedo.setAlpha(redoStack.isEmpty() ? 0.42f : 1f);
        btnBottomApply.setAlpha(hasDraft ? 1f : 0.72f);
    }

    private void pushUndo() {
        undoStack.add(new Snapshot(this));
        if (undoStack.size() > 25) undoStack.remove(0);
        redoStack.clear();
        // the draft starts from what the television holds now; unknown means nothing to compare against later
        if (!hasDraft) studioPrefs().edit().putString("base", tvValues == null ? "" : tvValues.toString()).apply();
        hasDraft = true;
        post(this::persistDraft);   // the caller changes the setting right after this
        updateStatusChrome();
    }

    private void applySnapshot(Snapshot s) {
        depthMode = s.depthMode; customStudio = s.customStudio;
        showPrayer = s.showPrayer; showVerse = s.showVerse; showAdhkar = s.showAdhkar;
        showWeather = s.showWeather; showDevice = s.showDevice;
        showClock = s.showClock; showDate = s.showDate; showGreeting = s.showGreeting;
        showDock = s.showDock; showBanner = s.showBanner; showQuick = s.showQuick;
        showRecent = s.showRecent; glassBlur = s.glassBlur;
        cardsOrder = s.cardsOrder; dockCount = s.dockCount; clockSizePct = s.clockSizePct;
        depthSize = s.depthSize; depthDx = s.depthDx; depthDy = s.depthDy;
        clockStyle = s.clockStyle; tiles = s.tiles; tvTheme = s.tvTheme; depthCards = s.depthCards;
        studioGrid = s.grid.copy();
    }

    private void undo() {
        if (undoStack.isEmpty()) return;
        redoStack.add(new Snapshot(this));
        applySnapshot(undoStack.remove(undoStack.size() - 1));
        hasDraft = !undoStack.isEmpty();
        if (hasDraft) persistDraft(); else app.prefs().clearStudioDraft();
        redrawPreview();
        updateStatusChrome();
        rebuildSidebar();
    }

    private void redo() {
        if (redoStack.isEmpty()) return;
        undoStack.add(new Snapshot(this));
        applySnapshot(redoStack.remove(redoStack.size() - 1));
        hasDraft = true;
        persistDraft();
        updateStatusChrome();
        redrawPreview();
        rebuildSidebar();
    }

    private void persistDraft() {
        try {
            JSONObject d = new JSONObject();
            d.put("depthMode", depthMode).put("customStudio", customStudio)
             .put("showPrayer", showPrayer).put("showVerse", showVerse).put("showAdhkar", showAdhkar)
             .put("showWeather", showWeather).put("showDevice", showDevice)
             .put("showClock", showClock).put("showDate", showDate).put("showGreeting", showGreeting)
             .put("showDock", showDock).put("showBanner", showBanner).put("showQuick", showQuick)
             .put("showRecent", showRecent).put("glassBlur", glassBlur)
             .put("cardsOrder", cardsOrder).put("dockCount", dockCount).put("clockSizePct", clockSizePct)
             .put("depthSize", depthSize).put("depthDx", depthDx).put("depthDy", depthDy)
             .put("clockStyle", clockStyle).put("tiles", tiles).put("tvTheme", tvTheme)
             .put("depthCards", depthCards).put("studioGrid", studioGrid.encode());
            app.prefs().setStudioDraft(d.toString());
        } catch (Exception ignored) {}
    }

    private void restorePersistedDraftIfAny() {
        String raw = app.prefs().getStudioDraft();
        if (raw == null || raw.isEmpty()) return;
        try {
            JSONObject d = new JSONObject(raw);
            depthMode = d.optBoolean("depthMode", depthMode);
            customStudio = d.optBoolean("customStudio", customStudio);
            showPrayer = d.optBoolean("showPrayer", showPrayer);
            showVerse = d.optBoolean("showVerse", showVerse);
            showAdhkar = d.optBoolean("showAdhkar", showAdhkar);
            showWeather = d.optBoolean("showWeather", showWeather);
            showDevice = d.optBoolean("showDevice", showDevice);
            showClock = d.optBoolean("showClock", showClock);
            showDate = d.optBoolean("showDate", showDate);
            showGreeting = d.optBoolean("showGreeting", showGreeting);
            showDock = d.optBoolean("showDock", showDock);
            showBanner = d.optBoolean("showBanner", showBanner);
            showQuick = d.optBoolean("showQuick", showQuick);
            showRecent = d.optBoolean("showRecent", showRecent);
            glassBlur = d.optBoolean("glassBlur", glassBlur);
            cardsOrder = d.optInt("cardsOrder", cardsOrder);
            dockCount = d.optInt("dockCount", dockCount);
            clockSizePct = d.optInt("clockSizePct", clockSizePct);
            depthSize = d.optInt("depthSize", depthSize);
            depthDx = d.optInt("depthDx", depthDx);
            depthDy = d.optInt("depthDy", depthDy);
            clockStyle = d.optString("clockStyle", clockStyle);
            tiles = d.optString("tiles", tiles);
            tvTheme = d.optString("tvTheme", tvTheme);
            depthCards = d.optString("depthCards", depthCards);
            studioGrid = TvLayoutEngine.StudioGrid.read(d.optString("studioGrid", ""));
            hasDraft = true;
        } catch (Exception ignored) {}
    }

    private void loadFromTv() {
        if (!app.isConnected()) return;
        app.assets().loadBackdrop(app.currentIp(), false, b -> {
            if (b != null) { tvBackdrop = b; redrawPreview(); }
        });

        app.api().homeLive(app.currentIp(), live -> {
            if (live == null || !live.optBoolean("ok")) return;
            liveClockAr = live.optString("clock", liveClockAr);
            liveClockEn = live.optString("clock_en", liveClockEn);
            liveAmPmAr = live.optString("clock_ampm", liveAmPmAr);
            liveAmPmEn = live.optString("clock_ampm_en", liveAmPmEn);
            liveGreetingAr = live.optString("greeting", liveGreetingAr);
            liveGreetingEn = live.optString("greeting_en", liveGreetingEn);
            String gAr = live.optString("gregorian", ""), hAr = live.optString("hijri", "");
            if (!gAr.isEmpty() || !hAr.isEmpty()) liveDateAr = gAr + (gAr.isEmpty() || hAr.isEmpty() ? "" : " – ") + hAr;
            String gEn = live.optString("gregorian_en", ""), hEn = live.optString("hijri_en", "");
            if (!gEn.isEmpty() || !hEn.isEmpty()) liveDateEn = gEn + (gEn.isEmpty() || hEn.isEmpty() ? "" : " – ") + hEn;

            nextPrayerSlot = live.optInt("next_prayer_slot", nextPrayerSlot);
            String livePSum = live.optString("live_prayer_summary", "");
            livePrayerRemAr = !livePSum.isEmpty() ? livePSum : live.optString("next_prayer_rem_ar", livePrayerRemAr);
            livePrayerRemEn = live.optString("next_prayer_rem_en", livePrayerRemEn);
            liveReadingLabel = live.optString("reading_label", "");
            JSONArray pArr = live.optJSONArray("prayers");
            if (pArr != null && pArr.length() >= 5) {
                livePrayers.clear();
                for (int i = 0; i < 5; i++) {
                    JSONObject o = pArr.optJSONObject(i);
                    if (o == null) continue;
                    PrayerSlot ps = new PrayerSlot();
                    ps.ar = o.optString("ar", "");
                    ps.en = o.optString("en", "");
                    ps.timeAr = o.optString("time", "");
                    ps.timeEn = o.optString("time_en", ps.timeAr);
                    livePrayers.add(ps);
                }
            }
            mushafPage = live.optInt("mushaf_page", mushafPage);
            String vt = live.optString("verse_text", ""), vr = live.optString("verse_ref", "");
            if (!vt.isEmpty()) liveVerseText = vt;
            if (!vr.isEmpty()) liveVerseRef = vr;

            liveAdhkarPeriodAr = live.optString("adhkar_period_ar", liveAdhkarPeriodAr);
            liveAdhkarPeriodEn = live.optString("adhkar_period_en", liveAdhkarPeriodEn);
            liveAdhkarWhenAr = live.optString("adhkar_when_ar", liveAdhkarWhenAr);
            liveAdhkarWhenEn = live.optString("adhkar_when_en", liveAdhkarWhenEn);
            String at = live.optString("adhkar_text", ""), as = live.optString("adhkar_source", "");
            if (!at.isEmpty()) liveAdhkarText = at;
            if (!as.isEmpty()) liveAdhkarSource = as;
            liveAdhkarCount = live.optString("adhkar_count", liveAdhkarCount);

            livePlaceAr = live.optString("place_ar", livePlaceAr);
            livePlaceEn = live.optString("place_en", livePlaceEn);
            JSONObject wx = live.optJSONObject("weather");
            if (wx != null) {
                liveTemp = wx.optInt("temp", liveTemp);
                liveHi = wx.optInt("hi", liveHi);
                liveLo = wx.optInt("lo", liveLo);
                liveWeatherDesc = wx.optString("desc", liveWeatherDesc);
                liveTempStrAr = wx.optString("temp_str", "");
                liveHiLoStrAr = wx.optString("hilo_str", "");
                liveHiLoStrEn = wx.optString("hilo_en", "");
            }
            ramUsedGb = live.optInt("ram_used_mb", 1024) / 1024f;
            ramTotalGb = Math.max(1f, live.optInt("ram_total_mb", 1945) / 1024f);
            diskUsedGb = live.optInt("disk_used_mb", 820) / 1024f;
            diskTotalGb = Math.max(1f, live.optInt("disk_total_mb", 5940) / 1024f);
            liveRamLabelAr = live.optString("ram_label_ar", "");
            liveDiskLabelAr = live.optString("disk_label_ar", "");

            // Real TV Dock Apps + fetch real app icons & sample dominant tile tint colors!
            JSONArray dArr = live.optJSONArray("dock_apps");
            if (dArr != null && dArr.length() > 0) {
                liveDockApps.clear();
                for (int i = 0; i < dArr.length(); i++) {
                    JSONObject o = dArr.optJSONObject(i);
                    if (o == null) continue;
                    DockTile dt = new DockTile();
                    dt.pkg = o.optString("pkg", "");
                    dt.name = o.optString("name", "");
                    dt.isAddons = o.optBoolean("is_addons", false)
                        || dt.pkg.contains("addons") || "الإضافات".equals(dt.name);
                    liveDockApps.add(dt);
                    if (!dt.pkg.isEmpty() && !dt.isAddons && !dockBitmaps.containsKey(dt.pkg)) {
                        final String pKey = dt.pkg;
                        app.assets().loadAppIcon(app.currentIp(), pKey, bmp -> {
                            if (bmp != null) {
                                dockBitmaps.put(pKey, bmp);
                                dockTileTints.put(pKey, sampleDominantTileTint(bmp));
                                redrawPreview();
                            }
                        });
                    }
                }
            }

            tvAr = live.optBoolean("tv_ar", tvAr);
            if (!hasDraft) {
                tiles = live.optString("tiles", tiles);
                dockCount = live.optInt("dock_count", dockCount);
                tvTheme = live.optString("theme", tvTheme);
                try { cardsOrder = Integer.parseInt(live.optString("cards_order", "0")); } catch (Exception ignored) {}
                depthCards = live.optString("depth_cards", depthCards);
                depthSceneId = live.optString("depth_home", "");
                depthMode = !depthSceneId.isEmpty();
                rememberDepth();
                clockStyle = live.optString("home_clock", clockStyle);
                try { clockSizePct = Integer.parseInt(live.optString("home_clock_size", "100")); } catch (Exception ignored) {}
                glassBlur = "1".equals(live.optString("glass_blur", "1"));
                String sh = live.optString(depthMode ? "studio_depth" : "studio_home", "");
                customStudio = !sh.isEmpty();
                if (customStudio) studioGrid = TvLayoutEngine.StudioGrid.read(sh);
            }
            redrawPreview();
            rebuildSidebar();
        });

        // Read authoritative /api/design revision & toggles
        app.api().designGet(app.currentIp(), r -> {
            if (r == null || r.optBoolean("offline") || r.optBoolean("locked")) return;
            designRevision = r.optString("revision", "");
            if (r.has("ar")) tvAr = r.optBoolean("ar", tvAr);
            JSONObject vals = r.optJSONObject("values");
            tvValues = vals;
            // what the television held when this draft was begun: whatever still equals it was never touched here
            if (!hasDraft && vals != null) studioPrefs().edit().putString("base", vals.toString()).apply();
            tvScenes = r.optJSONArray("scenes");
            if (hasDraft || vals == null) return;
            showPrayer = !"0".equals(vals.optString("show_prayer", "1"));
            showVerse = !"0".equals(vals.optString("show_verse", "1"));
            showAdhkar = !"0".equals(vals.optString("show_adhkar", "1"));
            showWeather = !"0".equals(vals.optString("show_weather", "1"));
            showDevice = !"0".equals(vals.optString("show_device", "1"));
            showClock = !"0".equals(vals.optString("show_clock", "1"));
            showDate = !"0".equals(vals.optString("show_date", "1"));
            showGreeting = !"0".equals(vals.optString("show_greeting", "1"));
            showDock = !"0".equals(vals.optString("show_dock", "1"));
            showBanner = "1".equals(vals.optString("show_banner", "0"));
            showQuick = "1".equals(vals.optString("show_quick", "0"));
            showRecent = "1".equals(vals.optString("show_recent", "0"));
            glassBlur = !"0".equals(vals.optString("glass_blur", "1"));
            tvTheme = vals.optString("theme", tvTheme);
            tiles = vals.optString("tiles", tiles);
            clockStyle = vals.optString("home_clock", clockStyle);
            try { clockSizePct = Integer.parseInt(vals.optString("home_clock_size", "100")); } catch (Exception ignored) {}
            try { dockCount = Integer.parseInt(vals.optString("dock_count", "0")); } catch (Exception ignored) {}
            try { cardsOrder = Integer.parseInt(vals.optString("cards_order", "0")); } catch (Exception ignored) {}
            depthCards = vals.optString("depth_cards", depthCards);
            try { depthSize = Integer.parseInt(vals.optString("depth_home_size", "100")); } catch (Exception ignored) {}
            try { depthDx = Integer.parseInt(vals.optString("depth_home_dx", "0")); } catch (Exception ignored) {}
            try { depthDy = Integer.parseInt(vals.optString("depth_home_dy", "0")); } catch (Exception ignored) {}
            depthSceneId = vals.optString("depth_home", "");
            depthMode = !depthSceneId.isEmpty();
            rememberDepth();
            String sh = vals.optString(depthMode ? "studio_depth" : "studio_home", "");
            customStudio = !sh.isEmpty();
            if (customStudio) studioGrid = TvLayoutEngine.StudioGrid.read(sh);
            redrawPreview();
            updateStatusChrome();
            rebuildSidebar();
        });
    }

    private void saveToTv() { saveToTvInternal(false); }
    private void saveToTvThenClose() { saveToTvInternal(true); }

    private void saveToTvInternal(boolean closeAfter) {
        if (!app.isConnected()) {
            app.toast(theme.t("وضع المعاينة — اتصل بالتلفزيون للتطبيق", "Preview mode — connect to TV to apply"));
            return;
        }
        saving = true;
        updateStatusChrome();
        try {
            JSONObject changes = new JSONObject();
            changes.put("show_prayer", showPrayer ? "1" : "0");
            changes.put("show_verse", showVerse ? "1" : "0");
            changes.put("show_adhkar", showAdhkar ? "1" : "0");
            changes.put("show_weather", showWeather ? "1" : "0");
            changes.put("show_device", showDevice ? "1" : "0");
            changes.put("show_clock", showClock ? "1" : "0");
            changes.put("show_date", showDate ? "1" : "0");
            changes.put("show_greeting", showGreeting ? "1" : "0");
            changes.put("show_dock", showDock ? "1" : "0");
            changes.put("show_banner", showBanner ? "1" : "0");
            changes.put("show_quick", showQuick ? "1" : "0");
            changes.put("show_recent", showRecent ? "1" : "0");
            changes.put("glass_blur", glassBlur ? "1" : "0");
            changes.put("theme", tvTheme);
            changes.put("tiles", tiles);
            changes.put("dock_count", String.valueOf(dockCount));
            changes.put("home_clock", clockStyle);
            changes.put("home_clock_size", String.valueOf(clockSizePct));
            changes.put("cards_order", String.valueOf(cardsOrder));
            changes.put("depth_cards", depthCards);
            changes.put("depth_home_size", String.valueOf(depthSize));
            changes.put("depth_home_dx", String.valueOf(depthDx));
            changes.put("depth_home_dy", String.valueOf(depthDy));
            // the switch itself: no scene chosen means the usual home
            if (!depthMode) changes.put("depth_home", "");
            else changes.put("depth_home", sceneOnTv(depthSceneId));
            changes.put(depthMode ? "studio_depth" : "studio_home", customStudio ? studioGrid.encode() : "");
            keepOnlyChanged(changes);

            JSONObject body = new JSONObject();
            body.put("revision", designRevision);
            body.put("changes", changes);
            app.api().designPost(app.currentIp(), body, res -> {
                saving = false;
                if (res != null && res.optBoolean("stale")) {
                    updateStatusChrome();
                    app.toast(theme.t("تعارض مراجعة — جارٍ تحديث حالة التلفزيون", "Revision conflict — reloading TV state"));
                    loadFromTv();
                } else if (res != null && res.optBoolean("locked")) {
                    updateStatusChrome();
                    app.toast(theme.t("افتح «تخصيص سِدرة من الهاتف» على التلفزيون أولًا", "Enable Phone Layout Editing on TV first"));
                } else if (res != null && res.optBoolean("ok")) {
                    hasDraft = false;
                    undoStack.clear();
                    redoStack.clear();
                    app.prefs().clearStudioDraft();
                    updateStatusChrome();
                    String skipped = com.sidra.mobile.features.design.DesignScreen.failedNames(theme, res);
                    app.toast(skipped == null ? theme.t("تم تطبيق التصميم على التلفزيون ✓", "Layout applied & confirmed on TV ✓")
                        : theme.t("طُبِّق الباقي، وتعذّر تطبيق: ", "Applied the rest; could not apply: ") + skipped);
                    if (closeAfter) exitStudioNow();
                    else loadFromTv();
                } else {
                    updateStatusChrome();
                    String skipped = com.sidra.mobile.features.design.DesignScreen.failedNames(theme, res);
                    app.toast(skipped == null ? theme.t("تعذر حفظ التصميم على التلفزيون", "Could not save layout to TV")
                        : theme.t("تعذّر تطبيق: ", "Could not apply: ") + skipped);
                }
            });
        } catch (Exception e) {
            saving = false;
            updateStatusChrome();
        }
    }

    /** the chosen scene if the television has it, the mix if it has any other, else none */
    private String sceneOnTv(String id) {
        if (tvScenes == null) return id;
        for (int i = 0; i < tvScenes.length(); i++) {
            JSONObject s = tvScenes.optJSONObject(i);
            if (s != null && s.optString("id").equals(id)) return id;
        }
        if (tvScenes.length() > 0) return "mix";
        app.toast(theme.t("لا توجد مشاهد عمق على التلفزيون — نزّلها منه أولًا", "The TV has no depth scenes yet — download one there first"));
        return "";
    }

    /** an untouched setting is not sent: it cannot fail, and a freely placed layout is not flattened by accident */
    private void keepOnlyChanged(JSONObject changes) {
        if (tvValues == null) return;
        JSONObject base = null;
        try { base = new JSONObject(studioPrefs().getString("base", "")); } catch (Exception ignored) {}
        java.util.List<String> same = new java.util.ArrayList<>();
        for (java.util.Iterator<String> it = changes.keys(); it.hasNext(); ) {
            String k = it.next(), v = changes.optString(k);
            if (!tvValues.has(k)) continue;
            String old = tvValues.optString(k);
            if (k.startsWith("studio_") && !v.isEmpty() && !old.isEmpty()) old = TvLayoutEngine.StudioGrid.read(old).encode();
            if (v.equals(old)) { same.add(k); continue; }
            if (base == null || !base.has(k)) continue;
            String was = base.optString(k);
            if (k.startsWith("studio_") && !v.isEmpty() && !was.isEmpty()) was = TvLayoutEngine.StudioGrid.read(was).encode();
            if (v.equals(was)) same.add(k);   // changed on the television since: its value stays
        }
        for (String k : same) changes.remove(k);
    }

    private android.content.SharedPreferences studioPrefs() { return getContext().getSharedPreferences("sidra_studio", Context.MODE_PRIVATE); }

    /** The television forgets the scene when depth is off: the phone keeps the last one, so the switch brings it back. */
    private void rememberDepth() {
        android.content.SharedPreferences p = getContext().getSharedPreferences("sidra_studio", Context.MODE_PRIVATE);
        if (depthMode) p.edit().putString("depth_scene", depthSceneId).apply();
        else depthSceneId = p.getString("depth_scene", "mix");
    }

    private static String toArabicDigits(String s) {
        if (s == null || s.isEmpty()) return "";
        StringBuilder sb = new StringBuilder(s.length());
        for (int i = 0; i < s.length(); i++) {
            char ch = s.charAt(i);
            if (ch >= '0' && ch <= '9') sb.append((char) ('\u0660' + (ch - '0')));
            else sb.append(ch);
        }
        return sb.toString();
    }

    /** Samples an icon bitmap's dominant muted color to paint matching TV glass dock tiles (cached per package). */
    private static int sampleDominantTileTint(Bitmap bmp) {
        if (bmp == null || bmp.isRecycled()) return 0x99424652;
        int w = bmp.getWidth(), h = bmp.getHeight();
        if (w <= 0 || h <= 0) return 0x99424652;
        long rSum = 0, gSum = 0, bSum = 0, count = 0;
        int stepX = Math.max(1, w / 8), stepY = Math.max(1, h / 8);
        for (int y = stepY / 2; y < h; y += stepY) {
            for (int x = stepX / 2; x < w; x += stepX) {
                int px = bmp.getPixel(x, y);
                int a = Color.alpha(px);
                if (a < 140) continue;
                int r = Color.red(px), g = Color.green(px), b = Color.blue(px);
                // Ignore pure near-white / near-black icon backgrounds when colorful pixels exist
                int spread = Math.max(r, Math.max(g, b)) - Math.min(r, Math.min(g, b));
                int weight = spread > 28 ? 3 : 1;
                rSum += (long) r * weight;
                gSum += (long) g * weight;
                bSum += (long) b * weight;
                count += weight;
            }
        }
        if (count == 0) return 0x994A545E;
        int r = Math.max(38, Math.min(180, (int) ((rSum / count) * 0.72f)));
        int g = Math.max(38, Math.min(180, (int) ((gSum / count) * 0.72f)));
        int b = Math.max(38, Math.min(180, (int) ((bSum / count) * 0.72f)));
        return Color.argb(0xA6, r, g, b);
    }

    /** Builds the 6-category selector (2x3 clean grid in Landscape matching studio ref, horizontal pills in Portrait). */
    private void rebuildSidebar() {
        Context ctx = getContext();
        categoryRail.removeAllViews();
        String[][] cats = {
            {"0", theme.t("الكروت", "Cards")},
            {"1", theme.t("العناصر", "Elements")},
            {"2", theme.t("الخلفية", "Backdrop")},
            {"3", theme.t("الساعة", "Clock")},
            {"4", theme.t("التطبيقات", "Apps")},
            {"5", theme.t("المظهر", "Look")}
        };
        if (landscapeMode) {
            categoryRail.setOrientation(VERTICAL);
            for (int rowIdx = 0; rowIdx < 3; rowIdx++) {
                LinearLayout row = new LinearLayout(ctx);
                row.setOrientation(HORIZONTAL);
                for (int colIdx = 0; colIdx < 2; colIdx++) {
                    final int ci = rowIdx * 2 + colIdx;
                    boolean on = (activeCategory == ci);
                    TextView tv = new TextView(ctx);
                    tv.setText(cats[ci][1]);
                    tv.setTextSize(12f);
                    tv.setMaxLines(1);
                    tv.setEllipsize(android.text.TextUtils.TruncateAt.END);
                    tv.setTypeface(on ? theme.bold() : theme.semibold());
                    tv.setTextColor(on ? SidraTokens.INK : SidraTokens.INK_2);
                    tv.setGravity(Gravity.CENTER);
                    tv.setPadding(SidraTokens.dp(ctx, 8), SidraTokens.dp(ctx, 7), SidraTokens.dp(ctx, 8), SidraTokens.dp(ctx, 7));
                    tv.setBackground(new SidraGlassDrawable(ctx,
                        on ? SidraGlassDrawable.Tier.LENS : SidraGlassDrawable.Tier.TRACK, theme.accent(), 12));
                    tv.setClickable(true);
                    tv.setOnClickListener(v -> { activeCategory = ci; rebuildSidebar(); });
                    LayoutParams lp = new LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f);
                    if (colIdx == 1) lp.setMarginStart(SidraTokens.dp(ctx, 6));
                    row.addView(tv, lp);
                }
                LayoutParams rlp = new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT);
                rlp.bottomMargin = SidraTokens.dp(ctx, rowIdx == 2 ? 8 : 5);
                categoryRail.addView(row, rlp);
            }
        } else {
            categoryRail.setOrientation(HORIZONTAL);
            HorizontalScrollView hsv = new HorizontalScrollView(ctx);
            hsv.setHorizontalScrollBarEnabled(false);
            LinearLayout pillRow = new LinearLayout(ctx);
            pillRow.setOrientation(HORIZONTAL);
            for (int i = 0; i < cats.length; i++) {
                final int ci = i;
                boolean on = (activeCategory == ci);
                TextView tv = new TextView(ctx);
                tv.setText(cats[i][1]);
                tv.setTextSize(12.5f);
                tv.setMaxLines(1);
                tv.setTypeface(on ? theme.bold() : theme.semibold());
                tv.setTextColor(on ? SidraTokens.INK : SidraTokens.INK_2);
                tv.setGravity(Gravity.CENTER);
                tv.setPadding(SidraTokens.dp(ctx, 12), SidraTokens.dp(ctx, 7), SidraTokens.dp(ctx, 12), SidraTokens.dp(ctx, 7));
                tv.setBackground(new SidraGlassDrawable(ctx,
                    on ? SidraGlassDrawable.Tier.LENS : SidraGlassDrawable.Tier.TRACK, theme.accent(), SidraTokens.R_PILL));
                tv.setClickable(true);
                tv.setOnClickListener(v -> { activeCategory = ci; rebuildSidebar(); });
                LayoutParams lp = new LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT);
                lp.setMarginEnd(SidraTokens.dp(ctx, 6));
                pillRow.addView(tv, lp);
            }
            hsv.addView(pillRow);
            LayoutParams hlp = new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT);
            hlp.bottomMargin = SidraTokens.dp(ctx, 8);
            categoryRail.addView(hsv, hlp);
        }

        controlsBox.removeAllViews();
        switch (activeCategory) {
            case CAT_CARDS:    buildCardsCategory(ctx); break;
            case CAT_ELEMENTS: buildElementsCategory(ctx); break;
            case CAT_BACKDROP: buildBackdropCategory(ctx); break;
            case CAT_CLOCK:    buildClockCategory(ctx); break;
            case CAT_APPS:     buildAppsCategory(ctx); break;
            case CAT_LOOK:     buildLookCategory(ctx); break;
        }
    }

    private void buildCardsCategory(Context ctx) {
        // Switch between Standard TV Home & Custom 11-Card Studio
        addSpaced(ctx, controlsBox, new SidraSegmentedControl(ctx, theme, customStudio ? "custom" : "standard",
            new String[][]{
                {"standard", theme.t("التخطيط الأصلي", "Standard TV")},
                {"custom", theme.t("استوديو مخصص", "Custom Grid")}
            },
            val -> {
                pushUndo();
                customStudio = "custom".equals(val);
                redrawPreview();
                rebuildSidebar();
            }), 10);

        if (!customStudio) {
            // Standard TV Card Order Controls (exact cards_order bits matching MainActivity.java!)
            if (!depthMode) {
                SidraGlassButton bSwap = new SidraGlassButton(ctx, theme, theme.t("تبديل الصلاة/القرآن", "Swap Top Pair"), "sliders_horizontal", false);
                bSwap.setOnClickListener(v -> { pushUndo(); cardsOrder ^= 1; redrawPreview(); rebuildSidebar(); });
                SidraGlassButton bTop = new SidraGlassButton(ctx, theme,
                    (cardsOrder & 2) != 0 ? theme.t("الأذكار بالأسفل", "Adhkar Bottom") : theme.t("الأذكار بالأعلى", "Adhkar Top"), "squares_four", false);
                bTop.setOnClickListener(v -> { pushUndo(); cardsOrder ^= 2; redrawPreview(); rebuildSidebar(); });
                if (landscapeMode) {
                    // Stack vertically in compact Landscape sidebar -> zero text truncation!
                    addSpaced(ctx, controlsBox, bSwap, 6);
                    addSpaced(ctx, controlsBox, bTop, 8);
                } else {
                    LinearLayout row = new LinearLayout(ctx);
                    row.setOrientation(HORIZONTAL);
                    LayoutParams p1 = new LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f); p1.setMarginEnd(SidraTokens.dp(ctx, 6));
                    row.addView(bSwap, p1);
                    row.addView(bTop, new LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f));
                    addSpaced(ctx, controlsBox, row, 10);
                }

        addSpaced(ctx, controlsBox, SidraSettingsRow.toggle(ctx, theme, "mosque", theme.t("كارت مواقيت الصلاة", "Prayer Times Card"), null, showPrayer, v -> { pushUndo(); showPrayer = !showPrayer; redrawPreview(); }), 6);
        addSpaced(ctx, controlsBox, SidraSettingsRow.toggle(ctx, theme, "book_open_text", theme.t("كارت المصحف والآية", "Holy Mushaf Card"), null, showVerse, v -> { pushUndo(); showVerse = !showVerse; redrawPreview(); }), 6);
        addSpaced(ctx, controlsBox, SidraSettingsRow.toggle(ctx, theme, "moon_stars", theme.t("كارت الأذكار اليومية", "Daily Adhkar Card"), null, showAdhkar, v -> { pushUndo(); showAdhkar = !showAdhkar; redrawPreview(); }), 6);
        addSpaced(ctx, controlsBox, SidraSettingsRow.toggle(ctx, theme, "sun_horizon", theme.t("كارت الطقس", "Weather Card"), null, showWeather, v -> { pushUndo(); showWeather = !showWeather; redrawPreview(); }), 6);
        addSpaced(ctx, controlsBox, SidraSettingsRow.toggle(ctx, theme, "hard_drives", theme.t("كارت حالة الجهاز", "Device Status Card"), null, showDevice, v -> { pushUndo(); showDevice = !showDevice; redrawPreview(); }), 6);
            } else {
                // Depth Mode compact cards picker (exact depth_cards pref!)
                String[][] dOpts = {
                    {"prayer,verse", theme.t("الصلاة + المصحف", "Prayer + Mushaf")},
                    {"prayer,verse,adhkar", theme.t("الصلاة + المصحف + الأذكار", "All 3 Cards")},
                    {"prayer,adhkar", theme.t("الصلاة + الأذكار", "Prayer + Adhkar")},
                    {"verse", theme.t("المصحف فقط", "Mushaf Only")}
                };
                addSpaced(ctx, controlsBox, new SidraChipGroup(ctx, theme, theme.t("كروت وضع العمق", "Depth Row Cards"), depthCards, dOpts, val -> {
                    pushUndo(); depthCards = val; redrawPreview(); rebuildSidebar();
                }), 10);
            }
        } else {
            // Custom 11-Card Studio Mode (exact StudioLayout.java rules!)
            controlsBox.addView(SidraSectionHeader.create(ctx, theme,
                theme.t("المحدد: ", "Selected: ") + (theme.isArabic() ? TvLayoutEngine.STUDIO_NAMES_AR[selectedStudioId] : TvLayoutEngine.STUDIO_NAMES_EN[selectedStudioId]), true));
            LinearLayout moveRow = new LinearLayout(ctx);
            moveRow.setOrientation(HORIZONTAL);
            SidraGlassButton bWider = new SidraGlassButton(ctx, theme, theme.t("توسيع +", "Wider +"), "sliders_horizontal", false);
            bWider.setOnClickListener(v -> {
                if (studioGrid.resize(selectedStudioId, 1)) { pushUndo(); redrawPreview(); rebuildSidebar(); }
                else if (studioGrid.resize(selectedStudioId, -1)) { pushUndo(); redrawPreview(); rebuildSidebar(); }
            });
            SidraGlassButton bRow = new SidraGlassButton(ctx, theme,
                studioGrid.second.contains(selectedStudioId) ? theme.t("للصف ١", "To Row 1") : theme.t("للصف ٢", "To Row 2"), "squares_four", false);
            bRow.setOnClickListener(v -> {
                pushUndo();
                studioGrid.move(selectedStudioId, 0, studioGrid.second.contains(selectedStudioId) ? -1 : 1);
                redrawPreview();
                rebuildSidebar();
            });
            LayoutParams m1 = new LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f); m1.setMarginEnd(SidraTokens.dp(ctx, 6));
            moveRow.addView(bWider, m1);
            moveRow.addView(bRow, new LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f));
            addSpaced(ctx, controlsBox, moveRow, 8);

            // 11-card add/remove catalog chips
            String[][] catalog = new String[TvLayoutEngine.STUDIO_NAMES_AR.length][2];
            for (int i = 0; i < catalog.length; i++) {
                boolean has = studioGrid.has(i);
                catalog[i][0] = String.valueOf(i);
                catalog[i][1] = (has ? "✓ " : "+ ") + (theme.isArabic() ? TvLayoutEngine.STUDIO_NAMES_AR[i] : TvLayoutEngine.STUDIO_NAMES_EN[i]);
            }
            addSpaced(ctx, controlsBox, new SidraChipGroup(ctx, theme, theme.t("كتالوج كروت التلفزيون (١١)", "TV Card Catalog (11)"),
                String.valueOf(selectedStudioId), catalog, val -> {
                    int id = Integer.parseInt(val);
                    if (id == selectedStudioId && studioGrid.has(id)) {
                        pushUndo();
                        studioGrid.remove(id);
                    } else {
                        selectedStudioId = id;
                        if (!studioGrid.has(id)) {
                            pushUndo();
                            if (!studioGrid.add(id, studioGrid.first)) {
                                studioGrid.two = true;
                                studioGrid.add(id, studioGrid.second);
                            }
                        }
                    }
                    redrawPreview();
                    rebuildSidebar();
                }), 10);
        }
    }

    private void buildElementsCategory(Context ctx) {
        addSpaced(ctx, controlsBox, SidraSettingsRow.toggle(ctx, theme, "clock", theme.t("الساعة الرئيسية", "Home Clock"), null, showClock, v -> { pushUndo(); showClock = !showClock; redrawPreview(); }), 6);
        addSpaced(ctx, controlsBox, SidraSettingsRow.toggle(ctx, theme, "moon_stars", theme.t("التاريخ الهجري والميلادي", "Hijri & Civil Date"), null, showDate, v -> { pushUndo(); showDate = !showDate; redrawPreview(); }), 6);
        addSpaced(ctx, controlsBox, SidraSettingsRow.toggle(ctx, theme, "sparkle", theme.t("عبارة الترحيب", "Greeting"), null, showGreeting, v -> { pushUndo(); showGreeting = !showGreeting; redrawPreview(); }), 6);
        addSpaced(ctx, controlsBox, SidraSettingsRow.toggle(ctx, theme, "squares_four", theme.t("الشريط السفلي (الدوك)", "TV Bottom Dock"), null, showDock, v -> { pushUndo(); showDock = !showDock; redrawPreview(); }), 6);
        addSpaced(ctx, controlsBox, SidraSettingsRow.toggle(ctx, theme, "broadcast", theme.t("شريط الإقامة", "Iqama banner"), null, showBanner, v -> { pushUndo(); showBanner = !showBanner; redrawPreview(); }), 6);
        addSpaced(ctx, controlsBox, SidraSettingsRow.toggle(ctx, theme, "sliders_horizontal", theme.t("الملف الشخصي ومركز التحكم", "Profile and control centre"), null, showQuick, v -> { pushUndo(); showQuick = !showQuick; redrawPreview(); }), 6);
        addSpaced(ctx, controlsBox, SidraSettingsRow.toggle(ctx, theme, "television", theme.t("آخر التطبيقات المفتوحة", "Recent Apps Row"), null, showRecent, v -> { pushUndo(); showRecent = !showRecent; redrawPreview(); }), 6);
    }

    private void buildBackdropCategory(Context ctx) {
        controlsBox.addView(SidraSectionHeader.create(ctx, theme, theme.t("نمط المشهد والتخطيط", "Home Layout Mode"), false));
        addSpaced(ctx, controlsBox, new SidraSegmentedControl(ctx, theme, depthMode ? "depth" : "normal",
            new String[][]{{"normal", theme.t("عادي (Normal)", "Normal")}, {"depth", theme.t("عمق (Depth)", "Depth")}},
            val -> { pushUndo(); depthMode = "depth".equals(val); redrawPreview(); rebuildSidebar(); }), 10);

        if (depthMode) {
            addSpaced(ctx, controlsBox, new SidraChipGroup(ctx, theme, theme.t("حجم ساعة العمق", "Depth Clock Size"), String.valueOf(depthSize),
                new String[][]{{"80", "80%"}, {"100", "100%"}, {"120", "120%"}},
                val -> { pushUndo(); depthSize = Integer.parseInt(val); redrawPreview(); }), 8);
            addSpaced(ctx, controlsBox, new SidraChipGroup(ctx, theme, theme.t("إزاحة أفقية", "Horizontal Shift"), String.valueOf(depthDx),
                new String[][]{{"-10", theme.t("يمين", "Start")}, {"0", theme.t("وسط", "Center")}, {"10", theme.t("يسار", "End")}},
                val -> { pushUndo(); depthDx = Integer.parseInt(val); redrawPreview(); }), 8);
            addSpaced(ctx, controlsBox, new SidraChipGroup(ctx, theme, theme.t("إزاحة رأسية", "Vertical Shift"), String.valueOf(depthDy),
                new String[][]{{"-4", theme.t("أعلى", "Up")}, {"0", theme.t("وسط", "Mid")}, {"4", theme.t("أسفل", "Down")}},
                val -> { pushUndo(); depthDy = Integer.parseInt(val); redrawPreview(); }), 8);
        }

        SidraGlassButton bPhoto = new SidraGlassButton(ctx, theme, theme.t("إرسال صورة جديدة للبيت", "Import Family Photo to TV"), "image", false);
        bPhoto.setOnClickListener(v -> app.pickPhotoForTv());
        addSpaced(ctx, controlsBox, bPhoto, 8);
    }

    private void buildClockCategory(Context ctx) {
        addSpaced(ctx, controlsBox, new SidraSegmentedControl(ctx, theme, clockStyle,
            new String[][]{{"digital", theme.t("رقمية", "Digital")}, {"analog", theme.t("عقارب", "Analog Dial")}},
            val -> { pushUndo(); clockStyle = val; redrawPreview(); rebuildSidebar(); }), 10);

        // the television sizes the dial only; digits have one size
        if ("analog".equals(clockStyle)) addSpaced(ctx, controlsBox, new SidraChipGroup(ctx, theme, theme.t("حجم ساعة العقارب", "Dial size"), String.valueOf(clockSizePct),
            new String[][]{{"80", "80%"}, {"100", "100%"}, {"120", "120%"}, {"140", "140%"}, {"160", "160%"}, {"180", "180%"}, {"200", "200%"}},
            val -> { pushUndo(); clockSizePct = Integer.parseInt(val); redrawPreview(); }), 10);
    }

    private void buildAppsCategory(Context ctx) {
        addSpaced(ctx, controlsBox, new SidraChipGroup(ctx, theme, theme.t("حجم بطاقات الدوك", "TV Dock Tile Size"), tiles,
            new String[][]{{"s", theme.t("صغير (٦)", "Small (6)")}, {"m", theme.t("متوسط (٥)", "Medium (5)")}, {"l", theme.t("كبير (٤)", "Large (4)")}},
            val -> { pushUndo(); tiles = val; redrawPreview(); }), 10);

        addSpaced(ctx, controlsBox, new SidraChipGroup(ctx, theme, theme.t("عدد تطبيقات الدوك", "Dock Capacity"), String.valueOf(dockCount),
            new String[][]{{"0", theme.t("تلقائي", "Auto")}, {"4", "4"}, {"5", "5"}, {"6", "6"}, {"7", "7"}, {"8", "8"}, {"9", "9"}, {"10", "10"}, {"11", "11"}, {"12", "12"}},
            val -> { pushUndo(); dockCount = Integer.parseInt(val); redrawPreview(); }), 10);
    }

    private void buildLookCategory(Context ctx) {
        addSpaced(ctx, controlsBox, new SidraChipGroup(ctx, theme, theme.t("لون إضاءة التلفزيون", "TV Accent Theme"), tvTheme,
            new String[][]{
                {"gold", theme.t("ذهبي", "Gold")},
                {"silver", theme.t("فضي", "Silver")},
                {"emerald", theme.t("زمردي", "Emerald")},
                {"rose", theme.t("وردي", "Rose")}
            },
            val -> { pushUndo(); tvTheme = val; redrawPreview(); }), 10);

        addSpaced(ctx, controlsBox, SidraSettingsRow.toggle(ctx, theme, "sparkle", theme.t("ضبابية الزجاج", "TV Glass Blur"),
            theme.t("تفعيل خلفية الزجاج المصنفر على التلفزيون", "Frosted glass cards on TV"), glassBlur,
            v -> { pushUndo(); glassBlur = !glassBlur; redrawPreview(); }), 8);

        addSpaced(ctx, controlsBox, SidraSettingsRow.toggle(ctx, theme, "television", theme.t("معاينة نقية بدون حدود التحديد", "Clean Preview (Hide Guides)"),
            theme.t("إخفاء إطار ومقابض التحديد لمشاهدة التلفزيون كما هو", "Hide selection rim & handles"), cleanPreview,
            v -> { cleanPreview = !cleanPreview; redrawPreview(); }), 8);

        SidraGlassButton bLand = new SidraGlassButton(ctx, theme,
            landscapeMode ? theme.t("التبديل للوضع العمودي", "Switch to Portrait") : theme.t("وضع تحرير أفقي 16:9", "Landscape 16:9 Mode"),
            "television", false);
        bLand.setOnClickListener(v -> {
            landscapeMode = !landscapeMode;
            app.setLandscape(landscapeMode);
            applyWorkspaceLayout();
            rebuildSidebar();
        });
        addSpaced(ctx, controlsBox, bLand, 8);

        SidraGlassButton bReset = new SidraGlassButton(ctx, theme, theme.t("استعادة الافتراضي", "Reset to TV Defaults"), "sparkle", false);
        bReset.setOnClickListener(v -> {
            pushUndo();
            depthMode = false; customStudio = false;
            showPrayer = true; showVerse = true; showAdhkar = true; showWeather = true; showDevice = true;
            showClock = true; showDate = true; showGreeting = true; showDock = true;
            cardsOrder = 0; dockCount = 0; tiles = "m"; clockStyle = "digital"; clockSizePct = 100; tvTheme = "gold";
            studioGrid = TvLayoutEngine.StudioGrid.defaults();
            redrawPreview();
            rebuildSidebar();
            app.toast(theme.t("تمت استعادة الإعدادات الافتراضية", "Reset to TV default layout"));
        });
        addSpaced(ctx, controlsBox, bReset, 8);
    }

    private static void addSpaced(Context ctx, LinearLayout parent, View v, int dpBottom) {
        LayoutParams lp = new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = SidraTokens.dp(ctx, dpBottom);
        parent.addView(v, lp);
    }

    /** Syncs CardStudioView live & draft state into the unified TvSceneState and redraws TvSceneCanvasView. */
    private void redrawPreview() {
        scene.tvBackdrop = tvBackdrop;
        scene.tvAr = tvAr;
        scene.liveClockAr = liveClockAr; scene.liveClockEn = liveClockEn;
        scene.liveAmPmAr = liveAmPmAr; scene.liveAmPmEn = liveAmPmEn;
        scene.liveGreetingAr = liveGreetingAr; scene.liveGreetingEn = liveGreetingEn;
        scene.liveDateAr = liveDateAr; scene.liveDateEn = liveDateEn;
        scene.livePrayerRemAr = livePrayerRemAr; scene.livePrayerRemEn = livePrayerRemEn;
        scene.liveReadingLabel = liveReadingLabel;
        scene.nextPrayerSlot = nextPrayerSlot;
        scene.mushafPage = mushafPage;
        scene.liveVerseText = liveVerseText; scene.liveVerseRef = liveVerseRef;
        scene.liveAdhkarPeriodAr = liveAdhkarPeriodAr; scene.liveAdhkarPeriodEn = liveAdhkarPeriodEn;
        scene.liveAdhkarWhenAr = liveAdhkarWhenAr; scene.liveAdhkarWhenEn = liveAdhkarWhenEn;
        scene.liveAdhkarText = liveAdhkarText; scene.liveAdhkarSource = liveAdhkarSource; scene.liveAdhkarCount = liveAdhkarCount;
        scene.liveWeatherDesc = liveWeatherDesc; scene.livePlaceAr = livePlaceAr; scene.livePlaceEn = livePlaceEn;
        scene.liveTempStrAr = liveTempStrAr; scene.liveRamLabelAr = liveRamLabelAr; scene.liveDiskLabelAr = liveDiskLabelAr;
        scene.liveTemp = liveTemp; scene.liveHi = liveHi; scene.liveLo = liveLo;
        scene.ramUsedGb = ramUsedGb; scene.ramTotalGb = ramTotalGb; scene.diskUsedGb = diskUsedGb; scene.diskTotalGb = diskTotalGb;

        scene.livePrayers.clear();
        for (PrayerSlot ps : livePrayers) {
            TvSceneState.PrayerSlot s = new TvSceneState.PrayerSlot();
            s.ar = ps.ar; s.en = ps.en; s.timeAr = ps.timeAr; s.timeEn = ps.timeEn;
            scene.livePrayers.add(s);
        }
        scene.liveDockApps.clear();
        for (DockTile dt : liveDockApps) {
            TvSceneState.DockTile d = new TvSceneState.DockTile();
            d.pkg = dt.pkg; d.name = dt.name; d.isAddons = dt.isAddons;
            scene.liveDockApps.add(d);
        }
        scene.dockBitmaps.clear();
        scene.dockBitmaps.putAll(dockBitmaps);
        scene.dockTileTints.clear();
        scene.dockTileTints.putAll(dockTileTints);

        scene.depthMode = depthMode;
        scene.customStudio = customStudio;
        scene.showPrayer = showPrayer; scene.showVerse = showVerse; scene.showAdhkar = showAdhkar;
        scene.showWeather = showWeather; scene.showDevice = showDevice;
        scene.showClock = showClock; scene.showDate = showDate; scene.showGreeting = showGreeting;
        scene.showDock = showDock; scene.glassBlur = glassBlur;
        scene.cardsOrder = cardsOrder; scene.dockCount = dockCount; scene.clockSizePct = clockSizePct;
        scene.depthSize = depthSize; scene.depthDx = depthDx; scene.depthDy = depthDy;
        scene.clockStyle = clockStyle; scene.tiles = tiles; scene.tvTheme = tvTheme; scene.depthCards = depthCards;
        scene.studioGrid = studioGrid;

        previewCanvas.setConnected(app.isConnected());
        previewCanvas.setSelection(selectedStdCard, selectedStudioId);
        previewCanvas.setCleanPreview(cleanPreview);
        previewCanvas.invalidate();
    }
}
