package com.kimetsu.eternalnight.client.vfx;

import com.kimetsu.eternalnight.ability.SkillIds;
import com.kimetsu.eternalnight.ability.breath.BreathData;
import com.kimetsu.eternalnight.ability.breath.BreathData.Spec;
import com.kimetsu.eternalnight.ability.breath.BreathData.Step;
import com.kimetsu.eternalnight.ability.breath.BreathElement;
import com.kimetsu.eternalnight.ability.breath.BreathGeometry;
import com.kimetsu.eternalnight.client.light.PowerColors;
import com.kimetsu.eternalnight.client.light.SkillLights;
import com.kimetsu.eternalnight.combat.ElementVfx;
import com.kimetsu.eternalnight.combat.FlameVfx;
import com.kimetsu.eternalnight.combat.HitShape;
import com.kimetsu.eternalnight.network.AbilityFxPayload;

import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/**
 * Client side of the twelve data-driven breathings: one {@link AbilityFxPayload}
 * per cast, the form's JSON steps drawn at the same ticks and with the same
 * geometry ({@link BreathGeometry}) the server hits with, so the hitbox is the
 * drawn stroke. Colours, accents and particles come from {@link ElementVfx}
 * (the Water/Flame layer stack, element palette). Steps re-read the caster.
 */
public final class BreathFx {

    private BreathFx() {
    }

    public static boolean handles(int form) {
        return SkillIds.isBreath(form) || SkillIds.isDemonBasic(form)
                || (form >= SkillIds.BREATH_BASE && form < SkillIds.MAX_ID && form % 100 == 90);
    }

    public static void handle(AbilityFxPayload payload, Vec3 dir) {
        Vec3 position = new Vec3(payload.x(), payload.y(), payload.z());
        ClientVfxSink sink = new ClientVfxSink(payload.seed());
        BreathElement el = BreathElement.ofSkill(payload.form());
        if (el == null) {
            return;
        }
        if (el.demon()) {
            // Combat mode: the demon's body weapon grows out (sickles, obi, fans ...).
            com.kimetsu.eternalnight.client.anim.DemonGearLayer.mark(payload.casterId(), el.art);
        }
        if (payload.form() % 100 == 90) {
            counterFx(sink, el, position, dir);
            return;
        }
        Spec spec = BreathData.get(payload.form());
        if (spec == null) {
            return;
        }
        int caster = payload.casterId();
        Vec3[] mark = {position};
        Lock lock = new Lock(caster, dir);
        // Anticipation: a few motes of the element where the caster gathers breath.
        ElementVfx.sparks(sink, el, position.add(0.0D, 1.1D, 0.0D), 3, 0.3D);
        if (spec.ultimate()) {
            ElementVfx.groundRing(sink, el, position, 1.6D);
            ElementVfx.motifs(sink, el, position.add(0.0D, 1.0D, 0.0D), 6, 0.7D);
        }
        for (Step step : spec.steps()) {
            Runnable draw = () -> draw(sink, el, spec, step, caster, position, dir, mark, lock);
            if (step.tick == 0) {
                draw.run();
            } else {
                AbilityFxClient.later(step.tick, draw);
            }
        }
    }

    /** The same lock-on the server takes at cast time, so strokes face the enemy they hit. */
    private static final class Lock {
        final LivingEntity focus;
        Vec3 aim;
        Vec3 dest;

        Lock(int casterId, Vec3 look) {
            Minecraft client = Minecraft.getInstance();
            LivingEntity found = null;
            Vec3 facing = look;
            if (client.level != null && client.level.getEntity(casterId) instanceof LivingEntity caster) {
                found = BreathGeometry.focus(client.level, caster, look);
                facing = BreathGeometry.aim(caster, found, look);
            }
            focus = found;
            aim = facing;
        }

        Vec3 facing(int casterId, Vec3 look) {
            Minecraft client = Minecraft.getInstance();
            if (focus == null || !focus.isAlive() || client.level == null
                    || !(client.level.getEntity(casterId) instanceof LivingEntity caster)) {
                return look;
            }
            aim = BreathGeometry.aim(caster, focus, aim);
            return aim;
        }
    }

