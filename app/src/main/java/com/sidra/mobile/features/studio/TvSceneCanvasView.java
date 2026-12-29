package com.sidra.mobile.features.studio;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Outline;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.drawable.Drawable;
import android.text.Layout;
import android.text.StaticLayout;
import android.text.TextPaint;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewOutlineProvider;
import com.sidra.mobile.designsystem.icons.SidraIcons;
import com.sidra.mobile.designsystem.theme.SidraTheme;
import com.sidra.mobile.designsystem.tokens.SidraTokens;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Unified 16:9 (1280x720) TV Scene Renderer shared by:
 * - HomeScreen miniature live TV preview (non-interactive Clean Preview, true 16:9!)
 * - CardStudioView interactive 16:9 TV editor (drag/tap selection, handles, guides, Normal/Depth/Studio)
 * - FloatingCardsScreen live 16:9 TV background stage
 *
 * Zero per-frame allocations in onDraw(); hardware ViewOutlineProvider rounded clip (no software clipPath!).
 */
public final class TvSceneCanvasView extends View {
    public interface InteractionListener {
        void onSelectCard(boolean customStudio, int id);
        void onReorderCustom(int id, int dir);
        void onSwapStandardPair();
    }

    private final SidraTheme theme;
    private final TvSceneState state;
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final TextPaint tp = new TextPaint(Paint.ANTI_ALIAS_FLAG);
    private final Paint bmpPaint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private final RectF rTmp = new RectF();
    private final RectF rCard = new RectF();
    private final RectF rimRect = new RectF();
    private final RectF[] hitPool = new RectF[16];
    private final int[] hitIds = new int[16];
    private final Map<String, Drawable> vecCache = new HashMap<>();

    private int hitCount = 0;
    private StaticLayout cachedAdhkarLayout;
    private String cachedAdhkarKey = "";
    private int cachedAdhkarW = -1;
    private LinearGradient fallbackBgShader, overlayShader;
    private float outerRadiusPx;

    private boolean connected = false;
    private boolean interactive = false;
    private boolean cleanPreview = true;
    private boolean fillAvailable = false;
    private int maxPortraitHeightDp = 230;
    private int selectedStdCard = 0;
    private int selectedStudioId = 0;
    private boolean dragging = false;
    private float dragX;
    private InteractionListener listener;

    public TvSceneCanvasView(Context ctx, SidraTheme theme, TvSceneState state) {
        super(ctx);
        this.theme = theme;
        this.state = state;
        for (int i = 0; i < hitPool.length; i++) hitPool[i] = new RectF();
        this.outerRadiusPx = SidraTokens.dpf(ctx, 14);
        setOutlineProvider(new ViewOutlineProvider() {
            @Override
            public void getOutline(View view, Outline outline) {
                outline.setRoundRect(0, 0, view.getWidth(), view.getHeight(), outerRadiusPx);
            }
        });
        setClipToOutline(true);
        setContentDescription(theme.t("معاينة حية مطابقة لشاشة تلفزيون سِدرة بنسبة 16 إلى 9", "Exact 16:9 SIDRA TV live screen preview"));
    }

    public TvSceneState state() { return state; }

    public void setConnected(boolean connected) {
        if (this.connected != connected) { this.connected = connected; invalidate(); }
    }

    public void setInteractive(boolean interactive, InteractionListener listener) {
        this.interactive = interactive;
        this.listener = listener;
        this.cleanPreview = !interactive;
    }

    public void setCleanPreview(boolean clean) {
        if (this.cleanPreview != clean) { this.cleanPreview = clean; invalidate(); }
    }

    public boolean isCleanPreview() { return cleanPreview; }

    public void setFillAvailable(boolean fill) {
        if (fillAvailable != fill) { fillAvailable = fill; requestLayout(); }
    }

    public void setMaxPortraitHeightDp(int dp) {
        if (maxPortraitHeightDp != dp) { maxPortraitHeightDp = dp; requestLayout(); }
    }

    public void setSelection(int stdCard, int studioId) {
        selectedStdCard = stdCard;
        selectedStudioId = studioId;
        invalidate();
    }

    private void addHit(float l, float t, float r, float b, int id) {
        if (hitCount < hitPool.length) {
            hitPool[hitCount].set(l, t, r, b);
            hitIds[hitCount] = id;
            hitCount++;
        }
    }

    @Override
    protected void onMeasure(int wSpec, int hSpec) {
        int availW = MeasureSpec.getSize(wSpec);
        int availH = MeasureSpec.getSize(hSpec);
        int hMode = MeasureSpec.getMode(hSpec);

        int w = availW;
        int h = Math.round(w * 9f / 16f);

        if (fillAvailable && hMode != MeasureSpec.UNSPECIFIED && availH > 0) {
            if (h > availH) {
                h = availH;
                w = Math.round(h * 16f / 9f);
            }
        } else if (!fillAvailable && maxPortraitHeightDp > 0) {
            int maxH = SidraTokens.dp(getContext(), maxPortraitHeightDp);
            if (h > maxH) {
                h = maxH;
                w = Math.round(h * 16f / 9f);
            }
        }
        setMeasuredDimension(Math.max(1, w), Math.max(1, h));
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        float half = SidraTokens.dpf(getContext(), 0.6f);
        rimRect.set(half, half, w - half, h - half);
        fallbackBgShader = new LinearGradient(0, 0, TvLayoutEngine.W, TvLayoutEngine.H,
            new int[]{0xFF1A5A75, 0xFF236674, 0xFF132D35}, null, Shader.TileMode.CLAMP);
        overlayShader = new LinearGradient(0, 0, 0, TvLayoutEngine.H,
            new int[]{0x22000000, 0x10000000, 0x48000000}, null, Shader.TileMode.CLAMP);
    }

