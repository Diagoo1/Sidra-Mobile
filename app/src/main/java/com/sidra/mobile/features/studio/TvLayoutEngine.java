package com.sidra.mobile.features.studio;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * Shared exact 1280x720 geometry & layout engine matching SIDRA TV's
 * MainActivity.java, StudioLayout.java, CardStudio.java, and Glass.java.
 *
 * Every coordinate is expressed in the TV's 1280x720 logical plane so the mobile
 * Visual TV Card Studio renders the EXACT positions, proportions, dock tiles,
 * clock column, weather/device column, cards, and Depth layout of the real TV.
 */
public final class TvLayoutEngine {
    public static final float W = 1280f;
    public static final float H = 720f;

    /** Exact TV MainActivity.SIZES table: {dockCount, tileW, tileH, shelfH, rowsPerRow, rw, rh, rgap, dockGap} */
    public static final int[][] SIZES = {
        {6, 170, 96, 132, 7, 146, 82, 24, 26},  // s
        {5, 203, 114, 150, 6, 170, 96, 28, 28}, // m
        {4, 240, 135, 171, 5, 208, 117, 32, 32} // l
    };

    /** Exact TV Glass.THEMES & Glass.TONES: {GOLD, LIGHT, SOFT} */
    public static final String[] THEMES = {"gold", "silver", "emerald", "rose"};
    public static final int[][] TONES = {
        {0xFFD9B25F, 0xFFF0D79A, 0xFFD9CDA8},
        {0xFFC3D1EA, 0xFFE8EFFB, 0xFFD3DBEA},
        {0xFF7DD3AE, 0xFFB8EAD4, 0xFFBCDDCE},
        {0xFFE9AF9F, 0xFFF6D3C9, 0xFFE8CEC6},
    };
    public static final int TV_TEXT = 0xFFF5F1E8;
    public static final int TV_SUB  = 0xB3F5F1E8;

    /** Exact TV CardStudio 11-card catalog */
    public static final int[] STUDIO_MAX_SPAN = {3, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2};
    public static final int[] STUDIO_DEF_SPAN = {2, 2, 1, 1, 1, 1, 1, 1, 1, 1, 1};
    public static final String[] STUDIO_NAMES_AR = {
        "مواقيت الصلاة", "القرآن الكريم", "الطقس", "الأذكار", "الساعة",
        "الصور", "إذاعات القرآن", "المشغّل الحالي", "التاريخ الهجري", "حالة الجهاز", "العدّ التنازلي"
    };
    public static final String[] STUDIO_NAMES_EN = {
        "Prayer times", "Quran", "Weather", "Adhkar", "Clock",
        "Photos", "Quran Radio", "Now playing", "Hijri date", "Device status", "Countdown"
    };
    public static final String[] STUDIO_ICONS = {
        "mosque", "book_open", "sun", "sparkle", "clock",
        "image", "broadcast", "play", "moon_stars", "hard_drives", "timer"
    };

    public static int[] themeTones(String themeName) {
        if (themeName != null) {
            for (int i = 0; i < THEMES.length; i++) {
                if (THEMES[i].equals(themeName)) return TONES[i];
            }
        }
        return TONES[0];
    }

    /** Exact MainActivity.place() coordinate mirroring rule for RTL (ar=true) vs LTR (ar=false). */
    public static float placeX(boolean ar, float x, float w) {
        return ar ? x : (W - x - w);
    }

    /** Exact MainActivity.sizes() computation including custom dock_count (4..12). */
    public static int[] dockSizes(String tiles, int dockCount) {
        int idx = "s".equals(tiles) ? 0 : "l".equals(tiles) ? 2 : 1;
        int[] size = SIZES[idx].clone();
        if (dockCount >= 4 && dockCount <= 12) {
            size[0] = dockCount;
            size[8] = Math.max(10, Math.min(26, 140 / dockCount));
            int avail = 1070 - (dockCount - 1) * size[8];
            int tw = Math.min(size[1], Math.max(76, avail / dockCount));
            int th = Math.round(tw * (9f / 16f));
            size[1] = tw;
            size[2] = th;
            size[3] = Math.min(size[3], th + 36);
        }
        return size;
    }

