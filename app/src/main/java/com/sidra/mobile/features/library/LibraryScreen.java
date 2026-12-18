package com.sidra.mobile.features.library;

import android.content.Context;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import com.sidra.mobile.app.AppController;
import com.sidra.mobile.data.models.SurahCatalog;
import com.sidra.mobile.designsystem.SidraSectionHeader;
import com.sidra.mobile.designsystem.buttons.SidraGlassButton;
import com.sidra.mobile.designsystem.cards.SidraHeroCard;
import com.sidra.mobile.designsystem.controls.SidraChipGroup;
import com.sidra.mobile.designsystem.controls.SidraSegmentedControl;
import com.sidra.mobile.designsystem.controls.SidraSettingsRow;
import com.sidra.mobile.designsystem.glass.SidraGlassDrawable;
import com.sidra.mobile.designsystem.icons.SidraIcons;
import com.sidra.mobile.designsystem.motion.SidraMotion;
import com.sidra.mobile.designsystem.theme.SidraTheme;
import com.sidra.mobile.designsystem.tokens.SidraTokens;
import com.sidra.mobile.features.home.OfflineCard;
import org.json.JSONArray;
import org.json.JSONObject;

public final class LibraryScreen {
    public static View create(Context ctx, AppController app) {
        SidraTheme theme = app.theme();
        LinearLayout root = new LinearLayout(ctx);
        root.setOrientation(LinearLayout.VERTICAL);

        app.fetchDomain("quran", d -> {
            root.removeAllViews();
            if (d == null || d.optBoolean("offline") || d.optBoolean("auth")) {
                root.addView(OfflineCard.create(ctx, app, d != null && d.optBoolean("auth")));
                return;
            }
            int sIdx = Math.max(1, Math.min(114, d.optInt("mushaf_surah", 1)));
            int page = d.optInt("mushaf_page", 1);
            int ayah = d.optInt("mushaf_ayah", 1);
            String sName = SurahCatalog.name(sIdx, theme.isArabic());

            // Mushaf Hero Card
            SidraHeroCard hero = new SidraHeroCard(ctx, theme, "book_open_text",
                theme.t("المصحف الشريف", "The Noble Mushaf"),
                sName + " · " + theme.t("صفحة ", "Page ") + "\u2068" + page + "\u2069");

            LinearLayout hBtns = new LinearLayout(ctx);
            hBtns.setOrientation(LinearLayout.HORIZONTAL);
            SidraGlassButton btnResume = new SidraGlassButton(ctx, theme, theme.t("متابعة القراءة", "Resume Reading"), null, true);
            btnResume.setOnClickListener(v -> {
                try {
                    app.saveDomain("quran", new JSONObject().put("action", "open_mushaf").put("surah", sIdx).put("from", ayah),
                        theme.t("فُتح المصحف على التلفزيون", "Mushaf opened on TV"), null);
                } catch (Exception ignored) {}
            });
            SidraGlassButton btnRadio = new SidraGlassButton(ctx, theme, theme.t("إذاعات القرآن", "Quran Radio"), null, false);
            btnRadio.setOnClickListener(v -> app.openTab(1));
            LinearLayout.LayoutParams lp1 = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
            lp1.setMarginEnd(SidraTokens.dp(ctx, 10));
            hBtns.addView(btnResume, lp1);
            hBtns.addView(btnRadio, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
            hero.addAction(hBtns, 16);
            addSpaced(ctx, root, hero, 16);

            // Mushaf Edition Connected Segmented Control
            root.addView(SidraSectionHeader.create(ctx, theme, theme.t("نوع المصحف", "Mushaf Edition"), true));
            addSpaced(ctx, root, new SidraSegmentedControl(ctx, theme, d.optString("mushaf_style", "plain"),
                new String[][]{
                    {"plain", theme.t("العادي", "Standard")},
                    {"print", theme.t("الاحترافي", "Professional") + (d.optBoolean("print_ready") ? " ✓" : "")}
                }, val -> saveKV(app, "mushaf_style", val)), 14);

            // 3x2 Responsive Mushaf Theme Grid (Matches Reference Image 1)
            root.addView(SidraSectionHeader.create(ctx, theme, theme.t("ألوان المصحف", "Mushaf Theme"), false));
            int curTheme = d.optInt("mushaf_theme3", -1);
            Object[][] themes = {
                {-1, theme.t("تلقائي", "Auto"), "#9AA0A6"},
                {0, theme.t("كلاسيك", "Classic"), "#D7C4A3"},
                {1, theme.t("ليلي", "Midnight"), "#2B3A4E"},
                {2, theme.t("زمردي", "Emerald"), "#3A8268"},
                {3, theme.t("ياقوتي", "Sapphire"), "#264F82"},
                {5, theme.t("مخطوطة", "Vintage"), "#C8A978"}
            };
            for (int r = 0; r < 2; r++) {
                LinearLayout row = new LinearLayout(ctx);
                row.setOrientation(LinearLayout.HORIZONTAL);
                for (int c = 0; c < 3; c++) {
                    Object[] th = themes[r * 3 + c];
                    int thId = (Integer) th[0];
                    boolean on = (curTheme == thId);
                    View card = mushafThemeCard(ctx, theme, (String) th[1], (String) th[2], on, v -> saveKV(app, "mushaf_theme3", thId));
                    LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
                    if (c > 0) clp.setMarginStart(SidraTokens.dp(ctx, 10));
                    row.addView(card, clp);
                }
                addSpaced(ctx, root, row, 10);
            }

            // Tafsir Source Connected Segmented Control
            root.addView(SidraSectionHeader.create(ctx, theme, theme.t("مصدر التفسير", "Tafsir Source"), false));
            addSpaced(ctx, root, new SidraSegmentedControl(ctx, theme, String.valueOf(d.optInt("mushaf_tafsir", 0)),
                new String[][]{
                    {"0", theme.t("التفسير الميسّر", "Al-Muyassar")},
                    {"1", theme.t("المختصر في التفسير", "Al-Mukhtasar")}
                }, val -> saveKV(app, "mushaf_tafsir", Integer.parseInt(val))), 14);

            // Upgraded Audio Player Card
            root.addView(SidraSectionHeader.create(ctx, theme, theme.t("المشغّل الصوتي", "Audio Player"), false));
            boolean playing = d.optBoolean("quran_active") || d.optBoolean("ibtihal_active");
            String nowTxt = d.optBoolean("quran_active") ? d.optString("quran_label", "")
                : (d.optBoolean("ibtihal_active") ? d.optString("ibtihal_title", "") : theme.t("لا يوجد تشغيل حالي", "Nothing playing"));
            addSpaced(ctx, root, buildAudioPlayer(ctx, theme, app, nowTxt, playing), 12);

            addSpaced(ctx, root, SidraSettingsRow.toggle(ctx, theme, "sparkle", theme.t("تشغيل عشوائي", "Shuffle playback"), "",
                d.optBoolean("ibtihal_shuffle"), v -> saveKV(app, "action", "ibtihal_shuffle")), 14);

            // Household Khatma Juzs
            JSONArray juzs = d.optJSONArray("khatma_juzs");
            if (juzs != null && juzs.length() > 0) {
                String[][] jOpts = new String[juzs.length()][2];
                for (int i = 0; i < juzs.length(); i++) {
                    JSONObject j = juzs.optJSONObject(i);
                    int num = j != null ? j.optInt("j", i + 1) : (i + 1);
                    boolean done = j != null && j.optBoolean("done");
                    jOpts[i][0] = String.valueOf(num);
                    jOpts[i][1] = theme.t("جزء ", "Juz ") + num + (done ? " ✓" : "");
                }
                addSpaced(ctx, root, new SidraChipGroup(ctx, theme, theme.t("ختمة البيت", "Household Khatma"), "", jOpts, val -> {
                    try {
                        int jNum = Integer.parseInt(val);
                        boolean curDone = false;
                        for (int i = 0; i < juzs.length(); i++) {
                            JSONObject j = juzs.optJSONObject(i);
                            if (j != null && j.optInt("j") == jNum) { curDone = j.optBoolean("done"); break; }
                        }
                        app.saveDomain("quran", new JSONObject().put("action", "khatma_mark").put("juz", jNum).put("read", !curDone), null, null);
                    } catch (Exception ignored) {}
                }), 14);
            }
        });
        return root;
    }

    private static View mushafThemeCard(Context ctx, SidraTheme theme, String label, String hex, boolean on, View.OnClickListener click) {
        LinearLayout card = new LinearLayout(ctx);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setGravity(Gravity.CENTER);
        card.setMinimumHeight(SidraTokens.dp(ctx, 88));
        int vp = SidraTokens.dp(ctx, 14), hp = SidraTokens.dp(ctx, 8);
        card.setPadding(hp, vp, hp, vp);
        card.setClickable(true);
        card.setBackground(new SidraGlassDrawable(ctx, on ? SidraGlassDrawable.Tier.LENS : SidraGlassDrawable.Tier.SURFACE, theme.accent(), SidraTokens.R_CARD).selected(on));

        int dSz = SidraTokens.dp(ctx, 30);
        View dot = new View(ctx);
        GradientDrawable dg = new GradientDrawable();
        dg.setShape(GradientDrawable.OVAL);
        dg.setColor(Color.parseColor(hex));
        dg.setStroke(SidraTokens.dp(ctx, 2), 0x48FFFFFF);
        dot.setBackground(dg);
        LinearLayout.LayoutParams dlp = new LinearLayout.LayoutParams(dSz, dSz);
        dlp.bottomMargin = SidraTokens.dp(ctx, 10);
        card.addView(dot, dlp);

        TextView tv = new TextView(ctx);
        tv.setText(label);
        tv.setTextColor(SidraTokens.INK);
        tv.setTextSize(13f);
        tv.setTypeface(on ? theme.bold() : theme.semibold());
        tv.setSingleLine(true);
        card.addView(tv);

        card.setOnClickListener(click);
        SidraMotion.attachPressScale(card, theme);
        return card;
    }

    private static View buildAudioPlayer(Context ctx, SidraTheme theme, AppController app, String nowTxt, boolean playing) {
        LinearLayout card = new LinearLayout(ctx);
        card.setOrientation(LinearLayout.VERTICAL);
        int pad = SidraTokens.dp(ctx, 16);
        card.setPadding(pad, pad, pad, pad);
        card.setBackground(new SidraGlassDrawable(ctx, SidraGlassDrawable.Tier.ELEVATED, theme.accent(), SidraTokens.R_LG));

        LinearLayout top = new LinearLayout(ctx);
        top.setOrientation(LinearLayout.HORIZONTAL);
        top.setGravity(Gravity.CENTER_VERTICAL);
        int bSz = SidraTokens.dp(ctx, 42);
        FrameLayout badge = new FrameLayout(ctx);
        badge.setBackground(new SidraGlassDrawable(ctx, SidraGlassDrawable.Tier.ICON_BADGE, theme.accent(), 13));
        ImageView iv = new ImageView(ctx);
        int iSz = SidraTokens.dp(ctx, 22);
        iv.setImageDrawable(SidraIcons.get(ctx, "waveform", theme.accent()));
        badge.addView(iv, new FrameLayout.LayoutParams(iSz, iSz, Gravity.CENTER));
        LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(bSz, bSz);
        blp.setMarginEnd(SidraTokens.dp(ctx, 14));
        top.addView(badge, blp);

        LinearLayout col = new LinearLayout(ctx);
        col.setOrientation(LinearLayout.VERTICAL);
        TextView t1 = new TextView(ctx);
        t1.setText(nowTxt); t1.setTextColor(SidraTokens.INK); t1.setTextSize(15f); t1.setTypeface(theme.bold());
        t1.setTextAlignment(View.TEXT_ALIGNMENT_VIEW_START);
        TextView t2 = new TextView(ctx);
        t2.setText(theme.t("التحكم في التلاوة والإذاعة", "Recitation & radio controls"));
        t2.setTextColor(SidraTokens.INK_2); t2.setTextSize(12.5f); t2.setTypeface(theme.regular());
        t2.setTextAlignment(View.TEXT_ALIGNMENT_VIEW_START);
        col.addView(t1); col.addView(t2);
        top.addView(col, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        tlp.bottomMargin = SidraTokens.dp(ctx, 14);
        card.addView(top, tlp);

        LinearLayout ctrls = new LinearLayout(ctx);
        ctrls.setOrientation(LinearLayout.HORIZONTAL);
        ctrls.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
        String[] icons = {"skip_back_fill", playing ? "pause_fill" : "play_fill", "stop_fill", "skip_forward_fill"};
        String[] actions = {"ibtihal_prev", "toggle_play", "stop_all", "ibtihal_next"};
        for (int i = 0; i < 4; i++) {
            final int idx = i;
            FrameLayout b = new FrameLayout(ctx);
            b.setMinimumHeight(SidraTokens.dp(ctx, 48));
            b.setClickable(true);
            b.setBackground(new SidraGlassDrawable(ctx, SidraGlassDrawable.Tier.SURFACE, theme.accent(), 14));
            ImageView bi = new ImageView(ctx);
            int sz = SidraTokens.dp(ctx, 20);
            bi.setImageDrawable(SidraIcons.get(ctx, icons[i], SidraTokens.INK));
            b.addView(bi, new FrameLayout.LayoutParams(sz, sz, Gravity.CENTER));
            b.setOnClickListener(v -> saveKV(app, "action", actions[idx]));
            SidraMotion.attachPressScale(b, theme);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, SidraTokens.dp(ctx, 48), 1f);
            if (i > 0) lp.leftMargin = SidraTokens.dp(ctx, 10);
            ctrls.addView(b, lp);
        }
        card.addView(ctrls);
        return card;
    }

    private static void saveKV(AppController app, String k, Object v) {
        try { app.saveDomain("quran", new JSONObject().put(k, v), null, null); } catch (Exception ignored) {}
    }

    private static void addSpaced(Context ctx, LinearLayout parent, View child, int bottomDp) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = SidraTokens.dp(ctx, bottomDp);
        parent.addView(child, lp);
    }
}
