package com.sidra.mobile.features.scenes;

import android.app.AlertDialog;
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
import com.sidra.mobile.designsystem.controls.SidraChipGroup;
import com.sidra.mobile.designsystem.controls.SidraSettingsRow;
import com.sidra.mobile.designsystem.glass.SidraGlassDrawable;
import com.sidra.mobile.designsystem.icons.SidraIcons;
import com.sidra.mobile.designsystem.theme.SidraTheme;
import com.sidra.mobile.designsystem.tokens.SidraTokens;
import com.sidra.mobile.features.home.OfflineCard;
import org.json.JSONArray;
import org.json.JSONObject;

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
            // Cinema, Hush, Scene Sound
            addSpaced(ctx, box, SidraSettingsRow.toggle(ctx, theme, "moon_stars", theme.t("وضع السينما", "Cinema mode"),
                theme.t("يوقف التنبيهات لمدة ٣ ساعات", "Pauses alerts for 3 hours"),
                d.optBoolean("cinema"), v -> saveKV(app, "cinema", !d.optBoolean("cinema"))), 12);

            addSpaced(ctx, box, new SidraChipGroup(ctx, theme, theme.t("مستوى الهدوء (Hush)", "Quiet / Hush Level"),
                String.valueOf(d.optInt("hush", 0)),
                new String[][]{{"0", theme.t("عادي", "Normal")}, {"1", theme.t("هادئ", "Quiet")}, {"2", theme.t("صامت تمامًا", "Silent")}},
                val -> saveKV(app, "hush", Integer.parseInt(val))), 12);

            addSpaced(ctx, box, new SidraChipGroup(ctx, theme, theme.t("صوت المشاهد", "Scene Audio Source"),
                d.optString("scene_sound", "scene"),
                new String[][]{
                    {"scene", theme.t("صوت المشهد", "Scene")}, {"mix", theme.t("الخلطة", "Mixer")},
                    {"radio", theme.t("الإذاعة", "Radio")}, {"reciter", theme.t("القارئ", "Reciter")},
                    {"nature", theme.t("الطبيعة", "Nature")}, {"off", theme.t("صامت", "Off")}
                }, val -> saveKV(app, "scene_sound", val)), 12);

            // Living Atmosphere
            box.addView(SidraSectionHeader.create(ctx, theme, theme.t("الأجواء الحية", "Living Atmosphere"), false));
            addSpaced(ctx, box, SidraSettingsRow.toggle(ctx, theme, "sun_horizon", theme.t("تفعيل الأجواء الحية", "Enable Living Atmosphere"),
                theme.t("تتغير الخلفية والإضاءة حسب الوقت والمناسبة", "Adapts look to time and occasions"),
                d.optBoolean("atmo"), v -> saveKV(app, "atmo", !d.optBoolean("atmo"))), 10);
            addSpaced(ctx, box, SidraSettingsRow.toggle(ctx, theme, "palette", theme.t("لون الزجاج التفاعلي", "Adaptive glass tint"), "",
                d.optBoolean("atmo_glass"), v -> saveKV(app, "atmo_glass", !d.optBoolean("atmo_glass"))), 10);
            addSpaced(ctx, box, SidraSettingsRow.toggle(ctx, theme, "sparkle", theme.t("تخفيف إضاءة الشاشة", "Ambient screen dimmer"), "",
                d.optBoolean("atmo_dim"), v -> saveKV(app, "atmo_dim", !d.optBoolean("atmo_dim"))), 10);
            addSpaced(ctx, box, SidraSettingsRow.toggle(ctx, theme, null, theme.t("لون التمييز مع الجو", "Atmosphere accent color"), "",
                d.optBoolean("atmo_accent"), v -> saveKV(app, "atmo_accent", !d.optBoolean("atmo_accent"))), 10);
            addSpaced(ctx, box, SidraSettingsRow.toggle(ctx, theme, null, theme.t("ربط الأجواء بالطقس", "Adapt to weather"), "",
                d.optBoolean("atmo_weather"), v -> saveKV(app, "atmo_weather", !d.optBoolean("atmo_weather"))), 10);
            addSpaced(ctx, box, SidraSettingsRow.toggle(ctx, theme, null, theme.t("أصوات الأجواء التلقائية", "Adaptive atmosphere sound"), "",
                d.optBoolean("atmo_sound"), v -> saveKV(app, "atmo_sound", !d.optBoolean("atmo_sound"))), 12);

            addSpaced(ctx, box, new SidraChipGroup(ctx, theme, theme.t("اختيار الجو", "Choose mood"), d.optString("atmo_now", ""),
                new String[][]{
                    {"", theme.t("تلقائي", "Auto")}, {"dawn", theme.t("الفجر", "Dawn")}, {"day", theme.t("النهار", "Day")},
                    {"sunset", theme.t("الغروب", "Sunset")}, {"night", theme.t("الليل", "Night")},
                    {"friday", theme.t("الجمعة", "Friday")}, {"ramadan", theme.t("رمضان", "Ramadan")},
                    {"eid", theme.t("العيد", "Eid")}, {"hajj", theme.t("الحج", "Hajj")}, {"mine", theme.t("صوري", "My Photos")}
                }, val -> saveKV(app, "atmo_now", val)), 12);

            addSpaced(ctx, box, new SidraChipGroup(ctx, theme, theme.t("توقيت عرض صوري تلقائيًا", "Schedule My Photos"),
                d.optString("atmo_mine_time", ""),
                new String[][]{{"", theme.t("دائمًا", "Always")}, {"5-8", "5–8 AM"}, {"12-15", "12–3 PM"}, {"17-20", "5–8 PM"}, {"20-23", "8–11 PM"}, {"22-6", "10 PM–6 AM"}},
                val -> saveKV(app, "atmo_mine_time", val)), 12);

            addSpaced(ctx, box, SidraSettingsRow.action(ctx, theme, "arrow_u_up_left",
                theme.t("إعادة ضبط الأجواء الحية", "Reset Living Atmosphere"), "", theme.t("إعادة ضبط", "Reset"),
                v -> saveKV(app, "atmo_reset", true)), 14);

            // Family Photos & Photo Card Gallery (with REAL /api/photo_thumb previews + Delete)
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
                    if (fn.isEmpty()) continue;
                    strip.addView(buildPhotoThumbCard(ctx, app, theme, fn));
                }
                hsv.addView(strip);
                addSpaced(ctx, box, hsv, 12);
            }

            addSpaced(ctx, box, new SidraChipGroup(ctx, theme, theme.t("عدد الصور المعروضة في الكارت", "Photos Shown in Card"),
                String.valueOf(d.optInt("photo_count", 1)),
                new String[][]{{"1", "1"}, {"2", "2"}, {"3", "3"}, {"4", "4"}, {"5", "5"}},
                val -> saveKV(app, "photo_count", Integer.parseInt(val))), 12);

            addSpaced(ctx, box, new SidraChipGroup(ctx, theme, theme.t("طريقة عرض صور الكارت", "Photo Card Display Mode"),
                d.optString("photo_mode", "rotate"),
                new String[][]{
                    {"rotate", theme.t("واحدة بالدور", "Rotate")}, {"grid", theme.t("المجموعة معًا", "Collage")},
                    {"row", theme.t("تتابع الصف", "Row strip")}, {"fixed", theme.t("ثابتة", "Fixed")}
                }, val -> saveKV(app, "photo_mode", val)), 12);

            // Depth Scenes Library (Independent Home / Saver Assignment + Download / Delete)
            box.addView(SidraSectionHeader.create(ctx, theme, theme.t("مكتبة مشاهد العمق (Depth)", "Depth Scenes Library"), false));
            String curHome = d.optString("depth_home", "");
            String curSaver = d.optString("depth_saver", "");
            JSONArray cat = d.optJSONArray("depth_catalog");
            if (cat != null) {
                for (int i = 0; i < cat.length(); i++) {
                    JSONObject sc = cat.optJSONObject(i);
                    if (sc == null) continue;
                    String id = sc.optString("id", "");
                    boolean ready = sc.optBoolean("ready", false);
                    String statusTxt = ready
                        ? (id.equals(curHome) ? theme.t("نشط في الرئيسية · ", "Active Home · ") : "")
                            + (id.equals(curSaver) ? theme.t("نشط بالتوقف · ", "Active Saver · ") : "")
                            + theme.t("مثبّت (اضغط للتعيين أو الحذف)", "Installed (Tap to assign or delete)")
                        : theme.t("متاح للتنزيل", "Available to download");
                    addSpaced(ctx, box, SidraSettingsRow.action(ctx, theme, "image",
                        theme.t(sc.optString("ar", id), sc.optString("en", id)), statusTxt,
                        ready ? theme.t("خيارات", "Manage") : theme.t("تنزيل", "Download"), v -> {
                            if (ready) {
                                String[] opts = {
                                    theme.t("تعيين كخلفية الرئيسية", "Set as Home Scene"),
                                    theme.t("تعيين كشاشة التوقف", "Set as Screen Saver"),
                                    theme.t("حذف ملفات المشهد", "Delete Scene Files")
                                };
                                new AlertDialog.Builder(ctx)
                                    .setTitle(theme.t(sc.optString("ar", id), sc.optString("en", id)))
                                    .setItems(opts, (dlg, which) -> {
                                        if (which == 0) saveKV(app, "depth_home", id);
                                        else if (which == 1) saveKV(app, "depth_saver", id);
                                        else saveKV(app, "depth_delete", id);
                                    }).show();
                            } else {
                                try {
                                    app.saveDomain("scenes", new JSONObject().put("depth_download", id),
                                        theme.t("بدأ التنزيل على التلفزيون", "Download started on TV"), null);
                                } catch (Exception ignored) {}
                            }
                        }), 12);
                }
            }
        });
        return root;
    }

    private static View buildPhotoThumbCard(Context ctx, AppController app, SidraTheme theme, String fn) {
        FrameLayout card = new FrameLayout(ctx);
        int w = SidraTokens.dp(ctx, 144), h = SidraTokens.dp(ctx, 88);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(w, h);
        lp.setMarginEnd(SidraTokens.dp(ctx, 10));
        card.setLayoutParams(lp);
        card.setBackground(new SidraGlassDrawable(ctx, SidraGlassDrawable.Tier.SURFACE, theme.accent(), 14));
        card.setClipToOutline(true);

        ImageView iv = new ImageView(ctx);
        iv.setScaleType(ImageView.ScaleType.CENTER_CROP);
        iv.setImageDrawable(SidraIcons.get(ctx, "image", SidraTokens.INK_2));
        card.addView(iv, new FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));

        app.assets().loadPhotoThumb(app.currentIp(), fn, bmp -> {
            if (bmp != null) {
                iv.setColorFilter(null);
                iv.setImageBitmap(bmp);
            }
        });

        card.setOnClickListener(v -> new AlertDialog.Builder(ctx)
            .setTitle(fn)
            .setMessage(theme.t("حذف هذه الصورة من صور البيت على التلفزيون؟", "Delete this photo from TV family photos?"))
            .setPositiveButton(theme.t("حذف", "Delete"), (d, which) -> saveKV(app, "delete_photo", fn))
            .setNegativeButton(theme.t("إلغاء", "Cancel"), null).show());
        return card;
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