    @Override
    public boolean onTouchEvent(MotionEvent e) {
        if (!interactive) return super.onTouchEvent(e);
        float u = getWidth() / TvLayoutEngine.W;
        if (u <= 0f) return false;
        float lx = e.getX() / u, ly = e.getY() / u;
        switch (e.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                for (int i = 0; i < hitCount; i++) {
                    if (hitPool[i].contains(lx, ly)) {
                        int id = hitIds[i];
                        if (state.customStudio) selectedStudioId = id;
                        else selectedStdCard = id;
                        dragging = true;
                        dragX = lx;
                        if (getParent() != null) getParent().requestDisallowInterceptTouchEvent(true);
                        invalidate();
                        if (listener != null) listener.onSelectCard(state.customStudio, id);
                        return true;
                    }
                }
                break;
            case MotionEvent.ACTION_MOVE:
                if (dragging) {
                    dragX = lx;
                    invalidate();
                    return true;
                }
                break;
            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_CANCEL:
                if (dragging) {
                    dragging = false;
                    if (getParent() != null) getParent().requestDisallowInterceptTouchEvent(false);
                    if (state.customStudio) {
                        List<Integer> r = state.studioGrid.row(selectedStudioId);
                        int pos = r.indexOf(selectedStudioId);
                        if (pos >= 0 && r.size() > 1) {
                            int dir = dragX > (TvLayoutEngine.W * 0.5f) ? (theme.isArabic() ? -1 : 1) : (theme.isArabic() ? 1 : -1);
                            if (listener != null) listener.onReorderCustom(selectedStudioId, dir);
                        }
                    } else if (!state.depthMode && (selectedStdCard == 0 || selectedStdCard == 1)) {
                        boolean ar = connected ? state.tvAr : theme.isArabic();
                        boolean wantSwap = ar ? (dragX < 420) : (dragX > 860);
                        if ((selectedStdCard == 1 && wantSwap != ((state.cardsOrder & 1) != 0))
                            || (selectedStdCard == 0 && wantSwap == ((state.cardsOrder & 1) != 0))) {
                            if (listener != null) listener.onSwapStandardPair();
                        }
                    }
                    invalidate();
                    return true;
                }
                break;
        }
        return super.onTouchEvent(e);
    }

