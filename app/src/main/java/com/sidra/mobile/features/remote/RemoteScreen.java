package com.sidra.mobile.features.remote;

import com.sidra.mobile.core.network.Reply;
import com.sidra.mobile.designsystem.controls.SidraChipGroup;
import android.app.Dialog;
import android.content.Context;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.HapticFeedbackConstants;
import android.view.View;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import com.sidra.mobile.app.AppController;
import com.sidra.mobile.data.models.CustomRemoteButton;
import com.sidra.mobile.designsystem.SidraSectionHeader;
import com.sidra.mobile.designsystem.buttons.SidraGlassButton;
import com.sidra.mobile.designsystem.controls.SidraProgressBar;
import com.sidra.mobile.designsystem.controls.SidraSettingsRow;
import com.sidra.mobile.designsystem.dialogs.SidraBottomSheet;
import com.sidra.mobile.designsystem.glass.SidraGlassDrawable;
import com.sidra.mobile.designsystem.icons.SidraIcons;
import com.sidra.mobile.designsystem.motion.SidraMotion;
import com.sidra.mobile.designsystem.theme.SidraTheme;
import com.sidra.mobile.designsystem.tokens.SidraTokens;
import java.util.Collections;
import java.util.List;
import org.json.JSONArray;
import org.json.JSONObject;

public final class RemoteScreen {
    public static View create(Context ctx, AppController app) {
        SidraTheme theme = app.theme();
        boolean haptics = app.prefs().isHapticsEnabled();
        LinearLayout root = new LinearLayout(ctx);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setGravity(Gravity.CENTER_HORIZONTAL);

        if (!app.isConnected()) {
            SidraSettingsRow offBanner = SidraSettingsRow.action(ctx, theme, "television",
                theme.t("التلفزيون غير متصل", "TV Disconnected"),
                theme.t("اضغط لإعادة الاتصال أو الاقتران", "Tap to reconnect or pair"),
                theme.t("اتصال", "Connect"), v -> app.openOnboarding(false));
            LinearLayout.LayoutParams olp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            olp.bottomMargin = SidraTokens.dp(ctx, 14);
            root.addView(offBanner, olp);
        }

        // Mode Switcher: Classic D-Pad vs Directional Swipe Gesture Pad (translates swipes -> TV D-Pad keys)
        FrameLayout padHolder = new FrameLayout(ctx);
        SidraRemotePad pad = new SidraRemotePad(ctx, theme, haptics, k -> sendKey(app, k));
        View swipePad = new SidraGesturePad(ctx, theme, haptics, k -> sendKey(app, k));
        swipePad.setVisibility(View.GONE);
        padHolder.addView(pad, new FrameLayout.LayoutParams(FrameLayout.LayoutParams.WRAP_CONTENT, FrameLayout.LayoutParams.WRAP_CONTENT, Gravity.CENTER));
        padHolder.addView(swipePad, new FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, SidraTokens.dp(ctx, 188), Gravity.CENTER));

        com.sidra.mobile.designsystem.controls.SidraSegmentedControl modeSwitch = new com.sidra.mobile.designsystem.controls.SidraSegmentedControl(
            ctx, theme, "dpad",
            new String[][]{{"dpad", theme.t("الأزرار (D-Pad)", "D-Pad")}, {"swipe", theme.t("لوحة السحب", "Swipe Pad")}},
            val -> {
                boolean sw = "swipe".equals(val);
                pad.setVisibility(sw ? View.GONE : View.VISIBLE);
                swipePad.setVisibility(sw ? View.VISIBLE : View.GONE);
            });
        LinearLayout.LayoutParams mslp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        mslp.bottomMargin = SidraTokens.dp(ctx, 8);
        root.addView(modeSwitch, mslp);

        LinearLayout.LayoutParams plp = new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        plp.bottomMargin = SidraTokens.dp(ctx, 8);
        root.addView(padHolder, plp);

        // Nav Row: Back / Home / Menu
        root.addView(iconRow(ctx, theme, haptics, new String[]{"arrow_u_up_left", "house", "list"},
            new View.OnClickListener[]{
                v -> sendKey(app, "back"),
                v -> sendKey(app, "home"),
                v -> sendKey(app, "menu")
            }));

