package com.kimetsu.eternalnight.combat;

import com.kimetsu.eternalnight.network.WaterRibbonPayload;
import com.kimetsu.eternalnight.particle.ModParticles;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/**
 * Flame Breathing visual layer. Same grammar as {@link WaterVfx} (ribbon body,
 * cube lanes, spike edge, glow, bloom; cube bursts and ground rings), flame
 * palette: the ribbon style carries element 1 in its high bits, so the client
 * renderer swaps textures and colours. Accents are embers that drift up,
 * flame shards and sparks. No smoke, no soft glow.
 *
 * <p>Every shape helper takes a {@link VfxSink}: the server uses it for hit
 * feedback, the client for the one-event-per-cast form strokes
 * ({@code client/vfx/FlameFx}). Curves are built tail first, head last.</p>
 */
public final class FlameVfx {

    private static final double TWO_PI = Math.PI * 2.0D;
    private static final Vec3 UP = new Vec3(0.0D, 1.0D, 0.0D);

    /** Element id in the ribbon style's high bits (WaterRibbonRenderer.ELEMENT_FLAME). */
    private static final int ELEMENT = 1 << 4;

    public static final int STYLE_BODY = WaterVfx.STYLE_BODY | ELEMENT;
    public static final int STYLE_AFTERIMAGE = WaterVfx.STYLE_AFTERIMAGE | ELEMENT;
    public static final int STYLE_BURST = WaterVfx.STYLE_BURST | ELEMENT;
    public static final int STYLE_RING = WaterVfx.STYLE_RING | ELEMENT;

    /** Same global width as water so both styles read at one scale. */
    private static final double GRAND_WIDTH = 0.9D;
    private static final int GRAND_LINGER = 3;

    private FlameVfx() {
    }

    // =========================================================================
    // Strokes
    // =========================================================================

    /**
     * One flame stroke: the body plus two thin tongues licking around it,
     * shards flung off the edge and embers rising from it.
     */
    public static void stroke(VfxSink sink, List<Vec3> points, double width, int lifetime, boolean head) {
        int size = points.size();
        if (size < 2) {
            return;
        }
        sendRibbon(sink, points, width, lifetime, STYLE_BODY);

        // Two thin tongues of fire curl around the main stroke.
        double wrapRadius = width * GRAND_WIDTH * 0.5D;
        sendRibbon(sink, wrap(points, wrapRadius, 0.0D, 2.0D), width * 0.26D, lifetime + 2, STYLE_BODY);
        sendRibbon(sink, wrap(points, wrapRadius * 0.8D, Math.PI, 1.5D), width * 0.20D, lifetime + 4, STYLE_BODY);

        Vec3 center = centroid(points);
        double edge = width * GRAND_WIDTH * 0.5D;
        for (int i = 1; i < size; i++) {
            Vec3 point = points.get(i);
            Vec3 out = outward(point, center);
            if (i % 3 == 1) {
                Vec3 at = point.add(out.scale(edge * 0.8D));
                sink.particles(ModParticles.FLAME_EMBER, at.x, at.y, at.z, 1, 0.2D, 0.15D, 0.2D, 0.03D);
            }
            if (i % 2 == 0) {
                Vec3 at = point.add(out.scale(edge * 0.6D));
                sink.particles(ModParticles.FLAME_SHARD, at.x, at.y, at.z, i % 6 == 0 ? 2 : 1, 0.15D, 0.15D, 0.15D, 0.40D);
            }
        }
        if (head) {
            headFlare(sink, points);
        }
    }

    /** Glow-only ghost stroke (afterimages, the X of Scorching Cross after it lands). */
    public static void afterimage(VfxSink sink, List<Vec3> points, double width, int lifetime) {
        sendRibbon(sink, points, width, lifetime, STYLE_AFTERIMAGE);
    }

    /** Puff, curl, shards and sparks at the leading end of a stroke. */
    public static void headFlare(VfxSink sink, List<Vec3> points) {
        Vec3 head = points.get(points.size() - 1);
        sink.particles(ModParticles.FLAME_FOAM, head.x, head.y, head.z, 2, 0.25D, 0.2D, 0.25D, 0.03D);
        sink.particles(ModParticles.FLAME_CURL, head.x, head.y, head.z, 1, 0.2D, 0.2D, 0.2D, 0.0D);
        shards(sink, head, 4, 0.35D);
        sparks(sink, head, 4, 0.3D);
    }

    // =========================================================================
    // Impacts
    // =========================================================================

    /** Hit feedback on a struck target (server: packets to players near it). */
    public static void impact(ServerLevel level, LivingEntity target) {
        impact(new ServerVfxSink(level), target.position().add(0.0D, target.getBbHeight() * 0.55D, 0.0D));
    }