    @Override
    protected void onDraw(Canvas c) {
        float vw = getWidth(), vh = getHeight();
        if (vw <= 0 || vh <= 0) return;
        boolean ar = connected ? state.tvAr : theme.isArabic();
        int[] tones = TvLayoutEngine.themeTones(state.tvTheme);
        int tvGold = tones[0], tvSoft = tones[2];

        c.save();
        float u = vw / TvLayoutEngine.W;
        c.scale(u, u);
        hitCount = 0;

        // 1. Real TV Backdrop (1280x720 cover)
        if (state.tvBackdrop != null && !state.tvBackdrop.isRecycled()) {
            float bw = state.tvBackdrop.getWidth(), bh = state.tvBackdrop.getHeight();
            float sc = Math.max(TvLayoutEngine.W / bw, TvLayoutEngine.H / bh);
            float dw = bw * sc, dh = bh * sc;
            rTmp.set((TvLayoutEngine.W - dw) * 0.5f, (TvLayoutEngine.H - dh) * 0.5f,
                     (TvLayoutEngine.W + dw) * 0.5f, (TvLayoutEngine.H + dh) * 0.5f);
            c.drawBitmap(state.tvBackdrop, null, rTmp, bmpPaint);
        } else {
            p.setShader(fallbackBgShader);
            p.setStyle(Paint.Style.FILL);
            c.drawRect(0, 0, TvLayoutEngine.W, TvLayoutEngine.H, p);
            p.setShader(null);
        }
        p.setShader(overlayShader);
        p.setStyle(Paint.Style.FILL);
        c.drawRect(0, 0, TvLayoutEngine.W, TvLayoutEngine.H, p);
        p.setShader(null);

        // Top-end subtle profile badge
        float profX = TvLayoutEngine.placeX(ar, 26, 42);
        drawGlassBox(c, profX, 20, 42, 42, 21, 0x52101A20, 0x44FFFFFF);
        drawVecIcon(c, "users_three", profX + 10, 30, 22, TvLayoutEngine.TV_TEXT);

        // 2. Start Column: Greeting, Clock, Date, Weather, Device Status
        float colX = TvLayoutEngine.placeX(ar, 995, 249);
        float colCx = colX + 124.5f;
        boolean dial = !state.depthMode && state.showClock && "analog".equals(state.clockStyle);
        float across = 110f * state.clockSizePct / 100f;
        float lower = dial ? (across - 82f) : 0f;

        if (state.showGreeting) {
            tp.setTypeface(theme.semibold());
            tp.setTextSize(18f);
            tp.setColor(tvGold);
            tp.setTextAlign(Paint.Align.CENTER);
            c.drawText(ar ? state.liveGreetingAr : state.liveGreetingEn, colCx, 38f, tp);
        }

        if (state.depthMode) {
            // Exact Depth Mode sky clock with dx/dy/size offsets + date
            if (state.showClock) {
                float dcx = TvLayoutEngine.W * 0.5f + state.depthDx * 12f;
                float dcy = 225f + state.depthDy * 14f;
                tp.setTypeface(theme.bold());
                tp.setTextSize(128f * state.depthSize / 100f);
                tp.setColor(0xF6FFFFFF);
                tp.setTextAlign(Paint.Align.CENTER);
                c.drawText(ar ? state.liveClockAr : state.liveClockEn, dcx, dcy, tp);
            }
            if (state.showDate) {
                tp.setTypeface(theme.semibold());
                tp.setTextSize(17f);
                tp.setColor(TvLayoutEngine.TV_TEXT);
                tp.setTextAlign(Paint.Align.CENTER);
                c.drawText(ar ? state.liveDateAr : state.liveDateEn, colCx, 82f, tp);
            }
        } else {
            if (dial) {
                drawAnalogClock(c, colCx - across * 0.5f, 56f, across, tvGold);
            } else if (state.showClock) {
                float clkSz = 84f * Math.min(1.25f, Math.max(0.75f, state.clockSizePct / 100f));
                tp.setTypeface(theme.bold());
                tp.setTextSize(clkSz);
                String clkStr = ar ? state.liveClockAr : state.liveClockEn;
                float tw = tp.measureText(clkStr);
                float cxClk = colCx + (ar ? 10f : -10f);
                int colonIdx = clkStr.indexOf(':');
                if (colonIdx > 0 && colonIdx < clkStr.length() - 1) {
                    String leftPart = clkStr.substring(0, colonIdx);
                    String rightPart = clkStr.substring(colonIdx + 1);
                    float wL = tp.measureText(leftPart);
                    float wC = tp.measureText(":");
                    float startX = cxClk - tw * 0.5f;
                    tp.setTextAlign(Paint.Align.LEFT);
                    tp.setColor(0xFFFFFFFF);
                    c.drawText(leftPart, startX, 124f, tp);
                    tp.setColor(tvGold);
                    c.drawText(":", startX + wL, 122f, tp);
                    tp.setColor(0xFFFFFFFF);
                    c.drawText(rightPart, startX + wL + wC, 124f, tp);
                } else {
                    tp.setColor(0xFFFFFFFF);
                    tp.setTextAlign(Paint.Align.CENTER);
                    c.drawText(clkStr, cxClk, 124f, tp);
                }
                tp.setTypeface(theme.semibold());
                tp.setTextSize(18f);
                tp.setColor(tvGold);
                tp.setTextAlign(Paint.Align.CENTER);
                String ap = ar ? state.liveAmPmAr : state.liveAmPmEn;
                c.drawText(ap, ar ? (cxClk - tw * 0.5f - 18f) : (cxClk + tw * 0.5f + 22f), 120f, tp);
            }
            if (state.showDate) {
                drawFittedText(c, ar ? state.liveDateAr : state.liveDateEn, colX, 140f + lower, 249f, 30f, 15.5f, TvLayoutEngine.TV_TEXT, false, true);
            }
            if (state.showWeather) {
                drawTvWeatherCard(c, colX, 178f + lower, 249f, 69f, ar, tvGold, interactive && !state.customStudio && selectedStdCard == 3);
                addHit(colX, 178f + lower, colX + 249f, 178f + lower + 69f, 3);
            }
            if (state.showDevice && 263f + lower + 200f <= 498f) {
                drawTvDeviceCard(c, colX, 263f + lower, 249f, 200f, ar, tvGold, tvSoft, interactive && !state.customStudio && selectedStdCard == 4);
                addHit(colX, 263f + lower, colX + 249f, 263f + lower + 200f, 4);
            }
        }

        // 3. Main Cards Area: Standard Home / Depth Row / Custom 11-Card Studio
        int[] dSizes = TvLayoutEngine.dockSizes(state.tiles, state.dockCount);
        float shelfH = Math.min(dSizes[3], dSizes[2] + 36);
        float shelfY = 660f - shelfH;

        if (state.customStudio) {
            drawCustomStudioCards(c, ar, tvGold, tvSoft);
        } else if (state.depthMode) {
            float dockTop = state.showDock ? shelfY : 690f;
            String[] parts = state.depthCards.isEmpty() ? new String[0] : state.depthCards.split(",");
            int n = Math.min(3, parts.length);
            float cw = 380f, ch = 112f, gap = 20f;
            float x0 = (TvLayoutEngine.W - (n * cw + Math.max(0, n - 1) * gap)) * 0.5f;
            float ry = dockTop - 32f - ch;
            for (int i = 0; i < n; i++) {
                float rx = x0 + i * (cw + gap);
                String k = parts[i].trim();
                if ("prayer".equals(k)) {
                    drawTvPrayerCard(c, rx, ry, cw, ch, ar, tvGold, interactive && selectedStdCard == 0);
                    addHit(rx, ry, rx + cw, ry + ch, 0);
                } else if ("verse".equals(k)) {
                    drawTvVerseCard(c, rx, ry, cw, ch, ar, tvGold, interactive && selectedStdCard == 1);
                    addHit(rx, ry, rx + cw, ry + ch, 1);
                } else if ("adhkar".equals(k)) {
                    drawTvAdhkarCard(c, rx, ry, cw, ch, ar, tvGold, interactive && selectedStdCard == 2);
                    addHit(rx, ry, rx + cw, ry + ch, 2);
                }
            }
        } else {
            boolean v = state.showVerse, pr = state.showPrayer, a = state.showAdhkar;
            boolean both = v && pr;
            float cw = both ? 366f : 747f;
            boolean dhikrFirst = a && (state.cardsOrder & 2) != 0;
            boolean swap = both && (state.cardsOrder & 1) != 0;
            float pairY = dhikrFirst ? 289f : 107f;

            if (v) {
                float vx = TvLayoutEngine.placeX(ar, swap ? 429f : 48f, cw);
                drawTvVerseCard(c, vx, pairY, cw, 150f, ar, tvGold, interactive && selectedStdCard == 1);
                addHit(vx, pairY, vx + cw, pairY + 150f, 1);
            }
            if (pr) {
                float px = TvLayoutEngine.placeX(ar, (v && !swap) ? 429f : 48f, cw);
                drawTvPrayerCard(c, px, pairY, cw, 150f, ar, tvGold, interactive && selectedStdCard == 0);
                addHit(px, pairY, px + cw, pairY + 150f, 0);
            }
            if (a) {
                float ax = TvLayoutEngine.placeX(ar, 48f, 747f);
                float ay = dhikrFirst ? 107f : 273f;
                drawTvAdhkarCard(c, ax, ay, 747f, 166f, ar, tvGold, interactive && selectedStdCard == 2);
                addHit(ax, ay, ax + 747f, ay + 166f, 2);
            }
        }

        if (interactive && dragging) {
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(1.5f);
            p.setColor(0x66FFFFFF);
            float midX = TvLayoutEngine.placeX(ar, 421.5f, 0f);
            c.drawLine(midX, 92f, midX, shelfY - 14f, p);
            c.drawLine(dragX, 92f, dragX, shelfY - 14f, p);
        }

        // 4. Exact TV Bottom Dock (real icons + sampled dominant glass tints)
        if (state.showDock) {
            drawTvDock(c, 85f, shelfY, 1110f, shelfH, dSizes, ar);
        }

        c.restore();

        // Crisp hardware-friendly outer rim
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(SidraTokens.dpf(getContext(), 1.1f));
        p.setColor(0x3EFFFFFF);
        c.drawRoundRect(rimRect, outerRadiusPx, outerRadiusPx, p);
    }

