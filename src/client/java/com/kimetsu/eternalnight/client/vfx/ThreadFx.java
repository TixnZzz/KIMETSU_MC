package com.kimetsu.eternalnight.client.vfx;

import com.kimetsu.eternalnight.ability.SkillIds;
import com.kimetsu.eternalnight.ability.data.AbilityDefinition;
import com.kimetsu.eternalnight.ability.thread.CuttingWheel;
import com.kimetsu.eternalnight.ability.thread.ThreadArts;
import com.kimetsu.eternalnight.ability.thread.ThreadCage;
import com.kimetsu.eternalnight.ability.thread.ThreadCut;
import com.kimetsu.eternalnight.ability.thread.AyameKago;
import com.kimetsu.eternalnight.ability.thread.BloodThread;
import com.kimetsu.eternalnight.ability.thread.SkyThreads;
import com.kimetsu.eternalnight.ability.thread.SpiderWeb;
import com.kimetsu.eternalnight.ability.thread.ThreadPull;
import com.kimetsu.eternalnight.ability.thread.ThreadSnare;
import com.kimetsu.eternalnight.ability.thread.ThreadWhip;
import com.kimetsu.eternalnight.ability.thread.WebWall;
import com.kimetsu.eternalnight.charge.ChargeRules;
import com.kimetsu.eternalnight.charge.ChargeSpec;
import com.kimetsu.eternalnight.client.charge.ChargeClient;
import com.kimetsu.eternalnight.client.light.PowerColors;
import com.kimetsu.eternalnight.client.light.SkillLights;
import com.kimetsu.eternalnight.network.AbilityFxPayload;
import com.kimetsu.eternalnight.particle.ModParticles;
import com.mojang.blaze3d.vertex.VertexConsumer;

import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

import org.joml.Matrix4f;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

/**
 * Client drawing of the demon Thread Blood Art (Rui style), one
 * {@code ability_fx} event per cast. Same five layers as the Water stroke
 * (VFX_STYLE_GUIDE §3) but the identity is a thread: thin, straight, taut.
 * <ol>
 *   <li>core strip, cutout, {@code thread_band} (silk) or {@code thread_band_blood}</li>
 *   <li>voxel beads along the thread ({@link VoxelDraw}, palette colours)</li>
 *   <li>barbs, additive, scroll toward the head ({@code thread_band_spikes})</li>
 *   <li>glow band, additive ({@code thread_band_glow})</li>
 *   <li>bloom: the core again, additive</li>
 * </ol>
 * A thread flies out a little slack, snaps taut, flashes blood red on the
 * cut, then breaks from the root and its beads fall. No mist, no blur.
 * Geometry comes from the same helpers the server hits with.
 */
public final class ThreadFx {

    // Palettes (5 colours each). Silk = normal thread, Blood = the cut / blood thread.
    public static final int SILK_CORE = 0xFFFFFF;
    public static final int SILK_LIGHT = 0xF2ECF2;
    public static final int SILK_MID = 0xC8B4CC;
    public static final int SILK_DARK = 0x7A5A7E;
    public static final int SILK_OUTLINE = 0x1E0E22;
    public static final int BLOOD_CORE = 0xFFF0F0;
    public static final int BLOOD_LIGHT = 0xFF9AAA;
    public static final int BLOOD_MID = 0xE0203C;
    public static final int BLOOD_DARK = 0x8A0A1E;
    public static final int BLOOD_OUTLINE = 0x24040A;

    private static final RenderType CORE_SILK = RenderType.entityCutoutNoCull(texture("thread_band"));
    private static final RenderType CORE_BLOOD = RenderType.entityCutoutNoCull(texture("thread_band_blood"));
    private static final RenderType SPIKES = RenderType.energySwirl(texture("thread_band_spikes"), 0.0F, 0.0F);
    private static final RenderType GLOW = RenderType.energySwirl(texture("thread_band_glow"), 0.0F, 0.0F);
    private static final RenderType BLOOM_SILK = RenderType.energySwirl(texture("thread_band"), 0.0F, 0.0F);
    private static final RenderType BLOOM_BLOOD = RenderType.energySwirl(texture("thread_band_blood"), 0.0F, 0.0F);

    /** 32x8 texture: one tile is 4 widths long, so it never stretches. */
    private static final float TILE = 4.0F;
    private static final float GLOW_WIDTH = 3.0F;
    private static final float SPIKE_WIDTH = 3.2F;
    private static final float SPIKE_SCROLL = 3.0F;
    private static final float BEAD_SPACING = 0.42F;
    private static final double RENDER_DISTANCE_SQR = 96.0D * 96.0D;
    private static final int MAX_LINES = 900;
    private static final int MAX_CUBES = 2500;
    private static final double GRAVITY = 0.04D; // blocks / tick^2

    private static final Vec3 UP = new Vec3(0.0D, 1.0D, 0.0D);
    private static final Matrix4f MATRIX = new Matrix4f();

    @FunctionalInterface
    public interface Ends {
        /** out[0] = root, out[1] = tip, at {@code t} ticks after the line was born. */
        void at(double t, Vec3[] out);
    }

    /** One thread. Times are in ticks since {@link #born}. */
    private static final class Line {
        double born;
        Ends ends;
        float grow = 2.0F;
        float taut = 2.0F;
        float life = 12.0F;
        float breakDur = 5.0F;
        float width = 0.18F;
        float sag = 0.0F;
        boolean blood;
        float flashFrom = -1.0F;
        float flashTo = -1.0F;
        boolean beads = true;
        boolean ghost;
        boolean snip;
        boolean snipped;
        /** 0..1 glow strength by time (cage brightens while it warns). */
        java.util.function.DoubleUnaryOperator glow = t -> 1.0D;
        int seed;
    }

    private record Burst(Vec3 center, double born, int count, double speed, boolean blood, int seed) {
    }

    private record Ring(Vec3 center, double born, double radius, float life, boolean warn, boolean blood) {
    }

    private record Speck(Vec3 pos, double born, float life, float size, int rgb) {
    }

    /** One polyline to draw this frame. */
    private record Draw(List<Vec3> points, float width, boolean blood, float glow, float alpha, boolean ghost, float length) {
    }

    private static final List<Line> LINES = new ArrayList<>();
    private static final List<Burst> BURSTS = new ArrayList<>();
    private static final List<Ring> RINGS = new ArrayList<>();
    private static final List<Speck> SPECKS = new ArrayList<>();

    private static Vec3 camera = Vec3.ZERO;
    private static int nextSeed = 1;

    private ThreadFx() {
    }

    private static ResourceLocation texture(String name) {
        return ResourceLocation.fromNamespaceAndPath("kimetsu", "textures/particle/" + name + ".png");
    }

