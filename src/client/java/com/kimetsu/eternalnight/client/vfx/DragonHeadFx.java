package com.kimetsu.eternalnight.client.vfx;

import com.kimetsu.eternalnight.combat.FlameVfx;
import com.kimetsu.eternalnight.combat.WaterVfx;
import com.kimetsu.eternalnight.particle.ModParticles;
import com.mojang.blaze3d.vertex.VertexConsumer;

import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents;

import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/**
 * Water dragon head (Water Breathing forms 3, 6 and 10).
 *
 * <p>Only the head is a model: a voxel dragon head in the water palette
 * (white core, ice and cyan light, royal body, navy outline accents) with a
 * working jaw, glowing eyes, swept horns, a spiky mane and whiskers that
 * trail in the wind. The body is water: every two ticks a short water stroke
 * is laid along the path the head just travelled ({@link WaterVfx#stroke}),
 * so the dragon reads as a head pulling a river behind it.</p>
 *
 * <p>The head follows a {@link Path} (ticks since spawn to world point). The
 * form's server hits use the same timing and shapes, so the bite lands where
 * the damage does. Client only, built from the form's one fx event.</p>
 *
 * <p>Flame Breathing reuses it: {@link #spawnFlame} draws the same dragon in
 * the flame palette (Ninth Form: Rengoku) or a voxel tiger head (Fifth Form:
 * Flame Tiger), with a body of fire strokes and rising embers.</p>
 */
public final class DragonHeadFx {

    /** Head position {@code t} ticks after spawn (fractional ticks). */
    @FunctionalInterface
    public interface Path {
        Vec3 at(double t);
    }

    private static final int MAX_ACTIVE = 12;

    public static final int KIND_DRAGON = 0;
    public static final int KIND_TIGER = 1;

    /** Head colours, brightest first: core, light, mid, cube mid, dark, outline. */
    private static final int[] WATER_PAL = {VoxelDraw.WHITE, VoxelDraw.ICE, VoxelDraw.CYAN, VoxelDraw.MID,
            VoxelDraw.ROYAL, VoxelDraw.NAVY};
    private static final int[] FLAME_PAL = {0xFFFDF0, 0xFFE27A, 0xFF9A1F, 0xEC6414, 0xD8380E, 0x3A0A05};
    private static final Vec3 UP = new Vec3(0.0D, 1.0D, 0.0D);

    private static final class Head {
        final Path path;
        final double scale;
        final double life;
        final double bite;
        final long startMs;
        final ClientVfxSink sink;
        final double trailWidth;
        final boolean flame;
        final int kind;
        /** Data-driven breath element (null = water / flame). */
        com.kimetsu.eternalnight.ability.breath.BreathElement element;
        int[] pal;
        int lastTrail = -1;
        Vec3 lastForward = new Vec3(0.0D, 0.0D, 1.0D);

        Head(Path path, double scale, double life, double bite, long seed, double trailWidth, boolean flame, int kind) {
            this.flame = flame;
            this.kind = kind;
            this.path = path;
            this.scale = scale;
            this.life = life;
            this.bite = bite;
            this.startMs = Util.getMillis();
            this.sink = new ClientVfxSink(seed);
            this.trailWidth = trailWidth;
        }

        double age() {
            return (Util.getMillis() - startMs) / 50.0D;
        }
    }

    private static final List<Head> ACTIVE = new ArrayList<>();

    private DragonHeadFx() {
    }

    /**
     * @param scale      head size (1 = about 1.9 blocks from mane to snout)
     * @param life       ticks until the head is gone
     * @param bite       tick the jaws snap shut (open wide before it), or negative for none
     * @param trailWidth width of the water body strokes
     */
    public static void spawn(Path path, double scale, double life, double bite, long seed, double trailWidth) {
        if (ACTIVE.size() >= MAX_ACTIVE) {
            ACTIVE.remove(0);
        }
        ACTIVE.add(new Head(path, scale, life, bite, seed, trailWidth, false, KIND_DRAGON));
    }

