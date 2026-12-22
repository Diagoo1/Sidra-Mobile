package com.sidra.mobile.features.design;

import android.content.Context;
import android.view.View;
import android.widget.LinearLayout;

import com.sidra.mobile.app.AppController;
import com.sidra.mobile.designsystem.SidraSectionHeader;
import com.sidra.mobile.designsystem.controls.SidraChipGroup;
import com.sidra.mobile.designsystem.theme.SidraTheme;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.Iterator;

/** What the TV's design API takes and no other page offers: backgrounds, the screensaver's look and sound, and hidden apps. */
public final class DesignScreen {
    private DesignScreen() { }

    public static View create(Context ctx, AppController app) {
        SidraTheme theme = app.theme();
        LinearLayout root = column(ctx);
        add(ctx, root, new com.sidra.mobile.designsystem.SidraPageHeader(ctx, theme,
            theme.t("الخلفيات وشاشة التوقف", "Backgrounds and screensaver"), v -> app.closeSub()), 16);
        LinearLayout box = column(ctx);
        root.addView(box);
        if (!app.isConnected()) {
            box.addView(com.sidra.mobile.features.home.OfflineCard.create(ctx, app, false));
            return root;
        }
        app.api().designGet(app.currentIp(), r -> fill(ctx, app, box, r));
        return root;
    }

    private static void fill(Context ctx, AppController app, LinearLayout box, JSONObject r) {
        SidraTheme theme = app.theme();
        box.removeAllViews();
        JSONObject v = r == null ? null : r.optJSONObject("values");
        if (v == null) {
            box.addView(com.sidra.mobile.designsystem.controls.SidraSettingsRow.action(ctx, theme, "gear_six",
                theme.t("التخصيص من الهاتف مقفول", "Phone editing is closed"),
                theme.t("افتحه من التلفزيون: التحكم من الهاتف ← تخصيص سِدرة من الهاتف", "Open it on the TV, on the Phone Remote page"),
                theme.t("إعادة", "Retry"), x -> app.openSub("design_cfg")));
            return;
        }

        box.addView(SidraSectionHeader.create(ctx, theme, theme.t("خلفية الرئيسية", "Home background"), true));
        String[][] sources = sources(theme, r.optJSONObject("sources"), false);
        chips(ctx, app, box, r, "bg_source", theme.t("مصدر الخلفية", "Source"), sources);
        chips(ctx, app, box, r, "bg_order", theme.t("ترتيب الصور", "Order"), new String[][]{
            {"random", theme.t("عشوائي", "Random")}, {"list", theme.t("بالترتيب", "In order")}});
        String[][] every = minutes(theme);
        chips(ctx, app, box, r, "bg_every", theme.t("تتبدّل كل", "Change every"), every);
        chips(ctx, app, box, r, "depth_mix_minutes", theme.t("تبديل مشاهد العمق كل", "Depth scenes change every"), every);

        box.addView(SidraSectionHeader.create(ctx, theme, theme.t("شاشة التوقف", "Screensaver"), false));
        chips(ctx, app, box, r, "sv_source", theme.t("صور شاشة التوقف", "Pictures"), sources(theme, r.optJSONObject("sources"), true));
        chips(ctx, app, box, r, "saver_sound", theme.t("صوت شاشة التوقف", "Sound"), sounds(theme, r.optJSONObject("sounds")));
        chips(ctx, app, box, r, "saver_station", theme.t("الإذاعة", "Station"), names(r.optJSONArray("stations")));
        chips(ctx, app, box, r, "saver_reciter", theme.t("القارئ", "Reciter"), pairs(r.optJSONObject("readers")));
        chips(ctx, app, box, r, "saver_clock", theme.t("شكل الساعة", "Clock"), new String[][]{
            {"digital", theme.t("رقمية", "Digital")}, {"analog", theme.t("عقارب", "Analog")}});
        chips(ctx, app, box, r, "saver_clock_size", theme.t("حجم الساعة", "Clock size"), new String[][]{
            {"50", "50%"}, {"60", "60%"}, {"70", "70%"}, {"80", "80%"}, {"90", "90%"},
            {"100", "100%"}, {"110", "110%"}, {"120", "120%"}, {"130", "130%"}, {"140", "140%"}});
        chips(ctx, app, box, r, "saver_layout", theme.t("ترتيب الشاشة", "Layout"), new String[][]{
            {"", theme.t("تلقائي", "Automatic")}, {"stack", theme.t("الآية تحت الساعة", "Verse under the clock")},
            {"right", theme.t("الساعة يمين", "Clock on the right")}, {"left", theme.t("الساعة شمال", "Clock on the left")}});
        chips(ctx, app, box, r, "saver_zoom", theme.t("حركة الصورة", "Picture movement"), new String[][]{
            {"on", theme.t("تقريب بطيء", "Slow zoom")}, {"off", theme.t("ثابتة", "Still")}});
        chips(ctx, app, box, r, "photo_rotation", theme.t("تبديل صور المعرض", "Photo rotation"), new String[][]{
            {"slide", theme.t("تتابع الصف", "Shift row")}, {"one", theme.t("واحدة بالدور", "One at a time")},
            {"group", theme.t("المجموعة معًا", "All together")}, {"still", theme.t("ثابتة", "Still")}});
        chips(ctx, app, box, r, "photo_columns", theme.t("عدد الصور", "Photos across"), new String[][]{
            {"1", "1"}, {"2", "2"}, {"3", "3"}, {"4", "4"}, {"5", "5"}});

        box.addView(SidraSectionHeader.create(ctx, theme, theme.t("ساعة العمق في شاشة التوقف", "Depth clock on the screensaver"), false));
        chips(ctx, app, box, r, "depth_saver_size", theme.t("الحجم", "Size"), new String[][]{{"80", "80%"}, {"100", "100%"}, {"120", "120%"}});
        chips(ctx, app, box, r, "depth_saver_dx", theme.t("أفقيًا", "Across"), new String[][]{
            {"-10", theme.t("يمين", "Right")}, {"0", theme.t("وسط", "Middle")}, {"10", theme.t("يسار", "Left")}});
        chips(ctx, app, box, r, "depth_saver_dy", theme.t("رأسيًا", "Up and down"), new String[][]{
            {"-4", theme.t("أعلى", "Up")}, {"0", theme.t("وسط", "Middle")}, {"4", theme.t("أسفل", "Down")}});
    }

