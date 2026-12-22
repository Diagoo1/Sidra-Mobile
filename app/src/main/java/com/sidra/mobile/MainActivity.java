package com.sidra.mobile;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ActivityInfo;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import com.sidra.mobile.app.AppController;
import com.sidra.mobile.core.network.TvApiClient;
import com.sidra.mobile.core.network.TvAssetLoader;
import com.sidra.mobile.core.storage.SidraPrefs;
import com.sidra.mobile.designsystem.SidraBackgroundView;
import com.sidra.mobile.designsystem.SidraToast;
import com.sidra.mobile.designsystem.glass.SidraGlassDrawable;
import com.sidra.mobile.designsystem.icons.SidraIcons;
import com.sidra.mobile.designsystem.motion.SidraMotion;
import com.sidra.mobile.designsystem.navigation.SidraGlassDock;
import com.sidra.mobile.designsystem.theme.SidraTheme;
import com.sidra.mobile.designsystem.tokens.SidraTokens;
import com.sidra.mobile.designsystem.glass.GlassBlur;
import com.sidra.mobile.features.about.DeveloperAboutView;
import com.sidra.mobile.features.addons.AddonsScreen;
import com.sidra.mobile.features.floating.FloatingCardsScreen;
import com.sidra.mobile.features.home.HomeConfigScreen;
import com.sidra.mobile.features.home.HomeScreen;
import com.sidra.mobile.features.library.LibraryScreen;
import com.sidra.mobile.features.maintenance.MaintenanceScreens;
import com.sidra.mobile.features.onboarding.OnboardingView;
import com.sidra.mobile.features.prayer.PrayerScreen;
import com.sidra.mobile.features.remote.RemoteScreen;
import com.sidra.mobile.features.scenes.ScenesScreen;
import com.sidra.mobile.features.screensaver.SaverScreen;
import com.sidra.mobile.features.settings.SettingsScreen;
import com.sidra.mobile.features.studio.CardStudioView;
import java.util.HashMap;
import java.util.Map;
import org.json.JSONObject;

public final class MainActivity extends Activity implements AppController {
    private SidraPrefs prefs;
    private SidraTheme theme;
    private TvApiClient api;
    private TvAssetLoader assetLoader;
    private static final int REQ_PICK_PHOTO = 701;
    private SidraBackgroundView rootBg;
    private FrameLayout fullOverlay;
    private LinearLayout shellColumn;
    private FrameLayout topBarSlot;
    private ScrollView mainScroll;
    private FrameLayout mainContent;
    private FrameLayout dockSlot;
    private SidraGlassDock dock;
    private SidraToast toastHelper;

    private String activeIp = "";
    private boolean previewMode = false;
    private int currentTab = 0;
    private String currentSub = null;
    private int lastNavInsetPx = 0;
    private final Map<String, JSONObject> domainCache = new HashMap<>();
    private final View[] tabCache = new View[4];
    private View activeSubView = null;

    private int resolveContentMaxWidth() {
        int pxW = getResources().getDisplayMetrics().widthPixels;
        int screenDp = Math.round(pxW / getResources().getDisplayMetrics().density);
        if (screenDp >= 780) return Math.min(pxW, SidraTokens.dp(this, 880));
        return ViewGroup.LayoutParams.MATCH_PARENT;
    }

    private void updateResponsiveLayoutMetrics() {
        if (mainContent == null) return;
        int screenDp = Math.round(getResources().getDisplayMetrics().widthPixels / getResources().getDisplayMetrics().density);
        int hp = SidraTokens.dp(this, screenDp < 350 ? 12 : (screenDp >= 600 ? 22 : 16));
        int curBot = Math.max(mainContent.getPaddingBottom(), SidraTokens.dp(this, 156));
        mainContent.setPadding(hp, SidraTokens.dp(this, 12), hp, curBot);
        ViewGroup.LayoutParams lp = mainContent.getLayoutParams();
        if (lp != null) {
            lp.width = resolveContentMaxWidth();
            mainContent.setLayoutParams(lp);
        }
    }