    /** Fire creature: {@link #KIND_DRAGON} (Rengoku) or {@link #KIND_TIGER} (Flame Tiger). Same arguments as {@link #spawn}. */
    public static void spawnFlame(int kind, Path path, double scale, double life, double bite, long seed, double trailWidth) {
        if (ACTIVE.size() >= MAX_ACTIVE) {
            ACTIVE.remove(0);
        }
        ACTIVE.add(new Head(path, scale, life, bite, seed, trailWidth, true, kind));
    }

    /**
     * Creature of a data-driven breath (Thunder dragon, Serpent, Beast, Sun dragon ...):
     * the same head in the element's palette, its body drawn as element strokes.
     */
    public static void spawnElement(com.kimetsu.eternalnight.ability.breath.BreathElement el, int kind, Path path,
                                    double scale, double life, double bite, long seed, double trailWidth) {
        if (ACTIVE.size() >= MAX_ACTIVE) {
            ACTIVE.remove(0);
        }
        Head head = new Head(path, scale, life, bite, seed, trailWidth, false, kind);
        head.element = el;
        head.pal = new int[]{el.core, el.light, el.mid, el.cube, el.dark, el.outline};
        ACTIVE.add(head);
    }

    public static void clear() {
        ACTIVE.clear();
    }

    // ------------------------------------------------------------------ tick: water body

    public static void tick(Minecraft client) {
        if (ACTIVE.isEmpty() || client.isPaused()) {
            return;
        }
        Iterator<Head> iterator = ACTIVE.iterator();
        while (iterator.hasNext()) {
            Head head = iterator.next();
            double age = head.age();
            if (age > head.life + 1.0D) {
                iterator.remove();
                continue;
            }
            int tick = (int) Math.floor(age);
            if (tick % 2 != 0 || tick == head.lastTrail || age > head.life - 2.0D) {
                continue;
            }
            head.lastTrail = tick;
            // The last stretch of the head's path, tail first: the dragon's body of water.
            List<Vec3> body = new ArrayList<>();
            for (int k = 8; k >= 0; k--) {
                body.add(head.path.at(age - k * 0.5D));
            }
            if (body.get(0).distanceToSqr(body.get(body.size() - 1)) < 0.25D) {
                continue;
            }
            Vec3 at = body.get(body.size() - 1);
            if (tick % 4 == 0) com.kimetsu.eternalnight.client.light.SkillLights.spawn(at, com.kimetsu.eternalnight.client.light.PowerColors.of(
                    head.element != null ? head.element.art : head.flame ? "flame" : "water"), 8.0F, 1.3F, 12);
            if (head.element != null) {
                com.kimetsu.eternalnight.combat.ElementVfx.stroke(head.sink, head.element, body, head.trailWidth, 9, false);
                com.kimetsu.eternalnight.combat.ElementVfx.bits(head.sink, head.element, at, 2, 0.3D);
                if (tick % 4 == 0) {
                    com.kimetsu.eternalnight.combat.ElementVfx.motifs(head.sink, head.element, at, 1, 0.3D);
                }
                continue;
            }
            if (head.flame) {
                FlameVfx.stroke(head.sink, body, head.trailWidth, 9, false);
                head.sink.particles(ModParticles.FLAME_EMBER, at.x, at.y, at.z, 3, 0.3D, 0.2D, 0.3D, 0.05D);
                if (tick % 4 == 0) {
                    head.sink.particles(ModParticles.FLAME_FOAM, at.x, at.y, at.z, 1, 0.2D, 0.15D, 0.2D, 0.02D);
                }
                continue;
            }
            WaterVfx.stroke(head.sink, body, head.trailWidth, 9, false);
            head.sink.particles(ModParticles.WATER_DROPLET, at.x, at.y, at.z, 2, 0.25D, 0.2D, 0.25D, 0.05D);
            if (tick % 4 == 0) {
                head.sink.particles(ModParticles.WATER_FOAM, at.x, at.y, at.z, 1, 0.2D, 0.15D, 0.2D, 0.02D);
            }
        }
    }

