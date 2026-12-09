package com.kimetsu.eternalnight.client.vfx;

import com.kimetsu.eternalnight.ability.breath.BreathElement;

import com.mojang.blaze3d.vertex.VertexConsumer;

import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents;

import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

import org.joml.Matrix4f;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Material VFX for the Blood Demon Arts: the effect itself is the material (ice crystals,
 * wooden beams, pixel flames, blood drops, lightning, shock waves), not a glowing ribbon.
 * Cubes and element particles only ride along as accents (they come from {@code ElementVfx}).
 *
 * <p>Everything is drawn client side in world space, full bright, in the art's five-colour
 * palette ({@link BreathElement}): solids get a dark outline from their own back faces, so
 * they stay crisp on snow and against the sky.</p>
 */
public final class MatFx {

    /** Surface of a solid piece. */
    public enum Mat { ICE, SOLID, WOOD, FLESH }

    private static final int PRISM = 0, BOX = 1, FLAME = 2, DROP = 3, BOLT = 4, WAVE = 5, CUBES = 6, FLASH = 7, BALL = 8;
    private static final int MAX_PROPS = 900;
    /** Fraction of an ice piece's life at which it shatters. */
    private static final float SHATTER = 0.84F;
    private static final double DRAG = 3.5D;
    private static final double MAX_DIST_SQR = 96.0D * 96.0D;
    private static final Vec3 UP = new Vec3(0.0D, 1.0D, 0.0D);
    private static final Vec3 LIGHT = new Vec3(0.35D, 1.0D, 0.55D).normalize();

    private static final List<Prop> PROPS = new ArrayList<>();
    private static final Map<String, RenderType> TYPES = new HashMap<>();
    private static final Matrix4f MATRIX = new Matrix4f();
    private static Vec3 camera = Vec3.ZERO;
    private static int seeds = 1;

    private MatFx() {
    }

    private static final class Prop {
        int kind;
        BreathElement el;
        Mat mat = Mat.SOLID;
        long start;
        float life;
        float grow;
        Vec3 a;
        Vec3 b;
        Vec3 ax;
        Vec3 ay;
        Vec3 az;
        float hx;
        float hy;
        float hz;
        float r0;
        float r1;
        int sides;
        float twist;
        Vec3 vel = Vec3.ZERO;
        float size;
        List<Vec3> path;
        int seed;
        /** CUBES: per cube origin, velocity, birth (ms), life (ms), size, colour. */
        Vec3[] co;
        Vec3[] cv;
        float[] cb;
        float[] cl;
        float[] cs;
        int[] cc;
        float gravity;
    }

    @FunctionalInterface
    private interface Draw {
        void draw(VertexConsumer vc);
    }

    // ------------------------------------------------------------------ API

    /**
     * A crystal / spike / stake / blade: an n-sided prism from {@code base} to {@code tip},
     * radius {@code r0} at the base and {@code r1} at the tip (0 = a point). Grows out of the
     * base over {@code growTicks}, holds, then thins away.
     */
    public static void prism(BreathElement el, Mat mat, Vec3 base, Vec3 tip, double r0, double r1, int sides,
                             int lifeTicks, int growTicks) {
        Prop p = make(PRISM, el, lifeTicks, growTicks);
        p.mat = mat;
        p.a = base;
        p.b = tip;
        p.r0 = (float) r0;
        p.r1 = (float) r1;
        p.sides = Math.max(3, sides);
        p.twist = (p.seed * 0.618F) % 1.0F * Mth.TWO_PI;
        add(p);
    }

    /** An oriented block (plank, wall panel, door leaf, sash segment), half sizes along the given axes. */
    public static void box(BreathElement el, Mat mat, Vec3 center, Vec3 ax, Vec3 ay, Vec3 az, double hx, double hy,
                           double hz, int lifeTicks, int growTicks) {
        Prop p = make(BOX, el, lifeTicks, growTicks);
        p.mat = mat;
        p.a = center;
        p.ax = ax.normalize();
        p.ay = ay.normalize();
        p.az = az.normalize();
        p.hx = (float) hx;
        p.hy = (float) hy;
        p.hz = (float) hz;
        add(p);
    }

    /** A moving block: same as {@link #box} but drifting with {@code vel} blocks/second. */
    public static void box(BreathElement el, Mat mat, Vec3 center, Vec3 ax, Vec3 ay, Vec3 az, double hx, double hy,
                           double hz, int lifeTicks, int growTicks, Vec3 vel) {
        box(el, mat, center, ax, ay, az, hx, hy, hz, lifeTicks, growTicks);
        PROPS.get(PROPS.size() - 1).vel = vel;
    }

    /** One pixel flame tongue standing at {@code at}, {@code size} blocks tall, rising {@code rise} blocks. */
    public static void flame(BreathElement el, Vec3 at, double size, int lifeTicks, double rise) {
        Prop p = make(FLAME, el, lifeTicks, 2);
        p.a = at;
        p.size = (float) size;
        p.vel = new Vec3(0.0D, rise / Math.max(0.05D, lifeTicks / 20.0D), 0.0D);
        add(p);
    }

    /** A liquid drop flung with {@code vel} (blocks/second), falling. */
    public static void drop(BreathElement el, Vec3 at, Vec3 vel, double size, int lifeTicks) {
        Prop p = make(DROP, el, lifeTicks, 1);
        p.a = at;
        p.vel = vel;
        p.size = (float) size;
        add(p);
    }

    /** Lightning along a path: white-hot square bolt that re-forks and flickers. */
    public static void bolt(BreathElement el, List<Vec3> path, double width, int lifeTicks) {
        if (path.size() < 2) {
            return;
        }
        Prop p = make(BOLT, el, lifeTicks, 1);
        p.path = new ArrayList<>(path);
        p.size = (float) width;
        p.a = path.get(path.size() / 2);
        add(p);
    }

    /** A shock wave: a band ring in the plane facing {@code normal}, growing from r0 to r1. */
    public static void wave(BreathElement el, Vec3 center, Vec3 normal, double r0, double r1, double band, int lifeTicks) {
        Prop p = make(WAVE, el, lifeTicks, 1);
        p.a = center;
        p.ay = normal.normalize();
        p.r0 = (float) r0;
        p.r1 = (float) r1;
        p.size = (float) band;
        add(p);
    }

