package com.kimetsu.eternalnight.combat;

import com.kimetsu.eternalnight.network.CameraShakePayload;
import com.kimetsu.eternalnight.network.WaterRibbonPayload;
import com.kimetsu.eternalnight.particle.ModParticles;

import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;

import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/**
 * Water Breathing visual layer.
 *
 * <p>Look target: a woodblock-print wave. Each stroke is a bundle of long
 * parallel strands (navy contours, banded blues, white highlight lines) that the
 * client sweeps along the curve like a blade, with round cloud puffs riding the
 * outer edge. Particles only accent it: a curl at the head, spray and droplets
 * breaking off. No mist or soft haze, so the linework stays crisp.</p>
 *
 * <p>All curves are built tail first, head last, so the client draws the
 * stroke in the direction of the swing.</p>
 */
public final class WaterVfx {

    private static final double TWO_PI = Math.PI * 2.0D;
    private static final Vec3 UP = new Vec3(0.0D, 1.0D, 0.0D);

    /** Ribbon styles understood by the client renderer. */
    public static final int STYLE_BODY = 0;
    public static final int STYLE_AFTERIMAGE = 1;
    public static final int STYLE_BURST = 2;
    public static final int STYLE_RING = 3;

    /** Global stroke width factor. Was 1.6; lowered to 0.9 because forms filled the screen. */
    private static final double GRAND_WIDTH = 0.9D;

    /** Extra ticks every stroke lingers. Was 6. */
    private static final int GRAND_LINGER = 3;

    /** Players further than this do not receive ribbon packets. */
    static final double RIBBON_SEND_DISTANCE_SQR = 80.0D * 80.0D;

    private WaterVfx() {
    }

    // =========================================================================
    // Form choreography
    // =========================================================================

    public static void cameraShake(ServerLevel level, ServerPlayer player, float intensity, int ticks) {
        ServerPlayNetworking.send(player, new CameraShakePayload(intensity, ticks));
    }

    /**
     * Form 1 — one huge horizontal cut.
     *
     * @param side +1 swings right to left, -1 swings left to right
     */
    public static void surfaceSlash(ServerLevel level, Player player, double radius, int side, boolean afterimage) {
        surfaceSlash(new ServerVfxSink(level), player.position(), horizontalLook(player), radius, side, afterimage);
    }

    /**
     * Form 1 stroke from a position and facing, drawn into any sink. The client
     * calls this for the semantic {@code AbilityFxPayload}, so the server only
     * sends one small packet per cast.
     */
    public static void surfaceSlash(VfxSink sink, Vec3 position, Vec3 look, double radius, int side, boolean afterimage) {
        Vec3 origin = position.add(0.0D, 1.1D, 0.0D);
        List<Vec3> points = crescent(origin, look, radius, 160.0D, side, 0.18D * radius, -0.10D * radius);

        if (afterimage) {
            sendRibbon(sink, points, 0.9D, 14, STYLE_AFTERIMAGE);
            return;
        }

        ribbon(sink, points, 2.0D, 18);
        headCurl(sink, points);
    }

    /** A flying crescent of water: one frame of a wave travelling along {@code look}. */
    public static void flyingCrescent(ServerLevel level, Vec3 center, Vec3 look, double radius, double width, boolean trail) {
        flyingCrescent(new ServerVfxSink(level), center, look, radius, width, trail);
    }

    public static void flyingCrescent(VfxSink sink, Vec3 center, Vec3 look, double radius, double width, boolean trail) {
        List<Vec3> points = crescent(center.subtract(look.scale(radius * 0.6D)), look, radius, 110.0D, 1, 0.0D, 0.0D);

        sendRibbon(sink, points, width, trail ? 6 : 9, trail ? STYLE_AFTERIMAGE : STYLE_BODY);

        // Foam puffs come from the ribbon renderer; this runs every tick, so no
        // foam or curl particles here or they pile up into a white haze.
        Vec3 front = points.get(points.size() / 2);
        sink.particles(ModParticles.WATER_DROPLET, front.x, front.y, front.z, 3, radius * 0.4D, 0.3D, radius * 0.4D, 0.1D);

        Vec3 ground = new Vec3(front.x, center.y - 1.0D, front.z);
        sink.particles(ParticleTypes.SPLASH, ground.x, ground.y, ground.z, 6, radius * 0.4D, 0.05D, radius * 0.4D, 0.1D);
    }