    private static void draw(ClientVfxSink sink, BreathElement el, Spec spec, Step step, int caster, Vec3 start, Vec3 dir,
                             Vec3[] mark, Lock lock) {
        Vec3[] now = casterNow(caster, start, dir);
        Vec3 feet = now[0];
        Vec3 look = lock.facing(caster, now[1]);
        // Coloured light at each step, roughly where its shape lands (capsule end f1, sphere/zone f, sector half r).
        SkillLights.spawn(BreathGeometry.local(feet, look, Math.min(8.0D, step.d("f") + step.d("f1") + (step.kind == BreathData.SECTOR ? step.d("r") * 0.5D : 0.0D)), 0.0D, 1.0D),
                PowerColors.of(el.art), spec.ultimate() ? 11.0F : 7.5F, spec.ultimate() ? 1.7F : 1.2F, spec.ultimate() ? 28 : 16);
        if (step.i("grab") > 0) {
            grip(sink, el, step, lock, feet, look);
        }
        if (el.demon() && step.kind != BreathData.MOVE) {
            // Blood Demon Arts draw their own signature shapes (no sword strokes).
            // ... and move the demon's body weapon with the same beat (sickle spin, obi whip ...).
            com.kimetsu.eternalnight.client.anim.DemonGearLayer.strike(caster, el.art, step.kind, step.side,
                    step.kind == BreathData.SECTOR && step.d("ang") >= 300.0D);
            BdaFx.draw(sink, el, spec, step, step.i("mark") == 1 && lock.dest != null ? lock.dest : feet, look, mark[0],
                    lock.focus);
            return;
        }
        switch (step.kind) {
            case BreathData.MOVE -> move(sink, el, step, caster, feet, look, mark, lock);
            case BreathData.CAPSULE -> capsule(sink, el, spec, step,
                    step.i("mark") == 1 && lock.dest != null ? lock.dest : feet, look, mark);
            case BreathData.SECTOR -> sector(sink, el, spec, step, feet, look);
            case BreathData.SPHERE -> sphere(sink, el, step, feet, look);
            case BreathData.PROJECTILE -> projectile(sink, el, step, feet, look);
            case BreathData.ZONE -> zone(sink, el, step, feet, look);
            case BreathData.COUNTER, BreathData.GUARD -> stance(sink, el, step, feet, look);
            case BreathData.BUFF -> buff(sink, el, step, feet);
            default -> {
            }
        }
    }

    // ------------------------------------------------------------------ steps

    /** Coils of the element around the enemy while it is held. */
    private static void grip(ClientVfxSink sink, BreathElement el, Step step, Lock lock, Vec3 feet, Vec3 look) {
        Vec3 fallback = BreathGeometry.local(feet, look, step.d("gf"), 0.0D, step.d("gh"));
        for (int t = 2; t <= step.i("grab"); t += 4) {
            final int age = t;
            AbilityFxClient.later(t, () -> {
                Vec3 at = lock.focus != null && lock.focus.isAlive() ? lock.focus.position() : fallback;
                ElementVfx.stroke(sink, el, FlameVfx.circle(at.add(0.0D, 0.1D, 0.0D), 1.1D, age * 0.7D, Math.PI * 1.6D, 1, 1.4D),
                        0.4D, 7, false);
                ElementVfx.motifs(sink, el, at.add(0.0D, 1.0D, 0.0D), 2, 0.7D);
            });
        }
    }

    private static void move(ClientVfxSink sink, BreathElement el, Step step, int caster, Vec3 feet, Vec3 look, Vec3[] mark,
                             Lock lock) {
        mark[0] = feet;
        lock.dest = null;
        ElementVfx.bits(sink, el, feet.add(0.0D, 0.2D, 0.0D), 4, 0.3D);
        Vec3 aimed = BreathGeometry.yaw(look, step.d("yaw")).scale(step.d("dist"));
        if (step.i("home") == 1 && lock.focus != null && lock.focus.isAlive()) {
            lock.dest = BreathGeometry.homeDest(feet, lock.focus.position(), look, step.d("tf"), step.d("ts"));
            aimed = lock.dest.subtract(feet);
        }
        if (step.d("up") > 0.05D) {
            ElementVfx.groundRing(sink, el, feet, 1.8D);
            ElementVfx.stroke(sink, el, FlameVfx.circle(feet.add(0.0D, 0.1D, 0.0D), 1.0D, 0.0D, Math.PI * 3.0D, 1, 3.0D),
                    0.5D, 10, true);
        }
        if (aimed.length() < 0.6D) {
            return;
        }
        int ticks = Math.max(1, step.i("ticks"));
        Vec3 from = feet;
        Vec3 span = aimed;
        Vec3 planned = lock.dest;
        AbilityFxClient.later(ticks, () -> {
            Vec3 to = planned != null ? planned : casterNow(caster, from.add(span), look)[0];
            List<Vec3> trail = FlameVfx.line(from.add(0.0D, 1.0D, 0.0D), to.add(0.0D, 1.0D, 0.0D), 10);
            if (step.vis == BreathData.V_BOLT) {
                ElementVfx.stroke(sink, el, trail, 0.45D, 8, false);
            } else {
                ElementVfx.afterimage(sink, el, trail, 0.8D, 9);
            }
            ElementVfx.motifs(sink, el, to.add(0.0D, 1.0D, 0.0D), 2, 0.4D);
        });
    }