    /** White-hot cube burst, a puff, shards, sparks and a few rising embers. */
    public static void impact(VfxSink sink, Vec3 center) {
        sendShape(sink, center, center.add(UP), 0.45D, 12, STYLE_BURST);
        sink.particles(ModParticles.FLAME_FOAM, center.x, center.y, center.z, 1, 0.2D, 0.2D, 0.2D, 0.03D);
        shards(sink, center, 6, 0.3D);
        sparks(sink, center, 6, 0.25D);
        embers(sink, center, 4, 0.3D);
        sink.particles(ParticleTypes.CRIT, center.x, center.y, center.z, 4, 0.2D, 0.15D, 0.2D, 0.15D);
    }

    /** Small, tight contact flash (parry / deflection point). */
    public static void contact(VfxSink sink, Vec3 center) {
        sendShape(sink, center, center.add(UP), 0.3D, 8, STYLE_BURST);
        sparks(sink, center, 10, 0.15D);
        shards(sink, center, 4, 0.15D);
        sink.particles(ParticleTypes.CRIT, center.x, center.y, center.z, 6, 0.1D, 0.1D, 0.1D, 0.3D);
    }

    /** A ring of cubes hopping out over the ground, with embers. */
    public static void groundRing(VfxSink sink, Vec3 center, double radius) {
        Vec3 ground = new Vec3(center.x, center.y + 0.05D, center.z);
        sendShape(sink, ground, ground.add(UP), Math.max(1.2D, radius), 16, STYLE_RING);
        for (int i = 0; i < 8; i++) {
            double a = i / 8.0D * TWO_PI;
            Vec3 at = ground.add(Math.cos(a) * radius * 0.8D, 0.1D, Math.sin(a) * radius * 0.8D);
            sink.particles(ModParticles.FLAME_EMBER, at.x, at.y, at.z, 1, 0.2D, 0.05D, 0.2D, 0.04D);
        }
    }

    /** Big impact: cube burst + ground ring + puffs + shards + embers. */
    public static void blast(VfxSink sink, Vec3 center, double radius, int count) {
        sendShape(sink, center, center.add(UP), Math.min(1.4D, 0.3D + radius * 0.3D), 16, STYLE_BURST);
        sendShape(sink, center, center.add(UP), radius, 14, STYLE_RING);
        for (int i = 0; i < count; i += 4) {
            double angle = (i / (double) count) * TWO_PI;
            Vec3 point = center.add(Math.cos(angle) * radius, 0.1D, Math.sin(angle) * radius);
            sink.particles(ModParticles.FLAME_FOAM, point.x, point.y, point.z, 1, 0.1D, 0.1D, 0.1D, 0.0D);
        }
        shards(sink, center, count / 3, radius * 0.3D);
        embers(sink, center, count / 2, radius * 0.5D);
    }

    public static void shards(VfxSink sink, Vec3 center, int count, double spread) {
        sink.particles(ModParticles.FLAME_SHARD, center.x, center.y, center.z, count, spread, spread * 0.7D, spread, 0.55D);
    }

    public static void sparks(VfxSink sink, Vec3 center, int count, double spread) {
        sink.particles(ModParticles.FLAME_SPARK, center.x, center.y, center.z, count, spread, spread, spread, 0.18D);
    }

    public static void embers(VfxSink sink, Vec3 center, int count, double spread) {
        sink.particles(ModParticles.FLAME_EMBER, center.x, center.y, center.z, count, spread, spread * 0.6D, spread, 0.05D);
    }

    // =========================================================================
    // Shapes (client and server share them: the hitbox is the drawn stroke)
    // =========================================================================

    /** Unit vector to the right of a flat look. */
    public static Vec3 right(Vec3 look) {
        return new Vec3(-look.z, 0.0D, look.x);
    }

    /**
     * Horizontal crescent around {@code origin}, tail first.
     *
     * @param side +1 sweeps right to left, -1 left to right
     */
    public static List<Vec3> crescent(Vec3 origin, Vec3 look, double radius, double spanDegrees, int side,
                                      double lift, double drop) {
        Vec3 right = right(look);
        List<Vec3> points = new ArrayList<>();
        int samples = 14;
        for (int i = 0; i <= samples; i++) {
            double t = i / (double) samples;
            double angle = Math.toRadians(spanDegrees * 0.5D - spanDegrees * t) * side;
            points.add(origin
                    .add(look.scale(Math.cos(angle) * radius))
                    .add(right.scale(Math.sin(angle) * radius))
                    .add(0.0D, lift + (drop - lift) * t, 0.0D));
        }
        return points;
    }

    /**
     * Arc in a tilted vertical plane through {@code look}. Angle 0 = straight
     * ahead, +90 = straight up, 180 = behind. {@code roll} tilts the plane
     * around the look axis (degrees, + leans the top to the right), for
     * diagonal cuts.
     */
    public static List<Vec3> verticalArc(Vec3 center, Vec3 look, double radius, double fromDeg, double toDeg,
                                         double roll, int samples) {
        Vec3 right = right(look);
        double r = Math.toRadians(roll);
        Vec3 up = UP.scale(Math.cos(r)).add(right.scale(Math.sin(r)));
        List<Vec3> points = new ArrayList<>();
        for (int i = 0; i <= samples; i++) {
            double a = Math.toRadians(fromDeg + (toDeg - fromDeg) * i / (double) samples);
            points.add(center.add(look.scale(Math.cos(a) * radius)).add(up.scale(Math.sin(a) * radius)));
        }
        return points;
    }