    /** Form 2 — a giant vertical wheel rolling forward. */
    public static void waterWheel(ServerLevel level, Player player, double radius, double forwardOffset) {
        Vec3 look = horizontalLook(player);
        Vec3 center = player.position().add(0.0D, radius * 0.75D, 0.0D).add(look.scale(forwardOffset));
        wheelAt(level, center, look, radius, 2.2D, 18);

        Vec3 ground = player.position().add(look.scale(forwardOffset + radius * 0.6D));
        ripple(level, ground, radius);
        spray(level, ground.add(0.0D, 0.2D, 0.0D), 10, radius * 0.3D);
    }

    /** A vertical wheel standing at {@code center}, spinning towards {@code look}. */
    public static void wheelAt(ServerLevel level, Vec3 center, Vec3 look, double radius, double width, int lifetime) {
        List<Vec3> points = new ArrayList<>();
        int samples = 18;

        for (int i = 0; i <= samples; i++) {
            double t = i / (double) samples;
            double angle = Math.toRadians(-110.0D + 320.0D * t);

            points.add(center
                    .add(UP.scale(Math.cos(angle) * radius))
                    .add(look.scale(Math.sin(angle) * radius)));
        }

        ribbon(level, points, width, lifetime);
        headCurl(level, points);
    }

    /** Form 3 — a long serpent of water weaving ahead of the player. */
    public static void flowingDanceStep(ServerLevel level, Player player, int step, double length) {
        flowingDanceStep(new ServerVfxSink(level), player.position(), horizontalLook(player), step, length);
    }

    public static void flowingDanceStep(VfxSink sink, Vec3 base, Vec3 look, int step, double length) {
        List<Vec3> points = flowingDancePath(base, look, step, length, 16);

        ribbon(sink, points, 1.8D, 16);
        headCurl(sink, points);
        ripple(sink, base.add(look.scale(length * 0.5D)), 1.4D);
    }

    /** Form 3 serpent curve, tail (at the player) to head. Also the water dragon's path. */
    public static List<Vec3> flowingDancePath(Vec3 base, Vec3 look, int step, double length, int samples) {
        Vec3 right = rightOf(look);
        double sign = step % 2 == 0 ? 1.0D : -1.0D;

        List<Vec3> points = new ArrayList<>();

        for (int i = 0; i <= samples; i++) {
            double t = i / (double) samples;

            points.add(base
                    // Starts just in front of the player so it never runs through a third-person camera.
                    .add(look.scale(-0.5D + (length + 0.5D) * t))
                    .add(right.scale(sign * length * 0.22D * Math.sin(t * TWO_PI * 1.25D)))
                    .add(0.0D, 0.9D + length * 0.12D * Math.sin(t * Math.PI), 0.0D));
        }
        return points;
    }

    /** Form 4 — huge rising diagonal cuts, alternating sides. */
    public static void strikingTideArc(ServerLevel level, Player player, int step, double radius) {
        Vec3 look = horizontalLook(player);
        Vec3 right = rightOf(look);
        Vec3 origin = player.position().add(0.0D, 0.6D, 0.0D);
        double side = step % 2 == 0 ? 1.0D : -1.0D;

        List<Vec3> points = new ArrayList<>();
        int samples = 14;

        for (int i = 0; i <= samples; i++) {
            double t = i / (double) samples;
            double angle = Math.toRadians(-70.0D + 140.0D * t) * side;

            points.add(origin
                    .add(look.scale(Math.cos(angle) * radius))
                    .add(right.scale(Math.sin(angle) * radius))
                    .add(0.0D, -0.4D + radius * 0.9D * t, 0.0D));
        }

        ribbon(level, points, 1.8D + step * 0.3D, 17);
        headCurl(level, points);
        ripple(level, player.position().add(look.scale(radius * 0.8D)), radius * 0.6D);
    }

