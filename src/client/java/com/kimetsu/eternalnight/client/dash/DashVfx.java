package com.kimetsu.eternalnight.client.dash;

import com.kimetsu.eternalnight.client.vfx.VoxelDraw;
import com.mojang.blaze3d.vertex.VertexConsumer;

import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents;

import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

/**
 * Light dash VFX in the voxel style (docs/VFX_STYLE_GUIDE.md, Dash section).
 * Element neutral: a pale wind palette, so it sits under any breathing art.
 *
 * <ul>
 *   <li>Kick: a low puff of small cubes from the feet, thrown against the dash.</li>
 *   <li>Speed lines: three thin cube strips (knee, hip, shoulder) that follow the
 *       body for the move and shrink away (no fade to mist).</li>
 *   <li>Dodge (a hit passed through the i-frames): a white core pop and a
 *       ring of cubes at the chest.</li>
 * </ul>
 */
public final class DashVfx {

    /** Dash palette: core, light, mid, dark, outline. */
    static final int[] WIND = {0xFFFFFF, 0xE8EEF4, 0xB4C2D0, 0x6E7E90, 0x1C2430};

    private static final int MAX_BITS = 260;
    private static final float LINE_LIFE = 0.22F;
    private static final float TRAIL_SECONDS = 0.36F;
    private static final double[][] LINES = {{0.30D, 0.22D}, {0.95D, -0.26D}, {1.45D, 0.20D}};

    private static final class Bit {
        Vec3 pos;
        Vec3 vel;
        long born;
        float life;
        float size;
        float grow;
        int rgb;
        float gravity;
        boolean glow;
    }

    private static final class Trail {
        final List<Vec3> points = new ArrayList<>();
        final List<Long> times = new ArrayList<>();
        long until;
        Vec3 side;
    }

    private static final List<Bit> BITS = new ArrayList<>();
    private static final Map<Integer, Trail> TRAILS = new HashMap<>();
    private static final RandomSource RANDOM = RandomSource.create();

    private DashVfx() {
    }

    static void clear() {
        BITS.clear();
        TRAILS.clear();
    }

    // ------------------------------------------------------------------ spawn

    /** A dash started at {@code feet}, moving along (dirX, dirZ). */
    static void dash(Entity entity, Vec3 feet, double dirX, double dirZ, boolean ground, boolean self) {
        long now = Util.getMillis();
        Vec3 dir = new Vec3(dirX, 0.0D, dirZ);
        if (dir.lengthSqr() < 1.0E-6) {
            dir = Vec3.directionFromRotation(0.0F, entity.getYRot());
        }
        dir = dir.normalize();
        Vec3 side = new Vec3(-dir.z, 0.0D, dir.x);
        if (ground) {
            // Kick: low arc against the move, a few big chunks and more small ones.
            int count = self ? 8 : 12;
            for (int i = 0; i < count && BITS.size() < MAX_BITS; i++) {
                Bit b = new Bit();
                double spread = (RANDOM.nextDouble() - 0.5D) * 1.6D;
                Vec3 out = dir.scale(-(1.2D + RANDOM.nextDouble() * 1.6D)).add(side.scale(spread * 1.4D));
                b.pos = feet.add(side.scale(spread * 0.4D)).add(0.0D, 0.06D, 0.0D);
                b.vel = out.add(0.0D, 1.1D + RANDOM.nextDouble() * 1.4D, 0.0D);
                b.born = now;
                b.life = 0.32F + RANDOM.nextFloat() * 0.2F;
                b.size = i < 3 ? 0.14F : 0.07F + RANDOM.nextFloat() * 0.04F;
                b.grow = 0.0F;
                b.rgb = WIND[i < 3 ? 2 : 1 + RANDOM.nextInt(3)];
                b.gravity = 7.0F;
                b.glow = i < 2;
                BITS.add(b);
            }
            // Outline chips: dark specks so the puff still reads on snow and sand.
            for (int i = 0; i < 3 && BITS.size() < MAX_BITS; i++) {
                Bit b = new Bit();
                b.pos = feet.add(side.scale((RANDOM.nextDouble() - 0.5D) * 0.6D)).add(0.0D, 0.05D, 0.0D);
                b.vel = dir.scale(-0.8D - RANDOM.nextDouble()).add(0.0D, 0.7D, 0.0D);
                b.born = now;
                b.life = 0.3F;
                b.size = 0.05F;
                b.grow = 0.2F;
                b.rgb = WIND[4];
                b.gravity = 7.0F;
                BITS.add(b);
            }
        }
        Trail trail = new Trail();
        trail.until = now + (long) (TRAIL_SECONDS * 1000.0F);
        trail.side = side;
        TRAILS.put(entity.getId(), trail);
    }