    // ------------------------------------------------------------------ render: head model

    public static void register() {
        WorldRenderEvents.END_MAIN.register(context -> {
            if (ACTIVE.isEmpty()) {
                return;
            }
            MultiBufferSource consumers = context.consumers();
            Minecraft client = Minecraft.getInstance();
            if (consumers == null || client.level == null || client.gameRenderer == null) {
                return;
            }
            VoxelDraw.begin(client.gameRenderer.getMainCamera().getPosition());

            List<Pose> poses = new ArrayList<>(ACTIVE.size());
            for (Head head : ACTIVE) {
                Pose pose = pose(head);
                if (pose != null && pose.origin.distanceToSqr(VoxelDraw.camera()) < 96.0D * 96.0D) {
                    poses.add(pose);
                }
            }
            if (poses.isEmpty()) {
                return;
            }
            VertexConsumer solid = consumers.getBuffer(VoxelDraw.SOLID);
            for (Pose pose : poses) {
                drawHead(solid, pose, false);
            }
            VertexConsumer glow = consumers.getBuffer(VoxelDraw.GLOW);
            for (Pose pose : poses) {
                drawHead(glow, pose, true);
            }
        });
    }

    /** Where and how the head sits this frame. */
    private record Pose(Vec3 origin, Vec3 f, Vec3 u, Vec3 r, double s, double jaw, double time, int[] pal, int kind) {
    }

    private static Pose pose(Head head) {
        double t = head.age();
        if (t > head.life) {
            return null;
        }
        Vec3 origin = head.path.at(t);
        Vec3 forward = origin.subtract(head.path.at(t - 0.35D));
        if (forward.lengthSqr() < 1.0E-5D) {
            forward = head.lastForward;
        } else {
            forward = forward.normalize();
            // Smooth the turn a little so the head never snaps.
            forward = head.lastForward.scale(0.35D).add(forward.scale(0.65D)).normalize();
            head.lastForward = forward;
        }
        Vec3 right = forward.cross(UP);
        if (right.lengthSqr() < 1.0E-4D) {
            right = new Vec3(1.0D, 0.0D, 0.0D);
        }
        right = right.normalize();
        Vec3 up = right.cross(forward).normalize();

        // Grow in over 2 ticks, shrink out over the last 3.
        double grow = Math.min(1.0D, t / 2.0D);
        double shrink = Math.min(1.0D, Math.max(0.0D, (head.life - t) / 3.0D));
        double s = head.scale * easeOut(Math.max(0.0D, grow)) * shrink;
        if (s < 0.03D) {
            return null;
        }

        // Idle = a snarl: lips back, fangs out, the jaw twitching.
        double jaw = 0.30D + 0.07D * Math.sin(t * 1.3D) + 0.03D * Math.sin(t * 3.7D);
        if (head.bite >= 0.0D) {
            if (t < head.bite) {
                double open = Math.max(0.0D, Math.min(1.0D, (t - (head.bite - 7.0D)) / 5.0D));
                jaw = Math.max(jaw, 0.72D * easeOut(open));
            } else {
                double shut = Math.min(1.0D, (t - head.bite) / 1.2D);
                jaw = 0.72D * (1.0D - shut) + 0.04D * shut;
            }
        }
        return new Pose(origin, forward, up, right, s, jaw, t, head.pal != null ? head.pal : head.flame ? FLAME_PAL : WATER_PAL, head.kind);
    }

    // ------------------------------------------------------------------ the model

