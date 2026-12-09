package com.kimetsu.eternalnight.client.charge;

import com.kimetsu.eternalnight.ability.SkillIds;
import com.kimetsu.eternalnight.ability.data.AbilityDefinition;
import com.kimetsu.eternalnight.ability.water.DeadCalm;
import com.kimetsu.eternalnight.charge.ChargeRules;
import com.kimetsu.eternalnight.charge.ChargeSpec;
import com.kimetsu.eternalnight.client.vfx.ClientVfxSink;
import com.kimetsu.eternalnight.client.vfx.VoxelDraw;
import com.kimetsu.eternalnight.combat.WaterVfx;
import com.kimetsu.eternalnight.particle.ModParticles;
import com.mojang.blaze3d.vertex.VertexConsumer;

import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * World VFX while a player holds a form (everyone nearby sees it, drawn from
 * the one {@code charge_fx} event).
 *
 * <ul>
 *   <li>Dead Calm: a ring of still-water cubes on the ground, exactly as wide
 *       as the hit will be, growing with the charge; a slower inner ring turns
 *       the other way. Full charge: the ring turns white and burns (additive),
 *       a ripple marks the moment. Ghost rings rise from it now and then.</li>
 *   <li>Other forms: a small ring of water at the feet and droplets climbing
 *       around the body: the breath gathering, nothing more.</li>
 * </ul>
 */
public final class ChargeWorldFx {

    private static final double TWO_PI = Math.PI * 2.0D;
    private static final Map<Integer, Boolean> FULL_SEEN = new HashMap<>();
    private static final ClientVfxSink SINK = new ClientVfxSink(0x5EEDL);

    private ChargeWorldFx() {
    }

    private static Vec3 feet(Entity entity, float partial) {
        return entity.getPosition(partial);
    }

    // ------------------------------------------------------------------ tick: particles, ghost rings

    static void tick(Minecraft mc) {
        if (mc.level == null || mc.isPaused()) {
            return;
        }
        long now = mc.level.getGameTime();
        for (Map.Entry<Integer, ChargeClient.Hold> entry : ChargeClient.holds().entrySet()) {
            Entity entity = mc.level.getEntity(entry.getKey());
            ChargeSpec spec = ChargeRules.spec(entry.getValue().form());
            if (entity == null || spec == null || SkillIds.isThread(entry.getValue().form()) || SkillIds.isFlame(entry.getValue().form()) || SkillIds.isBreath(entry.getValue().form())) {
                continue; // Thread holds draw their own threads (client/vfx/ThreadFx).
            }
            double held = Math.max(0.0D, now - entry.getValue().startTick());
            Vec3 at = entity.position();
            if (spec.charges() && entry.getValue().form() == DeadCalm.FORM) {
                AbilityDefinition def = DeadCalm.definition();
                if (def == null) {
                    continue;
                }
                double radius = DeadCalm.radius(def, spec.power(held));
                boolean full = spec.power(held) >= 1.0D;
                if (full && !FULL_SEEN.getOrDefault(entry.getKey(), false)) {
                    FULL_SEEN.put(entry.getKey(), true);
                    WaterVfx.ripple(SINK, at, radius);
                } else if (!full) {
                    FULL_SEEN.remove(entry.getKey());
                }
                if ((now + entry.getKey()) % 8 == 0) {
                    List<Vec3> ring = new ArrayList<>();
                    for (int i = 0; i <= 20; i++) {
                        double a = (i / 20.0D) * TWO_PI * 0.95D + now * 0.05D;
                        ring.add(at.add(Math.cos(a) * radius, 0.25D, Math.sin(a) * radius));
                    }
                    WaterVfx.afterimage(SINK, ring, full ? 1.0D : 0.7D, 12);
                }
                if (now % 3 == 0) {
                    double a = (now * 0.7D) % TWO_PI;
                    Vec3 p = at.add(Math.cos(a) * radius, 0.15D, Math.sin(a) * radius);
                    SINK.particles(ModParticles.WATER_DROPLET, p.x, p.y, p.z, 2, 0.1D, 0.05D, 0.1D, 0.04D);
                }
            } else if (now % 3 == 0) {
                double a = held * 0.9D;
                Vec3 p = at.add(Math.cos(a) * 0.6D, 0.3D + (held % 12) * 0.12D, Math.sin(a) * 0.6D);
                SINK.particles(ModParticles.WATER_DROPLET, p.x, p.y, p.z, 1, 0.04D, 0.04D, 0.04D, 0.0D);
            }
        }
        FULL_SEEN.keySet().removeIf(id -> !ChargeClient.holds().containsKey(id));
    }

    // ------------------------------------------------------------------ render: voxel rings