    /** Form 5 — a towering, gentle downward cut onto one target, with rain. */
    public static void blessedRain(ServerLevel level, Player player, Vec3 targetPoint) {
        Vec3 look = horizontalLook(player);

        List<Vec3> points = new ArrayList<>();
        int samples = 14;

        for (int i = 0; i <= samples; i++) {
            double t = i / (double) samples;
            double angle = Math.toRadians(-25.0D + 150.0D * t);

            points.add(targetPoint
                    .add(UP.scale(Math.cos(angle) * 2.4D + 0.4D))
                    .add(look.scale(Math.sin(angle) * 1.2D - 0.35D)));
        }

        sendRibbon(level, points, 1.6D, 26, STYLE_AFTERIMAGE);
        ribbon(level, points, 1.1D, 20);
        headCurl(level, points);

        for (int i = 0; i < 27; i++) {
            double angle = i * 2.399963229728653D;
            double radius = 0.2D + (i % 8) * 0.17D;

            Vec3 point = targetPoint.add(Math.cos(angle) * radius, 1.0D + (i % 9) * 0.33D, Math.sin(angle) * radius);
            emit(level, ModParticles.WATER_DROPLET, point, 0.05D);
        }

        level.sendParticles(
                ParticleTypes.FALLING_WATER,
                targetPoint.x, targetPoint.y + 2.4D, targetPoint.z,
                40, 0.8D, 1.0D, 0.8D, 0.0D
        );

        bloom(level, targetPoint.add(0.0D, 0.6D, 0.0D), 0.6D);
        ripple(level, targetPoint.add(0.0D, -0.6D, 0.0D), 1.7D);
    }

    /** Form 6 — a giant whirlpool; the finale turns it into a rising water tower. */
    public static void whirlpoolStep(ServerLevel level, Player player, double radius, double phase, boolean finale) {
        whirlpoolStep(new ServerVfxSink(level), player.position(), radius, phase, finale);
    }

    public static void whirlpoolStep(VfxSink sink, Vec3 center, double radius, double phase, boolean finale) {
        int arms = 4;

        for (int arm = 0; arm < arms; arm++) {
            double baseAngle = phase + arm * (TWO_PI / arms);
            List<Vec3> points = new ArrayList<>();

            for (int i = 0; i <= 14; i++) {
                double t = i / 14.0D;
                double r = radius * (1.0D - t * 0.75D);
                double angle = baseAngle + t * 3.4D;
                double y = 0.3D + t * t * (finale ? radius * 1.0D : radius * 0.35D);

                points.add(center.add(Math.cos(angle) * r, y, Math.sin(angle) * r));
            }

            ribbon(sink, points, finale ? 2.0D : 1.5D, 16);

            if (finale) {
                headCurl(sink, points);
            }
        }

        ripple(sink, center, radius);

        if (finale) {
            Vec3 top = center.add(0.0D, radius * 1.05D, 0.0D);
            foamBurst(sink, top, radius * 0.35D, 14);
            sink.particles(ParticleTypes.SPLASH, top.x, top.y, top.z, 30, 1.0D, 0.4D, 1.0D, 0.3D);
        }
    }

    /** Form 7 — a long piercing jet with ring ripples along it. */
    public static void dropRippleThrust(ServerLevel level, Player player, double range) {
        Vec3 origin = player.getEyePosition().add(0.0D, -0.3D, 0.0D);
        Vec3 direction = player.getLookAngle().normalize();

        List<Vec3> points = new ArrayList<>();

        for (double travelled = 0.5D; travelled <= range; travelled += range / 16.0D) {
            points.add(origin.add(direction.scale(travelled)));
        }

        ribbon(level, points, 1.2D, 15);
        sendRibbon(level, wrap(points, 0.6D, 0.0D, 4.0D), 0.4D, 16, STYLE_BODY);

        for (int i = 1; i <= 3; i++) {
            Vec3 at = origin.add(direction.scale(range * i / 3.0D));
            ring(level, at, direction, 0.55D + i * 0.35D, 0.8D, 14);
        }

        Vec3 end = origin.add(direction.scale(range));
        bloom(level, end, 0.7D);
        foamBurst(level, end, 0.8D, 12);
        level.sendParticles(ParticleTypes.SPLASH, end.x, end.y, end.z, 25, 0.45D, 0.35D, 0.45D, 0.15D);
    }