    /**
     * Susamaru's temari: a patterned ball (texture mat_temari) spinning on a tilted axis, dark
     * outline round it. Short lives ({@code lifeTicks} under 6) are for a ball in flight, redrawn
     * every tick, and skip the accent cubes.
     */
    public static void ball(BreathElement el, Vec3 center, double radius, int lifeTicks, int growTicks) {
        Prop p = make(BALL, el, lifeTicks, growTicks);
        p.a = center;
        p.size = (float) radius;
        if (lifeTicks < 6) {
            if (PROPS.size() >= MAX_PROPS) {
                PROPS.remove(0);
            }
            PROPS.add(p);
        } else {
            add(p);
        }
    }

    /**
     * Contact flash: a four-point white star that pops and pinches out within a few ticks
     * (the contact frame of a hit, the release of a strike, the crack before ice shatters).
     */
    public static void flash(BreathElement el, Vec3 at, double size, int lifeTicks) {
        flash(el, at, size, lifeTicks, 0.0F);
    }

    private static void flash(BreathElement el, Vec3 at, double size, int lifeTicks, float delayMs) {
        Prop p = make(FLASH, el, lifeTicks, 1);
        p.start += (long) delayMs;
        p.a = at;
        p.size = (float) size;
        p.twist = hash(p.seed, 0, 7) * 0.6F - 0.3F;
        if (PROPS.size() >= MAX_PROPS) {
            PROPS.remove(0);
        }
        PROPS.add(p);
    }

    // ------------------------------------------------------------------ bookkeeping

    private static Prop make(int kind, BreathElement el, int lifeTicks, int growTicks) {
        Prop p = new Prop();
        p.kind = kind;
        p.el = el;
        p.start = Util.getMillis();
        p.life = Math.max(2, lifeTicks) * 50.0F;
        p.grow = Math.max(1, growTicks) * 50.0F;
        p.seed = seeds++;
        return p;
    }

    private static void add(Prop p) {
        if (PROPS.size() >= MAX_PROPS) {
            PROPS.remove(0);
        }
        PROPS.add(p);
        if (p.kind != CUBES) {
            accents(p);
        }
    }

    /**
     * Accent cubes that ride every piece: chips while it forms, a burst as it breaks.
     * Ice and wood chips fall, embers rise, lightning and air throw sparks outward.
     */
    private static void accents(Prop p) {
        BreathElement e = p.el;
        int n;
        Vec3 at;
        double spread;
        float g;
        double speed;
        int[] cols;
        switch (p.kind) {
            case PRISM -> {
                double len = p.b.distanceTo(p.a);
                n = Mth.clamp((int) (3 + len * 2.5D + p.r0 * 6.0D), 3, 14);
                at = p.a.add(p.b).scale(0.5D);
                spread = Math.max(p.r0, len * 0.35D);
                g = p.mat == Mat.FLESH ? -6.0F : -10.0F;
                speed = 1.6D;
                cols = p.mat == Mat.ICE ? new int[]{e.core, e.light, e.mid, e.light}
                        : new int[]{e.dark, e.mid, e.light, e.outline};
            }
            case BOX -> {
                n = Mth.clamp((int) (2 + (p.hx + p.hy) * 4.0F), 2, 12);
                at = p.a;
                spread = Math.max(p.hx, p.hy) * 0.8D;
                g = -9.0F;
                speed = 1.4D;
                cols = new int[]{e.dark, e.mid, e.light, e.mid};
            }
            case FLAME -> {
                smoke(p);
                n = 3;
                at = p.a.add(0.0D, p.size * 0.4D, 0.0D);
                spread = p.size * 0.3D;
                g = 3.0F;
                speed = 1.2D;
                cols = new int[]{e.core, e.light, e.mid, e.dark};
            }
            case BOLT -> {
                n = Mth.clamp(p.path.size() / 2 + 3, 3, 12);
                at = p.a;
                spread = p.path.get(0).distanceTo(p.path.get(p.path.size() - 1)) * 0.4D;
                g = 0.0F;
                speed = 4.0D;
                cols = new int[]{e.core, e.core, e.light, e.mid};
            }
            case BALL -> {
                n = Mth.clamp((int) (p.size * 6.0F), 3, 8);
                at = p.a;
                spread = p.size * 0.8D;
                g = -9.0F;
                speed = 1.6D;
                cols = new int[]{0x1C2A6E, 0xD8283C, 0xF4C430, 0xF6F2E8};
            }
            case WAVE -> {
                n = Mth.clamp((int) (p.r1 * 2.5F), 2, 7);
                at = p.a;
                spread = p.r1 * 0.6D;
                g = -2.0F;
                speed = 3.5D;
                cols = new int[]{e.core, e.light, e.mid, e.light};
            }
            default -> {
                return;
            }
        }
        // Ice holds, then shatters all at once: more, bigger shards, and a crack glint first.
        boolean shatter = p.kind == PRISM && p.mat == Mat.ICE;
        if (shatter) {
            n = n + n / 2 + 2;
            speed *= 1.4D;
            if (p.r0 > 0.22F || p.seed % 3 == 0) {
                flash(e, p.a.add(p.b).scale(0.5D), Math.max(0.6D, p.r0 * 3.5D), 3, p.life * (SHATTER - 0.06F));
            }
        }
        Prop q = new Prop();
        q.kind = CUBES;
        q.el = e;
        q.start = p.start;
        q.seed = seeds++;
        q.a = at;
        q.gravity = g;
        q.co = new Vec3[n];
        q.cv = new Vec3[n];
        q.cb = new float[n];
        q.cl = new float[n];
        q.cs = new float[n];
        q.cc = new int[n];
        float last = 0.0F;
        for (int i = 0; i < n; i++) {
            float r1 = hash(q.seed, i, 1), r2 = hash(q.seed, i, 2), r3 = hash(q.seed, i, 3), r4 = hash(q.seed, i, 4);
            Vec3 off = new Vec3(r1 - 0.5F, r2 - 0.5F, r3 - 0.5F).scale(2.0D * spread);
            Vec3 path = p.kind == PRISM ? p.a.add(p.b.subtract(p.a).scale(r4)) : at;
            q.co[i] = (p.kind == PRISM ? path.add(off.scale(0.35D)) : at.add(off));
            Vec3 out = off.lengthSqr() < 1.0E-4D ? UP : off.normalize();
            q.cv[i] = out.scale(speed * (0.5D + r4)).add(0.0D, g > 0.0F ? 0.6D : 1.4D * r2, 0.0D);
            // Half of them while it forms, the rest when it breaks.
            boolean breaking = p.kind != FLAME && p.kind != BOLT && (i % 2 == 1 || shatter);
            q.cb[i] = breaking ? (shatter ? p.life * (SHATTER + 0.03F * r1) : p.life * (0.72F + 0.2F * r1))
                    : p.grow * r2 + (p.kind == FLAME ? p.life * 0.6F * r3 : 0.0F);
            q.cl[i] = 380.0F + 420.0F * r3;
            q.cs[i] = (float) Mth.clamp(0.07D + 0.16D * r1 + spread * 0.03D, 0.06D, 0.3D);
            q.cc[i] = cols[i & 3];
            last = Math.max(last, q.cb[i] + q.cl[i]);
        }
        q.life = last + 50.0F;
        if (PROPS.size() >= MAX_PROPS) {
            PROPS.remove(0);
        }
        PROPS.add(q);
    }