    /** what the television could not apply, in the person's words; null when everything went through */
    public static String failedNames(SidraTheme theme, JSONObject answer) {
        org.json.JSONArray failed = answer == null ? null : answer.optJSONArray("failed");
        if (failed == null || failed.length() == 0) return null;
        java.util.Set<String> names = new java.util.LinkedHashSet<>();
        for (int i = 0; i < failed.length(); i++) {
            String k = failed.optString(i);
            names.add(k.startsWith("studio_") ? theme.t("ترتيب الكروت", "card layout")
                : k.equals("tiles") || k.equals("dock_count") ? theme.t("أيقونات التطبيقات", "app tiles")
                : k.startsWith("depth_") ? theme.t("مشهد العمق", "depth scene")
                : k.startsWith("saver_") || k.equals("sv_source") ? theme.t("شاشة التوقف", "screensaver")
                : k.startsWith("bg_") ? theme.t("الخلفية", "background")
                : k.startsWith("show_") ? theme.t("إظهار العناصر", "shown items")
                : k.equals("theme") || k.equals("glass_blur") ? theme.t("المظهر", "appearance")
                : k.startsWith("photo_") ? theme.t("معرض الصور", "photos")
                : theme.t("إعداد آخر", "another setting"));
        }
        return android.text.TextUtils.join(theme.t("، ", ", "), names);
    }

    private static void chips(Context ctx, AppController app, LinearLayout box, JSONObject r, String key, String title, String[][] options) {
        if (options.length == 0) return;
        SidraTheme theme = app.theme();
        add(ctx, box, new SidraChipGroup(ctx, theme, title, r.optJSONObject("values").optString(key), options, val -> {
            java.util.function.Consumer<JSONObject> saved = a -> {
                String failed = failedNames(theme, a);
                String problem = com.sidra.mobile.core.network.Reply.problem(theme.isArabic(), a);
                app.toast(failed != null ? theme.t("تعذّر تطبيق: ", "Could not apply: ") + failed
                    : problem != null ? problem : theme.t("تم الحفظ", "Saved"));
                // the revision moved, so read again before the next change
                app.api().designGet(app.currentIp(), fresh -> fill(ctx, app, box, fresh));
            };
            try {
                JSONObject body = new JSONObject().put("revision", r.optString("revision"))
                    .put("changes", new JSONObject().put(key, val));
                app.api().designPost(app.currentIp(), body, first -> {
                    if (first == null || !first.optBoolean("stale")) { saved.accept(first); return; }
                    // the television moved on since this page was read: read it and send this one change again
                    app.api().designGet(app.currentIp(), now -> {
                        try { app.api().designPost(app.currentIp(), body.put("revision", now.optString("revision")), saved::accept); }
                        catch (Exception e) { saved.accept(first); }
                    });
                });
            } catch (Exception ignored) {}
        }), 10);
    }