    private void drawGlassBox(Canvas c, float x, float y, float w, float h, float r, int fill, int stroke) {
        rCard.set(x, y, x + w, y + h);
        p.setStyle(Paint.Style.FILL);
        p.setColor(fill);
        c.drawRoundRect(rCard, r, r, p);
        if (stroke != 0) {
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(1.5f);
            p.setColor(stroke);
            c.drawRoundRect(rCard, r, r, p);
        }
    }

    private void drawCardShell(Canvas c, float x, float y, float w, float h, boolean selected, int tvGold) {
        boolean showSel = selected && !cleanPreview;
        int fill = state.glassBlur ? 0x7A24333C : 0x48101820;
        drawGlassBox(c, x, y, w, h, 18f, fill, showSel ? tvGold : 0x36FFFFFF);
        if (showSel) {
            rCard.set(x + 1.5f, y + 1.5f, x + w - 1.5f, y + h - 1.5f);
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(3.2f);
            p.setColor(tvGold);
            c.drawRoundRect(rCard, 17f, 17f, p);
            p.setStyle(Paint.Style.FILL);
            p.setColor(0xFFFFFFFF);
            float hr = 5.5f;
            c.drawCircle(x + 10f, y + 10f, hr, p);
            c.drawCircle(x + w - 10f, y + 10f, hr, p);
            c.drawCircle(x + 10f, y + h - 10f, hr, p);
            c.drawCircle(x + w - 10f, y + h - 10f, hr, p);
        }
    }

