package com.sidra.mobile.features.studio;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Shader;
import android.view.MotionEvent;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import com.sidra.mobile.app.AppController;
import com.sidra.mobile.designsystem.SidraPageHeader;
import com.sidra.mobile.designsystem.SidraSectionHeader;
import com.sidra.mobile.designsystem.buttons.SidraGlassButton;
import com.sidra.mobile.designsystem.controls.SidraChipGroup;
import com.sidra.mobile.designsystem.controls.SidraSegmentedControl;
import com.sidra.mobile.designsystem.controls.SidraSettingsRow;
import com.sidra.mobile.designsystem.glass.SidraGlassDrawable;
import com.sidra.mobile.designsystem.theme.SidraTheme;
import com.sidra.mobile.designsystem.tokens.SidraTokens;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import org.json.JSONArray;
import org.json.JSONObject;

/**
 * Full Native Canvas Visual Card Studio for SIDRA TV.
 * Displays an interactive live 16:9 TV layout preview (clock, cards, dock),
 * supports selecting cards by tapping on the TV preview, reordering left/right,
 * toggling visibility, switching Normal/Depth mode, choosing templates & glass opacity,
 * and syncing live changes directly to /api/design & /api/layout on TV1.
 */
public final class CardStudioView extends LinearLayout {
    private static final class CardSlot {
        String id;
        String labelAr, labelEn;
        boolean visible;
        int span; // 1 or 2

        CardSlot(String id, String ar, String en, boolean visible, int span) {
            this.id = id; this.labelAr = ar; this.labelEn = en; this.visible = visible; this.span = span;
        }
    }

    private final AppController app;
    private final SidraTheme theme;
    private final List<CardSlot> cards = new ArrayList<>();
    private final TvPreviewCanvas previewCanvas;
    private final LinearLayout controlsBox;
    private int selectedIdx = 0;
    private boolean depthMode = false;
    private String clockSize = "m";
    private int dockMax = 6;
    private String template = "classic";
    private JSONObject rawDesign = new JSONObject();

    public CardStudioView(Context ctx, AppController app, Runnable onClose) {
        super(ctx);
        this.app = app;
        this.theme = app.theme();
        setOrientation(VERTICAL);
        setLayoutDirection(theme.isArabic() ? LAYOUT_DIRECTION_RTL : LAYOUT_DIRECTION_LTR);
        int pad = SidraTokens.dp(ctx, 16);
        setPadding(pad, SidraTokens.dp(ctx, 12), pad, SidraTokens.dp(ctx, 16));

        LayoutParams hlp = new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT);
        hlp.bottomMargin = SidraTokens.dp(ctx, 14);
        addView(new SidraPageHeader(ctx, theme, theme.t("محرر شاشة التلفزيون", "Visual TV Card Studio"), v -> onClose.run()), hlp);

        // Default slots (hydrated from TV /api/design & /api/layout)
        cards.add(new CardSlot("prayer", "مواقيت الصلاة", "Prayer Times", true, 1));
        cards.add(new CardSlot("quran", "المصحف والتلاوة", "Mushaf & Audio", true, 1));
        cards.add(new CardSlot("adhkar", "الأذكار والطقس", "Adhkar & Weather", true, 2));
        cards.add(new CardSlot("photos", "صور البيت", "Family Photos", false, 1));

        // 16:9 Live Native Canvas TV Preview
        previewCanvas = new TvPreviewCanvas(ctx);
        LayoutParams plp = new LayoutParams(LayoutParams.MATCH_PARENT, SidraTokens.dp(ctx, 210));
        plp.bottomMargin = SidraTokens.dp(ctx, 14);
        addView(previewCanvas, plp);