    private void updateScrollBottomClearance() {
        if (mainContent == null) return;
        int screenDp = Math.round(getResources().getDisplayMetrics().widthPixels / getResources().getDisplayMetrics().density);
        int hp = SidraTokens.dp(this, screenDp < 350 ? 12 : (screenDp >= 600 ? 22 : 16));
        int dh = dockSlot != null ? dockSlot.getHeight() : 0;
        int clearance = Math.max(SidraTokens.dp(this, 136), dh + lastNavInsetPx + SidraTokens.dp(this, 44));
        if (mainContent.getPaddingBottom() != clearance || mainContent.getPaddingLeft() != hp) {
            mainContent.setPadding(hp, SidraTokens.dp(this, 12), hp, clearance);
        }
    }

    private void invalidateTabCache() {
        for (int i = 0; i < tabCache.length; i++) tabCache[i] = null;
        activeSubView = null;
        if (mainContent != null) mainContent.removeAllViews();
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        com.sidra.mobile.core.Report.watchCrashes(this);
        getWindow().setStatusBarColor(SidraTokens.BG_BASE);
        getWindow().setNavigationBarColor(SidraTokens.BG_BASE);

        prefs = new SidraPrefs(this);
        theme = new SidraTheme(this, prefs);
        api = new TvApiClient(prefs);
        api.setLink(this::linkState);
        assetLoader = new TvAssetLoader(prefs);

        rootBg = new SidraBackgroundView(this);
        toastHelper = new SidraToast(rootBg, theme);

        shellColumn = new LinearLayout(this);
        shellColumn.setOrientation(LinearLayout.VERTICAL);

        topBarSlot = new FrameLayout(this);
        shellColumn.addView(topBarSlot, new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        mainScroll = new ScrollView(this);
        mainScroll.setVerticalScrollBarEnabled(false);
        mainScroll.setClipToPadding(false);
        mainContent = new FrameLayout(this);
        updateResponsiveLayoutMetrics();
        mainScroll.addView(mainContent, new FrameLayout.LayoutParams(
            resolveContentMaxWidth(), ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.CENTER_HORIZONTAL));
        shellColumn.addView(mainScroll, new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        rootBg.addView(shellColumn, new FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        // Stronger smooth bottom fade scrim behind floating dock so scrolling text never clutters the dock
        View dockScrim = new View(this);
        dockScrim.setBackground(new GradientDrawable(
            GradientDrawable.Orientation.TOP_BOTTOM,
            new int[]{0x000C252C, 0xCC0C252C, 0xF50C252C, 0xFF0C252C}
        ));
        rootBg.addView(dockScrim, new FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, SidraTokens.dp(this, 134), Gravity.BOTTOM));

        dockSlot = new FrameLayout(this);
        int screenDp = Math.round(getResources().getDisplayMetrics().widthPixels / getResources().getDisplayMetrics().density);
        int dockMaxW = screenDp >= 600 ? SidraTokens.dp(this, 560) : ViewGroup.LayoutParams.MATCH_PARENT;
        FrameLayout.LayoutParams dlp = new FrameLayout.LayoutParams(
            dockMaxW, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL);
        int dm = SidraTokens.dp(this, screenDp < 350 ? 10 : 16);
        dlp.setMargins(dm, 0, dm, SidraTokens.dp(this, 14));
        rootBg.addView(dockSlot, dlp);
        dockSlot.addOnLayoutChangeListener((v, l, t, r, b, ol, ot, or2, ob) -> updateScrollBottomClearance());
        rootBg.setOnApplyWindowInsetsListener((v, insets) -> {
            lastNavInsetPx = insets.getSystemWindowInsetBottom();
            updateScrollBottomClearance();
            return insets;
        });

        // Remove redundant opaque background on fullOverlay when hidden to reduce overdraw
        fullOverlay = new FrameLayout(this);
        fullOverlay.setVisibility(View.GONE);
        rootBg.addView(fullOverlay, new FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        setContentView(rootBg);
        GlassBlur.behindModals(shellColumn, dockScrim, dockSlot, fullOverlay);
        if (GlassBlur.supported(this)) dockScrim.setBackground(new GradientDrawable(
            GradientDrawable.Orientation.TOP_BOTTOM,
            new int[]{0x000C252C, 0x330C252C, 0x800C252C, 0xB00C252C}));
        rebuildChrome();

        // Start on Onboarding welcome screen, or seamlessly restore connected state across font-scale/density changes!
        if (savedInstanceState != null) {
            activeIp = savedInstanceState.getString("activeIp", "");
            previewMode = savedInstanceState.getBoolean("previewMode", false);
            currentTab = savedInstanceState.getInt("currentTab", 0);
            currentSub = savedInstanceState.getString("currentSub", null);
            if (!activeIp.isEmpty() || previewMode) {
                rebuildChrome();
                renderCurrentScreen();
                return;
            }
        }
        openOnboarding(false);
        WhatsNew.showOnce(this, theme);
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putString("activeIp", activeIp);
        outState.putBoolean("previewMode", previewMode);
        outState.putInt("currentTab", currentTab);
        outState.putString("currentSub", currentSub);
    }

    private void rebuildChrome() {
        int dir = theme.isArabic() ? View.LAYOUT_DIRECTION_RTL : View.LAYOUT_DIRECTION_LTR;
        rootBg.setLayoutDirection(dir);
        shellColumn.setLayoutDirection(dir);

        // Top Header Bar
        topBarSlot.removeAllViews();
        LinearLayout top = new LinearLayout(this);
        top.setOrientation(LinearLayout.HORIZONTAL);
        top.setGravity(Gravity.CENTER_VERTICAL);
        int hp = SidraTokens.dp(this, 16), vp = SidraTokens.dp(this, 12);
        top.setPaddingRelative(hp, vp, hp, vp);
        top.setBackgroundColor(0x660C252C);

        LinearLayout brand = new LinearLayout(this);
        brand.setOrientation(LinearLayout.HORIZONTAL);
        brand.setGravity(Gravity.CENTER_VERTICAL);
        FrameLayout logoBox = new FrameLayout(this);
        logoBox.setBackground(new SidraGlassDrawable(this, SidraGlassDrawable.Tier.INTERACTIVE, theme.accent(), 11));
        ImageView logoIv = new ImageView(this);
        int lSz = SidraTokens.dp(this, 18);
        logoIv.setImageDrawable(SidraIcons.get(this, "sidra_logo", theme.accent()));
        logoBox.addView(logoIv, new FrameLayout.LayoutParams(lSz, lSz, Gravity.CENTER));
        LinearLayout.LayoutParams llp = new LinearLayout.LayoutParams(SidraTokens.dp(this, 34), SidraTokens.dp(this, 34));
        llp.setMarginEnd(SidraTokens.dp(this, 12));
        brand.addView(logoBox, llp);

        TextView tvBrand = new TextView(this);
        tvBrand.setText(theme.t("سِدرة", "Sidra"));
        tvBrand.setTextColor(SidraTokens.INK);
        tvBrand.setTextSize(19f);
        tvBrand.setTypeface(theme.bold());
        brand.addView(tvBrand);

        // Official Edition Badge: shown ONLY on SIDRA Lite (no FULL badge on primary SIDRA!)
        if (BuildConfig.EDITION_BADGE != null && !BuildConfig.EDITION_BADGE.isEmpty()) {
            TextView edTag = new TextView(this);
            edTag.setText(BuildConfig.EDITION_BADGE);
            edTag.setTextColor(SidraTokens.INK_2);
            edTag.setTextSize(10f);
            edTag.setTypeface(theme.bold());
            edTag.setPadding(SidraTokens.dp(this, 8), SidraTokens.dp(this, 2), SidraTokens.dp(this, 8), SidraTokens.dp(this, 2));
            edTag.setBackground(new SidraGlassDrawable(this, SidraGlassDrawable.Tier.SURFACE, theme.accent(), SidraTokens.R_PILL));
            LinearLayout.LayoutParams btlp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            btlp.setMarginStart(SidraTokens.dp(this, 8));
            brand.addView(edTag, btlp);
        }

        top.addView(brand, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        // Connection status pill
        LinearLayout chip = new LinearLayout(this);
        chip.setOrientation(LinearLayout.HORIZONTAL);
        chip.setGravity(Gravity.CENTER_VERTICAL);
        chip.setPadding(SidraTokens.dp(this, 13), SidraTokens.dp(this, 6), SidraTokens.dp(this, 13), SidraTokens.dp(this, 6));
        chip.setBackground(new SidraGlassDrawable(this, SidraGlassDrawable.Tier.SURFACE, theme.accent(), SidraTokens.R_PILL));
        View dot = new View(this);
        int dSz = SidraTokens.dp(this, 7);
        GradientDrawable dg = new GradientDrawable();
        dg.setShape(GradientDrawable.OVAL);
        dg.setColor(isConnected() ? (tvReachable ? SidraTokens.SEM_OK : SidraTokens.SEM_ERR) : (isPreviewMode() ? SidraTokens.GOLD_WELCOME : SidraTokens.SEM_ERR));
        dot.setBackground(dg);
        LinearLayout.LayoutParams dtlp = new LinearLayout.LayoutParams(dSz, dSz);
        dtlp.setMarginEnd(SidraTokens.dp(this, 8));
        chip.addView(dot, dtlp);
        TextView cTxt = new TextView(this);
        cTxt.setText(isConnected()
            ? (tvReachable ? theme.t("متصل", "Connected") : theme.t("لا يرد", "Not answering"))
            : (isPreviewMode() ? theme.t("وضع المعاينة", "Preview Only") : theme.t("غير متصل", "Disconnected")));
        cTxt.setTextColor(SidraTokens.INK_2);
        cTxt.setTextSize(12.5f);
        cTxt.setTypeface(theme.semibold());
        chip.addView(cTxt);
        top.addView(chip);
        topBarSlot.addView(top);

        // Floating Liquid Glass Bottom Dock (centered & width-capped on Tablet/Landscape)
        dockSlot.removeAllViews();
        dock = new SidraGlassDock(this, theme, idx -> {
            currentTab = idx;
            currentSub = null;
            shownScreen = "";   // a tap on the dock starts at the top
            renderCurrentScreen();
        });
        dock.setActive(currentTab, false);
        if (GlassBlur.supported(this)) dock.blurOver(rootBg, shellColumn);
        int screenDp = Math.round(getResources().getDisplayMetrics().widthPixels / getResources().getDisplayMetrics().density);
        int dockW = screenDp >= 600 ? SidraTokens.dp(this, 520) : ViewGroup.LayoutParams.MATCH_PARENT;
        dockSlot.addView(dock, new FrameLayout.LayoutParams(dockW, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.CENTER_HORIZONTAL));
        dockSlot.addOnLayoutChangeListener((v, l, t, r, b, ol, ot, or, ob) -> {
            if ((b - t) != (ob - ot)) updateScrollBottomClearance();
        });
        dockSlot.post(this::updateScrollBottomClearance);
    }

    /** which screen is showing, so a redraw of the same one (after a save) keeps its place */
    private String shownScreen = "";

    private String slidKey = "";
    private int slidTab, slidDepth;

    /** which side the next page comes from; 0 when the same page is only being redrawn */
    private int slideSide(String key) {
        int depth = currentSub == null ? 0
            : currentSub.startsWith(com.sidra.mobile.features.tv.TvFeaturesScreen.PREFIX)
                && com.sidra.mobile.features.tv.TvFeaturesScreen.parent(currentSub) != null ? 2 : 1;
        int step = key.equals(slidKey) ? 0
            : depth != slidDepth ? Integer.signum(depth - slidDepth)
            : currentTab != slidTab ? Integer.signum(currentTab - slidTab) : 1;
        slidKey = key;
        slidTab = currentTab;
        slidDepth = depth;
        return theme.isArabic() ? -step : step;
    }

    private void renderCurrentScreen() {
        String key = currentSub != null ? currentSub : "tab" + currentTab;
        int keep = key.equals(shownScreen) ? mainScroll.getScrollY() : 0;
        shownScreen = key;
        mainScroll.scrollTo(0, 0);
        if (keep > 0) mainScroll.post(() -> mainScroll.scrollTo(0, keep));
        if (activeSubView != null) {
            mainContent.removeView(activeSubView);
            activeSubView = null;
        }
        View screen;
        if (currentSub != null) {
            for (View tv : tabCache) {
                if (tv != null && tv.getVisibility() != View.GONE) tv.setVisibility(View.GONE);
            }
            if ("home_cfg".equals(currentSub)) screen = HomeConfigScreen.create(this, this);
            else if ("scenes_cfg".equals(currentSub)) screen = ScenesScreen.create(this, this);
            else if ("saver_cfg".equals(currentSub)) screen = SaverScreen.create(this, this);
            else if ("prayer_cfg".equals(currentSub)) screen = PrayerScreen.create(this, this);
            else if ("floating_cfg".equals(currentSub)) screen = FloatingCardsScreen.create(this, this);
            else if ("set_accent".equals(currentSub)) screen = SettingsScreen.createAccent(this, this);
            else if ("set_lang".equals(currentSub)) screen = SettingsScreen.createLanguage(this, this);
            else if ("set_addons".equals(currentSub)) screen = AddonsScreen.create(this, this);
            else if ("set_a11y".equals(currentSub)) screen = MaintenanceScreens.createAccessibility(this, this);
            else if ("design_cfg".equals(currentSub)) screen = com.sidra.mobile.features.design.DesignScreen.create(this, this);
            else if ("set_device".equals(currentSub)) screen = MaintenanceScreens.createDevice(this, this);
            else if (currentSub.startsWith(com.sidra.mobile.features.tv.TvFeaturesScreen.PREFIX))
                screen = com.sidra.mobile.features.tv.TvFeaturesScreen.create(this, this, currentSub);
            else screen = HomeScreen.create(this, this);
            activeSubView = screen;
            mainContent.addView(screen, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        } else {
            // Keep cached primary tab views attached and toggle visibility for zero-detach 60fps transitions
            int t = Math.max(0, Math.min(3, currentTab));
            if (tabCache[t] == null) {
                if (t == 1) tabCache[t] = RemoteScreen.create(this, this);
                else if (t == 2) tabCache[t] = LibraryScreen.create(this, this);
                else if (t == 3) tabCache[t] = SettingsScreen.create(this, this);
                else tabCache[t] = HomeScreen.create(this, this);
                mainContent.addView(tabCache[t], new FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
            }
            for (int i = 0; i < tabCache.length; i++) {
                if (tabCache[i] != null) {
                    int want = (i == t) ? View.VISIBLE : View.GONE;
                    if (tabCache[i].getVisibility() != want) {
                        if (want == View.GONE) tabCache[i].animate().cancel();
                        tabCache[i].setVisibility(want);
                    }
                }
            }
            screen = tabCache[t];
        }
        SidraMotion.slideIn(screen, slideSide(key), theme, () -> { if (dock != null) dock.refreshBlur(); });
        if (dock != null) dock.setActive(currentTab, true);
    }

    @Override
    public void onConfigurationChanged(android.content.res.Configuration newConfig) {
        super.onConfigurationChanged(newConfig);
        updateResponsiveLayoutMetrics();
        if (fullOverlay.getVisibility() == View.VISIBLE && fullOverlay.getChildCount() > 0) {
            View top = fullOverlay.getChildAt(0);
            boolean isLand = newConfig.orientation == android.content.res.Configuration.ORIENTATION_LANDSCAPE;
            if (top instanceof CardStudioView) {
                ((CardStudioView) top).onOrientationChanged(isLand);
            } else if (top instanceof OnboardingView) {
                ((OnboardingView) top).onOrientationChanged(isLand);
            } else if (top instanceof DeveloperAboutView) {
                ((DeveloperAboutView) top).onOrientationChanged(isLand);
            }
        } else {
            invalidateTabCache();
            renderCurrentScreen();
        }
    }

    @Override public Context context() { return this; }
    @Override public SidraTheme theme() { return theme; }
    @Override public SidraPrefs prefs() { return prefs; }
    @Override public TvApiClient api() { return api; }
    @Override public TvAssetLoader assets() { return assetLoader; }
    @Override public String currentIp() { return activeIp; }
    @Override public boolean isConnected() { return !activeIp.isEmpty() && !previewMode; }

    /** whether the television answered last time: the badge says what is, not what was once connected */
    private boolean tvReachable = true;

    private void linkState(String ip, boolean reachable, boolean pairingLost) {
        if (isFinishing() || isDestroyed() || !isConnected() || !activeIp.equals(ip)) return;
        if (reachable != tvReachable) { tvReachable = reachable; rebuildChrome(); }
        // the television forgot this phone: straight to the code, once, rather than a message on every tap
        if (pairingLost && fullOverlay.getVisibility() != View.VISIBLE) openOnboarding(true);
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (api != null && isConnected()) api.probe(activeIp, r -> {});
    }
    @Override public boolean isPreviewMode() { return previewMode; }
    @Override public void toast(String msg) { toastHelper.show(msg); }

    @Override
    public void openTab(int tabIndex) {
        fullOverlay.setVisibility(View.GONE);
        fullOverlay.removeAllViews();
        currentTab = Math.max(0, Math.min(3, tabIndex));
        currentSub = null;
        renderCurrentScreen();
    }

    @Override
    public void openSub(String subId) {
        if ("about_dev".equals(subId)) {
            openDeveloperAbout();
            return;
        }
        currentSub = subId;
        renderCurrentScreen();
    }

    private void openDeveloperAbout() {
        fullOverlay.removeAllViews();
        DeveloperAboutView about = new DeveloperAboutView(this, this, () -> {
            fullOverlay.setVisibility(View.GONE);
            fullOverlay.removeAllViews();
        });
        fullOverlay.addView(about, new FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        fullOverlay.setVisibility(View.VISIBLE);
        fullOverlay.setBackgroundColor(0xFF0C252C);
        SidraMotion.fadeIn(about, theme);
    }

    @Override
    public void closeSub() {
        currentSub = null;
        renderCurrentScreen();
    }

    @Override
    public void openOnboarding(boolean jumpToPin) {
        setImmersive(false);
        fullOverlay.removeAllViews();
        fullOverlay.addView(new OnboardingView(this, this, jumpToPin),
            new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        fullOverlay.setVisibility(View.VISIBLE);
        fullOverlay.setBackgroundColor(SidraTokens.BG_BASE);
    }

    @Override
    public void openDiscovery() {
        setImmersive(false);
        fullOverlay.removeAllViews();
        OnboardingView ov = new OnboardingView(this, this, false);
        ov.openDiscoveryDirectly();
        fullOverlay.addView(ov,
            new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        fullOverlay.setVisibility(View.VISIBLE);
        fullOverlay.setBackgroundColor(SidraTokens.BG_BASE);
    }

    @Override
    public void openStudio() {
        fullOverlay.removeAllViews();
        CardStudioView studio = new CardStudioView(this, this, () -> {
            setImmersive(false);
            setLandscape(false);
            fullOverlay.setVisibility(View.GONE);
            fullOverlay.removeAllViews();
        });
        fullOverlay.addView(studio, new FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        fullOverlay.setVisibility(View.VISIBLE);
        fullOverlay.setBackgroundColor(SidraTokens.BG_BASE);
        SidraMotion.fadeIn(studio, theme);
    }

    @Override
    public void setLandscape(boolean landscape) {
        setRequestedOrientation(landscape ? ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE : ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED);
    }

    @Override
    @SuppressWarnings("deprecation")
    public void setImmersive(boolean immersive) {
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.R) {
            android.view.WindowInsetsController ctrl = getWindow().getInsetsController();
            if (ctrl != null) {
                if (immersive) {
                    ctrl.setSystemBarsBehavior(android.view.WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE);
                    ctrl.hide(android.view.WindowInsets.Type.statusBars() | android.view.WindowInsets.Type.navigationBars());
                } else {
                    ctrl.show(android.view.WindowInsets.Type.statusBars() | android.view.WindowInsets.Type.navigationBars());
                }
            }
        } else {
            View decor = getWindow().getDecorView();
            if (immersive) {
                decor.setSystemUiVisibility(
                    View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                    | View.SYSTEM_UI_FLAG_FULLSCREEN
                    | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                    | View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                    | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                    | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION);
            } else {
                decor.setSystemUiVisibility(View.SYSTEM_UI_FLAG_VISIBLE);
            }
        }
    }

    @Override
    public void pickPhotoForTv() {
        if (!isConnected()) { toast(theme.t("التلفزيون غير متصل", "TV not connected")); return; }
        Intent i = new Intent(Intent.ACTION_GET_CONTENT);
        i.setType("image/*");
        try { startActivityForResult(i, REQ_PICK_PHOTO); }
        catch (Exception e) { toast(theme.t("تعذّر فتح المعرض", "Cannot open gallery")); }
    }

    private static final int REQ_SAVE_BACKUP = 7311, REQ_OPEN_BACKUP = 7312;

    @Override
    public void saveBackupToPhone() {
        Intent i = new Intent(Intent.ACTION_CREATE_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE)
            .setType("application/zip").putExtra(Intent.EXTRA_TITLE, "Sidra-backup.zip");
        try { startActivityForResult(i, REQ_SAVE_BACKUP); }
        catch (Exception e) { toast(theme.t("تعذّر فتح الملفات", "Cannot open files")); }
    }

    @Override
    public void sendBackupToTv() {
        Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("application/zip");
        try { startActivityForResult(i, REQ_OPEN_BACKUP); }
        catch (Exception e) { toast(theme.t("تعذّر فتح الملفات", "Cannot open files")); }
    }

    @Override
    protected void onActivityResult(int req, int res, Intent data) {
        super.onActivityResult(req, res, data);
        if ((req == REQ_SAVE_BACKUP || req == REQ_OPEN_BACKUP) && res == RESULT_OK && data != null && data.getData() != null) {
            Uri file = data.getData();
            String ip = activeIp;
            if (req == REQ_SAVE_BACKUP) api.downloadBackup(ip, getContentResolver(), file, r -> toast(r.optBoolean("ok")
                ? theme.t("حُفظت النسخة على الهاتف", "Copy saved on the phone")
                : theme.t("تعذّر الحفظ: افتح صلاحية النسخ من التلفزيون", "Could not save: allow backup on the TV")));
            else new Thread(() -> {
                try (java.io.InputStream in = getContentResolver().openInputStream(file)) {
                    java.io.ByteArrayOutputStream all = new java.io.ByteArrayOutputStream();
                    byte[] b = new byte[16384];
                    int n;
                    while ((n = in.read(b)) > 0 && all.size() <= 80 << 20) all.write(b, 0, n);
                    api.restoreBackup(ip, all.toByteArray(), r -> toast(r.optBoolean("ok")
                        ? theme.t("وصلت النسخة، طبّقها من التلفزيون", "Sent: apply it on the TV")
                        : theme.t("تعذّر الإرسال: افتح صلاحية النسخ من التلفزيون", "Could not send: allow backup on the TV")));
                } catch (Exception e) {
                    runOnUiThread(() -> toast(theme.t("تعذّر قراءة الملف", "Could not read the file")));
                }
            }).start();
            return;
        }
        if (req == REQ_PICK_PHOTO && res == RESULT_OK && data != null && data.getData() != null) {
            Uri uri = data.getData();
            toast(theme.t("جارٍ إرسال الصورة للتلفزيون...", "Uploading photo to TV..."));
            new Thread(() -> {
                try (java.io.InputStream is = getContentResolver().openInputStream(uri)) {
                    Bitmap raw = BitmapFactory.decodeStream(is);
                    if (raw == null) return;
                    int maxW = 1920;
                    Bitmap scaled = raw.getWidth() > maxW
                        ? Bitmap.createScaledBitmap(raw, maxW, Math.round(raw.getHeight() * (maxW / (float) raw.getWidth())), true)
                        : raw;
                    java.io.ByteArrayOutputStream bo = new java.io.ByteArrayOutputStream();
                    scaled.compress(Bitmap.CompressFormat.JPEG, 86, bo);
                    if (scaled != raw) scaled.recycle();
                    raw.recycle();
                    api.uploadPhoto(activeIp, bo.toByteArray(), r ->
                        toast(r != null && r.optBoolean("ok")
                            ? theme.t("تمت إضافة الصورة لصور البيت على التلفزيون", "Photo added to TV photos")
                            : theme.t("تعذّر رفع الصورة", "Photo upload failed")));
                } catch (Exception e) {
                    runOnUiThread(() -> toast(theme.t("تعذّر قراءة الصورة", "Could not read photo")));
                }
            }).start();
        }
    }

    @Override
    public void onTvConnected(String ip, boolean preview) {
        this.activeIp = ip == null ? "" : ip;
        tvReachable = true;
        this.previewMode = preview;
        domainCache.clear();
        invalidateTabCache();
        assetLoader.clearCache();
        fullOverlay.setVisibility(View.GONE);
        fullOverlay.removeAllViews();
        currentTab = 0;
        currentSub = null;
        rebuildChrome();
        renderCurrentScreen();
    }

    @Override
    public void refreshAllChrome() {
        invalidateTabCache();
        rebuildChrome();
        if (fullOverlay.getVisibility() != View.VISIBLE) {
            renderCurrentScreen();
        }
    }

    @Override
    public void fetchDomain(String domain, TvApiClient.Callback cb) {
        if (!isConnected()) {
            JSONObject off = new JSONObject();
            try { off.put("offline", true); } catch (Exception ignored) {}
            cb.onResult(off);
            return;
        }
        JSONObject cached = domainCache.get(domain);
        if (cached != null) {
            cb.onResult(cached);
            // Stale-while-revalidate background refresh
            api.controlGet(activeIp, domain, fresh -> {
                if (fresh != null && fresh.optBoolean("ok")) domainCache.put(domain, fresh);
            });
            return;
        }
        api.controlGet(activeIp, domain, fresh -> {
            if (isDestroyed() || isFinishing()) return;
            if (fresh != null && fresh.optBoolean("ok")) domainCache.put(domain, fresh);
            cb.onResult(fresh);
        });
    }

    @Override
    public void saveDomain(String domain, JSONObject payload, String okMsg, Runnable afterSave) {
        if (!isConnected()) {
            toast(theme.t("التلفزيون غير متصل", "TV is offline"));
            return;
        }
        api.controlPost(activeIp, domain, payload, r -> {
            String problem = com.sidra.mobile.core.network.Reply.problem(theme.isArabic(), r);
            if (problem == null) domainCache.put(domain, r);
            invalidateTabCache();
            toast(problem != null ? problem : okMsg != null ? okMsg : theme.t("تم الحفظ", "Saved"));
            // drawn again either way, so a switch never stays where the television did not follow
            renderCurrentScreen();
            if (problem == null && afterSave != null) afterSave.run();
        });
    }

    @Override
    public void onBackPressed() {
        if (fullOverlay.getVisibility() == View.VISIBLE && (isConnected() || previewMode)) {
            if (fullOverlay.getChildCount() > 0 && fullOverlay.getChildAt(0) instanceof CardStudioView) {
                ((CardStudioView) fullOverlay.getChildAt(0)).requestClose();
                return;
            }
            fullOverlay.setVisibility(View.GONE);
            fullOverlay.removeAllViews();
            return;
        }
        if (currentSub != null && currentSub.startsWith(com.sidra.mobile.features.tv.TvFeaturesScreen.PREFIX)
                && com.sidra.mobile.features.tv.TvFeaturesScreen.parent(currentSub) != null) {
            openSub(com.sidra.mobile.features.tv.TvFeaturesScreen.parent(currentSub));
            return;
        }
        if (currentSub != null) {
            closeSub();
            return;
        }
        super.onBackPressed();
    }

    @Override
    protected void onDestroy() {
        if (toastHelper != null) toastHelper.clear();
        api.shutdown();
        assetLoader.shutdown();
        super.onDestroy();
    }
}