    /** Form 8 — a towering falling curtain, before the slam. */
    public static void waterfallCurtain(ServerLevel level, Player player, Vec3 center, double height) {
        Vec3 look = horizontalLook(player);
        Vec3 right = rightOf(look);

        for (int strand = -2; strand <= 2; strand++) {
            List<Vec3> points = new ArrayList<>();

            for (int i = 0; i <= 12; i++) {
                double t = i / 12.0D;

                points.add(center
                        .add(right.scale(strand * 0.7D * (1.0D - 0.3D * t)))
                        .add(look.scale(-1.0D + 1.4D * Math.sin(t * Math.PI * 0.5D)))
                        .add(0.0D, height * (1.0D - t) + 0.2D, 0.0D));
            }

            ribbon(level, points, strand == 0 ? 2.6D : 1.5D, 16);
        }

        foamBurst(level, center.add(0.0D, height, 0.0D), 1.4D, 12);
        level.sendParticles(
                ParticleTypes.FALLING_WATER,
                center.x, center.y + height * 0.5D, center.z,
                50, 1.4D, height * 0.4D, 1.4D, 0.0D
        );
    }

    /** Form 8 — the slam that ends the waterfall. */
    public static void waterfallImpact(ServerLevel level, Vec3 center, double radius) {
        waterfallImpact(new ServerVfxSink(level), center, radius);
    }

    public static void waterfallImpact(VfxSink sink, Vec3 center, double radius) {
        ring(sink, center.add(0.0D, 0.3D, 0.0D), UP, radius, 2.2D, 18);
        ring(sink, center.add(0.0D, 0.6D, 0.0D), UP, radius * 0.55D, 1.4D, 16);
        ripple(sink, center, radius);
        ripple(sink, center, radius * 0.55D);

        sink.particles(
                ParticleTypes.SPLASH,
                center.x, center.y + 0.1D, center.z,
                70, radius * 0.8D, 0.3D, radius * 0.8D, 0.3D
        );

        foamBurst(sink, center.add(0.0D, 0.4D, 0.0D), radius * 0.9D, 14);

        for (int i = 0; i < 20; i++) {
            double angle = i * 2.399963229728653D;
            double r = radius * (0.2D + (i % 6) * 0.13D);

            Vec3 point = center.add(Math.cos(angle) * r, 0.4D + (i % 5) * 0.5D, Math.sin(angle) * r);
            emit(sink, ModParticles.WATER_DROPLET, point, 0.2D);
        }
    }

    /** Form 9 — a long afterimage river behind a dashing player. */
    public static void splashingWaterFlowStep(ServerLevel level, Player player, int step) {
        Vec3 base = player.position();
        Vec3 look = horizontalLook(player);
        Vec3 right = rightOf(look);
        double sign = step % 2 == 0 ? 1.0D : -1.0D;

        List<Vec3> points = new ArrayList<>();

        for (int i = 0; i <= 10; i++) {
            double t = i / 10.0D;

            points.add(base
                    .add(look.scale(-3.0D + 3.4D * t))
                    .add(right.scale(sign * 0.55D * Math.sin(t * Math.PI * 2.0D)))
                    .add(0.0D, 0.4D + 0.5D * t, 0.0D));
        }

        sendRibbon(level, points, 1.7D, 16, STYLE_AFTERIMAGE);
        ribbon(level, points, 1.1D, 12);

        ripple(level, base, 1.0D);
        spray(level, base.add(0.0D, 0.2D, 0.0D), 6, 0.4D);
    }

