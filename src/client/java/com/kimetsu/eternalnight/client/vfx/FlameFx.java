package com.kimetsu.eternalnight.client.vfx;

import com.kimetsu.eternalnight.ability.SkillIds;
import com.kimetsu.eternalnight.ability.data.AbilityDefinition;
import com.kimetsu.eternalnight.ability.flame.FlameData;
import com.kimetsu.eternalnight.ability.flame.FlameForms;
import com.kimetsu.eternalnight.charge.ChargeRules;
import com.kimetsu.eternalnight.charge.ChargeSpec;
import com.kimetsu.eternalnight.client.charge.ChargeClient;
import com.kimetsu.eternalnight.client.light.PowerColors;
import com.kimetsu.eternalnight.client.light.SkillLights;
import com.kimetsu.eternalnight.combat.FlameVfx;
import com.kimetsu.eternalnight.combat.HitShape;
import com.kimetsu.eternalnight.network.AbilityFxPayload;
import com.kimetsu.eternalnight.particle.ModParticles;

import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Client side of Flame Breathing: one {@link AbilityFxPayload} per cast turns
 * into the form's fire strokes, embers and (forms 5 and 9) the voxel tiger and
 * dragon heads. Timing mirrors {@code FlameForms} (same JSON, same geometry
 * helpers), so the fire lands where the server hits. Steps re-read the
 * caster's position and facing like the server does.
 *
 * <p>Six-phase grammar ({@code docs/art/VFX_EVENT_GRAMMAR.md}): anticipation
 * embers on cast or charge, cast/travel strokes, impact burst, linger embers;
 * cancel = steps stop when the caster is gone.</p>
 */
public final class FlameFx {

    private FlameFx() {
    }

    public static boolean handles(int form) {
        return SkillIds.isFlame(form) || form == FlameForms.FX_COUNTER;
    }

    public static void handle(AbilityFxPayload payload, Vec3 dir) {
        Vec3 position = new Vec3(payload.x(), payload.y(), payload.z());
        int caster = payload.casterId();
        ClientVfxSink sink = new ClientVfxSink(payload.seed());
        if (payload.form() == FlameForms.FX_COUNTER) {
            counter(sink, position, dir, payload.power());
            return;
        }
        AbilityDefinition def = FlameData.data(payload.form());
        if (def == null) {
            return;
        }
        switch (payload.form() - SkillIds.FLAME_BASE) {
            case 1 -> unknowingFire(def, sink, caster, position, dir);
            case 2 -> risingSun(def, sink, caster, position, dir);
            case 3 -> blazingUniverse(def, sink, caster, position, dir);
            case 4 -> undulation(def, sink, caster, position, dir);
            case 5 -> flameTiger(def, sink, caster, position, dir, payload.seed());
            case 6 -> cinderCrescent(def, sink, caster, position, dir);
            case 7 -> scorchingCross(def, sink, caster, position, dir);
            case 8 -> cyclone(def, sink, caster, position, dir);
            case 9 -> rengoku(def, sink, caster, position, dir, payload.power(), payload.seed());
            case 10 -> blazingStep(def, sink, caster, position, dir);
            case 11 -> searingParry(def, sink, caster, position, dir);
            default -> {
            }
        }
    }

    // ------------------------------------------------------------------ 1 Unknowing Fire

    private static void unknowingFire(AbilityDefinition def, ClientVfxSink sink, int caster, Vec3 start, Vec3 dir) {
        FlameVfx.embers(sink, start.add(0.0D, 0.3D, 0.0D), 5, 0.3D);
        later(def.ticks("slash.delay_ticks"), () -> {
            Vec3[] now = casterNow(caster, start, dir);
            Vec3 feet = now[0];
            Vec3 look = now[1];
            // Ghost of the dash at chest height, then the one horizontal cut.
            FlameVfx.afterimage(sink, FlameVfx.line(start.add(0.0D, 1.0D, 0.0D), feet.add(0.0D, 1.0D, 0.0D), 8), 0.9D, 10);
            List<Vec3> cut = FlameVfx.crescent(feet.add(0.0D, def.num("slash.height"), 0.0D), look,
                    def.num("slash.radius"), def.num("slash.span_deg"), 1, 0.25D, -0.15D);
            FlameVfx.stroke(sink, cut, def.num("slash.width"), 12, true);
            light(cut.get(cut.size() / 2), 8.0F, 1.4F, 14);
            FlameVfx.embers(sink, feet.add(look.scale(1.5D)).add(0.0D, 1.0D, 0.0D), 6, 0.8D);
        });
    }

