package com.sidra.mobile.features.tv;

import android.app.AlertDialog;
import android.content.Context;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;
import com.sidra.mobile.app.AppController;
import com.sidra.mobile.designsystem.SidraPageHeader;
import com.sidra.mobile.designsystem.SidraSectionHeader;
import com.sidra.mobile.designsystem.controls.SidraChipGroup;
import com.sidra.mobile.designsystem.controls.SidraSettingsRow;
import com.sidra.mobile.designsystem.dialogs.SidraGlassDialog;
import com.sidra.mobile.designsystem.theme.SidraTheme;
import com.sidra.mobile.designsystem.tokens.SidraTokens;
import com.sidra.mobile.features.home.OfflineCard;
import org.json.JSONArray;
import org.json.JSONObject;

/**
 * Every TV setting that has no screen of its own here. The TV describes a page as rows
 * and this draws them, so a setting added on the TV shows up without a phone update.
 */
public final class TvFeaturesScreen {
    private TvFeaturesScreen() {}

    public static final String PREFIX = "tvx:";

    /** where the back arrow and the system back button go: the list the page was opened from */
    public static String parent(String sub) {
        String page = sub.substring(PREFIX.length());
        if (page.isEmpty()) return null;
        if (page.startsWith("app:")) return PREFIX + "apps";
        if (page.startsWith("sheikhs:")) return PREFIX + "content";
        if (page.startsWith("sheikh:")) return PREFIX + "sheikhs:" + page.split(":")[1];
        return PREFIX;
    }

    public static View create(Context ctx, AppController app, String sub) {
        SidraTheme theme = app.theme();
        String page = sub.substring(PREFIX.length());
        LinearLayout root = new LinearLayout(ctx);
        root.setOrientation(LinearLayout.VERTICAL);
        LinearLayout head = new LinearLayout(ctx);
        head.setOrientation(LinearLayout.VERTICAL);
        root.addView(head, wide());
        LinearLayout box = new LinearLayout(ctx);
        box.setOrientation(LinearLayout.VERTICAL);
        root.addView(box, wide());
        title(ctx, app, head, sub, theme.t("خواص التلفزيون", "TV features"));
        note(ctx, app, box, theme.t("جارٍ التحميل…", "Loading…"));
        load(ctx, app, sub, page, head, box);
        return root;
    }

    private static LinearLayout.LayoutParams wide() {
        return new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
    }

    private static void add(Context ctx, LinearLayout box, View v) {
        LinearLayout.LayoutParams p = wide();
        p.bottomMargin = SidraTokens.dp(ctx, 10);
        box.addView(v, p);
    }

    private static void title(Context ctx, AppController app, LinearLayout head, String sub, String text) {
        head.removeAllViews();
        add(ctx, head, new SidraPageHeader(ctx, app.theme(), text, v -> {
            String up = parent(sub);
            if (up == null) app.closeSub(); else app.openSub(up);
        }));
    }

    private static void note(Context ctx, AppController app, LinearLayout box, String text) {
        TextView t = new TextView(ctx);
        t.setText(text);
        t.setTextColor(SidraTokens.INK_2);
        t.setTextSize(14f);
        t.setTypeface(app.theme().semibold());
        t.setTextAlignment(View.TEXT_ALIGNMENT_VIEW_START);
        t.setPadding(SidraTokens.dp(ctx, 6), SidraTokens.dp(ctx, 4), SidraTokens.dp(ctx, 6), SidraTokens.dp(ctx, 4));
        add(ctx, box, t);
    }

    private static void load(Context ctx, AppController app, String sub, String page, LinearLayout head, LinearLayout box) {
        SidraTheme theme = app.theme();
        if (!app.isConnected()) {
            box.removeAllViews();
            box.addView(OfflineCard.create(ctx, app, false));
            return;
        }
        app.api().controlGet(app.currentIp(), "extra:" + page, d -> {
            box.removeAllViews();
            if (d == null || d.optBoolean("offline") || d.optBoolean("auth")) {
                box.addView(OfflineCard.create(ctx, app, d != null && d.optBoolean("auth")));
                return;
            }
            JSONArray rows = d.optJSONArray("rows");
            if (rows == null) {
                note(ctx, app, box, theme.t("هذه الصفحة تحتاج إلى تحديث سِدرة على التلفزيون.", "This page needs a newer Sidra on the TV."));
                return;
            }
            title(ctx, app, head, sub, d.optString("title"));
            if (!d.optBoolean("writable")) {
                note(ctx, app, box, theme.t("للعرض فقط. للتعديل افتح «تخصيص سِدرة من الهاتف» على التلفزيون.",
                    "Read only. To change things, open “Customise Sidra from the phone” on the TV."));
            }
            Runnable again = () -> load(ctx, app, sub, page, head, box);
            for (int i = 0; i < rows.length(); i++) {
                JSONObject r = rows.optJSONObject(i);
                if (r != null) row(ctx, app, box, page, r, again);
            }
        });
    }

