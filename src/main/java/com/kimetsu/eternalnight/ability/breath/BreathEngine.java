package com.kimetsu.eternalnight.ability.breath;

import com.kimetsu.eternalnight.ability.AbilityScheduler;
import com.kimetsu.eternalnight.ability.breath.BreathData.Spec;
import com.kimetsu.eternalnight.ability.breath.BreathData.Step;
import com.kimetsu.eternalnight.combat.DamagePipeline;
import com.kimetsu.eternalnight.combat.ElementVfx;
import com.kimetsu.eternalnight.combat.HitShape;
import com.kimetsu.eternalnight.combat.ServerVfxSink;
import com.kimetsu.eternalnight.combat.VfxSink;
import com.kimetsu.eternalnight.combat.WaterVfx;
import com.kimetsu.eternalnight.network.AbilityFxPayload;
import com.kimetsu.eternalnight.pvp.ActionServer;
import com.kimetsu.eternalnight.sound.KimetsuSounds;

import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Runs a data-driven breath form on the server: every step at its tick, hitboxes
 * from {@link BreathGeometry}, every hit through {@link DamagePipeline#breathing}.
 *
 * <p>Per cast: at most {@code max_targets} different targets and at most
 * {@code max_hits} hits on one target, whatever the number of strokes (VFX count
 * is not hit count). Later steps go through {@link ActionServer#guardStep}, so a
 * stagger cuts the rest of the form. Steps re-read the caster's position and
 * facing when they run. One {@link AbilityFxPayload} per cast; the client draws
 * the strokes itself.</p>
 */
public final class BreathEngine {

    private static final double FX_SEND_DISTANCE_SQR = 96.0D * 96.0D;

    private BreathEngine() {
    }

    /** Per-cast state. */
    static final class Cast {
        final Spec spec;
        final Map<UUID, Integer> hits = new HashMap<>();
        Vec3 mark;
        /** Locked enemy of this cast (may be null), last facing toward it, and the end of the last homing dash. */
        LivingEntity focus;
        Vec3 aim;
        Vec3 dest;
        int moveSerial;
        /** Enemies carried along with the caster: id to the tick the grip ends. */
        final Map<UUID, Long> held = new HashMap<>();

        Cast(Spec spec) {
            this.spec = spec;
        }

        boolean allow(LivingEntity target) {
            Integer count = hits.get(target.getUUID());
            if (count == null) {
                return hits.size() < spec.maxTargets();
            }
            return count < spec.maxHits();
        }

        void count(LivingEntity target) {
            hits.merge(target.getUUID(), 1, Integer::sum);
        }
    }

    public static void cast(ServerLevel level, ServerPlayer player, Spec spec, float power) {
        Cast cast = new Cast(spec);
        cast.mark = player.position();
        cast.aim = HitShape.horizontalLook(player);
        cast.focus = BreathGeometry.focus(level, player, cast.aim);
        cast.aim = BreathGeometry.aim(player, cast.focus, cast.aim);
        sendEvent(level, spec.id(), player.getId(), player.position(), HitShape.horizontalLook(player), power);
        if (KimetsuSounds.form(spec.id()) == null) {
            // Blood Demon Arts and basics; a breathing form's signature already carries its cast.
            KimetsuSounds.play(level, player, spec.element().cast, 0.9F, 1.0F);
        }
        for (Step step : spec.steps()) {
            if (step.tick == 0) {
                run(level, player, cast, step);
            } else {
                later(level, player, step.tick, () -> run(level, player, cast, step));
            }
        }
    }

    static void later(ServerLevel level, ServerPlayer player, int delay, Runnable step) {
        Runnable guarded = ActionServer.guardStep(player, step);
        AbilityScheduler.schedule(level.getServer(), Math.max(1, delay), () -> {
            if (player.isAlive() && !player.isRemoved() && player.level() == level) {
                guarded.run();
            }
        });
    }

    private static void run(ServerLevel level, ServerPlayer player, Cast cast, Step step) {
        if (step.i("tier") >= 3 && !(step.kind == BreathData.SPHERE && step.i("delay") > 0)) {
            KimetsuSounds.play(level, player, cast.spec.element().finisher, 1.0F, 1.0F);
        }
        switch (step.kind) {
            case BreathData.MOVE -> move(level, player, cast, step);
            case BreathData.CAPSULE -> capsule(level, player, cast, step);
            case BreathData.SECTOR -> sector(level, player, cast, step);
            case BreathData.SPHERE -> sphere(level, player, cast, step);
            case BreathData.PROJECTILE -> projectile(level, player, cast, step);
            case BreathData.ZONE -> zone(level, player, cast, step);
            case BreathData.COUNTER -> BreathGuard.counter(player, cast.spec, step, level.getGameTime());
            case BreathData.GUARD -> BreathGuard.guard(player, cast.spec, step, level.getGameTime());
            case BreathData.BUFF -> buff(level, player, step);
            default -> {
            }
        }
    }

    // ------------------------------------------------------------------ steps

    private static Vec3 facing(ServerPlayer player, Cast cast) {
        if (cast.focus == null || !cast.focus.isAlive()) {
            return HitShape.horizontalLook(player);
        }
        cast.aim = BreathGeometry.aim(player, cast.focus, cast.aim);
        return cast.aim;
    }

    private static void move(ServerLevel level, ServerPlayer player, Cast cast, Step step) {
        Vec3 from = player.position();
        cast.mark = from;
        Vec3 look = facing(player, cast);
        Vec3 dir = BreathGeometry.yaw(look, step.d("yaw"));
        double dist = step.d("dist");
        cast.dest = null;
        if (step.i("home") == 1 && cast.focus != null && cast.focus.isAlive()) {
            Vec3 dest = BreathGeometry.homeDest(from, cast.focus.position(), look, step.d("tf"), step.d("ts"));
            Vec3 d = new Vec3(dest.x - from.x, 0.0D, dest.z - from.z);
            dist = d.length();
            dir = dist < 1.0E-3D ? dir : d.normalize();
            cast.dest = dest;
        }
        if (step.i("tp") == 1) {
            // Spatial door: step through, no travel.
            BloodArtHits.warp(level, player, from, from.add(dir.scale(dist)), step.i("iframe"));
            return;
        }
        // Velocity packets clamp near 3.9 blocks per tick: long dashes take more ticks.
        int ticks = Math.max(Math.max(1, step.i("ticks")), (int) Math.ceil(dist / 3.5D));
        int hang = step.i("hang");
        double speed = dist / ticks;
        double up = step.d("up");
        int serial = ++cast.moveSerial;
        if (step.i("iframe") > 0) {
            BreathGuard.evade(player, level.getGameTime() + step.i("iframe"));
        }
        if (dist > 0.6D) {
            KimetsuSounds.play(level, player, cast.spec.element().move, 0.8F, 1.0F);
        }
        final Vec3 way = dir;
        for (int t = 0; t < ticks; t++) {
            final boolean first = t == 0;
            Runnable push = () -> {
                Vec3 v = player.getDeltaMovement();
                double y = up != 0.0D ? up : Math.min(v.y, first ? 0.0D : v.y);
                player.setDeltaMovement(way.x * speed, y, way.z * speed);
                player.hurtMarked = true;
            };
            if (t == 0) {
                push.run();
            } else {
                later(level, player, t, push);
            }
        }
        // Stop the slide at the end of the dash.
        later(level, player, ticks, () -> {
            Vec3 v = player.getDeltaMovement();
            player.setDeltaMovement(v.x * 0.2D, hang > 0 ? 0.04D : v.y, v.z * 0.2D);
            player.hurtMarked = true;
        });
        // Stay in the air while the aerial cuts run (a newer move ends the hover).
        for (int t = 1; t <= hang; t++) {
            later(level, player, ticks + t, () -> {
                if (cast.moveSerial == serial) {
                    Vec3 v = player.getDeltaMovement();
                    player.setDeltaMovement(v.x * 0.5D, 0.04D, v.z * 0.5D);
                    player.hurtMarked = true;
                }
            });
        }
        if (up != 0.0D || hang > 0) {
            softLanding(level, player, ticks + hang + 40);
        }
    }

    /** No fall damage from a form's own leap. */
    private static void softLanding(ServerLevel level, LivingEntity entity, int ticks) {
        entity.fallDistance = 0.0D;
        for (int t = 1; t <= ticks; t++) {
            AbilityScheduler.schedule(level.getServer(), t, () -> entity.fallDistance = 0.0D);
        }
    }

    // ------------------------------------------------------------------ grip

    /** Locks the caught enemies to a point in front of the caster, so aerial cuts keep connecting. */
    private static void grab(ServerLevel level, ServerPlayer player, Cast cast, Step step, List<LivingEntity> found) {
        int dur = step.i("grab");
        double gf = step.d("gf");
        double gh = step.d("gh");
        for (LivingEntity target : found) {
            if (cast.held.size() >= cast.spec.maxTargets() || target.getBbHeight() > 3.6F || cast.held.containsKey(target.getUUID())) {
                continue;
            }
            long until = level.getGameTime() + dur;
            cast.held.put(target.getUUID(), until);
            for (int t = 1; t <= dur; t++) {
                AbilityScheduler.schedule(level.getServer(), t, () -> {
                    Long end = cast.held.get(target.getUUID());
                    if (end == null || end != until || !target.isAlive() || !player.isAlive() || player.isRemoved()
                            || target.level() != player.level()) {
                        return;
                    }
                    Vec3 anchor = BreathGeometry.local(player.position(), facing(player, cast), gf, 0.0D, gh);
                    Vec3 pull = anchor.subtract(target.position()).scale(0.55D);
                    if (pull.length() > 1.8D) {
                        pull = pull.normalize().scale(1.8D);
                    }
                    target.setDeltaMovement(pull.x, pull.y + 0.08D, pull.z);
                    target.hurtMarked = true;
                    target.fallDistance = 0.0D;
                });
            }
            softLanding(level, target, dur + 30);
        }
    }

    /** Lets go of every held enemy; {@code spike} drives them down. */
    private static void release(ServerLevel level, Cast cast, double spike) {
        for (UUID id : cast.held.keySet()) {
            if (level.getEntity(id) instanceof LivingEntity target && target.isAlive()) {
                Vec3 v = target.getDeltaMovement();
                target.setDeltaMovement(v.x * 0.2D, -spike, v.z * 0.2D);
                target.hurtMarked = true;
                softLanding(level, target, 30);
            }
        }
        cast.held.clear();
    }

    /** Hits (and grips) what a stroke found; coefficient 0 strokes only grip. */
    private static void resolve(ServerLevel level, ServerPlayer player, Cast cast, Step step, List<LivingEntity> found,
                                Vec3 push, Vec3 center) {
        // A catch always takes the locked enemy: the caster's own dash may not have arrived here yet.
        LivingEntity locked = cast.focus;
        if (step.i("grab") > 0 && locked != null && locked.isAlive() && !found.contains(locked)
                && locked.distanceTo(player) <= Math.max(10.0D, step.d("gf") + 6.0D)
                && HitShape.isValidTarget(player, locked)) {
            found.add(0, locked);
        }
        if (step.hits()) {
            if (center != null) {
                hitAllFrom(level, player, cast, step, found, center);
            } else {
                hitAll(level, player, cast, step, found, push);
            }
        }
        if (step.i("grab") > 0) {
            grab(level, player, cast, step, found);
        }
        if (step.d("spike") > 0.0D) {
            AbilityScheduler.schedule(level.getServer(), 1, () -> release(level, cast, step.d("spike")));
        }
    }

    private static boolean idle(Step step) {
        return !step.hits() && step.i("grab") <= 0 && step.d("spike") <= 0.0D;
    }

    private static void capsule(ServerLevel level, ServerPlayer player, Cast cast, Step step) {
        Vec3 look = facing(player, cast);
        // After a homing dash the line runs to where the dash was aimed, whatever the client has reported yet.
        Vec3 feet = step.i("mark") == 1 && cast.dest != null ? cast.dest : player.position();
        Vec3 b = BreathGeometry.local(feet, look, step.d("f1"), step.d("s1"), step.d("h1"));
        Vec3 a = step.i("mark") == 1 && cast.mark != null
                ? cast.mark.add(0.0D, step.d("h0"), 0.0D)
                : BreathGeometry.local(feet, look, step.d("f0"), step.d("s0"), step.d("h0"));
        List<Vec3> path = BreathGeometry.curve(a, b, step.d("bend") * step.side, 12);
        slashSound(level, player, cast, step);
        if (idle(step)) {
            return;
        }
        double r = step.d("r");
        AABB box = new AABB(a, b).inflate(r + 1.5D + Math.abs(step.d("bend")));
        List<LivingEntity> found = new ArrayList<>();
        for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, box)) {
            if (HitShape.isValidTarget(player, target)
                    && BreathGeometry.toPath(middle(target), path) <= r + target.getBbWidth() * 0.5D + 0.3D) {
                found.add(target);
            }
        }
        found.sort(Comparator.comparingDouble(t -> t.distanceToSqr(a)));
        Vec3 push = b.subtract(a);
        push = new Vec3(push.x, 0.0D, push.z);
        push = push.lengthSqr() < 1.0E-4D ? look : push.normalize();
        resolve(level, player, cast, step, found, push, null);
    }

    private static void sector(ServerLevel level, ServerPlayer player, Cast cast, Step step) {
        slashSound(level, player, cast, step);
        if (idle(step)) {
            return;
        }
        Vec3 feet = player.position();
        Vec3 look = BreathGeometry.yaw(facing(player, cast), step.d("yaw"));
        double radius = step.d("r");
        double cos = Math.cos(Math.toRadians(Math.min(360.0D, step.d("ang")) * 0.5D));
        double vertical = Math.max(1.0D, step.d("h"));
        double up = step.d("up");
        List<LivingEntity> found = new ArrayList<>();
        for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class,
                player.getBoundingBox().inflate(radius + 1.0D, vertical + 1.0D, radius + 1.0D))) {
            if (!HitShape.isValidTarget(player, target)) {
                continue;
            }
            Vec3 off = middle(target).subtract(feet.add(0.0D, up, 0.0D));
            if (Math.abs(off.y) > vertical + target.getBbHeight() * 0.5D) {
                continue;
            }
            Vec3 flat = new Vec3(off.x, 0.0D, off.z);
            double distance = flat.length();
            if (distance > radius + target.getBbWidth() * 0.5D) {
                continue;
            }
            if (distance < 0.6D || step.d("ang") >= 359.0D || flat.normalize().dot(look) >= cos) {
                found.add(target);
            }
        }
        found.sort(Comparator.comparingDouble(t -> t.distanceToSqr(player)));
        resolve(level, player, cast, step, found, null, null);
    }

    private static void sphere(ServerLevel level, ServerPlayer player, Cast cast, Step step) {
        Vec3 feet = player.position();
        Vec3 look = facing(player, cast);
        Vec3 center = BreathGeometry.local(feet, look, step.d("f"), step.d("s"), step.d("up"));
        KimetsuSounds.at(level, center, cast.spec.element().impact, 0.9F, 0.9F);
        shake(level, player, step);
        if (idle(step)) {
            return;
        }
        double r = step.d("r");
        double ht = step.d("ht");
        List<LivingEntity> found = new ArrayList<>();
        for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, new AABB(center, center).inflate(r + 1.0D,
                Math.max(r, ht) + 1.5D, r + 1.0D))) {
            if (!HitShape.isValidTarget(player, target)) {
                continue;
            }
            Vec3 m = middle(target);
            boolean inside = ht > 0.0D
                    ? Math.abs(target.getY() - center.y) <= ht + 0.6D
                    && Math.hypot(m.x - center.x, m.z - center.z) <= r + target.getBbWidth() * 0.5D
                    : m.distanceTo(center) <= r + target.getBbWidth() * 0.5D;
            if (inside) {
                found.add(target);
            }
        }
        found.sort(Comparator.comparingDouble(t -> t.distanceToSqr(center)));
        resolve(level, player, cast, step, found, null, center);
    }

    private static void projectile(ServerLevel level, ServerPlayer player, Cast cast, Step step) {
        Vec3 feet = player.position();
        Vec3 look = facing(player, cast);
        int lanes = Math.max(1, step.i("lanes"));
        double range = step.d("range");
        double speed = step.d("speed");
        int ticks = BreathGeometry.laneTicks(range, speed);
        Vec3 start = BreathGeometry.local(feet, look, step.d("f"), 0.0D, step.d("h"));
        slashSound(level, player, cast, step);
        if (!step.hits()) {
            return;
        }
        for (int lane = 0; lane < lanes; lane++) {
            Vec3 dir = BreathGeometry.laneDir(look, lane, lanes, step.d("width"), range);
            Set<UUID> struck = new HashSet<>();
            boolean[] stopped = {false};
            for (int t = 1; t <= ticks; t++) {
                final int tick = t;
                // Projectiles fly on after the caster is staggered: plain scheduler.
                AbilityScheduler.schedule(level.getServer(), t, () -> {
                    if (stopped[0] || player.isRemoved()) {
                        return;
                    }
                    Vec3 from = BreathGeometry.laneAt(start, dir, speed, step.d("drop"), tick - 1);
                    Vec3 to = BreathGeometry.laneAt(start, dir, speed, step.d("drop"), tick);
                    BlockPos pos = BlockPos.containing(to);
                    if (!level.getBlockState(pos).getCollisionShape(level, pos).isEmpty()) {
                        stopped[0] = true;
                        ElementVfx.impact(new ServerVfxSink(level), cast.spec.element(), from);
                        return;
                    }
                    double r = step.d("r");
                    List<LivingEntity> found = new ArrayList<>();
                    for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, new AABB(from, to).inflate(r + 1.0D))) {
                        if (HitShape.isValidTarget(player, target) && !struck.contains(target.getUUID())
                                && BreathGeometry.toSegment(middle(target), from, to) <= r + target.getBbWidth() * 0.5D + 0.2D) {
                            found.add(target);
                        }
                    }
                    for (LivingEntity target : found) {
                        if (cast.allow(target)) {
                            struck.add(target.getUUID());
                            hit(level, player, cast, step, target, dir.scale(step.d("knock") + 0.1D));
                        }
                    }
                });
            }
        }
    }

    private static void zone(ServerLevel level, ServerPlayer player, Cast cast, Step step) {
        Vec3 look = facing(player, cast);
        Vec3 center = BreathGeometry.local(player.position(), look, step.d("f"), 0.0D, 0.0D);
        int dur = Math.max(1, step.i("dur"));
        int pulses = step.i("pulses");
        double r = step.d("r");
        double ht = Math.max(1.0D, step.d("ht"));
        BreathElement el = cast.spec.element();
        if (step.i("delay") > 0) {
            // Mine: arms, then bursts at the delay or as soon as a target walks in.
            boolean[] done = {false};
            for (int t = 1; t <= step.i("delay"); t++) {
                final boolean last = t == step.i("delay");
                AbilityScheduler.schedule(level.getServer(), t, () -> {
                    if (done[0] || player.isRemoved()) {
                        return;
                    }
                    List<LivingEntity> inside = inZone(level, player, center, r, ht);
                    if (last || (step.i("trigger") == 1 && !inside.isEmpty())) {
                        done[0] = true;
                        KimetsuSounds.at(level, center, step.i("tier") >= 3 ? el.finisher : el.impact, 1.0F, 1.0F);
                        ElementVfx.blast(new ServerVfxSink(level), el, center.add(0.0D, 0.4D, 0.0D), r, 24);
                        hitAllFrom(level, player, cast, step, inside, center);
                    }
                });
            }
            return;
        }
        for (int t = 0; t < dur; t += 10) {
            final int age = t;
            AbilityScheduler.schedule(level.getServer(), Math.max(1, t), () -> {
                if (player.isRemoved()) {
                    return;
                }
                List<LivingEntity> inside = inZone(level, player, center, r, ht);
                boolean pulse = pulses > 0 && step.hits() && isPulse(age, dur, pulses);
                if (pulse) {
                    KimetsuSounds.at(level, center, el.slash, 0.7F, 1.0F);
                    hitAllFrom(level, player, cast, step, inside, center);
                } else if (step.i("eff") > 0) {
                    for (LivingEntity target : inside) {
                        applyEffect(target, step);
                    }
                }
            });
        }
    }

    private static boolean isPulse(int age, int dur, int pulses) {
        int every = Math.max(10, (dur / pulses) / 10 * 10);
        return age % every == 0 && age / every < pulses;
    }

    private static List<LivingEntity> inZone(ServerLevel level, ServerPlayer player, Vec3 center, double r, double ht) {
        List<LivingEntity> out = new ArrayList<>();
        for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, new AABB(center, center).inflate(r + 0.5D, ht + 1.0D, r + 0.5D))) {
            if (HitShape.isValidTarget(player, target) && Math.hypot(target.getX() - center.x, target.getZ() - center.z) <= r
                    && target.getY() >= center.y - 1.0D && target.getY() <= center.y + ht) {
                out.add(target);
            }
        }
        return out;
    }

    private static void buff(ServerLevel level, ServerPlayer player, Step step) {
        if (step.i("eff") > 0) {
            applyEffect(player, step);
            int allies = step.i("allies");
            if (allies > 0) {
                int given = 0;
                for (ServerPlayer other : level.players()) {
                    if (other != player && given < allies && other.distanceTo(player) <= step.d("r")) {
                        applyEffect(other, step);
                        given++;
                    }
                }
            }
        }
        double reveal = step.d("reveal");
        if (reveal > 0.0D) {
            for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(reveal))) {
                if (target != player && target.distanceTo(player) <= reveal) {
                    target.addEffect(new MobEffectInstance(MobEffects.GLOWING, Math.max(40, step.i("eff_ticks")), 0, false, false));
                }
            }
        }
    }

    // ------------------------------------------------------------------ hits

    private static void hitAll(ServerLevel level, ServerPlayer player, Cast cast, Step step, List<LivingEntity> found, Vec3 push) {
        boolean any = false;
        for (LivingEntity target : found) {
            if (!cast.allow(target)) {
                continue;
            }
            Vec3 dir = push != null ? push : away(player.position(), target);
            hit(level, player, cast, step, target, dir.scale(step.d("knock")));
            any = true;
        }
        if (any) {
            KimetsuSounds.play(level, player, cast.spec.element().impact, 0.85F, 1.0F);
            shake(level, player, step);
        }
    }

    private static void hitAllFrom(ServerLevel level, ServerPlayer player, Cast cast, Step step, List<LivingEntity> found, Vec3 center) {
        for (LivingEntity target : found) {
            if (cast.allow(target)) {
                hit(level, player, cast, step, target, away(center, target).scale(step.d("knock") + 0.15D));
            }
        }
    }

    /** One validated hit: damage pipeline, knockback, status, element impact. */
    static void hit(ServerLevel level, ServerPlayer player, Cast cast, Step step, LivingEntity target, Vec3 knock) {
        cast.count(target);
        float damage = damage(player, target, step.d("coef"), cast.spec);
        target.invulnerableTime = 0;
        target.hurtServer(level, level.damageSources().playerAttack(player), damage);
        double lift = step.d("lift");
        if (knock.lengthSqr() > 1.0E-4D || lift > 0.0D) {
            target.push(knock.x, Math.max(0.0D, lift) + (knock.lengthSqr() > 1.0E-4D ? 0.08D : 0.0D), knock.z);
            target.hurtMarked = true;
        }
        if (step.i("eff") > 0) {
            applyEffect(target, step);
        }
        if (step.i("eff2") > 0) {
            applyEffect(target, step.i("eff2"), step.i("eff2_ticks"), step.i("eff2_amp"));
        }
        BloodArtHits.apply(level, player, cast.aim, step, target);
        double dot = step.d("dot");
        if (dot > 0.0D) {
            // Venom: the doc's poison share of the coefficient, as two pipeline ticks (budget kept).
            for (int k = 1; k <= 2; k++) {
                AbilityScheduler.schedule(level.getServer(), 20 * k, () -> {
                    if (target.isAlive() && !player.isRemoved()) {
                        float tick = damage(player, target, dot * 0.5D, cast.spec);
                        target.invulnerableTime = 0;
                        target.hurtServer(level, level.damageSources().playerAttack(player), tick);
                        ElementVfx.motifs(new ServerVfxSink(level), cast.spec.element(), middle(target), 3, 0.3D);
                    }
                });
            }
        }
        ElementVfx.impact(level, cast.spec.element(), target);
    }

    /** Breathing hits go through {@link DamagePipeline#breathing}, Blood Demon Arts through {@link DamagePipeline#bloodArt}. */
    static float damage(ServerPlayer player, LivingEntity target, double coef, Spec spec) {
        return spec.element().demon()
                ? DamagePipeline.bloodArt(player, target, coef, spec.ultimate())
                : DamagePipeline.breathing(player, target, coef, spec.ultimate());
    }

    private static void applyEffect(LivingEntity target, Step step) {
        applyEffect(target, step.i("eff"), step.i("eff_ticks"), step.i("eff_amp"));
    }

    private static void applyEffect(LivingEntity target, int code, int ticks, int amp) {
        Holder<MobEffect> effect = switch (code) {
            case 1 -> MobEffects.SLOWNESS;
            case 2 -> MobEffects.POISON;
            case 3 -> MobEffects.WEAKNESS;
            case 4 -> MobEffects.GLOWING;
            case 5 -> MobEffects.MINING_FATIGUE;
            case 6 -> MobEffects.SPEED;
            case 7 -> MobEffects.RESISTANCE;
            case 8 -> MobEffects.REGENERATION;
            case 9 -> MobEffects.JUMP_BOOST;
            case 10 -> MobEffects.BLINDNESS;
            case 11 -> MobEffects.NAUSEA;
            case 12 -> MobEffects.INVISIBILITY;
            case 13 -> MobEffects.STRENGTH;
            default -> null;
        };
        if (effect != null) {
            target.addEffect(new MobEffectInstance(effect, Math.max(1, ticks), Math.max(0, amp), false, true, true));
        }
    }

    private static void slashSound(ServerLevel level, ServerPlayer player, Cast cast, Step step) {
        if (step.vis != BreathData.V_NONE) {
            BreathElement el = cast.spec.element();
            KimetsuSounds.play(level, player, el.slash, 0.85F, step.side < 0 ? 1.06F : 1.0F);
            if (!el.demon()) {
                KimetsuSounds.play(level, player, KimetsuSounds.SWORD_SWING, 0.45F, 1.1F); // the blade under the element
            }
        }
    }

    private static void shake(ServerLevel level, ServerPlayer player, Step step) {
        double shake = step.d("shake");
        if (shake > 0.0D) {
            WaterVfx.cameraShake(level, player, (float) shake, 10);
        }
    }

    static Vec3 middle(LivingEntity target) {
        return target.position().add(0.0D, target.getBbHeight() * 0.5D, 0.0D);
    }

    private static Vec3 away(Vec3 from, LivingEntity target) {
        Vec3 d = target.position().subtract(from);
        d = new Vec3(d.x, 0.0D, d.z);
        return d.lengthSqr() < 1.0E-4D ? new Vec3(0.0D, 0.0D, 0.0D) : d.normalize();
    }

    static void sendEvent(ServerLevel level, int event, int id, Vec3 at, Vec3 look, float power) {
        AbilityFxPayload fx = new AbilityFxPayload(event, id, (float) at.x, (float) at.y, (float) at.z,
                (float) look.x, (float) look.z, level.getRandom().nextLong(), power);
        for (ServerPlayer viewer : level.players()) {
            if (viewer.distanceToSqr(at) <= FX_SEND_DISTANCE_SQR) {
                ServerPlayNetworking.send(viewer, fx);
            }
        }
    }

    static VfxSink sink(ServerLevel level) {
        return new ServerVfxSink(level);
    }
}
