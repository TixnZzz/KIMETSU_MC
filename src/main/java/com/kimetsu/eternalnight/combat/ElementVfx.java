package com.kimetsu.eternalnight.combat;

import com.kimetsu.eternalnight.ability.breath.BreathElement;
import com.kimetsu.eternalnight.network.WaterRibbonPayload;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/**
 * Visual layer of the twelve data-driven breathings. Same grammar as
 * {@link WaterVfx} / {@link FlameVfx} (ribbon body, cube lanes, spike edge,
 * glow, bloom; cube bursts and ground rings), with the element's palette: the
 * ribbon style carries {@link BreathElement#ribbonElement()} in its high bits, so
 * the client renderer swaps textures and colours. Accents per element come from
 * the element's own particles (motif, shard, spark, bit, extra).
 *
 * <p>Every helper takes a {@link VfxSink}: the server uses it for hit feedback,
 * the client for the one-event-per-cast strokes ({@code client/vfx/BreathFx}).
 * Curves are tail first, head last.</p>
 */
public final class ElementVfx {

    private static final double TWO_PI = Math.PI * 2.0D;
    private static final Vec3 UP = new Vec3(0.0D, 1.0D, 0.0D);
    private static final double GRAND_WIDTH = 0.9D;
    private static final int GRAND_LINGER = 3;

    private ElementVfx() {
    }

    public static int style(BreathElement el, int shape) {
        return shape | (el.ribbonElement() << 4);
    }

    // ------------------------------------------------------------------ strokes

    /** One stroke of the element with its accents. */
    public static void stroke(VfxSink sink, BreathElement el, List<Vec3> points, double width, int lifetime, boolean head) {
        int size = points.size();
        if (size < 2) {
            return;
        }
        List<Vec3> body = el == BreathElement.THUNDER ? jag(points, width * 0.35D, 7) : points;
        sendRibbon(sink, body, width, lifetime, style(el, WaterVfx.STYLE_BODY));
        Vec3 center = centroid(points);
        double edge = width * GRAND_WIDTH * 0.5D;
        switch (el) {
            case THUNDER -> {
                // A thin forked branch and star flares at the corners.
                sendRibbon(sink, jag(points, width * 0.6D, 13), width * 0.22D, lifetime + 2, style(el, WaterVfx.STYLE_BODY));
                for (int i = 2; i < body.size(); i += 4) {
                    Vec3 at = body.get(i);
                    sink.particles(el.extraParticle(), at.x, at.y, at.z, 1, 0.05D, 0.05D, 0.05D, 0.0D);
                }
            }
            case WIND -> {
                // Thin parallel gust lines above and below.
                sendRibbon(sink, offset(points, 0.0D, width * 0.45D), width * 0.16D, lifetime + 1, style(el, WaterVfx.STYLE_BODY));
                sendRibbon(sink, offset(points, 0.0D, -width * 0.4D), width * 0.14D, lifetime + 3, style(el, WaterVfx.STYLE_BODY));
            }
            case SERPENT, LOVE -> sendRibbon(sink, wrap(points, edge, 0.0D, el == BreathElement.LOVE ? 2.5D : 1.5D),
                    width * 0.2D, lifetime + 2, style(el, WaterVfx.STYLE_BODY));
            case SUN, BEAST -> {
                sendRibbon(sink, wrap(points, edge, 0.0D, 2.0D), width * 0.24D, lifetime + 2, style(el, WaterVfx.STYLE_BODY));
                sendRibbon(sink, wrap(points, edge * 0.8D, Math.PI, 1.5D), width * 0.18D, lifetime + 4, style(el, WaterVfx.STYLE_BODY));
            }
            case SOUND -> sendRibbon(sink, offset(points, 0.0D, width * 0.3D), width * 0.2D, lifetime + 2, style(el, WaterVfx.STYLE_AFTERIMAGE));
            default -> {
            }
        }
        for (int i = 1; i < size; i++) {
            Vec3 point = points.get(i);
            Vec3 out = outward(point, center);
            if (i % 3 == 1) {
                Vec3 at = point.add(out.scale(edge * 0.8D));
                sink.particles(el.bitParticle(), at.x, at.y, at.z, 1, 0.2D, 0.15D, 0.2D, 0.03D);
            }
            if (i % 2 == 0) {
                Vec3 at = point.add(out.scale(edge * 0.6D));
                sink.particles(el.shardParticle(), at.x, at.y, at.z, i % 6 == 0 ? 2 : 1, 0.15D, 0.15D, 0.15D, 0.40D);
            }
            if (i % 4 == 3 && (el == BreathElement.MIST || el == BreathElement.INSECT || el == BreathElement.MOON
                    || el == BreathElement.FLOWER)) {
                Vec3 at = point.add(out.scale(edge * 0.9D));
                sink.particles(el.motifParticle(), at.x, at.y, at.z, 1, 0.25D, 0.2D, 0.25D, 0.02D);
            }
        }
        if (head) {
            headFlare(sink, el, points);
        }
    }