    /** Fire cools into blocky smoke: dark cubes that rise slowly and hang after the flame is gone. */
    private static void smoke(Prop p) {
        int n = p.size > 0.9F ? 4 : p.size > 0.45F ? 3 : 2;
        BreathElement e = p.el;
        Prop q = new Prop();
        q.kind = CUBES;
        q.el = e;
        q.start = p.start;
        q.seed = seeds++;
        q.a = p.a;
        q.gravity = 0.6F;
        q.co = new Vec3[n];
        q.cv = new Vec3[n];
        q.cb = new float[n];
        q.cl = new float[n];
        q.cs = new float[n];
        q.cc = new int[n];
        float last = 0.0F;
        for (int i = 0; i < n; i++) {
            float r1 = hash(q.seed, i, 1), r2 = hash(q.seed, i, 2), r3 = hash(q.seed, i, 3);
            q.co[i] = p.a.add((r1 - 0.5F) * p.size * 0.5F, p.size * (0.7F + 0.4F * r2), (r3 - 0.5F) * p.size * 0.5F);
            q.cv[i] = new Vec3((r1 - 0.5F) * 0.6F, 0.9D + 0.6D * r2, (r3 - 0.5F) * 0.6F);
            q.cb[i] = p.life * (0.45F + 0.35F * r3);
            q.cl[i] = 700.0F + 400.0F * r1;
            q.cs[i] = (float) Mth.clamp(p.size * (0.1D + 0.08D * r2), 0.07D, 0.22D);
            q.cc[i] = i % 3 == 0 ? e.outline : e.dark;
            last = Math.max(last, q.cb[i] + q.cl[i]);
        }
        q.life = last + 50.0F;
        if (PROPS.size() >= MAX_PROPS) {
            PROPS.remove(0);
        }
        PROPS.add(q);
    }

    public static void clear() {
        PROPS.clear();
    }

    public static void register() {
        WorldRenderEvents.END_MAIN.register(context -> {
            if (PROPS.isEmpty()) {
                return;
            }
            MultiBufferSource consumers = context.consumers();
            Minecraft mc = Minecraft.getInstance();
            if (consumers == null || mc.level == null || mc.gameRenderer == null) {
                return;
            }
            camera = mc.gameRenderer.getMainCamera().getPosition();
            MATRIX.identity().translate((float) -camera.x, (float) -camera.y, (float) -camera.z);
            long now = Util.getMillis();
            PROPS.removeIf(p -> now - p.start > p.life);
            Map<RenderType, List<Draw>> passes = new LinkedHashMap<>();
            for (Prop p : PROPS) {
                if (p.a.distanceToSqr(camera) > MAX_DIST_SQR) {
                    continue;
                }
                float t = now - p.start;
                if (t < 0.0F) {
                    continue;
                }
                collect(passes, p, t);
            }
            for (Map.Entry<RenderType, List<Draw>> pass : passes.entrySet()) {
                VertexConsumer vc = consumers.getBuffer(pass.getKey());
                for (Draw d : pass.getValue()) {
                    d.draw(vc);
                }
            }
        });
    }

    // ------------------------------------------------------------------ drawing