    private void drawTvVerseCard(Canvas c, float x, float y, float w, float h, boolean ar, int tvGold, boolean sel) {
        drawCardShell(c, x, y, w, h, sel, tvGold);
        String title = ar ? "المصحف الشريف" : "Holy Mushaf";
        String pill = !state.liveReadingLabel.isEmpty() ? state.liveReadingLabel
            : (ar ? ("تابع القراءة · صفحة " + TvSceneState.toArabicDigits(String.valueOf(state.mushafPage))) : ("Continue · Page " + state.mushafPage));
        float pillW = 132f;
        float pillX = ar ? (x + 14f) : (x + w - 14f - pillW);
        drawGlassBox(c, pillX, y + 12f, pillW, 24f, 12f, 0x38FFFFFF, 0x26FFFFFF);
        drawFittedText(c, pill, pillX + 4, y + 12f, pillW - 8, 24f, 11f, TvLayoutEngine.TV_TEXT, false, true);

        float titleX = ar ? (x + w - 34f) : (x + 34f);
        drawVecIcon(c, "book_open_text", ar ? (x + w - 30f) : (x + 14f), y + 15f, 16, TvLayoutEngine.TV_TEXT);
        tp.setTypeface(theme.semibold());
        tp.setTextSize(13f);
        tp.setColor(TvLayoutEngine.TV_SUB);
        tp.setTextAlign(ar ? Paint.Align.RIGHT : Paint.Align.LEFT);
        c.drawText(title, titleX, y + 28f, tp);

        drawFittedText(c, state.liveVerseText, x + 16f, y + 48f, w - 32f, h - 78f, 22f, TvLayoutEngine.TV_TEXT, true, true);

        tp.setTypeface(theme.regular());
        tp.setTextSize(12f);
        tp.setColor(TvLayoutEngine.TV_SUB);
        tp.setTextAlign(ar ? Paint.Align.RIGHT : Paint.Align.LEFT);
        c.drawText(ar ? TvSceneState.toArabicDigits(state.liveVerseRef) : state.liveVerseRef, ar ? (x + w - 16f) : (x + 16f), y + h - 14f, tp);
    }

    private void drawTvPrayerCard(Canvas c, float x, float y, float w, float h, boolean ar, int tvGold, boolean sel) {
        drawCardShell(c, x, y, w, h, sel, tvGold);
        String rem = ar ? state.livePrayerRemAr : state.livePrayerRemEn;
        tp.setTypeface(theme.semibold());
        tp.setTextSize(13f);
        tp.setColor(TvLayoutEngine.TV_TEXT);
        tp.setTextAlign(ar ? Paint.Align.RIGHT : Paint.Align.LEFT);
        c.drawText(rem, ar ? (x + w - 16f) : (x + 16f), y + 27f, tp);

        p.setStyle(Paint.Style.FILL);
        p.setColor(0x28FFFFFF);
        c.drawRect(x + 16f, y + 36f, x + w - 16f, y + 37.5f, p);

        int count = Math.min(5, state.livePrayers.size());
        if (count <= 0) return;
        float cellW = (w - 28f) / count;
        float cellY = y + 46f, cellH = h - 58f;
        for (int i = 0; i < count; i++) {
            int visualIdx = ar ? (count - 1 - i) : i;
            TvSceneState.PrayerSlot ps = state.livePrayers.get(i);
            float cx = x + 14f + visualIdx * cellW;
            boolean active = (i == state.nextPrayerSlot);
            if (active) drawGlassBox(c, cx + 2f, cellY, cellW - 4f, cellH, 12f, 0x36FFFFFF, 0x88FFFFFF);
            drawFittedText(c, ar ? ps.ar : ps.en, cx + 2f, cellY + cellH * 0.12f, cellW - 4f, cellH * 0.38f, 13.5f,
                active ? 0xFFFFFFFF : TvLayoutEngine.TV_SUB, active, true);
            drawFittedText(c, ar ? ps.timeAr : ps.timeEn, cx + 2f, cellY + cellH * 0.54f, cellW - 4f, cellH * 0.36f, 11.5f,
                active ? 0xFFFFFFFF : 0x99F5F1E8, false, true);
        }
    }

