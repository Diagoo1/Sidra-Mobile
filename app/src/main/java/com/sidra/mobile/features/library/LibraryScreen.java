package com.sidra.mobile.features.library;

import com.sidra.mobile.designsystem.dialogs.SidraGlassDialog;
import android.app.Dialog;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.widget.EditText;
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
import com.sidra.mobile.designsystem.controls.SidraProgressBar;
import com.sidra.mobile.designsystem.controls.SidraSegmentedControl;
import com.sidra.mobile.designsystem.controls.SidraSettingsRow;
import com.sidra.mobile.designsystem.dialogs.SidraBottomSheet;
import com.sidra.mobile.designsystem.glass.SidraGlassDrawable;
import com.sidra.mobile.designsystem.icons.SidraIcons;
import com.sidra.mobile.designsystem.motion.SidraMotion;
import com.sidra.mobile.designsystem.theme.SidraTheme;
import com.sidra.mobile.designsystem.tokens.SidraTokens;
import com.sidra.mobile.features.home.OfflineCard;
import com.sidra.mobile.features.remote.RemoteScreen;
import org.json.JSONArray;
import org.json.JSONObject;

/**
 * Full Islamic Library & Mushaf:
 * - Real Mushaf edition previews (/api/mushaf_preview) + 6 Canvas Mushaf Theme previews
 * - 114-Surah Search Picker + 30-Juz Quick Jump + Play Surah directly with chosen Reciter
 * - Reciters Picker with REAL portraits (photos.json)
 * - Mushaf View (Dual/Single), Page Turn (Curl/Flat), Bookmark, Print download progress
 * - Tafsir Source, Audio Player, Repeat Mode (Off/One/All/Stop), Shuffle
 * - Full Household Khatma Manager (Create, Select, Mark Juz, Archive, Delete)
 */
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
            String recName = d.optString("reciter_name", "");

            SidraHeroCard hero = new SidraHeroCard(ctx, theme, "book_open_text",
                theme.t("المصحف الشريف", "The Noble Mushaf"),
                sName + " · " + theme.t("صفحة ", "Page ") + "\u2068" + page + "\u2069"
                    + (recName.isEmpty() ? "" : (" · " + recName)));

            LinearLayout hBtns = new LinearLayout(ctx);
            hBtns.setOrientation(LinearLayout.HORIZONTAL);
            SidraGlassButton btnResume = new SidraGlassButton(ctx, theme, theme.t("متابعة القراءة", "Resume Reading"), null, true);
            btnResume.setOnClickListener(v -> {
                try {
                    app.saveDomain("quran", new JSONObject().put("action", "open_mushaf").put("surah", sIdx).put("from", ayah),
                        theme.t("فُتح المصحف على التلفزيون", "Mushaf opened on TV"), null);
                } catch (Exception ignored) {}
            });
            SidraGlassButton btnRadio = new SidraGlassButton(ctx, theme, theme.t("إذاعات القرآن", "Quran Radio"), "broadcast", false);
            btnRadio.setOnClickListener(v -> RemoteScreen.openRadioSheet(ctx, app));
            LinearLayout.LayoutParams lp1 = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
            lp1.setMarginEnd(SidraTokens.dp(ctx, 10));
            hBtns.addView(btnResume, lp1);
            hBtns.addView(btnRadio, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
            hero.addAction(hBtns, 16);

            LinearLayout jumpRow = new LinearLayout(ctx);
            jumpRow.setOrientation(LinearLayout.HORIZONTAL);
            SidraGlassButton btnSurahs = new SidraGlassButton(ctx, theme, theme.t("السور (١١٤)", "Surahs (114)"), "list", false);
            btnSurahs.setOnClickListener(v -> openSurahPicker(ctx, app, false));
            SidraGlassButton btnJuz = new SidraGlassButton(ctx, theme, theme.t("الأجزاء (٣٠)", "Juz (30)"), "book_open_text", false);
            btnJuz.setOnClickListener(v -> openJuzPicker(ctx, app));
            LinearLayout.LayoutParams jlp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
            jlp.setMarginEnd(SidraTokens.dp(ctx, 10));
            jumpRow.addView(btnSurahs, jlp);
            jumpRow.addView(btnJuz, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
            hero.addAction(jumpRow, 10);

            // 0. Synced Top Mini Audio Player (shown live ONLY when TV is actively playing Quran/Radio/Ibtihal)
            boolean qActiveNow = d.optBoolean("quran_active") || d.optBoolean("ibtihal_active");
            if (qActiveNow) {
                String activeTitle = d.optBoolean("quran_active") ? d.optString("quran_label", "") : d.optString("ibtihal_title", "");
                boolean pausedNow = d.optBoolean("quran_paused", d.optBoolean("ibtihal_paused", false));
                addSpaced(ctx, root, com.sidra.mobile.features.home.HomeScreen.buildMiniPlayer(ctx, app, theme,
                    activeTitle.isEmpty() ? theme.t("جاري التشغيل على التلفزيون", "Playing on TV") : activeTitle,
                    pausedNow, () -> app.openTab(2)), 12);
            }

            // 1. Mushaf & Reading
            root.addView(SidraSectionHeader.create(ctx, theme, theme.t("المصحف والقراءة", "Mushaf & Reading"), !qActiveNow));
            addSpaced(ctx, root, hero, 14);

            // 2. Reciters & Recitations (Horizontal Portrait Carousel + Searchable Full Gallery)
            root.addView(SidraSectionHeader.create(ctx, theme, theme.t("القراء والتلاوات", "Reciters & Recitations"), false));
            JSONArray reciters = d.optJSONArray("reciters");
            String curRecId = d.optString("reciter_id", "");
            if (reciters != null && reciters.length() > 0) {
                android.widget.HorizontalScrollView rhsv = new android.widget.HorizontalScrollView(ctx);
                rhsv.setHorizontalScrollBarEnabled(false);
                LinearLayout rStrip = new LinearLayout(ctx);
                rStrip.setOrientation(LinearLayout.HORIZONTAL);
                int maxFeat = Math.min(reciters.length(), 10);
                for (int i = 0; i < maxFeat; i++) {
                    JSONObject ro = reciters.optJSONObject(i);
                    if (ro == null) continue;
                    String rid = ro.optString("id", ""), rnm = ro.optString("name", ""), rph = ro.optString("photo", "");
                    rStrip.addView(buildReciterPortraitCard(ctx, app, theme, rid, rnm, rph, rid.equals(curRecId)));
                }
                rhsv.addView(rStrip);
                addSpaced(ctx, root, rhsv, 12);
            }
            addSpaced(ctx, root, SidraSettingsRow.action(ctx, theme, "waveform",
                recName.isEmpty() ? theme.t("عرض جميع القراء (٤٣)", "Browse All Reciters (43)") : recName,
                theme.t("تصفّح واختر من بين ٤٣ قارئًا", "Browse and select from 43 reciters"),
                theme.t("الكل", "All"), v -> openRecitersSheet(ctx, app, reciters, curRecId)), 10);

            addSpaced(ctx, root, SidraSettingsRow.action(ctx, theme, "play_fill",
                theme.t("تشغيل سورة للتلاوة الآن", "Play Surah Recitation"),
                theme.t("اختر أي سورة لتشغيلها بصوت القارئ المختار", "Pick any surah to play with selected reciter"),
                theme.t("اختر سورة", "Pick"), v -> openSurahPicker(ctx, app, true)), 14);

            // 3. Quran Radio
            root.addView(SidraSectionHeader.create(ctx, theme, theme.t("إذاعات القرآن", "Quran Radio"), false));
            addSpaced(ctx, root, SidraSettingsRow.action(ctx, theme, "broadcast",
                theme.t("محطات إذاعة القرآن المباشرة", "Live Quran Radio Stations"),
                theme.t("تشغيل البث المباشر على التلفزيون فورًا", "Stream live radio stations on TV"),
                theme.t("المحطات", "Stations"), v -> RemoteScreen.openRadioSheet(ctx, app)), 14);

            // 4. Tafsir & Word Meanings
            root.addView(SidraSectionHeader.create(ctx, theme, theme.t("التفسير ومعاني الكلمات", "Tafsir & Word Meanings"), false));
            addSpaced(ctx, root, new SidraSegmentedControl(ctx, theme, String.valueOf(d.optInt("mushaf_tafsir", 0)),
                new String[][]{{"0", theme.t("التفسير الميسّر", "Al-Muyassar")}, {"1", theme.t("المختصر في التفسير", "Al-Mukhtasar")}},
                val -> saveKV(app, "mushaf_tafsir", Integer.parseInt(val))), 14);

            // 5. Khatma & Bookmarks
            root.addView(SidraSectionHeader.create(ctx, theme, theme.t("الختمة والعلامات", "Khatma & Bookmarks"), false));
            int mark = 0;
            try { mark = Integer.parseInt(d.optString("mushaf_mark", "0")); } catch (Exception ignored) {}
            String markTxt = mark >= 1001
                ? (SurahCatalog.name(mark / 1000, theme.isArabic()) + " · " + theme.t("آية ", "Ayah ") + (mark % 1000))
                : theme.t("لا توجد علامة محفوظة", "No bookmark saved");
            int finalMark = mark;
            addSpaced(ctx, root, SidraSettingsRow.action(ctx, theme, "sparkle",
                theme.t("العلامة الذكية", "Smart Bookmark"), markTxt,
                finalMark >= 1001 ? theme.t("حذف", "Clear") : theme.t("حفظ الحالية", "Save"),
                v -> saveKV(app, "mushaf_mark", finalMark >= 1001 ? 0 : (sIdx * 1000 + ayah))), 10);

            addSpaced(ctx, root, SidraSettingsRow.action(ctx, theme, "users_three",
                theme.t("إنشاء ختمة بيت جديدة", "Create New Household Khatma"),
                theme.t("وزّع الـ ٣٠ جزءًا على أفراد البيت أو ابدأ ختمة فردية", "Share 30 juz with family or solo"),
                theme.t("جديدة +", "New +"), v -> openCreateKhatmaSheet(ctx, app)), 10);

            JSONArray khatmas = d.optJSONArray("khatmas");
            if (khatmas != null && khatmas.length() > 0) {
                String[][] kOpts = new String[khatmas.length()][2];
                for (int i = 0; i < khatmas.length(); i++) {
                    JSONObject k = khatmas.optJSONObject(i);
                    kOpts[i][0] = k.optString("id");
                    kOpts[i][1] = k.optString("title") + (k.optBoolean("finished") ? " ✓" : "")
                        + (k.optBoolean("archived") ? theme.t(" (مؤرشفة)", " (archived)") : "");
                }
                addSpaced(ctx, root, new SidraChipGroup(ctx, theme, theme.t("الختمات", "Khatmas"), d.optString("khatma_cur"), kOpts,
                    val -> khatma(app, "khatma_select", "id", val)), 8);
                boolean archived = false;
                for (int i = 0; i < khatmas.length(); i++) {
                    JSONObject k = khatmas.optJSONObject(i);
                    if (k.optBoolean("current")) archived = k.optBoolean("archived");
                }
                boolean back = archived;
                addSpaced(ctx, root, SidraSettingsRow.action(ctx, theme, "hard_drives",
                    back ? theme.t("استعادة الختمة الحالية", "Bring this khatma back") : theme.t("أرشفة الختمة الحالية", "Archive this khatma"),
                    "", back ? theme.t("استعادة", "Restore") : theme.t("أرشفة", "Archive"),
                    v -> khatma(app, "khatma_archive", "on", !back)), 8);
                addSpaced(ctx, root, SidraSettingsRow.action(ctx, theme, "x", theme.t("حذف الختمة الحالية", "Delete this khatma"),
                    "", theme.t("حذف", "Delete"), v -> SidraGlassDialog.confirm(ctx, theme, "x",
                        theme.t("حذف الختمة", "Delete khatma"), theme.t("يُحذف تقدّم هذه الختمة نهائيًا.", "Its progress is removed for good."),
                        null, null, theme.t("حذف", "Delete"), () -> khatma(app, "khatma_delete", "id", d.optString("khatma_cur")),
                        theme.t("إلغاء", "Cancel"))), 10);
            }
            JSONArray names = d.optJSONArray("khatma_names");
            if (names != null && names.length() > 0) {
                String[][] nOpts = new String[names.length()][2];
                for (int i = 0; i < names.length(); i++) { nOpts[i][0] = names.optString(i); nOpts[i][1] = names.optString(i); }
                String[] who = {nOpts[0][0]};
                addSpaced(ctx, root, SidraSettingsRow.action(ctx, theme, "users_three", theme.t("إسناد جزء لفرد", "Give a juz to someone"),
                    "", theme.t("إسناد", "Give"), v -> {
                        LinearLayout sheet = new LinearLayout(ctx);
                        sheet.setOrientation(LinearLayout.VERTICAL);
                        addSpaced(ctx, sheet, new SidraChipGroup(ctx, theme, theme.t("الاسم", "Name"), who[0], nOpts, n -> who[0] = n), 10);
                        String[][] all = new String[30][2];
                        for (int j = 0; j < 30; j++) { all[j][0] = String.valueOf(j + 1); all[j][1] = theme.t("جزء ", "Juz ") + (j + 1); }
                        addSpaced(ctx, sheet, new SidraChipGroup(ctx, theme, theme.t("الجزء", "Juz"), "", all, val -> {
                            try {
                                app.saveDomain("quran", new JSONObject().put("action", "khatma_give")
                                    .put("juz", Integer.parseInt(val)).put("name", who[0]), null, null);
                            } catch (Exception ignored) {}
                        }), 10);
                        SidraBottomSheet.show(ctx, theme, theme.t("إسناد جزء", "Give a juz"), sheet);
                    }), 10);
            }

            JSONArray juzs = d.optJSONArray("khatma_juzs");
            if (juzs != null && juzs.length() > 0) {
                int doneCnt = 0;
                String[][] jOpts = new String[juzs.length()][2];
                for (int i = 0; i < juzs.length(); i++) {
                    JSONObject j = juzs.optJSONObject(i);
                    int num = j != null ? j.optInt("j", i + 1) : (i + 1);
                    boolean done = j != null && j.optBoolean("done");
                    if (done) doneCnt++;
                    String who = j != null ? j.optString("who", "") : "";
                    jOpts[i][0] = String.valueOf(num);
                    jOpts[i][1] = theme.t("جزء ", "Juz ") + num + (who.isEmpty() ? "" : (" (" + who + ")")) + (done ? " ✓" : "");
                }
                int pct = Math.round((doneCnt * 100f) / Math.max(1, juzs.length()));
                addSpaced(ctx, root, new SidraProgressBar(ctx, theme,
                    theme.t("تقدّم ختمة البيت", "Household Khatma Progress"),
                    doneCnt + " / " + juzs.length() + " (" + pct + "%)", "", pct), 10);
                addSpaced(ctx, root, new SidraChipGroup(ctx, theme, theme.t("أجزاء الختمة الحالية", "Current Khatma Juzs"), "", jOpts, val -> {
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

            addSpaced(ctx, root, new SidraChipGroup(ctx, theme, theme.t("قارئ الآيات في المصحف", "Mushaf verse reciter"),
                String.valueOf(d.optInt("mushaf_reciter", 0)), new String[][]{{"0", theme.t("الحصري", "Al-Husary")}, {"1", theme.t("المنشاوي", "Al-Minshawi")}, {"2", theme.t("عبد الباسط", "Abdul Basit")}, {"3", theme.t("العفاسي", "Al-Afasy")}, {"4", theme.t("السديس", "As-Sudais")}, {"5", theme.t("المعيقلي", "Al-Muaiqly")}, {"6", theme.t("الشريم", "Ash-Shuraym")}, {"7", theme.t("الشاطري", "Ash-Shatri")}, {"8", theme.t("الحذيفي", "Al-Hudhaify")}, {"9", theme.t("العجمي", "Al-Ajamy")}, {"10", theme.t("محمد أيوب", "Muhammad Ayyub")}, {"11", theme.t("جبريل", "Jibreel")}, {"12", theme.t("الحصري المجوّد", "Husary Mujawwad")}},
                val -> saveKV(app, "mushaf_reciter", Integer.parseInt(val))), 12);

            // 6. Mushaf Appearance & Settings
            root.addView(SidraSectionHeader.create(ctx, theme, theme.t("مظهر المصحف وإعداداته", "Mushaf Appearance & Settings"), false));
            String curStyle = d.optString("mushaf_style", "plain");
            LinearLayout prevRow = new LinearLayout(ctx);
            prevRow.setOrientation(LinearLayout.HORIZONTAL);
            prevRow.addView(editionPreviewCard(ctx, app, theme, "plain", theme.t("العادي", "Standard"), "plain".equals(curStyle)),
                new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
            LinearLayout.LayoutParams pr2 = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
            pr2.setMarginStart(SidraTokens.dp(ctx, 10));
            prevRow.addView(editionPreviewCard(ctx, app, theme, "print",
                theme.t("الاحترافي", "Professional") + (d.optBoolean("print_ready") ? " ✓" : ""), "print".equals(curStyle)), pr2);
            addSpaced(ctx, root, prevRow, 12);

            addSpaced(ctx, root, new SidraSegmentedControl(ctx, theme, d.optString("mushaf_view", ""),
                new String[][]{{"", theme.t("صفحتان متقابلتان", "Two Pages")}, {"single", theme.t("صفحة واحدة", "Single Page")}},
                val -> saveKV(app, "mushaf_view", val)), 10);
            addSpaced(ctx, root, new SidraChipGroup(ctx, theme, theme.t("حركة تقليب الصفحات", "Page Turn Effect"),
                d.optString("mushaf_turn", ""),
                new String[][]{{"", theme.t("تلقائي", "Auto")}, {"curl", theme.t("طي الصفحة", "Page Curl")}, {"flat", theme.t("انتقال ناعم", "Smooth Flat")}},
                val -> saveKV(app, "mushaf_turn", val)), 12);

            int curTheme = d.optInt("mushaf_theme3", -1);
            Object[][] themes = {
                {-1, theme.t("تلقائي", "Auto"), "#1C2E33", "#6B8B92", "#E2EEF0", "#9AD2C7"},
                {0, theme.t("كلاسيك", "Classic"), "#F3E8D2", "#B89A67", "#2A2014", "#8D6A36"},
                {1, theme.t("ليلي", "Midnight"), "#18202C", "#485E7E", "#DDE5F0", "#7BA3D6"},
                {2, theme.t("زمردي", "Emerald"), "#103026", "#3A8268", "#DEF2EA", "#62C29E"},
                {3, theme.t("ياقوتي", "Sapphire"), "#12243E", "#3B69A8", "#DFECFC", "#74A8EB"},
                {5, theme.t("مخطوطة", "Vintage"), "#E2CFA8", "#9D7D4C", "#332412", "#7A5828"}
            };
            for (int r = 0; r < 2; r++) {
                LinearLayout row = new LinearLayout(ctx);
                row.setOrientation(LinearLayout.HORIZONTAL);
                for (int c = 0; c < 3; c++) {
                    Object[] th = themes[r * 3 + c];
                    int thId = (Integer) th[0];
                    boolean on = (curTheme == thId);
                    View card = mushafMiniPageCard(ctx, theme, (String) th[1],
                        Color.parseColor((String) th[2]), Color.parseColor((String) th[3]),
                        Color.parseColor((String) th[4]), Color.parseColor((String) th[5]),
                        on, v -> saveKV(app, "mushaf_theme3", thId));
                    LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
                    if (c > 0) clp.setMarginStart(SidraTokens.dp(ctx, 10));
                    row.addView(card, clp);
                }
                addSpaced(ctx, root, row, 10);
            }

            // 7. Downloads & Playback Management
            root.addView(SidraSectionHeader.create(ctx, theme, theme.t("التنزيلات وإدارة التشغيل", "Downloads & Playback"), false));
            if (d.optBoolean("print_running")) {
                int pct = d.optInt("print_percent", 0);
                addSpaced(ctx, root, new SidraProgressBar(ctx, theme,
                    theme.t("جارٍ تنزيل المصحف الاحترافي على التلفزيون", "Downloading Professional Mushaf on TV"),
                    pct + "%", "", pct), 12);
            } else if (!d.optBoolean("print_ready")) {
                addSpaced(ctx, root, SidraSettingsRow.action(ctx, theme, "cloud_arrow_down",
                    theme.t("تنزيل المصحف الاحترافي على التلفزيون", "Download Professional Mushaf"),
                    theme.t("صفحات مطبوعة عالية الدقة تعمل بدون إنترنت", "High-res offline Mushaf pages"),
                    theme.t("تنزيل", "Download"), v -> saveKV(app, "action", "download_print")), 12);
            } else {
                addSpaced(ctx, root, SidraSettingsRow.action(ctx, theme, "check",
                    theme.t("المصحف الاحترافي منزّل وجاهز", "Professional Mushaf Downloaded"),
                    theme.t("جميع الصفحات متاحة بدون إنترنت على التلفزيون", "All pages ready offline on TV"),
                    null, v -> {}), 12);
            }

            addSpaced(ctx, root, SidraSettingsRow.action(ctx, theme, null, theme.t("قوائم القرآن", "Quran playlists"), "",
                theme.t("فتح", "Open"), v -> Playlists.open(ctx, app, true)), 12);
            addSpaced(ctx, root, SidraSettingsRow.action(ctx, theme, null, theme.t("قوائم الابتهالات", "Ibtihal playlists"), "",
                theme.t("فتح", "Open"), v -> Playlists.open(ctx, app, false)), 12);

            boolean playing = d.optBoolean("quran_active") || d.optBoolean("ibtihal_active");
            String nowTxt = d.optBoolean("quran_active") ? d.optString("quran_label", "")
                : (d.optBoolean("ibtihal_active") ? d.optString("ibtihal_title", "") : theme.t("لا يوجد تشغيل حالي", "Nothing playing"));
            addSpaced(ctx, root, buildAudioPlayer(ctx, theme, app, nowTxt, playing), 12);

            addSpaced(ctx, root, new SidraChipGroup(ctx, theme, theme.t("وضع التكرار", "Repeat Mode"),
                String.valueOf(d.optInt("ibtihal_repeat", 0)),
                new String[][]{
                    {"0", theme.t("بالترتيب", "In order")}, {"1", theme.t("تكرار الكل", "Repeat All")},
                    {"2", theme.t("تكرار واحد", "Repeat One")}, {"3", theme.t("هذا المقطع فقط", "This one only")}
                }, val -> {
                    try { app.saveDomain("quran", new JSONObject().put("action", "ibtihal_repeat").put("repeat", Integer.parseInt(val)), null, null); }
                    catch (Exception ignored) {}
                }), 10);

            addSpaced(ctx, root, SidraSettingsRow.toggle(ctx, theme, "sparkle", theme.t("تشغيل عشوائي للابتهالات", "Shuffle playback"), "",
                d.optBoolean("ibtihal_shuffle"), v -> saveKV(app, "action", "ibtihal_shuffle")), 14);
        });
        return root;
    }

    private static View buildReciterPortraitCard(Context ctx, AppController app, SidraTheme theme,
                                                 String id, String name, String photo, boolean active) {
        LinearLayout card = new LinearLayout(ctx);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setGravity(Gravity.CENTER_HORIZONTAL);
        int w = SidraTokens.dp(ctx, 102);
        int minH = SidraTokens.dp(ctx, 128);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(w, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.setMarginEnd(SidraTokens.dp(ctx, 10));
        card.setLayoutParams(lp);
        card.setMinimumHeight(minH);
        int p = SidraTokens.dp(ctx, 10);
        card.setPadding(p, p, p, p);
        card.setClickable(true);
        card.setFocusable(true);
        card.setContentDescription(name);
        card.setBackground(new SidraGlassDrawable(ctx, active ? SidraGlassDrawable.Tier.LENS : SidraGlassDrawable.Tier.SURFACE, theme.accent(), 18).selected(active));

        FrameLayout avatar = new FrameLayout(ctx);
        int sz = SidraTokens.dp(ctx, 60);
        avatar.setBackground(new SidraGlassDrawable(ctx, SidraGlassDrawable.Tier.ICON_BADGE, theme.accent(), SidraTokens.R_PILL));
        avatar.setClipToOutline(true);
        avatar.setOutlineProvider(new android.view.ViewOutlineProvider() {
            @Override public void getOutline(View view, android.graphics.Outline outline) {
                outline.setOval(0, 0, view.getWidth(), view.getHeight());
            }
        });
        ImageView iv = new ImageView(ctx);
        iv.setScaleType(ImageView.ScaleType.CENTER_CROP);
        iv.setImageDrawable(SidraIcons.get(ctx, "waveform", theme.accent()));
        avatar.addView(iv, new FrameLayout.LayoutParams(sz, sz, Gravity.CENTER));
        if (!photo.isEmpty()) {
            app.assets().loadReciterPortrait(photo, bmp -> {
                if (bmp != null) { iv.setColorFilter(null); iv.setImageBitmap(bmp); }
            });
        }
        LinearLayout.LayoutParams alp = new LinearLayout.LayoutParams(sz, sz);
        alp.bottomMargin = SidraTokens.dp(ctx, 6);
        card.addView(avatar, alp);

        TextView tv = new TextView(ctx);
        tv.setText(name);
        tv.setTextColor(active ? SidraTokens.INK : SidraTokens.INK_2);
        tv.setTextSize(11f);
        tv.setTypeface(active ? theme.bold() : theme.semibold());
        tv.setGravity(Gravity.CENTER);
        tv.setMaxLines(2);
        tv.setEllipsize(android.text.TextUtils.TruncateAt.END);
        card.addView(tv);

        card.setOnClickListener(v -> saveKV(app, "reciter_id", id));
        SidraMotion.attachPressScale(card, theme);
        return card;
    }

    private static View editionPreviewCard(Context ctx, AppController app, SidraTheme theme, String style, String label, boolean on) {
        LinearLayout card = new LinearLayout(ctx);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setGravity(Gravity.CENTER);
        int pad = SidraTokens.dp(ctx, 10);
        card.setPadding(pad, pad, pad, pad);
        card.setClickable(true);
        card.setBackground(new SidraGlassDrawable(ctx, on ? SidraGlassDrawable.Tier.LENS : SidraGlassDrawable.Tier.SURFACE, theme.accent(), SidraTokens.R_CARD).selected(on));

        FrameLayout imgWrap = new FrameLayout(ctx);
        imgWrap.setClipToOutline(true);
        imgWrap.setBackground(new SidraGlassDrawable(ctx, SidraGlassDrawable.Tier.TRACK, theme.accent(), 12));
        imgWrap.setOutlineProvider(new android.view.ViewOutlineProvider() {
            @Override public void getOutline(View view, android.graphics.Outline outline) {
                outline.setRoundRect(0, 0, view.getWidth(), view.getHeight(), SidraTokens.dpf(ctx, 12));
            }
        });
        ImageView iv = new ImageView(ctx);
        iv.setScaleType(ImageView.ScaleType.FIT_CENTER);
        iv.setAdjustViewBounds(true);
        iv.setPadding(SidraTokens.dp(ctx, 4), SidraTokens.dp(ctx, 4), SidraTokens.dp(ctx, 4), SidraTokens.dp(ctx, 4));
        iv.setImageDrawable(SidraIcons.get(ctx, "book_open_text", SidraTokens.INK_2));
        imgWrap.addView(iv, new FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));
        LinearLayout.LayoutParams ilp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, SidraTokens.dp(ctx, 168));
        ilp.bottomMargin = SidraTokens.dp(ctx, 8);
        card.addView(imgWrap, ilp);

        app.assets().loadMushafPreview(app.currentIp(), style, bmp -> {
            if (bmp != null) {
                iv.setColorFilter(null);
                iv.setImageBitmap(bmp);
            }
        });

        TextView tv = new TextView(ctx);
        tv.setText(label);
        tv.setTextColor(SidraTokens.INK);
        tv.setTextSize(13f);
        tv.setTypeface(on ? theme.bold() : theme.semibold());
        tv.setGravity(Gravity.CENTER);
        card.addView(tv);

        card.setOnClickListener(v -> saveKV(app, "mushaf_style", style));
        SidraMotion.attachPressScale(card, theme);
        return card;
    }

    private static void openRecitersSheet(Context ctx, AppController app, JSONArray reciters, String curId) {
        SidraTheme theme = app.theme();
        LinearLayout wrap = new LinearLayout(ctx);
        wrap.setOrientation(LinearLayout.VERTICAL);

        EditText search = styledInput(ctx, theme, theme.t("ابحث باسم القارئ...", "Search reciter..."));
        addSpaced(ctx, wrap, search, 12);

        LinearLayout list = new LinearLayout(ctx);
        list.setOrientation(LinearLayout.VERTICAL);
        wrap.addView(list, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));

        Dialog[] dlgRef = new Dialog[1];
        java.util.function.Consumer<String> render = q -> {
            list.removeAllViews();
            if (reciters == null || reciters.length() == 0) {
                TextView tv = new TextView(ctx);
                tv.setText(theme.t("لا توجد قائمة قراء متاحة", "No reciters available"));
                tv.setTextColor(SidraTokens.INK_2);
                list.addView(tv);
                return;
            }
            String needle = q == null ? "" : q.trim().toLowerCase(java.util.Locale.ROOT);
            int shown = 0;
            for (int i = 0; i < reciters.length(); i++) {
                JSONObject r = reciters.optJSONObject(i);
                if (r == null) continue;
                String id = r.optString("id", ""), name = r.optString("name", ""), photo = r.optString("photo", "");
                if (!needle.isEmpty() && !name.toLowerCase(java.util.Locale.ROOT).contains(needle) && !id.toLowerCase(java.util.Locale.ROOT).contains(needle)) continue;
                shown++;
                boolean active = id.equals(curId);
                SidraSettingsRow row = SidraSettingsRow.action(ctx, theme, "waveform", name,
                    active ? theme.t("القارئ النشط حاليًا", "Active reciter") : "",
                    active ? "✓" : theme.t("اختيار", "Select"), v -> {
                        saveKV(app, "reciter_id", id);
                        if (dlgRef[0] != null) dlgRef[0].dismiss();
                    });
                if (!photo.isEmpty() && row.getChildCount() > 0 && row.getChildAt(0) instanceof FrameLayout) {
                    FrameLayout badge = (FrameLayout) row.getChildAt(0);
                    if (badge.getChildCount() > 0 && badge.getChildAt(0) instanceof ImageView) {
                        ImageView iv = (ImageView) badge.getChildAt(0);
                        app.assets().loadReciterPortrait(photo, bmp -> {
                            if (bmp != null) { iv.setColorFilter(null); iv.setScaleType(ImageView.ScaleType.CENTER_CROP); iv.setImageBitmap(bmp); }
                        });
                    }
                }
                addSpaced(ctx, list, row, 10);
            }
            if (shown == 0) {
                TextView empty = new TextView(ctx);
                empty.setText(theme.t("لا توجد نتائج مطابقة", "No matching reciters"));
                empty.setTextColor(SidraTokens.INK_2);
                list.addView(empty);
            }
        };
        search.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a, int b, int c) {}
            @Override public void onTextChanged(CharSequence s, int a, int b, int c) { render.accept(s.toString()); }
            @Override public void afterTextChanged(Editable s) {}
        });
        render.accept("");
        dlgRef[0] = SidraBottomSheet.show(ctx, theme, theme.t("اختيار القارئ", "Select Reciter"), wrap);
    }

    private static void openCreateKhatmaSheet(Context ctx, AppController app) {
        SidraTheme theme = app.theme();
        LinearLayout box = new LinearLayout(ctx);
        box.setOrientation(LinearLayout.VERTICAL);
        EditText etTitle = styledInput(ctx, theme, theme.t("اسم الختمة (مثال: ختمة رمضان)", "Khatma title (e.g. Ramadan)"));
        EditText etNames = styledInput(ctx, theme, theme.t("أسماء أهل البيت مفصولة بفاصلة (اتركه فارغًا لختمة فردية)", "Family names separated by comma (blank for solo)"));
        addSpaced(ctx, box, etTitle, 10);
        addSpaced(ctx, box, etNames, 14);
        Dialog[] dlgRef = new Dialog[1];
        SidraGlassButton create = new SidraGlassButton(ctx, theme, theme.t("إنشاء الختمة", "Create Khatma"), "check_bold", true);
        create.setOnClickListener(v -> {
            String title = etTitle.getText().toString().trim();
            String names = etNames.getText().toString().trim();
            if (title.isEmpty()) title = theme.t("ختمة البيت", "Household Khatma");
            try {
                app.saveDomain("quran", new JSONObject()
                    .put("action", "khatma_create").put("title", title)
                    .put("names", names).put("self", names.isEmpty()),
                    theme.t("تم إنشاء الختمة", "Khatma created"), null);
            } catch (Exception ignored) {}
            if (dlgRef[0] != null) dlgRef[0].dismiss();
        });
        box.addView(create);
        dlgRef[0] = SidraBottomSheet.show(ctx, theme, theme.t("ختمة بيت جديدة", "New Household Khatma"), box);
    }

    private static void openJuzPicker(Context ctx, AppController app) {
        SidraTheme theme = app.theme();
        int[] juzPages = {1,22,42,62,82,102,121,142,162,182,201,222,242,262,282,302,322,342,362,382,402,422,442,462,482,502,522,542,562,582};
        String[][] opts = new String[30][2];
        for (int i = 0; i < 30; i++) {
            opts[i][0] = String.valueOf(i + 1);
            opts[i][1] = theme.t("جزء ", "Juz ") + (i + 1);
        }
        Dialog[] dlgRef = new Dialog[1];
        View chips = new SidraChipGroup(ctx, theme, theme.t("اختر الجزء للانتقال المباشر على التلفزيون", "Select Juz to jump on TV"), "", opts, val -> {
            int j = Integer.parseInt(val);
            int pg = juzPages[Math.max(0, Math.min(29, j - 1))];
            try {
                app.saveDomain("quran", new JSONObject().put("action", "open_mushaf").put("page", pg),
                    theme.t("الانتقال إلى الجزء ", "Jumped to Juz ") + j, null);
            } catch (Exception ignored) {}
            if (dlgRef[0] != null) dlgRef[0].dismiss();
        });
        dlgRef[0] = SidraBottomSheet.show(ctx, theme, theme.t("أجزاء القرآن الكريم (٣٠)", "Quran Juz Index (30)"), chips);
    }

    private static void openSurahPicker(Context ctx, AppController app, boolean playAudio) {
        SidraTheme theme = app.theme();
        LinearLayout wrap = new LinearLayout(ctx);
        wrap.setOrientation(LinearLayout.VERTICAL);

        EditText search = styledInput(ctx, theme, theme.t("ابحث باسم السورة أو رقمها...", "Search surah name or number..."));
        addSpaced(ctx, wrap, search, 12);

        LinearLayout list = new LinearLayout(ctx);
        list.setOrientation(LinearLayout.VERTICAL);
        wrap.addView(list);

        Dialog dlg = SidraBottomSheet.show(ctx, theme,
            playAudio ? theme.t("تشغيل تلاوة سورة", "Play Surah Recitation") : theme.t("فهرس السور (١١٤)", "Surah Index (114)"), wrap);

        Runnable render = () -> {
            list.removeAllViews();
            String q = search.getText().toString().trim().toLowerCase();
            for (int i = 1; i <= 114; i++) {
                String arName = SurahCatalog.name(i, true);
                String enName = SurahCatalog.name(i, false);
                if (!q.isEmpty() && !arName.toLowerCase().contains(q) && !enName.toLowerCase().contains(q) && !String.valueOf(i).equals(q)) continue;
                final int surahNum = i;
                SidraSettingsRow row = SidraSettingsRow.action(ctx, theme, playAudio ? "play_fill" : "book_open_text",
                    theme.isArabic() ? arName : enName,
                    "\u2068#" + i + "\u2069", playAudio ? theme.t("تشغيل", "Play") : theme.t("فتح", "Open"), v -> {
                        try {
                            JSONObject p = playAudio
                                ? new JSONObject().put("action", "play_surah").put("surah", surahNum)
                                : new JSONObject().put("action", "open_mushaf").put("surah", surahNum).put("from", 1);
                            app.saveDomain("quran", p, (playAudio ? theme.t("بدأ تشغيل ", "Playing ") : theme.t("فُتحت ", "Opened "))
                                + (theme.isArabic() ? arName : enName), null);
                        } catch (Exception ignored) {}
                        dlg.dismiss();
                    });
                addSpaced(ctx, list, row, 8);
            }
        };
        render.run();
        search.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a, int b, int c) {}
            @Override public void onTextChanged(CharSequence s, int a, int b, int c) { render.run(); }
            @Override public void afterTextChanged(Editable s) {}
        });
    }

    private static EditText styledInput(Context ctx, SidraTheme theme, String hint) {
        EditText et = new EditText(ctx);
        et.setHint(hint); et.setTextColor(SidraTokens.INK); et.setHintTextColor(SidraTokens.INK_2);
        et.setTextSize(14f); et.setTypeface(theme.regular()); et.setSingleLine(true);
        int hp = SidraTokens.dp(ctx, 14), vp = SidraTokens.dp(ctx, 12);
        et.setPadding(hp, vp, hp, vp);
        et.setBackground(new SidraGlassDrawable(ctx, SidraGlassDrawable.Tier.SURFACE, theme.accent(), 14));
        return et;
    }

    private static View mushafMiniPageCard(Context ctx, SidraTheme theme, String label, int bg, int border, int ink, int hdr, boolean on, View.OnClickListener click) {
        LinearLayout card = new LinearLayout(ctx);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setGravity(Gravity.CENTER);
        int vp = SidraTokens.dp(ctx, 10), hp = SidraTokens.dp(ctx, 8);
        card.setPadding(hp, vp, hp, vp);
        card.setClickable(true);
        card.setBackground(new SidraGlassDrawable(ctx, on ? SidraGlassDrawable.Tier.LENS : SidraGlassDrawable.Tier.SURFACE, theme.accent(), SidraTokens.R_CARD).selected(on));

        MiniMushafPageView mini = new MiniMushafPageView(ctx, bg, border, ink, hdr);
        LinearLayout.LayoutParams mlp = new LinearLayout.LayoutParams(SidraTokens.dp(ctx, 56), SidraTokens.dp(ctx, 68));
        mlp.bottomMargin = SidraTokens.dp(ctx, 8);
        card.addView(mini, mlp);

        TextView tv = new TextView(ctx);
        tv.setText(label);
        tv.setTextColor(SidraTokens.INK);
        tv.setTextSize(12.5f);
        tv.setTypeface(on ? theme.bold() : theme.semibold());
        tv.setGravity(Gravity.CENTER);
        tv.setSingleLine(true);
        card.addView(tv, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT));

        card.setOnClickListener(click);
        SidraMotion.attachPressScale(card, theme);
        return card;
    }

    private static final class MiniMushafPageView extends View {
        private final int bg, border, ink, hdr;
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        MiniMushafPageView(Context ctx, int bg, int border, int ink, int hdr) {
            super(ctx); this.bg = bg; this.border = border; this.ink = ink; this.hdr = hdr;
        }
        @Override protected void onDraw(Canvas c) {
            float w = getWidth(), h = getHeight();
            if (w <= 0 || h <= 0) return;
            float r = SidraTokens.dpf(getContext(), 7);
            p.setStyle(Paint.Style.FILL); p.setColor(bg);
            c.drawRoundRect(new RectF(1, 1, w - 1, h - 1), r, r, p);
            p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(1.5f); p.setColor(border);
            c.drawRoundRect(new RectF(2, 2, w - 2, h - 2), r, r, p);
            p.setStrokeWidth(1f);
            c.drawRoundRect(new RectF(6, 6, w - 6, h - 6), r * 0.6f, r * 0.6f, p);
            p.setStyle(Paint.Style.FILL); p.setColor(SidraTheme.withAlpha(hdr, 0.35f));
            c.drawRoundRect(new RectF(10, 10, w - 10, 19), 4f, 4f, p);
            p.setColor(SidraTheme.withAlpha(ink, 0.72f));
            float y = 26f;
            for (float wf : new float[]{0.72f, 0.78f, 0.68f, 0.76f, 0.56f}) {
                if (y > h - 10) break;
                float lw = (w - 20) * wf, lx = (w - lw) * 0.5f;
                c.drawRoundRect(new RectF(lx, y, lx + lw, y + 3f), 1.5f, 1.5f, p);
                y += 7.5f;
            }
        }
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

    private static void khatma(AppController app, String action, String k, Object v) {
        try { app.saveDomain("quran", new JSONObject().put("action", action).put(k, v), null, null); } catch (Exception ignored) {}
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
