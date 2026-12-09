package com.kimetsu.eternalnight.client;

import com.kimetsu.eternalnight.network.WaterRibbonPayload;

import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents;

import com.mojang.blaze3d.vertex.VertexConsumer;

import net.minecraft.Util;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

import org.joml.Matrix4f;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/**
 * Draws Water Breathing strokes in a woodblock-print style.
 *
 * <p>A stroke has two layers:</p>
 * <ol>
 *     <li><b>Strands</b>: a camera-facing strip textured with a bundle of long
 *     parallel strands (navy contours, banded blues, white highlight lines).
 *     The texture has three zones: a tail where the strands start at different
 *     points, a body that is identical in every column, and a rounded head.
 *     The tail and head are mapped to a fixed length in world units, so they
 *     keep their proportions; only the body zone stretches, and stretching it
 *     changes nothing because it has no detail along its length.</li>
 *     <li><b>Foam puffs</b>: round cloud puffs (white, dark outline, spiral,
 *     shaded underside) drawn as billboards along the outer edge of the curve,
 *     with a bigger cluster at the head and small spray dots around them. They
 *     are pinned to world distance along the curve, so they stay round and do
 *     not slide while the stroke grows.</li>
 * </ol>
 *
 * <p>The server sends a coarse curve in swing order (tail first, head last).
 * The client smooths it with Catmull-Rom, then over the stroke's life the head
 * races along the curve, the body holds, and the tail chases the head away.</p>
 */
public final class WaterRibbonRenderer {

    /** Style ids carried in {@link WaterRibbonPayload#style()}. */
    public static final int STYLE_BODY = 0;
    public static final int STYLE_AFTERIMAGE = 1;

    private static final ResourceLocation STRANDS_TEXTURE = ResourceLocation.fromNamespaceAndPath(
            "kimetsu",
            "textures/particle/water_strands.png"
    );

    private static final ResourceLocation PUFF_TEXTURE = ResourceLocation.fromNamespaceAndPath(
            "kimetsu",
            "textures/particle/water_puff.png"
    );

    /*
     * Solid strokes and puffs use the entity cutout pipeline: it writes depth,
     * so clouds and other late passes cannot paint over the stroke, and every
     * vertex carries an up-facing normal, which the entity lighting treats as
     * fully lit (no grey shading from any angle).
     *
     * Afterimages are see-through, so they use the translucent beacon-beam
     * pipeline (no lighting, no depth write) and are drawn last.
     */
    private static final RenderType STRANDS_TYPE = RenderType.entityCutoutNoCull(STRANDS_TEXTURE);
    private static final RenderType AFTERIMAGE_TYPE = RenderType.beaconBeam(STRANDS_TEXTURE, true);
    private static final RenderType PUFF_TYPE = RenderType.entityCutoutNoCull(PUFF_TEXTURE);

    /*
     * Zones of water_strands.png (512 x 128) along U, and their natural length
     * in multiples of the strip width (zone pixels / bundle height of ~108 px).
     */
    private static final float TAIL_U = 288.0F / 512.0F;
    private static final float HEAD_U = 448.0F / 512.0F;
    private static final float TAIL_LENGTH = 2.7F;
    private static final float HEAD_LENGTH = 0.6F;

    /** water_puff.png holds four 64 x 64 cells: three puffs and a spray dot. */
    private static final int PUFF_CELLS = 4;
    private static final int DOT_CELL = 3;

    /** Strokes narrower than this get no puffs (helix side-streams, thin jets). */
    private static final float MIN_PUFF_WIDTH = 1.2F;

    /** Catmull-Rom samples inserted between two server points. */
    private static final int SUBDIVISIONS = 5;

    /** Target length of one strip segment, in blocks. */
    private static final float SEGMENT_LENGTH = 0.2F;

    /** Ribbons further than this from the camera are skipped. */
    private static final double MAX_RENDER_DISTANCE_SQR = 96.0D * 96.0D;

    /** Hard cap so a spammed form cannot flood the renderer. */
    private static final int MAX_ACTIVE = 160;

    private static final Vec3 UP = new Vec3(0.0D, 1.0D, 0.0D);

    private static final List<Ribbon> ACTIVE = new ArrayList<>();
    private static final Matrix4f MATRIX = new Matrix4f();