    private void drawTvAdhkarCard(Canvas c, float x, float y, float w, float h, boolean ar, int tvGold, boolean sel) {
        drawCardShell(c, x, y, w, h, sel, tvGold);
        String title = ar ? state.liveAdhkarPeriodAr : state.liveAdhkarPeriodEn;
        String when = ar ? state.liveAdhkarWhenAr : state.liveAdhkarWhenEn;
        drawVecIcon(c, "sun_horizon", ar ? (x + w - 32f) : (x + 16f), y + 14f, 16, TvLayoutEngine.TV_TEXT);
        tp.setTypeface(theme.semibold());
        tp.setTextSize(13.5f);
        tp.setColor(TvLayoutEngine.TV_TEXT);
        tp.setTextAlign(ar ? Paint.Align.RIGHT : Paint.Align.LEFT);
        c.drawText(title, ar ? (x + w - 38f) : (x + 38f), y + 27f, tp);

        tp.setTypeface(theme.regular());
        tp.setTextSize(11.5f);
        tp.setColor(TvLayoutEngine.TV_SUB);
        tp.setTextAlign(ar ? Paint.Align.LEFT : Paint.Align.RIGHT);
        c.drawText(when, ar ? (x + 18f) : (x + w - 18f), y + 27f, tp);

        tp.setTypeface(theme.regular());
        tp.setTextSize(16.5f);
        tp.setColor(TvLayoutEngine.TV_TEXT);
        tp.setTextAlign(Paint.Align.LEFT);
        int textW = Math.max(40, Math.round(w - 40f));
        if (cachedAdhkarLayout == null || cachedAdhkarW != textW || !state.liveAdhkarText.equals(cachedAdhkarKey)) {
            cachedAdhkarKey = state.liveAdhkarText;
            cachedAdhkarW = textW;
            CharSequence words = numbered(state.liveAdhkarText);
            cachedAdhkarLayout = StaticLayout.Builder.obtain(words, 0, words.length(), tp, textW)
                .setAlignment(Layout.Alignment.ALIGN_CENTER)
                .setMaxLines(2)
                .setEllipsize(android.text.TextUtils.TruncateAt.END)
                .build();
        }
        c.save();
        c.translate(x + 20f, y + 48f);
        cachedAdhkarLayout.draw(c);
        c.restore();

        float dotX = ar ? (x + 22f) : (x + w - 88f);
        p.setStyle(Paint.Style.FILL);
        for (int d = 0; d < 8; d++) {
            p.setColor(d == 0 ? 0xFFFFFFFF : 0x55FFFFFF);
            c.drawCircle(dotX + d * 10f, y + h - 18f, d == 0 ? 3.5f : 2.5f, p);
        }
        tp.setTypeface(theme.regular());
        tp.setTextSize(11.5f);
        tp.setColor(TvLayoutEngine.TV_SUB);
        if (!state.liveAdhkarCount.isEmpty()) {
            tp.setTextAlign(Paint.Align.CENTER);
            c.drawText(ar ? TvSceneState.toArabicDigits(state.liveAdhkarCount) : state.liveAdhkarCount, x + w * 0.5f, y + h - 14f, tp);
        }
        tp.setTextAlign(ar ? Paint.Align.RIGHT : Paint.Align.LEFT);
        c.drawText(ar ? TvSceneState.toArabicDigits(state.liveAdhkarSource) : state.liveAdhkarSource, ar ? (x + w - 18f) : (x + 18f), y + h - 14f, tp);
    }

    private void drawTvWeatherCard(Canvas c, float x, float y, float w, float h, boolean ar, int tvGold, boolean sel) {
        drawCardShell(c, x, y, w, h, sel, tvGold);
        float iconX = ar ? (x + 14f) : (x + w - 50f);
        p.setStyle(Paint.Style.FILL);
        p.setColor(0xFFF6C244);
        c.drawCircle(iconX + 18f, y + h * 0.5f, 13f, p);
        drawVecIcon(c, "sun_horizon", iconX, y + h * 0.5f - 18f, 36, 0xFFF6C244);

        tp.setTypeface(theme.bold());
        tp.setTextSize(24f);
        tp.setColor(TvLayoutEngine.TV_TEXT);
        tp.setTextAlign(Paint.Align.CENTER);
        String deg = ar ? (!state.liveTempStrAr.isEmpty() ? state.liveTempStrAr : TvSceneState.toArabicDigits(state.liveTemp + "°")) : (state.liveTemp + "°");
        c.drawText(deg, ar ? (x + 76f) : (x + w - 76f), y + h * 0.5f + 8f, tp);

        tp.setTypeface(theme.semibold());
        tp.setTextSize(14f);
        tp.setTextAlign(ar ? Paint.Align.RIGHT : Paint.Align.LEFT);
        c.drawText(state.liveWeatherDesc, ar ? (x + w - 14f) : (x + 14f), y + 29f, tp);

        tp.setTypeface(theme.regular());
        tp.setTextSize(10.5f);
        tp.setColor(TvLayoutEngine.TV_SUB);
        String loc = ar
            ? (state.livePlaceAr + " " + TvSceneState.toArabicDigits("↑" + state.liveHi + "° ↓" + state.liveLo + "°"))
            : (state.livePlaceEn + " ↑" + state.liveHi + "° ↓" + state.liveLo + "°");
        c.drawText(loc, ar ? (x + w - 14f) : (x + 14f), y + 51f, tp);
    }