    // ------------------------------------------------------------------ 2 Rising Scorching Sun

    private static void risingSun(AbilityDefinition def, ClientVfxSink sink, int caster, Vec3 start, Vec3 dir) {
        later(def.ticks("arc.delay_ticks"), () -> {
            Vec3[] now = casterNow(caster, start, dir);
            Vec3 center = FlameForms.chest(now[0], now[1], def.num("arc.forward"), def.num("arc.height"));
            List<Vec3> arc = FlameVfx.verticalArc(center, now[1], def.num("arc.radius"),
                    def.num("arc.from_deg"), def.num("arc.to_deg"), def.num("arc.roll_deg"), 18);
            FlameVfx.stroke(sink, arc, def.num("arc.width"), 13, true);
            light(center, 8.0F, 1.4F, 14);
            FlameVfx.sparks(sink, arc.get(arc.size() - 1), 6, 0.4D);
            FlameVfx.embers(sink, center.add(0.0D, 1.0D, 0.0D), 6, 0.8D);
        });
    }

    // ------------------------------------------------------------------ 3 Blazing Universe

    private static void blazingUniverse(AbilityDefinition def, ClientVfxSink sink, int caster, Vec3 start, Vec3 dir) {
        FlameVfx.embers(sink, start.add(0.0D, 1.6D, 0.0D), 6, 0.4D); // telegraph: heat over the raised blade
        later(def.ticks("arc.delay_ticks"), () -> {
            Vec3[] now = casterNow(caster, start, dir);
            Vec3 center = FlameForms.chest(now[0], now[1], def.num("arc.forward"), def.num("arc.height"));
            FlameVfx.stroke(sink, FlameVfx.verticalArc(center, now[1], def.num("arc.radius"),
                    def.num("arc.from_deg"), def.num("arc.to_deg"), def.num("arc.roll_deg"), 18), def.num("arc.width"), 12, true);
            light(center, 7.0F, 1.2F, 10);
        });
        later(def.ticks("impact.delay_ticks"), () -> {
            Vec3[] now = casterNow(caster, start, dir);
            Vec3 ground = now[0].add(now[1].scale(def.num("impact.distance")));
            FlameVfx.blast(sink, ground.add(0.0D, 0.2D, 0.0D), def.num("impact.radius"), 14);
            FlameVfx.groundRing(sink, ground, def.num("impact.radius") * 1.2D);
            light(ground.add(0.0D, 1.0D, 0.0D), 11.0F, 1.8F, 24);
        });
    }

    // ------------------------------------------------------------------ 4 Blooming Flame Undulation

    private static void undulation(AbilityDefinition def, ClientVfxSink sink, int caster, Vec3 start, Vec3 dir) {
        int count = def.ticks("wave.count");
        for (int k = 0; k < count; k++) {
            final int index = k;
            later(k * def.ticks("wave.interval_ticks"), () -> {
                Vec3[] now = casterNow(caster, start, dir);
                int side = index % 2 == 0 ? 1 : -1;
                double height = 0.6D + index * 0.55D;
                List<Vec3> wave = FlameVfx.crescent(now[0].add(0.0D, height, 0.0D), now[1], def.num("wave.radius"),
                        def.num("wave.span_deg"), side, 0.15D, -0.15D);
                FlameVfx.stroke(sink, wave, def.num("wave.width"), 10, index == count - 1);
                light(wave.get(wave.size() / 2), 7.0F, 1.2F, 10);
            });
        }
        FlameVfx.groundRing(sink, start, 1.6D);
    }

    // ------------------------------------------------------------------ 5 Flame Tiger

    private static void flameTiger(AbilityDefinition def, ClientVfxSink sink, int caster, Vec3 start, Vec3 dir, long seed) {
        int windup = def.ticks("windup_ticks");
        // Anticipation: embers gather around the blade.
        for (int k = 0; k < windup; k += 2) {
            later(k, () -> {
                Vec3[] now = casterNow(caster, start, dir);
                FlameVfx.embers(sink, now[0].add(0.0D, 1.3D, 0.0D).add(now[1].scale(0.6D)), 4, 0.5D);
            });
        }
        later(windup, () -> {
            Vec3[] now = casterNow(caster, start, dir);
            Vec3 feet = now[0];
            Vec3 look = now[1];
            Vec3 center = FlameForms.chest(feet, look, 0.6D, 1.2D);
            FlameVfx.stroke(sink, FlameVfx.verticalArc(center, look, 2.6D, 140.0D, -30.0D, 30.0D, 16), 1.5D, 11, true);
            light(center, 8.0F, 1.4F, 12);
            double travel = def.num("travel_ticks");
            DragonHeadFx.spawnFlame(DragonHeadFx.KIND_TIGER, t -> {
                if (t <= travel) {
                    return FlameForms.tigerAt(def, feet, look, t);
                }
                // After the bite it pushes on a little and sinks into the ground.
                double after = t - travel;
                return FlameForms.tigerAt(def, feet, look, travel).add(look.scale(0.7D * after)).add(0.0D, -0.4D * after, 0.0D);
            }, def.num("head.scale"), travel + 6.0D, travel, seed ^ 0x5L, def.num("trail.width"));
            later((int) travel, () -> {
                Vec3 end = FlameForms.tigerAt(def, feet, look, travel);
                FlameVfx.blast(sink, end, 1.8D, 12);
                light(end, 10.0F, 1.8F, 20);
            });
        });
    }