    /** Camera axes for the frame being drawn (puff billboards). */
    private static Vec3 cameraLeft = new Vec3(1.0D, 0.0D, 0.0D);
    private static Vec3 cameraUp = UP;
    private static Vec3 cameraPosition = Vec3.ZERO;

    private static int nextSeed = 0;

    private WaterRibbonRenderer() {
    }

    public static void register() {
        WorldRenderEvents.END_MAIN.register(context -> {
            if (ACTIVE.isEmpty()) {
                return;
            }

            MultiBufferSource consumers = context.consumers();

            if (consumers == null) {
                return;
            }

            Minecraft client = Minecraft.getInstance();

            if (client.level == null || client.gameRenderer == null) {
                return;
            }

            Camera mainCamera = client.gameRenderer.getMainCamera();
            Vec3 camera = mainCamera.getPosition();
            Vector3f left = mainCamera.getLeftVector();
            Vector3f up = mainCamera.getUpVector();
            cameraLeft = new Vec3(left.x(), left.y(), left.z());
            cameraUp = new Vec3(up.x(), up.y(), up.z());
            cameraPosition = camera;

            MATRIX.identity().translate(
                    (float) -camera.x,
                    (float) -camera.y,
                    (float) -camera.z
            );

            long now = Util.getMillis();
            List<Frame> frames = new ArrayList<>(ACTIVE.size());

            for (Ribbon ribbon : ACTIVE) {
                if (ribbon.center.distanceToSqr(camera) <= MAX_RENDER_DISTANCE_SQR) {
                    Frame frame = frame(ribbon, now);

                    if (frame != null) {
                        frames.add(frame);
                    }
                }
            }

            if (frames.isEmpty()) {
                return;
            }

            VertexConsumer strands = consumers.getBuffer(STRANDS_TYPE);

            for (Frame frame : frames) {
                if (frame.ribbon.style != STYLE_AFTERIMAGE) {
                    renderStrands(strands, camera, frame);
                }
            }

            VertexConsumer puffs = consumers.getBuffer(PUFF_TYPE);

            for (Frame frame : frames) {
                if (frame.ribbon.style != STYLE_AFTERIMAGE && frame.width >= MIN_PUFF_WIDTH) {
                    renderPuffs(puffs, camera, frame);
                }
            }

            VertexConsumer afterimages = consumers.getBuffer(AFTERIMAGE_TYPE);

            for (Frame frame : frames) {
                if (frame.ribbon.style == STYLE_AFTERIMAGE) {
                    renderStrands(afterimages, camera, frame);
                }
            }
        });
    }

    public static void add(WaterRibbonPayload payload) {
        float[] raw = payload.points();

        if (raw.length < 6 || raw.length % 3 != 0) {
            return;
        }

        if (ACTIVE.size() >= MAX_ACTIVE) {
            ACTIVE.remove(0);
        }

        List<Vec3> control = new ArrayList<>(raw.length / 3);

        for (int i = 0; i + 2 < raw.length; i += 3) {
            control.add(new Vec3(raw[i], raw[i + 1], raw[i + 2]));
        }

        List<Vec3> smooth = catmullRom(control);
        Vec3 center = centroid(smooth);

        ACTIVE.add(new Ribbon(
                smooth.toArray(new Vec3[0]),
                cumulativeLength(smooth),
                center,
                Math.max(0.05F, payload.width()),
                Math.max(2, payload.lifetime()),
                payload.style(),
                Util.getMillis(),
                nextSeed++
        ));
    }

    public static void tick() {
        long now = Util.getMillis();
        Iterator<Ribbon> iterator = ACTIVE.iterator();

        while (iterator.hasNext()) {
            if (iterator.next().expired(now)) {
                iterator.remove();
            }
        }
    }

    public static void clear() {
        ACTIVE.clear();
    }

    // -------------------------------------------------------------------------
    // Timing
    // -------------------------------------------------------------------------