    /** Flat circle (most of a turn) around {@code center}, tail first, turning with {@code dir} (+1 / -1). */
    public static List<Vec3> circle(Vec3 center, double radius, double startAngle, double turn, int dir, double rise) {
        List<Vec3> points = new ArrayList<>();
        int samples = 20;
        for (int i = 0; i <= samples; i++) {
            double t = i / (double) samples;
            double a = startAngle + dir * t * turn;
            points.add(center.add(Math.cos(a) * radius, rise * t, Math.sin(a) * radius));
        }
        return points;
    }

    /** Straight line a to b, {@code samples} + 1 points. */
    public static List<Vec3> line(Vec3 a, Vec3 b, int samples) {
        List<Vec3> points = new ArrayList<>();
        for (int i = 0; i <= samples; i++) {
            points.add(a.add(b.subtract(a).scale(i / (double) samples)));
        }
        return points;
    }

    // =========================================================================
    // Primitives
    // =========================================================================

    /** A helix that winds around a curve, tail to head. */
    private static List<Vec3> wrap(List<Vec3> curve, double radius, double phase, double turns) {
        List<Vec3> path = resample(curve, WaterRibbonPayload.MAX_POINTS);
        Vec3 center = centroid(path);
        List<Vec3> out = new ArrayList<>(path.size());
        int n = path.size();
        for (int i = 0; i < n; i++) {
            double t = i / (double) (n - 1);
            Vec3 point = path.get(i);
            Vec3 tangent = path.get(Math.min(n - 1, i + 1)).subtract(path.get(Math.max(0, i - 1)));
            if (tangent.lengthSqr() < 1.0E-6D) {
                out.add(point);
                continue;
            }
            tangent = tangent.normalize();
            Vec3 normal = outward(point, center);
            normal = normal.subtract(tangent.scale(normal.dot(tangent)));
            if (normal.lengthSqr() < 1.0E-6D) {
                normal = Math.abs(tangent.y) > 0.9D ? new Vec3(1.0D, 0.0D, 0.0D) : UP.subtract(tangent.scale(tangent.y));
            }
            normal = normal.normalize();
            Vec3 binormal = tangent.cross(normal).normalize();
            double angle = phase + t * turns * TWO_PI;
            double r = radius * (0.35D + 0.65D * Math.sin(Math.PI * Math.min(1.0D, t * 1.15D)));
            out.add(point.add(normal.scale(Math.cos(angle) * r)).add(binormal.scale(Math.sin(angle) * r)));
        }
        return out;
    }

    private static List<Vec3> resample(List<Vec3> curve, int count) {
        List<Vec3> out = new ArrayList<>(count);
        int last = curve.size() - 1;
        for (int i = 0; i < count; i++) {
            double f = i * last / (double) (count - 1);
            int a = (int) Math.floor(f);
            int b = Math.min(last, a + 1);
            out.add(curve.get(a).add(curve.get(b).subtract(curve.get(a)).scale(f - a)));
        }
        return out;
    }

    private static void sendRibbon(VfxSink sink, List<Vec3> points, double width, int lifetime, int style) {
        int size = points.size();
        int count = Math.min(size, WaterRibbonPayload.MAX_POINTS);
        if (count < 2) {
            return;
        }
        float[] data = new float[count * 3];
        for (int i = 0; i < count; i++) {
            int source = Math.round(i * (size - 1) / (float) (count - 1));
            Vec3 point = points.get(source);
            data[i * 3] = (float) point.x;
            data[i * 3 + 1] = (float) point.y;
            data[i * 3 + 2] = (float) point.z;
        }
        sink.ribbon(new WaterRibbonPayload(data, (float) (width * GRAND_WIDTH), lifetime + GRAND_LINGER, style),
                points.get(size / 2));
    }

    private static void sendShape(VfxSink sink, Vec3 center, Vec3 axisPoint, double radius, int lifetime, int style) {
        sink.ribbon(new WaterRibbonPayload(new float[]{
                (float) center.x, (float) center.y, (float) center.z,
                (float) axisPoint.x, (float) axisPoint.y, (float) axisPoint.z
        }, (float) radius, lifetime, style), center);
    }

    private static Vec3 centroid(List<Vec3> points) {
        double x = 0.0D;
        double y = 0.0D;
        double z = 0.0D;
        for (Vec3 point : points) {
            x += point.x;
            y += point.y;
            z += point.z;
        }
        int n = Math.max(1, points.size());
        return new Vec3(x / n, y / n, z / n);
    }

    private static Vec3 outward(Vec3 point, Vec3 center) {
        Vec3 out = point.subtract(center);
        return out.lengthSqr() < 1.0E-4D ? UP : out.normalize();
    }
}