    public static int designShelf(String tiles) {
        int idx = "s".equals(tiles) ? 0 : "l".equals(tiles) ? 2 : 1;
        return 628 - SIZES[idx][3];
    }

    public static int designEdge(boolean showDock, String tiles) {
        return showDock ? designShelf(tiles) : 632;
    }

    /**
     * Exact port of TV's StudioLayout.java (encoder + decoder + slot rules)
     * so custom studio layouts saved from mobile pass PhoneDesign.validLayout() 100%.
     */
    public static final class StudioGrid {
        public static final int SLOTS = 6;
        public final List<Integer> first = new ArrayList<>();
        public final List<Integer> second = new ArrayList<>();
        public final int[] span = STUDIO_DEF_SPAN.clone();
        public boolean two;

        public StudioGrid copy() {
            StudioGrid g = new StudioGrid();
            g.first.addAll(first);
            g.second.addAll(second);
            System.arraycopy(span, 0, g.span, 0, span.length);
            g.two = two;
            return g;
        }

        public List<Integer> row(int id) { return second.contains(id) ? second : first; }
        public int used(List<Integer> r) { int n = 0; for (int i : r) n += span[i]; return n; }
        public boolean has(int id) { return first.contains(id) || second.contains(id); }

        public boolean add(int id, List<Integer> target) {
            if (has(id) || used(target) >= SLOTS || (target == second && !two)) return false;
            span[id] = Math.min(span[id], SLOTS - used(target));
            target.add(id);
            return true;
        }

        public boolean remove(int id) {
            if (first.size() + second.size() <= 1) return false;
            return first.remove(Integer.valueOf(id)) || second.remove(Integer.valueOf(id));
        }

        public boolean resize(int id, int delta) {
            int n = span[id] + delta;
            if (!has(id) || n < 1 || n > STUDIO_MAX_SPAN[id]) return false;
            List<Integer> r = row(id);
            if (used(r) + delta > SLOTS) {
                int other = -1;
                for (int i : r) if (i != id && span[i] > 1) { other = i; break; }
                if (other == -1) return false;
                span[other]--;
            }
            span[id] = n;
            return true;
        }

        public boolean move(int id, int dx, int dy) {
            List<Integer> r = row(id);
            int pos = r.indexOf(id);
            if (pos < 0) return false;
            if (dy != 0) {
                if (dy > 0) two = true;
                List<Integer> target = dy > 0 ? second : first;
                if (target == r || used(target) + span[id] > SLOTS) return false;
                r.remove(pos);
                target.add(Math.min(pos, target.size()), id);
                if (second.isEmpty()) two = false;
            } else {
                if (pos + dx < 0 || pos + dx >= r.size()) return false;
                Collections.swap(r, pos, pos + dx);
            }
            return true;
        }

        public String encode() {
            StringBuilder b = new StringBuilder(two ? "2" : "1");
            for (List<Integer> r : Arrays.asList(first, second)) {
                b.append('|');
                for (int i : r) b.append(Character.forDigit(i, 36)).append(span[i]);
            }
            return b.toString();
        }

        public static StudioGrid read(String value) {
            if (value == null || value.isEmpty()) return defaults();
            StudioGrid l = new StudioGrid();
            String[] sections = value.split(";");
            if (sections.length == 0) return defaults();
            String[] parts = sections[0].split("\\|", -1);
            if (parts.length != 3 || !parts[0].matches("[12]")) return defaults();
            l.two = parts[0].equals("2");
            for (int r = 1; r <= 2; r++) {
                String s = parts[r];
                if (s.length() % 2 != 0) return defaults();
                for (int p = 0; p < s.length(); p += 2) {
                    int id = Character.digit(s.charAt(p), 36);
                    int size = s.charAt(p + 1) - '0';
                    if (id < 0 || id >= STUDIO_MAX_SPAN.length || size < 1 || size > STUDIO_MAX_SPAN[id]) return defaults();
                    l.span[id] = size;
                    if (!l.add(id, r == 1 ? l.first : l.second) || l.span[id] != size) return defaults();
                }
            }
            return (l.first.isEmpty() && l.second.isEmpty()) ? defaults() : l;
        }

        public static StudioGrid defaults() {
            StudioGrid l = new StudioGrid();
            Collections.addAll(l.first, 2, 1, 0, 3);
            return l;
        }
    }
}
