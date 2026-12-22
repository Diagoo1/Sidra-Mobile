package com.sidra.mobile.features.addons;

import android.content.Context;
import android.view.View;
import android.widget.LinearLayout;
import com.sidra.mobile.app.AppController;
import com.sidra.mobile.designsystem.SidraPageHeader;
import com.sidra.mobile.designsystem.SidraSectionHeader;
import com.sidra.mobile.designsystem.controls.SidraChipGroup;
import com.sidra.mobile.designsystem.controls.SidraSettingsRow;
import com.sidra.mobile.designsystem.theme.SidraTheme;
import com.sidra.mobile.designsystem.tokens.SidraTokens;
import com.sidra.mobile.features.home.OfflineCard;
import java.util.HashMap;
import java.util.Map;
import org.json.JSONArray;
import org.json.JSONObject;

public final class AddonsScreen {
    public static View create(Context ctx, AppController app) {
        SidraTheme theme = app.theme();
        LinearLayout root = new LinearLayout(ctx);
        root.setOrientation(LinearLayout.VERTICAL);

        addSpaced(ctx, root, new SidraPageHeader(ctx, theme, theme.t("إضافات سِدرة", "Sidra Add-ons"), v -> app.closeSub()), 18);
        LinearLayout box = new LinearLayout(ctx);
        box.setOrientation(LinearLayout.VERTICAL);
        root.addView(box, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));