    // ------------------------------------------------------------------ 6 Cinder Crescent

    private static void cinderCrescent(AbilityDefinition def, ClientVfxSink sink, int caster, Vec3 start, Vec3 dir) {
        int first = def.ticks("sweep.delay_ticks");
        later(first, () -> {
            Vec3[] now = casterNow(caster, start, dir);
            FlameVfx.stroke(sink, FlameVfx.crescent(now[0].add(0.0D, def.num("sweep.height"), 0.0D), now[1],
                    def.num("sweep.radius"), def.num("sweep.span_deg"), -1, 0.1D, 0.0D), def.num("sweep.width"), 10, false);
            light(now[0].add(now[1].scale(1.5D)).add(0.0D, 1.0D, 0.0D), 7.0F, 1.2F, 10);
        });
        // The wave keeps the cast's line (like the server), it does not steer.
        int steps = def.ticks("wave.steps");
        for (int i = 0; i < steps; i++) {
            final int index = i;
            later(first + index * def.ticks("wave.interval_ticks"), () -> {
                Vec3 center = FlameForms.cinderWave(def, start, dir, index);
                double r = def.num("wave.radius");
                List<Vec3> wave = FlameVfx.crescent(center.subtract(dir.scale(r * 0.7D)), dir, r, 120.0D,
                        index % 2 == 0 ? 1 : -1, 0.0D, 0.0D);
                FlameVfx.stroke(sink, wave, def.num("wave.width"), 6, false);
                FlameVfx.embers(sink, center, 3, r * 0.4D);
                if (index % 2 == 0) light(center, 7.0F, 1.2F, 8); // wave steps every 2 ticks: light every 4
                if (index == steps - 1) {
                    FlameVfx.headFlare(sink, wave);
                }
            });
        }
    }

    // ------------------------------------------------------------------ 7 Scorching Cross

    private static void scorchingCross(AbilityDefinition def, ClientVfxSink sink, int caster, Vec3 start, Vec3 dir) {
        List<List<Vec3>> cuts = new ArrayList<>();
        for (int k = 1; k <= 2; k++) {
            final int index = k;
            later(def.ticks("cut" + k + ".tick"), () -> {
                Vec3[] now = casterNow(caster, start, dir);
                List<Vec3> cut = FlameForms.crossCut(def, now[0], now[1], index == 1 ? 1 : -1);
                cuts.add(cut);
                FlameVfx.stroke(sink, cut, def.num("cut" + index + ".width"), index == 1 ? 12 : 14, true);
                light(cut.get(cut.size() / 2), 8.0F, 1.4F, 12);
            });
        }
        later(def.ticks("cross.tick"), () -> {
            // The X burns on for a moment where both cuts crossed.
            for (List<Vec3> cut : cuts) {
                FlameVfx.afterimage(sink, cut, 1.6D, 12);
            }
            if (cuts.size() == 2) {
                Vec3 a = cuts.get(0).get(cuts.get(0).size() / 2);
                Vec3 b = cuts.get(1).get(cuts.get(1).size() / 2);
                FlameVfx.impact(sink, a.add(b).scale(0.5D));
                light(a.add(b).scale(0.5D), 10.0F, 1.8F, 18);
            }
        });
    }

    // ------------------------------------------------------------------ 8 Blazing Cyclone

