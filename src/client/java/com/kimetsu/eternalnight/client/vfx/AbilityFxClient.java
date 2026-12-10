package com.kimetsu.eternalnight.client.vfx;

import com.kimetsu.eternalnight.ability.SkillIds;
import com.kimetsu.eternalnight.ability.data.AbilityDefinition;
import com.kimetsu.eternalnight.ability.water.DeadCalm;
import com.kimetsu.eternalnight.ability.water.SurfaceSlash;
import com.kimetsu.eternalnight.ability.water.WaterForms;
import com.kimetsu.eternalnight.client.charge.ChargeClient;
import com.kimetsu.eternalnight.client.light.PowerColors;
import com.kimetsu.eternalnight.client.light.SkillLights;
import com.kimetsu.eternalnight.combat.HitShape;
import com.kimetsu.eternalnight.combat.WaterVfx;
import com.kimetsu.eternalnight.network.AbilityFxPayload;

import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/**
 * Client side of {@link AbilityFxPayload}: turns one event per cast into the
 * form's strokes (and, for forms 3, 6 and 10, the water dragon head).
 */
public final class AbilityFxClient {

    private record Step(long runAt, Runnable action) {
    }

    private static final List<Step> STEPS = new ArrayList<>();
    private static long ticks;

    private AbilityFxClient() {
    }

    public static void handle(AbilityFxPayload payload) {
        Vec3 position = new Vec3(payload.x(), payload.y(), payload.z());
        Vec3 look = new Vec3(payload.lookX(), 0.0D, payload.lookZ());
        if (look.lengthSqr() < 1.0E-6D) {
            return;
        }
        Vec3 dir = look.normalize();
        int casterId = payload.casterId();
        ClientVfxSink sink = new ClientVfxSink(payload.seed());
        ChargeClient.onCast(casterId);
        // Coloured light: a cast flash for every fx event, plus pulses that follow water / flame / thread casters.
        int glow = SkillIds.isThread(payload.form()) && payload.power() >= 10.0F ? PowerColors.of("blood_thread") : PowerColors.ofSkill(payload.form());
        SkillLights.spawn(position.add(0.0D, 1.2D, 0.0D).add(dir.scale(1.5D)), glow, 7.0F, 1.2F, 18);
        if (SkillIds.isWater(payload.form()) || SkillIds.isFlame(payload.form()) || SkillIds.isThread(payload.form())) {
            for (int k = 4; k <= 12; k += 4) later(k, () -> SkillLights.spawn(casterNow(casterId, position, dir)[0].add(0.0D, 1.2D, 0.0D), glow, 6.5F, 1.0F, 12));
        }

        if (BreathFx.handles(payload.form())) {
            BreathFx.handle(payload, dir);
            return;
        }
        if (FlameFx.handles(payload.form())) {
            FlameFx.handle(payload, dir);
            return;
        }
        switch (payload.form()) {
            case 1 -> surfaceSlash(sink, position, dir, casterId);
            case 3 -> flowingDance(sink, casterId, position, dir, payload.seed());
            case 6 -> whirlpool(sink, casterId, position, dir, payload.seed());
            case 10 -> constantFlux(sink, casterId, position, dir, payload.seed());
            case 101, 102, 103, 104, 105, 106, 107, 108, 109, 110, 111, 197, 198, 199, 200 -> ThreadFx.handle(payload, dir);
            case 11 -> {
                AbilityDefinition def = DeadCalm.definition();
                if (def != null) {
                    SkillLights.spawn(position.add(0.0D, 1.5D, 0.0D), glow, 12.0F, 1.8F, 30);
                    DeadCalm.drawRelease(def, sink, position, payload.power(), AbilityFxClient::later);
                }
            }
            default -> {
            }
        }
    }

    // ------------------------------------------------------------------ form 1

    private static void surfaceSlash(ClientVfxSink sink, Vec3 position, Vec3 dir, int casterId) {
        AbilityDefinition def = SurfaceSlash.definition();
        if (def == null) {
            return;
        }
        SurfaceSlash.drawCast(def, sink, position, dir);
        SurfaceSlash.drawLater(def, sink, position, dir,
                () -> casterNow(casterId, position, dir), AbilityFxClient::later);
        // Light rides the flying wave (same spacing as SurfaceSlash.waveCenter), every other step = every 4 ticks.
        double size = def.num("size"), near = def.num("wave.start_distance") * size, far = def.num("wave.range") * size;
        for (int i = 0, steps = def.ticks("wave.steps"); i < steps; i += 2) { double d = near + (far - near) * i / Math.max(1.0D, steps - 1.0D);
            later(def.ticks("wave.delay_ticks") + i * def.ticks("wave.interval_ticks"), () -> SkillLights.spawn(position.add(0.0D, 1.1D, 0.0D).add(dir.scale(d)), PowerColors.of("water"), 7.0F, 1.2F, 10)); }
    }

    // ------------------------------------------------------------------ form 3: dragon swims the last serpent

