package com.kimetsu.eternalnight.character;

import java.util.ArrayList;
import java.util.List;

/**
 * Anime hairstyles: 25 for each body.
 *
 * <p>A style has two parts that always go together:</p>
 * <ul>
 *   <li><b>skin layers</b> (the hat layer and the scalp painted on the head): how far the hair
 *       reaches down the back and sides ({@code back}, {@code sideBack}, {@code sideFront}) and the
 *       fringe pattern on the forehead;</li>
 *   <li><b>3D boxes</b> that stand out from the head: crown volume, bangs, side locks, back
 *       length, ponytails, braids, buns and spikes. Drawn by the client's hair layer on the
 *       head model.</li>
 * </ul>
 *
 * <p>Pure data (no Minecraft types), so it is unit tested and can be drawn offline.
 * Coordinates are head model pixels, like a model part on the head: origin at the
 * neck, {@code y} grows down, {@code -z} is the front, {@code +x} is the player's left.
 * The head cube is x -4..4, y -8..0, z -4..4 and the hat layer reaches 0.5 px further.
 * Rotations are degrees, applied the way a model part applies them.</p>
 */
public final class HairStyles {

    /** Which colour a box wears. TIP is the second hair colour (same as MAIN when none is picked). */
    public enum Slot { MAIN, DARK, LIGHT, TIP, TIP_DARK, ACCENT }

    /** Forehead pattern painted on the front of the hat layer. */
    public enum Fringe { NONE, SHORT, SPIKY, MESSY, SWEPT, CURTAIN, BLUNT, WISPY, BOWL, ASYM, FLAME, SLICK }

    /**
     * One cube: pivot {@code (px,py,pz)}, rotation, and the cube {@code (x0,y0,z0)} with size
     * {@code (w,h,d)} relative to the pivot.
     */
    public record Box(Slot slot, float px, float py, float pz, float rx, float ry, float rz,
                      float x0, float y0, float z0, float w, float h, float d) {
    }

    /**
     * @param back      rows of hair down the back of the head (0..8)
     * @param sideBack  rows down the rear half of the sides
     * @param sideFront rows down the front half of the sides (sideburns)
     * @param fringe    forehead pattern
     * @param fringeLen extra rows of fringe below the hairline (1..5)
     */
    public record Style(String name, int back, int sideBack, int sideFront, Fringe fringe, int fringeLen,
                        List<Box> boxes) {
    }

    public static final int COUNT = 25;

    public static final List<Style> MALE = List.copyOf(male());
    public static final List<Style> FEMALE = List.copyOf(female());

    private HairStyles() {
    }

    public static Style get(boolean female, int index) {
        List<Style> list = female ? FEMALE : MALE;
        return list.get(index < 0 || index >= list.size() ? 0 : index);
    }

    public static String[] names(boolean female) {
        List<Style> list = female ? FEMALE : MALE;
        String[] names = new String[list.size()];
        for (int i = 0; i < names.length; i++) {
            names[i] = list.get(i).name();
        }
        return names;
    }

    // ---------------------------------------------------------------------
    // Builder
    // ---------------------------------------------------------------------

    private static final float HEAD_TOP = -8.3F;

    private static final class B {
        final List<Box> out = new ArrayList<>();

        /** Axis aligned cube at an absolute corner. */
        B abs(Slot s, float x0, float y0, float z0, float w, float h, float d) {
            out.add(new Box(s, x0, y0, z0, 0, 0, 0, 0, 0, 0, w, h, d));
            return this;
        }

        /** Cube hanging from a pivot (down is +y), starting {@code y0} below it. */
        B hang(Slot s, float px, float py, float pz, float w, float y0, float h, float d,
               float rx, float ry, float rz) {
            out.add(new Box(s, px, py, pz, rx, ry, rz, -w / 2, y0, -d / 2, w, h, d));
            return this;
        }

        /** A lock hanging from a pivot, its last third in the tip colour. */
        B lock(float px, float py, float pz, float w, float len, float d, float rx, float ry, float rz) {
            float cut = len * 0.68F;
            hang(Slot.MAIN, px, py, pz, w, 0, cut, d, rx, ry, rz);
            return hang(Slot.TIP, px, py, pz, w, cut, len - cut, d, rx, ry, rz);
        }

