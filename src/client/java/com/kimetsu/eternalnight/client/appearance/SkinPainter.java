package com.kimetsu.eternalnight.client.appearance;

import com.kimetsu.eternalnight.character.Appearance;
import com.mojang.blaze3d.platform.NativeImage;

/**
 * Paints a 64x64 player skin from an {@link Appearance}: skin tone, an anime
 * face, an anime hairstyle and an everyday Taisho-era outfit.
 *
 * <p>Everything is plain pixels in code (no texture files), so every
 * combination works and the look stays blocky like the rest of the game.
 * Base layers are opaque; the outer layers (hat, jacket, sleeves, pants) only
 * hold hair volume, loose sleeves, haori and hakama.</p>
 *
 * <p>Face coordinates follow the skin net: on every side face x runs left to
 * right as seen from outside, y runs top to bottom.</p>
 */
public final class SkinPainter {

    enum Face { TOP, BOTTOM, RIGHT, FRONT, LEFT, BACK }

    /** Colour for one pixel of a face; 0 = leave as is (transparent on overlays). */
    @FunctionalInterface
    interface Brush {
        int color(Face face, int x, int y, int faceW, int faceH);
    }

    private static final int LASH = 0xFF1B1416;
    private static final int WHITE = 0xFFF4F0EA;
    private static final int CLOTH_WHITE = 0xFFEDE6D6;
    private static final int TABI = 0xFFF2EEE4;
    private static final int ZORI = 0xFF3A2A20;
    private static final int GETA = 0xFF7A5434;
    private static final int BOOT = 0xFF33221A;
    private static final int SHOE = 0xFF1E1A1A;
    private static final int HAKAMA_GREY = 0xFF3A3840;
    private static final int TIE_RED = 0xFF8E1E26;
    private static final int RIBBON = 0xFFC8283A;

    private final Appearance a;
    private final NativeImage img;
    private final int skin;
    private final int hair;
    private final int cloth;
    private final int armW;

    private SkinPainter(NativeImage img, Appearance a) {
        this.a = a;
        this.img = img;
        this.skin = Appearance.SKIN_TONES[a.skin];
        this.hair = Appearance.HAIR_COLOURS[a.hairColour];
        this.cloth = Appearance.OUTFIT_COLOURS[a.outfitColour];
        this.armW = a.female() ? 3 : 4;
    }

    /** Clears the image and paints the whole skin. */
    public static void paint(NativeImage img, Appearance appearance) {
        for (int y = 0; y < 64; y++) {
            for (int x = 0; x < 64; x++) {
                img.setPixel(x, y, 0);
            }
        }
        new SkinPainter(img, appearance.copy().clamp(true)).paintAll();
    }

    private void paintAll() {
        // Base layers.
        box(0, 0, 8, 8, 8, this::head);
        box(16, 16, 8, 12, 4, this::torso);
        box(40, 16, armW, 12, 4, (f, x, y, w, h) -> arm(f, x, y, w, true));
        box(32, 48, armW, 12, 4, (f, x, y, w, h) -> arm(f, x, y, w, false));
        box(0, 16, 4, 12, 4, (f, x, y, w, h) -> leg(f, x, y, true));
        box(16, 48, 4, 12, 4, (f, x, y, w, h) -> leg(f, x, y, false));

        // Outer layers.
        box(32, 0, 8, 8, 8, this::hairOuter);
        box(16, 32, 8, 12, 4, this::torsoOuter);
        box(40, 32, armW, 12, 4, (f, x, y, w, h) -> sleeveOuter(f, x, y, w));
        box(48, 48, armW, 12, 4, (f, x, y, w, h) -> sleeveOuter(f, x, y, w));
        box(0, 32, 4, 12, 4, (f, x, y, w, h) -> legOuter(f, x, y));
        box(0, 48, 4, 12, 4, (f, x, y, w, h) -> legOuter(f, x, y));
    }