    private static double now() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) {
            return 0.0D;
        }
        return mc.level.getGameTime() + mc.getDeltaTracker().getGameTimeDeltaPartialTick(false);
    }

    public static void clear() {
        LINES.clear();
        BURSTS.clear();
        RINGS.clear();
        SPECKS.clear();
        SNARES.clear();
        BLOOD_UNTIL.clear();
        HOLD_PIN.clear();
        KNOWN.clear();
    }

    // =====================================================================
    // Events
    // =====================================================================

    /** Casters seen using Thread art (for claw marks on their bare-hand swings). */
    private static final java.util.Set<Integer> KNOWN = new java.util.HashSet<>();
    /** Caster id -> game tick their Blood Thread buff ends (red threads). */
    private static final Map<Integer, Double> BLOOD_UNTIL = new java.util.HashMap<>();
    /** Ult hold: caster id -> pinned cage centre (fixed when the hold began, like the server). */
    private static final Map<Integer, Vec3> HOLD_PIN = new java.util.HashMap<>();
    /** Lines created right now are blood red (caster in Blood Thread). */
    private static boolean castBlood;

    public static boolean knownThread(int entityId) {
        return KNOWN.contains(entityId);
    }

    public static void handle(AbilityFxPayload payload, Vec3 look) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) {
            return;
        }
        double born = mc.level.getGameTime();
        Vec3 at = new Vec3(payload.x(), payload.y(), payload.z());
        int caster = payload.casterId();
        float power = payload.power();
        if (payload.form() < 197) {
            KNOWN.add(caster);
            boolean blood = power >= 10.0F;
            if (blood) {
                power -= 10.0F;
            }
            Double until = BLOOD_UNTIL.get(caster);
            castBlood = blood || (until != null && until > born);
        } else {
            castBlood = false;
        }
        switch (payload.form()) {
            case 101 -> threadCut(born, at, look);
            case 102 -> spiderWeb(mc.level, born, caster, at, look);
            case 103 -> cuttingWheel(mc.level, born, at, look);
            case 104 -> threadCage(born, at, look);
            case 105 -> threadPull(born, caster, at, look, power);
            case 106 -> webWall(born, at, look);
            case 107 -> threadSnare(born, at, look);
            case 108 -> bloodThread(born, caster, at, look);
            case 109 -> threadWhip(born, caster, at, look);
            case 110 -> skyThreads(born, at, look);
            case 111 -> ayameKago(born, caster, at, look, power);
            case ThreadArts.FX_SNARE -> snareSprung(born, at);
            case ThreadArts.FX_CLAW -> {
                KNOWN.add(caster);
                clawMarks(born, at, look, Math.round(power), true);
            }
            case ThreadArts.FX_HIT -> hitBurst(born, at, power);
            case ThreadArts.FX_CLAW_SWING -> {
                KNOWN.add(caster);
                // The local player predicted its own claw on the right click.
                if (mc.level.getEntity(caster) instanceof net.minecraft.world.entity.player.Player p && p != mc.player) {
                    com.kimetsu.eternalnight.client.anim.PlayerAnimator.claw(p);
                }
            }
            default -> {
            }
        }
        castBlood = false;
    }

    /** Where the caster's hand is now (follows the body), or the cast position. */
    private static Vec3 casterFeet(int id, Vec3 fallback) {
        Minecraft mc = Minecraft.getInstance();
        Entity e = mc.level == null ? null : mc.level.getEntity(id);
        return e == null ? fallback : e.position();
    }

    /** A plain straight thread. */
    private static Line seg(double born, Vec3 a, Vec3 b, float grow, float life, float brk, float width) {
        Line line = line(born, (t, out) -> {
            out[0] = a;
            out[1] = b;
        });
        line.grow = grow;
        line.taut = grow;
        line.life = life;
        line.breakDur = brk;
        line.width = width;
        line.sag = 0.2F;
        LINES.add(line);
        return line;
    }

    /**
     * A thread arc swept from {@code from} to {@code to} degrees (0 = straight
     * ahead, + = right) at {@code radius} around {@code center}, tilted by
     * {@code tilt} (height change across the sweep). Segments appear in sweep
     * order over {@code sweep} ticks: reads as a lash, not a static ring.
     */
    private static void arc(double born, Vec3 center, Vec3 look, double radius, double from, double to, double tilt,
                            int segments, float sweep, float life, float brk, float width, float flashAt) {
        Vec3 right = ThreadArts.right(look);
        for (int k = 0; k < segments; k++) {
            double u0 = k / (double) segments;
            double u1 = (k + 1) / (double) segments;
            Vec3 a = arcPoint(center, look, right, radius, from + (to - from) * u0, tilt * (u0 - 0.5D));
            Vec3 b = arcPoint(center, look, right, radius, from + (to - from) * u1, tilt * (u1 - 0.5D));
            float delay = (float) (sweep * u0);
            Line l = seg(born + delay, a, b, Math.max(0.5F, sweep / segments), life - delay, brk, width);
            l.sag = 0.0F;
            l.flashFrom = flashAt - delay;
            l.flashTo = flashAt - delay + 3.0F;
            l.snip = k == segments - 1;
        }
    }

    private static Vec3 arcPoint(Vec3 c, Vec3 look, Vec3 right, double r, double deg, double h) {
        double a = Math.toRadians(deg);
        return c.add(look.scale(Math.cos(a) * r)).add(right.scale(Math.sin(a) * r)).add(0.0D, h, 0.0D);
    }

    // ------------------------------------------------------------------ 2 Spider Web (two hands)

    private static void spiderWeb(ClientLevel level, double born, int caster, Vec3 impact, Vec3 look) {
        AbilityDefinition def = SpiderWeb.DATA.get();
        if (def == null) {
            return;
        }
        Vec3 start = ThreadArts.hand(casterFeet(caster, impact), look, def.num("hand.height"), 0);
        int flight = SpiderWeb.flightTicks(def, start, impact);
        // The ball: a small spinning knot of 6 threads flying start -> impact.
        Vec3 path = impact.subtract(start);
        for (int k = 0; k < 6; k++) {
            final int i = k;
            Line l = line(born, (t, out) -> {
                double u = Mth.clamp(t / flight, 0.0D, 1.0D);
                Vec3 c = start.add(path.scale(u));
                double a = t * 0.9D + i * Math.PI / 3.0D;
                Vec3 off = ThreadArts.right(look).scale(Math.cos(a) * 0.35D).add(0.0D, Math.sin(a) * 0.35D, 0.0D);
                out[0] = c.subtract(off);
                out[1] = c.add(off);
            });
            l.grow = 1.0F;
            l.taut = 1.0F;
            l.life = flight + 1.0F;
            l.breakDur = 0.0F;
            l.width = 0.16F;
            l.beads = true;
            LINES.add(l);
        }
        AbilityFxClient.later(flight, () -> {
            Vec3 web = ThreadArts.ground(level, impact, def.num("web.drop"), Minecraft.getInstance().player);
            double r = def.num("web.radius");
            float life = (float) def.num("web.life_ticks");
            double t0 = now();
            // Flat web: 8 spokes + 3 stair-stepped rings, just above the ground.
            Vec3 c = web.add(0.0D, 0.06D, 0.0D);
            for (int s = 0; s < 8; s++) {
                double a = Math.PI * 2.0D * s / 8.0D;
                Vec3 tip = c.add(Math.cos(a) * r, 0.0D, Math.sin(a) * r);
                Line l = seg(t0 + s * 0.25D, c, tip, 2.0F, life, 6.0F, 0.14F);
                l.sag = 0.0F;
                l.snip = s % 2 == 0;
            }
            for (int ring = 1; ring <= 3; ring++) {
                double rr = r * ring / 3.0D;
                for (int s = 0; s < 8; s++) {
                    double a0 = Math.PI * 2.0D * s / 8.0D;
                    double a1 = Math.PI * 2.0D * (s + 1) / 8.0D;
                    Line l = seg(t0 + 1.5D + ring * 0.6D, c.add(Math.cos(a0) * rr, 0.0D, Math.sin(a0) * rr),
                            c.add(Math.cos(a1) * rr, 0.0D, Math.sin(a1) * rr), 1.5F, life - 2.0F, 6.0F, 0.11F);
                    l.sag = 0.0F;
                }
            }
            BURSTS.add(new Burst(c.add(0.0D, 0.3D, 0.0D), t0, 30, 0.24D, false, nextSeed++));
            impactStar(t0, c.add(0.0D, 0.5D, 0.0D), 1.6D, false);
            RINGS.add(new Ring(c, t0, r, 8.0F, false, false));
        });
    }

    // ------------------------------------------------------------------ 5 Thread Pull (left hand)

    private static void threadPull(double born, int caster, Vec3 point, Vec3 look, float power) {
        AbilityDefinition def = ThreadPull.DATA.get();
        if (def == null) {
            return;
        }
        float grow = (float) def.num("line.grow_ticks");
        // From the left hand to the target / block; when it catches, a wave of cubes runs back to the hand.
        Line l = line(born, (t, out) -> {
            Vec3 hand = ThreadArts.hand(casterFeet(caster, point), look, def.num("hand.height"), -1);
            out[0] = hand;
            out[1] = point;
        });
        l.grow = grow;
        l.taut = grow;
        l.life = grow + (power > 0.0F ? 6.0F : 3.0F);
        l.breakDur = 4.0F;
        l.width = 0.2F;
        l.flashFrom = power > 0.0F ? grow : -1.0F;
        l.flashTo = grow + 4.0F;
        l.snip = true;
        LINES.add(l);
        if (power > 0.0F) {
            AbilityFxClient.later((int) grow, () -> {
                double t0 = now();
                BURSTS.add(new Burst(point, t0, power >= 1.0F ? 16 : 10, 0.2D, power >= 1.0F, nextSeed++));
                glow(point, power >= 1.0F, 6.0F, 12);
                for (int k = 0; k < 6; k++) {
                    SPECKS.add(new Speck(point, t0 + k, 3.0F, 0.18F, k % 2 == 0 ? SILK_CORE : BLOOD_MID));
                }
            });
        }
    }

    // ------------------------------------------------------------------ 6 Web Wall (two hands spread)

    private static void webWall(double born, Vec3 center, Vec3 look) {
        AbilityDefinition def = WebWall.DATA.get();
        if (def == null) {
            return;
        }
        Vec3 right = ThreadArts.right(look);
        double hw = def.num("wall.width") * 0.5D;
        double h = def.num("wall.height");
        float life = (float) def.num("wall.life_ticks");
        int cols = 6;
        int rows = 4;
        // Verticals rise from the ground left -> right, then the horizontals string across.
        for (int i = 0; i < cols; i++) {
            double x = -hw + 2.0D * hw * i / (cols - 1);
            Vec3 a = center.add(right.scale(x)).add(0.0D, 0.04D, 0.0D);
            Line l = seg(born + i * 0.5D, a, a.add(0.0D, h, 0.0D), 2.0F, life - i * 0.5F, 6.0F, 0.16F);
            l.sag = 0.0F;
            l.snip = i % 2 == 0;
        }
        for (int j = 1; j <= rows; j++) {
            double y = h * j / (rows + 0.3D);
            Line l = seg(born + 2.0D + j * 0.5D, center.add(right.scale(-hw)).add(0.0D, y, 0.0D),
                    center.add(right.scale(hw)).add(0.0D, y, 0.0D), 2.0F, life - 2.0F - j * 0.5F, 6.0F, 0.13F);
            l.sag = 0.12F;
        }
        // Two diagonals: the net reads as a web, not a fence.
        seg(born + 4.0D, center.add(right.scale(-hw)).add(0.0D, 0.1D, 0.0D), center.add(right.scale(hw)).add(0.0D, h, 0.0D),
                2.0F, life - 4.0F, 6.0F, 0.1F).sag = 0.0F;
        seg(born + 4.5D, center.add(right.scale(hw)).add(0.0D, 0.1D, 0.0D), center.add(right.scale(-hw)).add(0.0D, h, 0.0D),
                2.0F, life - 4.5F, 6.0F, 0.1F).sag = 0.0F;
        RINGS.add(new Ring(center, born, hw, 8.0F, false, false));
    }

    // ------------------------------------------------------------------ 7 Thread Snare (one hand, ground)

    private static final List<Line> SNARES = new ArrayList<>();

    private static void threadSnare(double born, Vec3 feet, Vec3 look) {
        AbilityDefinition def = ThreadSnare.DATA.get();
        if (def == null) {
            return;
        }
        Vec3[] ends = ThreadSnare.ends(def, feet, look);
        // Three faint ground threads across the trigger width (centre + both edges), cross-tied.
        Vec3 side = ThreadArts.right(look).scale(def.num("trap.trigger_radius") * 0.8D);
        for (int k = -1; k <= 1; k++) {
            Vec3 off = side.scale(k);
            Line l = seg(born + 3.0D + Math.abs(k), ends[0].add(off), ends[1].add(off), 4.0F,
                    (float) def.num("trap.life_ticks"), 4.0F, k == 0 ? 0.1F : 0.07F);
            l.sag = 0.0F;
            l.glow = t -> 0.35D; // faint, but always visible
            SNARES.add(l);
        }
        for (int k = 1; k <= 4; k++) {
            Vec3 m = ends[0].add(ends[1].subtract(ends[0]).scale(k / 5.0D));
            Line tie = seg(born + 5.0D, m.subtract(side), m.add(side), 1.0F, (float) def.num("trap.life_ticks") - 2.0F, 4.0F, 0.06F);
            tie.sag = 0.0F;
            tie.beads = false;
            tie.glow = t -> 0.3D;
            SNARES.add(tie);
        }
        BURSTS.add(new Burst(ends[0], born + 3.0D, 6, 0.1D, false, nextSeed++));
    }

    private static void snareSprung(double born, Vec3 at) {
        // The thread under the victim snaps up and coils around the legs: a rising helix of cubes + lines.
        for (Line s : SNARES) {
            Vec3[] e = new Vec3[2];
            s.ends.at(0.0D, e);
            if (ThreadArts.toSegment(at, e[0], e[1]) < 2.0D) {
                s.life = (float) (born - s.born) + 3.0F;
                s.breakDur = 3.0F;
            }
        }
        for (int k = 0; k < 4; k++) {
            final int i = k;
            Line coil = line(born + k * 0.5D, (t, out) -> {
                double a0 = i * Math.PI / 2.0D + t * 0.6D;
                double a1 = a0 + Math.PI * 0.8D;
                out[0] = at.add(Math.cos(a0) * 0.55D, 0.1D + i * 0.25D, Math.sin(a0) * 0.55D);
                out[1] = at.add(Math.cos(a1) * 0.55D, 0.35D + i * 0.25D, Math.sin(a1) * 0.55D);
            });
            coil.grow = 1.5F;
            coil.taut = 1.5F;
            coil.life = 20.0F;
            coil.breakDur = 6.0F;
            coil.width = 0.14F;
            coil.blood = true;
            LINES.add(coil);
        }
        BURSTS.add(new Burst(at.add(0.0D, 0.4D, 0.0D), born, 16, 0.2D, true, nextSeed++));
        RINGS.add(new Ring(at, born, 0.9D, 8.0F, false, true));
    }

    // ------------------------------------------------------------------ 8 Blood Thread (both hands)

    private static void bloodThread(double born, int caster, Vec3 feet, Vec3 look) {
        AbilityDefinition def = BloodThread.DATA.get();
        BLOOD_UNTIL.put(caster, born + (def == null ? 200.0D : def.num("buff.ticks")));
        // Blood runs from the cut palm up both arms: 4 red threads spiral around the body, then drip.
        for (int k = 0; k < 4; k++) {
            final int i = k;
            Line l = line(born + 2.0D + k * 0.5D, (t, out) -> {
                Vec3 f = casterFeet(caster, feet);
                double a0 = i * Math.PI / 2.0D + t * 0.35D;
                double a1 = a0 + 1.4D;
                out[0] = f.add(Math.cos(a0) * 0.6D, 0.5D + i * 0.3D, Math.sin(a0) * 0.6D);
                out[1] = f.add(Math.cos(a1) * 0.6D, 0.9D + i * 0.3D, Math.sin(a1) * 0.6D);
            });
            l.grow = 2.0F;
            l.taut = 2.0F;
            l.life = 14.0F;
            l.breakDur = 6.0F;
            l.width = 0.15F;
            l.blood = true;
            LINES.add(l);
        }
        Vec3 hand = ThreadArts.hand(feet, look, 1.2D, 0);
        BURSTS.add(new Burst(hand, born + 2.0D, 22, 0.16D, true, nextSeed++));
        RINGS.add(new Ring(feet, born + 3.0D, 1.4D, 10.0F, false, true));
    }

    // ------------------------------------------------------------------ 9 Thread Whip (L, R, both)

    private static void threadWhip(double born, int caster, Vec3 feet, Vec3 look) {
        AbilityDefinition def = ThreadWhip.DATA.get();
        if (def == null) {
            return;
        }
        double r = def.num("lash.radius");
        double half = def.num("lash.angle") * 0.5D;
        int every = def.ticks("lash.interval_ticks");
        int count = def.ticks("lash.count");
        for (int i = 0; i < count; i++) {
            final int lash = i;
            AbilityFxClient.later(i * every, () -> {
                double t0 = now();
                Vec3 f = casterFeet(caster, feet);
                Vec3 lk = currentLook(caster, look);
                Vec3 c = f.add(0.0D, 1.1D, 0.0D);
                glow(c.add(lk.scale(r * 0.6D)), lash == count - 1, 7.0F, 10);
                if (lash == count - 1) {
                    // Finisher, both hands: two lashes crossing (X), blood flash.
                    arc(t0, c, lk, r, -half, half, -0.8D, 10, 2.0F, 9.0F, 5.0F, 0.2F, 1.0F);
                    arc(t0, c, lk, r, half, -half, -0.8D, 10, 2.0F, 9.0F, 5.0F, 0.2F, 1.0F);
                    BURSTS.add(new Burst(c.add(lk.scale(r * 0.7D)), t0 + 2.0D, 20, 0.22D, true, nextSeed++));
                } else if (lash % 2 == 0) {
                    arc(t0, c, lk, r, -half, half, 0.6D, 9, 2.0F, 8.0F, 5.0F, 0.17F, 1.0F); // left hand: left -> right
                } else {
                    arc(t0, c, lk, r, half, -half, 0.6D, 9, 2.0F, 8.0F, 5.0F, 0.17F, 1.0F); // right hand: right -> left
                }
            });
        }
    }

    private static Vec3 currentLook(int id, Vec3 fallback) {
        Minecraft mc = Minecraft.getInstance();
        Entity e = mc.level == null ? null : mc.level.getEntity(id);
        if (e == null) {
            return fallback;
        }
        Vec3 l = Vec3.directionFromRotation(0.0F, e.getYRot());
        return new Vec3(l.x, 0.0D, l.z).normalize();
    }

    // ------------------------------------------------------------------ 10 Falling Sky Threads

    private static void skyThreads(double born, Vec3 center, Vec3 look) {
        AbilityDefinition def = SkyThreads.DATA.get();
        if (def == null) {
            return;
        }
        double height = def.num("fall.height");
        int count = def.ticks("fall.count");
        float drop = (float) def.num("fall.drop_ticks");
        RINGS.add(new Ring(center, born, def.num("fall.radius") + 0.6D, SkyThreads.landTick(def, count - 1), true, false));
        float span = SkyThreads.landTick(def, count - 1) + 10.0F;
        webSigil(born, center, def.num("fall.radius") + 1.0D, span, false);
        // A web strung in the sky above the spot: the spears hang from it, then drop.
        Vec3 hub = center.add(0.0D, def.num("fall.height") + 0.5D, 0.0D);
        for (int i = 1; i < count; i++) {
            Vec3 top = SkyThreads.point(def, center, look, i).add(0.0D, def.num("fall.height"), 0.0D);
            Vec3 next = SkyThreads.point(def, center, look, i == count - 1 ? 1 : i + 1).add(0.0D, def.num("fall.height"), 0.0D);
            Line spoke = seg(born + i * 0.3D, hub, top, 2.0F, span, 6.0F, 0.14F);
            spoke.sag = 0.15F;
            Line rim = seg(born + 2.0D + i * 0.3D, top, next, 1.5F, span - 2.0F, 6.0F, 0.12F);
            rim.sag = 0.2F;
        }
        for (int i = 0; i < count; i++) {
            Vec3 p = SkyThreads.point(def, center, look, i);
            int land = SkyThreads.landTick(def, i);
            Vec3 top = p.add(0.0D, height, 0.0D);
            // The spear: grows from the sky down to the ground in drop ticks, stands, then snaps.
            Line l = seg(born + land - drop, top, p.add(0.0D, 0.05D, 0.0D), drop, drop + 8.0F, 5.0F, 0.24F);
            l.sag = 0.0F;
            l.flashFrom = drop;
            l.flashTo = drop + 3.0F;
            l.snip = true;
            AbilityFxClient.later(land, () -> {
                double t0 = now();
                BURSTS.add(new Burst(p.add(0.0D, 0.2D, 0.0D), t0, 22, 0.26D, true, nextSeed++));
                impactStar(t0, p.add(0.0D, 0.4D, 0.0D), 1.3D, true);
                RINGS.add(new Ring(p, t0, 1.2D, 8.0F, false, true));
            });
        }
    }

    // ------------------------------------------------------------------ 11 ULT Cage of Death

    private static void ayameKago(double born, int caster, Vec3 center, Vec3 look, float power) {
        AbilityDefinition def = AyameKago.DATA.get();
        if (def == null) {
            return;
        }
        HOLD_PIN.remove(caster);
        webSigil(born, center, AyameKago.radius(def, power) + 1.0D, (float) def.num("cut.delay_ticks") + 14.0F, true);
        webSigil(born + 2.0D, center, AyameKago.radius(def, power) * 0.5D, (float) def.num("cut.delay_ticks") + 12.0F, true);
        double r = AyameKago.radius(def, power);
        double height = def.num("cage.height");
        int meridians = def.ticks("cage.meridians");
        int rings = def.ticks("cage.rings");
        float cut = (float) def.num("cut.delay_ticks");
        float life = cut + 12.0F;
        double[][] profile = {{1.0D, 0.0D}, {1.0D, 0.45D}, {0.8D, 0.8D}, {0.0D, 1.0D}};
        for (int m = 0; m < meridians; m++) {
            double ang = Math.PI * 2.0D * m / meridians;
            for (int s = 0; s < profile.length - 1; s++) {
                final double[] p0 = profile[s];
                final double[] p1 = profile[s + 1];
                final int seed = m;
                Line l = line(born, (t, out) -> {
                    out[0] = ultPoint(center, r, height, ang, p0, t, cut, seed);
                    out[1] = ultPoint(center, r, height, ang, p1, t, cut, seed);
                });
                l.grow = 1.0F;
                l.taut = 1.0F;
                l.life = life;
                l.breakDur = 9.0F;
                l.width = 0.22F;
                l.blood = true;
                l.flashFrom = cut - 1.0F;
                l.flashTo = cut + 5.0F;
                l.snip = s == 1;
                LINES.add(l);
            }
        }
        for (int k = 1; k <= rings; k++) {
            double h = k / (rings + 1.0D);
            double f = h <= 0.45D ? 1.0D : (h <= 0.8D ? 1.0D - (h - 0.45D) / 0.35D * 0.2D : 0.8D * (1.0D - (h - 0.8D) / 0.2D));
            for (int m = 0; m < meridians; m++) {
                double a0 = Math.PI * 2.0D * m / meridians;
                double a1 = Math.PI * 2.0D * (m + 1) / meridians;
                double[] q = {f, h};
                final int seed = m + k * 5;
                Line l = line(born, (t, out) -> {
                    out[0] = ultPoint(center, r, height, a0, q, t, cut, seed);
                    out[1] = ultPoint(center, r, height, a1, q, t, cut, seed + 1);
                });
                l.grow = 1.0F;
                l.taut = 1.0F;
                l.life = life;
                l.breakDur = 9.0F;
                l.width = 0.17F;
                l.blood = true;
                LINES.add(l);
            }
        }
        AbilityFxClient.later((int) cut, () -> {
            double t0 = now();
            BURSTS.add(new Burst(center.add(0.0D, 1.0D, 0.0D), t0, 110, 0.5D, true, nextSeed++));
            impactStar(t0, center.add(0.0D, 1.5D, 0.0D), 4.0D, true);
            impactStar(t0 + 2.0D, center.add(0.0D, 3.5D, 0.0D), 3.0D, true);
            // Blood threads spiral up out of the cut like a geyser.
            for (int k = 0; k < 8; k++) {
                final int i = k;
                Line up = line(t0, (t, out) -> {
                    double a0 = i * Math.PI / 4.0D + t * 0.25D;
                    double r0 = 0.6D + t * 0.12D;
                    out[0] = center.add(Math.cos(a0) * r0, 0.2D + t * 0.15D, Math.sin(a0) * r0);
                    out[1] = center.add(Math.cos(a0 + 0.8D) * (r0 + 0.5D), 2.5D + t * 0.45D, Math.sin(a0 + 0.8D) * (r0 + 0.5D));
                });
                up.grow = 3.0F;
                up.taut = 3.0F;
                up.life = 16.0F;
                up.breakDur = 8.0F;
                up.width = 0.2F;
                up.blood = true;
                up.snip = true;
                LINES.add(up);
            }
            BURSTS.add(new Burst(center.add(0.0D, 2.6D, 0.0D), t0, 40, 0.32D, true, nextSeed++));
            BURSTS.add(new Burst(center.add(0.0D, height * 0.9D, 0.0D), t0, 24, 0.26D, false, nextSeed++));
            RINGS.add(new Ring(center, t0, r, 12.0F, false, true));
            RINGS.add(new Ring(center, t0 + 2.0D, r * 0.6D, 10.0F, false, true));
        });
    }

    /** Ult cage point: shakes harder toward the cut, then snaps to the centre line. */
    private static Vec3 ultPoint(Vec3 c, double radius, double height, double angle, double[] p, double t, float cut, int seed) {
        double r = radius * p[0];
        double y = height * p[1];
        if (t < cut - 1.0D) {
            r += 0.08D * Math.sin(t * 3.3D + seed * 1.3D);
        } else {
            double u = Mth.clamp((t - (cut - 1.0D)) / 2.0D, 0.0D, 1.0D);
            double e = 1.0D - Math.pow(1.0D - u, 3.0D);
            r *= 1.0D - 0.9D * e;
            y *= 1.0D - 0.3D * e;
        }
        return c.add(Math.cos(angle) * r, y, Math.sin(angle) * r);
    }

    // ------------------------------------------------------------------ basic attack: thread claws

    /**
     * Claw marks: 3 short parallel threads slashing diagonally. Step 1/3 = left
     * hand (down-right), 2 = right hand (down-left), 4 = both hands (an X).
     * {@code atTarget}: drawn on the struck target (server event), else in
     * front of the swinging player's hands (local swing).
     */
    public static void clawMarks(double born, Vec3 at, Vec3 look, int step, boolean atTarget) {
        Vec3 right = ThreadArts.right(look);
        boolean both = step >= 4;
        boolean leftHand = step % 2 == 1;
        double size = atTarget ? 0.9D : 1.3D;
        for (int pass = 0; pass < (both ? 2 : 1); pass++) {
            boolean fromLeft = both ? pass == 0 : leftHand;
            double sx = fromLeft ? -1.0D : 1.0D;
            for (int k = -1; k <= 1; k++) {
                Vec3 offset = right.scale(k * 0.16D).add(0.0D, k * 0.08D, 0.0D);
                Vec3 a = at.add(right.scale(sx * size)).add(0.0D, size * 0.7D, 0.0D).add(offset);
                Vec3 b = at.add(right.scale(-sx * size)).add(0.0D, -size * 0.6D, 0.0D).add(offset);
                if (!atTarget) {
                    a = a.add(look.scale(0.2D));
                    b = b.add(look.scale(0.9D));
                }
                Line l = seg(born + Math.abs(k) * 0.3D + pass * 1.0D, a, b, 1.5F, 7.0F, 3.0F, both ? 0.15F : 0.12F);
                l.sag = 0.0F;
                l.blood = atTarget || both;
                l.snip = k == 0;
            }
        }
        if (atTarget) {
            BURSTS.add(new Burst(at, born, both ? 26 : 12, both ? 0.28D : 0.18D, true, nextSeed++));
            impactStar(born, at, both ? 1.5D : 0.9D, true);
        }
    }

    /** Local / seen bare-hand swing of a Thread demon (client anim hook). */
    public static void clawSwing(Entity player, int step) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) {
            return;
        }
        Vec3 look = Vec3.directionFromRotation(0.0F, player.getYRot());
        look = new Vec3(look.x, 0.0D, look.z).normalize();
        Vec3 at = player.position().add(0.0D, 1.25D, 0.0D).add(look.scale(1.1D));
        Double until = BLOOD_UNTIL.get(player.getId());
        castBlood = until != null && until > mc.level.getGameTime();
        clawMarks(mc.level.getGameTime() + 1.0D, at, look, step, false);
        castBlood = false;
    }

    /**
     * Impact star: short threads burst out radially from a point (a pixel
     * sparkle made of threads and cubes), plus a hop ring of cubes. Used on
     * every hit and every big landing.
     */
    private static void impactStar(double born, Vec3 at, double size, boolean blood) {
        int rays = 10;
        for (int i = 0; i < rays; i++) {
            int h = hash(nextSeed * 31 + i);
            double yaw = Math.PI * 2.0D * i / rays + (h & 0xFF) / 255.0D * 0.4D;
            double pitch = ((h >>> 8) & 0xFF) / 255.0D * 1.4D - 0.5D;
            Vec3 dir = new Vec3(Math.cos(yaw) * Math.cos(pitch), Math.sin(pitch), Math.sin(yaw) * Math.cos(pitch));
            double len = size * (0.7D + 0.6D * ((h >>> 16) & 0xFF) / 255.0D);
            Vec3 from = at.add(dir.scale(size * 0.2D));
            Line ray = line(born, (t, out) -> {
                double push = Math.min(1.0D, t / 3.0D) * size * 0.6D;
                out[0] = from.add(dir.scale(push));
                out[1] = from.add(dir.scale(len + push));
            });
            ray.grow = 1.0F;
            ray.taut = 1.0F;
            ray.life = 6.0F;
            ray.breakDur = 3.0F;
            ray.width = (float) (0.08D + 0.04D * size);
            ray.sag = 0.0F;
            ray.blood = blood || i % 2 == 0;
            ray.beads = i % 3 == 0;
            LINES.add(ray);
        }
        nextSeed++;
        RINGS.add(new Ring(new Vec3(at.x, at.y - size * 0.6D, at.z), born, size * 0.9D, 8.0F, false, blood));
        glow(at, blood, (float) (4.0D + size * 2.5D), 14);
    }

    private static void glow(Vec3 at, boolean blood, float radius, int ticks) {
        SkillLights.spawn(at, PowerColors.of(blood ? "blood_thread" : "thread"), radius, 1.3F, ticks);
    }

    private static void hitBurst(double born, Vec3 at, float power) {
        impactStar(born, at, power >= 2.0F ? 2.2D : 1.2D, true);
        boolean ult = power >= 2.0F;
        BURSTS.add(new Burst(at, born, ult ? 40 : 22, ult ? 0.36D : 0.24D, true, nextSeed++));
        BURSTS.add(new Burst(at, born, ult ? 16 : 8, 0.14D, false, nextSeed++));
    }

    // ------------------------------------------------------------------ 1 Thread Cut

    private static void threadCut(double born, Vec3 feet, Vec3 look) {
        AbilityDefinition def = ThreadCut.definition();
        if (def == null) {
            return;
        }
        Vec3 start = ThreadCut.start(def, feet, look);
        double length = def.num("line.length");
        int count = def.ticks("line.count");
        float grow = (float) def.num("line.grow_ticks");
        float hold = (float) def.num("line.hold_ticks");
        float brk = (float) def.num("line.break_ticks");
        for (int i = 0; i < count; i++) {
            Vec3 end = start.add(ThreadCut.direction(def, look, i).scale(length));
            Line line = line(born + i * def.num("line.stagger_ticks"), (t, out) -> {
                out[0] = start;
                out[1] = end;
            });
            line.width = (float) def.num("line.width");
            line.grow = grow;
            line.taut = grow;
            line.sag = 0.55F;
            line.life = grow + hold + brk;
            line.breakDur = brk;
            // Snap taut = the cut: blood flash on the server hit tick.
            line.flashFrom = (float) def.num("line.hit_delay_ticks");
            line.flashTo = line.flashFrom + 3.0F;
            line.snip = true;
            LINES.add(line);
        }
        // Web edge: the tips are strung together, so the fan reads as one big cutting web.
        for (int i = 0; i < count - 1; i++) {
            Vec3 a = start.add(ThreadCut.direction(def, look, i).scale(length));
            Vec3 b = start.add(ThreadCut.direction(def, look, i + 1).scale(length));
            Vec3 a2 = start.add(ThreadCut.direction(def, look, i).scale(length * 0.6D));
            Vec3 b2 = start.add(ThreadCut.direction(def, look, i + 1).scale(length * 0.6D));
            double at = born + ThreadCut.delay(def, i + 1) + grow;
            Line edge = seg(at, a, b, 1.0F, hold + brk, brk, 0.16F);
            edge.flashFrom = 0.0F;
            edge.flashTo = 3.0F;
            seg(at + 0.5D, a2, b2, 1.0F, hold + brk - 0.5F, brk, 0.12F);
        }
        // Afterimage of the whole fan, and a cube spray off every tip on the cut.
        AbilityFxClient.later((int) def.num("line.hit_delay_ticks") + ThreadCut.delay(def, count - 1), () -> {
            double t0 = now();
            glow(start.add(look.scale(length * 0.6D)), false, 9.0F, 14);
            for (int i = 0; i < count; i++) {
                Vec3 tip = start.add(ThreadCut.direction(def, look, i).scale(length));
                Line ghost = seg(t0, start, tip, 0.0F, 6.0F, 0.0F, 0.34F);
                ghost.ghost = true;
                ghost.beads = false;
                if (i % 2 == 0) {
                    BURSTS.add(new Burst(tip, t0, 8, 0.16D, castBlood, nextSeed++));
                }
            }
        });
    }

    /**
     * A flat spider-web sigil on the ground (8 spokes, 3 stepped rings, cube
     * ring): marks where a big thread art lands. Faint glow, palette only.
     */
    private static void webSigil(double born, Vec3 center, double radius, float life, boolean blood) {
        Vec3 c = center.add(0.0D, 0.05D, 0.0D);
        for (int s = 0; s < 8; s++) {
            double a = Math.PI * 2.0D * s / 8.0D + 0.2D;
            Line l = seg(born + s * 0.2D, c, c.add(Math.cos(a) * radius, 0.0D, Math.sin(a) * radius), 2.0F, life, 5.0F, 0.1F);
            l.sag = 0.0F;
            l.blood = blood;
            l.beads = false;
            l.glow = t -> 0.55D;
        }
        for (int ring = 1; ring <= 3; ring++) {
            double rr = radius * ring / 3.0D;
            for (int s = 0; s < 8; s++) {
                double a0 = Math.PI * 2.0D * s / 8.0D + 0.2D;
                double a1 = Math.PI * 2.0D * (s + 1) / 8.0D + 0.2D;
                Line l = seg(born + 1.5D + ring * 0.4D, c.add(Math.cos(a0) * rr, 0.0D, Math.sin(a0) * rr),
                        c.add(Math.cos(a1) * rr, 0.0D, Math.sin(a1) * rr), 1.0F, life - 1.5F, 5.0F, 0.08F);
                l.sag = 0.0F;
                l.blood = blood;
                l.beads = ring == 3;
                l.glow = t -> 0.5D;
            }
        }
    }

    // ------------------------------------------------------------------ 3 Cutting Thread Wheel

    private static void cuttingWheel(ClientLevel level, double born, Vec3 feet, Vec3 look) {
        AbilityDefinition def = CuttingWheel.definition();
        if (def == null) {
            return;
        }
        int form = def.ticks("wheel.form_ticks");
        int end = form + CuttingWheel.flightTicks(def);
        // Same wall rule as the server: the wheel stops inside the first solid block.
        for (int t = form + 1; t <= end; t++) {
            if (CuttingWheel.blocked(level, CuttingWheel.center(def, feet, look, t))) {
                end = t;
                break;
            }
        }
        final double stopAt = end;
        final double unravel = def.num("wheel.unravel_ticks");
        int spokes = def.ticks("wheel.spokes");
        int rim = def.ticks("wheel.rim_segments");
        double omega = def.num("wheel.spin_per_second") * Math.PI * 2.0D / 20.0D;
        float life = (float) (stopAt + unravel);

        // Spokes, outer rim, and an inner rim spinning the other way (a saw in a saw).
        for (int k = 0; k < spokes + rim * 2; k++) {
            final boolean spoke = k < spokes;
            final boolean inner = k >= spokes + rim;
            final int index = spoke ? k : (inner ? k - spokes - rim : k - spokes);
            final int segments = spoke ? spokes : rim;
            Line line = line(born, (t, out) -> {
                double tc = Math.min(t, stopAt);
                Vec3 c = CuttingWheel.center(def, feet, look, tc);
                double r = CuttingWheel.radius(def, tc) * (inner ? 0.55D : 1.0D);
                double phi = (inner ? omega * 1.5D : -omega) * t + Math.PI * 2.0D * index / segments;
                double drop = 0.0D;
                if (t > stopAt) {
                    // Unravel: the wheel loosens, threads spread out and fall.
                    double u = (t - stopAt) / unravel;
                    r *= 1.0D + 0.7D * u;
                    drop = 1.4D * u * u;
                }
                Vec3 down = new Vec3(0.0D, -drop, 0.0D);
                if (spoke) {
                    out[0] = c.add(down);
                    out[1] = wheelPoint(c, look, r, phi).add(down);
                } else {
                    double next = phi + Math.PI * 2.0D / segments;
                    out[0] = wheelPoint(c, look, r, phi).add(down);
                    out[1] = wheelPoint(c, look, r, next).add(down);
                }
            });
            line.width = spoke ? 0.15F : (inner ? 0.16F : 0.24F);
            line.grow = spoke ? 2.0F : 1.0F;
            line.taut = 2.0F;
            line.sag = 0.0F;
            line.life = life;
            line.breakDur = (float) unravel;
            line.beads = !spoke && !inner;
            line.snip = !spoke && !inner && index % 4 == 0;
            LINES.add(line);
        }

        // Afterimage rims every 2 ticks in flight, and a cut scar where the rim touches the ground.
        for (int t = form; t < stopAt; t += 2) {
            final int tick = t;
            AbilityFxClient.later(t, () -> wheelGhost(def, feet, look, tick, omega, rim));
        }
        for (int t = form; t <= stopAt; t++) {
            final int tick = t;
            AbilityFxClient.later(t, () -> wheelScar(def, feet, look, tick));
        }
    }

    /** Point on the wheel rim. The wheel faces its flight (plane = right x up), so the caster and the target both see the full disc. */
    private static Vec3 wheelPoint(Vec3 c, Vec3 look, double r, double phi) {
        return c.add(ThreadArts.right(look).scale(Math.cos(phi) * r)).add(UP.scale(Math.sin(phi) * r));
    }

    private static void wheelGhost(AbilityDefinition def, Vec3 feet, Vec3 look, int tick, double omega, int rim) {
        Vec3 c = CuttingWheel.center(def, feet, look, tick);
        double r = CuttingWheel.radius(def, tick);
        double base = now();
        if (tick % 4 < 2) glow(c, false, 7.0F, 8); // ghosts come every 2 ticks: light every 4
        for (int k = 0; k < rim; k += 2) {
            double phi = -omega * tick + Math.PI * 2.0D * k / rim;
            Vec3 a = wheelPoint(c, look, r, phi);
            Vec3 b = wheelPoint(c, look, r, phi + Math.PI * 4.0D / rim);
            Line ghost = line(base, (t, out) -> {
                out[0] = a;
                out[1] = b;
            });
            ghost.ghost = true;
            ghost.beads = false;
            ghost.grow = 0.0F;
            ghost.taut = 0.0F;
            ghost.life = 5.0F;
            ghost.breakDur = 0.0F;
            ghost.width = 0.22F;
            LINES.add(ghost);
        }
    }

    private static void wheelScar(AbilityDefinition def, Vec3 feet, Vec3 look, int tick) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) {
            return;
        }
        Vec3 c = CuttingWheel.center(def, feet, look, tick);
        double r = CuttingWheel.radius(def, tick);
        int ground = mc.level.getHeight(Heightmap.Types.MOTION_BLOCKING, Mth.floor(c.x), Mth.floor(c.z));
        if (c.y - r - ground > 0.45D) {
            return;
        }
        double base = now();
        // A short stair-step slash in the ground under the rim: dark + outline cubes.
        for (int i = -1; i <= 1; i++) {
            Vec3 p = new Vec3(c.x, ground + 0.04D, c.z).add(look.scale(i * 0.3D));
            SPECKS.add(new Speck(p, base, 20.0F, 0.16F, i == 0 ? SILK_DARK : SILK_OUTLINE));
        }
        if (tick % 2 == 0) {
            mc.level.addParticle(ModParticles.SILK_FLECK, c.x, ground + 0.1D, c.z, look.x * 0.05D, 0.08D, look.z * 0.05D);
        }
    }

    // ------------------------------------------------------------------ 4 Cutting Thread Cage

    private static void threadCage(double born, Vec3 center, Vec3 look) {
        AbilityDefinition def = ThreadCage.definition();
        if (def == null) {
            return;
        }
        double radius = def.num("cage.radius");
        double height = def.num("cage.height");
        int meridians = def.ticks("cage.meridians");
        int rings = def.ticks("cage.rings");
        float warn = (float) def.num("cage.warn_ticks");
        float cut = (float) def.num("cage.cut_ticks");
        float brk = (float) def.num("cage.break_ticks");
        float rise = (float) def.num("cage.rise_ticks");
        float life = warn + cut + brk;

        // Dome profile: (radius factor, height) from the ground to the apex.
        double[][] profile = {{1.0D, 0.05D}, {0.95D, 0.38D}, {0.66D, 0.76D}, {0.0D, 1.0D}};

        for (int m = 0; m < meridians; m++) {
            double angle = Math.PI * 2.0D * m / meridians;
            for (int s = 0; s < profile.length - 1; s++) {
                final double[] p0 = profile[s];
                final double[] p1 = profile[s + 1];
                final int seed = m;
                Line line = line(born + (m % 3) * 0.5D + s * (rise / 4.0D), (t, out) -> {
                    out[0] = cagePoint(center, radius, height, angle, p0[0], p0[1], t, warn, cut, seed);
                    out[1] = cagePoint(center, radius, height, angle, p1[0], p1[1], t, warn, cut, seed);
                });
                cageLine(line, life - (float) ((m % 3) * 0.5D + s * (rise / 4.0D)), warn, brk, rise);
                line.snip = s == 0 && m % 3 == 0;
                LINES.add(line);
            }
        }
        for (int r = 0; r < rings; r++) {
            double h = (r + 1.0D) / (rings + 1.0D) * 0.82D;
            double factor = ringFactor(profile, h);
            for (int m = 0; m < meridians; m++) {
                double a0 = Math.PI * 2.0D * m / meridians;
                double a1 = Math.PI * 2.0D * (m + 1) / meridians;
                final int seed = m + r * 7;
                Line line = line(born + rise * 0.6D + r, (t, out) -> {
                    out[0] = cagePoint(center, radius, height, a0, factor, h, t, warn, cut, seed);
                    out[1] = cagePoint(center, radius, height, a1, factor, h, t, warn, cut, seed + 1);
                });
                cageLine(line, life - (float) (rise * 0.6D + r), warn, brk, 1.5F);
                line.width = 0.15F;
                LINES.add(line);
            }
        }

        // Warning ring on the ground, then the cut: blood burst + ring hop + apex knot.
        RINGS.add(new Ring(center, born, radius, warn, true, false));
        webSigil(born, center, radius, life, false);
        AbilityFxClient.later((int) warn, () -> {
            double t = now();
            RINGS.add(new Ring(center, t, radius, 9.0F, false, true));
            RINGS.add(new Ring(center, t + 2.0D, radius * 1.5D, 10.0F, false, true));
            impactStar(t, center.add(0.0D, 1.2D, 0.0D), 3.0D, true);
            BURSTS.add(new Burst(center.add(0.0D, 1.0D, 0.0D), t, 34, 0.32D, true, nextSeed++));
            BURSTS.add(new Burst(center.add(0.0D, height * 0.9D, 0.0D), t, 14, 0.22D, false, nextSeed++));
        });
    }

    private static void cageLine(Line line, float life, float warn, float brk, float grow) {
        line.width = 0.18F;
        line.grow = grow;
        line.taut = grow + 1.0F;
        line.sag = 0.25F;
        line.life = life;
        line.breakDur = brk;
        line.flashFrom = warn - 0.5F;
        line.flashTo = warn + 4.0F;
        line.glow = t -> 0.45D + 0.55D * Mth.clamp(t / warn, 0.0D, 1.0D);
    }

    private static double ringFactor(double[][] profile, double h) {
        for (int i = 0; i < profile.length - 1; i++) {
            if (h <= profile[i + 1][1]) {
                double u = (h - profile[i][1]) / (profile[i + 1][1] - profile[i][1]);
                return profile[i][0] + (profile[i + 1][0] - profile[i][0]) * u;
            }
        }
        return 0.0D;
    }

    /**
     * A point on the dome. While warning it trembles more and more; on the cut
     * (warn..warn+cut ticks) every point snaps toward the centre line.
     * {@code t} is the line's own time, close enough to the cage time.
     */
    private static Vec3 cagePoint(Vec3 c, double radius, double height, double angle, double factor, double h,
                                  double t, float warn, float cut, int seed) {
        double r = radius * factor;
        double y = height * h;
        if (t < warn) {
            double shake = 0.05D * Mth.clamp(t / warn, 0.0D, 1.0D);
            r += shake * Math.sin(t * 2.9D + seed * 1.7D);
        } else {
            double u = Mth.clamp((t - warn) / cut, 0.0D, 1.0D);
            double eased = 1.0D - Math.pow(1.0D - u, 3.0D);
            r *= 1.0D - 0.86D * eased;
            y *= 1.0D - 0.25D * eased;
        }
        return c.add(Math.cos(angle) * r, y, Math.sin(angle) * r);
    }

    private static Line line(double born, Ends ends) {
        Line line = new Line();
        line.born = born;
        line.ends = ends;
        line.seed = nextSeed++;
        line.blood = castBlood;
        return line;
    }

    // =====================================================================
    // Tick: snapped thread ends
    // =====================================================================

    public static void tick(Minecraft mc) {
        if (mc.level == null) {
            return;
        }
        double now = mc.level.getGameTime();
        Vec3[] ends = new Vec3[2];
        Iterator<Line> it = LINES.iterator();
        while (it.hasNext()) {
            Line line = it.next();
            double t = now - line.born;
            if (t > line.life + 1.0D) {
                it.remove();
                continue;
            }
            if (line.snip && !line.snipped && t >= line.life - line.breakDur) {
                line.snipped = true;
                line.ends.at(t, ends);
                Vec3 tip = ends[1];
                mc.level.addParticle(ModParticles.THREAD_SNIP, tip.x, tip.y, tip.z, 0.0D, 0.04D, 0.0D);
                mc.level.addParticle(ModParticles.SILK_FLECK, tip.x, tip.y, tip.z, 0.02D, 0.06D, -0.02D);
            }
        }
        BURSTS.removeIf(b -> now - b.born > 14.0D);
        RINGS.removeIf(r -> now - r.born > r.life + 1.0D);
        SPECKS.removeIf(s -> now - s.born > s.life);
    }

    // =====================================================================
    // Render
    // =====================================================================

    public static void register() {
        WorldRenderEvents.END_MAIN.register(context -> {
            Minecraft mc = Minecraft.getInstance();
            MultiBufferSource consumers = context.consumers();
            if (consumers == null || mc.level == null || mc.gameRenderer == null) {
                return;
            }
            boolean holds = hasThreadHold();
            if (LINES.isEmpty() && BURSTS.isEmpty() && RINGS.isEmpty() && SPECKS.isEmpty() && !holds) {
                return;
            }
            camera = mc.gameRenderer.getMainCamera().getPosition();
            MATRIX.identity().translate((float) -camera.x, (float) -camera.y, (float) -camera.z);
            VoxelDraw.begin(camera);
            double now = now();

            List<Draw> draws = new ArrayList<>();
            List<Bead> beads = new ArrayList<>();
            collectLines(now, draws, beads);
            if (holds) {
                collectHolds(mc, now, draws, beads);
            }

            // 1 core, cutout (silk then blood: one buffer at a time).
            emitCores(consumers.getBuffer(CORE_SILK), draws, false);
            emitCores(consumers.getBuffer(CORE_BLOOD), draws, true);

            // 2 beads and other voxels.
            VertexConsumer solid = consumers.getBuffer(VoxelDraw.SOLID);
            int budget = MAX_CUBES;
            for (Bead bead : beads) {
                if (budget-- <= 0) {
                    break;
                }
                VoxelDraw.cube(solid, bead.pos, bead.size, bead.rgb);
            }
            budget = emitBursts(solid, now, budget);
            budget = emitRings(solid, now, budget);
            emitSpecks(solid, now, budget);

            // 3 barbs, 4 glow, 5 bloom: all additive.
            VertexConsumer spikes = consumers.getBuffer(SPIKES);
            float shift = (float) (now / 20.0D * SPIKE_SCROLL);
            for (Draw d : draws) {
                if (!d.ghost) {
                    int rgb = d.blood ? BLOOD_LIGHT : SILK_LIGHT;
                    strip(spikes, d.points, d.width * SPIKE_WIDTH, d.width * TILE * 2.0F, shift, rgb, 0.5F * d.alpha * d.glow, 0.08F);
                }
            }
            VertexConsumer glow = consumers.getBuffer(GLOW);
            for (Draw d : draws) {
                int rgb = d.blood ? BLOOD_MID : SILK_MID;
                float strength = d.ghost ? 0.55F * d.alpha : 0.8F * d.alpha * d.glow * (d.blood ? 1.25F : 1.0F);
                strip(glow, d.points, d.width * GLOW_WIDTH, d.width * TILE * GLOW_WIDTH, 0.0F, rgb, strength, 0.05F);
            }
            VertexConsumer bloomSilk = consumers.getBuffer(BLOOM_SILK);
            for (Draw d : draws) {
                if (!d.ghost && !d.blood) {
                    strip(bloomSilk, d.points, d.width, d.width * TILE, 0.0F, 0xFFFFFF, 0.35F * d.alpha, -0.01F);
                }
            }
            VertexConsumer bloomBlood = consumers.getBuffer(BLOOM_BLOOD);
            for (Draw d : draws) {
                if (!d.ghost && d.blood) {
                    strip(bloomBlood, d.points, d.width, d.width * TILE, 0.0F, 0xFFFFFF, 0.45F * d.alpha, -0.01F);
                }
            }
        });
    }

    private record Bead(Vec3 pos, double size, int rgb) {
    }

    private static void collectLines(double now, List<Draw> draws, List<Bead> beads) {
        Vec3[] ends = new Vec3[2];
        int count = 0;
        for (int i = LINES.size() - 1; i >= 0 && count < MAX_LINES; i--) {
            Line line = LINES.get(i);
            double t = now - line.born;
            if (t < 0.0D || t > line.life) {
                continue;
            }
            line.ends.at(t, ends);
            Vec3 a = ends[0];
            Vec3 b = ends[1];
            if (a.distanceToSqr(camera) > RENDER_DISTANCE_SQR && b.distanceToSqr(camera) > RENDER_DISTANCE_SQR) {
                continue;
            }
            count++;
            double head = line.grow <= 0.0F ? 1.0D : easeOut(Mth.clamp(t / line.grow, 0.0D, 1.0D));
            double breakStart = line.life - line.breakDur;
            double bp = line.breakDur <= 0.0F || t < breakStart ? 0.0D : Mth.clamp((t - breakStart) / line.breakDur, 0.0D, 1.0D);
            double tail = line.ghost ? 0.0D : bp;
            double slack;
            if (t < line.taut) {
                slack = line.sag * (1.0D - t / Math.max(0.01D, line.taut));
            } else {
                slack = line.sag * 1.6D * bp;
            }
            double length = a.distanceTo(b);
            boolean flash = t >= line.flashFrom && t <= line.flashTo;
            float alpha = line.ghost ? (float) (1.0D - t / line.life) : (float) (1.0D - 0.5D * bp);

            if (head > tail + 1.0E-3D) {
                int steps = Mth.clamp(Mth.ceil(length * (head - tail) / 0.5D), 1, 24);
                List<Vec3> points = new ArrayList<>(steps + 1);
                for (int k = 0; k <= steps; k++) {
                    double f = tail + (head - tail) * k / steps;
                    points.add(point(a, b, f, slack, length));
                }
                draws.add(new Draw(points, line.width, line.blood || flash,
                        (float) line.glow.applyAsDouble(t) * (flash ? 1.4F : 1.0F), alpha, line.ghost, (float) length));
                if (!line.ghost && line.width >= 0.12F && length > 1.2D && count < MAX_LINES - 50) {
                    // Two fine strands spiral around the thread and crawl toward the head:
                    // a braided, living thread instead of a flat line.
                    Vec3 dir = b.subtract(a).normalize();
                    Vec3 u = dir.cross(UP);
                    if (u.lengthSqr() < 1.0E-4D) {
                        u = dir.cross(new Vec3(1.0D, 0.0D, 0.0D));
                    }
                    u = u.normalize();
                    Vec3 v = dir.cross(u).normalize();
                    double radius = line.width * (flash ? 1.6D : 1.1D);
                    for (int strand = 0; strand < 2; strand++) {
                        int hsteps = Mth.clamp(Mth.ceil(length * (head - tail) / 0.22D), 2, 60);
                        List<Vec3> helix = new ArrayList<>(hsteps + 1);
                        for (int k = 0; k <= hsteps; k++) {
                            double f = tail + (head - tail) * k / hsteps;
                            double ang = f * length * 2.6D - t * 0.9D + strand * Math.PI;
                            helix.add(point(a, b, f, slack, length)
                                    .add(u.scale(Math.cos(ang) * radius)).add(v.scale(Math.sin(ang) * radius)));
                        }
                        draws.add(new Draw(helix, line.width * 0.38F, line.blood || flash || strand == 1,
                                (float) line.glow.applyAsDouble(t) * 1.2F, alpha, false, (float) length));
                    }
                }
            }

            if (line.ghost || !line.beads || length < 0.2D) {
                continue;
            }
            boolean red = line.blood || flash;
            // Voxel lanes (VFX_STYLE_GUIDE §3 "Cubes"): a centre bead chain plus two side lanes,
            // cubes pop in as the head passes, drift out a little, and fall when the thread breaks.
            Vec3 dir = b.subtract(a).normalize();
            Vec3 side = dir.cross(UP);
            if (side.lengthSqr() < 1.0E-4D) {
                side = camera.subtract(a).cross(dir);
            }
            side = side.lengthSqr() < 1.0E-6D ? Vec3.ZERO : side.normalize();
            double lane = line.width * 0.9D + 0.06D;
            int n = (int) (length / BEAD_SPACING);
            for (int k = 0; k < n; k++) {
                for (int l = -1; l <= 1; l++) {
                    int hash = hash(line.seed * 131 + k * 7 + l + 1);
                    if (l != 0 && (hash & 0x3) == 0) {
                        continue; // gaps, so the lanes stay stair-stepped, not a solid tube
                    }
                    double f = (k + 0.5D + (l == 0 ? 0.0D : 0.5D)) * BEAD_SPACING / length;
                    if (f > 1.0D) {
                        continue;
                    }
                    double size = (l == 0 ? 0.13D : 0.10D) + 0.07D * ((hash & 0xFF) / 255.0D);
                    double drift = Mth.clamp((t - f * line.grow) / 10.0D, 0.0D, 1.0D) * 0.12D;
                    Vec3 offset = side.scale(l * (lane + drift));
                    int rgb = (hash >>> 12) % 10 == 0 ? (red ? BLOOD_OUTLINE : SILK_OUTLINE) : beadColor(hash, red);
                    if (f <= head && f >= tail) {
                        double behind = (head - f) * length;
                        if (behind < 0.45D && head < 1.0D) {
                            size *= 1.0D + 0.45D * (1.0D - behind / 0.45D); // pop at the head
                        }
                        beads.add(new Bead(point(a, b, f, slack, length).add(offset), size, rgb));
                    } else if (f < tail) {
                        double dt = (bp - f) * line.breakDur;
                        if (dt < 9.0D) {
                            Vec3 p = point(a, b, f, 0.0D, length).add(offset.scale(1.0D + dt * 0.3D))
                                    .add(0.0D, -GRAVITY * dt * dt, 0.0D);
                            beads.add(new Bead(p, size * (1.0D - dt / 9.0D), rgb));
                        }
                    }
                }
            }
            if (head < 1.0D && head > tail) {
                // The needle tip: brightest cube leads the thread.
                beads.add(new Bead(point(a, b, head, slack, length), 0.22D, red ? BLOOD_CORE : SILK_CORE));
            }
        }
    }

    /** While a thread form is held: dangling threads (1), a small spinning wheel (3), the cage ring (4). */
    private static void collectHolds(Minecraft mc, double now, List<Draw> draws, List<Bead> beads) {
        for (Map.Entry<Integer, ChargeClient.Hold> entry : ChargeClient.holds().entrySet()) {
            int form = entry.getValue().form();
            if (!SkillIds.isThread(form)) {
                continue;
            }
            Entity entity = mc.level.getEntity(entry.getKey());
            if (!(entity instanceof Player player)) {
                continue;
            }
            float partial = mc.getDeltaTracker().getGameTimeDeltaPartialTick(false);
            Vec3 feet = player.getPosition(partial);
            Vec3 look = Vec3.directionFromRotation(0.0F, player.getViewYRot(partial));
            look = new Vec3(look.x, 0.0D, look.z).normalize();
            double held = Math.max(0.0D, now - entry.getValue().startTick());
            Vec3 hand = ThreadArts.hand(feet, look, 1.3D);
            Vec3 right = ThreadArts.right(look);
            switch (form) {
                case 101 -> {
                    for (int i = -1; i <= 1; i++) {
                        double swing = Math.sin(held * 0.35D + i) * 0.12D;
                        Vec3 root = hand.add(right.scale(i * 0.06D));
                        Vec3 tip = root.add(right.scale(i * 0.12D + swing)).add(0.0D, -0.55D, 0.0D).add(look.scale(0.1D));
                        draws.add(new Draw(List.of(root, tip), 0.08F, false, 0.8F, 1.0F, false, 0.55F));
                    }
                }
                case 103 -> {
                    Vec3 c = hand.add(look.scale(0.35D));
                    double r = 0.35D + 0.25D * Mth.clamp(held / 6.0D, 0.0D, 1.0D);
                    double spin = held * 0.45D;
                    for (int k = 0; k < 6; k++) {
                        double phi = -spin + Math.PI * 2.0D * k / 6.0D;
                        Vec3 p = wheelPoint(c, look, r, phi);
                        Vec3 q = wheelPoint(c, look, r, phi + Math.PI / 3.0D);
                        draws.add(new Draw(List.of(c, p), 0.06F, false, 0.8F, 1.0F, false, (float) r));
                        draws.add(new Draw(List.of(p, q), 0.09F, false, 0.9F, 1.0F, false, (float) r));
                        beads.add(new Bead(p, 0.07D, k % 2 == 0 ? SILK_LIGHT : SILK_MID));
                    }
                }
                case 104 -> {
                    AbilityDefinition def = ThreadCage.definition();
                    if (def != null) {
                        Vec3 aim = ThreadCage.aim(mc.level, player, def);
                        ringCubes(beads, aim, def.num("cage.radius"), 0.55D + 0.35D * Math.sin(held * 0.5D), false, 0.0D);
                    }
                    // Threads already trickle up from the raised hands.
                    for (int i = -1; i <= 1; i += 2) {
                        Vec3 root = feet.add(right.scale(i * 0.35D)).add(0.0D, 2.0D, 0.0D);
                        double s = Math.sin(held * 0.4D + i) * 0.1D;
                        draws.add(new Draw(List.of(root, root.add(s, 0.6D, s)), 0.07F, false, 0.8F, 1.0F, false, 0.6F));
                    }
                }
                case 111 -> {
                    AbilityDefinition def = AyameKago.DATA.get();
                    ChargeSpec spec = ChargeRules.spec(form);
                    if (def == null || spec == null) {
                        break;
                    }
                    Vec3 pin = HOLD_PIN.computeIfAbsent(entry.getKey(), k -> AyameKago.aim(mc.level, player, def));
                    double power = spec.power(held);
                    double r = AyameKago.radius(def, power);
                    double h = def.num("cage.height");
                    int meridians = def.ticks("cage.meridians");
                    boolean red = power > 0.5D;
                    float glow = (float) (0.5D + 0.5D * power);
                    double rise = Mth.clamp(held / 6.0D, 0.0D, 1.0D);
                    for (int m = 0; m < meridians; m++) {
                        double a = Math.PI * 2.0D * m / meridians + held * 0.01D;
                        double shake = 0.05D * power * Math.sin(held * 2.7D + m);
                        double rr = r + shake;
                        List<Vec3> pts = List.of(
                                pin.add(Math.cos(a) * rr, 0.05D, Math.sin(a) * rr),
                                pin.add(Math.cos(a) * rr, h * 0.45D * rise, Math.sin(a) * rr),
                                pin.add(Math.cos(a) * rr * 0.8D, h * 0.8D * rise, Math.sin(a) * rr * 0.8D),
                                pin.add(0.0D, h * rise, 0.0D));
                        draws.add(new Draw(pts, 0.18F, red, glow, 1.0F, false, (float) h));
                        beads.add(new Bead(pts.get(1), 0.16D, red ? BLOOD_MID : SILK_LIGHT));
                    }
                    for (int k = 1; k <= def.ticks("cage.rings"); k++) {
                        double y = h * 0.45D * rise * k / def.ticks("cage.rings");
                        List<Vec3> ring = new ArrayList<>();
                        for (int m = 0; m <= meridians; m++) {
                            double a = Math.PI * 2.0D * m / meridians + held * 0.01D;
                            ring.add(pin.add(Math.cos(a) * r, y, Math.sin(a) * r));
                        }
                        draws.add(new Draw(ring, 0.13F, red, glow, 1.0F, false, (float) (r * 6.3D)));
                    }
                    ringCubes(beads, pin, r, 0.6D + 0.4D * power, red, 0.0D);
                    // Both arms stretch threads toward the cage.
                    for (int i = -1; i <= 1; i += 2) {
                        Vec3 root = ThreadArts.hand(feet, look, 1.4D, i);
                        draws.add(new Draw(List.of(root, pin.add(right.scale(i * r * 0.5D)).add(0.0D, h * 0.5D * rise, 0.0D)),
                                0.08F, red, 0.7F, 1.0F, false, 6.0F));
                    }
                }
                default -> {
                    // Any other Thread form: threads dangle from both hands, twitching (ready to strike).
                    for (int i = -1; i <= 1; i += 2) {
                        Vec3 root = ThreadArts.hand(feet, look, 1.3D, i);
                        double swing = Math.sin(held * 0.4D + i) * 0.1D;
                        draws.add(new Draw(List.of(root, root.add(right.scale(swing)).add(0.0D, -0.5D, 0.0D).add(look.scale(0.1D))),
                                0.08F, false, 0.8F, 1.0F, false, 0.5F));
                    }
                }
            }
        }
        if (mc.level.getGameTime() % 40 == 0) {
            HOLD_PIN.keySet().removeIf(id -> !ChargeClient.holds().containsKey(id));
        }
    }

    private static boolean hasThreadHold() {
        for (ChargeClient.Hold hold : ChargeClient.holds().values()) {
            if (SkillIds.isThread(hold.form())) {
                return true;
            }
        }
        return false;
    }

    private static Vec3 point(Vec3 a, Vec3 b, double f, double slack, double length) {
        Vec3 p = a.add(b.subtract(a).scale(f));
        if (slack != 0.0D) {
            p = p.add(0.0D, -slack * length * 0.1D * 4.0D * f * (1.0D - f), 0.0D);
        }
        return p;
    }

    private static int beadColor(int hash, boolean blood) {
        int pick = (hash >>> 8) % 10;
        if (blood) {
            return pick < 5 ? BLOOD_MID : pick < 8 ? BLOOD_LIGHT : BLOOD_DARK;
        }
        return pick < 4 ? SILK_LIGHT : pick < 8 ? SILK_MID : SILK_DARK;
    }

    private static int emitBursts(VertexConsumer solid, double now, int budget) {
        for (Burst burst : BURSTS) {
            double t = now - burst.born;
            if (t < 0.0D) {
                continue;
            }
            for (int i = 0; i < burst.count && budget > 0; i++, budget--) {
                int h = hash(burst.seed * 977 + i);
                double yaw = (h & 0xFFF) / 4096.0D * Math.PI * 2.0D;
                double pitch = ((h >>> 12) & 0xFF) / 255.0D * 1.2D - 0.2D;
                double speed = burst.speed * (0.6D + 0.6D * ((h >>> 20) & 0xFF) / 255.0D);
                Vec3 v = new Vec3(Math.cos(yaw) * Math.cos(pitch), Math.sin(pitch), Math.sin(yaw) * Math.cos(pitch)).scale(speed);
                Vec3 p = burst.center.add(v.scale(t)).add(0.0D, -GRAVITY * t * t, 0.0D);
                double size = (0.16D + 0.1D * ((h >>> 28) & 0x3) / 3.0D) * Math.max(0.0D, 1.0D - t / 14.0D);
                if (size > 0.01D) {
                    int pick = (h >>> 4) % 10;
                    int rgb = burst.blood
                            ? (pick < 2 ? BLOOD_CORE : pick < 6 ? BLOOD_MID : pick < 8 ? BLOOD_LIGHT : BLOOD_DARK)
                            : (pick < 3 ? SILK_CORE : pick < 7 ? SILK_LIGHT : SILK_MID);
                    VoxelDraw.cube(solid, p, size, rgb);
                }
            }
        }
        return budget;
    }

    private static int emitRings(VertexConsumer solid, double now, int budget) {
        List<Bead> cubes = new ArrayList<>();
        for (Ring ring : RINGS) {
            double t = now - ring.born;
            if (t < 0.0D || t > ring.life) {
                continue;
            }
            if (ring.warn) {
                // Warning: steady ring at the exact hit radius, brighter as the cut nears.
                ringCubes(cubes, ring.center, ring.radius, 0.6D + 0.4D * t / ring.life, ring.blood, 0.0D);
            } else {
                // Cut: cubes hop outward from the ring and settle.
                double u = t / ring.life;
                double r = ring.radius * (0.4D + 0.8D * u);
                double hop = Math.sin(Math.min(1.0D, u * 1.6D) * Math.PI) * 0.45D;
                ringCubes(cubes, ring.center, r, 1.0D - u * 0.6D, true, hop);
            }
        }
        for (Bead cube : cubes) {
            if (budget-- <= 0) {
                break;
            }
            VoxelDraw.cube(solid, cube.pos, cube.size, cube.rgb);
        }
        return budget;
    }

    private static void ringCubes(List<Bead> out, Vec3 center, double radius, double strength, boolean blood, double hop) {
        int n = Math.max(12, (int) (Math.PI * 2.0D * radius / 0.45D));
        for (int i = 0; i < n; i++) {
            double a = Math.PI * 2.0D * i / n;
            int h = hash(i * 31 + 7);
            Vec3 p = center.add(Math.cos(a) * radius, 0.06D + hop * (0.6D + 0.4D * (h & 0xFF) / 255.0D), Math.sin(a) * radius);
            double size = (0.10D + 0.05D * ((h >>> 8) & 0xFF) / 255.0D) * Math.max(0.3D, strength);
            int rgb;
            if (blood) {
                rgb = i % 3 == 0 ? BLOOD_LIGHT : BLOOD_MID;
            } else {
                rgb = strength > 0.85D ? (i % 2 == 0 ? SILK_CORE : SILK_LIGHT) : (i % 2 == 0 ? SILK_LIGHT : SILK_MID);
            }
            out.add(new Bead(p, size, rgb));
            // Dark shadow cube under each, so the ring reads on snow.
            out.add(new Bead(p.add(0.0D, -0.05D, 0.0D), size * 1.15D, blood ? BLOOD_OUTLINE : SILK_OUTLINE));
        }
    }

    private static void emitSpecks(VertexConsumer solid, double now, int budget) {
        for (Speck s : SPECKS) {
            if (budget-- <= 0) {
                return;
            }
            double u = (now - s.born) / s.life;
            VoxelDraw.cube(solid, s.pos, s.size * (1.0D - u * u), s.rgb);
        }
    }

    // =====================================================================
    // Strips
    // =====================================================================

    private static void emitCores(VertexConsumer buffer, List<Draw> draws, boolean blood) {
        for (Draw d : draws) {
            if (!d.ghost && d.blood == blood) {
                strip(buffer, d.points, d.width, d.width * TILE, 0.0F, 0xFFFFFF, 1.0F, 0.0F);
            }
        }
    }

    /**
     * Camera-facing strip along a polyline. U tiles by world length (never
     * stretched), split at tile edges. Additive layers pass {@code push} > 0
     * so the opaque core hides them except at the rim; colour = rgb x strength.
     */
    private static void strip(VertexConsumer buffer, List<Vec3> points, float width, float tile, float shift,
                              int rgb, float strength, float push) {
        if (points.size() < 2 || strength <= 0.01F) {
            return;
        }
        float r = ((rgb >> 16) & 0xFF) / 255.0F * strength;
        float g = ((rgb >> 8) & 0xFF) / 255.0F * strength;
        float b = (rgb & 0xFF) / 255.0F * strength;
        boolean opaque = push == 0.0F && strength >= 1.0F;
        tile = Math.max(0.1F, tile);
        double s = 0.0D;
        for (int i = 0; i < points.size() - 1; i++) {
            Vec3 p0 = points.get(i);
            Vec3 p1 = points.get(i + 1);
            double seg = p0.distanceTo(p1);
            if (seg < 1.0E-4D) {
                continue;
            }
            // Split at tile edges so U never wraps inside a quad.
            double start = s;
            double end = s + seg;
            double cursor = start;
            while (cursor < end - 1.0E-5D) {
                double nextEdge = (Math.floor((cursor + shift) / tile + 1.0E-6D) + 1.0D) * tile - shift;
                double stop = Math.min(end, nextEdge);
                Vec3 a = lerp(p0, p1, (cursor - start) / seg);
                Vec3 c = lerp(p0, p1, (stop - start) / seg);
                double k = Math.floor(((cursor + stop) * 0.5D + shift) / tile);
                float u0 = (float) ((cursor + shift) / tile - k);
                float u1 = (float) ((stop + shift) / tile - k);
                segment(buffer, a, c, width, u0, u1, r, g, b, opaque, push);
                cursor = stop;
            }
            s = end;
        }
    }

    private static void segment(VertexConsumer buffer, Vec3 a, Vec3 c, float width, float u0, float u1,
                                float r, float g, float b, boolean opaque, float push) {
        Vec3 mid = a.add(c).scale(0.5D);
        double distance = mid.distanceTo(camera);
        float near = nearFade(distance);
        if (opaque ? distance < 1.4D : near <= 0.0F) {
            return;
        }
        Vec3 tangent = c.subtract(a).normalize();
        Vec3 toCamera = camera.subtract(mid).normalize();
        Vec3 side = tangent.cross(toCamera);
        if (side.lengthSqr() < 1.0E-6D) {
            return;
        }
        side = side.normalize().scale(width * 0.5D);
        if (push != 0.0F) {
            Vec3 away = toCamera.scale(-push);
            a = a.add(away);
            c = c.add(away);
        }
        float fr = opaque ? r : r * near;
        float fg = opaque ? g : g * near;
        float fb = opaque ? b : b * near;
        quad(buffer, a.add(side), a.subtract(side), c.subtract(side), c.add(side), u0, u1, fr, fg, fb);
    }

    /** Additive layers fade out near the lens (big cages wrap the camera: never a red screen). */
    private static float nearFade(double distance) {
        if (distance >= 5.0D) {
            return 1.0F;
        }
        if (distance <= 1.5D) {
            return 0.0F;
        }
        float t = (float) ((distance - 1.5D) / 3.5D);
        return t * t * (3.0F - 2.0F * t);
    }

    /** Quad wound to face the camera, up normal, full bright (never grey). */
    private static void quad(VertexConsumer buffer, Vec3 a, Vec3 b, Vec3 c, Vec3 d, float u0, float u1,
                             float red, float green, float blue) {
        Vec3 normal = b.subtract(a).cross(c.subtract(a));
        if (normal.dot(camera.subtract(a)) >= 0.0D) {
            vertex(buffer, a, u0, 0.0F, red, green, blue);
            vertex(buffer, b, u0, 1.0F, red, green, blue);
            vertex(buffer, c, u1, 1.0F, red, green, blue);
            vertex(buffer, d, u1, 0.0F, red, green, blue);
        } else {
            vertex(buffer, a, u0, 0.0F, red, green, blue);
            vertex(buffer, d, u1, 0.0F, red, green, blue);
            vertex(buffer, c, u1, 1.0F, red, green, blue);
            vertex(buffer, b, u0, 1.0F, red, green, blue);
        }
    }

    private static void vertex(VertexConsumer buffer, Vec3 p, float u, float v, float r, float g, float b) {
        buffer.addVertex(MATRIX, (float) p.x, (float) p.y, (float) p.z)
                .setColor(r, g, b, 1.0F)
                .setUv(u, v)
                .setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(LightTexture.FULL_BRIGHT)
                .setNormal(0.0F, 1.0F, 0.0F);
    }

    private static Vec3 lerp(Vec3 a, Vec3 b, double t) {
        return a.add(b.subtract(a).scale(t));
    }

    private static double easeOut(double x) {
        return 1.0D - Math.pow(1.0D - x, 3.0D);
    }

    private static int hash(int x) {
        x ^= x >>> 16;
        x *= 0x7feb352d;
        x ^= x >>> 15;
        x *= 0x846ca68b;
        x ^= x >>> 16;
        return x & 0x7FFFFFFF;
    }
}