        /** An axis aligned slab, tip colour on the lower third when tall. */
        B slab(float x0, float y0, float z0, float w, float h, float d) {
            if (h <= 4.5F) {
                return abs(Slot.MAIN, x0, y0, z0, w, h, d);
            }
            float cut = h * 0.68F;
            abs(Slot.MAIN, x0, y0, z0, w, cut, d);
            return abs(Slot.TIP, x0, y0 + cut, z0, w, h - cut, d);
        }

        /** Volume on the top of the head. */
        B crown(float v) {
            return abs(Slot.MAIN, -4.6F, -8.45F - v, -4.6F, 9.2F, v + 0.3F, 9.2F);
        }

        /** Locks beside the ears. */
        B sides(float len, float thick, float z0, float z1) {
            slab(4.55F, HEAD_TOP, z0, thick, len, z1 - z0);
            return slab(-4.55F - thick, HEAD_TOP, z0, thick, len, z1 - z0);
        }

        /** Side locks that flare out at the bottom. */
        B sideFlare(float len, float w, float d, float z, float flare) {
            lock(5.0F, HEAD_TOP, z, w, len, d, 0, 0, -flare);
            return lock(-5.0F, HEAD_TOP, z, w, len, d, 0, 0, flare);
        }

        /** Back hair straight down, flat on the head. */
        B back(float len, float thick) {
            return slab(-4.6F, HEAD_TOP, 4.55F, 9.2F, len, thick);
        }

        /** Long back hair that leans forward so it falls along the body. */
        B curtain(float w, float len, float thick, float z, float lean) {
            return lock(0, HEAD_TOP, z, w, len, thick, -lean, 0, 0);
        }

        /** A row of bangs across the forehead. */
        B bangs(int n, float len) {
            float span = 8.6F;
            float w = span / n;
            for (int i = 0; i < n; i++) {
                float x = -span / 2 + w * (i + 0.5F);
                float l = len + ((i * 5) % 3 - 1) * 0.8F;
                lock(x, -8.15F, -4.8F, w - 0.15F, l, 0.6F, 0, 0, 0);
            }
            return this;
        }

        /** Bangs that taper to points. */
        B pointedBangs(int n, float len) {
            float span = 8.6F;
            float w = span / n;
            for (int i = 0; i < n; i++) {
                float x = -span / 2 + w * (i + 0.5F);
                float l = len + ((i * 5) % 3 - 1) * 0.9F;
                hang(Slot.MAIN, x, -8.15F, -4.8F, w - 0.1F, 0, l * 0.55F, 0.6F, 0, 0, 0);
                hang(Slot.TIP, x, -8.15F, -4.8F, w * 0.5F, l * 0.55F, l * 0.45F, 0.6F, 0, 0, 0);
            }
            return this;
        }

        /** A spike standing up from the crown. */
        B spike(float px, float pz, float w, float len, float rx, float rz) {
            hang(Slot.MAIN, px, -8.4F, pz, w, -len * 0.62F, len * 0.62F, w, rx, 0, rz);
            return hang(Slot.TIP, px, -8.4F, pz, w * 0.6F, -len, len * 0.38F, w * 0.6F, rx, 0, rz);
        }

        /** A tail hanging from a tie. */
        B tail(float px, float py, float pz, float w, float len, float d, float rx, float ry, float rz) {
            lock(px, py, pz, w, len, d, rx, ry, rz);
            return tie(px, py, pz, w);
        }

        /** A cloth tie ring round a tail. */
        B tie(float px, float py, float pz, float w) {
            float s = w + 0.7F;
            return abs(Slot.ACCENT, px - s / 2, py - 0.5F, pz - s / 2, s, 1.0F, s);
        }

        /** A bun (cube with a highlight). */
        B bun(float px, float py, float pz, float size) {
            abs(Slot.MAIN, px - size / 2, py - size / 2, pz - size / 2, size, size, size);
            return abs(Slot.LIGHT, px - size / 4, py - size / 2 - 0.15F, pz - size / 4, size / 2, 0.3F, size / 2);
        }

        /** A braid: stacked segments hanging from a pivot, last two in the tip colour. */
        B braid(float px, float py, float pz, int segs, float rx, float rz) {
            for (int i = 0; i < segs; i++) {
                Slot s = i >= segs - 2 ? Slot.TIP : (i % 2 == 0 ? Slot.MAIN : Slot.DARK);
                float w = i % 2 == 0 ? 2.1F : 1.7F;
                hang(s, px, py, pz, w, i * 1.5F, 1.6F, 1.7F, rx, 0, rz);
            }
            return this;
        }