    /** Glow-only ghost stroke (dash lines, afterimages). */
    public static void afterimage(VfxSink sink, BreathElement el, List<Vec3> points, double width, int lifetime) {
        sendRibbon(sink, el == BreathElement.THUNDER ? jag(points, width * 0.3D, 5) : points, width, lifetime,
                style(el, WaterVfx.STYLE_AFTERIMAGE));
    }

    public static void headFlare(VfxSink sink, BreathElement el, List<Vec3> points) {
        Vec3 head = points.get(points.size() - 1);
        sink.particles(el.motifParticle(), head.x, head.y, head.z, 2, 0.25D, 0.2D, 0.25D, 0.03D);
        shards(sink, el, head, 4, 0.35D);
        sparks(sink, el, head, 4, 0.3D);
        if (el.extraTexture != null) {
            sink.particles(el.extraParticle(), head.x, head.y, head.z, 1, 0.1D, 0.1D, 0.1D, 0.0D);
        }
    }

    // ------------------------------------------------------------------ impacts

    public static void impact(ServerLevel level, BreathElement el, LivingEntity target) {
        impact(new ServerVfxSink(level), el, target.position().add(0.0D, target.getBbHeight() * 0.55D, 0.0D));
    }

    public static void impact(VfxSink sink, BreathElement el, Vec3 center) {
        sendShape(sink, center, center.add(UP), 0.45D, 12, style(el, WaterVfx.STYLE_BURST));
        sink.particles(el.motifParticle(), center.x, center.y, center.z, 1, 0.2D, 0.2D, 0.2D, 0.03D);
        shards(sink, el, center, 6, 0.3D);
        sparks(sink, el, center, 6, 0.25D);
        bits(sink, el, center, 4, 0.3D);
        sink.particles(ParticleTypes.CRIT, center.x, center.y, center.z, 4, 0.2D, 0.15D, 0.2D, 0.15D);
    }

    public static void contact(VfxSink sink, BreathElement el, Vec3 center) {
        sendShape(sink, center, center.add(UP), 0.3D, 8, style(el, WaterVfx.STYLE_BURST));
        sparks(sink, el, center, 10, 0.15D);
        shards(sink, el, center, 4, 0.15D);
        sink.particles(ParticleTypes.CRIT, center.x, center.y, center.z, 6, 0.1D, 0.1D, 0.1D, 0.3D);
    }