    /** Form 10 — a towering water dragon coiling up around the player. */
    public static void constantFluxDragon(ServerLevel level, Player player, int hitIndex, double radius) {
        Vec3 look = horizontalLook(player);
        Vec3 right = rightOf(look);
        Vec3 center = player.position().add(0.0D, 0.3D, 0.0D);

        List<Vec3> body = new ArrayList<>();
        int segments = 22;
        double height = 2.4D + radius * 0.7D;

        for (int seg = 0; seg <= segments; seg++) {
            double t = seg / (double) segments;
            double angle = t * TWO_PI * 1.5D + hitIndex * 1.1D;
            double r = radius * (0.8D + 0.35D * t);

            body.add(center
                    .add(right.scale(Math.cos(angle) * r))
                    .add(look.scale(Math.sin(angle) * r + t * radius * 0.8D))
                    .add(0.0D, 0.3D + t * height, 0.0D));
        }

        ribbon(level, body, 2.0D + hitIndex * 0.2D, 20);
        headCurl(level, body);
        foamBurst(level, body.get(body.size() - 1), 0.8D, 10);

        ripple(level, player.position(), radius);
    }

    /** Form 10 finale — the dragon dives forward out of the coil. */
    public static void dragonDive(ServerLevel level, Player player, double range) {
        Vec3 look = horizontalLook(player);
        Vec3 right = rightOf(look);
        Vec3 start = player.position().add(0.0D, 3.5D, 0.0D);

        List<Vec3> points = new ArrayList<>();
        int samples = 18;

        for (int i = 0; i <= samples; i++) {
            double t = i / (double) samples;

            points.add(start
                    .add(look.scale(range * t))
                    .add(right.scale(1.1D * Math.sin(t * TWO_PI * 1.5D)))
                    .add(0.0D, -3.1D * Math.sin(t * Math.PI * 0.5D), 0.0D));
        }

        ribbon(level, points, 3.0D, 22);
        headCurl(level, points);
        waterfallImpact(level, player.position().add(look.scale(range)), 2.5D);
    }

    /** Form 11 — calm, glassy rings that hang around the player. */
    public static void deadCalmDome(ServerLevel level, Player player, double radius) {
        deadCalmDome(new ServerVfxSink(level), player.position(), radius);
    }

    public static void deadCalmDome(VfxSink sink, Vec3 position, double radius) {
        Vec3 center = position.add(0.0D, 1.0D, 0.0D);

        for (int ring = 0; ring < 4; ring++) {
            double ringRadius = radius * (0.55D + ring * 0.15D);
            double y = 1.7D - ring * 0.65D;
            List<Vec3> points = new ArrayList<>();

            for (int i = 0; i <= 20; i++) {
                double angle = (i / 20.0D) * TWO_PI * 0.95D + ring * 0.9D;
                points.add(center.add(Math.cos(angle) * ringRadius, y, Math.sin(angle) * ringRadius));
            }

            sendRibbon(sink, points, 1.2D, 34, STYLE_AFTERIMAGE);
        }
        ripple(sink, position, radius);
    }

    /** Form 11 — the calm breaks: a giant flat ring of water bursts outward. */
    public static void deadCalmShatter(ServerLevel level, Player player, double radius) {
        deadCalmShatter(new ServerVfxSink(level), player.position(), radius);
    }

    public static void deadCalmShatter(VfxSink sink, Vec3 position, double radius) {
        Vec3 center = position.add(0.0D, 0.9D, 0.0D);

        ring(sink, center, UP, radius * 0.9D, 2.4D, 18);
        ring(sink, center.add(0.0D, 0.8D, 0.0D), UP, radius * 0.55D, 1.4D, 16);
        ripple(sink, position, radius);
        ripple(sink, position, radius * 0.6D);

        sink.particles(
                ParticleTypes.SPLASH,
                center.x, center.y, center.z,
                (int) Math.round(20 + radius * 6), radius * 0.8D, 0.4D, radius * 0.8D, 0.3D
        );

        foamBurst(sink, center, radius * 0.9D, 14);
        bloom(sink, center, 1.1D);
    }