    private static void capsule(ClientVfxSink sink, BreathElement el, Spec spec, Step step, Vec3 feet, Vec3 look, Vec3[] mark) {
        Vec3 b = BreathGeometry.local(feet, look, step.d("f1"), step.d("s1"), step.d("h1"));
        boolean fromMark = step.i("mark") == 1 && mark[0] != null;
        Vec3 a = fromMark ? mark[0].add(0.0D, step.d("h0"), 0.0D)
                : BreathGeometry.local(feet, look, step.d("f0"), step.d("s0"), step.d("h0"));
        List<Vec3> path = BreathGeometry.curve(a, b, step.d("bend") * step.side, 12);
        double width = clamp(step.d("r") * 1.6D, 0.7D, 2.8D) * (spec.ultimate() ? 1.25D : 1.0D);
        switch (step.vis) {
            case BreathData.V_CLAW -> {
                Vec3 right = BreathGeometry.right(look);
                for (int k = -1; k <= 1; k++) {
                    Vec3 off = right.scale(k * 0.45D).add(0.0D, k * 0.12D, 0.0D);
                    ElementVfx.stroke(sink, el, shift(path, off), width * 0.55D, 10, k == 0);
                }
            }
            case BreathData.V_THRUST -> ElementVfx.stroke(sink, el, path, width * 0.8D, 9, true);
            default -> {
                if (fromMark && path.get(0).distanceTo(b) > 2.0D) {
                    // The dash line itself is the cut: body stroke along it.
                    ElementVfx.stroke(sink, el, path, width, 11, true);
                } else {
                    ElementVfx.stroke(sink, el, path, width, 12, true);
                }
            }
        }
        // End-of-line flourish: the cut the doc names (horizontal / vertical / rising / diagonal).
        Vec3 end = b;
        Vec3 dir = flat(b.subtract(a), look);
        switch (step.vis) {
            case BreathData.V_HCUT -> ElementVfx.stroke(sink, el,
                    FlameVfx.crescent(end.subtract(dir.scale(2.0D)), dir, 3.2D, 160.0D, step.side, 0.15D, -0.15D), width, 11, true);
            case BreathData.V_VCUT, BreathData.V_SLAM -> ElementVfx.stroke(sink, el,
                    FlameVfx.verticalArc(end.subtract(dir.scale(0.6D)), dir, 2.8D, 115.0D, -45.0D, 0.0D, 16), width, 11, true);
            case BreathData.V_RISE -> ElementVfx.stroke(sink, el,
                    FlameVfx.verticalArc(end.subtract(dir.scale(0.6D)), dir, 2.8D, -45.0D, 115.0D, 0.0D, 16), width, 11, true);
            case BreathData.V_DIAG, BreathData.V_XCUT -> ElementVfx.stroke(sink, el,
                    FlameVfx.verticalArc(end.subtract(dir.scale(0.6D)), dir, 2.8D, 115.0D, -55.0D, 35.0D * step.side, 16), width, 11, true);
            case BreathData.V_WAVE -> ElementVfx.groundRing(sink, el, end.subtract(0.0D, end.y - feet.y, 0.0D), 1.4D);
            default -> {
            }
        }
        if (step.hits()) {
            ElementVfx.sparks(sink, el, end, 5, 0.5D);
            ElementVfx.afterimage(sink, el, path, width * 1.6D, 14);
        }
        piece(sink, el, step, end, feet, look);
    }

