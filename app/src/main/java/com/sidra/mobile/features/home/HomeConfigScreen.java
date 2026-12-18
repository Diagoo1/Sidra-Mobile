package com.sidra.mobile.features.home;

import android.content.Context;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import com.sidra.mobile.app.AppController;
import com.sidra.mobile.designsystem.SidraPageHeader;
import com.sidra.mobile.designsystem.SidraSectionHeader;
import com.sidra.mobile.designsystem.buttons.SidraGlassButton;
import com.sidra.mobile.designsystem.controls.SidraChipGroup;
import com.sidra.mobile.designsystem.controls.SidraSettingsRow;
import com.sidra.mobile.designsystem.glass.SidraGlassDrawable;
import com.sidra.mobile.designsystem.theme.SidraTheme;
import com.sidra.mobile.designsystem.tokens.SidraTokens;
import org.json.JSONObject;

public final class HomeConfigScreen {
    public static View create(Context ctx, AppController app) {
        SidraTheme theme = app.theme();
        LinearLayout root = new LinearLayout(ctx);
        root.setOrientation(LinearLayout.VERTICAL);

        LinearLayout.LayoutParams hlp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        hlp.bottomMargin = SidraTokens.dp(ctx, 18);
        root.addView(new SidraPageHeader(ctx, theme, theme.t("الرئيسية والكروت", "Home & Cards"), v -> app.closeSub()), hlp);

        LinearLayout box = new LinearLayout(ctx);
        box.setOrientation(LinearLayout.VERTICAL);
        root.addView(box, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));

