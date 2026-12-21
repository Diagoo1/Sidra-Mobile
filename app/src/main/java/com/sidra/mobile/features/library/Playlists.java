package com.sidra.mobile.features.library;

import android.content.Context;
import android.view.View;
import android.widget.LinearLayout;
import com.sidra.mobile.app.AppController;
import com.sidra.mobile.data.models.SurahCatalog;
import com.sidra.mobile.designsystem.controls.SidraSettingsRow;
import com.sidra.mobile.designsystem.dialogs.SidraBottomSheet;
import com.sidra.mobile.designsystem.dialogs.SidraGlassDialog;
import com.sidra.mobile.designsystem.theme.SidraTheme;
import com.sidra.mobile.designsystem.tokens.SidraTokens;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.json.JSONArray;
import org.json.JSONObject;

/**
 * The television's playlists, edited from the phone. A list is {name, tracks:[key]}, and a key must be the
 * one the television makes for that recording (see Ibtihal.load and QuranLib.load in Sidra TV).
 */
final class Playlists {
    private static final String IBTIHAL = "https://raw.githubusercontent.com/Diagoo1/Sidra-Ibtihalat-Library/main/index.json";
    private static final String QURAN = "https://raw.githubusercontent.com/Diagoo1/Sidra-Quran-Library/main/index.json";
    private static final int MAX_LISTS = 20;

    private static final class Person {
        String name;
        final Map<String, String> tracks = new LinkedHashMap<>();
    }

    private final Context ctx;
    private final AppController app;
    private final SidraTheme theme;
    private final boolean quran;
    private final String field;
    private final LinearLayout body;
    private JSONArray lists;
    private final Map<String, Person> people = new LinkedHashMap<>();

    private Playlists(Context ctx, AppController app, boolean quran, JSONArray lists) {
        this.ctx = ctx;
        this.app = app;
        this.theme = app.theme();
        this.quran = quran;
        this.field = quran ? "quran_lists" : "ibtihal_lists";
        this.lists = lists;
        body = new LinearLayout(ctx);
        body.setOrientation(LinearLayout.VERTICAL);
    }

    /** reads the lists again each time, so what was changed on the television is not written over */
    static void open(Context ctx, AppController app, boolean quran) {
        SidraTheme theme = app.theme();
        app.api().controlGet(app.currentIp(), "quran", d -> {
            JSONArray now = d == null ? null : d.optJSONArray(quran ? "quran_lists" : "ibtihal_lists");
            if (now == null) {
                app.toast(theme.t("تعذّر الوصول إلى التلفزيون", "Could not reach the TV"));
                return;
            }
            Playlists p = new Playlists(ctx, app, quran, now);
            p.showLists();
            SidraBottomSheet.show(ctx, theme, quran ? theme.t("قوائم القرآن", "Quran playlists")
                : theme.t("قوائم الابتهالات", "Ibtihal playlists"), p.body);
            p.loadCatalogue();
        });
    }

    // ---------- the catalogue, for names and for adding ----------

    private void loadCatalogue() {
        android.os.Handler main = new android.os.Handler(android.os.Looper.getMainLooper());
        new Thread(() -> {
            Map<String, Person> got = new LinkedHashMap<>();
            try {
                if (quran) quranCatalogue(got);
                else {
                    JSONArray a = new JSONObject(fetch(IBTIHAL)).getJSONArray("ibtihalat");
                    for (int i = 0; i < a.length(); i++) {
                        JSONObject o = a.getJSONObject(i);
                        Person who = new Person();
                        who.name = o.getString("name");
                        JSONArray t = o.getJSONArray("tracks");
                        for (int k = 0; k < t.length(); k++) {
                            JSONObject x = t.getJSONObject(k);
                            who.tracks.put(o.getString("folder") + "/" + x.getString("file"), x.getString("title"));
                        }
                        got.put(o.getString("id"), who);
                    }
                }
            } catch (Exception e) {
                got.clear();
            }
            main.post(() -> {
                if (got.isEmpty()) {
                    app.toast(theme.t("تعذّر تحميل أسماء التلاوات، تأكد من الإنترنت", "Could not load the recordings. Check the internet"));
                    return;
                }
                people.putAll(got);
                if (body.getTag() == null) showLists();
            });
        }).start();
    }