    /** Where the visible part of a ribbon is this frame, or null if nothing shows. */
    private static Frame frame(Ribbon ribbon, long now) {
        int count = ribbon.points.length;

        if (count < 2) {
            return null;
        }

        float total = ribbon.length[count - 1];

        if (total <= 1.0E-4F) {
            return null;
        }

        float progress = (now - ribbon.start) / (ribbon.lifetime * 50.0F);

        if (progress < 0.0F || progress >= 1.0F) {
            return null;
        }

        // Head races out during the first 28% of life, then the tail chases it.
        float head = easeOutCubic(Mth.clamp(progress / 0.28F, 0.0F, 1.0F)) * total;
        float tail = easeInQuad(Mth.clamp((progress - 0.42F) / 0.58F, 0.0F, 1.0F)) * total;

        if (head - tail < 0.05F) {
            return null;
        }

        boolean afterimage = ribbon.style == STYLE_AFTERIMAGE;
        float alpha = (afterimage ? 0.55F : 1.0F) * (1.0F - Mth.clamp((progress - 0.82F) / 0.18F, 0.0F, 1.0F));

        // Width swells as the stroke lands, then thins while it drains away.
        float swell = 0.9F + 0.15F * Mth.sin(Mth.clamp(progress / 0.5F, 0.0F, 1.0F) * Mth.PI);

        return new Frame(ribbon, tail, head, ribbon.width * swell, alpha);
    }

    // -------------------------------------------------------------------------
    // Strands
    // -------------------------------------------------------------------------

    private static void renderStrands(VertexConsumer buffer, Vec3 camera, Frame frame) {
        float visible = frame.head - frame.tail;
        float tailLength = Math.min(TAIL_LENGTH * frame.width, visible * 0.5F);
        float headLength = Math.min(HEAD_LENGTH * frame.width, visible * 0.25F);
        float tailEnd = frame.tail + tailLength;
        float headStart = frame.head - headLength;

        // Sample positions, with exact breaks where the texture zones change.
        int steps = Mth.clamp(Mth.ceil(visible / SEGMENT_LENGTH), 8, 200);
        List<Float> stops = new ArrayList<>(steps + 3);

        for (int i = 0; i <= steps; i++) {
            stops.add(frame.tail + visible * i / steps);
        }

        stops.add(tailEnd);
        stops.add(headStart);
        stops.sort(Float::compare);

        // Afterimages are a paler, icier copy of the stroke.
        boolean afterimage = frame.ribbon.style == STYLE_AFTERIMAGE;
        float red = afterimage ? 0.80F : 1.0F;
        float green = afterimage ? 0.92F : 1.0F;

        Vec3 previousPoint = null;
        Vec3 previousSide = null;
        float previousU = 0.0F;
        float previousS = -1.0F;

        for (float s : stops) {
            if (previousS >= 0.0F && s - previousS < 1.0E-4F) {
                continue;
            }

            float u;

            if (s <= tailEnd) {
                u = TAIL_U * (s - frame.tail) / Math.max(1.0E-4F, tailLength);
            } else if (s >= headStart) {
                u = HEAD_U + (1.0F - HEAD_U) * (s - headStart) / Math.max(1.0E-4F, headLength);
            } else {
                u = Mth.lerp((s - tailEnd) / Math.max(1.0E-4F, headStart - tailEnd), TAIL_U, HEAD_U);
            }

            Vec3 point = pointAt(frame.ribbon, s);
            float local = (s - frame.tail) / visible;
            float halfWidth = frame.width * 0.5F * (0.75F + 0.25F * smoothstep(0.0F, 0.35F, local));
            Vec3 side = sideAt(frame.ribbon, s, point, camera).scale(halfWidth);

            if (previousPoint != null) {
                strandQuad(buffer, previousPoint, point, previousSide, side, previousU, u, frame.alpha, red, green);
            }

            previousPoint = point;
            previousSide = side;
            previousU = u;
            previousS = s;
        }
    }

    private static void strandQuad(
            VertexConsumer buffer,
            Vec3 from,
            Vec3 to,
            Vec3 sideFrom,
            Vec3 sideTo,
            float uFrom,
            float uTo,
            float alpha,
            float red,
            float green
    ) {
        Vec3 a = from.add(sideFrom);
        Vec3 b = from.subtract(sideFrom);
        Vec3 c = to.subtract(sideTo);
        Vec3 d = to.add(sideTo);

        // Keep sampling just inside the texture so clamped edges never bleed.
        float u0 = Mth.clamp(uFrom, 0.002F, 0.998F);
        float u1 = Mth.clamp(uTo, 0.002F, 0.998F);

        quad(buffer, a, b, c, d, u0, u1, 0.0F, 1.0F, red, green, alpha);
    }

    // -------------------------------------------------------------------------
    // Foam puffs
    // -------------------------------------------------------------------------