        app.fetchDomain("home", d -> {
            box.removeAllViews();
            if (d == null || d.optBoolean("offline") || d.optBoolean("auth")) {
                box.addView(OfflineCard.create(ctx, app, d != null && d.optBoolean("auth")));
                return;
            }
            SidraGlassButton studioBtn = new SidraGlassButton(ctx, theme,
                theme.t("فتح المحرر المرئي للكروت والترتيب", "Open Visual Card Studio"), "sliders_horizontal", true);
            studioBtn.setOnClickListener(v -> app.openStudio());
            addSpaced(ctx, box, studioBtn, 14);

            // Greeting inputs
            LinearLayout greetCard = new LinearLayout(ctx);
            greetCard.setOrientation(LinearLayout.VERTICAL);
            int pad = SidraTokens.dp(ctx, 14);
            greetCard.setPadding(pad, pad, pad, pad);
            greetCard.setBackground(new SidraGlassDrawable(ctx, SidraGlassDrawable.Tier.SURFACE, theme.accent(), SidraTokens.R_CARD));

            EditText inAr = inputField(ctx, theme, theme.t("اسمك في التحية (عربي)", "Greeting name (Arabic)"), d.optString("name_ar", ""));
            EditText inEn = inputField(ctx, theme, theme.t("اسمك في التحية (إنجليزي)", "Greeting name (English)"), d.optString("name_en", ""));
            addSpaced(ctx, greetCard, inAr, 10);
            addSpaced(ctx, greetCard, inEn, 10);

            SidraGlassButton saveGreet = new SidraGlassButton(ctx, theme, theme.t("حفظ اسم التحية", "Save Greeting Name"), "check_bold", false);
            saveGreet.setOnClickListener(v -> {
                try {
                    app.saveDomain("home", new JSONObject()
                        .put("name_ar", inAr.getText().toString().trim())
                        .put("name_en", inEn.getText().toString().trim()), null, null);
                } catch (Exception ignored) {}
            });
            greetCard.addView(saveGreet);
            addSpaced(ctx, box, greetCard, 12);

            // Pure View & Startup Welcome
            addSpaced(ctx, box, new SidraChipGroup(ctx, theme, theme.t("صفاء الشاشة يبدأ بعد", "Pure View starts after"),
                String.valueOf(d.optInt("pure_after", 0)),
                new String[][]{{"0", theme.t("أبدًا", "Never")}, {"1", theme.t("دقيقة", "1m")}, {"2", theme.t("دقيقتان", "2m")}, {"3", theme.t("٣ دقائق", "3m")}, {"5", theme.t("٥ دقائق", "5m")}},
                val -> saveKV(app, "home", "pure_after", Integer.parseInt(val))), 12);

            addSpaced(ctx, box, SidraSettingsRow.toggle(ctx, theme, null, theme.t("إبقاء الساعة في صفاء", "Keep clock in Pure View"), "",
                d.optBoolean("pure_keep"), v -> saveKV(app, "home", "pure_keep", !d.optBoolean("pure_keep"))), 12);
            addSpaced(ctx, box, SidraSettingsRow.toggle(ctx, theme, null, theme.t("شاشة الترحيب عند التشغيل", "Welcome screen on startup"), "",
                d.optBoolean("welcome_on"), v -> saveKV(app, "home", "welcome_on", !d.optBoolean("welcome_on"))), 12);
            addSpaced(ctx, box, new SidraChipGroup(ctx, theme, theme.t("مدة شاشة الترحيب", "Welcome Screen Duration"),
                d.optString("welcome_secs", "3"),
                new String[][]{{"2", theme.t("٢ ثانية", "2s")}, {"3", theme.t("٣ ثوانٍ", "3s")}, {"5", theme.t("٥ ثوانٍ", "5s")}},
                val -> saveKV(app, "home", "welcome_secs", val)), 12);

            // Smart Card & Rotation
            box.addView(SidraSectionHeader.create(ctx, theme, theme.t("الكارت الذكي وترتيب البطاقات", "Smart Card & Card Layout"), false));
            addSpaced(ctx, box, SidraSettingsRow.toggle(ctx, theme, "sparkle", theme.t("تفعيل الكارت الذكي", "Use Smart Card"),
                theme.t("يعرض المحتوى بالتناوب بدل ثلاث بطاقات", "Rotates items instead of three cards"),
                d.optBoolean("smart_on"), v -> saveKV(app, "home", "smart_on", !d.optBoolean("smart_on"))), 12);

            addSpaced(ctx, box, new SidraChipGroup(ctx, theme, theme.t("مدة التبديل في الكارت الذكي", "Smart Card Rotation Interval"),
                d.optString("smart_every", "30"),
                new String[][]{{"15", "15s"}, {"30", "30s"}, {"60", "1m"}, {"120", "2m"}, {"300", "5m"}},
                val -> saveKV(app, "home", "smart_every", val)), 12);

            String[][] smartItems = {
                {"smart_verse", theme.t("آية اليوم في الكارت الذكي", "Verse of the day")},
                {"smart_adhkar", theme.t("الأذكار في الكارت الذكي", "Adhkar rotation")},
                {"smart_hadith", theme.t("حديث اليوم في الكارت الذكي", "Daily Hadith")},
                {"smart_prayer", theme.t("مواقيت الصلاة في الكارت الذكي", "Prayer times")},
                {"smart_weather", theme.t("الطقس في الكارت الذكي", "Weather")}
            };
            for (String[] si : smartItems) {
                addSpaced(ctx, box, SidraSettingsRow.toggle(ctx, theme, null, si[1], "",
                    d.optBoolean(si[0], true), v -> saveKV(app, "home", si[0], !d.optBoolean(si[0], true))), 10);
            }

            addSpaced(ctx, box, new SidraChipGroup(ctx, theme, theme.t("ترتيب الكروت في الرئيسية", "Home Cards Order"),
                d.optString("cards_order", "0"),
                new String[][]{{"0", theme.t("الافتراضي", "Default")}, {"1", theme.t("نمط ١", "Preset 1")}, {"2", theme.t("نمط ٢", "Preset 2")}, {"3", theme.t("نمط ٣", "Preset 3")}},
                val -> saveKV(app, "home", "cards_order", val)), 12);

            addSpaced(ctx, box, new SidraChipGroup(ctx, theme, theme.t("كروت وضع العمق (Depth)", "Depth Mode Cards"),
                d.optString("depth_cards", "prayer,verse"),
                new String[][]{
                    {"none", theme.t("بدون كروت", "None")}, {"prayer", theme.t("الصلاة", "Prayer")},
                    {"verse", theme.t("الآية", "Verse")}, {"prayer,verse", theme.t("الصلاة والآية", "Prayer & Verse")},
                    {"prayer,verse,adhkar", theme.t("الكل", "All")}
                }, val -> saveKV(app, "home", "depth_cards", val)), 12);

            addSpaced(ctx, box, new SidraChipGroup(ctx, theme, theme.t("محتوى الكارت العريض", "Wide card content"),
                d.optString("card3", "both"),
                new String[][]{{"adhkar", theme.t("أذكار", "Adhkar")}, {"weather", theme.t("طقس", "Weather")}, {"both", theme.t("كلاهما", "Both")}},
                val -> saveKV(app, "home", "card3", val)), 12);

            addSpaced(ctx, box, new SidraChipGroup(ctx, theme, theme.t("أعمدة قائمة التطبيقات", "All-apps grid columns"),
                String.valueOf(d.optInt("columns", 0)),
                new String[][]{{"0", theme.t("تلقائي", "Auto")}, {"4", "4"}, {"5", "5"}, {"6", "6"}, {"7", "7"}, {"8", "8"}},
                val -> saveKV(app, "home", "columns", Integer.parseInt(val))), 12);

            addSpaced(ctx, box, SidraSettingsRow.action(ctx, theme, "x",
                theme.t("مسح سجل التطبيقات الأخيرة", "Clear Recent Apps History"),
                theme.t("إعادة تصفير قائمة التطبيقات المفتوحة مؤخرًا", "Reset recently opened apps list"),
                theme.t("مسح", "Clear"), v -> saveKV(app, "home", "clear_recent", true)), 12);
        });
        return root;
    }

    private static EditText inputField(Context ctx, SidraTheme theme, String hint, String val) {
        EditText et = new EditText(ctx);
        et.setHint(hint); et.setText(val);
        et.setTextColor(SidraTokens.INK); et.setHintTextColor(SidraTokens.INK_2);
        et.setTextSize(14f); et.setTypeface(theme.regular()); et.setSingleLine(true);
        int hp = SidraTokens.dp(ctx, 14), vp = SidraTokens.dp(ctx, 12);
        et.setPadding(hp, vp, hp, vp);
        et.setBackground(new SidraGlassDrawable(ctx, SidraGlassDrawable.Tier.TRACK, theme.accent(), 12));
        return et;
    }

    private static void saveKV(AppController app, String domain, String k, Object v) {
        try { app.saveDomain(domain, new JSONObject().put(k, v), null, null); } catch (Exception ignored) {}
    }

    private static void addSpaced(Context ctx, LinearLayout parent, View child, int bottomDp) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = SidraTokens.dp(ctx, bottomDp);
        parent.addView(child, lp);
    }
}