        /** Cubes in an arc round the head: curls, tufts. */
        B tufts(int n, float a0, float a1, float radius, float y, float size) {
            for (int i = 0; i < n; i++) {
                float a = (float) Math.toRadians(a0 + (a1 - a0) * i / Math.max(1, n - 1));
                float x = (float) Math.sin(a) * radius;
                float z = -(float) Math.cos(a) * radius;
                abs(i % 2 == 0 ? Slot.MAIN : Slot.LIGHT, x - size / 2, y - size / 2, z - size / 2, size, size, size);
            }
            return this;
        }

        /** Ragged locks round the back and sides. */
        B ring(int n, float a0, float a1, float radius, float y, float w, float len, float tilt) {
            for (int i = 0; i < n; i++) {
                float a = (float) Math.toRadians(a0 + (a1 - a0) * i / Math.max(1, n - 1));
                float x = (float) Math.sin(a) * radius;
                float z = -(float) Math.cos(a) * radius;
                float l = len + ((i * 7) % 4 - 1.5F) * 0.9F;
                // Tilt outwards: away from the head centre.
                float rz = -(float) Math.sin(a) * tilt;
                float rx = (float) Math.cos(a) * tilt;
                lock(x, y, z, w, l, w, rx, 0, rz);
            }
            return this;
        }
    }

    private static Style st(String name, int back, int sideBack, int sideFront, Fringe fringe, int fringeLen, B b) {
        return new Style(name, back, sideBack, sideFront, fringe, fringeLen, List.copyOf(b.out));
    }

    // ---------------------------------------------------------------------
    // Male
    // ---------------------------------------------------------------------

