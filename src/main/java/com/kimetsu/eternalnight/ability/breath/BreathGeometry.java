package com.kimetsu.eternalnight.ability.breath;

import net.minecraft.world.level.Level;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/**
 * Shapes of the breath steps, shared by the server hitboxes and the client
 * strokes, so the hitbox is the drawn stroke. Local frame: forward = flat look,
 * right = 90 degrees clockwise from it, up = world up, origin = the feet.
 */
public final class BreathGeometry {

    private BreathGeometry() {
    }

    public static Vec3 right(Vec3 look) {
        return new Vec3(-look.z, 0.0D, look.x);
    }

    /** Flat look turned by {@code degrees} (+ = to the right). */
    public static Vec3 yaw(Vec3 look, double degrees) {
        if (degrees == 0.0D) {
            return look;
        }
        double r = Math.toRadians(degrees);
        Vec3 right = right(look);
        return look.scale(Math.cos(r)).add(right.scale(Math.sin(r))).normalize();
    }

    public static Vec3 local(Vec3 feet, Vec3 look, double f, double s, double h) {
        return feet.add(look.scale(f)).add(right(look).scale(s)).add(0.0D, h, 0.0D);
    }

    /** Capsule path a -> b, bent sideways by {@code bend} at the middle (quadratic), {@code samples}+1 points. */
    public static List<Vec3> curve(Vec3 a, Vec3 b, double bend, int samples) {
        List<Vec3> out = new ArrayList<>(samples + 1);
        Vec3 ab = b.subtract(a);
        Vec3 flat = new Vec3(ab.x, 0.0D, ab.z);
        Vec3 side = flat.lengthSqr() < 1.0E-6D ? new Vec3(1.0D, 0.0D, 0.0D) : right(flat.normalize());
        Vec3 control = a.add(ab.scale(0.5D)).add(side.scale(bend * 2.0D));
        for (int i = 0; i <= samples; i++) {
            double t = i / (double) samples;
            double u = 1.0D - t;
            out.add(a.scale(u * u).add(control.scale(2.0D * u * t)).add(b.scale(t * t)));
        }
        return out;
    }

    /** Distance from {@code p} to the polyline. */
    public static double toPath(Vec3 p, List<Vec3> path) {
        double best = Double.MAX_VALUE;
        for (int i = 1; i < path.size(); i++) {
            best = Math.min(best, toSegment(p, path.get(i - 1), path.get(i)));
        }
        return path.size() == 1 ? p.distanceTo(path.get(0)) : best;
    }

    public static double toSegment(Vec3 p, Vec3 a, Vec3 b) {
        Vec3 ab = b.subtract(a);
        double len = ab.lengthSqr();
        double t = len < 1.0E-6D ? 0.0D : Math.max(0.0D, Math.min(1.0D, p.subtract(a).dot(ab) / len));
        return p.distanceTo(a.add(ab.scale(t)));
    }

    /** Direction of projectile lane {@code lane} of {@code lanes} fanned to cover {@code width} at {@code range}. */
    public static Vec3 laneDir(Vec3 look, int lane, int lanes, double width, double range) {
        if (lanes <= 1 || width <= 0.0D) {
            return look;
        }
        double half = Math.toDegrees(Math.atan(width * 0.5D / Math.max(1.0D, range)));
        double deg = -half + 2.0D * half * lane / (lanes - 1.0D);
        return yaw(look, deg);
    }

    /** Head of a projectile lane {@code t} ticks after launch. */
    public static Vec3 laneAt(Vec3 start, Vec3 dir, double speed, double drop, double t) {
        return start.add(dir.scale(speed * t)).add(0.0D, -drop * t, 0.0D);
    }

    /** Ticks a projectile needs to cover its range. */
    public static int laneTicks(double range, double speed) {
        return Math.max(1, (int) Math.ceil(range / Math.max(0.05D, speed)));
    }

    // ------------------------------------------------------------------ lock-on (shared by server and client)

    private static final double FOCUS_RANGE = 16.0D;
    private static final double FOCUS_COS = 0.62D;
    private static final double FOCUS_KEEP = 28.0D;

    /** The enemy a cast locks on to: the closest one near the middle of the view, or null. */
    public static LivingEntity focus(Level level, LivingEntity caster, Vec3 look) {
        LivingEntity best = null;
        double bestScore = Double.MAX_VALUE;
        for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, caster.getBoundingBox().inflate(FOCUS_RANGE))) {
            if (target == caster || !target.isAlive() || target.isSpectator() || target instanceof ArmorStand
                    || (target instanceof Player other && other.isCreative()) || !caster.hasLineOfSight(target)) {
                continue;
            }
            Vec3 off = target.position().subtract(caster.position());
            Vec3 flat = new Vec3(off.x, 0.0D, off.z);
            double distance = flat.length();
            if (distance > FOCUS_RANGE || Math.abs(off.y) > 8.0D) {
                continue;
            }
            double dot = distance < 0.5D ? 1.0D : flat.normalize().dot(look);
            if (dot < FOCUS_COS) {
                continue;
            }
            double score = distance * (2.0D - dot) * (2.0D - dot);
            if (score < bestScore) {
                bestScore = score;
                best = target;
            }
        }
        return best;
    }

    /** Horizontal facing of a step: toward the locked enemy, else {@code fallback} (also when on top of it). */
    public static Vec3 aim(LivingEntity caster, LivingEntity focus, Vec3 fallback) {
        if (focus == null || !focus.isAlive() || focus.level() != caster.level() || focus.distanceTo(caster) > FOCUS_KEEP) {
            return fallback;
        }
        Vec3 flat = new Vec3(focus.getX() - caster.getX(), 0.0D, focus.getZ() - caster.getZ());
        return flat.lengthSqr() < 0.5D ? fallback : flat.normalize();
    }

    /** Where a homing dash ends: {@code tf} past the enemy and {@code ts} to its side, at most 18 blocks away. */
    public static Vec3 homeDest(Vec3 from, Vec3 enemy, Vec3 aim, double tf, double ts) {
        Vec3 dest = local(new Vec3(enemy.x, from.y, enemy.z), aim, tf, ts, 0.0D);
        Vec3 d = dest.subtract(from);
        return d.length() > 18.0D ? from.add(d.normalize().scale(18.0D)) : dest;
    }
}