    /*
     * Head space: x = right, y = up, z = forward, origin at the back of the
     * skull (neck). Units are blocks at scale 1.
     */
    private static void drawHead(VertexConsumer buf, Pose p, boolean glow) {
        if (p.kind == KIND_TIGER) {
            drawTiger(buf, p, glow);
            return;
        }
        double t = p.time;
        int W = p.pal[0], I = p.pal[1], C = p.pal[2], M = p.pal[3], R = p.pal[4], N = p.pal[5];

        if (glow) {
            // Additive: the eyes burn, antler and whisker tips catch the light.
            for (int side = -1; side <= 1; side += 2) {
                glowPart(buf, p, side * 0.27, 0.315, 0.34, 0.07, 0.06, 0.14, I, 1.0F);
                glowPart(buf, p, side * 0.27, 0.315, 0.34, 0.11, 0.08, 0.18, C, 0.35F);
                glowPart(buf, p, side * 0.41, 0.90, -0.50, 0.06, 0.06, 0.07, I, 0.35F);
            }
            glowPart(buf, p, 0.0, 0.30, 1.07, 0.12, 0.06, 0.05, C, 0.30F);
            return;
        }

        // ---- skull
        part(buf, p, 0.0, 0.20, 0.10, 0.30, 0.22, 0.32, R);
        part(buf, p, 0.0, 0.43, 0.16, 0.19, 0.03, 0.24, M);          // forehead plate
        part(buf, p, 0.0, 0.47, 0.06, 0.07, 0.03, 0.14, C);          // centre crest
        for (int side = -1; side <= 1; side += 2) {
            // Angry brow: a heavy navy ridge slanting down to the snout (a V over the eyes).
            part(buf, p, side * 0.31, 0.47, 0.22, 0.07, 0.05, 0.08, N);
            part(buf, p, side * 0.23, 0.42, 0.33, 0.08, 0.05, 0.08, N);
            part(buf, p, side * 0.14, 0.37, 0.43, 0.07, 0.04, 0.07, N);
            part(buf, p, side * 0.23, 0.46, 0.30, 0.06, 0.02, 0.10, R);   // brow top
            // Brow horns: short sharp spikes sweeping back.
            part(buf, p, side * 0.34, 0.53, 0.16, 0.045, 0.045, 0.07, C);
            part(buf, p, side * 0.40, 0.60, 0.03, 0.035, 0.035, 0.07, I);
            part(buf, p, side * 0.44, 0.66, -0.10, 0.025, 0.025, 0.06, W);
            // Narrow burning eye under the brow, dark lid under it, slit pupil.
            part(buf, p, side * 0.27, 0.315, 0.34, 0.04, 0.03, 0.11, W);
            part(buf, p, side * 0.28, 0.27, 0.34, 0.05, 0.015, 0.12, N);
            part(buf, p, side * 0.31, 0.315, 0.37, 0.012, 0.03, 0.02, N);
            part(buf, p, side * 0.31, 0.12, 0.16, 0.03, 0.12, 0.18, C);   // cheek plate
            // Jaw-corner spikes pointing back and down.
            part(buf, p, side * 0.33, -0.02, 0.22, 0.04, 0.04, 0.06, C);
            part(buf, p, side * 0.38, -0.08, 0.10, 0.03, 0.03, 0.06, I);
            part(buf, p, side * 0.41, -0.13, -0.01, 0.02, 0.02, 0.05, W);
        }

        // ---- upper jaw: snout base, snout front, upturned nose
        part(buf, p, 0.0, 0.14, 0.60, 0.22, 0.15, 0.20, M);
        part(buf, p, 0.0, 0.12, 0.92, 0.17, 0.12, 0.16, M);
        part(buf, p, 0.0, 0.29, 0.72, 0.10, 0.03, 0.30, C);          // ridge
        part(buf, p, 0.0, 0.27, 1.06, 0.15, 0.08, 0.06, C);          // nose bulb
        part(buf, p, 0.0, 0.34, 1.08, 0.08, 0.025, 0.035, I);        // highlight
        for (int side = -1; side <= 1; side += 2) {
            part(buf, p, side * 0.08, 0.30, 1.12, 0.035, 0.025, 0.02, N); // nostril
        }
        // Snarl wrinkles across the top of the snout.
        for (int i = 0; i < 3; i++) {
            part(buf, p, 0.0, 0.305, 0.52 + i * 0.12, 0.14 - i * 0.015, 0.012, 0.018, N);
        }
        for (int side = -1; side <= 1; side += 2) {
            part(buf, p, side * 0.17, 0.30, 1.04, 0.03, 0.04, 0.05, M);   // flared nostril rim
        }
        part(buf, p, 0.0, -0.01, 0.74, 0.19, 0.02, 0.38, N);         // lip line + mouth roof
        for (int side = -1; side <= 1; side += 2) {
            part(buf, p, side * 0.20, 0.02, 0.70, 0.02, 0.03, 0.34, N); // lip pulled back (dark gum line)
        }
        for (int i = 0; i < 5; i++) {
            double z = 0.46 + i * 0.12;
            part(buf, p, 0.16, -0.06, z, 0.025, 0.05, 0.025, W);
            part(buf, p, -0.16, -0.06, z, 0.025, 0.05, 0.025, W);
        }
        part(buf, p, 0.13, -0.15, 1.00, 0.035, 0.14, 0.035, W);      // long fangs
        part(buf, p, -0.13, -0.15, 1.00, 0.035, 0.14, 0.035, W);
        part(buf, p, 0.17, -0.11, 0.66, 0.03, 0.10, 0.03, W);        // side fangs
        part(buf, p, -0.17, -0.11, 0.66, 0.03, 0.10, 0.03, W);

        // ---- lower jaw (hinged)
        jawPart(buf, p, 0.0, -0.10, 0.50, 0.17, 0.05, 0.48, R);
        jawPart(buf, p, 0.0, -0.16, 0.40, 0.12, 0.025, 0.36, I);     // pale underside
        jawPart(buf, p, 0.0, -0.05, 0.52, 0.08, 0.015, 0.30, C);     // tongue
        for (int i = 0; i < 4; i++) {
            double z = 0.50 + i * 0.12;
            jawPart(buf, p, 0.14, -0.01, z, 0.025, 0.04, 0.025, W);
            jawPart(buf, p, -0.14, -0.01, z, 0.025, 0.04, 0.025, W);
        }
        jawPart(buf, p, 0.11, 0.05, 0.92, 0.03, 0.11, 0.03, W);      // lower fangs
        jawPart(buf, p, -0.11, 0.05, 0.92, 0.03, 0.11, 0.03, W);
        for (int i = 0; i < 4; i++) {                                // beard
            double sway = Math.sin(t * 0.8 + i * 0.9) * 0.03 * i;
            jawPart(buf, p, sway, -0.22 - i * 0.09, 0.34 - i * 0.10, 0.065 - i * 0.01, 0.05, 0.045, i >= 2 ? W : I);
        }

        // ---- antlers: main beam up and back, one forward tine
        for (int side = -1; side <= 1; side += 2) {
            double bx = side * 0.16, by = 0.44, bz = 0.02;
            for (int i = 0; i < 6; i++) {
                double k = i * 0.15;
                double sway = Math.sin(t * 0.5 + side) * 0.01 * i;
                double size = 0.07 - i * 0.007;
                part(buf, p, bx + side * k * 0.34, by + k * 0.80 - k * k * 0.25 + sway, bz - k * 0.55 - k * k * 0.2,
                        size, size, size * 1.3, i < 3 ? I : W);
            }
            for (int i = 1; i <= 2; i++) {
                double k = i * 0.12;
                part(buf, p, bx + side * (0.10 + k * 0.15), by + 0.32 + k * 0.6, bz - 0.20 + k * 0.55,
                        0.035, 0.035, 0.045, i == 2 ? W : I);
            }
        }

        // ---- cheek frills: three fins fanning back from each cheek
        for (int side = -1; side <= 1; side += 2) {
            for (int f = 0; f < 3; f++) {
                double down = -0.10 + f * 0.13;
                double wave = Math.sin(t * 1.4 + f + side) * 0.03;
                for (int j = 0; j < 3; j++) {
                    double k = (j + 1) * 0.13;
                    double size = 0.055 - j * 0.012;
                    part(buf, p, side * (0.33 + k * 0.55), 0.10 + down * (1.0 + k * 2.5) + wave * j, 0.02 - k * 0.9,
                            size, size, size * 1.5, j == 0 ? C : j == 1 ? I : W);
                }
            }
        }

        // ---- mane: rows of long spikes streaming back like water
        for (int row = 0; row < 2; row++) {
            int spikes = row == 0 ? 7 : 5;
            for (int i = 0; i < spikes; i++) {
                double a = Math.PI * (0.05 + 0.9 * i / (spikes - 1.0)); // over the top, side to side
                double cx = Math.cos(a), cy = Math.sin(a);
                double r0 = row == 0 ? 0.26 : 0.18;
                for (int j = 0; j < 4; j++) {
                    double k = j * 0.17;
                    double wave = Math.sin(t * 1.2 + i * 0.9 + row - j * 0.6) * 0.05 * j;
                    double size = (row == 0 ? 0.075 : 0.06) - j * 0.012;
                    int color = j == 0 ? N : j == 1 ? R : j == 2 ? M : (row == 0 ? C : I);
                    part(buf, p, cx * (r0 + k * 0.35), 0.18 + cy * (r0 + k * 0.45) + wave,
                            -0.20 - row * 0.10 - k * 1.1, size, size, size * 1.5, color);
                }
            }
        }

        // ---- whiskers: from the upper lip, out, then streaming back
        for (int side = -1; side <= 1; side += 2) {
            for (int i = 1; i <= 10; i++) {
                double wave = Math.sin(t * 1.1 + i * 0.55 + side) * 0.035 * i;
                double size = 0.05 - i * 0.002;
                double z = 1.00 + 0.09 * i - 0.028 * i * i;
                int color = i < 4 ? C : i < 8 ? I : W;
                part(buf, p, side * (0.20 + 0.075 * i), 0.10 - 0.018 * i + wave, z, size, size, size, color);
            }
        }
    }