    private static void sector(ClientVfxSink sink, BreathElement el, Spec spec, Step step, Vec3 feet, Vec3 look) {
        Vec3 dir = BreathGeometry.yaw(look, step.d("yaw"));
        double r = Math.max(1.0D, step.d("r"));
        double ang = Math.min(360.0D, step.d("ang"));
        double up = step.d("up");
        Vec3 center = feet.add(0.0D, up > 0.0D ? up : 1.1D, 0.0D);
        double width = clamp(r * 0.36D, 0.9D, 2.6D) * (spec.ultimate() ? 1.2D : 1.0D);
        piece(sink, el, step, feet.add(dir.scale(r * 0.6D)).add(0.0D, 1.0D, 0.0D), feet, look);
        double radius = r * 0.85D;
        if (step.vis == BreathData.V_SPIN || step.vis == BreathData.V_ORBIT || ang >= 359.0D) {
            double start = Math.atan2(dir.z, dir.x);
            ElementVfx.stroke(sink, el, FlameVfx.circle(center.add(0.0D, -0.2D, 0.0D), radius, start,
                    Math.PI * 2.1D, step.side, 0.4D), width, 12, true);
            ElementVfx.groundRing(sink, el, feet, radius);
            return;
        }
        switch (step.vis) {
            case BreathData.V_VCUT, BreathData.V_SLAM -> ElementVfx.stroke(sink, el,
                    FlameVfx.verticalArc(feet.add(0.0D, 0.9D, 0.0D), dir, radius * 0.8D, 120.0D, -30.0D, 0.0D, 16), width, 12, true);
            case BreathData.V_RISE -> ElementVfx.stroke(sink, el,
                    FlameVfx.verticalArc(feet.add(0.0D, 0.9D, 0.0D), dir, radius * 0.8D, -30.0D, 120.0D, 0.0D, 16), width, 12, true);
            case BreathData.V_DIAG, BreathData.V_XCUT -> {
                ElementVfx.stroke(sink, el, FlameVfx.verticalArc(feet.add(0.0D, 0.9D, 0.0D), dir, radius * 0.8D,
                        115.0D, -45.0D, 40.0D * step.side, 16), width, 12, true);
                if (step.vis == BreathData.V_XCUT) {
                    ElementVfx.stroke(sink, el, FlameVfx.verticalArc(feet.add(0.0D, 0.9D, 0.0D), dir, radius * 0.8D,
                            115.0D, -45.0D, -40.0D * step.side, 16), width, 12, false);
                }
            }
            case BreathData.V_CONE, BreathData.V_FAN -> {
                int lanes = step.vis == BreathData.V_CONE ? 5 : 3;
                for (int k = 0; k < lanes; k++) {
                    Vec3 d = BreathGeometry.yaw(dir, -ang * 0.5D + ang * k / (lanes - 1.0D));
                    ElementVfx.stroke(sink, el, FlameVfx.line(center.add(d.scale(0.6D)), center.add(d.scale(radius)), 8),
                            width * 0.6D, 10, k == lanes / 2);
                }
            }
            case BreathData.V_WAVE -> {
                ElementVfx.stroke(sink, el, FlameVfx.crescent(feet.add(0.0D, 0.35D, 0.0D), dir, radius, ang, step.side,
                        0.0D, 0.0D), width, 12, true);
                ElementVfx.groundRing(sink, el, feet.add(dir.scale(radius * 0.5D)), radius * 0.6D);
            }
            default -> ElementVfx.stroke(sink, el, FlameVfx.crescent(center, dir, radius, Math.max(40.0D, ang), step.side,
                    0.2D, -0.2D), width, 12, true);
        }
    }

