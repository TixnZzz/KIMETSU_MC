package com.kimetsu.eternalnight.client.ui;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import org.joml.Matrix3x2fStack;

/**
 * Shared Taisho-era drawing kit for KIMETSU screens.
 *
 * <p>Everything is drawn with plain fills so it stays blocky and pixel-crisp:
 * washi paper, hand-brushed ink frames, hanko seals, kanji, ichimatsu checks,
 * seigaiha waves and enso brush rings. All patterns are seeded, so they do not
 * flicker between frames.</p>
 */
public final class TaishoUi {

    // Paper and ink.
    public static final int PAPER = 0xFFEBDDBE;
    public static final int PAPER_SHADE = 0xFFDCCAA4;
    public static final int PAPER_FIBER = 0xFFCDB78C;
    public static final int PAPER_DARK = 0xFFB8A27A;
    public static final int INK = 0xFF17120E;
    public static final int INK_SOFT = 0xFF3B3129;
    public static final int INK_FADE = 0xFF6E6152;
    public static final int WOOD = 0xFF4A2A18;
    public static final int WOOD_LIGHT = 0xFF7A4A28;
    public static final int GOLD = 0xFFD9A441;

    // Hanko seal red.
    public static final int HANKO = 0xFFB8261E;
    public static final int HANKO_DARK = 0xFF7C1510;
    public static final int HANKO_LIGHT = 0xFFE0503F;

    // Water Breathing (from docs/VFX_STYLE_GUIDE.md).
    public static final int WATER_CORE = 0xFFFFFFFF;
    public static final int WATER_LIGHT = 0xFFCDF2FF;
    public static final int WATER_MID = 0xFF5AC8FA;
    public static final int WATER_MID2 = 0xFF2896EB;
    public static final int WATER_DARK = 0xFF1E64DC;
    public static final int WATER_OUTLINE = 0xFF0C1640;

    // Flame Breathing (docs/art/VFX_STYLE_GUIDE.md section 2).
    public static final int FLAME_CORE = 0xFFFFFDF0;
    public static final int FLAME_LIGHT = 0xFFFFE27A;
    public static final int FLAME_MID = 0xFFFF9A1F;
    public static final int FLAME_MID2 = 0xFFEC6414;
    public static final int FLAME_DARK = 0xFFD8380E;
    public static final int FLAME_OUTLINE = 0xFF3A0A05;

    // Sun / flame (human side).
    public static final int SUN_LIGHT = 0xFFFFF4B8;
    public static final int SUN_MID = 0xFFFFC83C;
    public static final int SUN_DARK = 0xFFFF7A14;
    public static final int SUN_OUTLINE = 0xFF3A1A00;

    // Demon side.
    // Demon Thread art (VFX Silk + Blood palettes, VFX_STYLE_GUIDE): silk core/light/mid, blood mid/dark/outline.
    public static final int THREAD_CORE = 0xFFFFFFFF;
    public static final int THREAD_SILK = 0xFFF2ECF2;
    public static final int THREAD_SILK_MID = 0xFFC8B4CC;
    public static final int THREAD_RED = 0xFFE0203C;
    public static final int THREAD_RED_DARK = 0xFF8A0A1E;
    public static final int THREAD_OUTLINE = 0xFF24040A;

    public static final int BLOOD = 0xFFC0182B;
    public static final int BLOOD_LIGHT = 0xFFFF5A5F;
    public static final int BLOOD_DARK = 0xFF5A0A16;
    public static final int BLOOD_OUTLINE = 0xFF1E0408;

    // Slayer Corps checks (green / black ichimatsu).
    public static final int CHECK_GREEN = 0xFF1F6B4A;
    public static final int CHECK_BLACK = 0xFF101412;

    private static final String[] NUMERALS = {
            "一", "二", "三", "四", "五", "六", "七", "八", "九", "十", "十一"
    };

    private TaishoUi() {
    }

    // ---------------------------------------------------------------------
    // Small math helpers
    // ---------------------------------------------------------------------

    /** Cheap stable hash so patterns never flicker. */
    public static int hash(int x, int y, int seed) {
        int h = x * 374761393 + y * 668265263 + seed * 1442695041;
        h = (h ^ (h >>> 13)) * 1274126177;
        return h ^ (h >>> 16);
    }

    public static int withAlpha(int color, int alpha) {
        return (Math.max(0, Math.min(255, alpha)) << 24) | (color & 0x00FFFFFF);
    }