    public static void groundRing(VfxSink sink, BreathElement el, Vec3 center, double radius) {
        Vec3 ground = new Vec3(center.x, center.y + 0.05D, center.z);
        sendShape(sink, ground, ground.add(UP), Math.max(1.2D, radius), 16, style(el, WaterVfx.STYLE_RING));
        for (int i = 0; i < 8; i++) {
            double a = i / 8.0D * TWO_PI;
            Vec3 at = ground.add(Math.cos(a) * radius * 0.8D, 0.1D, Math.sin(a) * radius * 0.8D);
            sink.particles(el.bitParticle(), at.x, at.y, at.z, 1, 0.2D, 0.05D, 0.2D, 0.04D);
            if (el == BreathElement.STONE && i % 2 == 0) {
                sink.particles(el.extraParticle(), at.x, ground.y + 0.05D, at.z, 1, 0.1D, 0.0D, 0.1D, 0.0D);
            }
        }
    }

    public static void blast(VfxSink sink, BreathElement el, Vec3 center, double radius, int count) {
        sendShape(sink, center, center.add(UP), Math.min(1.4D, 0.3D + radius * 0.3D), 16, style(el, WaterVfx.STYLE_BURST));
        sendShape(sink, center, center.add(UP), radius, 14, style(el, WaterVfx.STYLE_RING));
        for (int i = 0; i < count; i += 4) {
            double angle = (i / (double) count) * TWO_PI;
            Vec3 point = center.add(Math.cos(angle) * radius, 0.1D, Math.sin(angle) * radius);
            sink.particles(el.motifParticle(), point.x, point.y, point.z, 1, 0.1D, 0.1D, 0.1D, 0.0D);
        }
        shards(sink, el, center, count / 3, radius * 0.3D);
        bits(sink, el, center, count / 2, radius * 0.5D);
    }

    /** Cloud of the element's motif sprites (zones, buffs, mist veils). */
    public static void motifs(VfxSink sink, BreathElement el, Vec3 center, int count, double spread) {
        sink.particles(el.motifParticle(), center.x, center.y, center.z, count, spread, spread * 0.4D, spread, 0.02D);
    }

    public static void shards(VfxSink sink, BreathElement el, Vec3 center, int count, double spread) {
        sink.particles(el.shardParticle(), center.x, center.y, center.z, count, spread, spread * 0.7D, spread, 0.55D);
    }

    public static void sparks(VfxSink sink, BreathElement el, Vec3 center, int count, double spread) {
        sink.particles(el.sparkParticle(), center.x, center.y, center.z, count, spread, spread, spread, 0.18D);
    }

    public static void bits(VfxSink sink, BreathElement el, Vec3 center, int count, double spread) {
        sink.particles(el.bitParticle(), center.x, center.y, center.z, count, spread, spread * 0.6D, spread, 0.05D);
    }

    // ------------------------------------------------------------------ primitives

    /** Zigzag copy of a curve (thunder), deterministic per point index. */
    public static List<Vec3> jag(List<Vec3> curve, double amount, int salt) {
        List<Vec3> path = resample(curve, Math.min(WaterRibbonPayload.MAX_POINTS, Math.max(6, curve.size() + 4)));
        List<Vec3> out = new ArrayList<>(path.size());
        int n = path.size();
        for (int i = 0; i < n; i++) {
            Vec3 p = path.get(i);
            if (i == 0 || i == n - 1) {
                out.add(p);
                continue;
            }
            Vec3 tangent = path.get(i + 1).subtract(path.get(i - 1));
            Vec3 side = tangent.cross(UP);
            if (side.lengthSqr() < 1.0E-6D) {
                side = new Vec3(1.0D, 0.0D, 0.0D);
            }
            side = side.normalize();
            double h = Math.sin((i + salt) * 12.9898D) * 43758.5453D;
            double r = (h - Math.floor(h)) * 0.6D + 0.4D;
            double sign = (i % 2 == 0) ? 1.0D : -1.0D;
            out.add(p.add(side.scale(sign * amount * r)).add(0.0D, sign * amount * 0.35D * r, 0.0D));
        }
        return out;
    }

    private static List<Vec3> offset(List<Vec3> curve, double side, double up) {
        List<Vec3> out = new ArrayList<>(curve.size());
        for (Vec3 p : curve) {
            out.add(p.add(0.0D, up, 0.0D));
        }
        return out;
    }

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