    private static void renderPuffs(VertexConsumer buffer, Vec3 camera, Frame frame) {
        Ribbon ribbon = frame.ribbon;
        float width = frame.width;
        float visible = frame.head - frame.tail;
        float tailLength = Math.min(TAIL_LENGTH * width, visible * 0.5F);
        float spacing = 0.34F * width;
        float edge = width * 0.5F;

        int first = Mth.ceil((frame.tail + tailLength * 0.35F) / spacing);
        int last = Mth.floor(frame.head / spacing);

        // Outer row first, so the main row overlaps it.
        for (int pass = 0; pass < 2; pass++) {
            for (int k = first; k <= last; k++) {
                float h1 = hash(ribbon.seed, k, 1);
                float h2 = hash(ribbon.seed, k, 2);
                float h3 = hash(ribbon.seed, k, 3);

                if (pass == 0 && h3 < 0.5F) {
                    continue;
                }

                float s = k * spacing + (h1 - 0.5F) * 0.3F * spacing;

                if (s < frame.tail || s > frame.head) {
                    continue;
                }

                // Puffs bloom just behind the head and shrink as the tail reaches them.
                float grow = smoothstep(0.0F, 0.6F * width, frame.head - s)
                        * smoothstep(0.0F, 0.9F * width, s - (frame.tail + tailLength * 0.25F));
                float radius = width * (0.13F + 0.09F * h2) * grow * (pass == 0 ? 0.8F : 1.0F);

                if (radius < 0.03F) {
                    continue;
                }

                Vec3 point = pointAt(ribbon, s);
                Vec3 side = sideAt(ribbon, s, point, camera);
                float out = edge * 0.78F + radius * (pass == 0 ? 1.15F : 0.2F) + (h3 - 0.5F) * 0.06F * width;

                float pull = width * (pass == 0 ? 0.03F : 0.06F) + 0.012F * Math.floorMod(k, 5);
                puff(buffer, point.add(side.scale(out)), radius, (int) (h1 * 3.0F) % 3, h2 * Mth.TWO_PI, pull, frame.alpha);

                // Spray: a few small dots thrown off beyond the foam.
                if (pass == 1 && h3 > 0.55F) {
                    float h4 = hash(ribbon.seed, k, 4);
                    float dot = width * (0.03F + 0.03F * h4) * grow;
                    Vec3 tangent = tangentAt(ribbon, s);
                    Vec3 at = point
                            .add(side.scale(out + radius * 1.6F + h4 * 0.35F * width))
                            .add(tangent.scale((h1 - 0.5F) * spacing));

                    puff(buffer, at, dot, DOT_CELL, 0.0F, width * 0.09F, frame.alpha);
                }
            }
        }

        // Big cluster riding the head.
        float headGrow = smoothstep(0.0F, 0.15F, visible / Math.max(1.0E-4F, ribbon.length[ribbon.length.length - 1]));
        Vec3 head = pointAt(ribbon, frame.head);
        Vec3 tangent = tangentAt(ribbon, frame.head);
        Vec3 side = sideAt(ribbon, frame.head, head, camera);

        float[][] cluster = {
                // forward, outward, radius (all in strip widths)
                {-0.30F, 0.55F, 0.20F},
                {-0.05F, 0.42F, 0.25F},
                {0.18F, 0.18F, 0.22F},
                {0.24F, -0.12F, 0.17F},
                {0.05F, -0.32F, 0.15F},
                {0.12F, 0.62F, 0.12F},
        };

        for (int i = 0; i < cluster.length; i++) {
            float[] c = cluster[i];
            float radius = c[2] * width * headGrow;

            if (radius < 0.03F) {
                continue;
            }

            Vec3 at = head
                    .add(tangent.scale(c[0] * width))
                    .add(side.scale(c[1] * width));

            puff(buffer, at, radius, i % 3, hash(ribbon.seed, i, 9) * Mth.TWO_PI, width * 0.12F + 0.015F * i, frame.alpha);
        }
    }

