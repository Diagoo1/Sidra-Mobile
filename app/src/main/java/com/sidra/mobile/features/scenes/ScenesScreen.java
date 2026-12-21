package com.sidra.mobile.features.scenes;

import android.app.Dialog;
import android.content.Context;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import com.sidra.mobile.app.AppController;
import com.sidra.mobile.designsystem.SidraPageHeader;
import com.sidra.mobile.designsystem.SidraSectionHeader;
import com.sidra.mobile.designsystem.buttons.SidraGlassButton;
import com.sidra.mobile.designsystem.controls.SidraChipGroup;
import com.sidra.mobile.designsystem.controls.SidraSettingsRow;
import com.sidra.mobile.designsystem.dialogs.SidraBottomSheet;
import com.sidra.mobile.designsystem.glass.SidraGlassDrawable;
import com.sidra.mobile.designsystem.icons.SidraIcons;
import com.sidra.mobile.designsystem.motion.SidraMotion;
import com.sidra.mobile.designsystem.theme.SidraTheme;
import com.sidra.mobile.designsystem.tokens.SidraTokens;
import com.sidra.mobile.features.home.OfflineCard;
import org.json.JSONArray;
import org.json.JSONObject;

/**
 * Scenes, Backdrops, Atmosphere & Family Photos V4:
 * - Real visual thumbnail gallery for built-in TV scenes (/api/scene_thumb) & family photos (/api/photo_thumb)
 * - Clean Liquid Glass Bottom Sheet pickers for Atmosphere Mood, Schedule, and Depth Scene actions (zero raw AlertDialog)
 * - Preserves every TV setting cleanly in grouped sections
 */
public final class ScenesScreen {
    public static View create(Context ctx, AppController app) {
        SidraTheme theme = app.theme();
        LinearLayout root = new LinearLayout(ctx);
        root.setOrientation(LinearLayout.VERTICAL);

        LinearLayout.LayoutParams hlp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        hlp.bottomMargin = SidraTokens.dp(ctx, 18);
        root.addView(new SidraPageHeader(ctx, theme, theme.t("الخلفيات والمشاهد", "Scenes & Photos"), v -> app.closeSub()), hlp);

        LinearLayout box = new LinearLayout(ctx);
        box.setOrientation(LinearLayout.VERTICAL);
        root.addView(box, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));