    private static void collect(Map<RenderType, List<Draw>> passes, Prop p, float t) {
        float g0 = Mth.clamp(t / p.grow, 0.0F, 1.0F);
        float grow = easeOut(g0);
        // Solids pop past full size, then settle (overshoot), instead of only scaling in.
        float pop = easeOutBack(g0);
        float end = 1.0F - Mth.clamp((t - p.life * 0.72F) / (p.life * 0.28F), 0.0F, 1.0F);
        switch (p.kind) {
            case PRISM -> {
                RenderType type = solidType(p.mat);
                float len;
                float rad;
                if (p.mat == Mat.ICE) {
                    // Ice: overshoot, hold perfectly still, then shatter in one frame.
                    len = pop;
                    rad = t < p.life * SHATTER ? 1.0F : 0.0F;
                } else {
                    // Wood, flesh, blood: retract from the tip and thin out (thin parts go first).
                    len = pop * (0.3F + 0.7F * end);
                    rad = (float) Math.sqrt(end);
                }
                put(passes, outlineType(), vc -> prism(vc, p, len, rad, true));
                put(passes, type, vc -> prism(vc, p, len, rad, false));
            }
            case BOX -> {
                put(passes, outlineType(), vc -> box(vc, p, pop * end, t, true));
                put(passes, solidType(p.mat), vc -> box(vc, p, pop * end, t, false));
            }
            case BALL -> {
                float s = p.size * (p.life < 300.0F ? 1.0F : pop * end);
                put(passes, outlineType(), vc -> ball(vc, p, s * 1.07F + 0.03F, true));
                put(passes, texType("mat_temari", false), vc -> ball(vc, p, s, false));
            }
            case FLASH -> {
                float x = Mth.clamp(t / p.life, 0.0F, 1.0F);
                put(passes, glowType(), vc -> star(vc, p, x, 1.9F, 0.55F, scale(p.el.light, 0.9F * (1.0F - x))));
                put(passes, outlineType(), vc -> star(vc, p, x, 1.12F, 1.25F, p.el.outline));
                put(passes, solidType(Mat.SOLID), vc -> star(vc, p, x, 1.0F, 1.0F, p.el.core));
            }
            case FLAME -> {
                // 3D fire: a cluster of tapering square tongues that sway and lick up.
                // Mixed fire: a 3D core of tongues inside crossed 2D pixel-fire planes, an additive glow round it.
                int frame = (int) ((t / 75.0F) + p.seed) & 3;
                String fire = "mat_" + p.el.art + "_fire_" + frame;
                put(passes, outlineType(), vc -> flame3d(vc, p, t, grow, true));
                put(passes, solidType(Mat.SOLID), vc -> flame3d(vc, p, t, grow, false));
                put(passes, texType(fire, false), vc -> fireCross(vc, p, t, grow, 1.0F, 0xFFFFFF));
                put(passes, TYPES.computeIfAbsent(fire + "#g", k -> RenderType.energySwirl(tex(fire), 0.0F, 0.0F)),
                        vc -> fireCross(vc, p, t, grow, 1.35F, 0x707070));
            }
            case DROP -> put(passes, texType("mat_" + p.el.art + "_drop", false), vc -> drop(vc, p, t));
            case BOLT -> {
                // Main strike, a gap, a thinner return stroke on a new path, then a dying after-flicker.
                int beat;
                float wk;
                if (t < 110.0F) {
                    beat = 0;
                    wk = 1.0F;
                } else if (t < 160.0F) {
                    return;
                } else if (t < 270.0F) {
                    beat = 1;
                    wk = 0.75F;
                } else {
                    beat = 2 + (int) ((t - 270.0F) / 70.0F);
                    if (hash(p.seed, beat, 9) < 0.5F) {
                        return;
                    }
                    wk = 0.5F * end;
                }
                List<Vec3> path = jitter(p, beat);
                float w = p.size * wk;
                put(passes, outlineType(), vc -> bolt(vc, path, w * 1.9F, p.el.mid, true));
                put(passes, solidType(Mat.SOLID), vc -> bolt(vc, path, w, p.el.core, false));
                put(passes, glowType(), vc -> bolt(vc, path, w * 3.0F, scale(p.el.light, 0.55F * end), false));
            }
            case WAVE -> {
                put(passes, glowType(), vc -> wave(vc, p, t));
                // A dark rim just outside the bright band, so the pressure front reads on snow and sky.
                if (t < p.life * 0.6F) {
                    put(passes, outlineType(), vc -> waveRim(vc, p, t));
                }
            }
            case CUBES -> put(passes, solidType(Mat.SOLID), vc -> cubes(vc, p, t));
            default -> {
            }
        }
    }

    private static void put(Map<RenderType, List<Draw>> passes, RenderType type, Draw d) {
        passes.computeIfAbsent(type, k -> new ArrayList<>()).add(d);
    }

    private static void prism(VertexConsumer vc, Prop p, float grow, float end, boolean outline) {
        Vec3 axis = p.b.subtract(p.a);
        double len = axis.length();
        if (len < 1.0E-3D) {
            return;
        }
        Vec3 dir = axis.scale(1.0D / len);
        // Camera inside or right against the piece: skip it rather than fill the screen.
        double along = Mth.clamp(camera.subtract(p.a).dot(dir), 0.0D, len);
        if (camera.distanceTo(p.a.add(dir.scale(along))) < p.r0 * 1.5D + 2.6D) {
            return;
        }
        Vec3 u = perp(dir);
        Vec3 w = dir.cross(u).normalize();
        float rim = outline ? 1.0F + 0.06F / Math.max(0.15F, p.r0) + 0.08F : 1.0F;
        double r0 = p.r0 * end * rim;
        double r1 = p.r1 * end * rim;
        if (r0 < 0.01D && r1 < 0.01D) {
            return;
        }
        Vec3 base = p.a.subtract(dir.scale(outline ? 0.04D : 0.0D));
        Vec3 tip = p.a.add(dir.scale(len * grow + (outline ? 0.06D : 0.0D)));
        int n = p.sides;
        int[] cols = prismColors(p);
        float alpha = 1.0F;
        for (int i = 0; i < n; i++) {
            double a0 = p.twist + i * Mth.TWO_PI / n;
            double a1 = p.twist + (i + 1) * Mth.TWO_PI / n;
            Vec3 o0 = u.scale(Math.cos(a0)).add(w.scale(Math.sin(a0)));
            Vec3 o1 = u.scale(Math.cos(a1)).add(w.scale(Math.sin(a1)));
            Vec3 b0 = base.add(o0.scale(r0));
            Vec3 b1 = base.add(o1.scale(r0));
            Vec3 t0 = tip.add(o0.scale(r1));
            Vec3 t1 = tip.add(o1.scale(r1));
            Vec3 mid = base.add(tip).scale(0.5D).add(o0.add(o1).scale(0.5D * (r0 + r1) * 0.5D));
            Vec3 normal = o0.add(o1).normalize();
            boolean front = normal.dot(camera.subtract(mid)) > 0.0D;
            if (outline) {
                if (front) {
                    continue;
                }
                quadC(vc, b0, b1, t1, t0, p.el.outline, p.el.outline, 1.0F, 1.0F);
            } else {
                float shade = p.mat == Mat.ICE ? 0.86F + 0.14F * shade(normal) : shade(normal);
                quadC(vc, b0, b1, t1, t0, mul(cols[0], shade), mul(cols[1], shade), alpha, (float) (len / Math.max(0.3D, r0 * 2.0D)));
            }
        }
        if (r1 > 0.02D && !outline) {
            for (int i = 0; i < n; i++) {
                double a0 = p.twist + i * Mth.TWO_PI / n;
                double a1 = p.twist + (i + 1) * Mth.TWO_PI / n;
                Vec3 t0 = tip.add(u.scale(Math.cos(a0) * r1)).add(w.scale(Math.sin(a0) * r1));
                Vec3 t1 = tip.add(u.scale(Math.cos(a1) * r1)).add(w.scale(Math.sin(a1) * r1));
                quadC(vc, tip, t0, t1, tip, mul(cols[1], shade(dir)), mul(cols[1], shade(dir)), alpha, 1.0F);
            }
        }
    }

    private static int[] prismColors(Prop p) {
        BreathElement e = p.el;
        return switch (p.mat) {
            case ICE -> new int[]{e.light, e.core};
            case WOOD -> new int[]{e.dark, e.mid};
            case FLESH -> new int[]{e.dark, e.light};
            default -> new int[]{e.dark, e.light};
        };
    }