    private void quranCatalogue(Map<String, Person> got) throws Exception {
        boolean ar = theme.isArabic();
        JSONArray extra = new JSONObject(asset("quran_extra.json")).getJSONArray("reciters");
        for (int i = 0; i < extra.length(); i++) {
            JSONObject o = extra.getJSONObject(i);
            Person who = person(o, ar);
            JSONArray have = o.getJSONArray("have");
            for (int k = 0; k < have.length(); k++) surah(who, o.getString("server"), have.getInt(k), ar);
            JSONArray t = o.optJSONArray("tracks");
            if (t != null) for (int k = 0; k < t.length(); k++) {
                JSONObject x = t.getJSONObject(k);
                who.tracks.put("quranx/" + o.getString("id") + "/" + Integer.toHexString(x.getString("u").hashCode()) + ".mp3", x.getString("t"));
            }
            got.put(o.getString("id"), who);
        }
        JSONArray all = new JSONObject(asset("quran_reciters.json")).getJSONArray("reciters");
        for (int i = 0; i < all.length(); i++) {
            JSONObject o = all.getJSONObject(i);
            Person who = person(o, ar);
            for (int n = 1; n <= 114; n++) surah(who, o.getString("server"), n, ar);
            got.put(o.getString("id"), who);
        }
        // recordings the library has of its own take the place of a reciter's, as on the television
        try {
            JSONArray a = new JSONObject(fetch(QURAN)).getJSONArray("reciters");
            for (int i = 0; i < a.length(); i++) {
                JSONObject o = a.getJSONObject(i);
                Person who = got.get(o.getString("id"));
                if (who == null) continue;
                who.tracks.clear();
                JSONArray t = o.getJSONArray("tracks");
                for (int k = 0; k < t.length(); k++) {
                    JSONObject x = t.getJSONObject(k);
                    who.tracks.put("quranx/" + x.getString("file"), x.getString("title"));
                }
            }
        } catch (java.io.IOException ignored) { }
    }

    private static Person person(JSONObject o, boolean ar) throws Exception {
        Person p = new Person();
        p.name = ar ? o.getString("name") : o.optString("en", o.getString("name"));
        return p;
    }

    private static void surah(Person who, String server, int n, boolean ar) {
        who.tracks.put("surahs/" + Integer.toHexString(server.hashCode()) + "/" + n + ".mp3",
            SurahCatalog.name(n, ar));
    }

    private String asset(String name) throws java.io.IOException {
        try (InputStream in = ctx.getAssets().open(name)) {
            return read(in);
        }
    }

    private static String fetch(String url) throws java.io.IOException {
        HttpURLConnection h = (HttpURLConnection) new URL(url).openConnection();
        h.setConnectTimeout(12000);
        h.setReadTimeout(20000);
        try (InputStream in = h.getInputStream()) {
            return read(in);
        } finally {
            h.disconnect();
        }
    }

    private static String read(InputStream in) throws java.io.IOException {
        ByteArrayOutputStream all = new ByteArrayOutputStream();
        byte[] b = new byte[16384];
        for (int n; (n = in.read(b)) > 0; ) all.write(b, 0, n);
        return all.toString("UTF-8");
    }

    private String title(String key) {
        for (Person who : people.values()) {
            String t = who.tracks.get(key);
            if (t != null) return t + " · " + who.name;
        }
        return key.substring(key.lastIndexOf('/') + 1);
    }

    // ---------- the pages of the sheet ----------

    private void showLists() {
        body.removeAllViews();
        body.setTag(null);
        row(theme.t("قائمة جديدة", "New list"), "", theme.t("إنشاء", "Create"), v -> {
            if (lists.length() >= MAX_LISTS) {
                app.toast(theme.t("بلغت القوائم حدها الأقصى (20)", "There are already 20 lists"));
                return;
            }
            SidraGlassDialog.showInput(ctx, theme, theme.t("قائمة جديدة", "New list"), theme.t("اسم القائمة", "List name"), "",
                theme.t("إنشاء", "Create"), name -> {
                    if (taken(name)) return;
                    try {
                        JSONArray next = copy();
                        next.put(new JSONObject().put("name", name.trim()).put("tracks", new JSONArray()));
                        save(next, this::showLists);
                    } catch (Exception ignored) { }
                });
        });
        for (int i = 0; i < lists.length(); i++) {
            JSONObject l = lists.optJSONObject(i);
            if (l == null) continue;
            final int at = i;
            JSONArray t = l.optJSONArray("tracks");
            row(l.optString("name"), theme.t("عدد المقاطع: ", "Tracks: ") + (t == null ? 0 : t.length()), theme.t("فتح", "Open"), v -> showList(at));
        }
    }