    private static void sphere(ClientVfxSink sink, BreathElement el, Step step, Vec3 feet, Vec3 look) {
        Vec3 center = BreathGeometry.local(feet, look, step.d("f"), step.d("s"), step.d("up"));
        double r = Math.max(0.8D, step.d("r"));
        if (step.vis == BreathData.V_SLAM || step.vis == BreathData.V_VCUT) {
            ElementVfx.stroke(sink, el, FlameVfx.verticalArc(center.add(look.scale(-r * 0.4D)).add(0.0D, 0.8D, 0.0D), look,
                    Math.max(2.0D, r * 0.7D), 115.0D, -60.0D, 0.0D, 16), clamp(r * 0.35D, 0.9D, 2.4D), 13, true);
        }
        Vec3 ground = new Vec3(center.x, feet.y, center.z);
        piece(sink, el, step, center.add(0.0D, 0.8D, 0.0D), feet, look);
        ElementVfx.blast(sink, el, center.add(0.0D, 0.3D, 0.0D), r, Math.min(32, 10 + (int) (r * 4)));
        ElementVfx.groundRing(sink, el, ground, r * (step.vis == BreathData.V_CRACK ? 1.2D : 1.0D));
        if (step.d("ht") > 1.5D) {
            // A column (Stone / Sun pillars): a rising ring.
            ElementVfx.stroke(sink, el, FlameVfx.circle(ground.add(0.0D, 0.2D, 0.0D), r * 0.7D, 0.0D, Math.PI * 3.0D, 1,
                    step.d("ht")), 0.7D, 12, true);
        }
    }

    private static void projectile(ClientVfxSink sink, BreathElement el, Step step, Vec3 feet, Vec3 look) {
        int lanes = Math.max(1, step.i("lanes"));
        double range = step.d("range");
        double speed = step.d("speed");
        double drop = step.d("drop");
        double r = Math.max(0.3D, step.d("r"));
        int ticks = BreathGeometry.laneTicks(range, speed);
        Vec3 start = BreathGeometry.local(feet, look, step.d("f"), 0.0D, step.d("h"));
        Minecraft mc = Minecraft.getInstance();
        for (int laneIndex = 0; laneIndex < lanes; laneIndex++) {
            final int lane = laneIndex;
            Vec3 dir = BreathGeometry.laneDir(look, lane, lanes, step.d("width"), range);
            boolean[] stopped = {false};
            for (int t = 1; t <= ticks; t++) {
                final int tick = t;
                AbilityFxClient.later(t, () -> {
                    if (stopped[0] || mc.level == null) {
                        return;
                    }
                    Vec3 head = BreathGeometry.laneAt(start, dir, speed, drop, tick);
                    BlockPos pos = BlockPos.containing(head);
                    if (!mc.level.getBlockState(pos).getCollisionShape(mc.level, pos).isEmpty()) {
                        stopped[0] = true;
                        return;
                    }
                    Vec3 tail = BreathGeometry.laneAt(start, dir, speed, drop, Math.max(0.0D, tick - 1.6D));
                    if (lane == lanes / 2 && tick % 3 == 1) SkillLights.spawn(head, PowerColors.of(el.art), 6.0F, 1.1F, 10);
                    if (step.vis == BreathData.V_CRESCENT || step.vis == BreathData.V_HCUT) {
                        if (tick % 2 == 1) {
                            ElementVfx.stroke(sink, el, FlameVfx.crescent(head.subtract(dir.scale(r * 1.4D)), dir,
                                    r * 1.6D + 0.5D, 120.0D, 1, 0.0D, 0.0D), clamp(r * 1.2D, 0.6D, 1.8D), 6, tick == 1);
                        }
                    } else {
                        ElementVfx.stroke(sink, el, FlameVfx.line(tail, head, 4), clamp(r * 1.6D, 0.5D, 2.0D), 5, tick == 1);
                    }
                    if (tick == ticks) {
                        ElementVfx.sparks(sink, el, head, 4, 0.4D);
                        if (lane == lanes / 2) {
                            piece(sink, el, step, head, feet, look);
                        }
                    }
                });
            }
        }
    }