    private static void box(VertexConsumer vc, Prop p, float s, float t, boolean outline) {
        if (s < 0.02F) {
            return;
        }
        float k = outline ? s + 0.05F / Math.max(0.1F, Math.min(p.hx, Math.min(p.hy, p.hz))) * 0.5F : s;
        double grow = outline ? 0.05D : 0.0D;
        Vec3 c = p.a.add(p.vel.scale(t / 1000.0D));
        if (c.distanceTo(camera) < Math.max(p.hx, Math.max(p.hy, p.hz)) + 1.0D) {
            return;
        }
        Vec3 x = p.ax.scale(p.hx * k + grow);
        Vec3 y = p.ay.scale(p.hy * k + grow);
        Vec3 z = p.az.scale(p.hz * k + grow);
        int[] cols = prismColors(p);
        Vec3[][] faces = {{x, y, z}, {x.scale(-1.0D), y, z}, {y, z, x}, {y.scale(-1.0D), z, x}, {z, x, y},
                {z.scale(-1.0D), x, y}};
        float alpha = 1.0F;
        for (Vec3[] f : faces) {
            Vec3 n = f[0];
            Vec3 mid = c.add(n);
            boolean front = n.dot(camera.subtract(mid)) > 0.0D;
            Vec3 a = mid.add(f[1]).add(f[2]);
            Vec3 b = mid.add(f[1]).subtract(f[2]);
            Vec3 cc = mid.subtract(f[1]).subtract(f[2]);
            Vec3 d = mid.subtract(f[1]).add(f[2]);
            if (outline) {
                if (!front) {
                    quadC(vc, a, b, cc, d, p.el.outline, p.el.outline, 1.0F, 1.0F);
                }
            } else if (front) {
                float sh = shade(n.normalize());
                quadC(vc, a, b, cc, d, mul(cols[1], sh), mul(cols[0], sh), alpha, 1.0F);
            }
        }
    }

    private static void flame3d(VertexConsumer vc, Prop p, float t, float grow, boolean outline) {
        float life = t / p.life;
        float size = p.size * 0.8F * grow * (1.0F - Mth.clamp((life - 0.55F) / 0.45F, 0.0F, 1.0F) * 0.85F);
        if (size < 0.04F) {
            return;
        }
        Vec3 at = p.a.add(p.vel.scale(t / 1000.0D));
        if (at.add(0.0D, size * 0.5D, 0.0D).distanceTo(camera) < size * 0.7D + 0.8D) {
            return; // camera inside the fire
        }
        BreathElement e = p.el;
        float time = t / 1000.0F;
        // Centre tongue (tallest, hottest), then four shorter outer tongues round it.
        for (int k = 0; k < 5; k++) {
            boolean centre = k == 0;
            double ang = p.seed * 0.9D + k * Mth.HALF_PI;
            double off = centre ? 0.0D : size * 0.2D;
            Vec3 foot = at.add(Math.cos(ang) * off, 0.0D, Math.sin(ang) * off);
            float lick = 0.8F + 0.2F * Mth.sin(time * 13.0F + k * 1.7F + p.seed);
            double h = size * (centre ? 1.0D : 0.5D + 0.12D * ((k + p.seed) % 3)) * lick;
            double sway = size * 0.12D;
            Vec3 tip = foot.add(Math.cos(ang) * (centre ? 0.0D : size * 0.12D) + Math.sin(time * 9.0F + k) * sway, h,
                    Math.sin(ang) * (centre ? 0.0D : size * 0.12D) + Math.cos(time * 8.0F + k * 2.0F) * sway);
            double r0 = size * (centre ? 0.2D : 0.15D);
            // White-hot early, then the body cools a step (hot core leaves first, the shape stays).
            boolean cool = life > 0.5F;
            int cBase = centre ? (cool ? e.mid : e.light) : (cool ? e.outline : e.dark);
            int cTip = centre ? (cool ? e.light : e.core) : (cool ? e.dark : e.mid);
            tongue(vc, foot, tip, r0, outline, cBase, cTip, e.outline, ang);
            if (centre && !outline && !cool) {
                // A white-hot core poking out of the middle tongue.
                Vec3 coreTip = foot.add(tip.subtract(foot).scale(0.55D)).add(0.0D, 0.0D, 0.0D);
                tongue(vc, foot.add(0.0D, size * 0.05D, 0.0D), coreTip.add(0.0D, size * 0.02D, 0.0D), r0 * 1.05D, false,
                        e.core, e.core, e.outline, ang + 0.4D);
            }
        }
    }

    /** Two (three when big) crossed vertical planes of animated pixel fire, like a fire block. */
    private static void fireCross(VertexConsumer vc, Prop p, float t, float grow, float scale, int rgb) {
        float life = t / p.life;
        float size = p.size * grow * (1.0F - Mth.clamp((life - 0.55F) / 0.45F, 0.0F, 1.0F) * 0.85F) * scale;
        if (size < 0.05F) {
            return;
        }
        Vec3 at = p.a.add(p.vel.scale(t / 1000.0D)).subtract(0.0D, size * 0.06D, 0.0D);
        if (at.add(0.0D, size * 0.5D, 0.0D).distanceTo(camera) < size * 0.7D + 0.8D) {
            return;
        }
        int planes = p.size > 1.2F ? 3 : 2;
        double h = size * 1.2D;
        double half = size * 0.42D;
        for (int k = 0; k < planes; k++) {
            double a = p.seed * 0.7D + k * Math.PI / planes;
            Vec3 r = new Vec3(Math.cos(a), 0.0D, Math.sin(a)).scale(half);
            quadT(vc, at.subtract(r), at.add(r), at.add(r).add(0.0D, h, 0.0D), at.subtract(r).add(0.0D, h, 0.0D),
                    0.0F, 1.0F, 1.0F, 0.0F, rgb);
        }
    }