    private void drawTvDeviceCard(Canvas c, float x, float y, float w, float h, boolean ar, int tvGold, int tvSoft, boolean sel) {
        drawCardShell(c, x, y, w, h, sel, tvGold);
        tp.setTypeface(theme.semibold());
        tp.setTextSize(14f);
        tp.setColor(TvLayoutEngine.TV_TEXT);
        tp.setTextAlign(ar ? Paint.Align.RIGHT : Paint.Align.LEFT);
        c.drawText(ar ? "حالة الجهاز" : "Device status", ar ? (x + w - 14f) : (x + 14f), y + 26f, tp);

        String[] labels = ar ? new String[]{"المعالج", "الذاكرة", "المساحة"} : new String[]{"CPU", "Memory", "Storage"};
        String ramText = ar
            ? (!state.liveRamLabelAr.isEmpty() ? state.liveRamLabelAr : TvSceneState.toArabicDigits(String.format(java.util.Locale.US, "%.1f", state.ramUsedGb).replace('.', '٫') + " جيجا من " + String.format(java.util.Locale.US, "%.1f", state.ramTotalGb).replace('.', '٫') + " جيجا"))
            : String.format(java.util.Locale.US, "%.1f / %.1f GB", state.ramUsedGb, state.ramTotalGb);
        String diskText = ar
            ? (!state.liveDiskLabelAr.isEmpty() ? state.liveDiskLabelAr : TvSceneState.toArabicDigits(String.format(java.util.Locale.US, "%.1f", state.diskUsedGb).replace('.', '٫') + " جيجا من " + String.format(java.util.Locale.US, "%.1f", state.diskTotalGb).replace('.', '٫') + " جيجا"))
            : String.format(java.util.Locale.US, "%.1f / %.1f GB", state.diskUsedGb, state.diskTotalGb);
        String[] vals = {"—", ramText, diskText};
        float[] pcts = {0.14f, Math.min(1f, state.ramUsedGb / state.ramTotalGb), Math.min(1f, state.diskUsedGb / state.diskTotalGb)};
        for (int i = 0; i < 3; i++) {
            float ry = y + 48f + i * 32f;
            tp.setTypeface(theme.regular());
            tp.setTextSize(11f);
            tp.setColor(TvLayoutEngine.TV_SUB);
            tp.setTextAlign(ar ? Paint.Align.RIGHT : Paint.Align.LEFT);
            c.drawText(labels[i], ar ? (x + w - 14f) : (x + 14f), ry, tp);
            tp.setTextAlign(ar ? Paint.Align.LEFT : Paint.Align.RIGHT);
            c.drawText(vals[i], ar ? (x + 14f) : (x + w - 14f), ry, tp);
            float bx = x + 14f, bw = w - 28f, by = ry + 7f;
            drawGlassBox(c, bx, by, bw, 5f, 2.5f, 0x26FFFFFF, 0);
            float fw = Math.max(8f, bw * pcts[i]);
            drawGlassBox(c, ar ? (bx + bw - fw) : bx, by, fw, 5f, 2.5f, tvGold, 0);
        }
        drawGlassBox(c, x + 14f, y + h - 46f, w - 28f, 34f, 10f, tvSoft, 0);
        drawFittedText(c, ar ? "تنظيف" : "Clean", x + 14f, y + h - 46f, w - 28f, 34f, 14f, 0xFF1B1710, true, true);
    }

    private void drawAnalogClock(Canvas c, float x, float y, float side, int tvGold) {
        float cx = x + side * 0.5f, cy = y + side * 0.5f, rad = side * 0.48f;
        p.setStyle(Paint.Style.FILL);
        p.setColor(0x52000000);
        c.drawCircle(cx, cy, rad, p);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(2.5f);
        p.setColor(0x88FFFFFF);
        c.drawCircle(cx, cy, rad, p);
        p.setStrokeCap(Paint.Cap.ROUND);
        p.setStrokeWidth(4f); p.setColor(0xFFFFFFFF);
        c.drawLine(cx, cy, cx - rad * 0.42f, cy - rad * 0.25f, p);
        p.setStrokeWidth(2.8f); p.setColor(tvGold);
        c.drawLine(cx, cy, cx + rad * 0.20f, cy - rad * 0.62f, p);
        p.setStyle(Paint.Style.FILL);
        c.drawCircle(cx, cy, 4f, p);
    }

    private void drawCustomStudioCards(Canvas c, boolean ar, int tvGold, int tvSoft) {
        int edge = TvLayoutEngine.designEdge(state.showDock, state.tiles);
        float area = state.depthMode ? 1176f : 900f;
        float left = state.depthMode ? 52f : (ar ? 45f : 335f);
        float step = (area + 14f) / 6f;
        float top = edge - (state.studioGrid.two ? 246f : 116f);

        for (int row = 0; row < 2; row++) {
            List<Integer> group = (row == 0) ? state.studioGrid.first : state.studioGrid.second;
            if (group.isEmpty()) continue;
            float pos = (6 - state.studioGrid.used(group)) * step * 0.5f;
            for (int id : group) {
                float w = step * state.studioGrid.span[id] - 14f;
                float x = left + (ar ? (area - pos - w) : pos);
                float y = top + row * 130f;
                float h = 116f;
                boolean sel = interactive && (id == selectedStudioId);
                if (id == 0) drawTvPrayerCard(c, x, y, w, h, ar, tvGold, sel);
                else if (id == 1) drawTvVerseCard(c, x, y, w, h, ar, tvGold, sel);
                else if (id == 2) drawTvWeatherCard(c, x, y, w, h, ar, tvGold, sel);
                else if (id == 3) drawTvAdhkarCard(c, x, y, w, h, ar, tvGold, sel);
                else {
                    drawCardShell(c, x, y, w, h, sel, tvGold);
                    drawVecIcon(c, TvLayoutEngine.STUDIO_ICONS[id], x + w * 0.5f - 14f, y + 18f, 28, sel ? tvGold : TvLayoutEngine.TV_TEXT);
                    drawFittedText(c, ar ? TvLayoutEngine.STUDIO_NAMES_AR[id] : TvLayoutEngine.STUDIO_NAMES_EN[id],
                        x + 10f, y + 54f, w - 20f, 34f, 16f, TvLayoutEngine.TV_TEXT, true, true);
                }
                addHit(x, y, x + w, y + h, id);
                pos += w + 14f;
            }
        }
    }