    private static void zone(ClientVfxSink sink, BreathElement el, Step step, Vec3 feet, Vec3 look) {
        Vec3 center = BreathGeometry.local(feet, look, step.d("f"), 0.0D, 0.0D);
        double r = Math.max(0.8D, step.d("r"));
        int dur = step.i("delay") > 0 ? step.i("delay") : Math.max(1, step.i("dur"));
        int pulses = step.i("pulses");
        int every = pulses > 0 ? Math.max(10, (dur / pulses) / 10 * 10) : 0;
        piece(sink, el, step, center.add(0.0D, 1.0D, 0.0D), feet, look);
        for (int t = 0; t < dur; t += 5) {
            final int age = t;
            Runnable draw = () -> {
                boolean pulse = every > 0 && step.i("delay") == 0 && age % every == 0 && age / every < pulses;
                if (pulse) {
                    ElementVfx.stroke(sink, el, FlameVfx.circle(center.add(0.0D, 0.4D, 0.0D), r * 0.9D,
                            age * 0.3D, Math.PI * 2.0D, 1, 0.6D), clamp(r * 0.25D, 0.5D, 1.2D), 10, true);
                } else if (age % 10 == 0) {
                    ElementVfx.groundRing(sink, el, center, r);
                }
                ElementVfx.motifs(sink, el, center.add(0.0D, 0.6D, 0.0D), 2, r * 0.6D);
            };
            if (t == 0) {
                draw.run();
            } else {
                AbilityFxClient.later(t, draw);
            }
        }
    }

    private static void stance(ClientVfxSink sink, BreathElement el, Step step, Vec3 feet, Vec3 look) {
        double arc = step.d("arc") <= 0.0D ? 140.0D : Math.min(360.0D, step.d("arc"));
        Vec3 chest = feet.add(0.0D, 1.1D, 0.0D);
        if (arc >= 359.0D) {
            ElementVfx.stroke(sink, el, FlameVfx.circle(feet.add(0.0D, 0.2D, 0.0D), 1.3D, 0.0D, Math.PI * 2.2D, 1, 1.4D),
                    0.5D, Math.max(8, Math.min(20, step.i("win"))), true);
        } else {
            ElementVfx.stroke(sink, el, FlameVfx.crescent(chest.subtract(look.scale(0.3D)), look, 1.2D, arc, 1, 0.3D, -0.3D),
                    0.55D, Math.max(8, Math.min(20, step.i("win"))), false);
        }
        ElementVfx.motifs(sink, el, chest, 3, 0.5D);
        if (step.kind == BreathData.COUNTER) {
            piece(sink, el, step, chest.add(look.scale(1.5D)), feet, look);
        }
    }

    private static void buff(ClientVfxSink sink, BreathElement el, Step step, Vec3 feet) {
        ElementVfx.groundRing(sink, el, feet, Math.max(1.2D, Math.min(4.0D, step.d("r") > 0.0D ? step.d("r") * 0.5D : 1.4D)));
        ElementVfx.stroke(sink, el, FlameVfx.circle(feet.add(0.0D, 0.1D, 0.0D), 0.9D, 0.0D, Math.PI * 3.0D, 1, 2.0D),
                0.45D, 14, true);
        ElementVfx.motifs(sink, el, feet.add(0.0D, 1.0D, 0.0D), 6, 0.6D);
        piece(sink, el, step, feet.add(0.0D, 1.0D, 0.0D), feet, feet.subtract(feet).add(1.0D, 0.0D, 0.0D));
    }

    /** Fired counter: a quick cut from the contact point toward the attacker. */
    private static void counterFx(ClientVfxSink sink, BreathElement el, Vec3 contact, Vec3 dir) {
        ElementVfx.stroke(sink, el, FlameVfx.crescent(contact.subtract(dir.scale(1.0D)), dir, 1.8D, 140.0D, 1, 0.25D, -0.25D),
                0.9D, 10, true);
        ElementVfx.contact(sink, el, contact);
    }

    // ------------------------------------------------------------------ helpers

    /** Signature set piece of the element on this step (tier from the JSON; 0 = none). */
    private static void piece(ClientVfxSink sink, BreathElement el, Step step, Vec3 at, Vec3 feet, Vec3 look) {
        int tier = step.i("tier");
        if (tier > 0) {
            BreathSetPieces.play(sink, el, tier, at, feet, look, step.index * 7919L + (long) (at.x * 13.0D));
        }
    }

    private static double clamp(double v, double lo, double hi) {
        return Math.max(lo, Math.min(hi, v));
    }

    private static Vec3 flat(Vec3 v, Vec3 fallback) {
        Vec3 f = new Vec3(v.x, 0.0D, v.z);
        return f.lengthSqr() < 1.0E-4D ? fallback : f.normalize();
    }

    private static List<Vec3> shift(List<Vec3> path, Vec3 off) {
        List<Vec3> out = new ArrayList<>(path.size());
        for (Vec3 p : path) {
            out.add(p.add(off));
        }
        return out;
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