    public static int lerpColor(int a, int b, float t) {
        t = Math.max(0.0F, Math.min(1.0F, t));
        int aa = a >>> 24, ar = a >> 16 & 0xFF, ag = a >> 8 & 0xFF, ab = a & 0xFF;
        int ba = b >>> 24, br = b >> 16 & 0xFF, bg = b >> 8 & 0xFF, bb = b & 0xFF;
        return ((int) (aa + (ba - aa) * t) << 24)
                | ((int) (ar + (br - ar) * t) << 16)
                | ((int) (ag + (bg - ag) * t) << 8)
                | (int) (ab + (bb - ab) * t);
    }

    public static String numeral(int formId) {
        if (formId < 1 || formId > NUMERALS.length) {
            return String.valueOf(formId);
        }
        return NUMERALS[formId - 1];
    }

    // ---------------------------------------------------------------------
    // Text
    // ---------------------------------------------------------------------

    /** Draws text scaled around its top-centre (or top-left when not centred). */
    public static void text(GuiGraphics g, Font font, String text, float x, float y,
                            float scale, int color, boolean centered) {
        Matrix3x2fStack pose = g.pose();
        pose.pushMatrix();
        pose.translate(x, y);
        pose.scale(scale, scale);
        int offset = centered ? -font.width(text) / 2 : 0;
        g.drawString(font, text, offset, 0, color, false);
        pose.popMatrix();
    }

    /** Vertical kanji column, like a nobori banner. */
    public static void verticalText(GuiGraphics g, Font font, String text, int cx, int top,
                                    float scale, int color) {
        int step = Math.round(10 * scale);
        int i = 0;
        for (int cp : text.codePoints().toArray()) {
            text(g, font, new String(Character.toChars(cp)), cx, top + i * step, scale, color, true);
            i++;
        }
    }

    // ---------------------------------------------------------------------
    // Paper and frames
    // ---------------------------------------------------------------------

    /** Washi paper with soft edge shading and seeded fibres. */
    public static void washi(GuiGraphics g, int x, int y, int w, int h, int seed) {
        washi(g, x, y, w, h, seed, PAPER, PAPER_SHADE, PAPER_FIBER);
    }

    public static void washi(GuiGraphics g, int x, int y, int w, int h, int seed,
                             int base, int shade, int fiber) {
        if (w <= 0 || h <= 0) {
            return;
        }
        g.fill(x, y, x + w, y + h, base);

        // Aged edges.
        int edge = Math.max(2, Math.min(6, Math.min(w, h) / 6));
        g.fillGradient(x, y, x + w, y + edge, shade, withAlpha(shade, 0));
        g.fillGradient(x, y + h - edge, x + w, y + h, withAlpha(shade, 0), shade);
        g.fill(x, y, x + 1, y + h, shade);
        g.fill(x + w - 1, y, x + w, y + h, shade);

        // Fibres: short horizontal hairs and flecks.
        int count = Math.max(4, w * h / 70);
        for (int i = 0; i < count; i++) {
            int hv = hash(i, w + h, seed);
            int fx = x + Math.floorMod(hv, w);
            int fy = y + Math.floorMod(hv >>> 9, h);
            int len = 1 + Math.floorMod(hv >>> 18, 4);
            int c = (hv & 0x40) != 0 ? fiber : shade;
            g.fill(fx, fy, Math.min(x + w, fx + len), fy + 1, c);
        }
    }

    /**
     * Hand-brushed ink frame. Thickness wobbles along each edge and the strokes
     * overshoot at two corners, like a brush that was lifted late.
     */
    public static void inkFrame(GuiGraphics g, int x, int y, int w, int h, int thick, int color, int seed) {
        int seg = 3;
        for (int px = x; px < x + w; px += seg) {
            int end = Math.min(x + w, px + seg);
            int tt = thick + (Math.floorMod(hash(px, 1, seed), 3) == 0 ? 1 : 0);
            int tb = thick + (Math.floorMod(hash(px, 2, seed), 3) == 0 ? 1 : 0);
            g.fill(px, y, end, y + tt, color);
            g.fill(px, y + h - tb, end, y + h, color);
        }
        for (int py = y; py < y + h; py += seg) {
            int end = Math.min(y + h, py + seg);
            int tl = thick + (Math.floorMod(hash(3, py, seed), 3) == 0 ? 1 : 0);
            int tr = thick + (Math.floorMod(hash(4, py, seed), 3) == 0 ? 1 : 0);
            g.fill(x, py, x + tl, end, color);
            g.fill(x + w - tr, py, x + w, end, color);
        }
        // Brush overshoot.
        g.fill(x - 3, y, x, y + thick, color);
        g.fill(x - 5, y + (thick > 1 ? 1 : 0), x - 3, y + thick, withAlpha(color, 0x99));
        g.fill(x + w, y + h - thick, x + w + 3, y + h, color);
        g.fill(x + w + 3, y + h - thick, x + w + 5, y + h - (thick > 1 ? 1 : 0), withAlpha(color, 0x99));
    }