    private static List<Style> male() {
        List<Style> l = new ArrayList<>();
        l.add(st("Messy Short", 4, 3, 2, Fringe.MESSY, 1, new B().crown(1.0F).sides(3, 0.6F, -1.5F, 4.55F)
                .back(4.5F, 0.7F).bangs(5, 2.6F)
                .spike(-2.5F, -1, 1.8F, 2.2F, -8, 10).spike(2, 0.5F, 2, 2.6F, 5, -12)
                .spike(0, 2.5F, 2, 2.4F, 15, 0).spike(-1, -3, 1.6F, 1.8F, -15, -5)));
        l.add(st("Spiky Hair", 3, 2, 1, Fringe.SPIKY, 1, new B().crown(0.5F).sides(2, 0.5F, -1.5F, 4.55F)
                .back(3, 0.6F).pointedBangs(4, 2.8F)
                .spike(0, 0, 2.4F, 5, 0, 0).spike(-2.8F, -0.5F, 2.2F, 4.5F, 0, 28).spike(2.8F, -0.5F, 2.2F, 4.5F, 0, -28)
                .spike(-2.2F, -3, 2, 4, -25, 15).spike(2.2F, -3, 2, 4, -25, -15)
                .spike(-1, 2.5F, 2.2F, 4.5F, 22, 8).spike(1.2F, 2.5F, 2.2F, 4.2F, 22, -8)));
        l.add(st("Wolf Cut", 7, 6, 4, Fringe.CURTAIN, 3, new B().crown(1.4F).curtain(9.6F, 9, 1.0F, 4.55F, 4)
                .curtain(8.6F, 6, 1.1F, 5.35F, 8).sideFlare(7, 1.0F, 5.0F, 1.2F, 7).bangs(7, 4.2F)
                .spike(-2, -1, 1.8F, 2, -5, 8).spike(2.2F, 1, 1.8F, 2.2F, 6, -8)));
        l.add(st("Two Block", 2, 1, 1, Fringe.BLUNT, 1, new B().crown(2.4F)
                .abs(Slot.MAIN, -4.6F, -10.9F, -5.6F, 9.2F, 2.6F, 1.2F).back(2.5F, 0.6F).bangs(6, 3.0F)));
        l.add(st("Curtain Hair", 4, 3, 3, Fringe.CURTAIN, 3, new B().crown(0.9F).sides(4.5F, 0.8F, -1.5F, 4.55F)
                .back(5, 0.8F).lock(-2.6F, -8.3F, -4.8F, 3.4F, 6, 0.7F, 0, 0, 12)
                .lock(2.6F, -8.3F, -4.8F, 3.4F, 6, 0.7F, 0, 0, -12)));
        l.add(st("Side Swept", 3, 2, 2, Fringe.SWEPT, 2, new B().crown(1.3F).sides(3, 0.6F, -1.5F, 4.55F)
                .back(4, 0.7F).lock(1.0F, -8.4F, -4.9F, 7.6F, 3.8F, 0.8F, -4, 0, 16)
                .lock(-3.0F, -8.3F, -4.9F, 3, 2.2F, 0.6F, 0, 0, 10)));
        l.add(st("Middle Part", 7, 6, 4, Fringe.CURTAIN, 4, new B().crown(0.8F).sides(8, 0.9F, -1.5F, 4.55F)
                .curtain(9.4F, 8, 0.9F, 4.55F, 3).lock(-2.6F, -8.3F, -4.8F, 3.2F, 7.5F, 0.7F, 0, 0, 14)
                .lock(2.6F, -8.3F, -4.8F, 3.2F, 7.5F, 0.7F, 0, 0, -14)));
        l.add(st("Undercut", 1, 1, 0, Fringe.SLICK, 0, new B()
                .abs(Slot.MAIN, -3.7F, -10.8F, -4.7F, 7.4F, 2.6F, 9.4F)
                .abs(Slot.LIGHT, -3.2F, -11.2F, -5.5F, 6.4F, 1.5F, 2.4F)));
        l.add(st("Samurai Topknot", 3, 2, 1, Fringe.SHORT, 1, new B().crown(0.4F).sides(2, 0.5F, -1.5F, 4.55F)
                .back(3, 0.6F).hang(Slot.MAIN, 0, -8.6F, 1.6F, 2.4F, -5.5F, 5.5F, 2.4F, 14, 0, 0)
                .abs(Slot.TIP, -1.2F, -14.2F, -2.0F, 2.4F, 1.5F, 4.2F).tie(0, -8.5F, 1.5F, 2.4F)));
        l.add(st("Low Ponytail", 4, 3, 2, Fringe.SHORT, 1, new B().crown(0.8F).sides(3, 0.6F, -1.5F, 4.55F)
                .back(4.5F, 0.7F).tail(0, -3.8F, 4.9F, 2.6F, 9.5F, 2.2F, 6, 0, 0).bangs(5, 2.2F)));
        l.add(st("High Ponytail", 3, 2, 2, Fringe.SHORT, 1, new B().crown(1.0F).sides(2.5F, 0.6F, -1.5F, 4.55F)
                .back(3, 0.7F).tail(0, -7.4F, 4.8F, 2.8F, 11, 2.4F, 28, 0, 0).bangs(5, 2.4F)));
        l.add(st("Long Straight", 8, 6, 5, Fringe.BLUNT, 2, new B().crown(0.7F).sides(8, 0.9F, -1.0F, 4.55F)
                .curtain(9.4F, 14, 0.9F, 4.55F, 6).bangs(7, 3.2F)));
        l.add(st("Long Messy", 8, 6, 4, Fringe.MESSY, 2, new B().crown(1.5F).curtain(9.8F, 12, 1.0F, 4.55F, 5)
                .lock(-3, -6, 4.9F, 2.4F, 12, 1.0F, -3, 0, -10).lock(3, -6, 4.9F, 2.4F, 12, 1.0F, -3, 0, 12)
                .sideFlare(7, 1.0F, 4.0F, 1.0F, 8).bangs(6, 3.8F)
                .spike(-2, -1, 2, 2.4F, -5, 8).spike(2, 1, 2, 2.6F, 8, -8)));
        l.add(st("Short Bob", 5, 4, 3, Fringe.BLUNT, 2, new B().crown(1.1F).curtain(9.6F, 6, 0.9F, 4.55F, 0)
                .sides(6, 0.9F, -3.0F, 4.55F).bangs(7, 3.0F)));
        l.add(st("Layered Hair", 6, 5, 4, Fringe.CURTAIN, 3, new B().crown(1.2F).curtain(9.6F, 7, 1.0F, 4.55F, 0)
                .curtain(9.0F, 4.6F, 0.9F, 5.45F, 0).sideFlare(6.5F, 1.0F, 5.0F, 1.0F, 4)
                .lock(-2.6F, -8.3F, -4.8F, 3, 5.5F, 0.7F, 0, 0, 10).lock(2.6F, -8.3F, -4.8F, 3, 5.5F, 0.7F, 0, 0, -10)));
        l.add(st("Slicked Back", 4, 3, 2, Fringe.SLICK, 0, new B().crown(1.4F)
                .abs(Slot.MAIN, -4.6F, -9.7F, 0, 9.2F, 1.9F, 5.2F).sides(2.5F, 0.5F, 0, 4.55F).back(5, 0.7F)));
        l.add(st("Spiky Fringe", 3, 2, 1, Fringe.SPIKY, 2, new B().crown(0.7F).sides(2, 0.5F, -1.5F, 4.55F)
                .back(3, 0.6F).pointedBangs(5, 4.2F)
                .spike(-1.5F, 0, 2, 3, -10, 6).spike(1.5F, 0.5F, 2, 3.2F, 10, -6).spike(0, 2.5F, 2, 3, 18, 0)));
        l.add(st("Asymmetrical", 6, 4, 3, Fringe.ASYM, 3, new B().crown(1.2F)
                .slab(4.55F, HEAD_TOP, -1.5F, 0.9F, 9, 6.05F).slab(-5.0F, HEAD_TOP, -1.5F, 0.5F, 3, 6.05F)
                .back(5, 0.8F).lock(0.5F, -8.4F, -4.9F, 8.5F, 4.8F, 0.8F, -3, 0, 12)
                .lock(-3.2F, -8.3F, -4.8F, 2.6F, 2.2F, 0.6F, 0, 0, 0)));
        l.add(st("Bowl Cut", 3, 3, 3, Fringe.BOWL, 1, new B().crown(0.8F)
                .abs(Slot.MAIN, -5.0F, -8.45F, -5.0F, 10.0F, 3.4F, 10.0F)));
        l.add(st("Short Curly", 3, 3, 2, Fringe.MESSY, 1, new B().crown(0.4F)
                .tufts(9, -150, 150, 5.0F, -8.0F, 2.1F).tufts(7, -120, 120, 5.0F, -5.8F, 2.1F)
                .abs(Slot.MAIN, -2.2F, -10.6F, -2.2F, 2.2F, 2.2F, 2.2F).abs(Slot.LIGHT, 0.4F, -10.4F, -1.2F, 2.2F, 2.2F, 2.2F)
                .abs(Slot.MAIN, -1.0F, -10.4F, 1.0F, 2.2F, 2.2F, 2.2F).abs(Slot.LIGHT, -3.4F, -9.6F, -0.4F, 2.0F, 2.0F, 2.0F)
                .abs(Slot.LIGHT, 2.0F, -9.8F, 0.4F, 2.0F, 2.0F, 2.0F)));
        l.add(st("Shaggy Hair", 6, 5, 4, Fringe.MESSY, 3, new B().crown(1.6F).back(6, 0.9F)
                .ring(11, -140, 140, 5.0F, -7.0F, 1.7F, 5.5F, 9).bangs(6, 3.4F).sides(5, 0.8F, -1.0F, 4.55F)));
        l.add(st("Braided Hair", 4, 3, 2, Fringe.SHORT, 1, new B().crown(0.9F).sides(3, 0.6F, -1.5F, 4.55F)
                .back(4, 0.7F).braid(0, -3.9F, 4.8F, 8, 4, 0).bangs(5, 2.4F)));
        l.add(st("Half Up", 6, 5, 3, Fringe.CURTAIN, 2, new B().crown(0.9F).bun(0, -10.2F, 2.4F, 3.4F)
                .tie(0, -8.6F, 2.4F, 3.0F).curtain(9.4F, 9, 0.9F, 4.55F, 4)
                .slab(4.55F, -6.0F, -1.0F, 0.9F, 6, 5.5F).slab(-5.45F, -6.0F, -1.0F, 0.9F, 6, 5.5F)
                .lock(-2.6F, -8.3F, -4.8F, 3, 4.5F, 0.7F, 0, 0, 10).lock(2.6F, -8.3F, -4.8F, 3, 4.5F, 0.7F, 0, 0, -10)));
        l.add(st("Side Undercut", 2, 2, 1, Fringe.SWEPT, 2, new B()
                .abs(Slot.MAIN, -4.6F, -10.5F, -4.7F, 9.2F, 2.3F, 9.4F).slab(-5.45F, HEAD_TOP, -2.0F, 0.9F, 4.5F, 6.55F)
                .lock(1.5F, -8.4F, -4.9F, 6.8F, 3.6F, 0.8F, -4, 0, 18)));
        l.add(st("Flame Layer", 6, 4, 3, Fringe.FLAME, 3, new B().crown(0.9F)
                .spike(0, 0, 3.0F, 7, 0, 0).spike(-2.6F, 0, 2.8F, 6, 0, 22).spike(2.6F, 0, 2.8F, 6, 0, -22)
                .spike(-3.8F, 0.5F, 2.4F, 4.6F, 0, 42).spike(3.8F, 0.5F, 2.4F, 4.6F, 0, -42)
                .spike(0, -2.8F, 2.4F, 5, -22, 0).spike(-1.8F, 2.8F, 2.6F, 5.5F, 24, 12).spike(1.8F, 2.8F, 2.6F, 5.5F, 24, -12)
                .pointedBangs(5, 4.4F).sideFlare(6.5F, 1.1F, 4.5F, 0.5F, 12)
                .lock(-2.5F, -6.0F, 4.9F, 2.2F, 9, 1.1F, -4, 0, -16).lock(0, -6.0F, 5.0F, 2.4F, 10, 1.1F, -3, 0, 0)
                .lock(2.5F, -6.0F, 4.9F, 2.2F, 9, 1.1F, -4, 0, 16)));
        return l;
    }