        app.fetchDomain("device", d -> {
            box.removeAllViews();
            if (d == null || d.optBoolean("offline") || d.optBoolean("auth")) {
                box.addView(OfflineCard.create(ctx, app, d != null && d.optBoolean("auth")));
                return;
            }
            Map<String, JSONObject> byId = new HashMap<>();
            JSONArray arr = d.optJSONArray("addons");
            if (arr != null) {
                for (int i = 0; i < arr.length(); i++) {
                    JSONObject ad = arr.optJSONObject(i);
                    if (ad != null) byId.put(ad.optString("id", ""), ad);
                }
            }

            Object[][] groups = {
                {theme.t("القرآن والذكر", "Quran & Dhikr"), new String[][]{
                    {"quran", "book_open_text", theme.t("قراء وتلاوات أونلاين وعلى الجهاز", "Reciters & surahs online or offline")},
                    {"ibtihal", "waveform", theme.t("مكتبة الابتهالات والمشغّل", "Sheikhs audio library & player")},
                    {"adhkar", "mosque", theme.t("أذكار الصباح والمساء وحديث اليوم", "Morning/evening adhkar & hadith")},
                    {"husn", "speaker_high", theme.t("أذكار صوتية من حصن المسلم", "Spoken adhkar from Hisn al-Muslim")},
                    {"adhan", "broadcast", theme.t("اختيار أصوات المؤذنين", "Choose muezzin voices")},
                    {"ramadan", "moon_stars", theme.t("إمساكية الشهر والعد التنازلي", "Ramadan timetable & countdown")}
                }},
                {theme.t("العائلة والمنزل", "Family & Home"), new String[][]{
                    {"khatma", "users_three", theme.t("توزيع أجزاء الختمة على أهل البيت", "Share 30 juz with family")},
                    {"majlis", "users_three", theme.t("جلسة قراءة وذكر وقصص ومسابقات", "Family reading, stories & quiz")},
                    {"kids", "sparkle", theme.t("تحفيظ جزء عمّ بالتكرار للأطفال", "Kids Juz Amma memorising")},
                    {"messages", "chat_circle_text", theme.t("عرض رسائل الموبايل على التلفزيون", "Show phone messages on TV")}
                }},
                {theme.t("المظهر والأدوات", "Look & Tools"), new String[][]{
                    {"live", "image", theme.t("خلفيات ومشاهد متحركة للرئيسية", "Animated scenes behind home")},
                    {"storage", "hard_drives", theme.t("مراقبة المساحة وتنظيف الملفات", "Check storage & clean files")},
                    {"phone", "remote", theme.t("إرسال الروابط والتحكم من الهاتف", "Send links & remote from phone")}
                }}
            };

            for (int gIdx = 0; gIdx < groups.length; gIdx++) {
                String title = (String) groups[gIdx][0];
                String[][] items = (String[][]) groups[gIdx][1];
                box.addView(SidraSectionHeader.create(ctx, theme, title, gIdx == 0));
                for (String[] it : items) {
                    JSONObject ad = byId.get(it[0]);
                    if (ad == null) continue;
                    String id = ad.optString("id", it[0]);
                    addSpaced(ctx, box, SidraSettingsRow.toggle(ctx, theme, it[1],
                        theme.t(ad.optString("ar", id), ad.optString("en", id)), it[2], ad.optBoolean("on"),
                        v -> saveKV(app, "addon_toggle", id)), 8);

                    if (ad.optBoolean("on")) {
                        addSpaced(ctx, box, SidraSettingsRow.action(ctx, theme, "television",
                            theme.t("فتح على التلفزيون", "Open on the TV"), "", theme.t("فتح", "Open"),
                            v -> saveKV(app, "addon_open", id)), 6);
                        addSpaced(ctx, box, SidraSettingsRow.toggle(ctx, theme, null,
                            theme.t("اختصار في مركز التحكم", "Shortcut in the control centre"), theme.t("اختصاران على الأكثر", "Two at most"),
                            ad.optBoolean("cc"), v -> {
                                int used = 0;
                                for (JSONObject other : byId.values()) if (other.optBoolean("cc")) used++;
                                if (!ad.optBoolean("cc") && used >= 2)   // the TV keeps two: say so rather than "saved"
                                    app.toast(theme.t("يوجد اختصاران بالفعل — أزل أحدهما أولًا", "Two shortcuts already — remove one first"));
                                else saveKV(app, "addon_cc", id);
                            }), 8);
                    }

                    // Dedicated inline management for rich add-ons
                    if ("kids".equals(id) && ad.optBoolean("on")) {
                        addSpaced(ctx, box, new SidraChipGroup(ctx, theme, theme.t("تكرار الآية في تحفيظ الأطفال", "Kids Ayah Repeat Count"),
                            d.optString("kids_repeat", "3"),
                            new String[][]{{"3", theme.t("٣ مرات", "3x")}, {"5", theme.t("٥ مرات", "5x")}, {"7", theme.t("٧ مرات", "7x")}},
                            val -> saveKV(app, "kids_repeat", val)), 12);
                        addSpaced(ctx, box, new SidraChipGroup(ctx, theme, theme.t("شيخ التحفيظ", "Memorising reciter"),
                            d.optString("kids_sheikh", "ar.husary"), new String[][]{
                                {"ar.husary", theme.t("الحصري", "Al-Husary")}, {"ar.minshawi", theme.t("المنشاوي", "Al-Minshawi")},
                                {"ar.abdulbasitmurattal", theme.t("عبد الباسط", "Abdul Basit")}, {"ar.alafasy", theme.t("العفاسي", "Al-Afasy")},
                                {"ar.abdurrahmaansudais", theme.t("السديس", "As-Sudais")}, {"ar.mahermuaiqly", theme.t("المعيقلي", "Al-Muaiqly")},
                                {"ar.hudhaify", theme.t("الحذيفي", "Al-Hudhaify")}, {"ar.muhammadayyoub", theme.t("محمد أيوب", "Muhammad Ayyub")}},
                            val -> saveKV(app, "kids_sheikh", val)), 12);
                    } else if ("messages".equals(id) && ad.optBoolean("on")) {
                        addSpaced(ctx, box, SidraSettingsRow.toggle(ctx, theme, null, theme.t("استقبال رسائل البيت على التلفزيون", "Accept Household Messages"), "",
                            d.optBoolean("messages"), v -> saveKV(app, "messages", !d.optBoolean("messages"))), 8);
                        addSpaced(ctx, box, SidraSettingsRow.toggle(ctx, theme, null, theme.t("استقبال الروابط والبحث من الهاتف", "Accept Links & Search from Phone"), "",
                            d.optBoolean("send"), v -> saveKV(app, "send", !d.optBoolean("send"))), 12);
                    } else if ("khatma".equals(id) || "quran".equals(id) || "ibtihal".equals(id)) {
                        addSpaced(ctx, box, SidraSettingsRow.action(ctx, theme, "sliders_horizontal",
                            theme.t("إدارة ", "Manage ") + theme.t(ad.optString("ar", id), ad.optString("en", id)),
                            theme.t("فتح المكتبة والإعدادات التفصيلية", "Open library & detailed controls"), null,
                            v -> app.openTab(2)), 12);
                    } else if ("ramadan".equals(id) || "adhan".equals(id) || "adhkar".equals(id)) {
                        addSpaced(ctx, box, SidraSettingsRow.action(ctx, theme, "sliders_horizontal",
                            theme.t("إدارة ", "Manage ") + theme.t(ad.optString("ar", id), ad.optString("en", id)),
                            theme.t("فتح إعدادات الصلاة والأذكار ورمضان", "Open prayer, adhkar & Ramadan settings"), null,
                            v -> app.openSub("prayer_cfg")), 12);
                    } else if ("storage".equals(id)) {
                        addSpaced(ctx, box, SidraSettingsRow.action(ctx, theme, "sliders_horizontal",
                            theme.t("إدارة المساحة والنسخ الاحتياطي", "Manage Storage & Backup"),
                            theme.t("عرض المساحة الحرة وأدوات التنظيف", "View free space & cleanup"), null,
                            v -> app.openSub("set_device")), 12);
                    }
                }
            }
        });
        return root;
    }

    private static void saveKV(AppController app, String k, Object v) {
        try { app.saveDomain("device", new JSONObject().put(k, v), null, null); } catch (Exception ignored) {}
    }

    private static void addSpaced(Context ctx, LinearLayout parent, View child, int bottomDp) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = SidraTokens.dp(ctx, bottomDp);
        parent.addView(child, lp);
    }
}