    private void drawTvDock(Canvas c, float x, float y, float w, float h, int[] sz, boolean ar) {
        drawGlassBox(c, x, y, w, h, 26f, state.glassBlur ? 0x6E1B2830 : 0x4C0A1216, 0x38FFFFFF);
        int count = sz[0];
        float tw = sz[1], th = sz[2], gap = sz[8];
        float totalW = count * tw + (count - 1) * gap;
        float startX = x + (w - totalW) * 0.5f;
        float ty = y + (h - th) * 0.5f;
        int[] tileTints = {0x998C887E, 0x994173B4, 0x99424652, 0x998E6C7C, 0x9974744F, 0x994B7C7E, 0x996B5E8B, 0x998B6A50};

        for (int i = 0; i < count; i++) {
            int visual = ar ? (count - 1 - i) : i;
            float tx = startX + visual * (tw + gap);
            TvSceneState.DockTile dt = (i < state.liveDockApps.size()) ? state.liveDockApps.get(i) : null;
            Integer sampled = (dt != null) ? state.dockTileTints.get(dt.pkg) : null;
            int tileFill = (dt != null && dt.isAddons) ? 0x99343C46
                : (sampled != null ? sampled : tileTints[i % tileTints.length]);
            drawGlassBox(c, tx, ty, tw, th, 16f, tileFill, 0x26FFFFFF);

            Bitmap bmp = (dt != null) ? state.dockBitmaps.get(dt.pkg) : null;
            float iconSide = Math.min(th * 0.54f, tw * 0.42f);
            float ix = tx + (tw - iconSide) * 0.5f;
            float iy = ty + (th - iconSide) * 0.38f;
            if (dt != null && dt.isAddons) {
                float cx = ix + iconSide * 0.5f, cy = iy + iconSide * 0.5f, arm = iconSide * 0.34f;
                p.setStyle(Paint.Style.STROKE);
                p.setStrokeCap(Paint.Cap.ROUND);
                p.setStrokeWidth(4.2f);
                p.setColor(0xEEFFFFFF);
                c.drawLine(cx - arm, cy, cx + arm, cy, p);
                c.drawLine(cx, cy - arm, cx, cy + arm, p);
            } else if (bmp != null && !bmp.isRecycled()) {
                rTmp.set(ix, iy, ix + iconSide, iy + iconSide);
                c.drawBitmap(bmp, null, rTmp, bmpPaint);
            } else {
                drawVecIcon(c, "squares_four", ix, iy, Math.round(iconSide), 0xEEFFFFFF);
            }
            if (dt != null && !dt.name.isEmpty()) {
                drawFittedText(c, dt.name, tx + 6f, ty + th - 24f, tw - 12f, 20f, 11.5f, 0xEEFFFFFF, false, true);
            }
        }
    }

    private void drawVecIcon(Canvas c, String name, float x, float y, int size, int color) {
        String key = name + "#" + color;
        Drawable d = vecCache.get(key);
        if (d == null) {
            d = SidraIcons.get(getContext(), name, color);
            if (d != null) vecCache.put(key, d);
        }
        if (d != null) {
            d.setBounds(Math.round(x), Math.round(y), Math.round(x + size), Math.round(y + size));
            d.draw(c);
        }
    }

    private void drawFittedText(Canvas c, String s, float x, float y, float w, float h, float sz, int color, boolean bold, boolean center) {
        if (s == null || s.isEmpty() || w <= 4) return;
        tp.setTypeface(bold ? theme.bold() : theme.semibold());
        tp.setColor(color);
        tp.setTextSize(sz);
        float m = tp.measureText(s);
        if (m > w) {
            float min = Math.max(9f, sz * 0.68f);
            tp.setTextSize(Math.max(min, sz * (w - 2f) / m));
        }
        if (tp.measureText(s) > w) {
            int n = tp.breakText(s, true, Math.max(4f, w - tp.measureText("…")), null);
            s = s.substring(0, Math.max(0, n)) + "…";
        }
        tp.setTextAlign(center ? Paint.Align.CENTER : Paint.Align.LEFT);
        Paint.FontMetrics fm = tp.getFontMetrics();
        float cy = y + h * 0.5f - (fm.ascent + fm.descent) * 0.5f;
        c.drawText(s, center ? (x + w * 0.5f) : x, cy, tp);
    }

    private android.graphics.Typeface ornaments;

    /** an ayah's number inside its ornament, as in the Mushaf: the digits alone are set in the Hafs font, which draws it around them */
    private CharSequence numbered(String text) {
        if (text.indexOf('\u0671') < 0) return text;   // not from the Quran
        String plain = text.replace("\u06dd", "");      // an older TV sends the sign too
        if (ornaments == null) ornaments = android.graphics.Typeface.createFromAsset(getContext().getAssets(), "quran-font/MushafHafs.ttf");
        final android.graphics.Typeface face = ornaments;
        android.text.SpannableString out = new android.text.SpannableString(plain);
        java.util.regex.Matcher m = java.util.regex.Pattern.compile("[\\u0660-\\u0669]+").matcher(plain);
        while (m.find()) out.setSpan(new android.text.style.MetricAffectingSpan() {
            @Override public void updateDrawState(android.text.TextPaint p) { p.setTypeface(face); }
            @Override public void updateMeasureState(android.text.TextPaint p) { p.setTypeface(face); }
        }, m.start(), m.end(), android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        return out;
    }
}