    private static void row(Context ctx, AppController app, LinearLayout box, String page, JSONObject r, Runnable again) {
        SidraTheme theme = app.theme();
        String type = r.optString("type"), id = r.optString("id"), label = r.optString("label"), ask = r.optString("confirm");
        switch (type) {
            case "head":
                add(ctx, box, SidraSectionHeader.create(ctx, theme, label, false));
                break;
            case "info":
                add(ctx, box, SidraSettingsRow.action(ctx, theme, null, label, r.optString("sub"), null, null));
                break;
            case "open":
                add(ctx, box, SidraSettingsRow.action(ctx, theme, null, label, r.optString("sub"), null, v -> app.openSub(PREFIX + id)));
                break;
            case "toggle": {
                boolean on = r.optBoolean("value");
                add(ctx, box, SidraSettingsRow.toggle(ctx, theme, null, label, "", on, v -> send(app, page, id, on ? "0" : "1", again)));
                break;
            }
            case "action":
                add(ctx, box, SidraSettingsRow.action(ctx, theme, null, label, "", null,
                    v -> sure(ctx, app, label, ask, () -> send(app, page, id, "", again))));
                break;
            case "text": {
                String now = r.optString("value");
                add(ctx, box, SidraSettingsRow.action(ctx, theme, null, label, now, null,
                    v -> SidraGlassDialog.showInput(ctx, theme, label, "", now, theme.t("حفظ", "Save"), typed -> send(app, page, id, typed, again))));
                break;
            }
            case "choice": {
                JSONArray o = r.optJSONArray("options");
                if (o == null) break;
                String value = r.optString("value");
                String[][] pairs = new String[o.length()][2];
                String[] names = new String[o.length()];
                String current = "";
                for (int i = 0; i < o.length(); i++) {
                    JSONArray one = o.optJSONArray(i);
                    pairs[i][0] = one == null ? "" : one.optString(0);
                    pairs[i][1] = names[i] = one == null ? "" : one.optString(1);
                    if (pairs[i][0].equals(value)) current = names[i];
                }
                // a few values that have one chosen sit on the page; long lists and track buttons open a list
                if (o.length() <= 6 && !current.isEmpty()) {
                    add(ctx, box, new SidraChipGroup(ctx, theme, label, value, pairs, val -> {
                        if (!val.equals(value)) sure(ctx, app, label, ask, () -> send(app, page, id, val, again));
                    }));
                } else {
                    add(ctx, box, SidraSettingsRow.action(ctx, theme, null, label, current, null,
                        v -> new AlertDialog.Builder(ctx, android.R.style.Theme_DeviceDefault_Dialog_Alert)
                            .setTitle(label)
                            .setItems(names, (dlg, i) -> sure(ctx, app, label, ask, () -> send(app, page, id, pairs[i][0], again)))
                            .show()));
                }
                break;
            }
            default:
                break;
        }
    }

    private static void sure(Context ctx, AppController app, String title, String question, Runnable run) {
        if (question.isEmpty()) { run.run(); return; }
        SidraTheme theme = app.theme();
        SidraGlassDialog.confirm(ctx, theme, null, title, question, theme.t("متابعة", "Continue"), run, null, null,
            theme.t("إلغاء", "Cancel")).show();
    }

    private static void send(AppController app, String page, String id, String value, Runnable again) {
        SidraTheme theme = app.theme();
        JSONObject body = new JSONObject();
        try { body.put("id", id).put("value", value); } catch (Exception ignored) { return; }
        app.api().controlPost(app.currentIp(), "extra:" + page, body, r -> {
            String said = r == null ? "" : r.optString("message");
            if (r == null || r.optBoolean("offline")) {
                app.toast(theme.t("التلفزيون غير متصل", "TV is offline"));
                return;
            }
            if (r.optBoolean("locked")) {
                app.toast("guests".equals(r.optString("reason"))
                    ? theme.t("وضع الضيافة يمنع التعديل", "Guest mode blocks changes")
                    : theme.t("افتح الصلاحية من التلفزيون أولًا", "Allow editing on TV first"));
                return;
            }
            app.toast(!said.isEmpty() ? said : r.optBoolean("ok") ? theme.t("تم", "Done") : theme.t("تعذّر الحفظ على التلفزيون", "The TV could not save that"));
            again.run();
        });
    }
}