    private static void flowingDance(ClientVfxSink sink, int casterId, Vec3 position, Vec3 dir, long seed) {
        for (int step = 0; step < 3; step++) {
            final int index = step;
            later(index * 5, () -> {
                Vec3[] now = casterNow(casterId, position, dir);
                double length = (7.0D + index * 1.5D) * WaterForms.SIZE_DANCE;
                WaterVfx.flowingDanceStep(sink, now[0], now[1], index, length);
                SkillLights.spawn(now[0].add(now[1].scale(length * 0.5D)).add(0.0D, 1.0D, 0.0D), PowerColors.of("water"), 8.0F, 1.3F, 16);
                if (index == 2) {
                    List<Vec3> curve = WaterVfx.flowingDancePath(now[0], now[1], index, length, 32);
                    Vec3 end = curve.get(curve.size() - 1);
                    Vec3 out = now[1];
                    // Along the serpent in 5 ticks (ease out), then down into the ground ahead.
                    DragonHeadFx.spawn(t -> {
                        if (t <= 5.0D) {
                            double s = 1.0D - Math.pow(1.0D - Math.max(0.0D, t) / 5.0D, 2.0D);
                            return along(curve, s);
                        }
                        double after = t - 5.0D;
                        return end.add(out.scale(0.9D * after)).add(0.0D, -0.55D * after, 0.0D);
                    }, 0.7D, 10.0D, 5.0D, seed ^ 0x3L, 0.9D);
                }
            });
        }
    }

    // ------------------------------------------------------------------ form 6: dragon rises out of the whirlpool

    private static void whirlpool(ClientVfxSink sink, int casterId, Vec3 position, Vec3 dir, long seed) {
        int steps = 6;
        for (int tick = 0; tick < steps; tick++) {
            final int phase = tick;
            final boolean finale = tick == steps - 1;
            later(tick * 4, () -> {
                Vec3[] now = casterNow(casterId, position, dir);
                double radius = (finale ? 4.5D : 7.0D - phase * 0.5D) * WaterForms.SIZE_WHIRLPOOL;
                WaterVfx.whirlpoolStep(sink, now[0], radius, phase * 1.1D, finale);
                SkillLights.spawn(now[0].add(0.0D, 1.0D, 0.0D), PowerColors.of("water"), finale ? 11.0F : 8.0F, finale ? 1.6F : 1.1F, finale ? 24 : 12);
            });
        }
        // From t14 the dragon climbs out of the vortex centre, tops out with the
        // finale burst (t20), arcs over and bites into the ground ahead (t27).
        later(14, () -> {
            Vec3[] now = casterNow(casterId, position, dir);
            Vec3 center = now[0];
            Vec3 look = now[1];
            Vec3 bite = center.add(look.scale(3.6D)).add(0.0D, 0.6D, 0.0D);
            DragonHeadFx.spawn(t -> {
                if (t <= 8.0D) {
                    double s = Math.max(0.0D, t) / 8.0D;
                    double angle = s * Math.PI * 2.5D;
                    double r = 0.9D + 0.35D * Math.sin(s * Math.PI);
                    return center.add(Math.cos(angle) * r, -0.6D + s * 3.8D, Math.sin(angle) * r);
                }
                Vec3 top = center.add(Math.cos(Math.PI * 2.5D) * 0.9D, 3.2D, Math.sin(Math.PI * 2.5D) * 0.9D);
                if (t <= 13.0D) {
                    double v = (t - 8.0D) / 5.0D;
                    double e = v * v;
                    Vec3 mid = center.add(look.scale(1.8D)).add(0.0D, 4.4D, 0.0D);
                    return quad(top, mid, bite, e);
                }
                double after = t - 13.0D;
                return bite.add(look.scale(0.8D * after)).add(0.0D, -0.6D * after, 0.0D);
            }, 0.9D, 19.0D, 13.0D, seed ^ 0x6L, 1.1D);
            later(13, () -> WaterVfx.splashBurst(sink, new Vec3(bite.x, center.y + 0.3D, bite.z), 1.6D, 10));
        });
    }

    // ------------------------------------------------------------------ form 10: the dragon of Constant Flux