    /** One square flame tongue, widest a third of the way up, pointed at the tip. */
    private static void tongue(VertexConsumer vc, Vec3 foot, Vec3 tip, double r0, boolean outline, int cBase, int cTip,
                               int cLine, double twist) {
        Vec3 axis = tip.subtract(foot);
        double len = axis.length();
        if (len < 0.02D) {
            return;
        }
        Vec3 dir = axis.scale(1.0D / len);
        Vec3 u = perp(dir);
        Vec3 w = dir.cross(u).normalize();
        double grow = outline ? 1.25D : 1.0D;
        Vec3 belly = foot.add(axis.scale(0.32D));
        Vec3[] rings = {foot.subtract(dir.scale(outline ? 0.03D : 0.0D)), belly, tip.add(dir.scale(outline ? 0.05D : 0.0D))};
        double[] radii = {r0 * 0.75D * grow, r0 * grow + (outline ? 0.03D : 0.0D), outline ? 0.03D : 0.0D};
        int[] cols = {cBase, blend(cBase, cTip), cTip};
        for (int ring = 0; ring < 2; ring++) {
            for (int i = 0; i < 4; i++) {
                double a0 = twist + i * Mth.HALF_PI;
                double a1 = twist + (i + 1) * Mth.HALF_PI;
                Vec3 o0 = u.scale(Math.cos(a0)).add(w.scale(Math.sin(a0)));
                Vec3 o1 = u.scale(Math.cos(a1)).add(w.scale(Math.sin(a1)));
                Vec3 p0 = rings[ring].add(o0.scale(radii[ring]));
                Vec3 p1 = rings[ring].add(o1.scale(radii[ring]));
                Vec3 q1 = rings[ring + 1].add(o1.scale(radii[ring + 1]));
                Vec3 q0 = rings[ring + 1].add(o0.scale(radii[ring + 1]));
                Vec3 n = o0.add(o1).normalize();
                Vec3 mid = p0.add(p1).add(q0).add(q1).scale(0.25D);
                boolean front = n.dot(camera.subtract(mid)) > 0.0D;
                if (outline) {
                    if (!front) {
                        quadC(vc, p0, p1, q1, q0, cLine, cLine, 1.0F, 1.0F);
                    }
                } else if (front) {
                    float sh = 0.8F + 0.2F * shade(n);
                    quadC(vc, p0, p1, q1, q0, mul(cols[ring], sh), mul(cols[ring + 1], sh), 1.0F, 1.0F);
                }
            }
        }
    }

    private static int blend(int a, int b) {
        int r = (((a >> 16) & 255) + ((b >> 16) & 255)) / 2;
        int g = (((a >> 8) & 255) + ((b >> 8) & 255)) / 2;
        int bl = ((a & 255) + (b & 255)) / 2;
        return (r << 16) | (g << 8) | bl;
    }

    private static void drop(VertexConsumer vc, Prop p, float t) {
        float s = t / 1000.0F;
        Vec3 at = p.a.add(p.vel.scale(s)).add(0.0D, -9.0D * s * s, 0.0D);
        float size = p.size * (1.0F - Mth.clamp((t / p.life - 0.7F) / 0.3F, 0.0F, 1.0F));
        if (size < 0.02F) {
            return;
        }
        Vec3 to = camera.subtract(at);
        Vec3 right = new Vec3(to.z, 0.0D, -to.x);
        right = right.lengthSqr() < 1.0E-6D ? new Vec3(1.0D, 0.0D, 0.0D) : right.normalize();
        Vec3 r = right.scale(size * 0.5D);
        Vec3 h = UP.scale(size * 0.5D);
        quadT(vc, at.subtract(r).subtract(h), at.add(r).subtract(h), at.add(r).add(h), at.subtract(r).add(h),
                0.0F, 1.0F, 1.0F, 0.0F, 0xFFFFFF);
    }

    private static void bolt(VertexConsumer vc, List<Vec3> path, float width, int rgb, boolean outline) {
        for (int i = 0; i + 1 < path.size(); i++) {
            Vec3 a = path.get(i);
            Vec3 b = path.get(i + 1);
            Vec3 d = b.subtract(a);
            if (d.lengthSqr() < 1.0E-6D) {
                continue;
            }
            Vec3 dir = d.normalize();
            Vec3 u = perp(dir).scale(width * 0.5D);
            Vec3 w = dir.cross(perp(dir)).normalize().scale(width * 0.5D);
            Vec3 ae = a.subtract(dir.scale(width * 0.4D));
            Vec3 be = b.add(dir.scale(width * 0.4D));
            Vec3[] offs = {u.add(w), u.subtract(w), u.scale(-1.0D).subtract(w), u.scale(-1.0D).add(w)};
            for (int k = 0; k < 4; k++) {
                Vec3 o0 = offs[k];
                Vec3 o1 = offs[(k + 1) & 3];
                Vec3 mid = ae.add(be).scale(0.5D).add(o0.add(o1).scale(0.5D));
                Vec3 n = o0.add(o1).normalize();
                boolean front = n.dot(camera.subtract(mid)) > 0.0D;
                if (outline == front) {
                    continue;
                }
                quadC(vc, ae.add(o0), ae.add(o1), be.add(o1), be.add(o0), rgb, rgb, 1.0F, 1.0F);
            }
        }
    }

    private static void wave(VertexConsumer vc, Prop p, float t) {
        float life = Mth.clamp(t / p.life, 0.0F, 1.0F);
        float r = p.r0 + (p.r1 - p.r0) * easeOut(life);
        float band = p.size * (1.0F - 0.6F * life);
        float fade = 1.0F - life * life;
        Vec3 n = p.ay;
        Vec3 u = perp(n);
        Vec3 w = n.cross(u).normalize();
        int seg = 36;
        int inner = scale(p.el.light, fade);
        int outer = scale(p.el.mid, fade * 0.8F);
        for (int i = 0; i < seg; i++) {
            double a0 = i * Mth.TWO_PI / seg;
            double a1 = (i + 1) * Mth.TWO_PI / seg;
            Vec3 d0 = u.scale(Math.cos(a0)).add(w.scale(Math.sin(a0)));
            Vec3 d1 = u.scale(Math.cos(a1)).add(w.scale(Math.sin(a1)));
            quadC(vc, p.a.add(d0.scale(r - band)), p.a.add(d1.scale(r - band)), p.a.add(d1.scale(r)),
                    p.a.add(d0.scale(r)), outer, inner, 1.0F, 1.0F);
        }
    }