    private static void cyclone(AbilityDefinition def, ClientVfxSink sink, int caster, Vec3 start, Vec3 dir) {
        int count = def.ticks("spin.count");
        for (int k = 0; k < count; k++) {
            final int index = k;
            later(k * def.ticks("spin.interval_ticks"), () -> {
                Vec3[] now = casterNow(caster, start, dir);
                double angle = Math.atan2(now[1].z, now[1].x) + Math.PI * 0.5D;
                Vec3 center = now[0].add(0.0D, def.num("spin.height0") + index * def.num("spin.height_step"), 0.0D);
                List<Vec3> ring = FlameVfx.circle(center, def.num("spin.radius") * (0.85D + 0.075D * index),
                        angle, Math.toRadians(def.num("spin.turn_deg")), -1, 0.3D);
                FlameVfx.stroke(sink, ring, def.num("spin.width"), 10, true);
                light(center, 8.0F, 1.3F, 10);
                if (index == count - 1) {
                    FlameVfx.groundRing(sink, now[0], def.num("spin.radius"));
                }
            });
        }
    }

    // ------------------------------------------------------------------ 9 Rengoku

    private static void rengoku(AbilityDefinition def, ClientVfxSink sink, int caster, Vec3 start, Vec3 dir,
                                float power, long seed) {
        double range = def.num("range");
        double strike = def.num("strike.tick");
        double scale = def.num("dragon.scale") * (0.85D + 0.25D * power);
        // Telegraph burst at the feet.
        FlameVfx.blast(sink, start.add(0.0D, 0.3D, 0.0D), 1.4D, 10);

        // The dragon rises behind the user, arcs over and runs the dash line, biting at its end.
        Vec3 behind = start.subtract(dir.scale(1.5D)).add(0.0D, 1.2D, 0.0D);
        Vec3 top = start.add(dir.scale(range * 0.35D)).add(0.0D, 3.6D, 0.0D);
        Vec3 end = start.add(dir.scale(range)).add(0.0D, 1.1D, 0.0D);
        DragonHeadFx.spawnFlame(DragonHeadFx.KIND_DRAGON, t -> {
            if (t <= strike) {
                double v = Math.max(0.0D, t) / strike;
                return quad(behind, top, end, v * v * 0.5D + v * 0.5D);
            }
            double after = t - strike;
            return end.add(dir.scale(0.9D * after)).add(0.0D, -0.6D * after, 0.0D);
        }, scale, strike + 8.0D, strike, seed ^ 0x9L, def.num("dragon.trail_width"));

        later((int) strike, () -> {
            Vec3[] now = casterNow(caster, start, dir);
            Vec3 a = start.add(0.0D, 1.0D, 0.0D);
            Vec3 b = now[0].add(now[1].scale(def.num("strike.reach"))).add(0.0D, 1.0D, 0.0D);
            // One straight, white-hot cut along the whole route, then the impact.
            FlameVfx.stroke(sink, FlameVfx.line(a, b, 14), 2.0D + power * 0.6D, 14, true);
            FlameVfx.afterimage(sink, FlameVfx.line(a.add(0.0D, -0.6D, 0.0D), b.add(0.0D, -0.6D, 0.0D), 10), 1.4D, 16);
            FlameVfx.blast(sink, b, 2.2D + power, 18);
            light(b, 13.0F, 2.0F, 30);
            FlameVfx.groundRing(sink, now[0].add(now[1].scale(def.num("strike.reach"))), 2.4D + power);
        });
    }

    // ------------------------------------------------------------------ 10 Blazing Step

    private static void blazingStep(AbilityDefinition def, ClientVfxSink sink, int caster, Vec3 start, Vec3 dir) {
        for (int k = 1; k <= def.ticks("hit.tick"); k++) {
            final int index = k;
            later(k, () -> {
                Vec3[] now = casterNow(caster, start, dir);
                FlameVfx.embers(sink, now[0].add(0.0D, 0.4D, 0.0D), 3, 0.25D);
                if (index == def.ticks("hit.tick")) {
                    FlameVfx.afterimage(sink, FlameVfx.line(start.add(0.0D, 0.9D, 0.0D), now[0].add(0.0D, 0.9D, 0.0D), 8), 1.0D, 9);
                    FlameVfx.stroke(sink, FlameVfx.line(start.add(0.0D, 0.25D, 0.0D), now[0].add(0.0D, 0.25D, 0.0D), 8), 0.6D, 8, false);
                    light(now[0].add(0.0D, 1.0D, 0.0D), 7.0F, 1.2F, 10);
                }
            });
        }
    }

    // ------------------------------------------------------------------ 11 Searing Parry