    private static void constantFlux(ClientVfxSink sink, int casterId, Vec3 position, Vec3 dir, long seed) {
        double size = WaterForms.SIZE_FLUX;
        // Ground ripple and a ghost ring on every coil hit (server hits at t0, 4 .. 20).
        for (int step = 0; step < 6; step++) {
            final int index = step;
            later(index * 4, () -> {
                Vec3[] now = casterNow(casterId, position, dir);
                double radius = (2.8D + index * 0.35D) * size;
                WaterVfx.ripple(sink, now[0], radius);
                SkillLights.spawn(now[0].add(0.0D, 1.0D + index * 0.45D, 0.0D), PowerColors.of("water"), 9.0F, 1.3F, 14);
                List<Vec3> ring = new ArrayList<>();
                for (int i = 0; i <= 16; i++) {
                    double a = (i / 16.0D) * Math.PI * 2.0D * 0.97D + index;
                    ring.add(now[0].add(Math.cos(a) * radius, 0.4D + index * 0.45D, Math.sin(a) * radius));
                }
                WaterVfx.afterimage(sink, ring, 0.8D, 10);
            });
        }

        // The dragon: coils up around the caster (t-2..24) climbing with every hit,
        // then dives along the facing (t24..26.5) and bites at the end of the server's dive line.
        double range = 11.0D * size;
        Vec3[] dive = new Vec3[2];
        DragonHeadFx.Path path = t -> {
            Vec3[] now = casterNow(casterId, position, dir);
            if (t <= 24.0D || dive[0] == null) {
                if (t >= 24.0D && dive[0] == null) {
                    dive[0] = now[0];
                    dive[1] = now[1];
                }
                return coil(now[0], now[1], Math.min(t, 24.0D), size);
            }
            Vec3 a = dive[0];
            Vec3 l = dive[1];
            Vec3 start = coil(a, l, 24.0D, size);
            Vec3 end = a.add(l.scale(range)).add(0.0D, 0.9D, 0.0D);
            if (t <= 26.5D) {
                double v = (t - 24.0D) / 2.5D;
                Vec3 mid = a.add(l.scale(range * 0.3D)).add(0.0D, 5.0D, 0.0D);
                return quad(start, mid, end, v * v * 0.6D + v * 0.4D);
            }
            double after = t - 26.5D;
            return end.add(l.scale(1.0D * after)).add(0.0D, -0.7D * after, 0.0D);
        };
        DragonHeadFx.spawn(path, 1.25D, 33.0D, 26.5D, seed ^ 0xAL, 1.5D);

        later(26, () -> {
            Vec3[] now = casterNow(casterId, position, dir);
            Vec3 a = dive[0] != null ? dive[0] : now[0];
            Vec3 l = dive[1] != null ? dive[1] : now[1];
            WaterVfx.waterfallImpact(sink, a.add(l.scale(range)), 2.5D);
            SkillLights.spawn(a.add(l.scale(range)).add(0.0D, 1.0D, 0.0D), PowerColors.of("water"), 13.0F, 2.0F, 30);
        });
    }

    /** Form 10 coil: once and a half around the caster, wider and higher with each hit. */
    private static Vec3 coil(Vec3 center, Vec3 look, double t, double size) {
        double u = Math.max(0.0D, Math.min(1.0D, (t + 2.0D) / 26.0D));
        Vec3 right = new Vec3(-look.z, 0.0D, look.x);
        double angle = -Math.PI * 0.5D + u * Math.PI * 2.0D * 1.5D;
        double r = (2.8D + 1.6D * u) * size;
        double h = -0.8D + u * 4.6D;
        return center.add(right.scale(Math.cos(angle) * r)).add(look.scale(Math.sin(angle) * r)).add(0.0D, h, 0.0D);
    }

    // ------------------------------------------------------------------ helpers

    private static Vec3 along(List<Vec3> curve, double s) {
        double f = Math.max(0.0D, Math.min(1.0D, s)) * (curve.size() - 1);
        int a = (int) Math.floor(f);
        int b = Math.min(curve.size() - 1, a + 1);
        return curve.get(a).add(curve.get(b).subtract(curve.get(a)).scale(f - a));
    }

    private static Vec3 quad(Vec3 a, Vec3 b, Vec3 c, double t) {
        double u = 1.0D - t;
        return a.scale(u * u).add(b.scale(2.0D * u * t)).add(c.scale(t * t));
    }

    private static Vec3[] casterNow(int casterId, Vec3 position, Vec3 look) {
        Minecraft client = Minecraft.getInstance();
        Entity entity = client.level == null ? null : client.level.getEntity(casterId);
        if (entity instanceof Player player && player.isAlive()) {
            return new Vec3[]{player.position(), HitShape.horizontalLook(player)};
        }
        return new Vec3[]{position, look};
    }

    /** Runs a step {@code delay} client ticks from now. */
    public static void later(int delay, Runnable step) {
        STEPS.add(new Step(ticks + Math.max(0, delay), step));
    }

    public static void tick(Minecraft client) {
        if (client.level == null || client.isPaused()) {
            return;
        }
        ticks++;
        DragonHeadFx.tick(client);
        ThreadFx.tick(client);
        FlameFx.tick(client);
        if (STEPS.isEmpty()) {
            return;
        }
        List<Step> due = new ArrayList<>();
        Iterator<Step> iterator = STEPS.iterator();
        while (iterator.hasNext()) {
            Step step = iterator.next();
            if (step.runAt() <= ticks) {
                iterator.remove();
                due.add(step);
            }
        }
        for (Step step : due) {
            step.action().run();
        }
    }

    public static void clear() {
        STEPS.clear();
        DragonHeadFx.clear();
        ThreadFx.clear();
    }
}