    /** Makimono scroll: washi body with dark wooden rollers on both ends. */
    public static void scroll(GuiGraphics g, int x, int y, int w, int h, int seed) {
        g.fill(x + 3, y + 3, x + w + 3, y + h + 3, 0x66000000);
        washi(g, x, y, w, h, seed);
        inkFrame(g, x + 3, y + 2, w - 6, h - 4, 1, INK_SOFT, seed + 7);
        roller(g, x - 5, y - 3, h + 6);
        roller(g, x + w - 1, y - 3, h + 6);
    }

    public static void roller(GuiGraphics g, int x, int y, int h) {
        g.fill(x, y, x + 6, y + h, WOOD);
        g.fill(x + 1, y, x + 3, y + h, WOOD_LIGHT);
        g.fill(x - 1, y, x + 7, y + 2, INK);
        g.fill(x - 1, y + h - 2, x + 7, y + h, INK);
        g.fill(x, y + 2, x + 6, y + 3, GOLD);
        g.fill(x, y + h - 3, x + 6, y + h - 2, GOLD);
    }

    // ---------------------------------------------------------------------
    // Seals and patterns
    // ---------------------------------------------------------------------

    /** Square red hanko seal with an uneven stamped border and a kanji. */
    public static void hanko(GuiGraphics g, Font font, int x, int y, int size, String kanji, int seed) {
        g.fill(x, y, x + size, y + size, HANKO);
        // Uneven stamp edge.
        for (int i = 0; i < size; i += 2) {
            if ((hash(i, 0, seed) & 3) == 0) g.fill(x + i, y, x + i + 1, y + 1, HANKO_LIGHT);
            if ((hash(i, 1, seed) & 3) == 0) g.fill(x + i, y + size - 1, x + i + 1, y + size, HANKO_DARK);
        }
        int inset = Math.max(1, size / 8);
        int inner = withAlpha(PAPER, 0xCC);
        g.fill(x + inset, y + inset, x + size - inset, y + inset + 1, inner);
        g.fill(x + inset, y + size - inset - 1, x + size - inset, y + size - inset, inner);
        g.fill(x + inset, y + inset, x + inset + 1, y + size - inset, inner);
        g.fill(x + size - inset - 1, y + inset, x + size - inset, y + size - inset, inner);

        float scale = Math.max(1.0F, (size - inset * 2 - 2) / 9.0F);
        float glyphH = 8 * scale;
        text(g, font, kanji, x + size / 2.0F, y + (size - glyphH) / 2.0F + scale * 0.5F, scale, PAPER, true);
    }

    /** Ichimatsu checker pattern. */
    public static void checker(GuiGraphics g, int x, int y, int w, int h, int cell, int a, int b) {
        for (int py = 0; py < h; py += cell) {
            for (int px = 0; px < w; px += cell) {
                int c = ((px / cell + py / cell) & 1) == 0 ? a : b;
                g.fill(x + px, y + py, x + Math.min(w, px + cell), y + Math.min(h, py + cell), c);
            }
        }
    }

    /** Seigaiha wave pattern clipped to a rectangle; drawn as pixel arcs. */
    public static void seigaiha(GuiGraphics g, int x, int y, int w, int h, int r, int color, int scrollPx) {
        g.enableScissor(x, y, x + w, y + h);
        int rowStep = Math.max(2, r / 2);
        int row = 0;
        for (int cy = y - r; cy < y + h + r; cy += rowStep, row++) {
            int shift = (row & 1) == 0 ? 0 : r;
            for (int cx = x - 2 * r + shift + Math.floorMod(scrollPx, 2 * r); cx < x + w + 2 * r; cx += 2 * r) {
                for (int ring = r; ring > 1; ring -= 3) {
                    arc(g, cx, cy + r, ring, color);
                }
            }
        }
        g.disableScissor();
    }

    private static void arc(GuiGraphics g, int cx, int cy, int r, int color) {
        int steps = Math.max(6, r * 3);
        int lastX = Integer.MIN_VALUE, lastY = Integer.MIN_VALUE;
        for (int i = 0; i <= steps; i++) {
            double a = Math.PI + Math.PI * i / steps;
            int px = cx + (int) Math.round(Math.cos(a) * r);
            int py = cy + (int) Math.round(Math.sin(a) * r);
            if (px != lastX || py != lastY) {
                g.fill(px, py, px + 1, py + 1, color);
                lastX = px;
                lastY = py;
            }
        }
    }