    /** Four-point star in the camera plane: arms pop out long, then pinch thin and short. */
    private static void star(VertexConsumer vc, Prop p, float x, float grow, float widen, int rgb) {
        float pinch = 1.0F - x;
        double len = p.size * grow * (x < 0.25F ? 0.6F + 1.6F * x : 1.0F - 0.5F * (x - 0.25F));
        double wid = p.size * 0.16D * widen * pinch + (widen > 1.0F ? 0.03D : 0.0D);
        if (wid < 0.01D || len < 0.05D) {
            return;
        }
        Vec3 to = camera.subtract(p.a);
        if (to.lengthSqr() < (p.size + 1.0D) * (p.size + 1.0D)) {
            return;
        }
        Vec3 fwd = to.normalize();
        Vec3 right = perp(fwd);
        Vec3 up = right.cross(fwd).normalize();
        // Outline sits a hair behind the white core so they do not fight.
        Vec3 c = p.a.add(fwd.scale(widen > 1.0F ? -0.03D : 0.0D));
        double tw = p.twist;
        for (int k = 0; k < 4; k++) {
            double a = tw + k * Mth.HALF_PI;
            Vec3 d = right.scale(Math.cos(a)).add(up.scale(Math.sin(a)));
            Vec3 s = right.scale(-Math.sin(a)).add(up.scale(Math.cos(a)));
            // Long vertical arms, shorter horizontal ones.
            double l = len * (k % 2 == 1 ? 1.0D : 0.7D);
            quadC(vc, c, c.add(s.scale(wid)), c.add(d.scale(l)), c.subtract(s.scale(wid)), rgb, rgb, 1.0F, 1.0F);
        }
    }

    private static final Vec3 BALL_AXIS = new Vec3(0.35D, 1.0D, 0.2D).normalize();

    /** Low-poly UV sphere; spin comes from the clock so a ball redrawn every tick turns smoothly. */
    private static void ball(VertexConsumer vc, Prop p, float r, boolean outline) {
        if (r < 0.03F) {
            return;
        }
        Vec3 c = p.a;
        if (c.distanceTo(camera) < r + 0.4D) {
            return;
        }
        Vec3 e3 = BALL_AXIS;
        Vec3 e1 = perp(e3);
        Vec3 e2 = e3.cross(e1).normalize();
        double spin = (Util.getMillis() % 100000L) / 1000.0D * 5.0D;
        int lat = 10;
        int lon = 16;
        for (int i = 0; i < lat; i++) {
            double t0 = Math.PI * i / lat;
            double t1 = Math.PI * (i + 1) / lat;
            for (int j = 0; j < lon; j++) {
                double f0 = Mth.TWO_PI * j / lon + spin;
                double f1 = Mth.TWO_PI * (j + 1) / lon + spin;
                Vec3 n00 = sph(e1, e2, e3, t0, f0);
                Vec3 n01 = sph(e1, e2, e3, t0, f1);
                Vec3 n11 = sph(e1, e2, e3, t1, f1);
                Vec3 n10 = sph(e1, e2, e3, t1, f0);
                Vec3 n = n00.add(n01).add(n11).add(n10).normalize();
                Vec3 mid = c.add(n.scale(r));
                boolean front = n.dot(camera.subtract(mid)) > 0.0D;
                Vec3 a = c.add(n00.scale(r));
                Vec3 b = c.add(n01.scale(r));
                Vec3 cc = c.add(n11.scale(r));
                Vec3 d = c.add(n10.scale(r));
                if (outline) {
                    if (!front) {
                        quadC(vc, a, b, cc, d, 0x0E1430, 0x0E1430, 1.0F, 1.0F);
                    }
                } else if (front) {
                    int sh = scale(0xFFFFFF, 0.78F + 0.22F * shade(n));
                    quadT(vc, a, b, cc, d, j / (float) lon, (j + 1) / (float) lon, i / (float) lat, (i + 1) / (float) lat, sh);
                }
            }
        }
    }

    private static Vec3 sph(Vec3 e1, Vec3 e2, Vec3 e3, double theta, double phi) {
        double st = Math.sin(theta);
        return e1.scale(st * Math.cos(phi)).add(e2.scale(st * Math.sin(phi))).add(e3.scale(Math.cos(theta)));
    }

    private static void waveRim(VertexConsumer vc, Prop p, float t) {
        float life = Mth.clamp(t / p.life, 0.0F, 1.0F);
        float r = p.r0 + (p.r1 - p.r0) * easeOut(life);
        float band = Math.max(0.04F, p.size * 0.22F * (1.0F - life));
        Vec3 n = p.ay;
        Vec3 u = perp(n);
        Vec3 w = n.cross(u).normalize();
        int seg = 36;
        for (int i = 0; i < seg; i++) {
            double a0 = i * Mth.TWO_PI / seg;
            double a1 = (i + 1) * Mth.TWO_PI / seg;
            Vec3 d0 = u.scale(Math.cos(a0)).add(w.scale(Math.sin(a0)));
            Vec3 d1 = u.scale(Math.cos(a1)).add(w.scale(Math.sin(a1)));
            quadC(vc, p.a.add(d0.scale(r)), p.a.add(d1.scale(r)), p.a.add(d1.scale(r + band)), p.a.add(d0.scale(r + band)),
                    p.el.outline, p.el.outline, 1.0F, 1.0F);
        }
    }

    private static void cubes(VertexConsumer vc, Prop p, float t) {
        for (int i = 0; i < p.co.length; i++) {
            float age = (t - p.cb[i]) / 1000.0F;
            float life = p.cl[i] / 1000.0F;
            if (age < 0.0F || age > life) {
                continue;
            }
            // Eased travel: burst out fast, then hang (drag), then droop under gravity.
            double travel = (1.0D - Math.exp(-DRAG * age)) / DRAG * 2.2D;
            Vec3 at = p.co[i].add(p.cv[i].scale(travel)).add(0.0D, 0.5D * p.gravity * age * age * 0.6D, 0.0D);
            if (at.distanceToSqr(camera) < 1.0D) {
                continue;
            }
            float size = p.cs[i] * (1.0F - age / life) * Math.min(1.0F, age * 12.0F + 0.3F);
            if (size < 0.015F) {
                continue;
            }
            float spin = age * 7.0F + i;
            Vec3 x = new Vec3(Math.cos(spin), 0.0D, Math.sin(spin)).scale(size * 0.5D);
            Vec3 z = new Vec3(-Math.sin(spin), 0.0D, Math.cos(spin)).scale(size * 0.5D);
            Vec3 y = UP.scale(size * 0.5D);
            Vec3[][] faces = {{x, y, z}, {x.scale(-1.0D), y, z}, {y, z, x}, {y.scale(-1.0D), z, x}, {z, x, y},
                    {z.scale(-1.0D), x, y}};
            for (Vec3[] f : faces) {
                Vec3 mid = at.add(f[0]);
                if (f[0].dot(camera.subtract(mid)) <= 0.0D) {
                    continue;
                }
                int col = mul(p.cc[i], shade(f[0].normalize()));
                quadC(vc, mid.add(f[1]).add(f[2]), mid.add(f[1]).subtract(f[2]), mid.subtract(f[1]).subtract(f[2]),
                        mid.subtract(f[1]).add(f[2]), col, col, 1.0F, 1.0F);
            }
        }
    }