    // ---------------------------------------------------------------------
    // Female
    // ---------------------------------------------------------------------

    private static List<Style> female() {
        List<Style> l = new ArrayList<>();
        l.add(st("Long Straight", 8, 6, 5, Fringe.BLUNT, 2, new B().crown(0.8F).sides(8.5F, 0.9F, -1.0F, 4.55F)
                .curtain(9.4F, 15, 0.9F, 4.55F, 6).bangs(7, 3.2F)));
        l.add(st("Long Wavy", 8, 6, 4, Fringe.CURTAIN, 2, new B().crown(1.2F)
                .curtain(9.6F, 12, 1.0F, 4.55F, 5).curtain(10.4F, 5, 1.0F, 5.4F, 6)
                .lock(-4.0F, -6, 4.9F, 2.2F, 13, 1.0F, -4, 0, -6).lock(4.0F, -6, 4.9F, 2.2F, 13, 1.0F, -4, 0, 6)
                .sideFlare(8, 1.3F, 4.5F, 1.0F, 5).bangs(6, 3.6F)));
        l.add(st("Short Bob", 5, 4, 3, Fringe.BLUNT, 2, new B().crown(1.1F).curtain(9.8F, 6, 0.9F, 4.55F, 0)
                .sides(6, 0.9F, -3.0F, 4.55F).bangs(7, 3.0F)));
        l.add(st("Hime Cut", 8, 6, 5, Fringe.BLUNT, 3, new B().crown(0.8F).sides(7, 0.9F, -2.0F, 4.55F)
                .curtain(9.4F, 14, 0.9F, 4.55F, 6).bangs(7, 4.0F)
                .lock(-4.4F, -6.5F, -3.4F, 1.6F, 11, 1.2F, 0, 0, 0).lock(4.4F, -6.5F, -3.4F, 1.6F, 11, 1.2F, 0, 0, 0)));
        l.add(st("Wolf Cut", 7, 6, 4, Fringe.CURTAIN, 3, new B().crown(1.5F).curtain(9.6F, 9, 1.0F, 4.55F, 4)
                .curtain(8.8F, 6, 1.1F, 5.35F, 8).sideFlare(8, 1.1F, 5.0F, 1.0F, 8).bangs(7, 4.0F)
                .spike(-2, -1, 1.8F, 2, -5, 8).spike(2.2F, 1, 1.8F, 2.2F, 6, -8)));
        l.add(st("Twin Tails", 3, 2, 2, Fringe.BLUNT, 1, new B().crown(1.0F).sides(2.5F, 0.6F, -1.5F, 4.55F)
                .back(3, 0.7F).tail(-5.6F, -6.4F, 1.0F, 2.6F, 12, 2.4F, 0, 0, 8).tail(5.6F, -6.4F, 1.0F, 2.6F, 12, 2.4F, 0, 0, -8)
                .bangs(7, 2.8F)));
        l.add(st("High Ponytail", 3, 2, 2, Fringe.BLUNT, 1, new B().crown(1.0F).sides(2.5F, 0.6F, -1.5F, 4.55F)
                .back(3, 0.7F).tail(0, -7.4F, 4.8F, 3.0F, 13, 2.6F, 24, 0, 0).bangs(7, 2.8F)));
        l.add(st("Low Ponytail", 4, 3, 2, Fringe.BLUNT, 1, new B().crown(0.9F).sides(3, 0.6F, -1.5F, 4.55F)
                .back(4.5F, 0.7F).tail(0, -3.8F, 4.9F, 3.0F, 11, 2.4F, 6, 0, 0).bangs(7, 2.8F)));
        l.add(st("Side Ponytail", 4, 3, 2, Fringe.SWEPT, 2, new B().crown(1.0F).sides(3, 0.6F, -1.5F, 4.55F)
                .back(4, 0.7F).tail(5.6F, -5.6F, 1.8F, 3.0F, 12, 2.6F, 4, 0, -10).bangs(6, 3.0F)));
        l.add(st("Twin Braids", 4, 3, 2, Fringe.BLUNT, 1, new B().crown(0.9F).sides(3, 0.6F, -1.5F, 4.55F)
                .back(4, 0.7F).braid(-4.0F, -5.0F, 1.5F, 9, 0, 6).braid(4.0F, -5.0F, 1.5F, 9, 0, -6).bangs(7, 2.8F)));
        l.add(st("Single Braid", 4, 3, 2, Fringe.BLUNT, 1, new B().crown(0.9F).sides(3, 0.6F, -1.5F, 4.55F)
                .back(4.5F, 0.7F).braid(0, -3.9F, 4.8F, 10, 4, 0).bangs(7, 2.8F)));
        l.add(st("French Braid", 5, 3, 2, Fringe.CURTAIN, 2, new B().crown(1.0F).sides(3.5F, 0.6F, -1.5F, 4.55F)
                .back(6, 0.8F).braid(0, -7.4F, 4.9F, 11, 10, 0).tie(0, -7.4F, 4.9F, 1.8F)
                .lock(-2.6F, -8.3F, -4.8F, 3, 5, 0.7F, 0, 0, 10).lock(2.6F, -8.3F, -4.8F, 3, 5, 0.7F, 0, 0, -10)));
        l.add(st("Half Up", 6, 5, 3, Fringe.CURTAIN, 2, new B().crown(0.9F).bun(0, -10.2F, 2.4F, 3.4F)
                .tie(0, -8.6F, 2.4F, 3.0F).curtain(9.6F, 11, 0.9F, 4.55F, 5)
                .slab(4.55F, -6.0F, -1.0F, 0.9F, 7, 5.5F).slab(-5.45F, -6.0F, -1.0F, 0.9F, 7, 5.5F)
                .lock(-2.6F, -8.3F, -4.8F, 3, 4.5F, 0.7F, 0, 0, 10).lock(2.6F, -8.3F, -4.8F, 3, 4.5F, 0.7F, 0, 0, -10)));
        l.add(st("Bun Hair", 3, 2, 2, Fringe.BLUNT, 1, new B().crown(0.9F).sides(2.5F, 0.6F, -1.5F, 4.55F)
                .back(3, 0.7F).bun(0, -10.4F, 2.6F, 4.2F).tie(0, -8.4F, 2.6F, 4.0F).bangs(7, 2.8F)));
        l.add(st("Japanese Updo", 3, 2, 2, Fringe.CURTAIN, 2, new B().crown(2.0F)
                .abs(Slot.MAIN, -5.0F, -10.0F, -5.0F, 10.0F, 2.2F, 3.0F).bun(0, -9.4F, 3.0F, 4.6F)
                .abs(Slot.ACCENT, 2.2F, -11.6F, 1.6F, 0.8F, 4.6F, 0.8F).abs(Slot.LIGHT, 1.6F, -12.2F, 1.2F, 2.0F, 0.8F, 1.6F)
                .sides(3, 0.8F, -1.5F, 4.55F).back(4, 0.8F)
                .lock(-3.0F, -8.3F, -4.8F, 3, 4.5F, 0.7F, 0, 0, 8).lock(3.0F, -8.3F, -4.8F, 3, 4.5F, 0.7F, 0, 0, -8)));
        l.add(st("Messy Bun", 3, 3, 2, Fringe.MESSY, 2, new B().crown(1.0F).sides(3, 0.6F, -1.5F, 4.55F)
                .back(4, 0.7F).bun(0.4F, -10.6F, 2.6F, 4.6F).tie(0.4F, -8.6F, 2.6F, 4.0F)
                .lock(-2.6F, -9.6F, 2.0F, 1.2F, 4.0F, 1.2F, 0, 0, 40).lock(2.8F, -9.8F, 3.2F, 1.2F, 4, 1.2F, 0, 0, -50)
                .lock(-2.2F, -3.0F, 4.9F, 1.4F, 5, 1.0F, -4, 0, 6).lock(2.2F, -3.0F, 4.9F, 1.4F, 4, 1.0F, -4, 0, -6)
                .bangs(6, 2.8F)));
        l.add(st("Short Pixie", 2, 2, 2, Fringe.WISPY, 2, new B().crown(1.2F).sides(2.5F, 0.6F, -1.5F, 4.55F)
                .back(3, 0.7F).pointedBangs(6, 3.2F).lock(-4.5F, -5.0F, -1.0F, 1.0F, 3, 1.4F, 0, 0, 0)
                .spike(0, 1, 2, 2, 12, 0)));
        l.add(st("Side Swept", 6, 4, 3, Fringe.SWEPT, 3, new B().crown(1.3F).sides(4, 0.8F, -1.5F, 4.55F)
                .curtain(9.4F, 8, 0.9F, 4.55F, 3).lock(1.0F, -8.4F, -4.9F, 8, 5.0F, 0.8F, -4, 0, 16)
                .lock(-3.2F, -8.3F, -4.9F, 3, 2.4F, 0.6F, 0, 0, 10)));
        l.add(st("Curtain Bangs", 6, 5, 4, Fringe.CURTAIN, 3, new B().crown(1.0F).sides(5, 0.8F, -1.5F, 4.55F)
                .curtain(9.4F, 9, 0.9F, 4.55F, 4).lock(-2.6F, -8.3F, -4.8F, 3.4F, 6.5F, 0.7F, 0, 0, 14)
                .lock(2.6F, -8.3F, -4.8F, 3.4F, 6.5F, 0.7F, 0, 0, -14)));
        l.add(st("Straight Bangs", 6, 5, 4, Fringe.BLUNT, 2, new B().crown(0.8F).sides(6, 0.8F, -1.5F, 4.55F)
                .curtain(9.4F, 10, 0.9F, 4.55F, 4).bangs(8, 3.3F)));
        l.add(st("Wispy Bangs", 6, 5, 4, Fringe.WISPY, 2, new B().crown(1.0F).sides(6, 0.8F, -1.5F, 4.55F)
                .curtain(9.4F, 10, 0.9F, 4.55F, 4).pointedBangs(9, 3.6F)));
        l.add(st("Shaggy Hair", 6, 5, 4, Fringe.MESSY, 3, new B().crown(1.7F).back(6, 0.9F)
                .ring(11, -140, 140, 5.0F, -7.0F, 1.8F, 6.5F, 9).bangs(6, 3.6F).sides(6, 0.8F, -1.0F, 4.55F)));
        l.add(st("Curly Bob", 5, 4, 3, Fringe.BLUNT, 2, new B().crown(1.0F).tufts(11, -150, 150, 5.2F, -7.0F, 2.4F)
                .tufts(9, -140, 140, 5.2F, -4.6F, 2.4F).tufts(7, -120, 120, 5.2F, -2.2F, 2.4F).bangs(7, 2.8F)));
        l.add(st("Long Layered", 8, 6, 4, Fringe.CURTAIN, 3, new B().crown(1.2F).curtain(9.6F, 13, 1.0F, 4.55F, 5)
                .curtain(9.0F, 8, 1.0F, 5.45F, 6).sideFlare(9, 1.1F, 5.0F, 1.0F, 4)
                .lock(-2.8F, -8.3F, -4.8F, 3.2F, 8, 0.7F, 0, 0, 10).lock(2.8F, -8.3F, -4.8F, 3.2F, 8, 0.7F, 0, 0, -10)));
        l.add(st("Odango", 3, 2, 2, Fringe.BLUNT, 1, new B().crown(0.8F).sides(2.5F, 0.6F, -1.5F, 4.55F)
                .back(3, 0.7F).bun(-3.9F, -9.6F, 0.4F, 3.8F).bun(3.9F, -9.6F, 0.4F, 3.8F)
                .tie(-3.9F, -8.0F, 0.4F, 3.2F).tie(3.9F, -8.0F, 0.4F, 3.2F).bangs(7, 2.8F)));
        return l;
    }
}
