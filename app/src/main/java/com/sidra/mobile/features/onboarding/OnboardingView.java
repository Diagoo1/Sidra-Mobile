package com.sidra.mobile.features.onboarding;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Shader;
import android.net.nsd.NsdManager;
import android.os.Handler;
import android.os.Looper;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import com.sidra.mobile.app.AppController;
import com.sidra.mobile.core.discovery.DeviceIdentityResolver;
import com.sidra.mobile.core.discovery.TvDiscovery;
import com.sidra.mobile.core.installer.EditionPackageProvider;
import com.sidra.mobile.core.installer.TvInstaller;
import com.sidra.mobile.core.installer.TvPackageProvider;
import com.sidra.mobile.core.network.TvApiClient;
import com.sidra.mobile.core.storage.SidraPrefs;
import com.sidra.mobile.designsystem.SidraSectionHeader;
import com.sidra.mobile.designsystem.buttons.SidraGlassButton;
import com.sidra.mobile.designsystem.controls.SidraProgressBar;
import com.sidra.mobile.designsystem.controls.SidraSettingsRow;
import com.sidra.mobile.designsystem.dialogs.SidraGlassDialog;
import com.sidra.mobile.designsystem.glass.SidraGlassDrawable;
import com.sidra.mobile.designsystem.icons.SidraIcons;
import com.sidra.mobile.designsystem.theme.SidraTheme;
import com.sidra.mobile.designsystem.tokens.SidraTokens;
import java.io.InputStream;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public final class OnboardingView extends LinearLayout {
    private final AppController app;
    private final SidraTheme theme;
    private final LinearLayout body;
    private final Handler main = new Handler(Looper.getMainLooper());
    private final ExecutorService installExec = Executors.newSingleThreadExecutor();
    private TvDiscovery discovery;
    private TvInstaller activeInstaller;
    private final TvPackageProvider packageProvider = new EditionPackageProvider();
    private final DeviceIdentityResolver resolver = new DeviceIdentityResolver();
    private Runnable scanTimeoutTask;
    private boolean scanningActive = false;
    private String pendingIp = "";
    private boolean inWelcome = true;

    public OnboardingView(Context ctx, AppController app, boolean startAtPin) {
        super(ctx);
        this.app = app;
        this.theme = app.theme();
        setOrientation(VERTICAL);
        setLayoutDirection(theme.isArabic() ? LAYOUT_DIRECTION_RTL : LAYOUT_DIRECTION_LTR);

        // Top bar
        LinearLayout top = new LinearLayout(ctx);
        top.setOrientation(HORIZONTAL);
        top.setGravity(Gravity.CENTER_VERTICAL);
        int hp = SidraTokens.dp(ctx, 18), vp = SidraTokens.dp(ctx, 14);
        top.setPaddingRelative(hp, vp, hp, vp);

        LinearLayout brand = new LinearLayout(ctx);
        brand.setOrientation(HORIZONTAL);
        brand.setGravity(Gravity.CENTER_VERTICAL);
        View logoBox = buildLogoBadge(ctx);
        LayoutParams llp = new LayoutParams(SidraTokens.dp(ctx, 36), SidraTokens.dp(ctx, 36));
        llp.setMarginEnd(SidraTokens.dp(ctx, 10));
        brand.addView(logoBox, llp);

        TextView tvBrand = new TextView(ctx);
        tvBrand.setText(theme.t("سِدرة", "Sidra"));
        tvBrand.setTextColor(SidraTokens.INK);
        tvBrand.setTextSize(20f);
        tvBrand.setTypeface(theme.bold());
        brand.addView(tvBrand);

        String badgeText = packageProvider.editionBadge();
        if (badgeText != null && !badgeText.isEmpty()) {
            TextView edTag = new TextView(ctx);
            edTag.setText(badgeText);
            edTag.setTextColor(SidraTokens.INK_2);
            edTag.setTextSize(10f);
            edTag.setTypeface(theme.bold());
            edTag.setPadding(SidraTokens.dp(ctx, 8), SidraTokens.dp(ctx, 2), SidraTokens.dp(ctx, 8), SidraTokens.dp(ctx, 2));
            edTag.setBackground(new SidraGlassDrawable(ctx, SidraGlassDrawable.Tier.SURFACE, theme.accent(), SidraTokens.R_PILL));
            LayoutParams etlp = new LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT);
            etlp.setMarginStart(SidraTokens.dp(ctx, 8));
            brand.addView(edTag, etlp);
        }

        top.addView(brand, new LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f));

        TextView langPill = new TextView(ctx);
        langPill.setText(theme.isArabic() ? "English" : "العربية");
        langPill.setTextColor(SidraTokens.INK);
        langPill.setTextSize(13f);
        langPill.setTypeface(theme.semibold());
        langPill.setPadding(SidraTokens.dp(ctx, 14), SidraTokens.dp(ctx, 8), SidraTokens.dp(ctx, 14), SidraTokens.dp(ctx, 8));
        langPill.setBackground(new SidraGlassDrawable(ctx, SidraGlassDrawable.Tier.SURFACE, theme.accent(), SidraTokens.R_PILL));
        langPill.setOnClickListener(v -> {
            theme.setArabic(!theme.isArabic());
            app.refreshAllChrome();
            app.openOnboarding(false);
        });
        top.addView(langPill);
        addView(top, new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT));

        ScrollView sc = new ScrollView(ctx);
        sc.setVerticalScrollBarEnabled(false);
        body = new LinearLayout(ctx);
        body.setOrientation(VERTICAL);
        body.setPadding(SidraTokens.dp(ctx, 20), SidraTokens.dp(ctx, 8), SidraTokens.dp(ctx, 20), SidraTokens.dp(ctx, 32));
        sc.addView(body, new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT));
        addView(sc, new LayoutParams(LayoutParams.MATCH_PARENT, 0, 1f));

        if (startAtPin && !app.currentIp().isEmpty()) {
            pendingIp = app.currentIp();
            showPinStep(pendingIp);
        } else {
            showWelcome();
        }
    }

    private View buildLogoBadge(Context ctx) {
        android.widget.FrameLayout fl = new android.widget.FrameLayout(ctx);
        fl.setBackground(new SidraGlassDrawable(ctx, SidraGlassDrawable.Tier.INTERACTIVE, theme.accent(), 11));
        android.widget.ImageView iv = new android.widget.ImageView(ctx);
        iv.setImageDrawable(SidraIcons.get(ctx, "sidra_logo", theme.accent()));
        int sz = SidraTokens.dp(ctx, 18);
        fl.addView(iv, new android.widget.FrameLayout.LayoutParams(sz, sz, Gravity.CENTER));
        return fl;
    }

    public void onOrientationChanged(boolean isLandscape) {
        if (inWelcome) showWelcome();
    }

    private void showWelcome() {
        inWelcome = true;
        stopJobs();
        body.removeAllViews();
        Context ctx = getContext();
        boolean isLand = getResources().getConfiguration().orientation == android.content.res.Configuration.ORIENTATION_LANDSCAPE;

        TvPhoneArtwork art = new TvPhoneArtwork(ctx, theme);
        art.setContentDescription(theme.t("معاينة مصغرة لواجهة تلفزيون سِدرة والريموت", "Miniature preview of Sidra TV and mobile remote"));

        LinearLayout actionsCol = new LinearLayout(ctx);
        actionsCol.setOrientation(VERTICAL);

        TextView title = new TextView(ctx);
        title.setText(theme.t("تلفزيونك بين إيديك", "Your TV, in your hands"));
        title.setTextColor(SidraTokens.INK);
        title.setTextSize(isLand ? 22f : 26f);
        title.setTypeface(theme.bold());
        title.setGravity(isLand ? Gravity.START : Gravity.CENTER);
        actionsCol.addView(title, new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT));

        TextView sub = new TextView(ctx);
        sub.setText(theme.t("جهّز سِدرة على التلفزيون، وتحكّم فيه من موبايلك بكل سلاسة.", "Set up Sidra on your TV and control every detail from your phone."));
        sub.setTextColor(SidraTokens.INK_2);
        sub.setTextSize(13.5f);
        sub.setTypeface(theme.regular());
        sub.setGravity(isLand ? Gravity.START : Gravity.CENTER);
        LayoutParams slp = new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT);
        slp.topMargin = SidraTokens.dp(ctx, 6);
        slp.bottomMargin = SidraTokens.dp(ctx, isLand ? 14 : 24);
        actionsCol.addView(sub, slp);

        String savedIp = app.prefs().getSavedTvIp();
        if (!savedIp.isEmpty()) {
            String savedName = app.prefs().getSavedTvName(savedIp);
            String label = savedName.isEmpty()
                ? theme.t("إعادة الاتصال بتلفزيون سِدرة", "Reconnect to Sidra TV")
                : theme.t("اتصل بـ ", "Connect to ") + savedName;
            SidraGlassButton btnConnectLast = new SidraGlassButton(ctx, theme, label, "television", true);
            btnConnectLast.setOnClickListener(v -> { inWelcome = false; connectToIp(savedIp); });
            LayoutParams lp1 = new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT);
            lp1.bottomMargin = SidraTokens.dp(ctx, 10);
            actionsCol.addView(btnConnectLast, lp1);
        }

        SidraGlassButton btnDiscover = new SidraGlassButton(ctx, theme,
            theme.t("اكتشاف أو تثبيت على التلفزيون", "Discover or Install on TV"), "sliders_horizontal", savedIp.isEmpty());
        btnDiscover.setOnClickListener(v -> { inWelcome = false; showDiscoveryStep(); });
        LayoutParams lp2 = new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT);
        lp2.bottomMargin = SidraTokens.dp(ctx, 10);
        actionsCol.addView(btnDiscover, lp2);

        SidraGlassButton btnManual = new SidraGlassButton(ctx, theme,
            theme.t("إدخال عنوان IP يدويًا", "Enter TV IP Manually"), "globe", false);
        btnManual.setOnClickListener(v -> { inWelcome = false; showManualIpStep(); });
        LayoutParams lp3 = new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT);
        lp3.bottomMargin = SidraTokens.dp(ctx, 10);
        actionsCol.addView(btnManual, lp3);

        SidraGlassButton btnPreview = new SidraGlassButton(ctx, theme,
            theme.t("معاينة التطبيق بدون تلفزيون", "Preview App Without TV"), "sparkle", false);
        btnPreview.setOnClickListener(v -> app.onTvConnected("", true));
        actionsCol.addView(btnPreview, new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT));

        if (isLand) {
            LinearLayout split = new LinearLayout(ctx);
            split.setOrientation(HORIZONTAL);
            split.setGravity(Gravity.CENTER_VERTICAL);
            LayoutParams artLp = new LayoutParams(0, SidraTokens.dp(ctx, 210), 1f);
            artLp.setMarginEnd(SidraTokens.dp(ctx, 20));
            split.addView(art, artLp);
            split.addView(actionsCol, new LayoutParams(0, LayoutParams.WRAP_CONTENT, 1.15f));
            body.addView(split, new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT));
        } else {
            LayoutParams alp = new LayoutParams(LayoutParams.MATCH_PARENT, SidraTokens.dp(ctx, 224));
            alp.topMargin = SidraTokens.dp(ctx, 6);
            alp.bottomMargin = SidraTokens.dp(ctx, 14);
            body.addView(art, alp);
            body.addView(actionsCol, new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT));
        }
    }

    public void openDiscoveryDirectly() {
        inWelcome = false;
        showDiscoveryStep();
    }

    private void showDiscoveryStep() {
        stopJobs();
        resolver.clear();
        body.removeAllViews();
        Context ctx = getContext();

        // Saved TVs section (multi-TV management)
        List<SidraPrefs.SavedTv> savedTvs = app.prefs().getSavedTvs();
        if (!savedTvs.isEmpty()) {
            body.addView(SidraSectionHeader.create(ctx, theme, theme.t("التلفزيونات المحفوظة", "Saved TVs"), true));
            for (SidraPrefs.SavedTv st : savedTvs) {
                SidraSettingsRow srow = SidraSettingsRow.action(ctx, theme, "television",
                    st.bestLabel(theme.isArabic()),
                    "\u2068" + st.ip + "\u2069",
                    theme.t("اتصال", "Connect"),
                    v -> showDeviceActions(st.ip, st.bestLabel(theme.isArabic()), st.stableId));
                LayoutParams rlp = new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT);
                rlp.bottomMargin = SidraTokens.dp(ctx, 8);
                body.addView(srow, rlp);
            }
        }

        // Discovered Devices header + Refresh pill
        LinearLayout discHdr = new LinearLayout(ctx);
        discHdr.setOrientation(HORIZONTAL);
        discHdr.setGravity(Gravity.CENTER_VERTICAL);
        LayoutParams dhlp = new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT);
        dhlp.topMargin = SidraTokens.dp(ctx, savedTvs.isEmpty() ? 2 : 12);
        dhlp.bottomMargin = SidraTokens.dp(ctx, 8);
        TextView hdrTitle = new TextView(ctx);
        hdrTitle.setText(theme.t("الأجهزة القريبة على Wi-Fi", "Nearby TVs on Wi-Fi"));
        hdrTitle.setTextColor(SidraTokens.INK);
        hdrTitle.setTextSize(15f);
        hdrTitle.setTypeface(theme.bold());
        discHdr.addView(hdrTitle, new LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f));

        TextView refreshBtn = new TextView(ctx);
        refreshBtn.setText(theme.t("تحديث", "Refresh"));
        refreshBtn.setTextColor(theme.accent());
        refreshBtn.setTextSize(12.5f);
        refreshBtn.setTypeface(theme.semibold());
        refreshBtn.setPadding(SidraTokens.dp(ctx, 12), SidraTokens.dp(ctx, 6), SidraTokens.dp(ctx, 12), SidraTokens.dp(ctx, 6));
        refreshBtn.setBackground(new SidraGlassDrawable(ctx, SidraGlassDrawable.Tier.SURFACE, theme.accent(), SidraTokens.R_PILL));
        refreshBtn.setOnClickListener(v -> showDiscoveryStep());
        discHdr.addView(refreshBtn);
        body.addView(discHdr, dhlp);

        TextView statusBanner = new TextView(ctx);
        statusBanner.setText(theme.t("جارٍ البحث عن أجهزة Android TV على الشبكة المحلية...", "Scanning your local Wi-Fi network for Android TVs..."));
        statusBanner.setTextColor(SidraTokens.INK_2);
        statusBanner.setTextSize(13f);
        statusBanner.setTypeface(theme.regular());
        statusBanner.setPadding(SidraTokens.dp(ctx, 4), SidraTokens.dp(ctx, 2), SidraTokens.dp(ctx, 4), SidraTokens.dp(ctx, 10));
        body.addView(statusBanner);

        LinearLayout listBox = new LinearLayout(ctx);
        listBox.setOrientation(VERTICAL);
        body.addView(listBox, new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT));

        SidraGlassButton manualBtn = new SidraGlassButton(ctx, theme, theme.t("إدخال عنوان IP يدويًا", "Enter IP Manually"), "globe", false);
        manualBtn.setOnClickListener(v -> showManualIpStep());
        LayoutParams mlp = new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT);
        mlp.topMargin = SidraTokens.dp(ctx, 14);
        mlp.bottomMargin = SidraTokens.dp(ctx, 10);
        body.addView(manualBtn, mlp);

        SidraGlassButton backBtn = new SidraGlassButton(ctx, theme, theme.t("رجوع", "Back"), null, false);
        backBtn.setOnClickListener(v -> showWelcome());
        body.addView(backBtn, new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT));

        Runnable renderList = () -> {
            listBox.removeAllViews();
            List<DeviceIdentityResolver.DeviceRecord> items = resolver.list();
            if (items.isEmpty()) {
                if (!scanningActive) {
                    TextView empty = new TextView(ctx);
                    empty.setText(theme.t(
                        "لم يُعثر على أجهزة تلقائيًا. تأكد أن الموبايل والتلفزيون على نفس شبكة Wi-Fi أو أدخل عنوان IP يدويًا.",
                        "No TVs discovered automatically. Make sure your phone and TV share the same Wi-Fi, or enter the IP manually."));
                    empty.setTextColor(SidraTokens.INK_2);
                    empty.setTextSize(13f);
                    empty.setTypeface(theme.regular());
                    empty.setPadding(SidraTokens.dp(ctx, 14), SidraTokens.dp(ctx, 14), SidraTokens.dp(ctx, 14), SidraTokens.dp(ctx, 14));
                    empty.setBackground(new SidraGlassDrawable(ctx, SidraGlassDrawable.Tier.SURFACE, theme.accent(), 16));
                    listBox.addView(empty, new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT));
                }
                return;
            }
            statusBanner.setText(theme.t(
                "تم العثور على " + items.size() + " جهاز — اختر تلفزيونك للاتصال أو التثبيت",
                "Found " + items.size() + " device" + (items.size() > 1 ? "s" : "") + " — tap to connect or install"));
            for (DeviceIdentityResolver.DeviceRecord rec : items) {
                String primaryTitle = rec.displayName(theme.isArabic());
                String subTxt = rec.subtitle(theme.isArabic());
                String actionLabel = rec.compatibility == DeviceIdentityResolver.CompatibilityState.SIDRA_COMPATIBLE
                    ? theme.t("اتصال", "Connect")
                    : theme.t("اختيار", "Select");
                SidraSettingsRow row = SidraSettingsRow.action(ctx, theme, "television",
                    primaryTitle, subTxt, actionLabel,
                    v -> showDeviceActions(rec.ip, primaryTitle, rec.stableId));
                LayoutParams rlp = new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT);
                rlp.bottomMargin = SidraTokens.dp(ctx, 10);
                listBox.addView(row, rlp);
            }
        };

        scanningActive = true;
        scanTimeoutTask = () -> {
            scanningActive = false;
            if (resolver.list().isEmpty()) {
                statusBanner.setText(theme.t("انتهت مهلة البحث التلقائي", "Automatic scan finished"));
                renderList.run();
            }
        };
        main.postDelayed(scanTimeoutTask, 9000);

        NsdManager nsd = (NsdManager) ctx.getSystemService(Context.NSD_SERVICE);
        discovery = new TvDiscovery(nsd, signal -> main.post(() -> {
            if (!TvApiClient.validIp(signal.ip)) return;
            boolean existed = resolver.findByIp(signal.ip) != null;
            String savedAlias = app.prefs().getDeviceAlias(signal.stableHardwareId, signal.ip);
            String savedSidra = app.prefs().getAuthenticatedSidraName(signal.ip);
            DeviceIdentityResolver.DeviceRecord rec = resolver.ingest(signal, savedAlias, savedSidra);
            if (rec == null) return;
            renderList.run();
            if (!existed) {
                rec.compatibility = DeviceIdentityResolver.CompatibilityState.CHECKING;
                app.api().probe(rec.ip, probeRes -> {
                    if (probeRes != null && !probeRes.optBoolean("offline")) {
                        rec.compatibility = DeviceIdentityResolver.CompatibilityState.SIDRA_COMPATIBLE;
                        String tvName = probeRes.optString("device", probeRes.optString("name", ""));
                        if (!tvName.isEmpty()) {
                            rec.authenticatedSidraName = tvName;
                            app.prefs().setAuthenticatedSidraName(rec.stableId, rec.ip, tvName);
                        }
                    } else {
                        rec.compatibility = DeviceIdentityResolver.CompatibilityState.SIDRA_NOT_INSTALLED;
                    }
                    renderList.run();
                });
            }
        }));
        discovery.start();
    }

    private void showManualIpStep() {
        stopJobs();
        body.removeAllViews();
        Context ctx = getContext();

        body.addView(SidraSectionHeader.create(ctx, theme, theme.t("عنوان التلفزيون (IP)", "TV IP Address"), true));
        EditText input = styledInput(ctx, theme.t("مثال: 192.168.1.50", "e.g. 192.168.1.50"), app.prefs().getSavedTvIp());
        LayoutParams ilp = new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT);
        ilp.bottomMargin = SidraTokens.dp(ctx, 14);
        body.addView(input, ilp);

        SidraGlassButton connectBtn = new SidraGlassButton(ctx, theme, theme.t("اتصال بالتلفزيون", "Connect to TV"), "television", true);
        connectBtn.setOnClickListener(v -> {
            String ip = input.getText().toString().trim();
            if (!TvApiClient.validIp(ip)) {
                app.toast(theme.t("أدخل عنوان IP محلي صحيح", "Enter a valid local IPv4 address"));
                return;
            }
            connectToIp(ip);
        });
        LayoutParams clp = new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT);
        clp.bottomMargin = SidraTokens.dp(ctx, 10);
        body.addView(connectBtn, clp);

        SidraGlassButton installBtn = new SidraGlassButton(ctx, theme, theme.t("تثبيت سِدرة على هذا التلفزيون", "Install Sidra on this TV"), "cloud_arrow_down", false);
        installBtn.setOnClickListener(v -> {
            String ip = input.getText().toString().trim();
            if (!TvApiClient.validIp(ip)) {
                app.toast(theme.t("أدخل عنوان IP صحيحًا أولًا", "Enter a valid IP first"));
                return;
            }
            startInstall(ip);
        });
        LayoutParams inlp = new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT);
        inlp.bottomMargin = SidraTokens.dp(ctx, 10);
        body.addView(installBtn, inlp);

        SidraGlassButton backBtn = new SidraGlassButton(ctx, theme, theme.t("رجوع", "Back"), null, false);
        backBtn.setOnClickListener(v -> showWelcome());
        body.addView(backBtn, new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT));
    }

    private void showDeviceActions(String ip, String displayName, String stableId) {
        stopJobs();
        body.removeAllViews();
        Context ctx = getContext();
        String title = (displayName == null || displayName.isEmpty())
            ? theme.t("تلفزيون Android", "Android TV")
            : displayName;
        body.addView(SidraSectionHeader.create(ctx, theme, title, true));

        TextView ipLine = new TextView(ctx);
        ipLine.setText("\u2068" + ip + "\u2069");
        ipLine.setTextColor(SidraTokens.INK_2);
        ipLine.setTextSize(13f);
        ipLine.setTypeface(theme.regular());
        LayoutParams iplp = new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT);
        iplp.bottomMargin = SidraTokens.dp(ctx, 14);
        body.addView(ipLine, iplp);

        SidraGlassButton b1 = new SidraGlassButton(ctx, theme, theme.t("اتصال بسِدرة المثبّتة", "Connect to Sidra TV"), "television", true);
        b1.setOnClickListener(v -> connectToIp(ip));
        LayoutParams lp1 = new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT);
        lp1.bottomMargin = SidraTokens.dp(ctx, 10);
        body.addView(b1, lp1);

        SidraGlassButton b2 = new SidraGlassButton(ctx, theme, theme.t("تثبيت / تحديث سِدرة على التلفزيون", "Install / Update Sidra on TV"), "cloud_arrow_down", false);
        b2.setOnClickListener(v -> startInstall(ip));
        LayoutParams lp2 = new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT);
        lp2.bottomMargin = SidraTokens.dp(ctx, 10);
        body.addView(b2, lp2);

        SidraGlassButton bFix = new SidraGlassButton(ctx, theme, theme.t("إصلاح وتأكيد زر الهوم", "Fix & Verify Home Button"), "house", false);
        bFix.setOnClickListener(v -> startRepairHome(ip, title, stableId));
        LayoutParams lpFix = new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT);
        lpFix.bottomMargin = SidraTokens.dp(ctx, 10);
        body.addView(bFix, lpFix);

        SidraGlassButton bRename = new SidraGlassButton(ctx, theme, theme.t("تعيين اسم مخصص لهذا الجهاز", "Set Custom Device Name"), "sliders_horizontal", false);
        bRename.setOnClickListener(v -> SidraGlassDialog.showInput(ctx, theme,
            theme.t("تسمية التلفزيون", "Rename TV"),
            theme.t("مثال: تلفزيون الصالة", "e.g. Living Room TV"),
            title,
            theme.t("حفظ", "Save"),
            val -> {
                String clean = val == null ? "" : val.trim();
                if (!clean.isEmpty()) {
                    app.prefs().setDeviceAlias(stableId, ip, clean);
                    app.toast(theme.t("تم حفظ اسم الجهاز", "Device name saved"));
                    showDeviceActions(ip, clean, stableId);
                }
            }));
        LayoutParams lpR = new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT);
        lpR.bottomMargin = SidraTokens.dp(ctx, 10);
        body.addView(bRename, lpR);

        SidraGlassButton b3 = new SidraGlassButton(ctx, theme, theme.t("رجوع", "Back"), null, false);
        b3.setOnClickListener(v -> showDiscoveryStep());
        body.addView(b3, new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT));
    }

    private void connectToIp(String ip) {
        pendingIp = ip;
        com.sidra.mobile.core.Report.target(getContext(), ip);
        app.toast(theme.t("جارٍ الاتصال بـ ", "Connecting to ") + ip + "...");
        app.api().probe(ip, r -> {
            if (r == null || r.optBoolean("offline")) {
                String why = theme.t("تأكد أن التلفزيون يعمل، وأن سِدرة مفتوحة عليه، وأنكما على نفس شبكة الواي فاي. وإن كان عنوانه قد تغيّر فابحث من جديد.",
                    "Check that the TV is on with Sidra open and both are on the same Wi-Fi. If its address changed, search again.");
                com.sidra.mobile.core.Report.note(getContext(), "connect", "TV did not answer");
                com.sidra.mobile.core.Report.offer(getContext(), theme, theme.t("تعذّر الوصول للتلفزيون", "Cannot reach the TV"), why, "Connecting: TV did not answer");
                return;
            }
            String tvName = r.optString("device", r.optString("name", ""));
            if (!tvName.isEmpty()) {
                app.prefs().setAuthenticatedSidraName("", ip, tvName);
            }
            if (r.optBoolean("auth")) {
                showPinStep(ip);
            } else {
                app.prefs().setSavedTvIp(ip);
                app.onTvConnected(ip, false);
            }
        });
    }

    private void showPinStep(String ip) {
        stopJobs();
        body.removeAllViews();
        Context ctx = getContext();

        body.addView(SidraSectionHeader.create(ctx, theme, theme.t("إدخال رمز الاقتران (4 أرقام)", "Enter 4-Digit Pairing PIN"), true));
        TextView hint = new TextView(ctx);
        hint.setText(theme.t("افتح «التحكم من الهاتف» على التلفزيون وأدخل الرمز الظاهر على الشاشة.", "Open Phone Control on your TV and enter the 4-digit PIN shown."));
        hint.setTextColor(SidraTokens.INK_2);
        hint.setTextSize(13.5f);
        hint.setTypeface(theme.regular());
        LayoutParams hlp = new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT);
        hlp.bottomMargin = SidraTokens.dp(ctx, 14);
        body.addView(hint, hlp);

        EditText pinInput = styledInput(ctx, "0000", "");
        pinInput.setInputType(InputType.TYPE_CLASS_NUMBER);
        pinInput.setGravity(Gravity.CENTER);
        pinInput.setTextSize(22f);
        LayoutParams plp = new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT);
        plp.bottomMargin = SidraTokens.dp(ctx, 14);
        body.addView(pinInput, plp);

        SidraGlassButton pairBtn = new SidraGlassButton(ctx, theme, theme.t("تأكيد الاقتران", "Verify & Pair"), "check_bold", true);
        pairBtn.setOnClickListener(v -> {
            String pin = pinInput.getText().toString().trim();
            if (!pin.matches("[0-9]{4}")) {
                app.toast(theme.t("أدخل 4 أرقام صحيحة", "Enter a 4-digit PIN"));
                return;
            }
            app.api().pair(ip, pin, r -> {
                if (r != null && r.optBoolean("ok")) {
                    app.toast(theme.t("تم الاقتران بنجاح", "Paired successfully"));
                    app.onTvConnected(ip, false);
                } else {
                    app.toast(theme.t("الرمز غير صحيح أو منتهي", "Invalid or expired PIN"));
                }
            });
        });
        LayoutParams blp = new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT);
        blp.bottomMargin = SidraTokens.dp(ctx, 10);
        body.addView(pairBtn, blp);

        SidraGlassButton backBtn = new SidraGlassButton(ctx, theme, theme.t("رجوع", "Back"), null, false);
        backBtn.setOnClickListener(v -> showWelcome());
        body.addView(backBtn, new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT));
    }

    private void startInstall(String ip) {
        stopJobs();
        body.removeAllViews();
        Context ctx = getContext();

        LinearLayout progressSlot = new LinearLayout(ctx);
        progressSlot.setOrientation(VERTICAL);
        body.addView(progressSlot, new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT));

        String edSuffix = packageProvider.editionBadge();
        String titleSuffix = (edSuffix == null || edSuffix.isEmpty()) ? "" : " (" + edSuffix + ")";
        String barTitle = theme.t("تثبيت سِدرة على التلفزيون", "Installing Sidra TV") + titleSuffix;
        SidraProgressBar progressBar = new SidraProgressBar(ctx, theme, barTitle, "0%",
            theme.t("جارٍ تجهيز حزمة التلفزيون...", "Preparing TV package..."), 0);
        progressSlot.addView(progressBar, new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT));

        Runnable[] renderPhase = new Runnable[1];
        int[] state = {0, 0}; // [phase, monotonic overall percent]
        String[] customMsg = {null};
        renderPhase[0] = () -> {
            String phaseTxt;
            if (customMsg[0] != null) {
                phaseTxt = customMsg[0];
            } else {
                switch (state[0]) {
                    case 1: phaseTxt = theme.t("وافق على رسالة السماح على شاشة التلفزيون", "Approve ADB debugging prompt on your TV"); break;
                    case 2: phaseTxt = theme.t("جارٍ نقل حزمة سِدرة للتلفزيون...", "Transferring Sidra TV package..."); break;
                    case 3: phaseTxt = theme.t("جارٍ التثبيت على التلفزيون...", "Installing on TV..."); break;
                    case 4: phaseTxt = theme.t("جارٍ تعيين سِدرة واختبار زر الهوم...", "Setting Sidra as default & verifying Home key..."); break;
                    case 5: phaseTxt = theme.t("تم التثبيت والتحقق بنجاح!", "Installed & verified successfully!"); break;
                    default: phaseTxt = theme.t("جارٍ تجهيز حزمة التلفزيون...", "Preparing TV package..."); break;
                }
            }
            progressBar.update(barTitle, state[1] + "%", phaseTxt, state[1]);
        };
        renderPhase[0].run();

        SidraGlassButton cancelBtn = new SidraGlassButton(ctx, theme, theme.t("إلغاء", "Cancel"), "x", false);
        cancelBtn.setOnClickListener(v -> { stopJobs(); showWelcome(); });
        LayoutParams clp = new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT);
        clp.topMargin = SidraTokens.dp(ctx, 16);
        body.addView(cancelBtn, clp);

        final boolean[] sawDownload = {false};
        installExec.execute(() -> packageProvider.prepare(ctx, 0, new TvPackageProvider.PrepareListener() {
            @Override
            public void onProgress(int percent, String statusAr, String statusEn) {
                main.post(() -> {
                    sawDownload[0] = true;
                    // Smooth monotonic 0..45% during on-demand download/verification
                    int mapped = Math.max(state[1], Math.min(45, (percent * 45) / 100));
                    state[1] = mapped;
                    customMsg[0] = theme.t(statusAr, statusEn);
                    renderPhase[0].run();
                });
            }

            @Override
            public void onReady(TvPackageProvider.ReadyPackage pkg) {
                main.post(() -> {
                    customMsg[0] = null;
                    state[0] = 0;
                    state[1] = Math.max(state[1], sawDownload[0] ? 45 : 5);
                    renderPhase[0].run();
                });
                TvInstaller job = new TvInstaller((phase, pct) -> main.post(() -> {
                    customMsg[0] = null;
                    state[0] = phase;
                    int base = sawDownload[0] ? 45 : 5;
                    int target;
                    if (phase <= 1) target = Math.max(base, 10);
                    else if (phase == 2) target = base + ((92 - base) * Math.max(0, Math.min(100, pct))) / 100;
                    else if (phase == 3) target = 94;
                    else if (phase == 4) target = 97;
                    else target = 100;
                    // Strictly monotonic: never jump backward during an active install
                    state[1] = Math.max(state[1], Math.min(100, target));
                    renderPhase[0].run();
                }));
                activeInstaller = job;
                boolean ok = false;
                TvInstaller.ActivationResult homeRes = null;
                String installErr = "";
                try (TvInstaller tv = job; InputStream is = pkg.openStream()) {
                    homeRes = tv.installAndActivate(ip, is, pkg.length(), pkg.versionCode());
                    ok = true;
                } catch (Exception e) {
                    installErr = e.getMessage() == null ? "" : e.getMessage();
                }
                final boolean done = ok;
                final TvInstaller.ActivationResult finalHome = homeRes;
                final String finalErr = installErr;
                main.post(() -> {
                    if (activeInstaller != job) return;
                    activeInstaller = null;
                    if (done) {
                        app.prefs().setSavedTvIp(ip);
                        String kept = job.keptNewer() ? theme.t("التلفزيون عليه نسخة أحدث من سِدرة، فأبقيناها.", "The TV already has a newer Sidra, so it was kept.") : "";
                        if (finalHome != null && !finalHome.success()) {
                            SidraGlassDialog.confirm(ctx, theme,
                                theme.t("تم التثبيت لكن يحتاج زر الهوم لمراجعة", "Installed — Home Button Needs Attention"),
                                (kept.isEmpty() ? "" : kept + "\n") + finalHome.message(theme.isArabic()),
                                "house",
                                theme.t("متابعة للاقتران", "Continue to Pairing"),
                                () -> showPinStep(ip),
                                null, null, null);
                        } else {
                            if (finalHome != null) app.toast((kept.isEmpty() ? "" : kept + "\n") + finalHome.message(theme.isArabic()));
                            showPinStep(ip);
                        }
                    } else {
                        com.sidra.mobile.core.Report.target(ctx, ip);
                        com.sidra.mobile.core.Report.note(ctx, "install", finalErr);
                        showManualIpStep();
                        String why = com.sidra.mobile.core.Report.explain(finalErr, theme.isArabic());
                        com.sidra.mobile.core.Report.offer(ctx, theme, theme.t("تعذّر التثبيت", "Install failed"),
                            why.isEmpty() ? theme.t("تأكد من تفعيل تصحيح الشبكة على التلفزيون.", "Turn on network debugging on the TV.") : why,
                            "Install: " + finalErr);
                    }
                });
            }

            @Override
            public void onError(String msgAr, String msgEn) {
                main.post(() -> {
                    app.toast(theme.t(msgAr, msgEn));
                    showManualIpStep();
                });
            }
        }));
    }

    private void startRepairHome(String ip, String title, String stableId) {
        com.sidra.mobile.core.Report.target(getContext(), ip);
        stopJobs();
        body.removeAllViews();
        Context ctx = getContext();
        String barTitle = theme.t("إصلاح وتأكيد زر الهوم", "Fix & Verify Home Button");
        SidraProgressBar progressBar = new SidraProgressBar(ctx, theme, barTitle, "15%",
            theme.t("جارٍ الاتصال بتصحيح الأخطاء (ADB) على التلفزيون...", "Connecting to TV debugging (ADB)..."), 15);
        body.addView(progressBar, new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT));

        SidraGlassButton cancelBtn = new SidraGlassButton(ctx, theme, theme.t("إلغاء", "Cancel"), "x", false);
        cancelBtn.setOnClickListener(v -> { stopJobs(); showDeviceActions(ip, title, stableId); });
        LayoutParams clp = new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT);
        clp.topMargin = SidraTokens.dp(ctx, 16);
        body.addView(cancelBtn, clp);

        installExec.execute(() -> {
            TvInstaller job = new TvInstaller((phase, pct) -> main.post(() -> {
                if (phase == 1) {
                    progressBar.update(barTitle, "30%",
                        theme.t("وافق على رسالة السماح على شاشة التلفزيون", "Approve ADB debugging prompt on your TV"), 30);
                } else if (phase == 4) {
                    progressBar.update(barTitle, "65%",
                        theme.t("جارٍ تعطيل اللانشر المنافس بأمان واختبار زر الهوم...", "Disabling competing launcher safely & testing Home key..."), 65);
                } else if (phase == 5) {
                    progressBar.update(barTitle, "100%",
                        theme.t("اكتمل الفحص", "Verification finished"), 100);
                }
            }));
            activeInstaller = job;
            TvInstaller.ActivationResult res;
            try (TvInstaller tv = job) {
                res = tv.repairHome(ip);
            }
            main.post(() -> {
                if (activeInstaller != job) return;
                activeInstaller = null;
                if (!res.success()) {
                    com.sidra.mobile.core.Report.note(ctx, "home", res.detail());
                    showDeviceActions(ip, title, stableId);
                    com.sidra.mobile.core.Report.offer(ctx, theme, theme.t("لم ينجح إصلاح زر الهوم", "Home Button Repair Failed"),
                        res.message(theme.isArabic()), "Home repair: " + res.detail());
                    return;
                }
                SidraGlassDialog.confirm(ctx, theme,
                    res.success()
                        ? theme.t("تم إصلاح زر الهوم بنجاح", "Home Button Verified")
                        : theme.t("لم ينجح إصلاح زر الهوم", "Home Button Repair Failed"),
                    res.message(theme.isArabic()),
                    res.success() ? "check_bold" : "house",
                    theme.t("حسنًا", "OK"),
                    () -> showDeviceActions(ip, title, stableId),
                    null, null, null);
            });
        });
    }

    private EditText styledInput(Context ctx, String hint, String value) {
        EditText et = new EditText(ctx);
        et.setHint(hint);
        et.setText(value);
        et.setTextColor(SidraTokens.INK);
        et.setHintTextColor(SidraTokens.INK_2);
        et.setTextSize(15f);
        et.setTypeface(theme.semibold());
        et.setSingleLine(true);
        int hp = SidraTokens.dp(ctx, 16), vp = SidraTokens.dp(ctx, 14);
        et.setPadding(hp, vp, hp, vp);
        et.setBackground(new SidraGlassDrawable(ctx, SidraGlassDrawable.Tier.SURFACE, theme.accent(), 14));
        return et;
    }

    public void stopJobs() {
        scanningActive = false;
        if (scanTimeoutTask != null) { main.removeCallbacks(scanTimeoutTask); scanTimeoutTask = null; }
        if (discovery != null) { discovery.stop(); discovery = null; }
        packageProvider.cancel();
        if (activeInstaller != null) { activeInstaller.close(); activeInstaller = null; }
    }

    @Override
    protected void onDetachedFromWindow() {
        super.onDetachedFromWindow();
        stopJobs();
        main.removeCallbacksAndMessages(null);
        installExec.shutdownNow();
    }

    /* Native Canvas Miniature Sidra TV UI + Animated Phone-to-TV Connection Pulse (Zero onDraw allocations) */
    private static final class TvPhoneArtwork extends View {
        private final SidraTheme theme;
        private final Paint fillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint strokePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint cardPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint pulsePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint txt = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint subTxt = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final RectF tvRect = new RectF();
        private final RectF card1 = new RectF();
        private final RectF card2 = new RectF();
        private final RectF dockRect = new RectF();
        private final RectF phoneRect = new RectF();
        private final RectF tmpRect = new RectF();
        private android.animation.ValueAnimator pulseAnim;
        private float phase = 0f;

        TvPhoneArtwork(Context ctx, SidraTheme theme) {
            super(ctx);
            this.theme = theme;
            strokePaint.setStyle(Paint.Style.STROKE);
            pulsePaint.setStyle(Paint.Style.STROKE);
            pulsePaint.setStrokeCap(Paint.Cap.ROUND);
            txt.setTypeface(theme.bold());
            txt.setTextAlign(Paint.Align.CENTER);
            subTxt.setTypeface(theme.semibold());
            subTxt.setTextAlign(Paint.Align.CENTER);
        }

        @Override
        protected void onAttachedToWindow() {
            super.onAttachedToWindow();
            if (!theme.reduceMotion() && pulseAnim == null) {
                pulseAnim = android.animation.ValueAnimator.ofFloat(0f, 1f);
                pulseAnim.setDuration(2400);
                pulseAnim.setRepeatCount(android.animation.ValueAnimator.INFINITE);
                pulseAnim.addUpdateListener(a -> {
                    phase = (float) a.getAnimatedValue();
                    invalidate();
                });
                pulseAnim.start();
            }
        }

        @Override
        protected void onVisibilityChanged(View changedView, int visibility) {
            super.onVisibilityChanged(changedView, visibility);
            if (pulseAnim != null) {
                if (visibility == View.VISIBLE) { if (!pulseAnim.isRunning()) pulseAnim.start(); }
                else { pulseAnim.pause(); }
            }
        }

        @Override
        protected void onDetachedFromWindow() {
            super.onDetachedFromWindow();
            if (pulseAnim != null) { pulseAnim.cancel(); pulseAnim = null; }
        }

        @Override
        protected void onSizeChanged(int w, int h, int oldw, int oldh) {
            float tvL = w * 0.05f, tvT = h * 0.05f, tvR = w * 0.80f, tvB = h * 0.78f;
            tvRect.set(tvL, tvT, tvR, tvB);
            fillPaint.setShader(new LinearGradient(tvL, tvT, tvR, tvB,
                new int[]{0xFF1A464C, 0xFF0E292E, 0xFF07171B},
                new float[]{0f, 0.55f, 1f}, Shader.TileMode.CLAMP));
            cardPaint.setShader(new LinearGradient(tvL, tvT, tvR, tvB,
                0x36FFFFFF, 0x10FFFFFF, Shader.TileMode.CLAMP));
        }

        @Override
        protected void onDraw(Canvas c) {
            float w = getWidth(), h = getHeight();
            if (w <= 0 || h <= 0) return;

            float tvL = tvRect.left, tvT = tvRect.top, tvR = tvRect.right, tvB = tvRect.bottom;
            float tvW = tvR - tvL, tvH = tvB - tvT;
            float rad = SidraTokens.dpf(getContext(), 16);

            // 1. Miniature Sidra TV 16:9 Shell
            c.drawRoundRect(tvRect, rad, rad, fillPaint);
            strokePaint.setStrokeWidth(SidraTokens.dpf(getContext(), 1.5f));
            strokePaint.setColor(0x45FFFFFF);
            c.drawRoundRect(tvRect, rad, rad, strokePaint);

            // TV Header Clock & Greeting (Clear of companion phone overlay)
            float clkCenterX = tvL + tvW * 0.72f;
            txt.setColor(0xFFF5F9F9);
            txt.setTextSize(tvH * 0.175f);
            c.drawText(theme.isArabic() ? "١٢:٣٠" : "12:30", clkCenterX, tvT + tvH * 0.27f, txt);
            subTxt.setColor(0xC2C7DCDE);
            subTxt.setTextSize(tvH * 0.068f);
            c.drawText(theme.t("سِدرة للتلفزيون", "Sidra TV"), clkCenterX, tvT + tvH * 0.37f, subTxt);

            // Miniature Glass Prayer Card (Top-left)
            card1.set(tvL + tvW * 0.05f, tvT + tvH * 0.14f, tvL + tvW * 0.54f, tvT + tvH * 0.44f);
            c.drawRoundRect(card1, 10f, 10f, cardPaint);
            strokePaint.setStrokeWidth(1f);
            strokePaint.setColor(0x28FFFFFF);
            c.drawRoundRect(card1, 10f, 10f, strokePaint);
            float pw = (card1.width() - 24f) / 5f;
            for (int i = 0; i < 5; i++) {
                float px = card1.left + 12f + i * pw;
                tmpRect.set(px + 3f, card1.top + card1.height() * 0.25f, px + pw - 3f, card1.bottom - card1.height() * 0.22f);
                strokePaint.setStyle(Paint.Style.FILL);
                strokePaint.setColor(i == 2 ? SidraTheme.withAlpha(theme.accent(), 0.42f) : 0x1EFFFFFF);
                c.drawRoundRect(tmpRect, 5f, 5f, strokePaint);
            }
            strokePaint.setStyle(Paint.Style.STROKE);

            // Miniature Glass Mushaf / Adhkar Card (Middle-left) — fit text strictly inside card width for 320dp!
            card2.set(tvL + tvW * 0.06f, tvT + tvH * 0.50f, tvL + tvW * 0.62f, tvT + tvH * 0.72f);
            c.drawRoundRect(card2, 10f, 10f, cardPaint);
            strokePaint.setColor(0x26FFFFFF);
            c.drawRoundRect(card2, 10f, 10f, strokePaint);
            subTxt.setColor(0xDDF4F8F7);
            String c2Txt = theme.t("المصحف الشريف · الأذكار", "Noble Mushaf · Adhkar");
            float c2Sz = tvH * 0.070f;
            subTxt.setTextSize(c2Sz);
            float c2Avail = Math.max(20f, card2.width() - 16f);
            float c2Meas = subTxt.measureText(c2Txt);
            if (c2Meas > c2Avail) subTxt.setTextSize(c2Sz * c2Avail / c2Meas);
            c.drawText(c2Txt, card2.centerX(), card2.centerY() + subTxt.getTextSize() * 0.35f, subTxt);

            // Miniature TV Bottom Glass Dock (Rectangular tinted tiles matching real TV)
            dockRect.set(tvL + tvW * 0.08f, tvB - tvH * 0.21f, tvL + tvW * 0.68f, tvB - tvH * 0.06f);
            c.drawRoundRect(dockRect, 12f, 12f, cardPaint);
            float tileW = (dockRect.width() - 30f) / 4f;
            float tileH = dockRect.height() * 0.68f;
            int[] iconCols = {0x9953B8A6, 0x995B8ED6, 0x999B6B7F, 0x99989060};
            strokePaint.setStyle(Paint.Style.FILL);
            for (int i = 0; i < 4; i++) {
                float ix = dockRect.left + 6f + i * (tileW + 6f);
                float iy = dockRect.centerY() - tileH * 0.5f;
                tmpRect.set(ix, iy, ix + tileW, iy + tileH);
                strokePaint.setColor(iconCols[i]);
                c.drawRoundRect(tmpRect, 6f, 6f, strokePaint);
            }

            // 2. Animated Connection Pulses between Phone and TV
            float pxCenter = w * 0.78f, pyCenter = h * 0.62f;
            for (int i = 0; i < 2; i++) {
                float pPhase = (phase + i * 0.5f) % 1f;
                float rWave = SidraTokens.dpf(getContext(), 22) + pPhase * SidraTokens.dpf(getContext(), 44);
                int alpha = Math.round((1f - pPhase) * 110f);
                pulsePaint.setColor((alpha << 24) | (theme.accent() & 0x00FFFFFF));
                pulsePaint.setStrokeWidth(SidraTokens.dpf(getContext(), 1.8f));
                tmpRect.set(pxCenter - rWave, pyCenter - rWave, pxCenter + rWave, pyCenter + rWave);
                c.drawArc(tmpRect, 195f, 65f, false, pulsePaint);
            }

            // 3. Sleek Miniature Mobile Companion Phone (Bottom-right)
            float phL = w * 0.70f, phT = h * 0.34f, phR = w * 0.94f, phB = h * 0.95f;
            phoneRect.set(phL, phT, phR, phB);
            strokePaint.setStyle(Paint.Style.FILL);
            strokePaint.setColor(0xF00B2026);
            c.drawRoundRect(phoneRect, rad, rad, strokePaint);
            strokePaint.setStyle(Paint.Style.STROKE);
            strokePaint.setStrokeWidth(SidraTokens.dpf(getContext(), 1.8f));
            strokePaint.setColor(SidraTheme.withAlpha(theme.accent(), 0.58f));
            c.drawRoundRect(phoneRect, rad, rad, strokePaint);

            float pcx = phoneRect.centerX(), pcy = phT + phoneRect.height() * 0.44f;
            float pr = Math.min(phoneRect.width(), phoneRect.height()) * 0.28f;
            strokePaint.setStyle(Paint.Style.FILL);
            strokePaint.setColor(0x28FFFFFF);
            c.drawCircle(pcx, pcy, pr, strokePaint);
            strokePaint.setStyle(Paint.Style.STROKE);
            strokePaint.setStrokeWidth(1.2f);
            strokePaint.setColor(0x40FFFFFF);
            c.drawCircle(pcx, pcy, pr, strokePaint);
            strokePaint.setStyle(Paint.Style.FILL);
            strokePaint.setColor(SidraTheme.withAlpha(theme.accent(), 0.40f));
            c.drawCircle(pcx, pcy, pr * 0.42f, strokePaint);

            tmpRect.set(phL + phoneRect.width() * 0.16f, phB - phoneRect.height() * 0.18f,
                phR - phoneRect.width() * 0.16f, phB - phoneRect.height() * 0.08f);
            strokePaint.setColor(SidraTheme.withAlpha(SidraTokens.SEM_OK, 0.30f));
            c.drawRoundRect(tmpRect, 20f, 20f, strokePaint);
            strokePaint.setColor(SidraTokens.SEM_OK);
            c.drawCircle(tmpRect.centerX(), tmpRect.centerY(), SidraTokens.dpf(getContext(), 3f), strokePaint);
        }
    }
}