    private static List<Vec3> jitter(Prop p, int beat) {
        List<Vec3> out = new ArrayList<>(p.path.size());
        double amp = p.size * 1.2D;
        for (int i = 0; i < p.path.size(); i++) {
            Vec3 q = p.path.get(i);
            if (i > 0 && i < p.path.size() - 1) {
                q = q.add((hash(p.seed, beat * 31 + i, 1) - 0.5F) * amp, (hash(p.seed, beat * 31 + i, 2) - 0.5F) * amp,
                        (hash(p.seed, beat * 31 + i, 3) - 0.5F) * amp);
            }
            out.add(q);
        }
        return out;
    }

    // ------------------------------------------------------------------ vertices

    /** Quad with colour cA on edge a-b and cB on edge c-d (a gradient along the piece). */
    private static void quadC(VertexConsumer vc, Vec3 a, Vec3 b, Vec3 c, Vec3 d, int cA, int cB, float alpha, float vRepeat) {
        // Wound towards the camera: the no-cull entity pipeline darkens back faces.
        if (facing(a, b, c)) {
            vertex(vc, a, 0.0F, 0.0F, cA, alpha);
            vertex(vc, b, 1.0F, 0.0F, cA, alpha);
            vertex(vc, c, 1.0F, vRepeat, cB, alpha);
            vertex(vc, d, 0.0F, vRepeat, cB, alpha);
        } else {
            vertex(vc, a, 0.0F, 0.0F, cA, alpha);
            vertex(vc, d, 0.0F, vRepeat, cB, alpha);
            vertex(vc, c, 1.0F, vRepeat, cB, alpha);
            vertex(vc, b, 1.0F, 0.0F, cA, alpha);
        }
    }

    private static boolean facing(Vec3 a, Vec3 b, Vec3 c) {
        Vec3 n = b.subtract(a).cross(c.subtract(a));
        return n.dot(camera.subtract(a)) >= 0.0D;
    }

    private static void quadT(VertexConsumer vc, Vec3 a, Vec3 b, Vec3 c, Vec3 d, float u0, float u1, float v0, float v1,
                              int rgb) {
        if (facing(a, b, c)) {
            vertex(vc, a, u0, v0, rgb, 1.0F);
            vertex(vc, b, u1, v0, rgb, 1.0F);
            vertex(vc, c, u1, v1, rgb, 1.0F);
            vertex(vc, d, u0, v1, rgb, 1.0F);
        } else {
            vertex(vc, a, u0, v0, rgb, 1.0F);
            vertex(vc, d, u0, v1, rgb, 1.0F);
            vertex(vc, c, u1, v1, rgb, 1.0F);
            vertex(vc, b, u1, v0, rgb, 1.0F);
        }
    }

    private static void vertex(VertexConsumer vc, Vec3 p, float u, float v, int rgb, float alpha) {
        vc.addVertex(MATRIX, (float) p.x, (float) p.y, (float) p.z)
                .setColor(((rgb >> 16) & 255) / 255.0F, ((rgb >> 8) & 255) / 255.0F, (rgb & 255) / 255.0F, alpha)
                .setUv(u, v)
                .setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(LightTexture.FULL_BRIGHT)
                .setNormal(0.0F, 1.0F, 0.0F);
    }

    // ------------------------------------------------------------------ render types

    private static RenderType solidType(Mat mat) {
        return switch (mat) {
            case ICE -> texType("mat_ice", false);
            case WOOD -> texType("mat_wood", false);
            case FLESH -> texType("mat_flesh", false);
            default -> texType("mat_solid", false);
        };
    }

    private static RenderType outlineType() {
        return texType("mat_solid", false);
    }

    private static RenderType glowType() {
        return TYPES.computeIfAbsent("#glow", k -> RenderType.energySwirl(tex("mat_solid"), 0.0F, 0.0F));
    }

    private static RenderType texType(String name, boolean translucent) {
        return TYPES.computeIfAbsent(name + (translucent ? "#t" : ""), k -> translucent
                ? RenderType.entityTranslucent(tex(name)) : RenderType.entityCutoutNoCull(tex(name)));
    }

    private static ResourceLocation tex(String name) {
        return ResourceLocation.fromNamespaceAndPath("kimetsu", "textures/particle/" + name + ".png");
    }

    // ------------------------------------------------------------------ maths

    private static Vec3 perp(Vec3 dir) {
        Vec3 ref = Math.abs(dir.y) > 0.9D ? new Vec3(1.0D, 0.0D, 0.0D) : UP;
        return dir.cross(ref).normalize();
    }

    private static float shade(Vec3 n) {
        return 0.62F + 0.38F * (float) Math.max(0.0D, n.dot(LIGHT));
    }

    private static int mul(int rgb, float k) {
        return scale(rgb, k);
    }

    private static int scale(int rgb, float k) {
        int r = Mth.clamp((int) (((rgb >> 16) & 255) * k), 0, 255);
        int g = Mth.clamp((int) (((rgb >> 8) & 255) * k), 0, 255);
        int b = Mth.clamp((int) ((rgb & 255) * k), 0, 255);
        return (r << 16) | (g << 8) | b;
    }

    /** 0 to 1 with a ~12% overshoot before settling. */
    private static float easeOutBack(float x) {
        float c1 = 1.2F;
        float c3 = c1 + 1.0F;
        float k = x - 1.0F;
        return 1.0F + c3 * k * k * k + c1 * k * k;
    }

    private static float easeOut(float x) {
        float k = 1.0F - x;
        return 1.0F - k * k * k;
    }

    private static float hash(int seed, int i, int salt) {
        int h = seed * 374761393 + i * 668265263 + salt * 2147483647;
        h = (h ^ (h >>> 13)) * 1274126177;
        h ^= h >>> 16;
        return (h & 0xFFFFFF) / (float) 0x1000000;
    }
}