    static void register() {
        WorldRenderEvents.END_MAIN.register(context -> {
            Map<Integer, ChargeClient.Hold> holds = ChargeClient.holds();
            if (holds.isEmpty()) {
                return;
            }
            MultiBufferSource consumers = context.consumers();
            Minecraft mc = Minecraft.getInstance();
            if (consumers == null || mc.level == null || mc.gameRenderer == null) {
                return;
            }
            VoxelDraw.begin(mc.gameRenderer.getMainCamera().getPosition());
            float partial = mc.getDeltaTracker().getGameTimeDeltaPartialTick(false);
            double now = mc.level.getGameTime() + partial;

            List<Runnable> glows = new ArrayList<>();
            VertexConsumer solid = consumers.getBuffer(VoxelDraw.SOLID);
            for (Map.Entry<Integer, ChargeClient.Hold> entry : holds.entrySet()) {
                Entity entity = mc.level.getEntity(entry.getKey());
                ChargeSpec spec = ChargeRules.spec(entry.getValue().form());
                if (entity == null || spec == null || SkillIds.isThread(entry.getValue().form()) || SkillIds.isFlame(entry.getValue().form()) || SkillIds.isBreath(entry.getValue().form())) {
                    continue;
                }
                double held = Math.max(0.0D, now - entry.getValue().startTick());
                Vec3 at = feet(entity, partial);
                if (spec.charges() && entry.getValue().form() == DeadCalm.FORM && DeadCalm.definition() != null) {
                    double power = spec.power(held);
                    double radius = DeadCalm.radius(DeadCalm.definition(), power);
                    boolean full = power >= 1.0D;
                    calmRing(solid, at, radius, now, full);
                    if (full) {
                        glows.add(() -> calmGlow(consumers.getBuffer(VoxelDraw.GLOW), at, radius, now));
                    }
                } else {
                    breathRing(solid, at, held, now);
                }
            }
            if (!glows.isEmpty()) {
                for (Runnable glow : glows) {
                    glow.run();
                }
            }
        });
    }

    /** Dead Calm: outer ring at the hit radius, inner ring turning the other way. */
    private static void calmRing(VertexConsumer buf, Vec3 at, double radius, double now, boolean full) {
        int count = (int) Math.max(16, Math.min(56, Math.round(radius * 7.0D)));
        double spin = now * 0.015D;
        for (int i = 0; i < count; i++) {
            double a = i * TWO_PI / count + spin;
            double bob = Math.sin(now * 0.25D + i * 0.9D) * 0.035D;
            Vec3 p = at.add(Math.cos(a) * radius, 0.07D + bob, Math.sin(a) * radius);
            int color;
            if (full) {
                color = i % 3 == 0 ? VoxelDraw.WHITE : VoxelDraw.ICE;
            } else {
                color = i % 4 == 0 ? VoxelDraw.ICE : i % 2 == 0 ? VoxelDraw.CYAN : VoxelDraw.MID;
            }
            // Navy shadow cube under and outside: keeps the ring readable on snow and sand.
            Vec3 out = new Vec3(Math.cos(a), 0.0D, Math.sin(a));
            VoxelDraw.cube(buf, p.add(out.scale(0.05D)).add(0.0D, -0.05D, 0.0D), 0.21D, VoxelDraw.NAVY);
            VoxelDraw.cube(buf, p.add(0.0D, 0.03D, 0.0D), i % 4 == 0 ? 0.2D : 0.16D, color);
        }
        double inner = radius * 0.55D;
        int innerCount = Math.max(10, count / 2);
        for (int i = 0; i < innerCount; i++) {
            double a = i * TWO_PI / innerCount - spin * 1.6D;
            Vec3 p = at.add(Math.cos(a) * inner, 0.05D, Math.sin(a) * inner);
            VoxelDraw.cube(buf, p, 0.11D, i % 2 == 0 ? VoxelDraw.ROYAL : VoxelDraw.MID);
        }
    }

    private static void calmGlow(VertexConsumer buf, Vec3 at, double radius, double now) {
        int count = (int) Math.max(16, Math.min(56, Math.round(radius * 7.0D)));
        double spin = now * 0.015D;
        float pulse = 0.35F + 0.25F * (float) Math.sin(now * 0.6D);
        for (int i = 0; i < count; i += 2) {
            double a = i * TWO_PI / count + spin;
            Vec3 p = at.add(Math.cos(a) * radius, 0.1D, Math.sin(a) * radius);
            double h = 0.16D;
            VoxelDraw.box(buf, p, new Vec3(h, 0, 0), new Vec3(0, h, 0), new Vec3(0, 0, h), VoxelDraw.CYAN, pulse, true);
        }
    }

    /** Other forms: a small turning ring of water at the feet. */
    private static void breathRing(VertexConsumer buf, Vec3 at, double held, double now) {
        double grow = Math.min(1.0D, held / 4.0D);
        double radius = 0.75D * grow;
        if (radius < 0.05D) {
            return;
        }
        int count = 12;
        for (int i = 0; i < count; i++) {
            double a = i * TWO_PI / count + now * 0.06D;
            double bob = Math.sin(now * 0.3D + i) * 0.03D;
            Vec3 p = at.add(Math.cos(a) * radius, 0.06D + bob, Math.sin(a) * radius);
            VoxelDraw.cube(buf, p, i % 3 == 0 ? 0.12D : 0.09D, i % 3 == 0 ? VoxelDraw.ICE : VoxelDraw.CYAN);
        }
    }
}