    /**
     * One camera-facing puff quad, pulled {@code pull} blocks towards the camera
     * so it sits in front of the strip (and of earlier puffs) instead of z-fighting.
     */
    private static void puff(VertexConsumer buffer, Vec3 center, float radius, int cell, float angle, float pull, float alpha) {
        Vec3 toCamera = cameraPosition.subtract(center);

        if (toCamera.lengthSqr() > 1.0E-6D) {
            center = center.add(toCamera.normalize().scale(Math.min(pull, toCamera.length() * 0.5D)));
        }

        float cos = Mth.cos(angle) * radius;
        float sin = Mth.sin(angle) * radius;

        Vec3 x = cameraLeft.scale(cos).add(cameraUp.scale(sin));
        Vec3 y = cameraUp.scale(cos).subtract(cameraLeft.scale(sin));

        float u0 = (cell + 0.01F) / PUFF_CELLS;
        float u1 = (cell + 0.99F) / PUFF_CELLS;

        Vec3 a = center.add(x).add(y);
        Vec3 b = center.add(x).subtract(y);
        Vec3 c = center.subtract(x).subtract(y);
        Vec3 d = center.subtract(x).add(y);

        quad(buffer, a, b, c, d, u0, u1, 0.01F, 0.99F, 1.0F, 1.0F, alpha);
    }

    /**
     * Emits quad a-b-c-d (a, d on the {@code v0} edge; a, b on the {@code u0}
     * edge), wound so that it always faces the camera.
     *
     * <p>The no-cull entity pipeline lights back faces with the light inverted,
     * which turns half of all strokes dark grey. Facing the camera, the
     * up-facing normal is always fully lit.</p>
     */
    private static void quad(
            VertexConsumer buffer,
            Vec3 a, Vec3 b, Vec3 c, Vec3 d,
            float u0, float u1, float v0, float v1,
            float red, float green, float alpha
    ) {
        Vec3 normal = b.subtract(a).cross(c.subtract(a));

        if (normal.dot(cameraPosition.subtract(a)) >= 0.0D) {
            vertex(buffer, a, u0, v0, red, green, alpha);
            vertex(buffer, b, u0, v1, red, green, alpha);
            vertex(buffer, c, u1, v1, red, green, alpha);
            vertex(buffer, d, u1, v0, red, green, alpha);
        } else {
            vertex(buffer, a, u0, v0, red, green, alpha);
            vertex(buffer, d, u1, v0, red, green, alpha);
            vertex(buffer, c, u1, v1, red, green, alpha);
            vertex(buffer, b, u0, v1, red, green, alpha);
        }
    }

    private static void vertex(VertexConsumer buffer, Vec3 position, float u, float v, float red, float green, float alpha) {
        buffer.addVertex(MATRIX, (float) position.x, (float) position.y, (float) position.z)
                .setColor(red, green, 1.0F, alpha)
                .setUv(u, v)
                .setLight(LightTexture.FULL_BRIGHT)
                .setOverlay(OverlayTexture.NO_OVERLAY)
                .setNormal(0.0F, 1.0F, 0.0F);
    }

    // -------------------------------------------------------------------------
    // Curve queries (by distance along the smoothed curve)
    // -------------------------------------------------------------------------

    /** Index of the segment that contains distance {@code s}. */
    private static int segmentAt(float[] length, float s) {
        int low = 0;
        int high = length.length - 2;

        while (low < high) {
            int mid = (low + high + 1) >>> 1;

            if (length[mid] <= s) {
                low = mid;
            } else {
                high = mid - 1;
            }
        }

        return low;
    }

    private static Vec3 pointAt(Ribbon ribbon, float s) {
        int i = segmentAt(ribbon.length, s);
        float span = ribbon.length[i + 1] - ribbon.length[i];
        float k = span <= 1.0E-6F ? 0.0F : Mth.clamp((s - ribbon.length[i]) / span, 0.0F, 1.0F);
        return lerp(ribbon.points[i], ribbon.points[i + 1], k);
    }

    private static Vec3 tangentAt(Ribbon ribbon, float s) {
        int i = segmentAt(ribbon.length, s);
        Vec3 previous = ribbon.points[Math.max(0, i - 1)];
        Vec3 next = ribbon.points[Math.min(ribbon.points.length - 1, i + 2)];
        Vec3 tangent = next.subtract(previous);

        return tangent.lengthSqr() < 1.0E-8D ? new Vec3(1.0D, 0.0D, 0.0D) : tangent.normalize();
    }