        app.fetchDomain("scenes", d -> {
            box.removeAllViews();
            if (d == null || d.optBoolean("offline") || d.optBoolean("auth")) {
                box.addView(OfflineCard.create(ctx, app, d != null && d.optBoolean("auth")));
                return;
            }
            // 1. Real Visual Built-in Backdrops Preview Strip (/api/scene_thumb)
            JSONArray builtins = d.optJSONArray("builtin_scenes");
            if (builtins != null && builtins.length() > 0) {
                addSpaced(ctx, box, com.sidra.mobile.designsystem.controls.SidraSettingsRow.action(ctx, theme, "image",
                    theme.t("الخلفيات وشاشة التوقف", "Backgrounds and screensaver"),
                    theme.t("المصدر والترتيب، وصوت التوقف وساعته وصوره", "Source and order, screensaver sound, clock and photos"),
                    theme.t("فتح", "Open"), v -> app.openSub("design_cfg")), 12);
                box.addView(SidraSectionHeader.create(ctx, theme, theme.t("معاينة خلفيات سِدرة", "SIDRA Backdrops Gallery"), true));
                HorizontalScrollView hsv = new HorizontalScrollView(ctx);
                hsv.setHorizontalScrollBarEnabled(false);
                LinearLayout strip = new LinearLayout(ctx);
                strip.setOrientation(LinearLayout.HORIZONTAL);
                for (int i = 0; i < builtins.length(); i++) {
                    String id = builtins.optString(i, "");
                    if (!id.isEmpty()) strip.addView(buildSceneThumbCard(ctx, app, theme, id));
                }
                hsv.addView(strip);
                addSpaced(ctx, box, hsv, 16);
            }

            // 2. Cinema, Hush, Scene Audio
            box.addView(SidraSectionHeader.create(ctx, theme, theme.t("الهدوء وصوت المشاهد", "Cinema, Hush & Audio"), builtins == null || builtins.length() == 0));
            addSpaced(ctx, box, SidraSettingsRow.toggle(ctx, theme, "moon_stars", theme.t("وضع السينما", "Cinema mode"),
                theme.t("يوقف التنبيهات لمدة ٣ ساعات", "Pauses alerts for 3 hours"),
                d.optBoolean("cinema"), v -> saveKV(app, "cinema", !d.optBoolean("cinema"))), 10);

            addSpaced(ctx, box, new SidraChipGroup(ctx, theme, theme.t("مستوى الهدوء", "Quiet / Hush Level"),
                String.valueOf(d.optInt("hush", 0)),
                new String[][]{{"0", theme.t("عادي", "Normal")}, {"1", theme.t("هادئ", "Quiet")}, {"2", theme.t("صامت تمامًا", "Silent")}},
                val -> saveKV(app, "hush", Integer.parseInt(val))), 10);

            String[][] audioOpts = {
                {"scene", theme.t("صوت المشهد", "Scene Audio")}, {"mix", theme.t("الخلطة", "Sound Mixer")},
                {"radio", theme.t("الإذاعة", "Quran Radio")}, {"reciter", theme.t("القارئ", "Reciter")},
                {"nature", theme.t("الطبيعة", "Nature")}, {"off", theme.t("صامت", "Off")}
            };
            String curAudio = d.optString("scene_sound", "scene");
            addSpaced(ctx, box, SidraSettingsRow.action(ctx, theme, "waveform",
                theme.t("مصدر صوت المشاهد", "Scene Audio Source"), labelFor(audioOpts, curAudio), theme.t("تغيير", "Change"),
                v -> openPickerSheet(ctx, app, theme.t("مصدر صوت المشاهد", "Scene Audio Source"), audioOpts, curAudio, val -> saveKV(app, "scene_sound", val))), 14);

            // 3. Living Atmosphere (Clean Grouped Rows + Bottom Sheet Mood Picker)
            box.addView(SidraSectionHeader.create(ctx, theme, theme.t("الأجواء الحية", "Living Atmosphere"), false));
            addSpaced(ctx, box, SidraSettingsRow.toggle(ctx, theme, "sun_horizon", theme.t("تفعيل الأجواء الحية", "Enable Living Atmosphere"),
                theme.t("تتغير الخلفية والإضاءة حسب الوقت والمناسبة", "Adapts look to time and occasions"),
                d.optBoolean("atmo"), v -> saveKV(app, "atmo", !d.optBoolean("atmo"))), 10);

            String[][] moodOpts = {
                {"", theme.t("تلقائي حسب الوقت", "Auto by Time")}, {"dawn", theme.t("الفجر", "Dawn")}, {"day", theme.t("النهار", "Day")},
                {"sunset", theme.t("الغروب", "Sunset")}, {"night", theme.t("الليل", "Night")},
                {"friday", theme.t("الجمعة", "Friday")}, {"ramadan", theme.t("رمضان", "Ramadan")},
                {"eid", theme.t("العيد", "Eid")}, {"hajj", theme.t("الحج", "Hajj")}, {"mine", theme.t("صوري", "My Photos")}
            };
            String curMood = d.optString("atmo_now", "");
            addSpaced(ctx, box, SidraSettingsRow.action(ctx, theme, "palette",
                theme.t("الجو النشط حاليًا", "Active Atmosphere Mood"), labelFor(moodOpts, curMood), theme.t("اختيار", "Pick"),
                v -> openPickerSheet(ctx, app, theme.t("اختيار الجو", "Choose Mood"), moodOpts, curMood, val -> saveKV(app, "atmo_now", val))), 10);

            String[][] schedOpts = {{"", theme.t("دائمًا", "Always")}, {"5-8", "5–8 AM"}, {"12-15", "12–3 PM"}, {"17-20", "5–8 PM"}, {"20-23", "8–11 PM"}, {"22-6", "10 PM–6 AM"}};
            String curSched = d.optString("atmo_mine_time", "");
            addSpaced(ctx, box, SidraSettingsRow.action(ctx, theme, "sparkle",
                theme.t("توقيت عرض صوري تلقائيًا", "Schedule My Photos"), labelFor(schedOpts, curSched), theme.t("تغيير", "Change"),
                v -> openPickerSheet(ctx, app, theme.t("توقيت عرض صوري", "Schedule My Photos"), schedOpts, curSched, val -> saveKV(app, "atmo_mine_time", val))), 10);

            addSpaced(ctx, box, SidraSettingsRow.action(ctx, theme, "sliders_horizontal",
                theme.t("خيارات تفاعل الأجواء الحية", "Atmosphere Adaptive Controls"),
                theme.t("الزجاج التفاعلي، الإضاءة، التمييز، الطقس، الصوت", "Glass tint, dimmer, accent, weather, sound"),
                theme.t("تخصيص", "Edit"), v -> openAtmoDetailsSheet(ctx, app, d)), 10);

            addSpaced(ctx, box, SidraSettingsRow.action(ctx, theme, "arrow_u_up_left",
                theme.t("إعادة ضبط الأجواء الحية", "Reset Living Atmosphere"), "", theme.t("إعادة ضبط", "Reset"),
                v -> saveKV(app, "atmo_reset", true)), 14);

            // 4. Family Photos & Photo Card Gallery
            box.addView(SidraSectionHeader.create(ctx, theme, theme.t("صور البيت والكارت", "Family Photos & Photo Card"), false));
            addSpaced(ctx, box, SidraSettingsRow.action(ctx, theme, "image",
                theme.t("استيراد صورة جديدة من الهاتف", "Import New Photo from Phone"),
                theme.t("تُرسل وتُضاف مباشرة إلى صور البيت على التلفزيون", "Uploads directly to TV family photos"),
                theme.t("استيراد", "Import"), v -> app.pickPhotoForTv()), 12);

            JSONArray photos = d.optJSONArray("photos");
            if (photos != null && photos.length() > 0) {
                HorizontalScrollView hsv = new HorizontalScrollView(ctx);
                hsv.setHorizontalScrollBarEnabled(false);
                LinearLayout strip = new LinearLayout(ctx);
                strip.setOrientation(LinearLayout.HORIZONTAL);
                for (int i = 0; i < photos.length(); i++) {
                    String fn = photos.optString(i, "");
                    if (!fn.isEmpty()) strip.addView(buildPhotoThumbCard(ctx, app, theme, fn));
                }
                hsv.addView(strip);
                addSpaced(ctx, box, hsv, 12);
            }

            addSpaced(ctx, box, new SidraChipGroup(ctx, theme, theme.t("عدد الصور المعروضة في الكارت", "Photos Shown in Card"),
                String.valueOf(d.optInt("photo_count", 1)),
                new String[][]{{"1", "1"}, {"2", "2"}, {"3", "3"}, {"4", "4"}, {"5", "5"}},
                val -> saveKV(app, "photo_count", Integer.parseInt(val))), 10);

            addSpaced(ctx, box, new SidraChipGroup(ctx, theme, theme.t("طريقة عرض صور الكارت", "Photo Card Display Mode"),
                d.optString("photo_mode", "rotate"),
                new String[][]{
                    {"rotate", theme.t("واحدة بالدور", "Rotate")}, {"grid", theme.t("المجموعة معًا", "Collage")},
                    {"row", theme.t("تتابع الصف", "Row strip")}, {"fixed", theme.t("ثابتة", "Fixed")}
                }, val -> saveKV(app, "photo_mode", val)), 14);

            // 5. Depth Scenes Library (Liquid Glass Management Sheet)
            box.addView(SidraSectionHeader.create(ctx, theme, theme.t("مكتبة مشاهد العمق (Depth)", "Depth Scenes Library"), false));
            String curHome = d.optString("depth_home", "");
            String curSaver = d.optString("depth_saver", "");
            JSONArray cat = d.optJSONArray("depth_catalog");
            if (cat != null) {
                for (int i = 0; i < cat.length(); i++) {
                    JSONObject sc = cat.optJSONObject(i);
                    if (sc == null) continue;
                    String id = sc.optString("id", "");
                    String label = theme.t(sc.optString("ar", id), sc.optString("en", id));
                    boolean ready = sc.optBoolean("ready", false);
                    String statusTxt = ready
                        ? (id.equals(curHome) ? theme.t("نشط في الرئيسية · ", "Active Home · ") : "")
                            + (id.equals(curSaver) ? theme.t("نشط بالتوقف · ", "Active Saver · ") : "")
                            + theme.t("مثبّت وجاهز", "Installed & Ready")
                        : theme.t("متاح للتنزيل", "Available to download");
                    addSpaced(ctx, box, SidraSettingsRow.action(ctx, theme, "image", label, statusTxt,
                        ready ? theme.t("خيارات", "Manage") : theme.t("تنزيل", "Download"), v -> {
                            if (ready) openDepthActionSheet(ctx, app, label, id);
                            else {
                                try {
                                    app.saveDomain("scenes", new JSONObject().put("depth_download", id),
                                        theme.t("بدأ التنزيل على التلفزيون", "Download started on TV"), null);
                                } catch (Exception ignored) {}
                            }
                        }), 10);
                }
            }
        });
        return root;
    }

    private static View buildSceneThumbCard(Context ctx, AppController app, SidraTheme theme, String id) {
        FrameLayout card = new FrameLayout(ctx);
        int w = SidraTokens.dp(ctx, 196), h = SidraTokens.dp(ctx, 110);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(w, h);
        lp.setMarginEnd(SidraTokens.dp(ctx, 12));
        card.setLayoutParams(lp);
        card.setBackground(new SidraGlassDrawable(ctx, SidraGlassDrawable.Tier.ELEVATED, theme.accent(), 16));
        card.setClipToOutline(true);
        card.setOutlineProvider(new android.view.ViewOutlineProvider() {
            @Override public void getOutline(View view, android.graphics.Outline outline) {
                outline.setRoundRect(0, 0, view.getWidth(), view.getHeight(), SidraTokens.dpf(ctx, 16));
            }
        });

        ImageView iv = new ImageView(ctx);
        iv.setScaleType(ImageView.ScaleType.CENTER_CROP);
        iv.setImageDrawable(SidraIcons.get(ctx, "image", SidraTokens.INK_2));
        card.addView(iv, new FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));

        app.assets().loadSceneThumb(app.currentIp(), id, bmp -> {
            if (bmp != null) { iv.setColorFilter(null); iv.setImageBitmap(bmp); }
        });
        SidraMotion.attachPressScale(card, theme);
        return card;
    }

    private static View buildPhotoThumbCard(Context ctx, AppController app, SidraTheme theme, String fn) {
        FrameLayout card = new FrameLayout(ctx);
        int w = SidraTokens.dp(ctx, 144), h = SidraTokens.dp(ctx, 88);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(w, h);
        lp.setMarginEnd(SidraTokens.dp(ctx, 10));
        card.setLayoutParams(lp);
        card.setBackground(new SidraGlassDrawable(ctx, SidraGlassDrawable.Tier.SURFACE, theme.accent(), 14));
        card.setClipToOutline(true);
        card.setOutlineProvider(new android.view.ViewOutlineProvider() {
            @Override public void getOutline(View view, android.graphics.Outline outline) {
                outline.setRoundRect(0, 0, view.getWidth(), view.getHeight(), SidraTokens.dpf(ctx, 14));
            }
        });

        ImageView iv = new ImageView(ctx);
        iv.setScaleType(ImageView.ScaleType.CENTER_CROP);
        iv.setImageDrawable(SidraIcons.get(ctx, "image", SidraTokens.INK_2));
        card.addView(iv, new FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));

        app.assets().loadPhotoThumb(app.currentIp(), fn, bmp -> {
            if (bmp != null) { iv.setColorFilter(null); iv.setImageBitmap(bmp); }
        });

        card.setOnClickListener(v -> {
            LinearLayout b = new LinearLayout(ctx);
            b.setOrientation(LinearLayout.VERTICAL);
            TextView tv = new TextView(ctx);
            tv.setText(theme.t("حذف هذه الصورة من صور البيت على التلفزيون؟", "Delete this photo from TV family photos?"));
            tv.setTextColor(SidraTokens.INK_2);
            tv.setTextSize(14f);
            tv.setTypeface(theme.regular());
            addSpaced(ctx, b, tv, 14);
            Dialog[] dRef = {null};
            SidraGlassButton del = new SidraGlassButton(ctx, theme, theme.t("حذف الصورة", "Delete Photo"), "x", true);
            del.setOnClickListener(x -> { saveKV(app, "delete_photo", fn); if (dRef[0] != null) dRef[0].dismiss(); });
            b.addView(del);
            dRef[0] = SidraBottomSheet.show(ctx, theme, fn, b);
        });
        SidraMotion.attachPressScale(card, theme);
        return card;
    }

    private static void openAtmoDetailsSheet(Context ctx, AppController app, JSONObject d) {
        SidraTheme theme = app.theme();
        LinearLayout box = new LinearLayout(ctx);
        box.setOrientation(LinearLayout.VERTICAL);
        addSpaced(ctx, box, SidraSettingsRow.toggle(ctx, theme, "palette", theme.t("لون الزجاج التفاعلي", "Adaptive glass tint"), "",
            d.optBoolean("atmo_glass"), v -> saveKV(app, "atmo_glass", !d.optBoolean("atmo_glass"))), 10);
        addSpaced(ctx, box, SidraSettingsRow.toggle(ctx, theme, "sparkle", theme.t("تخفيف إضاءة الشاشة", "Ambient screen dimmer"), "",
            d.optBoolean("atmo_dim"), v -> saveKV(app, "atmo_dim", !d.optBoolean("atmo_dim"))), 10);
        addSpaced(ctx, box, SidraSettingsRow.toggle(ctx, theme, null, theme.t("لون التمييز مع الجو", "Atmosphere accent color"), "",
            d.optBoolean("atmo_accent"), v -> saveKV(app, "atmo_accent", !d.optBoolean("atmo_accent"))), 10);
        addSpaced(ctx, box, SidraSettingsRow.toggle(ctx, theme, null, theme.t("ربط الأجواء بالطقس", "Adapt to weather"), "",
            d.optBoolean("atmo_weather"), v -> saveKV(app, "atmo_weather", !d.optBoolean("atmo_weather"))), 10);
        addSpaced(ctx, box, SidraSettingsRow.toggle(ctx, theme, null, theme.t("أصوات الأجواء التلقائية", "Adaptive atmosphere sound"), "",
            d.optBoolean("atmo_sound"), v -> saveKV(app, "atmo_sound", !d.optBoolean("atmo_sound"))), 10);
        SidraBottomSheet.show(ctx, theme, theme.t("خيارات تفاعل الأجواء", "Atmosphere Adaptive Controls"), box);
    }

    private static void openDepthActionSheet(Context ctx, AppController app, String label, String id) {
        SidraTheme theme = app.theme();
        LinearLayout box = new LinearLayout(ctx);
        box.setOrientation(LinearLayout.VERTICAL);
        Dialog[] dRef = {null};
        addSpaced(ctx, box, SidraSettingsRow.action(ctx, theme, "house", theme.t("تعيين كخلفية الرئيسية", "Set as Home Scene"), "",
            theme.t("تعيين", "Apply"), v -> { saveKV(app, "depth_home", id); if (dRef[0] != null) dRef[0].dismiss(); }), 10);
        addSpaced(ctx, box, SidraSettingsRow.action(ctx, theme, "moon_stars", theme.t("تعيين كشاشة التوقف", "Set as Screen Saver"), "",
            theme.t("تعيين", "Apply"), v -> { saveKV(app, "depth_saver", id); if (dRef[0] != null) dRef[0].dismiss(); }), 10);
        addSpaced(ctx, box, SidraSettingsRow.action(ctx, theme, "x", theme.t("حذف ملفات المشهد", "Delete Scene Files"), "",
            theme.t("حذف", "Delete"), v -> { saveKV(app, "depth_delete", id); if (dRef[0] != null) dRef[0].dismiss(); }), 8);
        dRef[0] = SidraBottomSheet.show(ctx, theme, label, box);
    }

    private static void openPickerSheet(Context ctx, AppController app, String title, String[][] opts, String current,
                                        java.util.function.Consumer<String> onPick) {
        SidraTheme theme = app.theme();
        LinearLayout list = new LinearLayout(ctx);
        list.setOrientation(LinearLayout.VERTICAL);
        Dialog dlg = SidraBottomSheet.show(ctx, theme, title, list);
        for (String[] o : opts) {
            boolean on = o[0].equals(current);
            addSpaced(ctx, list, SidraSettingsRow.action(ctx, theme, null, o[1], "",
                on ? "✓" : theme.t("اختيار", "Select"), v -> { onPick.accept(o[0]); dlg.dismiss(); }), 8);
        }
    }

    private static String labelFor(String[][] opts, String val) {
        for (String[] o : opts) if (o[0].equals(val)) return o[1];
        return opts.length > 0 ? opts[0][1] : val;
    }

    private static void saveKV(AppController app, String k, Object v) {
        try { app.saveDomain("scenes", new JSONObject().put(k, v), null, null); } catch (Exception ignored) {}
    }

    private static void addSpaced(Context ctx, LinearLayout parent, View child, int bottomDp) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = SidraTokens.dp(ctx, bottomDp);
        parent.addView(child, lp);
    }
}