    private static String[][] minutes(SidraTheme theme) {
        String[] m = {"1", "3", "5", "10", "15", "30", "60"};
        String[][] out = new String[m.length][];
        for (int i = 0; i < m.length; i++) out[i] = new String[]{m[i], m[i] + theme.t(" د", " min")};
        return out;
    }

    private static String[][] sources(SidraTheme theme, JSONObject o, boolean saver) {
        if (o == null) return new String[0][];
        java.util.List<String[]> out = new java.util.ArrayList<>();
        if (saver) out.add(new String[]{"", theme.t("مثل الرئيسية", "Same as home")});
        for (Iterator<String> it = o.keys(); it.hasNext(); ) {
            String k = it.next(), name = o.optString(k);
            if (saver && k.isEmpty()) continue;
            if (name.isEmpty()) name = "builtin".equals(k) ? theme.t("خلفيات سِدرة", "Sidra") : "mix".equals(k) ? theme.t("خليط", "Mix")
                : "video".equals(k) ? theme.t("الفيديو", "Video") : "mine".equals(k) ? theme.t("صوري", "My photos") : k;
            out.add(new String[]{k, name});
        }
        return out.toArray(new String[0][]);
    }

    private static String[][] sounds(SidraTheme theme, JSONObject more) {
        java.util.List<String[]> out = new java.util.ArrayList<>(java.util.Arrays.asList(new String[][]{
            {"off", theme.t("بدون", "Off")}, {"nature", theme.t("الطبيعة", "Nature")}, {"mix", theme.t("الخلطة", "Mixer")},
            {"radio", theme.t("الإذاعة", "Radio")}, {"reciter", theme.t("القارئ", "Reciter")},
            {"tasbeeh", theme.t("التسبيح", "Tasbeeh")}, {"salat", theme.t("الصلاة على النبي", "Salawat")}}));
        java.util.Collections.addAll(out, pairs(more));
        return out.toArray(new String[0][]);
    }

    private static String[][] pairs(JSONObject o) {
        if (o == null) return new String[0][];
        java.util.List<String[]> out = new java.util.ArrayList<>();
        for (Iterator<String> it = o.keys(); it.hasNext(); ) { String k = it.next(); out.add(new String[]{k, o.optString(k)}); }
        return out.toArray(new String[0][]);
    }

    private static String[][] names(JSONArray a) {
        if (a == null) return new String[0][];
        String[][] out = new String[a.length()][];
        for (int i = 0; i < a.length(); i++) out[i] = new String[]{a.optString(i), a.optString(i)};
        return out;
    }

    /** every app the TV lists, with a switch that hides it from the home */
    public static void hiddenApps(Context ctx, AppController app) {
        SidraTheme theme = app.theme();
        LinearLayout sheet = column(ctx);
        app.api().layoutGet(app.currentIp(), r -> {
            JSONArray items = r == null ? null : r.optJSONArray("items");
            if (items == null) {
                app.toast(theme.t("افتح التخصيص من الهاتف على التلفزيون أولًا", "Open phone editing on the TV first"));
                return;
            }
            for (int i = 0; i < items.length(); i++) {
                JSONObject it = items.optJSONObject(i);
                if (it == null) continue;
                String pkg = it.optString("p");
                boolean[] hidden = {it.optBoolean("hidden")};
                add(ctx, sheet, com.sidra.mobile.designsystem.controls.SidraSettingsRow.toggle(ctx, theme, null, it.optString("n", pkg),
                    "", hidden[0], x -> {
                        hidden[0] = !hidden[0];
                        try {
                            app.api().layoutPost(app.currentIp(), new JSONObject().put(pkg, hidden[0]), a ->
                                app.toast(a != null && a.optBoolean("ok") ? theme.t("تم الحفظ", "Saved")
                                    : theme.t("تعذّر الحفظ على التلفزيون", "The TV could not save that")));
                        } catch (Exception ignored) {}
                    }), 6);
            }
            com.sidra.mobile.designsystem.dialogs.SidraBottomSheet.show(ctx, theme,
                theme.t("إخفاء تطبيقات من الرئيسية", "Hide apps from home"), sheet);
        });
    }

    private static LinearLayout column(Context ctx) {
        LinearLayout l = new LinearLayout(ctx);
        l.setOrientation(LinearLayout.VERTICAL);
        return l;
    }

    private static void add(Context ctx, LinearLayout parent, View child, int bottomDp) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = com.sidra.mobile.designsystem.tokens.SidraTokens.dp(ctx, bottomDp);
        parent.addView(child, lp);
    }
}