    /**
     * Unit camera-facing side vector, flipped so that +side (texture top, the
     * foam edge) points away from the ribbon's centre.
     */
    private static Vec3 sideAt(Ribbon ribbon, float s, Vec3 point, Vec3 camera) {
        Vec3 tangent = tangentAt(ribbon, s);
        Vec3 side = tangent.cross(camera.subtract(point));

        if (side.lengthSqr() < 1.0E-8D) {
            side = tangent.cross(UP);
        }

        if (side.lengthSqr() < 1.0E-8D) {
            side = UP;
        }

        side = side.normalize();

        Vec3 outward = point.subtract(ribbon.center);

        // Straight strokes have no "outside": keep the foam on top instead.
        if (outward.lengthSqr() < 0.04D || Math.abs(outward.normalize().dot(tangent)) > 0.9D) {
            outward = UP;
        }

        if (side.dot(outward) < 0.0D) {
            side = side.scale(-1.0D);
        }

        return side;
    }

    // -------------------------------------------------------------------------
    // Curve helpers
    // -------------------------------------------------------------------------

    private static List<Vec3> catmullRom(List<Vec3> control) {
        int n = control.size();

        if (n < 3) {
            return new ArrayList<>(control);
        }

        List<Vec3> out = new ArrayList<>((n - 1) * SUBDIVISIONS + 1);

        for (int i = 0; i < n - 1; i++) {
            Vec3 p0 = control.get(Math.max(0, i - 1));
            Vec3 p1 = control.get(i);
            Vec3 p2 = control.get(i + 1);
            Vec3 p3 = control.get(Math.min(n - 1, i + 2));

            for (int k = 0; k < SUBDIVISIONS; k++) {
                double t = k / (double) SUBDIVISIONS;
                out.add(catmullRomPoint(p0, p1, p2, p3, t));
            }
        }

        out.add(control.get(n - 1));
        return out;
    }

    private static Vec3 catmullRomPoint(Vec3 p0, Vec3 p1, Vec3 p2, Vec3 p3, double t) {
        double t2 = t * t;
        double t3 = t2 * t;

        return new Vec3(
                cr(p0.x, p1.x, p2.x, p3.x, t, t2, t3),
                cr(p0.y, p1.y, p2.y, p3.y, t, t2, t3),
                cr(p0.z, p1.z, p2.z, p3.z, t, t2, t3)
        );
    }

    private static double cr(double p0, double p1, double p2, double p3, double t, double t2, double t3) {
        return 0.5D * ((2.0D * p1)
                + (-p0 + p2) * t
                + (2.0D * p0 - 5.0D * p1 + 4.0D * p2 - p3) * t2
                + (-p0 + 3.0D * p1 - 3.0D * p2 + p3) * t3);
    }

    private static float[] cumulativeLength(List<Vec3> points) {
        float[] length = new float[points.size()];

        for (int i = 1; i < points.size(); i++) {
            length[i] = length[i - 1] + (float) points.get(i).distanceTo(points.get(i - 1));
        }

        return length;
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

    private static Vec3 lerp(Vec3 a, Vec3 b, float t) {
        return a.add(b.subtract(a).scale(t));
    }

    /** Stable pseudo-random value in [0, 1) for a puff slot. */
    private static float hash(int seed, int index, int salt) {
        int h = seed * 0x27D4EB2D ^ index * 0x165667B1 ^ salt * 0x5BD1E995;
        h ^= h >>> 15;
        h *= 0x2C1B3C6D;
        h ^= h >>> 12;
        h *= 0x297A2D39;
        h ^= h >>> 15;
        return (h & 0xFFFFFF) / (float) 0x1000000;
    }

    private static float smoothstep(float edge0, float edge1, float x) {
        float t = Mth.clamp((x - edge0) / (edge1 - edge0), 0.0F, 1.0F);
        return t * t * (3.0F - 2.0F * t);
    }

    private static float easeOutCubic(float t) {
        float inv = 1.0F - t;
        return 1.0F - inv * inv * inv;
    }

    private static float easeInQuad(float t) {
        return t * t;
    }

    private record Ribbon(
            Vec3[] points,
            float[] length,
            Vec3 center,
            float width,
            int lifetime,
            int style,
            long start,
            int seed
    ) {
        boolean expired(long now) {
            return now - start > lifetime * 50L + 100L;
        }
    }

    /** The visible part of one ribbon for the frame being drawn. */
    private record Frame(Ribbon ribbon, float tail, float head, float width, float alpha) {
    }
}