    /**
     * One water stroke (strip, helix streams, shards) along {@code points},
     * tail first. For client-built forms (charge, dragon) that draw their own
     * shapes from a single fx event.
     */
    public static void stroke(VfxSink sink, List<Vec3> points, double width, int lifetime, boolean head) {
        ribbon(sink, points, width, lifetime);
        if (head && points.size() >= 2) {
            headCurl(sink, points);
        }
    }

    /** Foam, curl, shards and spray at the leading end of a stroke. */
    public static void headSpray(VfxSink sink, List<Vec3> points) {
        if (points.size() >= 2) {
            headCurl(sink, points);
        }
    }

    /** Ghost (glow only) stroke, like the Dead Calm rings. */
    public static void afterimage(VfxSink sink, List<Vec3> points, double width, int lifetime) {
        sendRibbon(sink, points, width, lifetime, STYLE_AFTERIMAGE);
    }

    /** Big impact: cube burst + ground ring + foam + shards. */
    public static void splashBurst(VfxSink sink, Vec3 center, double radius, int count) {
        foamBurst(sink, center, radius, count);
    }

    /** Points of a horizontal crescent around {@code origin}, tail first. */
    private static List<Vec3> crescent(Vec3 origin, Vec3 look, double radius, double spanDegrees, int side, double lift, double drop) {
        Vec3 right = rightOf(look);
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

    /** Hit feedback on a struck target. */
    public static void impact(ServerLevel level, LivingEntity target) {
        Vec3 center = target.position().add(0.0D, target.getBbHeight() * 0.55D, 0.0D);

        // Blue and white cubes burst out of the target, with pixel foam and shards.
        sendShape(level, center, center.add(UP), 0.45D, 12, STYLE_BURST);
        level.sendParticles(ModParticles.WATER_FOAM, center.x, center.y, center.z, 1, 0.2D, 0.2D, 0.2D, 0.03D);
        shards(level, center, 5, 0.3D);
        spray(level, center, 5, 0.25D);
        level.sendParticles(ParticleTypes.BUBBLE, center.x, center.y, center.z, 5, 0.25D, 0.25D, 0.25D, 0.1D);

        level.sendParticles(
                ParticleTypes.CRIT,
                center.x, center.y, center.z,
                4, 0.2D, 0.15D, 0.2D, 0.15D
        );
    }

    // =========================================================================
    // Shared helpers
    // =========================================================================

    public static void ripple(ServerLevel level, Vec3 center, double radius) {
        ripple(new ServerVfxSink(level), center, radius);
    }

    public static void ripple(VfxSink sink, Vec3 center, double radius) {
        double y = center.y + 0.05D;

        // A ring of cubes that hops outward along the ground.
        Vec3 ground = new Vec3(center.x, y, center.z);
        sendShape(sink, ground, ground.add(UP), Math.max(1.2D, radius), 16, STYLE_RING);

        sink.particles(
                ParticleTypes.SPLASH,
                center.x, y, center.z,
                10, radius * 0.5D, 0.04D, radius * 0.5D, 0.03D
        );
    }

    public static void spray(ServerLevel level, Vec3 position, int count, double spread) {
        spray(new ServerVfxSink(level), position, count, spread);
    }

    public static void spray(VfxSink sink, Vec3 position, int count, double spread) {
        sink.particles(
                ModParticles.WATER_DROPLET,
                position.x, position.y, position.z,
                count, spread, spread * 0.8D, spread, 0.12D
        );
        sink.particles(
                ParticleTypes.SPLASH,
                position.x, position.y, position.z,
                Math.max(3, count / 2), spread, spread * 0.6D, spread, 0.09D
        );
    }

    public static void sound(ServerLevel level, Player player, SoundEvent event, float volume, float pitch) {
        level.playSound(null, player.getX(), player.getY(), player.getZ(), event, SoundSource.PLAYERS, volume, pitch);
    }

    public static void sound(ServerLevel level, Player player, Holder<SoundEvent> event, float volume, float pitch) {
        sound(level, player, event.value(), volume, pitch);
    }

    public static Vec3 horizontalLook(Player player) {
        return HitShape.horizontalLook(player);
    }

    // =========================================================================
    // Primitives
    // =========================================================================

    /**
     * One stroke of water: the ribbon body plus a light layer of accents.
     * Foam clings to the outside of the curve, droplets break off behind it.
     */
    private static void ribbon(ServerLevel level, List<Vec3> points, double width, int lifetime) {
        ribbon(new ServerVfxSink(level), points, width, lifetime);
    }

    private static void ribbon(VfxSink sink, List<Vec3> points, double width, int lifetime) {
        int size = points.size();

        if (size < 2) {
            return;
        }

        sendRibbon(sink, points, width, lifetime, STYLE_BODY);

        // Two thin streams of water spiral around the main stroke.
        double wrapRadius = width * GRAND_WIDTH * 0.55D;
        sendRibbon(sink, wrap(points, wrapRadius, 0.0D, 2.5D), width * 0.28D, lifetime + 3, STYLE_BODY);
        sendRibbon(sink, wrap(points, wrapRadius * 0.85D, Math.PI, 2.0D), width * 0.22D, lifetime + 5, STYLE_BODY);

        // Foam puffs and spray dots are drawn by the client renderer along the
        // outer edge; particles only add a few droplets breaking off.
        Vec3 center = centroid(points);
        double edge = width * GRAND_WIDTH * 0.5D;

        for (int i = 1; i < size; i++) {
            Vec3 point = points.get(i);
            Vec3 out = outward(point, center);

            if (i % 4 == 1) {
                emit(sink, ModParticles.WATER_DROPLET, point.add(out.scale(edge * 0.9D)), 0.25D);
            }

            if (i % 2 == 0) {
                // Pixel shards flung off the edge of the stroke.
                Vec3 at = point.add(out.scale(edge * 0.6D));
                sink.particles(ModParticles.WATER_STREAK, at.x, at.y, at.z, i % 6 == 0 ? 2 : 1, 0.15D, 0.15D, 0.15D, 0.40D);
            }
        }
    }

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

            out.add(point
                    .add(normal.scale(Math.cos(angle) * r))
                    .add(binormal.scale(Math.sin(angle) * r)));
        }