    /*
     * Fire tiger head, same head space and jaw hinge as the dragon. Broad
     * skull with dark stripes, round ears, a ruff of flame spikes sweeping
     * back from the cheeks, white muzzle and long fangs.
     */
    private static void drawTiger(VertexConsumer buf, Pose p, boolean glow) {
        double t = p.time;
        int W = p.pal[0], I = p.pal[1], C = p.pal[2], M = p.pal[3], R = p.pal[4], N = p.pal[5];

        if (glow) {
            for (int side = -1; side <= 1; side += 2) {
                glowPart(buf, p, side * 0.19, 0.33, 0.43, 0.07, 0.04, 0.05, I, 1.0F);
                glowPart(buf, p, side * 0.19, 0.33, 0.43, 0.11, 0.07, 0.08, C, 0.35F);
            }
            glowPart(buf, p, 0.0, 0.10, 0.70, 0.10, 0.06, 0.05, I, 0.30F);
            return;
        }

        // ---- skull and brow
        part(buf, p, 0.0, 0.24, 0.16, 0.33, 0.27, 0.30, M);
        part(buf, p, 0.0, 0.50, 0.18, 0.24, 0.03, 0.24, C);           // crown
        part(buf, p, 0.0, 0.40, 0.42, 0.26, 0.06, 0.05, R);           // heavy brow
        for (int i = 0; i < 3; i++) {                                 // forehead stripes
            double x = (i - 1) * 0.11;
            part(buf, p, x, 0.535, 0.20 - Math.abs(i - 1) * 0.04, 0.025, 0.012, 0.16 - Math.abs(i - 1) * 0.04, N);
        }
        for (int side = -1; side <= 1; side += 2) {
            // Ears: round, dark rim, pale inside, flicking.
            double flick = Math.sin(t * 1.7 + side) * 0.02;
            part(buf, p, side * 0.24, 0.58 + flick, 0.02, 0.09, 0.09, 0.05, R);
            part(buf, p, side * 0.24, 0.57 + flick, 0.06, 0.05, 0.05, 0.02, I);
            part(buf, p, side * 0.24, 0.68 + flick, 0.02, 0.06, 0.02, 0.05, N);
            // Eyes under the brow: white, dark lid, slit pupil.
            part(buf, p, side * 0.19, 0.33, 0.44, 0.06, 0.03, 0.03, W);
            part(buf, p, side * 0.19, 0.29, 0.45, 0.07, 0.012, 0.03, N);
            part(buf, p, side * 0.19, 0.33, 0.47, 0.012, 0.03, 0.01, N);
            // Cheek stripes.
            for (int i = 0; i < 3; i++) {
                part(buf, p, side * 0.335, 0.30 - i * 0.10, 0.22 - i * 0.04, 0.012, 0.025, 0.10, N);
            }
            // Ruff: fans of flame spikes from the cheeks, streaming back.
            for (int f = 0; f < 4; f++) {
                double down = 0.30 - f * 0.13;
                double wave = Math.sin(t * 1.5 + f * 0.8 + side) * 0.04;
                for (int j = 0; j < 4; j++) {
                    double k = (j + 1) * 0.12;
                    double size = 0.075 - j * 0.014;
                    int color = j == 0 ? R : j == 1 ? M : j == 2 ? C : I;
                    part(buf, p, side * (0.36 + k * 0.45), down - k * 0.25 + wave * j, 0.08 - k * 0.95,
                            size, size, size * 1.5, color);
                }
            }
        }

        // ---- muzzle: broad, pale pads, dark nose
        part(buf, p, 0.0, 0.12, 0.54, 0.21, 0.14, 0.15, C);
        part(buf, p, 0.0, 0.26, 0.60, 0.12, 0.04, 0.10, M);            // bridge
        part(buf, p, 0.0, 0.26, 0.71, 0.08, 0.05, 0.03, N);            // nose
        part(buf, p, 0.0, 0.31, 0.71, 0.04, 0.012, 0.02, I);           // nose highlight
        for (int side = -1; side <= 1; side += 2) {
            part(buf, p, side * 0.10, 0.08, 0.66, 0.09, 0.07, 0.04, W); // whisker pads
            for (int i = 0; i < 3; i++) {                               // whiskers
                double wave = Math.sin(t * 1.2 + i + side) * 0.02;
                part(buf, p, side * (0.26 + i * 0.07), 0.10 - i * 0.02 + wave, 0.62 - i * 0.03, 0.04, 0.008, 0.008, I);
            }
        }
        part(buf, p, 0.0, -0.01, 0.56, 0.17, 0.02, 0.14, N);           // mouth roof
        part(buf, p, 0.09, -0.12, 0.64, 0.03, 0.11, 0.03, W);          // fangs
        part(buf, p, -0.09, -0.12, 0.64, 0.03, 0.11, 0.03, W);
        for (int i = 0; i < 3; i++) {
            part(buf, p, 0.13, -0.05, 0.40 + i * 0.07, 0.02, 0.04, 0.02, W);
            part(buf, p, -0.13, -0.05, 0.40 + i * 0.07, 0.02, 0.04, 0.02, W);
        }

        // ---- lower jaw (hinged)
        jawPart(buf, p, 0.0, -0.10, 0.40, 0.18, 0.05, 0.28, R);
        jawPart(buf, p, 0.0, -0.15, 0.40, 0.14, 0.02, 0.24, I);        // pale chin
        jawPart(buf, p, 0.0, -0.05, 0.42, 0.08, 0.015, 0.18, C);       // tongue
        jawPart(buf, p, 0.07, 0.04, 0.62, 0.025, 0.08, 0.025, W);      // lower fangs
        jawPart(buf, p, -0.07, 0.04, 0.62, 0.025, 0.08, 0.025, W);
        for (int i = 0; i < 3; i++) {                                  // chin ruff
            double sway = Math.sin(t * 0.9 + i) * 0.03;
            jawPart(buf, p, sway, -0.20 - i * 0.07, 0.30 - i * 0.10, 0.08 - i * 0.015, 0.05, 0.05, i == 0 ? C : i == 1 ? I : W);
        }

        // ---- mane of fire over the back of the head
        for (int i = 0; i < 6; i++) {
            double a = Math.PI * (0.08 + 0.84 * i / 5.0);
            double cx = Math.cos(a), cy = Math.sin(a);
            for (int j = 0; j < 4; j++) {
                double k = j * 0.16;
                double wave = Math.sin(t * 1.4 + i * 0.9 - j * 0.6) * 0.05 * j;
                double size = 0.08 - j * 0.015;
                int color = j == 0 ? N : j == 1 ? R : j == 2 ? C : I;
                part(buf, p, cx * (0.24 + k * 0.3), 0.22 + cy * (0.26 + k * 0.4) + wave,
                        -0.14 - k * 1.0, size, size, size * 1.5, color);
            }
        }
    }

