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
import com.sidra.mobile.core.discovery.TvDiscovery;
import com.sidra.mobile.core.installer.EditionPackageProvider;
import com.sidra.mobile.core.installer.TvInstaller;
import com.sidra.mobile.core.installer.TvPackageProvider;
import com.sidra.mobile.core.network.TvApiClient;
import com.sidra.mobile.designsystem.SidraSectionHeader;
import com.sidra.mobile.designsystem.buttons.SidraGlassButton;
import com.sidra.mobile.designsystem.controls.SidraProgressBar;
import com.sidra.mobile.designsystem.controls.SidraSettingsRow;
import com.sidra.mobile.designsystem.glass.SidraGlassDrawable;
import com.sidra.mobile.designsystem.icons.SidraIcons;
import com.sidra.mobile.designsystem.theme.SidraTheme;
import com.sidra.mobile.designsystem.tokens.SidraTokens;
import java.io.InputStream;
import java.util.LinkedHashMap;
import java.util.Map;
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
    private final Map<String, String> foundTvs = new LinkedHashMap<>();
    private String pendingIp = "";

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

        TextView edTag = new TextView(ctx);
        edTag.setText(packageProvider.editionBadge());
        edTag.setTextColor(SidraTokens.INK_2);
        edTag.setTextSize(10f);
        edTag.setTypeface(theme.bold());
        edTag.setPadding(SidraTokens.dp(ctx, 8), SidraTokens.dp(ctx, 2), SidraTokens.dp(ctx, 8), SidraTokens.dp(ctx, 2));
        edTag.setBackground(new SidraGlassDrawable(ctx, SidraGlassDrawable.Tier.SURFACE, theme.accent(), SidraTokens.R_PILL));
        LayoutParams etlp = new LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT);
        etlp.setMarginStart(SidraTokens.dp(ctx, 8));
        brand.addView(edTag, etlp);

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

    private void showWelcome() {
        stopJobs();
        body.removeAllViews();
        Context ctx = getContext();

        // Native Canvas TV + Phone Hero Illustration
        TvPhoneArtwork art = new TvPhoneArtwork(ctx, theme);
        LayoutParams alp = new LayoutParams(LayoutParams.MATCH_PARENT, SidraTokens.dp(ctx, 230));
        alp.topMargin = SidraTokens.dp(ctx, 16);
        alp.bottomMargin = SidraTokens.dp(ctx, 22);
        body.addView(art, alp);

        TextView title = new TextView(ctx);
        title.setText(theme.t("تلفزيونك بين إيديك", "Your TV, in your hands"));
        title.setTextColor(SidraTokens.INK);
        title.setTextSize(26f);
        title.setTypeface(theme.bold());
        title.setGravity(Gravity.CENTER);
        body.addView(title, new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT));

        TextView sub = new TextView(ctx);
        sub.setText(theme.t("جهّز سِدرة على التلفزيون، وتحكّم فيه من موبايلك بكل سلاسة.", "Set up Sidra on your TV and control every detail from your phone."));
        sub.setTextColor(SidraTokens.INK_2);
        sub.setTextSize(14f);
        sub.setTypeface(theme.regular());
        sub.setGravity(Gravity.CENTER);
        LayoutParams slp = new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT);
        slp.topMargin = SidraTokens.dp(ctx, 8);
        slp.bottomMargin = SidraTokens.dp(ctx, 32);
        body.addView(sub, slp);

        String savedIp = app.prefs().getSavedTvIp();
        if (!savedIp.isEmpty()) {
            SidraGlassButton btnConnectLast = new SidraGlassButton(ctx, theme,
                theme.t("اتصل بآخر تلفزيون", "Connect to Last TV") + "  \u2068" + savedIp + "\u2069",
                "television", true);
            btnConnectLast.setOnClickListener(v -> connectToIp(savedIp));
            LayoutParams lp1 = new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT);
            lp1.bottomMargin = SidraTokens.dp(ctx, 12);
            body.addView(btnConnectLast, lp1);
        }

        SidraGlassButton btnDiscover = new SidraGlassButton(ctx, theme,
            theme.t("اكتشاف أو تثبيت على التلفزيون", "Discover or Install on TV"), "sliders_horizontal", savedIp.isEmpty());
        btnDiscover.setOnClickListener(v -> showDiscoveryStep());
        LayoutParams lp2 = new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT);
        lp2.bottomMargin = SidraTokens.dp(ctx, 12);
        body.addView(btnDiscover, lp2);

        SidraGlassButton btnManual = new SidraGlassButton(ctx, theme,
            theme.t("إدخال عنوان IP يدويًا", "Enter TV IP Manually"), "globe", false);
        btnManual.setOnClickListener(v -> showManualIpStep());
        LayoutParams lp3 = new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT);
        lp3.bottomMargin = SidraTokens.dp(ctx, 12);
        body.addView(btnManual, lp3);

        SidraGlassButton btnPreview = new SidraGlassButton(ctx, theme,
            theme.t("معاينة التطبيق بدون تلفزيون", "Preview App Without TV"), "sparkle", false);
        btnPreview.setOnClickListener(v -> app.onTvConnected("", true));
        body.addView(btnPreview, new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT));
    }

    private void showDiscoveryStep() {
        stopJobs();
        foundTvs.clear();
        body.removeAllViews();
        Context ctx = getContext();

        body.addView(SidraSectionHeader.create(ctx, theme, theme.t("البحث عن التلفزيونات على الشبكة", "Searching for TVs on Wi-Fi"), true));
        LinearLayout listBox = new LinearLayout(ctx);
        listBox.setOrientation(VERTICAL);
        body.addView(listBox, new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT));

        TextView scanning = new TextView(ctx);
        scanning.setText(theme.t("جارٍ البحث عن أجهزة Android TV...", "Scanning local network for Android TVs..."));
        scanning.setTextColor(SidraTokens.INK_2);
        scanning.setTextSize(13.5f);
        scanning.setTypeface(theme.regular());
        scanning.setPadding(SidraTokens.dp(ctx, 8), SidraTokens.dp(ctx, 12), SidraTokens.dp(ctx, 8), SidraTokens.dp(ctx, 16));
        listBox.addView(scanning);

        SidraGlassButton manualBtn = new SidraGlassButton(ctx, theme, theme.t("إدخال عنوان IP يدويًا", "Enter IP Manually"), "globe", false);
        manualBtn.setOnClickListener(v -> showManualIpStep());
        LayoutParams mlp = new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT);
        mlp.topMargin = SidraTokens.dp(ctx, 16);
        mlp.bottomMargin = SidraTokens.dp(ctx, 10);
        body.addView(manualBtn, mlp);

        SidraGlassButton backBtn = new SidraGlassButton(ctx, theme, theme.t("رجوع", "Back"), null, false);
        backBtn.setOnClickListener(v -> showWelcome());
        body.addView(backBtn, new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT));

        NsdManager nsd = (NsdManager) ctx.getSystemService(Context.NSD_SERVICE);
        discovery = new TvDiscovery(nsd, (ip, name) -> main.post(() -> {
            if (!TvApiClient.validIp(ip) || foundTvs.containsKey(ip)) return;
            foundTvs.put(ip, name);
            if (foundTvs.size() == 1) listBox.removeAllViews();
            SidraSettingsRow row = SidraSettingsRow.action(ctx, theme, "television",
                name == null || name.isEmpty() ? theme.t("تلفزيون Android", "Android TV") : name,
                "\u2068" + ip + "\u2069", theme.t("اتصال", "Connect"), v -> showDeviceActions(ip));
            LayoutParams rlp = new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT);
            rlp.bottomMargin = SidraTokens.dp(ctx, 10);
            listBox.addView(row, rlp);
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

    private void showDeviceActions(String ip) {
        stopJobs();
        body.removeAllViews();
        Context ctx = getContext();
        body.addView(SidraSectionHeader.create(ctx, theme, "\u2068" + ip + "\u2069", true));

        SidraGlassButton b1 = new SidraGlassButton(ctx, theme, theme.t("اتصال بسِدرة المثبّتة", "Connect to Sidra TV"), "television", true);
        b1.setOnClickListener(v -> connectToIp(ip));
        LayoutParams lp1 = new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT);
        lp1.bottomMargin = SidraTokens.dp(ctx, 12);
        body.addView(b1, lp1);

        SidraGlassButton b2 = new SidraGlassButton(ctx, theme, theme.t("تثبيت / تحديث سِدرة على التلفزيون", "Install / Update Sidra on TV"), "cloud_arrow_down", false);
        b2.setOnClickListener(v -> startInstall(ip));
        LayoutParams lp2 = new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT);
        lp2.bottomMargin = SidraTokens.dp(ctx, 12);
        body.addView(b2, lp2);

        SidraGlassButton b3 = new SidraGlassButton(ctx, theme, theme.t("رجوع", "Back"), null, false);
        b3.setOnClickListener(v -> showDiscoveryStep());
        body.addView(b3, new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT));
    }

    private void connectToIp(String ip) {
        pendingIp = ip;
        app.toast(theme.t("جارٍ الاتصال بـ ", "Connecting to ") + ip + "...");
        app.api().probe(ip, r -> {
            if (r == null || r.optBoolean("offline")) {
                app.toast(theme.t("تعذّر الوصول للتلفزيون، تأكد من تشغيل سِدرة", "Cannot reach TV; ensure Sidra TV is open"));
                return;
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

        Runnable[] renderPhase = new Runnable[1];
        int[] state = {0, 0};
        String[] customMsg = {null};
        renderPhase[0] = () -> {
            progressSlot.removeAllViews();
            String phaseTxt;
            if (customMsg[0] != null) {
                phaseTxt = customMsg[0];
            } else {
                switch (state[0]) {
                    case 1: phaseTxt = theme.t("وافق على رسالة السماح على شاشة التلفزيون", "Approve ADB debugging prompt on your TV"); break;
                    case 2: phaseTxt = theme.t("جارٍ نقل حزمة سِدرة للتلفزيون...", "Transferring Sidra TV package..."); break;
                    case 3: phaseTxt = theme.t("جارٍ التثبيت على التلفزيون...", "Installing on TV..."); break;
                    case 4: phaseTxt = theme.t("جارٍ تشغيل سِدرة...", "Launching Sidra TV..."); break;
                    case 5: phaseTxt = theme.t("تم التثبيت والتشغيل بنجاح!", "Installed & launched successfully!"); break;
                    default: phaseTxt = theme.t("جارٍ تجهيز حزمة التلفزيون...", "Preparing TV package..."); break;
                }
            }
            progressSlot.addView(new SidraProgressBar(ctx, theme,
                theme.t("تثبيت سِدرة على التلفزيون", "Installing Sidra TV") + " (" + packageProvider.editionBadge() + ")",
                state[1] + "%", phaseTxt, state[1]));
        };
        renderPhase[0].run();

        SidraGlassButton cancelBtn = new SidraGlassButton(ctx, theme, theme.t("إلغاء", "Cancel"), "x", false);
        cancelBtn.setOnClickListener(v -> { stopJobs(); showWelcome(); });
        LayoutParams clp = new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT);
        clp.topMargin = SidraTokens.dp(ctx, 16);
        body.addView(cancelBtn, clp);

        installExec.execute(() -> packageProvider.prepare(ctx, 0, new TvPackageProvider.PrepareListener() {
            @Override
            public void onProgress(int percent, String statusAr, String statusEn) {
                main.post(() -> {
                    state[1] = percent;
                    customMsg[0] = theme.t(statusAr, statusEn);
                    renderPhase[0].run();
                });
            }

            @Override
            public void onReady(TvPackageProvider.ReadyPackage pkg) {
                main.post(() -> { customMsg[0] = null; state[0] = 0; state[1] = 0; renderPhase[0].run(); });
                TvInstaller job = new TvInstaller((phase, pct) -> main.post(() -> {
                    customMsg[0] = null;
                    state[0] = phase;
                    state[1] = pct;
                    renderPhase[0].run();
                }));
                activeInstaller = job;
                boolean ok = false;
                try (TvInstaller tv = job; InputStream is = pkg.openStream()) {
                    tv.install(ip, is, pkg.length());
                    ok = true;
                } catch (Exception ignored) {}
                boolean done = ok;
                main.post(() -> {
                    if (activeInstaller != job) return;
                    activeInstaller = null;
                    if (done) {
                        app.prefs().setSavedTvIp(ip);
                        showPinStep(ip);
                    } else {
                        app.toast(theme.t("تعذّر التثبيت — تأكد من تفعيل تصحيح الشبكة على التلفزيون", "Install failed — enable Network Debugging on TV"));
                        showManualIpStep();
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
        if (discovery != null) { discovery.stop(); discovery = null; }
        packageProvider.cancel();
        if (activeInstaller != null) { activeInstaller.close(); activeInstaller = null; }
    }

    @Override
    protected void onDetachedFromWindow() {
        super.onDetachedFromWindow();
        stopJobs();
    }

    /* Native Canvas TV + Phone Hero Illustration (Preserves Original SIDRA Visual Identity) */
    private static final class TvPhoneArtwork extends View {
        private final SidraTheme theme;
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint txt = new Paint(Paint.ANTI_ALIAS_FLAG);

        TvPhoneArtwork(Context ctx, SidraTheme theme) {
            super(ctx);
            this.theme = theme;
            txt.setTypeface(theme.bold());
            txt.setTextAlign(Paint.Align.CENTER);
        }

        @Override
        protected void onDraw(Canvas c) {
            float w = getWidth(), h = getHeight();
            if (w <= 0 || h <= 0) return;

            // TV frame
            float tvL = w * 0.08f, tvT = h * 0.08f, tvR = w * 0.78f, tvB = h * 0.80f;
            float tvRad = SidraTokens.dpf(getContext(), 16);
            p.setStyle(Paint.Style.FILL);
            p.setShader(new LinearGradient(tvL, tvT, tvR, tvB, 0xFF1A464B, 0xFF0C2227, Shader.TileMode.CLAMP));
            c.drawRoundRect(new RectF(tvL, tvT, tvR, tvB), tvRad, tvRad, p);
            p.setShader(null);
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(SidraTokens.dpf(getContext(), 2));
            p.setColor(0x45FFFFFF);
            c.drawRoundRect(new RectF(tvL, tvT, tvR, tvB), tvRad, tvRad, p);

            // Soft golden sun inside TV
            p.setStyle(Paint.Style.FILL);
            p.setColor(0xFFF6D28B);
            c.drawCircle(tvR - (tvR - tvL) * 0.16f, tvT + (tvB - tvT) * 0.24f, (tvB - tvT) * 0.10f, p);

            // Clock 07:24 on TV
            txt.setColor(0xFFF4F8F7);
            txt.setTextSize((tvB - tvT) * 0.24f);
            c.drawText("07:24", (tvL + tvR) * 0.45f, tvT + (tvB - tvT) * 0.46f, txt);

            // 5 mini colorful TV dock tiles
            int[] tileCols = {0xFFF2BE7A, 0xFF83D9C5, 0xFF9EB6F7, 0xFFC0A6F5, 0xFF9AE3D2};
            float tw = (tvR - tvL) * 0.12f, th = tw * 0.72f, gap = tw * 0.22f;
            float startX = tvL + (tvR - tvL) * 0.10f;
            float tileY = tvB - th - (tvB - tvT) * 0.13f;
            for (int i = 0; i < 5; i++) {
                p.setColor(tileCols[i]);
                float x = startX + i * (tw + gap);
                c.drawRoundRect(new RectF(x, tileY, x + tw, tileY + th), 8f, 8f, p);
            }

            // Phone overlay on the right
            float phL = w * 0.64f, phT = h * 0.30f, phR = w * 0.90f, phB = h * 0.94f;
            float phRad = SidraTokens.dpf(getContext(), 16);
            p.setColor(0xFF0E252B);
            c.drawRoundRect(new RectF(phL, phT, phR, phB), phRad, phRad, p);
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(SidraTokens.dpf(getContext(), 2));
            p.setColor(SidraTheme.withAlpha(theme.accent(), 0.55f));
            c.drawRoundRect(new RectF(phL, phT, phR, phB), phRad, phRad, p);

            // Checkmark badge inside phone
            p.setStyle(Paint.Style.FILL);
            p.setColor(SidraTheme.withAlpha(SidraTokens.SEM_OK, 0.22f));
            float pcx = (phL + phR) * 0.5f, pcy = phT + (phB - phT) * 0.52f;
            float pr = (phR - phL) * 0.22f;
            c.drawCircle(pcx, pcy, pr, p);
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(SidraTokens.dpf(getContext(), 2.5f));
            p.setStrokeCap(Paint.Cap.ROUND);
            p.setColor(SidraTokens.SEM_OK);
            c.drawLine(pcx - pr * 0.4f, pcy, pcx - pr * 0.08f, pcy + pr * 0.35f, p);
            c.drawLine(pcx - pr * 0.08f, pcy + pr * 0.35f, pcx + pr * 0.45f, pcy - pr * 0.32f, p);
        }
    }
}