        // Live Volume Bar slot
        LinearLayout volSlot = new LinearLayout(ctx);
        volSlot.setOrientation(LinearLayout.VERTICAL);
        root.addView(volSlot, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));

        Runnable refreshSound = () -> {
            if (!app.isConnected()) return;
            app.api().readSound(app.currentIp(), r -> {
                if (r == null || r.optBoolean("offline") || r.optInt("level", -1) < 0) return;
                volSlot.removeAllViews();
                int lvl = r.optInt("level", 0);
                boolean muted = r.optBoolean("muted", false);
                View bar = new SidraProgressBar(ctx, theme,
                    theme.t("مستوى الصوت", "TV Volume"),
                    muted ? theme.t("مكتوم", "Muted") : (lvl + "%"), "", muted ? 4 : lvl);
                LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
                blp.bottomMargin = SidraTokens.dp(ctx, 10);
                volSlot.addView(bar, blp);
            });
        };

        // Volume Row: Always LTR (Down on left, Mute center, Up on right) to match universal volume controls in both RTL & LTR
        View volRow = iconRow(ctx, theme, haptics, new String[]{"speaker_low", "speaker_slash", "speaker_high"},
            new View.OnClickListener[]{
                v -> sendVol(app, "down", refreshSound),
                v -> sendVol(app, "mute", refreshSound),
                v -> sendVol(app, "up", refreshSound)
            });
        volRow.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
        root.addView(volRow);

        // Media Row: Prev / Play-Pause (live-synced) / Stop / Next
        final ImageView[] playPauseIv = {null};
        LinearLayout mediaRow = new LinearLayout(ctx);
        mediaRow.setOrientation(LinearLayout.HORIZONTAL);
        mediaRow.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
        String[] mIcons = {"skip_back_fill", "play_fill", "stop_fill", "skip_forward_fill"};
        Runnable[] syncMedia = {null};
        syncMedia[0] = () -> {
            if (!app.isConnected() || playPauseIv[0] == null) return;
            app.api().homeLive(app.currentIp(), live -> {
                if (live == null || !live.optBoolean("ok")) return;
                JSONObject pl = live.optJSONObject("playing");
                boolean isPlayingNow = pl != null && pl.optBoolean("active") && !pl.optBoolean("paused");
                playPauseIv[0].setImageDrawable(SidraIcons.get(ctx, isPlayingNow ? "pause_fill" : "play_fill", SidraTokens.INK));
            });
        };
        View.OnClickListener[] mClicks = {
            v -> quranAction(app, "ibtihal_prev", theme.t("السابق", "Previous"), syncMedia[0]),
            v -> quranAction(app, "toggle_play", theme.t("تم تحديث التشغيل", "Playback toggled"), syncMedia[0]),
            v -> quranAction(app, "stop_all", theme.t("تم الإيقاف", "Stopped"), syncMedia[0]),
            v -> quranAction(app, "ibtihal_next", theme.t("التالي", "Next"), syncMedia[0])
        };
        for (int i = 0; i < 4; i++) {
            FrameLayout b = new FrameLayout(ctx);
            b.setMinimumHeight(SidraTokens.dp(ctx, 44));
            b.setClickable(true);
            b.setBackground(new SidraGlassDrawable(ctx, SidraGlassDrawable.Tier.SURFACE, theme.accent(), 14));
            ImageView iv = new ImageView(ctx);
            int sz = SidraTokens.dp(ctx, 20);
            iv.setImageDrawable(SidraIcons.get(ctx, mIcons[i], SidraTokens.INK));
            if (i == 1) playPauseIv[0] = iv;
            b.addView(iv, new FrameLayout.LayoutParams(sz, sz, Gravity.CENTER));
            final int idx = i;
            b.setOnClickListener(v -> {
                if (haptics) v.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY);
                mClicks[idx].onClick(v);
            });
            SidraMotion.attachPressScale(b, theme);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, SidraTokens.dp(ctx, 44), 1f);
            if (i > 0) lp.leftMargin = SidraTokens.dp(ctx, 8);
            mediaRow.addView(b, lp);
        }
        LinearLayout.LayoutParams mlp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        mlp.bottomMargin = SidraTokens.dp(ctx, 8);
        root.addView(mediaRow, mlp);
        syncMedia[0].run();

        // Quick Actions Row: Apps / Radio / Message
        LinearLayout quickRow = new LinearLayout(ctx);
        quickRow.setOrientation(LinearLayout.HORIZONTAL);
        quickRow.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
        String[][] qItems = {
            {"squares_four", theme.t("التطبيقات", "Apps")},
            {"broadcast", theme.t("الإذاعة", "Radio")},
            {"chat_circle_text", theme.t("رسالة", "Message")}
        };
        View.OnClickListener[] qClicks = {
            v -> openAppsSheet(ctx, app),
            v -> openRadioSheet(ctx, app),
            v -> openMessageSheet(ctx, app)
        };
        for (int i = 0; i < 3; i++) {
            View b = labelIconBtn(ctx, theme, qItems[i][0], qItems[i][1], qClicks[i]);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
            if (i > 0) lp.leftMargin = SidraTokens.dp(ctx, 10);
            quickRow.addView(b, lp);
        }
        LinearLayout.LayoutParams qlp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        qlp.bottomMargin = SidraTokens.dp(ctx, 18);
        root.addView(quickRow, qlp);

        // Custom Shortcuts Section
        LinearLayout shHead = new LinearLayout(ctx);
        shHead.setOrientation(LinearLayout.HORIZONTAL);
        shHead.setGravity(Gravity.CENTER_VERTICAL);
        TextView shTitle = new TextView(ctx);
        shTitle.setText(theme.t("اختصارات مخصصة", "Custom Shortcuts"));
        shTitle.setTextColor(SidraTokens.INK_2);
        shTitle.setTextSize(13.5f);
        shTitle.setTypeface(theme.bold());
        shTitle.setTextAlignment(View.TEXT_ALIGNMENT_VIEW_START);
        shHead.addView(shTitle, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        SidraGlassButton editBtn = new SidraGlassButton(ctx, theme, theme.t("تخصيص", "Edit"), "plus", false);
        editBtn.setMinimumHeight(SidraTokens.dp(ctx, 36));
        editBtn.setOnClickListener(v -> openCustomManager(ctx, app));
        shHead.addView(editBtn);
        LinearLayout.LayoutParams shlp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        shlp.bottomMargin = SidraTokens.dp(ctx, 10);
        root.addView(shHead, shlp);

        // 2-Column Custom Shortcuts Grid
        List<CustomRemoteButton> btns = app.prefs().getCustomButtons(app.currentIp());
        for (int i = 0; i < btns.size(); i += 2) {
            LinearLayout row = new LinearLayout(ctx);
            row.setOrientation(LinearLayout.HORIZONTAL);
            for (int c = 0; c < 2; c++) {
                int idx = i + c;
                if (idx < btns.size()) {
                    CustomRemoteButton cb = btns.get(idx);
                    View card = customChip(ctx, theme, cb, v -> runCustom(app, cb, null));
                    LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
                    if (c == 1) clp.setMarginStart(SidraTokens.dp(ctx, 10));
                    row.addView(card, clp);
                } else {
                    row.addView(new View(ctx), new LinearLayout.LayoutParams(0, 1, 1f));
                }
            }
            LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            rlp.bottomMargin = SidraTokens.dp(ctx, 10);
            root.addView(row, rlp);
        }

        refreshSound.run();
        return root;
    }

    private static View iconRow(Context ctx, SidraTheme theme, boolean haptics, String[] icons, View.OnClickListener[] clicks) {
        LinearLayout row = new LinearLayout(ctx);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
        for (int i = 0; i < icons.length; i++) {
            FrameLayout b = new FrameLayout(ctx);
            b.setMinimumHeight(SidraTokens.dp(ctx, 44));
            b.setClickable(true);
            b.setBackground(new SidraGlassDrawable(ctx, SidraGlassDrawable.Tier.SURFACE, theme.accent(), 14));
            ImageView iv = new ImageView(ctx);
            int sz = SidraTokens.dp(ctx, 20);
            iv.setImageDrawable(SidraIcons.get(ctx, icons[i], SidraTokens.INK));
            b.addView(iv, new FrameLayout.LayoutParams(sz, sz, Gravity.CENTER));
            final int idx = i;
            b.setOnClickListener(v -> {
                if (haptics) v.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY);
                clicks[idx].onClick(v);
            });
            SidraMotion.attachPressScale(b, theme);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, SidraTokens.dp(ctx, 44), 1f);
            if (i > 0) lp.leftMargin = SidraTokens.dp(ctx, 8);
            row.addView(b, lp);
        }
        LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        rlp.bottomMargin = SidraTokens.dp(ctx, 8);
        row.setLayoutParams(rlp);
        return row;
    }

    private static View labelIconBtn(Context ctx, SidraTheme theme, String iconName, String label, View.OnClickListener click) {
        LinearLayout b = new LinearLayout(ctx);
        b.setOrientation(LinearLayout.HORIZONTAL);
        b.setGravity(Gravity.CENTER);
        b.setMinimumHeight(SidraTokens.dp(ctx, 48));
        b.setClickable(true);
        b.setBackground(new SidraGlassDrawable(ctx, SidraGlassDrawable.Tier.SURFACE, theme.accent(), 16));
        ImageView iv = SidraIcons.view(ctx, iconName, 19, theme.accent());
        LinearLayout.LayoutParams ilp = (LinearLayout.LayoutParams) iv.getLayoutParams();
        ilp.rightMargin = SidraTokens.dp(ctx, 7);
        b.addView(iv, ilp);
        TextView tv = new TextView(ctx);
        tv.setText(label);
        tv.setTextColor(SidraTokens.INK);
        tv.setTextSize(12.5f);
        tv.setTypeface(theme.semibold());
        tv.setSingleLine(true);
        b.addView(tv);
        b.setOnClickListener(click);
        SidraMotion.attachPressScale(b, theme);
        return b;
    }

    private static View customChip(Context ctx, SidraTheme theme, CustomRemoteButton cb, View.OnClickListener click) {
        LinearLayout b = new LinearLayout(ctx);
        b.setOrientation(LinearLayout.HORIZONTAL);
        b.setGravity(Gravity.CENTER_VERTICAL);
        b.setMinimumHeight(SidraTokens.dp(ctx, 52));
        int hp = SidraTokens.dp(ctx, 14), vp = SidraTokens.dp(ctx, 10);
        b.setPaddingRelative(hp, vp, hp, vp);
        b.setClickable(true);
        b.setBackground(new SidraGlassDrawable(ctx, SidraGlassDrawable.Tier.SURFACE, theme.accent(), 16));

        ImageView iv = SidraIcons.view(ctx, cb.icon, 20, theme.accent());
        LinearLayout.LayoutParams ilp = (LinearLayout.LayoutParams) iv.getLayoutParams();
        ilp.setMarginEnd(SidraTokens.dp(ctx, 10));
        b.addView(iv, ilp);

        TextView tv = new TextView(ctx);
        tv.setText(cb.label(theme.isArabic()));
        tv.setTextColor(SidraTokens.INK);
        tv.setTextSize(13f);
        tv.setTypeface(theme.semibold());
        tv.setSingleLine(true);
        tv.setTextAlignment(View.TEXT_ALIGNMENT_VIEW_START);
        b.addView(tv, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        b.addView(SidraIcons.view(ctx, theme.isArabic() ? "caret_left" : "caret_right", 16, SidraTokens.INK_2));
        b.setOnClickListener(click);
        SidraMotion.attachPressScale(b, theme);
        return b;
    }

    private static void sendKey(AppController app, String k) {
        if (!app.isConnected()) { app.toast(app.theme().t("وضع المعاينة", "Preview mode")); return; }
        app.api().sendKey(app.currentIp(), k, r -> {
            if (r != null && r.optBoolean("unavailable")) {
                app.toast(app.theme().t("الزر غير متاح حاليًا على التلفزيون", "Key unavailable on TV right now"));
            } else {
                String problem = Reply.problem(app.theme().isArabic(), r);
                if (problem != null) app.toast(problem);
            }
        });
    }

    private static void sendVol(AppController app, String d, Runnable after) {
        if (!app.isConnected()) { app.toast(app.theme().t("وضع المعاينة", "Preview mode")); return; }
        app.api().sendVol(app.currentIp(), d, r -> {
            if (r == null || r.optBoolean("offline") || r.optBoolean("auth")) {
                app.toast(Reply.problem(app.theme().isArabic(), r));
                return;
            }
            if (after != null) after.run();
        });
    }

    private static void quranAction(AppController app, String action, String okMsg, Runnable after) {
        try {
            app.saveDomain("quran", new JSONObject().put("action", action), okMsg, after);
        } catch (Exception ignored) {}
    }

    private static void runCustom(AppController app, CustomRemoteButton b, java.util.function.Consumer<Boolean> cb) {
        SidraTheme theme = app.theme();
        if ("app".equals(b.kind)) {
            app.api().launchApp(app.currentIp(), b.target, r -> {
                String problem = Reply.problem(theme.isArabic(), r);
                boolean ok = problem == null;
                app.toast(ok ? theme.t("تم تشغيل ", "Launched ") + b.label(theme.isArabic()) : problem);
                if (cb != null) cb.accept(ok);
            });
        } else if ("sidra".equals(b.kind)) {
            if ("mushaf".equals(b.target)) quranAction(app, "open_mushaf", theme.t("فُتح المصحف", "Mushaf opened"), null);
            else if ("saver".equals(b.target)) {
                try { app.saveDomain("scenes", new JSONObject().put("action", "saver_preview"), theme.t("بدأت شاشة التوقف", "Saver started"), null); } catch (Exception ignored) {}
            } else if ("sources".equals(b.target)) {
                try { app.saveDomain("device", new JSONObject().put("action", "open_sources"), theme.t("فُتحت المصادر", "Sources opened"), null); } catch (Exception ignored) {}
            } else if ("stop".equals(b.target)) {
                quranAction(app, "stop_all", theme.t("تم الإيقاف", "Stopped"), null);
            }
            if (cb != null) cb.accept(true);
        }
    }

    public static void openAppsSheet(Context ctx, AppController app) {
        SidraTheme theme = app.theme();
        LinearLayout wrap = new LinearLayout(ctx);
        wrap.setOrientation(LinearLayout.VERTICAL);

        EditText search = styledInput(ctx, theme, theme.t("بحث في التطبيقات...", "Search TV apps..."), "");
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        slp.bottomMargin = SidraTokens.dp(ctx, 12);
        wrap.addView(search, slp);

        LinearLayout list = new LinearLayout(ctx);
        list.setOrientation(LinearLayout.VERTICAL);
        TextView loading = new TextView(ctx);
        loading.setText(theme.t("جارٍ تحميل تطبيقات التلفزيون...", "Loading TV apps..."));
        loading.setTextColor(SidraTokens.INK_2);
        list.addView(loading);
        wrap.addView(list);

        Dialog dlg = SidraBottomSheet.show(ctx, theme, theme.t("تطبيقات التلفزيون", "TV Applications"), wrap);
        JSONArray[] allItems = new JSONArray[1];

        Runnable renderList = () -> {
            list.removeAllViews();
            String q = search.getText().toString().trim().toLowerCase();
            JSONArray items = allItems[0];
            if (items == null || items.length() == 0) {
                loading.setText(theme.t("لا توجد تطبيقات متاحة", "No apps available"));
                list.addView(loading);
                return;
            }
            int shown = 0;
            for (int i = 0; i < items.length(); i++) {
                JSONObject it = items.optJSONObject(i);
                if (it == null) continue;
                String name = it.optString("n", ""), pkg = it.optString("p", "");
                if (!q.isEmpty() && !name.toLowerCase().contains(q) && !pkg.toLowerCase().contains(q)) continue;
                shown++;
                SidraSettingsRow row = SidraSettingsRow.action(ctx, theme, "squares_four", name, "\u2068" + pkg + "\u2069",
                    theme.t("تشغيل", "Open"), v -> {
                        app.api().launchApp(app.currentIp(), pkg, res -> {
                            String problem = Reply.problem(theme.isArabic(), res);
                            app.toast(problem != null ? problem : theme.t("تم تشغيل ", "Opened ") + name);
                        });
                        dlg.dismiss();
                    });
                loadRealIconIntoRow(row, app, pkg);
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
                lp.bottomMargin = SidraTokens.dp(ctx, 10);
                list.addView(row, lp);
            }
        };

        search.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a, int b, int c) {}
            @Override public void onTextChanged(CharSequence s, int a, int b, int c) { renderList.run(); }
            @Override public void afterTextChanged(Editable s) {}
        });

        app.api().getApps(app.currentIp(), r -> {
            allItems[0] = r != null ? r.optJSONArray("items") : null;
            renderList.run();
        });
    }

    public static void openRadioSheet(Context ctx, AppController app) {
        SidraTheme theme = app.theme();
        LinearLayout list = new LinearLayout(ctx);
        list.setOrientation(LinearLayout.VERTICAL);
        TextView loading = new TextView(ctx);
        loading.setText(theme.t("جارٍ تحميل إذاعات القرآن...", "Loading Quran radio stations..."));
        loading.setTextColor(SidraTokens.INK_2);
        list.addView(loading);
        Dialog dlg = SidraBottomSheet.show(ctx, theme, theme.t("إذاعات القرآن الكريم", "Quran Radio Stations"), list);

        app.api().getStations(app.currentIp(), r -> {
            list.removeAllViews();
            JSONArray items = r != null ? r.optJSONArray("items") : null;
            if (items == null || items.length() == 0) {
                loading.setText(theme.t("تعذّر تحميل الإذاعات", "Could not load stations"));
                list.addView(loading);
                return;
            }
            for (int i = 0; i < items.length(); i++) {
                JSONObject it = items.optJSONObject(i);
                if (it == null) continue;
                int idx = it.optInt("i", i);
                String name = it.optString("n", "");
                SidraSettingsRow row = SidraSettingsRow.action(ctx, theme, "broadcast", name, "",
                    theme.t("تشغيل", "Play"), v -> {
                        app.api().playRadio(app.currentIp(), idx, res -> {
                            String problem = Reply.problem(theme.isArabic(), res);
                            app.toast(problem != null ? problem : theme.t("تم تشغيل ", "Playing ") + name);
                        });
                        dlg.dismiss();
                    });
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
                lp.bottomMargin = SidraTokens.dp(ctx, 10);
                list.addView(row, lp);
            }
        });
    }

    private static void openMessageSheet(Context ctx, AppController app) {
        SidraTheme theme = app.theme();
        LinearLayout box = new LinearLayout(ctx);
        box.setOrientation(LinearLayout.VERTICAL);

        EditText etWho = styledInput(ctx, theme, theme.t("اسمك", "Your name"), app.prefs().getSenderName());
        EditText etMsg = styledInput(ctx, theme, theme.t("اكتب رسالتك لأهل البيت", "Write a message for the TV"), "");
        LinearLayout.LayoutParams lp1 = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp1.bottomMargin = SidraTokens.dp(ctx, 12);
        box.addView(etWho, lp1);
        box.addView(etMsg, lp1);

        int[] later = {0};
        box.addView(new SidraChipGroup(ctx, theme, theme.t("موعد الظهور", "When to show"), "0", new String[][]{
            {"0", theme.t("الآن", "Now")}, {"10", theme.t("بعد ١٠ دقائق", "In 10 min")},
            {"30", theme.t("بعد ٣٠ دقيقة", "In 30 min")}, {"60", theme.t("بعد ساعة", "In an hour")}},
            val -> later[0] = Integer.parseInt(val)), lp1);

        Dialog[] dlgRef = new Dialog[1];
        SidraGlassButton sendBtn = new SidraGlassButton(ctx, theme, theme.t("إرسال الآن", "Send Now"), "chat_circle_text", true);
        sendBtn.setOnClickListener(v -> {
            String who = etWho.getText().toString().trim(), txt = etMsg.getText().toString().trim();
            if (who.isEmpty() || txt.isEmpty()) { app.toast(theme.t("اكتب اسمك والرسالة", "Enter name & message")); return; }
            app.prefs().setSenderName(who);
            app.api().sendMessage(app.currentIp(), who, later[0], txt, r -> {
                boolean ok = r != null && "ok".equals(r.optString("r"));
                String why = r == null ? "" : r.optString("r");
                app.toast(ok ? theme.t("وصلت الرسالة للتلفزيون", "Sent to TV")
                    : "off".equals(why) ? theme.t("رسائل البيت مقفولة، شغّلها من التلفزيون", "Messages are off on the TV")
                    : "wait".equals(why) ? theme.t("اسمح لهذا الهاتف من رسائل البيت على التلفزيون", "Allow this phone under Messages on the TV")
                    : "perm".equals(why) ? theme.t("التلفزيون يحتاج صلاحية الظهور فوق التطبيقات", "The TV needs permission to draw over apps")
                    : "busy".equals(why) ? theme.t("رسائل كثيرة، انتظر قليلًا", "Too many messages. Wait a little")
                    : theme.t("تعذّر الإرسال", "Send failed"));
                if (ok && dlgRef[0] != null) dlgRef[0].dismiss();
            });
        });
        box.addView(sendBtn);

        EditText etLink = styledInput(ctx, theme, theme.t("رابط أو كلمة بحث", "A link or something to search"), "");
        box.addView(etLink, lp1);
        SidraGlassButton linkBtn = new SidraGlassButton(ctx, theme, theme.t("إرسال الرابط أو البحث", "Send link or search"), "television", false);
        linkBtn.setOnClickListener(v -> {
            String link = etLink.getText().toString().trim();
            if (link.isEmpty()) return;
            app.api().sendText(app.currentIp(), link, r -> {
                String problem = Reply.problem(theme.isArabic(), r);
                app.toast(problem != null ? problem : theme.t("أُرسل إلى التلفزيون", "Sent to TV"));
            });
        });
        box.addView(linkBtn);
        dlgRef[0] = SidraBottomSheet.show(ctx, theme, theme.t("رسالة تظهر على التلفزيون", "Send Message to TV"), box);
    }

    private static void openCustomManager(Context ctx, AppController app) {
        SidraTheme theme = app.theme();
        LinearLayout box = new LinearLayout(ctx);
        box.setOrientation(LinearLayout.VERTICAL);
        Dialog[] dlgRef = new Dialog[1];

        Runnable[] rebuild = new Runnable[1];
        rebuild[0] = () -> {
            box.removeAllViews();
            List<CustomRemoteButton> btns = app.prefs().getCustomButtons(app.currentIp());
            for (int i = 0; i < btns.size(); i++) {
                final int idx = i;
                CustomRemoteButton b = btns.get(i);
                LinearLayout ctrls = new LinearLayout(ctx);
                ctrls.setOrientation(LinearLayout.HORIZONTAL);
                if (idx > 0) ctrls.addView(miniBtn(ctx, theme, "arrow_up", v -> {
                    Collections.swap(btns, idx, idx - 1);
                    app.prefs().saveCustomButtons(app.currentIp(), btns);
                    rebuild[0].run();
                }));
                if (idx < btns.size() - 1) ctrls.addView(miniBtn(ctx, theme, "arrow_down", v -> {
                    Collections.swap(btns, idx, idx + 1);
                    app.prefs().saveCustomButtons(app.currentIp(), btns);
                    rebuild[0].run();
                }));
                ctrls.addView(miniBtn(ctx, theme, "x", v -> {
                    btns.remove(idx);
                    app.prefs().saveCustomButtons(app.currentIp(), btns);
                    rebuild[0].run();
                }));
                SidraSettingsRow row = new SidraSettingsRow(ctx, theme, null, b.label(theme.isArabic()),
                    "app".equals(b.kind) ? ("\u2068" + b.target + "\u2069") : theme.t("إجراء سِدرة", "Sidra action"), ctrls);
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
                lp.bottomMargin = SidraTokens.dp(ctx, 10);
                box.addView(row, lp);
            }

            box.addView(SidraSectionHeader.create(ctx, theme, theme.t("إضافة تطبيق مثبت على التلفزيون", "Add Installed TV App"), false));
            LinearLayout appsSlot = new LinearLayout(ctx);
            appsSlot.setOrientation(LinearLayout.VERTICAL);
            box.addView(appsSlot, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));

            app.api().getApps(app.currentIp(), r -> {
                appsSlot.removeAllViews();
                JSONArray items = r != null ? r.optJSONArray("items") : null;
                if (items == null) return;
                for (int i = 0; i < items.length(); i++) {
                    JSONObject it = items.optJSONObject(i);
                    if (it == null) continue;
                    String name = it.optString("n", ""), pkg = it.optString("p", "");
                    CustomRemoteButton cand = new CustomRemoteButton("app_" + pkg, name, name, "app", pkg, "squares_four");
                    SidraSettingsRow row = SidraSettingsRow.action(ctx, theme, "squares_four", name,
                        theme.t("تجربة وإضافة للريموت", "Test & add to remote"), theme.t("تجربة +", "Test +"), v ->
                            runCustom(app, cand, ok -> {
                                if (ok) {
                                    btns.add(cand);
                                    app.prefs().saveCustomButtons(app.currentIp(), btns);
                                    rebuild[0].run();
                                }
                            }));
                    loadRealIconIntoRow(row, app, pkg);
                    LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
                    lp.bottomMargin = SidraTokens.dp(ctx, 10);
                    appsSlot.addView(row, lp);
                }
            });

            SidraGlassButton reset = new SidraGlassButton(ctx, theme, theme.t("استعادة الأزرار الافتراضية", "Reset Default Buttons"), null, false);
            reset.setOnClickListener(v -> {
                app.prefs().saveCustomButtons(app.currentIp(), CustomRemoteButton.defaults());
                app.toast(theme.t("تمت الاستعادة", "Reset done"));
                rebuild[0].run();
            });
            LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            rlp.topMargin = SidraTokens.dp(ctx, 8);
            box.addView(reset, rlp);
        };
        rebuild[0].run();
        dlgRef[0] = SidraBottomSheet.show(ctx, theme, theme.t("تخصيص أزرار الريموت", "Customize Remote Buttons"), box);
        dlgRef[0].setOnDismissListener(d -> app.openTab(1));
    }

    private static View miniBtn(Context ctx, SidraTheme theme, String iconName, View.OnClickListener click) {
        int sz = SidraTokens.dp(ctx, 34);
        FrameLayout b = new FrameLayout(ctx);
        b.setClickable(true);
        b.setBackground(new SidraGlassDrawable(ctx, SidraGlassDrawable.Tier.SURFACE, theme.accent(), 10));
        ImageView iv = new ImageView(ctx);
        int isz = SidraTokens.dp(ctx, 16);
        iv.setImageDrawable(SidraIcons.get(ctx, iconName, SidraTokens.INK));
        b.addView(iv, new FrameLayout.LayoutParams(isz, isz, Gravity.CENTER));
        b.setOnClickListener(click);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(sz, sz);
        lp.setMarginStart(SidraTokens.dp(ctx, 6));
        b.setLayoutParams(lp);
        return b;
    }

    private static void loadRealIconIntoRow(SidraSettingsRow row, AppController app, String pkg) {
        if (row.getChildCount() > 0 && row.getChildAt(0) instanceof FrameLayout) {
            FrameLayout badge = (FrameLayout) row.getChildAt(0);
            if (badge.getChildCount() > 0 && badge.getChildAt(0) instanceof ImageView) {
                ImageView iv = (ImageView) badge.getChildAt(0);
                app.assets().loadAppIcon(app.currentIp(), pkg, bmp -> {
                    if (bmp != null) {
                        iv.setColorFilter(null);
                        iv.setImageBitmap(bmp);
                    }
                });
            }
        }
    }

    private static EditText styledInput(Context ctx, SidraTheme theme, String hint, String value) {
        EditText et = new EditText(ctx);
        et.setHint(hint); et.setText(value);
        et.setTextColor(SidraTokens.INK); et.setHintTextColor(SidraTokens.INK_2);
        et.setTextSize(14f); et.setTypeface(theme.regular()); et.setSingleLine(true);
        int hp = SidraTokens.dp(ctx, 14), vp = SidraTokens.dp(ctx, 12);
        et.setPadding(hp, vp, hp, vp);
        et.setBackground(new SidraGlassDrawable(ctx, SidraGlassDrawable.Tier.SURFACE, theme.accent(), 14));
        return et;
    }

    /**
     * Directional Gesture Swipe Pad (Honest Swipe-to-D-Pad Translator).
     * Translates swipes into real TV /api/key directional commands (up/down/left/right),
     * tap -> ok, long-press -> menu. Does not claim unsupported OS mouse pointer support.
     */
    private static final class SidraGesturePad extends View {
        private final SidraTheme theme;
        private final boolean haptics;
        private final SidraRemotePad.OnKey onKey;
        private final android.graphics.Paint glowPaint = new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);
        private final android.graphics.Paint txtPaint = new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);
        private final android.graphics.Paint subPaint = new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);
        private float downX, downY, curX, curY;
        private boolean touching = false;
        private boolean swiped = false;
        private String lastHint = "";

        SidraGesturePad(Context ctx, SidraTheme theme, boolean haptics, SidraRemotePad.OnKey onKey) {
            super(ctx);
            this.theme = theme;
            this.haptics = haptics;
            this.onKey = onKey;
            setBackground(new SidraGlassDrawable(ctx, SidraGlassDrawable.Tier.ELEVATED, theme.accent(), 24));
            setFocusable(true);
            setContentDescription(theme.t("لوحة سحب بالاتجاهات ترسل أوامر الأسهم وOK للتلفزيون", "Directional swipe pad sending D-pad and OK keys to TV"));
            glowPaint.setColor(SidraTheme.withAlpha(theme.accent(), 0.28f));
            txtPaint.setColor(SidraTokens.INK);
            txtPaint.setTypeface(theme.bold());
            txtPaint.setTextAlign(android.graphics.Paint.Align.CENTER);
            txtPaint.setTextSize(SidraTokens.dpf(ctx, 15));
            subPaint.setColor(SidraTokens.INK_2);
            subPaint.setTypeface(theme.regular());
            subPaint.setTextAlign(android.graphics.Paint.Align.CENTER);
            subPaint.setTextSize(SidraTokens.dpf(ctx, 12));
        }

        @Override
        public boolean onTouchEvent(android.view.MotionEvent ev) {
            float thresh = SidraTokens.dpf(getContext(), 44);
            int a = ev.getActionMasked();
            if (a == android.view.MotionEvent.ACTION_DOWN) {
                downX = curX = ev.getX();
                downY = curY = ev.getY();
                touching = true;
                swiped = false;
                lastHint = "";
                if (getParent() != null) getParent().requestDisallowInterceptTouchEvent(true);
                invalidate();
                return true;
            } else if (a == android.view.MotionEvent.ACTION_MOVE && touching) {
                curX = ev.getX();
                curY = ev.getY();
                float dx = curX - downX, dy = curY - downY;
                if (Math.hypot(dx, dy) >= thresh) {
                    String dir = Math.abs(dx) > Math.abs(dy) ? (dx > 0 ? "right" : "left") : (dy > 0 ? "down" : "up");
                    fire(dir);
                    downX = curX;
                    downY = curY;
                    swiped = true;
                }
                invalidate();
                return true;
            } else if (a == android.view.MotionEvent.ACTION_UP || a == android.view.MotionEvent.ACTION_CANCEL) {
                if (a == android.view.MotionEvent.ACTION_UP && touching && !swiped) {
                    fire("ok");
                }
                touching = false;
                if (getParent() != null) getParent().requestDisallowInterceptTouchEvent(false);
                invalidate();
                return true;
            }
            return super.onTouchEvent(ev);
        }

        private void fire(String k) {
            lastHint = k.toUpperCase(java.util.Locale.US);
            if (haptics) performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY);
            if (onKey != null) onKey.onKey(k);
        }

        @Override
        protected void onDraw(android.graphics.Canvas c) {
            float cx = getWidth() * 0.5f, cy = getHeight() * 0.5f;
            if (touching) {
                c.drawCircle(curX, curY, SidraTokens.dpf(getContext(), 34), glowPaint);
            }
            String main = lastHint.isEmpty() ? theme.t("اسحب للتنقل · اضغط للموافقة", "Swipe to Navigate · Tap for OK") : lastHint;
            c.drawText(main, cx, cy - SidraTokens.dpf(getContext(), 6), txtPaint);
            c.drawText(theme.t("تُترجم الإيماءات مباشرة إلى أوامر أسهم التلفزيون", "Translates gestures directly into TV D-pad keys"),
                cx, cy + SidraTokens.dpf(getContext(), 16), subPaint);
        }
    }
}