    private void showList(int at) {
        JSONObject l = lists.optJSONObject(at);
        if (l == null) { showLists(); return; }
        body.removeAllViews();
        body.setTag(at);
        row(l.optString("name"), "", theme.t("رجوع", "Back"), v -> showLists());
        row(quran ? theme.t("إضافة تلاوة", "Add a recording") : theme.t("إضافة ابتهال", "Add an ibtihal"), "", theme.t("إضافة", "Add"), v -> showPeople(at));
        row(theme.t("تغيير اسم القائمة", "Rename the list"), "", theme.t("تغيير", "Rename"), v ->
            SidraGlassDialog.showInput(ctx, theme, theme.t("تغيير الاسم", "Rename"), theme.t("اسم القائمة", "List name"), l.optString("name"),
                theme.t("حفظ", "Save"), name -> {
                    if (name.trim().equals(l.optString("name")) || taken(name)) return;
                    try {
                        JSONArray next = copy();
                        next.getJSONObject(at).put("name", name.trim());
                        save(next, () -> showList(at));
                    } catch (Exception ignored) { }
                }));
        row(theme.t("حذف القائمة", "Delete the list"), "", theme.t("حذف", "Delete"), v ->
            SidraGlassDialog.confirm(ctx, theme, "trash", theme.t("حذف القائمة؟", "Delete the list?"), l.optString("name"),
                null, null, theme.t("حذف", "Delete"), () -> {
                    try {
                        JSONArray next = copy();
                        next.remove(at);
                        save(next, this::showLists);
                    } catch (Exception ignored) { }
                }, theme.t("إلغاء", "Cancel")));
        JSONArray t = l.optJSONArray("tracks");
        for (int k = 0; t != null && k < t.length(); k++) {
            String key = t.optString(k);
            row(title(key), "", theme.t("إزالة", "Remove"), v -> toggle(at, key, () -> showList(at)));
        }
    }

    private void showPeople(int at) {
        if (people.isEmpty()) {
            app.toast(theme.t("الأسماء لم تُحمَّل بعد، حاول بعد لحظة", "Names are not loaded yet. Try again in a moment"));
            return;
        }
        body.removeAllViews();
        body.setTag(at);
        row(quran ? theme.t("اختر القارئ", "Choose a reciter") : theme.t("اختر المنشد", "Choose a munshid"), "", theme.t("رجوع", "Back"), v -> showList(at));
        for (Person who : people.values()) row(who.name, "", theme.t("فتح", "Open"), v -> showTracks(at, who));
    }

    private void showTracks(int at, Person who) {
        JSONObject l = lists.optJSONObject(at);
        if (l == null) { showLists(); return; }
        body.removeAllViews();
        body.setTag(at);
        row(who.name, "", theme.t("رجوع", "Back"), v -> showPeople(at));
        List<String> in = new ArrayList<>();
        JSONArray t = l.optJSONArray("tracks");
        for (int k = 0; t != null && k < t.length(); k++) in.add(t.optString(k));
        for (Map.Entry<String, String> x : who.tracks.entrySet()) {
            boolean has = in.contains(x.getKey());
            row(x.getValue(), has ? theme.t("في القائمة", "In the list") : "", has ? theme.t("إزالة", "Remove") : theme.t("إضافة", "Add"),
                v -> toggle(at, x.getKey(), () -> showTracks(at, who)));
        }
    }

    // ---------- changes ----------

    private void toggle(int at, String key, Runnable after) {
        try {
            JSONArray next = copy();
            JSONObject l = next.getJSONObject(at);
            JSONArray old = l.getJSONArray("tracks"), t = new JSONArray();
            boolean found = false;
            for (int k = 0; k < old.length(); k++) {
                if (old.getString(k).equals(key)) found = true;
                else t.put(old.getString(k));
            }
            if (!found) t.put(key);
            l.put("tracks", t);
            save(next, after);
        } catch (Exception ignored) { }
    }

    private boolean taken(String name) {
        if (name == null || name.trim().isEmpty()) return true;
        for (int i = 0; i < lists.length(); i++)
            if (name.trim().equals(lists.optJSONObject(i).optString("name"))) {
                app.toast(theme.t("توجد قائمة بهذا الاسم", "A list already has that name"));
                return true;
            }
        return false;
    }

    private JSONArray copy() throws Exception {
        return new JSONArray(lists.toString());
    }

    private void save(JSONArray next, Runnable after) {
        try {
            app.saveDomain("quran", new JSONObject().put(field, next), theme.t("تم الحفظ", "Saved"), () -> {
                lists = next;
                after.run();
            });
        } catch (Exception ignored) { }
    }

    private void row(String title, String sub, String action, View.OnClickListener click) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = SidraTokens.dp(ctx, 6);
        body.addView(SidraSettingsRow.action(ctx, theme, null, title, sub, action, click), lp);
    }
}