    /** Box in head space (centre x, y, z and half sizes), scaled and turned with the head. */
    private static void part(VertexConsumer buf, Pose p, double x, double y, double z,
                             double hx, double hy, double hz, int color) {
        double s = p.s;
        Vec3 center = p.origin.add(p.r.scale(x * s)).add(p.u.scale(y * s)).add(p.f.scale(z * s));
        VoxelDraw.box(buf, center, p.r.scale(hx * s), p.u.scale(hy * s), p.f.scale(hz * s), color, 1.0F, false);
    }

    private static void glowPart(VertexConsumer buf, Pose p, double x, double y, double z,
                                 double hx, double hy, double hz, int color, float brightness) {
        double s = p.s;
        Vec3 center = p.origin.add(p.r.scale(x * s)).add(p.u.scale(y * s)).add(p.f.scale(z * s));
        VoxelDraw.box(buf, center, p.r.scale(hx * s), p.u.scale(hy * s), p.f.scale(hz * s), color, brightness, true);
    }

    /** Box on the lower jaw: turned down about the hinge by the jaw angle. */
    private static void jawPart(VertexConsumer buf, Pose p, double x, double y, double z,
                                double hx, double hy, double hz, int color) {
        double hingeY = -0.02, hingeZ = -0.02;
        double dy = y - hingeY, dz = z - hingeZ;
        double c = Math.cos(p.jaw), sn = Math.sin(p.jaw);
        double ry = dy * c - dz * sn;
        double rz = dz * c + dy * sn;
        double s = p.s;
        Vec3 jawUp = p.u.scale(c).add(p.f.scale(sn));
        Vec3 jawForward = p.f.scale(c).subtract(p.u.scale(sn));
        Vec3 center = p.origin.add(p.r.scale(x * s)).add(p.u.scale((hingeY + ry) * s)).add(p.f.scale((hingeZ + rz) * s));
        VoxelDraw.box(buf, center, p.r.scale(hx * s), jawUp.scale(hy * s), jawForward.scale(hz * s), color, 1.0F, false);
    }

    private static double easeOut(double t) {
        double inv = 1.0D - Math.max(0.0D, Math.min(1.0D, t));
        return 1.0D - inv * inv * inv;
    }
}