    /** A hit passed through the dash i-frames. */
    static void dodge(Entity entity, Vec3 feet) {
        long now = Util.getMillis();
        Vec3 chest = (entity != null ? entity.position() : feet).add(0.0D, 1.05D, 0.0D);
        Bit core = new Bit();
        core.pos = chest;
        core.vel = Vec3.ZERO;
        core.born = now;
        core.life = 0.16F;
        core.size = 0.32F;
        core.grow = 2.0F;
        core.rgb = WIND[0];
        core.glow = true;
        BITS.add(core);
        int ring = 12;
        for (int i = 0; i < ring && BITS.size() < MAX_BITS; i++) {
            double a = Math.PI * 2.0D * i / ring;
            Bit b = new Bit();
            b.pos = chest;
            b.vel = new Vec3(Math.cos(a) * 3.2D, (RANDOM.nextDouble() - 0.5D) * 0.6D, Math.sin(a) * 3.2D);
            b.born = now;
            b.life = 0.24F;
            b.size = 0.09F;
            b.grow = 0.3F;
            b.rgb = WIND[i % 3 == 0 ? 0 : 1];
            b.glow = i % 3 == 0;
            BITS.add(b);
        }
    }

    // ------------------------------------------------------------------ render

    static void register() {
        WorldRenderEvents.END_MAIN.register(context -> {
            if (BITS.isEmpty() && TRAILS.isEmpty()) {
                return;
            }
            MultiBufferSource consumers = context.consumers();
            Minecraft mc = Minecraft.getInstance();
            if (consumers == null || mc.level == null || mc.gameRenderer == null) {
                return;
            }
            VoxelDraw.begin(mc.gameRenderer.getMainCamera().getPosition());
            float partial = mc.getDeltaTracker().getGameTimeDeltaPartialTick(false);
            long now = Util.getMillis();
            boolean firstPerson = mc.options.getCameraType().isFirstPerson();

            sampleTrails(mc, partial, now, firstPerson);

            VertexConsumer solid = consumers.getBuffer(VoxelDraw.SOLID);
            Iterator<Bit> it = BITS.iterator();
            while (it.hasNext()) {
                Bit b = it.next();
                float t = (now - b.born) / 1000.0F;
                if (t >= b.life) {
                    it.remove();
                    continue;
                }
                VoxelDraw.cube(solid, at(b, t), size(b, t), b.rgb);
            }
            for (Trail trail : TRAILS.values()) {
                drawTrail(solid, trail, now, false);
            }

            VertexConsumer glow = consumers.getBuffer(VoxelDraw.GLOW);
            for (Bit b : BITS) {
                if (!b.glow) {
                    continue;
                }
                float t = (now - b.born) / 1000.0F;
                double h = size(b, t) * 0.85D;
                VoxelDraw.box(glow, at(b, t), new Vec3(h, 0, 0), new Vec3(0, h, 0), new Vec3(0, 0, h),
                        b.rgb, 0.7F * (1.0F - t / b.life), true);
            }
            for (Trail trail : TRAILS.values()) {
                drawTrail(glow, trail, now, true);
            }
        });
    }

    private static void sampleTrails(Minecraft mc, float partial, long now, boolean firstPerson) {
        Iterator<Map.Entry<Integer, Trail>> it = TRAILS.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<Integer, Trail> entry = it.next();
            Trail trail = entry.getValue();
            Entity entity = mc.level.getEntity(entry.getKey());
            boolean recording = now < trail.until && entity != null;
            if (recording && !(firstPerson && entity == mc.player)) {
                Vec3 p = entity.getPosition(partial);
                List<Vec3> pts = trail.points;
                if (pts.isEmpty() || pts.get(pts.size() - 1).distanceToSqr(p) > 0.02D) {
                    pts.add(p);
                    trail.times.add(now);
                }
            }
            // Forget points older than a line life.
            while (!trail.times.isEmpty() && now - trail.times.get(0) > LINE_LIFE * 1000.0F) {
                trail.points.remove(0);
                trail.times.remove(0);
            }
            if (!recording && trail.points.isEmpty()) {
                it.remove();
            }
        }
    }

    private static void drawTrail(VertexConsumer buf, Trail trail, long now, boolean glow) {
        List<Vec3> pts = trail.points;
        for (int i = 1; i < pts.size(); i++) {
            float age = (now - trail.times.get(i)) / 1000.0F;
            float k = 1.0F - Mth.clamp(age / LINE_LIFE, 0.0F, 1.0F);
            if (k <= 0.0F) {
                continue;
            }
            Vec3 a = pts.get(i - 1);
            Vec3 b = pts.get(i);
            Vec3 seg = b.subtract(a);
            double len = seg.length();
            if (len < 1.0E-3) {
                continue;
            }
            Vec3 along = seg.scale(0.5D);
            Vec3 across = seg.cross(new Vec3(0.0D, 1.0D, 0.0D));
            across = across.lengthSqr() < 1.0E-6 ? trail.side : across.normalize();
            for (double[] line : LINES) {
                Vec3 off = new Vec3(0.0D, line[0], 0.0D).add(trail.side.scale(line[1]));
                Vec3 c = a.add(b).scale(0.5D).add(off);
                double thick = (glow ? 0.05D : 0.032D) * k;
                int rgb = glow ? WIND[1] : WIND[i % 2 == 0 ? 0 : 1];
                VoxelDraw.box(buf, c, along, new Vec3(0.0D, thick, 0.0D), across.scale(thick), rgb,
                        glow ? 0.55F * k : 1.0F, glow);
            }
        }
    }

    private static Vec3 at(Bit b, float t) {
        return b.pos.add(b.vel.x * t, b.vel.y * t - 0.5F * b.gravity * t * t, b.vel.z * t);
    }

    private static double size(Bit b, float t) {
        float k = t / b.life;
        return b.size * (1.0F + (b.grow - 1.0F) * k);
    }
}