    private static void searingParry(AbilityDefinition def, ClientVfxSink sink, int caster, Vec3 start, Vec3 dir) {
        // The window: a short upright blade glint in front of the body.
        Vec3 center = FlameForms.chest(start, dir, 0.6D, 1.2D);
        FlameVfx.afterimage(sink, FlameVfx.verticalArc(center, dir, 0.9D, 60.0D, 120.0D, 0.0D, 8), 0.5D,
                def.ticks("window.ticks"));
        FlameVfx.sparks(sink, center, 3, 0.15D);
        light(center, 4.0F, 0.8F, def.ticks("window.ticks"));
    }

    /** A counter fired: contact sparks and the answering cut toward the attacker. */
    private static void counter(ClientVfxSink sink, Vec3 contact, Vec3 toward, float kind) {
        FlameVfx.contact(sink, contact);
        Vec3 feet = contact.add(0.0D, -1.2D, 0.0D).subtract(toward.scale(0.7D));
        boolean undulation = kind >= 2.0F;
        boolean perfect = kind >= 1.0F && !undulation;
        List<Vec3> cut = undulation
                ? FlameVfx.crescent(feet.add(0.0D, 1.0D, 0.0D), toward, 2.6D, 200.0D, 1, 0.4D, -0.2D)
                : FlameVfx.verticalArc(FlameForms.chest(feet, toward, 0.6D, 1.1D), toward, 2.2D, 130.0D, -30.0D, 35.0D, 14);
        FlameVfx.stroke(sink, cut, perfect ? 1.5D : 1.2D, 10, true);
        light(contact, perfect ? 9.0F : 7.0F, perfect ? 1.6F : 1.2F, 12);
        if (perfect) {
            FlameVfx.afterimage(sink, cut, 1.8D, 12);
        }
    }

    // ------------------------------------------------------------------ charge (Rengoku) and hold embers

    /** Every client tick: flame wraps a charging Rengoku; other flame holds glow faintly at the blade. */
    public static void tick(Minecraft mc) {
        if (mc.level == null || mc.isPaused()) {
            return;
        }
        long now = mc.level.getGameTime();
        ClientVfxSink sink = new ClientVfxSink(now);
        for (Map.Entry<Integer, ChargeClient.Hold> entry : ChargeClient.holds().entrySet()) {
            int form = entry.getValue().form();
            if (!SkillIds.isFlame(form)) {
                continue;
            }
            Entity entity = mc.level.getEntity(entry.getKey());
            if (entity == null) {
                continue;
            }
            double held = Math.max(0.0D, now - entry.getValue().startTick());
            Vec3 at = entity.position();
            ChargeSpec spec = ChargeRules.spec(form);
            if (form == FlameForms.RENGOKU && spec != null && spec.charges()) {
                double power = spec.power(held);
                if (now % 4 == 0) com.kimetsu.eternalnight.client.light.SkillLights.spawn(at.add(0.0D, 1.0D, 0.0D),
                        com.kimetsu.eternalnight.client.light.PowerColors.of("flame"), 5.0F + 4.0F * (float) power, 0.8F + 0.8F * (float) power, 8);
                // A spiral of fire climbs the body, wider and faster with the charge.
                if (now % 2 == 0) {
                    double r = 0.8D + 0.5D * power;
                    double a = held * (0.5D + 0.4D * power);
                    List<Vec3> coil = new ArrayList<>();
                    for (int i = 0; i <= 10; i++) {
                        double u = i / 10.0D;
                        coil.add(at.add(Math.cos(a + u * 4.0D) * r, 0.1D + u * (1.6D + power), Math.sin(a + u * 4.0D) * r));
                    }
                    FlameVfx.stroke(sink, coil, 0.35D + 0.35D * power, 6, false);
                }
                sink.particles(ModParticles.FLAME_EMBER, at.x, at.y + 0.5D, at.z, 2 + (int) (power * 3), 0.6D, 0.4D, 0.6D, 0.06D);
                if (power >= 1.0D && now % 6 == 0) {
                    FlameVfx.groundRing(sink, at, 1.8D);
                }
            } else if (now % 3 == 0) {
                double a = held * 0.9D;
                Vec3 p = at.add(Math.cos(a) * 0.6D, 0.3D + (held % 12) * 0.12D, Math.sin(a) * 0.6D);
                sink.particles(ModParticles.FLAME_EMBER, p.x, p.y, p.z, 1, 0.04D, 0.04D, 0.04D, 0.0D);
            }
        }
    }

    // ------------------------------------------------------------------ helpers

    private static void light(Vec3 at, float radius, float intensity, int ticks) {
        SkillLights.spawn(at, PowerColors.of("flame"), radius, intensity, ticks);
    }

    private static void later(int delay, Runnable step) {
        AbilityFxClient.later(delay, step);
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
}