        return out;
    }

    /** Evenly re-samples a polyline by index. */
    private static List<Vec3> resample(List<Vec3> curve, int count) {
        List<Vec3> out = new ArrayList<>(count);
        int last = curve.size() - 1;

        for (int i = 0; i < count; i++) {
            double f = i * last / (double) (count - 1);
            int a = (int) Math.floor(f);
            int b = Math.min(last, a + 1);
            double k = f - a;
            out.add(curve.get(a).add(curve.get(b).subtract(curve.get(a)).scale(k)));
        }

        return out;
    }

    /** Big rolling curl and spray at the leading end of a stroke. */
    private static void headCurl(ServerLevel level, List<Vec3> points) {
        headCurl(new ServerVfxSink(level), points);
    }

    private static void headCurl(VfxSink sink, List<Vec3> points) {
        Vec3 head = points.get(points.size() - 1);

        // Pixel foam bursting at the head, shards flying off it.
        sink.particles(ModParticles.WATER_FOAM, head.x, head.y, head.z, 2, 0.25D, 0.2D, 0.25D, 0.03D);
        sink.particles(ModParticles.WATER_CURL, head.x, head.y, head.z, 1, 0.2D, 0.2D, 0.2D, 0.0D);
        shards(sink, head, 4, 0.35D);
        spray(sink, head, 5, 0.3D);
    }

    /** A closed loop of water around {@code axis}, e.g. a splash ring or a ripple halo. */
    private static void ring(ServerLevel level, Vec3 center, Vec3 axis, double radius, double width, int lifetime) {
        ring(new ServerVfxSink(level), center, axis, radius, width, lifetime);
    }

    private static void ring(VfxSink sink, Vec3 center, Vec3 axis, double radius, double width, int lifetime) {
        Vec3 n = axis.normalize();
        Vec3 a = Math.abs(n.y) > 0.9D ? new Vec3(1.0D, 0.0D, 0.0D) : n.cross(UP).normalize();
        Vec3 b = n.cross(a).normalize();

        List<Vec3> points = new ArrayList<>();
        int samples = 16;

        for (int i = 0; i <= samples; i++) {
            double angle = (i / (double) samples) * TWO_PI * 0.97D;
            points.add(center.add(a.scale(Math.cos(angle) * radius)).add(b.scale(Math.sin(angle) * radius)));
        }

        ribbon(sink, points, width, lifetime);
    }

    /** Sends one ribbon body to clients near it. */
    private static void sendRibbon(ServerLevel level, List<Vec3> points, double width, int lifetime, int style) {
        sendRibbon(new ServerVfxSink(level), points, width, lifetime, style);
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

        WaterRibbonPayload payload = new WaterRibbonPayload(
                data,
                (float) (width * GRAND_WIDTH),
                lifetime + GRAND_LINGER,
                style
        );
        sink.ribbon(payload, points.get(size / 2));
    }

    /** Burst of cubes and pixel foam, used for impacts and shockwaves. */
    private static void foamBurst(ServerLevel level, Vec3 center, double radius, int count) {
        foamBurst(new ServerVfxSink(level), center, radius, count);
    }

    private static void foamBurst(VfxSink sink, Vec3 center, double radius, int count) {
        sendShape(sink, center, center.add(UP), Math.min(1.4D, 0.3D + radius * 0.3D), 16, STYLE_BURST);
        sendShape(sink, center, center.add(UP), radius, 14, STYLE_RING);

        for (int i = 0; i < count; i += 4) {
            double angle = (i / (double) count) * TWO_PI;
            Vec3 point = center.add(Math.cos(angle) * radius, 0.05D, Math.sin(angle) * radius);
            emit(sink, ModParticles.WATER_FOAM, point, 0.10D);
        }

        shards(sink, center, count / 3, radius * 0.3D);
    }

    /** Pixel shards flying outward fast from {@code center}. */
    private static void shards(ServerLevel level, Vec3 center, int count, double spread) {
        shards(new ServerVfxSink(level), center, count, spread);
    }

    private static void shards(VfxSink sink, Vec3 center, int count, double spread) {
        sink.particles(ModParticles.WATER_STREAK, center.x, center.y, center.z, count, spread, spread * 0.7D, spread, 0.55D);
    }

    /** Sends a curve-less shape (cube burst or ground ring): centre, axis point, radius. */
    private static void sendShape(ServerLevel level, Vec3 center, Vec3 axisPoint, double radius, int lifetime, int style) {
        sendShape(new ServerVfxSink(level), center, axisPoint, radius, lifetime, style);
    }

    private static void sendShape(VfxSink sink, Vec3 center, Vec3 axisPoint, double radius, int lifetime, int style) {
        WaterRibbonPayload payload = new WaterRibbonPayload(
                new float[]{
                        (float) center.x, (float) center.y, (float) center.z,
                        (float) axisPoint.x, (float) axisPoint.y, (float) axisPoint.z
                },
                (float) radius,
                lifetime,
                style
        );
        sink.ribbon(payload, center);
    }

    private static void emit(ServerLevel level, ParticleOptions type, Vec3 point, double jitter) {
        emit(new ServerVfxSink(level), type, point, jitter);
    }

    private static void emit(VfxSink sink, ParticleOptions type, Vec3 point, double jitter) {
        sink.particles(type, point.x, point.y, point.z, 1, jitter, jitter, jitter, 0.0D);
    }


    /** Pop of pixel sparks and shards (no soft glow). */
    private static void bloom(ServerLevel level, Vec3 center, double spread) {
        bloom(new ServerVfxSink(level), center, spread);
    }

    private static void bloom(VfxSink sink, Vec3 center, double spread) {
        shards(sink, center, 4, spread * 0.5D);
        sink.particles(
                ModParticles.WATER_SPARK,
                center.x, center.y, center.z,
                6, spread, spread, spread, 0.12D
        );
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

    private static Vec3 rightOf(Vec3 look) {
        return new Vec3(-look.z, 0.0D, look.x);
    }
}