    /**
     * Spider web: spokes from the top-left corner and stepped rings, the Thread
     * art's pattern (Water uses {@link #seigaiha}). {@code phase} makes the
     * rings creep outward.
     */
    public static void spiderWeb(GuiGraphics g, int x, int y, int w, int h, int color, int phase) {
        g.enableScissor(x, y, x + w, y + h);
        int ox = x + 1;
        int oy = y + 1;
        int reach = w + h;
        for (int k = 0; k < 5; k++) {
            double a = Math.PI * 0.5D * k / 4.0D;
            for (int d = 0; d < reach; d++) {
                int px = ox + (int) Math.round(Math.cos(a) * d);
                int py = oy + (int) Math.round(Math.sin(a) * d);
                g.fill(px, py, px + 1, py + 1, color);
            }
        }
        for (int r = 4 + Math.floorMod(phase, 6); r < reach; r += 6) {
            for (int k = 0; k < 4; k++) {
                double a0 = Math.PI * 0.5D * k / 4.0D;
                double a1 = Math.PI * 0.5D * (k + 1) / 4.0D;
                // Straight (sagging a little) strand between two spokes: threads, not arcs.
                for (int i = 0; i <= r; i++) {
                    double t = i / (double) r;
                    double sag = Math.sin(t * Math.PI) * r * 0.08D;
                    double px = Math.cos(a0) * r * (1 - t) + Math.cos(a1) * r * t - sag * 0.7D;
                    double py = Math.sin(a0) * r * (1 - t) + Math.sin(a1) * r * t - sag * 0.7D;
                    int ix = ox + (int) Math.round(px);
                    int iy = oy + (int) Math.round(py);
                    g.fill(ix, iy, ix + 1, iy + 1, color);
                }
            }
        }
        g.disableScissor();
    }

    /** Filled pixel disc. */
    public static void disc(GuiGraphics g, int cx, int cy, int r, int step, int color) {
        for (int dy = -r; dy < r; dy += step) {
            double mid = dy + step / 2.0;
            int half = (int) Math.round(Math.sqrt(Math.max(0, r * r - mid * mid)));
            g.fill(cx - half, cy + dy, cx + half, cy + dy + step, color);
        }
    }

    /**
     * Enso brush ring. Heavy where the brush lands, thinning to a dry,
     * broken tail. Angles are in radians; {@code span} below 2π leaves a gap.
     */
    public static void enso(GuiGraphics g, int cx, int cy, int r, int thick, double start, double span,
                            int color, int seed) {
        int steps = (int) Math.max(24, r * span / 1.6);
        for (int i = 0; i <= steps; i++) {
            double t = i / (double) steps;
            double a = start + span * t;
            double profile = t < 0.12 ? 0.55 + t / 0.12 * 0.45 : 1.0 - Math.max(0, t - 0.55) / 0.45 * 0.75;
            int size = Math.max(1, (int) Math.round(thick * profile));
            if (t > 0.82 && (hash(i, 7, seed) & 3) == 0) {
                continue; // dry brush
            }
            int wobble = (hash(i / 4, 3, seed) & 1);
            int px = cx + (int) Math.round(Math.cos(a) * (r + wobble));
            int py = cy + (int) Math.round(Math.sin(a) * (r + wobble));
            g.fill(px - size / 2, py - size / 2, px - size / 2 + size, py - size / 2 + size, color);
        }
    }

    /** Horizontal brush stroke that tapers out to the right. */
    public static void brushStroke(GuiGraphics g, int x, int y, int w, int thick, int color, int seed) {
        for (int px = 0; px < w; px += 2) {
            double t = px / (double) Math.max(1, w);
            int size = Math.max(1, (int) Math.round(thick * (t < 0.1 ? 0.7 + t * 3 : 1.0 - Math.max(0, t - 0.6) * 1.8)));
            if (t > 0.85 && (hash(px, 9, seed) & 1) == 0) {
                continue;
            }
            int off = (hash(px / 6, 4, seed) & 1);
            g.fill(x + px, y + off, x + px + 2, y + off + size, color);
        }
    }

    /** Vertical brush stroke with wobble, used as a seam. */
    public static void verticalBrush(GuiGraphics g, int cx, int y0, int y1, int thick, int color, int seed) {
        for (int py = y0; py < y1; py += 3) {
            int wob = Math.floorMod(hash(py / 9, 5, seed), 2);
            int t = thick + ((hash(py, 6, seed) & 3) == 0 ? 1 : 0);
            g.fill(cx - t / 2 + wob, py, cx - t / 2 + wob + t, Math.min(y1, py + 3), color);
        }
    }
}