    /** Paints every face of a cube laid out the vanilla way at (u, v). */
    private void box(int u, int v, int w, int h, int d, Brush brush) {
        face(u + d, v, w, d, Face.TOP, brush);
        face(u + d + w, v, w, d, Face.BOTTOM, brush);
        face(u, v + d, d, h, Face.RIGHT, brush);
        face(u + d, v + d, w, h, Face.FRONT, brush);
        face(u + d + w, v + d, d, h, Face.LEFT, brush);
        face(u + d + w + d, v + d, w, h, Face.BACK, brush);
    }

    private void face(int x0, int y0, int w, int h, Face face, Brush brush) {
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                int c = brush.color(face, x, y, w, h);
                if (c != 0) {
                    img.setPixel(x0 + x, y0 + y, c);
                }
            }
        }
    }

    // ---------------------------------------------------------------------
    // Colour helpers
    // ---------------------------------------------------------------------

    static int shade(int c, float f) {
        int r = Math.min(255, (int) ((c >> 16 & 0xFF) * f));
        int g = Math.min(255, (int) ((c >> 8 & 0xFF) * f));
        int b = Math.min(255, (int) ((c & 0xFF) * f));
        return 0xFF000000 | r << 16 | g << 8 | b;
    }

    static int mix(int c1, int c2, float t) {
        int r = (int) ((c1 >> 16 & 0xFF) * (1 - t) + (c2 >> 16 & 0xFF) * t);
        int g = (int) ((c1 >> 8 & 0xFF) * (1 - t) + (c2 >> 8 & 0xFF) * t);
        int b = (int) ((c1 & 0xFF) * (1 - t) + (c2 & 0xFF) * t);
        return 0xFF000000 | r << 16 | g << 8 | b;
    }

    private static boolean light(int c) {
        return (c >> 16 & 0xFF) * 3 + (c >> 8 & 0xFF) * 6 + (c & 0xFF) > 1500;
    }

    /** A second cloth colour that reads against the main one. */
    private int accent() {
        return light(cloth) ? 0xFF2B2A3A : mix(cloth, CLOTH_WHITE, 0.72F);
    }

    /** Dark hakama that never matches the kimono colour. */
    private int hakama() {
        return a.outfitColour == 1 ? 0xFF2B3050 : 0xFF6A1E2A;
    }

    /** Position around a body part: right, front, left, back in one strip. */
    private static int around(Face f, int x, int w, int d) {
        return switch (f) {
            case RIGHT -> x;
            case FRONT -> d + x;
            case LEFT -> d + w + x;
            case BACK -> d + w + d + x;
            default -> x;
        };
    }

    // ---------------------------------------------------------------------
    // Head: skin, face, hair
    // ---------------------------------------------------------------------

    private int head(Face f, int x, int y, int w, int h) {
        int c = hairBase(f, x, y);
        if (c != 0) {
            return c;
        }
        if (f == Face.FRONT) {
            int fc = faceFeature(x, y);
            if (fc != 0) {
                return fc;
            }
        }
        if (f == Face.BOTTOM) {
            return shade(skin, 0.82F);
        }
        // Soft shadow under the hairline and at the jaw.
        if (y == 7 && f != Face.TOP) {
            return shade(skin, 0.92F);
        }
        return skin;
    }

    private int faceFeature(int x, int y) {
        int iris = Appearance.EYE_COLOURS[a.eyeColour];
        int irisDark = shade(iris, 0.62F);
        int irisLight = mix(iris, WHITE, 0.45F);
        boolean leftEye = x == 1 || x == 2;
        boolean rightEye = x == 5 || x == 6;
        boolean outer = x == 1 || x == 6;
        boolean eye = leftEye || rightEye;
        int brow = shade(hair, 0.7F);

        // Brows.
        if (y == 3 && eye) {
            if (a.eyes == 1) { // sharp: only the inner, lower end shows
                return outer ? 0 : shade(hair, 0.55F);
            }
            if (a.eyes == 2) { // gentle: thin, raised (drawn lighter)
                return outer ? mix(brow, skin, 0.4F) : 0;
            }
            return brow;
        }
        // Female lash flick at the outer corners.
        if (a.female() && y == 4 && (x == 0 || x == 7) && a.eyes != 2) {
            return LASH;
        }
        if (eye) {
            switch (a.eyes) {
                case 0 -> { // Round: lash, then white + iris
                    if (y == 4) return LASH;
                    if (y == 5) return outer ? WHITE : iris;
                }
                case 1 -> { // Sharp: narrow, dark iris
                    if (y == 4) return outer ? skin : LASH;
                    if (y == 5) return outer ? LASH : irisDark;
                }
                case 2 -> { // Gentle: half lidded
                    if (y == 4) return 0;
                    if (y == 5) return outer ? LASH : iris;
                }
                case 3 -> { // Wide: 2x2 iris with a highlight
                    if (y == 4) return LASH;
                    if (y == 5) return outer ? irisLight : iris;
                    if (y == 6) return outer ? iris : irisDark;
                }
                default -> { // Demon slit: iris with a black slit pupil
                    if (y == 4) return LASH;
                    if (y == 5) return outer ? iris : 0xFF0A0606;
                    if (y == 6) return outer ? irisDark : 0xFF0A0606;
                }
            }
        }
        // Wide / demon eyes push the inner corner white down a row.
        if (a.eyes == 3 && y == 6 && (x == 2 || x == 5)) {
            return WHITE;
        }
        // Mouth.
        if (y == 7 && (x == 3 || x == 4)) {
            return a.female() ? mix(skin, 0xFFC0505A, 0.45F) : shade(skin, 0.72F);
        }
        return 0;
    }

    /** Hair on the head itself. 0 = skin shows. */
    private int hairBase(Face f, int x, int y) {
        int main = hair;
        int dark = shade(hair, 0.72F);
        int hi = mix(hair, 0xFFFFFFFF, 0.35F);
        int style = a.hair;

        switch (f) {
            case TOP -> {
                // Parting line or crown whorl, in the darker tone.
                if ((style == 2 && x == 2) || (style == 4 && x == 4 && y < 6)) return dark;
                return (x + y * 3) % 7 == 0 ? dark : main;
            }
            case BOTTOM -> {
                return 0;
            }
            case BACK -> {
                int len = switch (style) {
                    case 0 -> 6;   // short crop
                    case 1 -> 7;   // spiky
                    case 2 -> 6;
                    case 7 -> 7;   // bob
                    default -> 8;  // long
                };
                if (y >= len) return 0;
                if (y == 1 && x % 3 == 1) return hi; // anime shine band
                return y == len - 1 || x == 0 || x == 7 ? dark : main;
            }
            case RIGHT, LEFT -> {
                // x near the back: RIGHT x=0, LEFT x=7.
                int back = f == Face.RIGHT ? 7 - x : x;   // 0 = front edge, 7 = back edge
                int len = switch (style) {
                    case 0 -> back >= 4 ? 5 : 3;
                    case 1 -> back >= 3 ? 6 : 3;
                    case 2 -> back >= 3 ? 5 : 4;
                    case 3 -> 7;
                    case 4 -> 8;
                    case 5 -> back >= 4 ? 5 : 3;
                    case 6 -> back >= 3 ? 6 : 4;
                    default -> 7; // bob
                };
                if (style == 1 && back < 3 && y == 3 && back == 1) return dark; // sideburn spike
                if (y >= len) return 0;
                if (y == 1 && back % 3 == 2) return hi;
                return y == len - 1 ? dark : main;
            }
            case FRONT -> {
                if (y <= 1) {
                    if (y == 0 && (x == 2 || x == 5)) return hi;
                    return main;
                }
                boolean on = switch (style) {
                    case 0 -> y == 2 && (x <= 1 || x >= 6 || x == 3);
                    case 1 -> (y == 2 && x != 1 && x != 4 && x != 6) || (y == 3 && (x == 2 || x == 5));
                    case 2 -> (y == 2 && x <= 5) || (y == 3 && x <= 2 && x != 1) || (y == 4 && x == 0);
                    case 3 -> (y == 2 && x != 3) || (y == 3 && (x == 0 || x == 2 || x == 5 || x == 7))
                            || (y >= 4 && y <= 6 && (x == 0 || x == 7));
                    case 4 -> y == 2 || (y >= 3 && (x == 0 || x == 7));
                    case 5 -> y == 2 && (x <= 1 || x >= 5);
                    case 6 -> y == 2 && (x == 0 || x == 7 || x == 2 || x == 5);
                    default -> y == 2 && x != 4 || (y >= 3 && y <= 6 && (x == 0 || x == 7));
                };
                if (!on) return 0;
                return y >= 3 ? dark : main;
            }
        }
        return 0;
    }

    /** Hat layer: volume, spikes and tied-up hair. 0 = transparent. */
    private int hairOuter(Face f, int x, int y, int w, int h) {
        int c = hairOuterStyle(f, x, y);
        if (c != 0 || a.hair == 1) {
            return c;
        }
        // Every style gets a soft crown of volume, like anime hair.
        return switch (f) {
            case TOP -> (x + y) % 6 == 0 ? mix(hair, 0xFFFFFFFF, 0.35F) : hair;
            case FRONT -> y == 0 ? hair : 0;
            case BACK, RIGHT, LEFT -> y <= 1 ? hair : 0;
            default -> 0;
        };
    }

    private int hairOuterStyle(Face f, int x, int y) {
        int main = hair;
        int dark = shade(hair, 0.72F);
        int hi = mix(hair, 0xFFFFFFFF, 0.35F);
        switch (a.hair) {
            case 0 -> { // Short crop: a thin cap on top only.
                return f == Face.TOP ? ((x + y) % 5 == 0 ? hi : main) : 0;
            }
            case 1 -> { // Spiky: jagged crown everywhere.
                if (f == Face.TOP) return (x * 3 + y) % 4 == 0 ? hi : main;
                if (f == Face.FRONT) return y == 0 && x % 2 == 0 ? main : 0;
                if (f == Face.BACK) return y <= 3 && (y < 2 || (x + y) % 2 == 0) ? (y == 3 ? dark : main) : 0;
                if (f == Face.RIGHT || f == Face.LEFT) return (y == 0 && x % 2 == 1) || (y == 1 && x % 3 == 0) ? main : 0;
                return 0;
            }
            case 2 -> { // Swept fringe: one long lock over the brow.
                if (f == Face.TOP) return y >= 4 ? main : 0;
                if (f == Face.FRONT) return (y <= 2 && x <= 4) || (y == 3 && x <= 1) ? (y == 0 ? hi : main) : 0;
                return 0;
            }
            case 3 -> { // Wild mane: big messy outline.
                if (f == Face.TOP) return (x + y * 2) % 5 == 0 ? hi : main;
                if (f == Face.FRONT) return (y == 0 && x % 2 == 1) || ((x == 0 || x == 7) && y <= 6 && y % 2 == 0) ? main : 0;
                if (f == Face.BACK) return (y < 7 || x % 2 == 0) ? (y >= 6 ? dark : main) : 0;
                if (f == Face.RIGHT || f == Face.LEFT) {
                    int back = f == Face.RIGHT ? 7 - x : x;
                    return (y <= 6 && (back >= 3 || y % 2 == 0)) ? main : 0;
                }
                return 0;
            }
            case 4 -> { // Hime cut: neat straight volume and side locks.
                if (f == Face.TOP) return main;
                if (f == Face.BACK) return main;
                if (f == Face.RIGHT || f == Face.LEFT) return y >= 1 ? main : 0;
                if (f == Face.FRONT) return y <= 2 || ((x == 0 || x == 7) && y <= 7) ? main : 0;
                return 0;
            }
            case 5 -> { // High ponytail: tied bunch high on the back of the head.
                if (f == Face.BACK) {
                    if (y == 1 && (x == 3 || x == 4)) return RIBBON;
                    return (x >= 2 && x <= 5 && y >= 1 && y <= 7) ? (x == 2 || x == 5 ? dark : main) : 0;
                }
                if (f == Face.TOP) return y <= 2 ? main : 0;
                return 0;
            }
            case 6 -> { // Low tail: tie at the nape.
                if (f == Face.BACK) {
                    if (y == 7 && (x == 3 || x == 4)) return RIBBON;
                    return 0;
                }
                return 0;
            }
            default -> { // Bob: rounded flare at the bottom.
                if (f == Face.TOP) return main;
                if (f == Face.BACK) return y >= 4 && y <= 6 ? (y == 6 ? dark : main) : 0;
                if (f == Face.RIGHT || f == Face.LEFT) return y >= 4 && y <= 6 ? (y == 6 ? dark : main) : 0;
                if (f == Face.FRONT) return (x == 0 || x == 7) && y >= 4 && y <= 6 ? dark : 0;
                return 0;
            }
        }
    }

    /** Long hair and tails down the back (jacket layer, painted over the outfit). */
    private int hairOnBack(Face f, int x, int y) {
        int main = hair;
        int dark = shade(hair, 0.72F);
        switch (a.hair) {
            case 3 -> { // wild mane reaches the shoulders
                if (f == Face.BACK && (y <= 1 || (y == 2 && x % 2 == 0))) return y == 2 ? dark : main;
                return 0;
            }
            case 4 -> { // hime cut: straight curtain to mid back
                if (f == Face.BACK && y <= 7) return y == 7 ? dark : (x == 0 || x == 7 ? dark : main);
                if ((f == Face.RIGHT || f == Face.LEFT) && y <= 2) return main;
                return 0;
            }
            case 5 -> { // ponytail falls from high up
                if (f == Face.BACK && (x == 3 || x == 4) && y <= 6) return y == 6 ? dark : main;
                return 0;
            }
            case 6 -> { // low tail down to the waist
                if (f == Face.BACK && (x == 3 || x == 4) && y <= 8) return y >= 7 ? dark : main;
                return 0;
            }
            default -> {
                return 0;
            }
        }
    }

    // ---------------------------------------------------------------------
    // Outfits
    // ---------------------------------------------------------------------

    /** Kimono V collar on the front: skin at the throat, a white under-collar, then cloth. */
    private int collarV(int x, int y, int kimono, int under) {
        if (y <= 1) {
            if (x == 3 || x == 4) return skin;
            if (x == 2 || x == 5) return under;
        }
        if (y == 2 && (x == 3 || x == 4)) return under;
        if (y == 3 && x == 3) return under; // left side laps over right
        return kimono;
    }

    private int torso(Face f, int x, int y, int w, int h) {
        int c = cloth;
        int d = shade(cloth, 0.72F);
        int acc = accent();
        int ar = around(f, x, w, 4);

        switch (a.outfit) {
            case 0 -> { // Kimono & Hakama
                if (y >= 7) {
                    if (y == 7) return shade(HAKAMA_GREY, 1.25F); // himo ties
                    return (ar % 3 == 0) ? shade(HAKAMA_GREY, 0.8F) : HAKAMA_GREY;
                }
                if (f == Face.FRONT) return collarV(x, y, c, CLOTH_WHITE);
                return y == 0 && f == Face.BACK ? CLOTH_WHITE : c;
            }
            case 1 -> { // Haori over a dark kimono, open front
                int inner = 0xFF2A2830;
                if (f == Face.FRONT) {
                    if (x == 3 || x == 4) {
                        if (y <= 1) return skin;
                        if (y == 2) return CLOTH_WHITE;
                        if (y >= 8) return HAKAMA_GREY;
                        return inner;
                    }
                    if (x == 2 || x == 5) return d; // haori lapel band
                    return pattern(x, y, c);
                }
                if (f == Face.TOP || f == Face.BOTTOM) return c;
                return y == 0 && f == Face.BACK ? d : pattern(ar, y, c);
            }
            case 2 -> { // Yukata with obi
                if (y == 6 || y == 7) {
                    int obi = acc;
                    return f == Face.BACK && y == 6 && (ar % 5 == 1) ? shade(obi, 1.2F) : obi;
                }
                if (f == Face.FRONT && y <= 4) return collarV(x, y, flowers(x, y, c), d);
                return flowers(ar, y, c);
            }
            case 3 -> { // Shosei: stand-collar shirt, kasuri kimono, striped hakama
                if (y == 0 || (y == 1 && f == Face.FRONT && (x == 3 || x == 4))) return CLOTH_WHITE;
                if (y >= 7) {
                    if (y == 7) return 0xFF4A4650;
                    return ar % 2 == 0 ? 0xFF4C4A54 : 0xFF33313A;
                }
                if (f == Face.FRONT && (x == 3 || x == 4) && y <= 3) return y == 1 ? CLOTH_WHITE : d;
                return kasuri(ar, y, c);
            }
            case 4 -> { // Haikara: arrow-feather kimono, high hakama
                int hk = hakama();
                if (y >= 5) {
                    if (y == 5) return shade(hk, 1.3F);
                    return ar % 3 == 0 ? shade(hk, 0.8F) : hk;
                }
                if (f == Face.FRONT && y <= 3) return collarV(x, y, yagasuri(x, y, c), CLOTH_WHITE);
                return yagasuri(ar, y, c);
            }
            default -> { // Western suit
                if (f == Face.FRONT) {
                    if ((x == 3 || x == 4) && y >= 1 && y <= 6) return TIE_RED;
                    if (x >= 2 && x <= 5 && y <= 4) return y == 0 && (x == 3 || x == 4) ? skin : CLOTH_WHITE;
                    if ((x == 2 && y <= 6) || (x == 5 && y <= 6)) return d; // lapels
                    if (x == 3 && (y == 8 || y == 10)) return shade(c, 0.5F); // buttons
                    return c;
                }
                if (y == 0 && f == Face.BACK) return CLOTH_WHITE;
                return c;
            }
        }
    }

    /** Small repeat pattern for a haori. */
    private static int pattern(int x, int y, int c) {
        return (x + y * 2) % 4 == 0 && y % 2 == 0 ? mix(c, 0xFFFFFFFF, 0.3F) : c;
    }

    /** Scattered pale flowers for a yukata. */
    private static int flowers(int x, int y, int c) {
        int k = (x * 5 + y * 3) % 9;
        if (k == 0) return mix(c, 0xFFFFFFFF, 0.65F);
        if (k == 4 && y % 2 == 1) return mix(c, 0xFFFFFFFF, 0.35F);
        return c;
    }

    /** Kasuri: tiny white ticks. */
    private static int kasuri(int x, int y, int c) {
        return (x % 3 == 0 && y % 3 == 1) ? mix(c, 0xFFFFFFFF, 0.55F) : c;
    }

    /** Yagasuri: arrow feathers in columns (chevrons). */
    private static int yagasuri(int x, int y, int c) {
        int col = x % 4;
        int band = (x / 4) % 2;
        int row = (y + (col == 1 || col == 2 ? 0 : 1)) % 3;
        int light = mix(c, 0xFFFFFFFF, 0.7F);
        return (band == 0 ? row == 0 : row == 2) ? light : (band == 0 ? c : shade(c, 0.85F));
    }

    private int torsoOuter(Face f, int x, int y, int w, int h) {
        int hairPx = hairOnBack(f, x, y);
        if (hairPx != 0) {
            return hairPx;
        }
        int c = cloth;
        int d = shade(cloth, 0.72F);
        switch (a.outfit) {
            case 1 -> { // haori adds thickness on sides, back and front panels
                if (f == Face.FRONT) return (x <= 1 || x >= 6) ? pattern(x, y, c) : (x == 2 || x == 5 ? d : 0);
                if (f == Face.TOP || f == Face.BOTTOM) return 0;
                return y >= 1 ? pattern(around(f, x, w, 4), y, c) : 0;
            }
            case 0, 3, 4 -> { // hakama flare from the waist
                int top = a.outfit == 4 ? 6 : 8;
                if (y < top || f == Face.TOP || f == Face.BOTTOM) return 0;
                if (a.outfit == 3) return around(f, x, w, 4) % 2 == 0 ? 0xFF4C4A54 : 0xFF33313A;
                return a.outfit == 4 ? hakama() : HAKAMA_GREY;
            }
            default -> {
                return 0;
            }
        }
    }

    private int arm(Face f, int x, int y, int w, boolean right) {
        int c = cloth;
        int d = shade(cloth, 0.72F);
        if (f == Face.BOTTOM) return skin;
        int sleeveEnd = switch (a.outfit) {
            case 2 -> 7;   // yukata: forearm shows
            case 5 -> 9;   // suit: cuff at 9
            default -> 9;
        };
        if (a.outfit == 5 && y == 9) return CLOTH_WHITE;
        if (y > sleeveEnd || (a.outfit == 5 && y > 9)) {
            return y == 11 ? shade(skin, 0.9F) : skin;
        }
        if (f == Face.TOP) return a.outfit == 1 ? c : (a.outfit == 2 ? flowers(x, y, c) : c);
        int ar = around(f, x, w, 4);
        return switch (a.outfit) {
            case 0 -> y == sleeveEnd ? d : c;
            case 1 -> y == sleeveEnd ? d : pattern(ar, y, c);
            case 2 -> flowers(ar, y, c);
            case 3 -> y == sleeveEnd ? CLOTH_WHITE : kasuri(ar, y, c);
            case 4 -> yagasuri(ar, y, c);
            default -> y == 0 ? d : c;
        };
    }

    /** Loose kimono and haori sleeves hang out past the arm. */
    private int sleeveOuter(Face f, int x, int y, int w) {
        if (a.outfit == 5 || a.outfit == 2 && y > 6) return 0;
        if (f == Face.TOP || f == Face.BOTTOM) return 0;
        if (y < 2 || y > 8) return 0;
        int ar = around(f, x, w, 4);
        int c = cloth;
        return switch (a.outfit) {
            case 1 -> pattern(ar, y, c);
            case 2 -> flowers(ar, y, c);
            case 3 -> kasuri(ar, y, c);
            case 4 -> yagasuri(ar, y, c);
            default -> y == 8 ? shade(c, 0.72F) : c;
        };
    }

    private int leg(Face f, int x, int y, boolean right) {
        int ar = around(f, x, 4, 4);
        switch (a.outfit) {
            case 0, 1 -> { // grey hakama, white tabi and zori
                if (f == Face.BOTTOM) return ZORI;
                if (y == 11) return f == Face.FRONT && (x == 1 || x == 2) ? ZORI : TABI;
                if (y == 10) return TABI;
                return ar % 3 == 0 ? shade(HAKAMA_GREY, 0.8F) : HAKAMA_GREY;
            }
            case 2 -> { // yukata hem, bare ankles, geta
                if (f == Face.BOTTOM) return GETA;
                if (y == 11) return GETA;
                if (y == 10) return skin;
                return flowers(ar, y, cloth);
            }
            case 3 -> { // striped hakama, geta
                if (f == Face.BOTTOM) return GETA;
                if (y == 11) return GETA;
                if (y == 10) return TABI;
                return ar % 2 == 0 ? 0xFF4C4A54 : 0xFF33313A;
            }
            case 4 -> { // hakama to the shin, lace-up boots
                if (f == Face.BOTTOM) return BOOT;
                if (y >= 8) return (f == Face.FRONT && x == 1 && y % 2 == 0 && y < 11) ? 0xFF8A7056 : BOOT;
                int hk = hakama();
                return ar % 3 == 0 ? shade(hk, 0.8F) : hk;
            }
            default -> { // trousers and shoes
                if (f == Face.BOTTOM) return SHOE;
                if (y >= 11) return SHOE;
                int t = shade(cloth, 0.9F);
                return f == Face.FRONT && x == (right ? 3 : 0) ? shade(t, 0.8F) : t; // crease
            }
        }
    }

    /** Hakama legs flare out (pants layer). */
    private int legOuter(Face f, int x, int y) {
        if (f == Face.TOP || f == Face.BOTTOM) return 0;
        int ar = around(f, x, 4, 4);
        return switch (a.outfit) {
            case 0, 1 -> y <= 9 ? (ar % 3 == 0 ? shade(HAKAMA_GREY, 0.8F) : HAKAMA_GREY) : 0;
            case 3 -> y <= 9 ? (ar % 2 == 0 ? 0xFF4C4A54 : 0xFF33313A) : 0;
            case 4 -> y <= 7 ? hakama() : 0;
            default -> 0;
        };
    }
}