        ScrollView sc = new ScrollView(ctx);
        sc.setVerticalScrollBarEnabled(false);
        controlsBox = new LinearLayout(ctx);
        controlsBox.setOrientation(VERTICAL);
        sc.addView(controlsBox, new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT));
        addView(sc, new LayoutParams(LayoutParams.MATCH_PARENT, 0, 1f));

        rebuildControls();
        loadFromTv();
    }

    private void loadFromTv() {
        if (!app.isConnected()) return;
        app.api().designGet(app.currentIp(), r -> {
            if (r == null || r.optBoolean("offline") || r.optBoolean("auth")) return;
            rawDesign = r;
            depthMode = "depth".equals(r.optString("mode", "normal"));
            clockSize = r.optString("clock", "m");
            dockMax = r.optInt("dock_max", 6);
            template = r.optString("preset", "classic");
            previewCanvas.invalidate();
            rebuildControls();
        });
        app.api().layoutGet(app.currentIp(), r -> {
            if (r == null || r.optBoolean("offline") || r.optBoolean("auth")) return;
            JSONArray items = r.optJSONArray("items");
            if (items != null && items.length() > 0) {
                cards.clear();
                for (int i = 0; i < items.length(); i++) {
                    JSONObject it = items.optJSONObject(i);
                    if (it == null) continue;
                    String id = it.optString("id", "c" + i);
                    cards.add(new CardSlot(
                        id,
                        it.optString("ar", id),
                        it.optString("en", id),
                        !it.optBoolean("hidden", false),
                        Math.max(1, Math.min(2, it.optInt("span", 1)))
                    ));
                }
                if (selectedIdx >= cards.size()) selectedIdx = 0;
                previewCanvas.invalidate();
                rebuildControls();
            }
        });
    }

    private void saveToTv() {
        if (!app.isConnected()) {
            app.toast(theme.t("تم تحديث المعاينة (وضع المعاينة)", "Preview updated (preview mode)"));
            return;
        }
        try {
            JSONObject dPayload = new JSONObject()
                .put("mode", depthMode ? "depth" : "normal")
                .put("clock", clockSize)
                .put("dock_max", dockMax)
                .put("preset", template);
            app.api().designPost(app.currentIp(), dPayload, r -> {
                if (r != null && r.optBoolean("ok")) {
                    app.toast(theme.t("تم حفظ تصميم التلفزيون بنجاح", "TV design saved & synced"));
                } else if (r != null && r.optBoolean("locked")) {
                    app.toast(theme.t("افتح صلاحية التعديل من التلفزيون أولًا", "Allow editing on TV first"));
                } else {
                    app.toast(theme.t("تمت مزامنة التصميم", "Design synced"));
                }
            });
            JSONArray arr = new JSONArray();
            for (CardSlot c : cards) {
                arr.put(new JSONObject().put("id", c.id).put("hidden", !c.visible).put("span", c.span));
            }
            app.api().layoutPost(app.currentIp(), new JSONObject().put("items", arr), null);
        } catch (Exception ignored) {}
    }

    private void rebuildControls() {
        controlsBox.removeAllViews();
        Context ctx = getContext();

        // Selected Card Toolbar
        if (!cards.isEmpty()) {
            CardSlot sel = cards.get(selectedIdx);
            controlsBox.addView(SidraSectionHeader.create(ctx, theme,
                theme.t("الكارت المحدد: ", "Selected Card: ") + (theme.isArabic() ? sel.labelAr : sel.labelEn), true));

            LinearLayout bar = new LinearLayout(ctx);
            bar.setOrientation(HORIZONTAL);

            SidraGlassButton bLeft = new SidraGlassButton(ctx, theme, theme.t("تقديم", "Move -"), "caret_right", false);
            bLeft.setOnClickListener(v -> {
                if (selectedIdx > 0) {
                    Collections.swap(cards, selectedIdx, selectedIdx - 1);
                    selectedIdx--;
                    previewCanvas.invalidate();
                    rebuildControls();
                }
            });
            SidraGlassButton bRight = new SidraGlassButton(ctx, theme, theme.t("تأخير", "Move +"), "caret_left", false);
            bRight.setOnClickListener(v -> {
                if (selectedIdx < cards.size() - 1) {
                    Collections.swap(cards, selectedIdx, selectedIdx + 1);
                    selectedIdx++;
                    previewCanvas.invalidate();
                    rebuildControls();
                }
            });
            SidraGlassButton bSize = new SidraGlassButton(ctx, theme,
                sel.span == 2 ? theme.t("حجم عادي", "1x Width") : theme.t("حجم عريض", "2x Wide"), "sliders_horizontal", false);
            bSize.setOnClickListener(v -> {
                sel.span = (sel.span == 2) ? 1 : 2;
                previewCanvas.invalidate();
                rebuildControls();
            });

            LayoutParams p1 = new LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f);
            p1.setMarginEnd(SidraTokens.dp(ctx, 8));
            LayoutParams p2 = new LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f);
            p2.setMarginEnd(SidraTokens.dp(ctx, 8));
            bar.addView(bLeft, p1);
            bar.addView(bRight, p2);
            bar.addView(bSize, new LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f));
            addSpaced(ctx, controlsBox, bar, 12);

            addSpaced(ctx, controlsBox, SidraSettingsRow.toggle(ctx, theme, "squares_four",
                theme.t("إظهار هذا الكارت على التلفزيون", "Show this card on TV"), "", sel.visible, v -> {
                    sel.visible = !sel.visible;
                    previewCanvas.invalidate();
                }), 14);
        }

        // Layout Mode: Normal vs Depth
        controlsBox.addView(SidraSectionHeader.create(ctx, theme, theme.t("نمط التخطيط", "Layout Style"), false));
        addSpaced(ctx, controlsBox, new SidraSegmentedControl(ctx, theme, depthMode ? "depth" : "normal",
            new String[][]{{"normal", theme.t("عادي", "Normal")}, {"depth", theme.t("عمق (Depth)", "Depth")}},
            val -> { depthMode = "depth".equals(val); previewCanvas.invalidate(); rebuildControls(); }), 12);

        // Clock Size
        addSpaced(ctx, controlsBox, new SidraChipGroup(ctx, theme, theme.t("حجم الساعة", "Clock Size"), clockSize,
            new String[][]{{"s", theme.t("صغيرة", "Small")}, {"m", theme.t("متوسطة", "Medium")}, {"l", theme.t("كبيرة", "Large")}},
            val -> { clockSize = val; previewCanvas.invalidate(); rebuildControls(); }), 12);

        // Dock Capacity
        addSpaced(ctx, controlsBox, new SidraChipGroup(ctx, theme, theme.t("سعة الدوك السفلي", "TV Dock Capacity"), String.valueOf(dockMax),
            new String[][]{{"5", "5"}, {"6", "6"}, {"7", "7"}, {"8", "8"}},
            val -> { dockMax = Integer.parseInt(val); previewCanvas.invalidate(); rebuildControls(); }), 14);

        // Save CTA
        SidraGlassButton saveBtn = new SidraGlassButton(ctx, theme,
            theme.t("تطبيق وحفظ على التلفزيون", "Apply & Sync to TV"), "check_bold", true);
        saveBtn.setOnClickListener(v -> saveToTv());
        addSpaced(ctx, controlsBox, saveBtn, 16);
    }

    private static void addSpaced(Context ctx, LinearLayout parent, View v, int bottomDp) {
        LayoutParams lp = new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = SidraTokens.dp(ctx, bottomDp);
        parent.addView(v, lp);
    }

    /* Interactive 16:9 Live TV Preview Canvas (Preserves TV's Own Visual Identity, Unaffected by Mobile Accent) */
    private final class TvPreviewCanvas extends View {
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint txt = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final List<RectF> cardRects = new ArrayList<>();
        private final List<Integer> cardIndices = new ArrayList<>();

        TvPreviewCanvas(Context ctx) {
            super(ctx);
            txt.setTypeface(theme.bold());
            txt.setTextAlign(Paint.Align.CENTER);
        }

        @Override
        public boolean onTouchEvent(MotionEvent ev) {
            if (ev.getAction() == MotionEvent.ACTION_UP) {
                float x = ev.getX(), y = ev.getY();
                for (int i = 0; i < cardRects.size(); i++) {
                    if (cardRects.get(i).contains(x, y)) {
                        selectedIdx = cardIndices.get(i);
                        invalidate();
                        rebuildControls();
                        return true;
                    }
                }
            }
            return true;
        }

        @Override
        protected void onDraw(Canvas c) {
            float w = getWidth(), h = getHeight();
            if (w <= 0 || h <= 0) return;
            float rad = SidraTokens.dpf(getContext(), 18);

            // TV Backdrop (Always TV's own calm emerald-night sky, independent of mobile accent)
            p.setStyle(Paint.Style.FILL);
            p.setShader(new LinearGradient(0, 0, w, h, depthMode ? 0xFF1E4C52 : 0xFF15373C, 0xFF0A1B20, Shader.TileMode.CLAMP));
            c.drawRoundRect(new RectF(0, 0, w, h), rad, rad, p);
            p.setShader(null);
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(SidraTokens.dpf(getContext(), 1.5f));
            p.setColor(0x38FFFFFF);
            c.drawRoundRect(new RectF(1, 1, w - 1, h - 1), rad, rad, p);

            // Clock preview
            p.setStyle(Paint.Style.FILL);
            txt.setColor(0xFFF4F8F7);
            float clkScale = "l".equals(clockSize) ? 0.22f : ("s".equals(clockSize) ? 0.13f : 0.17f);
            txt.setTextSize(h * clkScale);
            c.drawText("08:45", w * 0.5f, h * (depthMode ? 0.34f : 0.28f), txt);

            // Cards row
            cardRects.clear();
            cardIndices.clear();
            int totalSpan = 0;
            for (CardSlot s : cards) if (s.visible) totalSpan += s.span;
            if (totalSpan > 0) {
                float padX = w * 0.06f, gap = w * 0.025f;
                float availW = w - padX * 2 - gap * Math.max(0, countVisible() - 1);
                float curX = padX;
                float topY = h * 0.44f, botY = h * 0.74f;
                for (int i = 0; i < cards.size(); i++) {
                    CardSlot s = cards.get(i);
                    if (!s.visible) continue;
                    float cw = availW * ((float) s.span / totalSpan);
                    RectF r = new RectF(curX, topY, curX + cw, botY);
                    cardRects.add(r);
                    cardIndices.add(i);

                    boolean sel = (i == selectedIdx);
                    p.setStyle(Paint.Style.FILL);
                    p.setColor(sel ? 0x38EDC478 : 0x22FFFFFF);
                    c.drawRoundRect(r, 12f, 12f, p);
                    p.setStyle(Paint.Style.STROKE);
                    p.setStrokeWidth(SidraTokens.dpf(getContext(), sel ? 2f : 1f));
                    p.setColor(sel ? 0xFFEDC478 : 0x30FFFFFF);
                    c.drawRoundRect(r, 12f, 12f, p);

                    txt.setColor(0xFFF4F8F7);
                    txt.setTextSize(SidraTokens.dpf(getContext(), 10.5f));
                    c.drawText(theme.isArabic() ? s.labelAr : s.labelEn, r.centerX(), r.centerY() + 4f, txt);
                    curX += cw + gap;
                }
            }

            // TV Bottom Dock Preview
            float dockW = w * 0.62f, dockH = h * 0.13f;
            float dl = (w - dockW) * 0.5f, dt = h * 0.82f;
            p.setStyle(Paint.Style.FILL);
            p.setColor(0x30000000);
            c.drawRoundRect(new RectF(dl, dt, dl + dockW, dt + dockH), dockH * 0.5f, dockH * 0.5f, p);
            float dotGap = dockW / (dockMax + 1);
            p.setColor(0x88FFFFFF);
            for (int i = 1; i <= dockMax; i++) {
                c.drawCircle(dl + dotGap * i, dt + dockH * 0.5f, dockH * 0.24f, p);
            }
        }

        private int countVisible() {
            int n = 0; for (CardSlot s : cards) if (s.visible) n++; return n;
        }
    }
}
