package com.kimetsu.eternalnight.client.vfx.proto;

import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents;

import com.mojang.blaze3d.vertex.VertexConsumer;

import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * PROTOTYPE (VP-1, VP-3) client-only stroke renderer with a swappable palette.
 *
 * <p>Same look rules as {@code WaterRibbonRenderer} (opaque pixel core band, additive
 * glow / spikes / bloom, flat-shaded cubes, camera proximity fade) but the colours
 * and textures come from a {@link VfxPalette}. It does not touch the Water renderer.
 * If Tin approves the look, the Water renderer and this one merge into one
 * palette-driven renderer (see docs/art/README.md).</p>
 */
public final class ProtoStrokeRenderer {

    /** Curve drawn as a camera-facing band with edge cubes. */
    public static final int BODY = 0;
    /** Curve lying flat on the ground (band faces up). */
    public static final int FLAT = 1;
    /** Cubes flung out of points[0]; width = radius. */
    public static final int BURST = 2;
    /** Ring of cubes around points[0], axis points[1] - points[0]; width = radius. */
    public static final int RING = 3;

    private static final RenderType VOXEL_TYPE = RenderType.entityCutoutNoCull(VfxPalette.texture("voxel"));
    private static final Map<VfxPalette, RenderType[]> TYPES = new HashMap<>();

    private static final float BAND_TILE = 4.0F;
    private static final float GLOW_WIDTH = 1.3F;
    private static final float SPIKE_WIDTH = 1.7F;
    private static final float NEAR_FULL = 4.0F;
    private static final float NEAR_ZERO = 1.5F;
    private static final float NEAR_OPAQUE = 1.0F;
    private static final float SPIKE_SCROLL = 2.5F;

    private static final int MAX_ACTIVE = 96;
    private static final int MAX_CUBES_PER_FRAME = 1200;
    private static final int MAX_CUBES_PER_STROKE = 200;
    private static final int SUBDIVISIONS = 5;
    private static final float SEGMENT_LENGTH = 0.25F;
    private static final double MAX_RENDER_DISTANCE_SQR = 96.0D * 96.0D;
    private static final float BREAK_SECONDS = 0.45F;
    private static final float GRAVITY = 14.0F;
    private static final float FLAT_LIFT = 0.03F;

    private static final Vec3 UP = new Vec3(0.0D, 1.0D, 0.0D);

    private static final List<Stroke> ACTIVE = new ArrayList<>();
    private static final Matrix4f MATRIX = new Matrix4f();
    private static final Quaternionf ROTATION = new Quaternionf();
    private static final Vector3f AXIS = new Vector3f();

    private static Vec3 camera = Vec3.ZERO;
    private static int cubesThisFrame;
    private static int nextSeed = 1;

    private ProtoStrokeRenderer() {
    }

    // -------------------------------------------------------------------------
    // API
    // -------------------------------------------------------------------------

    public static void register() {
        WorldRenderEvents.END_MAIN.register(context -> {
            MultiBufferSource consumers = context.consumers();
            Minecraft client = Minecraft.getInstance();

            if (ACTIVE.isEmpty() || consumers == null || client.level == null || client.gameRenderer == null) {
                return;
            }

            render(consumers, client.gameRenderer.getMainCamera().getPosition());
        });
    }

    /**
     * Adds one stroke.
     *
     * @param control     control points (curve styles) or centre (+ axis end) for BURST / RING
     * @param width       band width, or radius for BURST / RING
     * @param lifetime    ticks
     * @param cubeDensity 0..1, share of edge cubes kept on a BODY stroke
     */
    public static void add(VfxPalette palette, int style, List<Vec3> control, float width, int lifetime, float cubeDensity) {
        if (control.isEmpty() || (style <= FLAT && control.size() < 2)) {
            return;
        }

        if (ACTIVE.size() >= MAX_ACTIVE) {
            ACTIVE.remove(0);
        }

        boolean curve = style == BODY || style == FLAT;
        List<Vec3> points = curve ? catmullRom(control) : new ArrayList<>(control);
        Vec3 center = curve ? centroid(points) : points.get(0);

        Stroke stroke = new Stroke(palette, points.toArray(new Vec3[0]), cumulativeLength(points), center,
                Math.max(0.05F, width), Math.max(2, lifetime), style, Util.getMillis(), nextSeed++, new ArrayList<>());

        switch (style) {
            case BODY -> buildStrokeCubes(stroke, Mth.clamp(cubeDensity, 0.0F, 1.0F));
            case BURST -> buildBurstCubes(stroke);
            case RING -> buildRingCubes(stroke);
            default -> {
            }
        }

        ACTIVE.add(stroke);
    }

    public static void tick() {
        long now = Util.getMillis();
        Iterator<Stroke> iterator = ACTIVE.iterator();

        while (iterator.hasNext()) {
            if (iterator.next().expired(now)) {
                iterator.remove();
            }
        }
    }

    public static void clear() {
        ACTIVE.clear();
    }

    public static int activeCount() {
        return ACTIVE.size();
    }

    // -------------------------------------------------------------------------
    // Frame
    // -------------------------------------------------------------------------

    private static RenderType[] types(VfxPalette palette) {
        return TYPES.computeIfAbsent(palette, p -> new RenderType[]{
                RenderType.entityCutoutNoCull(p.band()),
                RenderType.energySwirl(p.spikes(), 0.0F, 0.0F),
                RenderType.energySwirl(p.glow(), 0.0F, 0.0F),
                RenderType.energySwirl(p.band(), 0.0F, 0.0F)
        });
    }

    private static void render(MultiBufferSource consumers, Vec3 cameraPosition) {
        camera = cameraPosition;
        MATRIX.identity().translate((float) -camera.x, (float) -camera.y, (float) -camera.z);

        long now = Util.getMillis();
        List<Frame> frames = new ArrayList<>(ACTIVE.size());
        Set<VfxPalette> palettes = new LinkedHashSet<>();

        for (Stroke stroke : ACTIVE) {
            if (stroke.center.distanceToSqr(camera) <= MAX_RENDER_DISTANCE_SQR) {
                Frame frame = frame(stroke, now);

                if (frame != null) {
                    frames.add(frame);
                    palettes.add(stroke.palette);
                }
            }
        }

        if (frames.isEmpty()) {
            return;
        }

        // Opaque core bands.
        for (VfxPalette palette : palettes) {
            VertexConsumer band = consumers.getBuffer(types(palette)[0]);

            for (Frame frame : frames) {
                if (frame.stroke.palette == palette && frame.isBand()) {
                    renderBand(band, frame, frame.width, true, 0.0F, 0.0F, 1.0F, 1.0F, 1.0F);
                }
            }
        }

        // Cubes, newest strokes first so the budget never starves the latest cast.
        VertexConsumer voxels = consumers.getBuffer(VOXEL_TYPE);
        cubesThisFrame = 0;

        for (int i = frames.size() - 1; i >= 0; i--) {
            renderCubes(voxels, frames.get(i));
        }

        // Additive layers.
        for (VfxPalette palette : palettes) {
            RenderType[] types = types(palette);
            VertexConsumer spikes = consumers.getBuffer(types[1]);

            for (Frame frame : frames) {
                if (frame.stroke.palette == palette && frame.isBand() && frame.stroke.style == BODY) {
                    float shift = frame.elapsed / 1000.0F * SPIKE_SCROLL * frame.width * BAND_TILE;
                    renderBand(spikes, frame, frame.width * SPIKE_WIDTH, false, 0.10F, -shift, 0.8F * frame.fade, 0.8F * frame.fade, 0.8F * frame.fade);
                }
            }

            VertexConsumer glow = consumers.getBuffer(types[2]);

            for (Frame frame : frames) {
                if (frame.stroke.palette == palette && frame.isBand()) {
                    renderBand(glow, frame, frame.width * GLOW_WIDTH, false, 0.06F, 0.0F, 0.7F * frame.fade, 0.7F * frame.fade, 0.7F * frame.fade);
                }
            }

            VertexConsumer bloom = consumers.getBuffer(types[3]);

            for (Frame frame : frames) {
                if (frame.stroke.palette == palette && frame.isBand()) {
                    renderBand(bloom, frame, frame.width, false, -0.02F, 0.0F, 0.4F * frame.fade, 0.4F * frame.fade, 0.4F * frame.fade);
                }
            }
        }
    }

    private static float headAt(float progress) {
        return easeOutCubic(Mth.clamp(progress / 0.28F, 0.0F, 1.0F));
    }

    private static float tailAt(float progress) {
        float t = Mth.clamp((progress - 0.42F) / 0.58F, 0.0F, 1.0F);
        return t * t;
    }

    private static float headReaches(float f) {
        return 0.28F * (1.0F - (float) Math.cbrt(1.0F - Mth.clamp(f, 0.0F, 1.0F)));
    }

    private static float tailReaches(float f) {
        return 0.42F + 0.58F * Mth.sqrt(Mth.clamp(f, 0.0F, 1.0F));
    }

    private static Frame frame(Stroke stroke, long now) {
        float life = stroke.lifetime * 50.0F;
        float elapsed = now - stroke.start;

        if (elapsed < 0.0F || elapsed > life + BREAK_SECONDS * 1000.0F + 200.0F) {
            return null;
        }

        float progress = Mth.clamp(elapsed / life, 0.0F, 1.0F);
        float total = stroke.length[stroke.length.length - 1];
        float head = headAt(progress) * total;
        float tail = tailAt(progress) * total;
        float fade = 1.0F - Mth.clamp((progress - 0.85F) / 0.15F, 0.0F, 1.0F);
        float swell = 0.9F + 0.15F * Mth.sin(Mth.clamp(progress / 0.5F, 0.0F, 1.0F) * Mth.PI);
        float coreWidth = stroke.width * 0.5F * swell;

        // Camera inside a standing stroke: skip it so it never fills the screen.
        if (stroke.style == BODY && nearestDistance(stroke) < coreWidth * 0.5F + 0.3F) {
            return null;
        }

        return new Frame(stroke, elapsed, progress, tail, head, coreWidth, fade);
    }

    private static float nearestDistance(Stroke stroke) {
        double best = Double.MAX_VALUE;

        for (Vec3 point : stroke.points) {
            best = Math.min(best, point.distanceToSqr(camera));
        }

        return (float) Math.sqrt(best);
    }

    private static float nearFade(Vec3 point) {
        return smoothstep(NEAR_ZERO, NEAR_FULL, (float) point.distanceTo(camera));
    }

    // -------------------------------------------------------------------------
    // Band
    // -------------------------------------------------------------------------

    private static void renderBand(VertexConsumer buffer, Frame frame, float width, boolean opaque, float push, float shift, float red, float green, float blue) {
        Stroke stroke = frame.stroke;
        boolean flat = stroke.style == FLAT;
        float visible = frame.head - frame.tail;
        float tile = Math.max(0.2F, frame.width * BAND_TILE);

        int steps = Mth.clamp(Mth.ceil(visible / SEGMENT_LENGTH), 4, 200);
        List<Float> stops = new ArrayList<>(steps + 16);

        for (int i = 0; i <= steps; i++) {
            stops.add(frame.tail + visible * i / steps);
        }

        for (int k = Mth.ceil((frame.tail + shift) / tile); k * tile - shift < frame.head; k++) {
            stops.add(k * tile - shift);
        }

        stops.sort(Float::compare);

        Vec3 previousPoint = null;
        Vec3 previousSide = null;
        float previousS = 0.0F;
        float previousNear = 1.0F;
        boolean previousTooClose = false;

        for (float s : stops) {
            if (previousPoint != null && s - previousS < 1.0E-4F) {
                continue;
            }

            float local = (s - frame.tail) / Math.max(1.0E-4F, visible);
            float half = width * 0.5F * (0.35F + 0.65F * smoothstep(0.0F, 0.3F, local));
            Vec3 point = pointAt(stroke, s);
            Vec3 tangent = tangentAt(stroke, s);
            Vec3 side = (flat ? flatSide(tangent) : bandSide(stroke, tangent, point)).scale(half);
            float near = nearFade(point);
            boolean tooClose = point.distanceTo(camera) < NEAR_OPAQUE;

            if (flat) {
                // Layers stack upward on the ground instead of away from the camera.
                point = point.add(0.0D, FLAT_LIFT + Math.max(0.0F, -push) * 0.5F + (opaque ? 0.0F : 0.01F), 0.0D);
            } else if (push != 0.0F) {
                Vec3 away = point.subtract(camera);
                point = point.add(away.normalize().scale(push * frame.width * 2.0F));
            }

            if (previousPoint != null && !(opaque && (tooClose || previousTooClose)) && !(!opaque && near + previousNear <= 0.0F)) {
                float k = (float) Math.floor(((previousS + s) * 0.5F + shift) / tile);
                float u0 = (previousS + shift) / tile - k;
                float u1 = (s + shift) / tile - k;

                quad(buffer,
                        previousPoint.add(previousSide), previousPoint.subtract(previousSide),
                        point.subtract(side), point.add(side),
                        u0, u1, 0.0F, 1.0F, red, green, blue,
                        opaque ? 1.0F : previousNear, opaque ? 1.0F : near);
            }

            previousPoint = point;
            previousSide = side;
            previousS = s;
            previousNear = near;
            previousTooClose = tooClose;
        }
    }

    private static Vec3 flatSide(Vec3 tangent) {
        Vec3 side = tangent.cross(UP);
        return side.lengthSqr() < 1.0E-8D ? new Vec3(1.0D, 0.0D, 0.0D) : side.normalize();
    }

    private static Vec3 bandSide(Stroke stroke, Vec3 tangent, Vec3 point) {
        Vec3 side = tangent.cross(camera.subtract(point));

        if (side.lengthSqr() < 1.0E-8D) {
            side = tangent.cross(UP);
        }

        if (side.lengthSqr() < 1.0E-8D) {
            side = UP;
        }

        side = side.normalize();

        if (side.dot(outwardAt(stroke, point, tangent)) < 0.0D) {
            side = side.scale(-1.0D);
        }

        return side;
    }

    // -------------------------------------------------------------------------
    // Cubes: layout
    // -------------------------------------------------------------------------

    private static void buildStrokeCubes(Stroke stroke, float density) {
        float total = stroke.length[stroke.length.length - 1];

        if (total <= 1.0E-3F || density <= 0.0F) {
            return;
        }

        VfxPalette p = stroke.palette;
        float width = stroke.width;
        float size = Mth.clamp(width * 0.16F, 0.07F, 0.26F);
        float spacing = size * 1.4F;
        int slices = Math.min(MAX_CUBES_PER_STROKE / 2, Math.max(2, Mth.floor(total / spacing)));
        spacing = total / slices;
        int seed = stroke.seed;
        int index = 0;

        for (int slice = 0; slice <= slices; slice++) {
            for (int lane = 0; lane < 2; lane++) {
                float r1 = hash(seed, index, 1);
                float r2 = hash(seed, index, 2);
                float r3 = hash(seed, index, 3);
                index++;

                if (r1 > density) {
                    continue;
                }

                boolean outer = lane == 1;
                float s = Mth.clamp((slice + (r2 - 0.5F) * 0.7F) * spacing, 0.0F, total);
                float f = s / total;
                float offset = 0.5F * width + size * 0.4F;

                Cube cube = new Cube();
                cube.s = s;
                cube.across = (outer ? offset : -offset) + (r3 - 0.5F) * size * 0.6F;
                cube.depth = (hash(seed, index, 4) - 0.5F) * width * 0.3F;
                cube.size = size * (0.5F + 0.6F * f) * (0.75F + 0.5F * r2);
                cube.color = outer ? (r3 > 0.55F ? p.core() : p.light()) : (r3 > 0.6F ? p.dark() : p.mid());
                cube.appearMs = headReaches(f) * stroke.lifetime * 50.0F;
                cube.breakMs = tailReaches(f) * stroke.lifetime * 50.0F + (r1 - 0.5F) * 100.0F;

                float r4 = hash(seed, index, 5);
                float r5 = hash(seed, index, 6);
                float r6 = hash(seed, index, 7);
                cube.tilt = new Vec3((r4 - 0.5F) * 0.7F, r5 * Mth.TWO_PI, (r6 - 0.5F) * 0.7F);
                cube.spin = new Vec3((r4 - 0.5F) * 10.0F, (r5 - 0.5F) * 10.0F, (r6 - 0.5F) * 10.0F);
                cube.velocity = new Vec3(0.8F + 2.0F * r4, 0.5F + 2.0F * r5, (r6 - 0.3F) * 2.5F);
                stroke.cubes.add(cube);
            }
        }
    }

    private static void buildBurstCubes(Stroke stroke) {
        VfxPalette p = stroke.palette;
        float radius = stroke.width;
        int count = Mth.clamp(Math.round(radius * 30.0F), 8, 60);
        int seed = stroke.seed;

        for (int i = 0; i < count; i++) {
            float r1 = hash(seed, i, 1);
            float r2 = hash(seed, i, 2);
            float r3 = hash(seed, i, 3);
            float y = 1.0F - 1.7F * hash(seed, i, 4);
            float ring = Mth.sqrt(Math.max(0.0F, 1.0F - y * y));
            float angle = i * 2.3999632F + r1;
            float speed = (2.5F + 4.0F * r2) * Math.max(0.6F, radius);

            Cube cube = new Cube();
            cube.velocity = new Vec3(Mth.cos(angle) * ring * speed, (y * 0.8F + 0.5F) * speed, Mth.sin(angle) * ring * speed);
            cube.size = 0.09F + 0.16F * r3;
            cube.color = r1 < 0.35F ? p.core() : r1 < 0.55F ? p.light() : r1 < 0.85F ? p.mid() : p.dark();
            cube.spin = new Vec3((r1 - 0.5F) * 14.0F, (r2 - 0.5F) * 14.0F, (r3 - 0.5F) * 14.0F);
            cube.tilt = new Vec3(r1 * 6.0F, r2 * 6.0F, r3 * 6.0F);
            stroke.cubes.add(cube);
        }
    }

    private static void buildRingCubes(Stroke stroke) {
        VfxPalette p = stroke.palette;
        int count = Mth.clamp(Math.round(stroke.width * 12.0F), 12, 72);
        int seed = stroke.seed;

        for (int i = 0; i < count; i++) {
            float r1 = hash(seed, i, 1);

            Cube cube = new Cube();
            cube.s = (i + r1 * 0.4F) / count * Mth.TWO_PI;
            cube.size = 0.09F + 0.08F * hash(seed, i, 2);
            cube.color = i % 4 == 0 ? p.core() : i % 4 == 1 ? p.light() : i % 4 == 2 ? p.mid() : p.dark();
            cube.tilt = new Vec3(r1 * 0.6F, hash(seed, i, 3) * 6.0F, 0.0F);
            cube.across = hash(seed, i, 4);
            stroke.cubes.add(cube);
        }
    }

    // -------------------------------------------------------------------------
    // Cubes: animation
    // -------------------------------------------------------------------------

    private static void renderCubes(VertexConsumer buffer, Frame frame) {
        Stroke stroke = frame.stroke;

        for (Cube cube : stroke.cubes) {
            if (cubesThisFrame >= MAX_CUBES_PER_FRAME) {
                return;
            }

            switch (stroke.style) {
                case BODY -> strokeCube(buffer, stroke, cube, frame.elapsed);
                case BURST -> burstCube(buffer, stroke, cube, frame.elapsed);
                case RING -> ringCube(buffer, stroke, cube, frame.progress);
                default -> {
                }
            }
        }
    }

    private static void strokeCube(VertexConsumer buffer, Stroke stroke, Cube cube, float elapsed) {
        float age = elapsed - cube.appearMs;

        if (age < 0.0F) {
            return;
        }

        Vec3 base = pointAt(stroke, cube.s);
        Vec3 tangent = tangentAt(stroke, cube.s);
        Vec3 outward = outwardAt(stroke, base, tangent);
        Vec3 normal = tangent.cross(outward).normalize();

        float pop = Mth.clamp(age / 90.0F, 0.0F, 1.0F);
        float scale = pop < 1.0F ? pop * (1.0F + 0.35F * Mth.sin(pop * Mth.PI)) : 1.0F;
        Vec3 position = base.add(outward.scale(cube.across)).add(normal.scale(cube.depth));
        float spinTime = age / 1000.0F * 0.15F;
        float broken = (elapsed - cube.breakMs) / 1000.0F;

        if (broken > 0.0F) {
            if (broken > BREAK_SECONDS) {
                return;
            }

            Vec3 velocity = outward.scale(cube.velocity.x * Math.signum(cube.across + 1.0E-3F))
                    .add(UP.scale(cube.velocity.y)).add(tangent.scale(cube.velocity.z));
            position = position.add(velocity.scale(broken)).add(0.0D, -0.5F * GRAVITY * broken * broken, 0.0D);
            scale *= 1.0F - broken / BREAK_SECONDS;
            spinTime += broken;
        }

        float size = cube.size * scale;

        if (size > 0.01F) {
            cube(buffer, position, size, cube.tilt.add(cube.spin.scale(spinTime)), cube.color);
        }
    }

    private static void burstCube(VertexConsumer buffer, Stroke stroke, Cube cube, float elapsed) {
        float t = elapsed / 1000.0F;
        float life = Math.max(0.3F, stroke.lifetime * 0.05F);

        if (t > life) {
            return;
        }

        float travel = (1.0F - (float) Math.exp(-3.0F * t)) / 3.0F;
        Vec3 position = stroke.center.add(cube.velocity.scale(travel)).add(0.0D, -0.25F * GRAVITY * t * t, 0.0D);
        float size = cube.size * (1.0F - t / life);

        if (size > 0.01F) {
            cube(buffer, position, size, cube.tilt.add(cube.spin.scale(t)), cube.color);
        }
    }

    private static void ringCube(VertexConsumer buffer, Stroke stroke, Cube cube, float progress) {
        Vec3 axis = stroke.points.length > 1 ? stroke.points[1].subtract(stroke.points[0]) : UP;
        axis = axis.lengthSqr() < 1.0E-6D ? UP : axis.normalize();
        Vec3 a = Math.abs(axis.y) > 0.9D ? new Vec3(1.0D, 0.0D, 0.0D) : axis.cross(UP).normalize();
        Vec3 b = axis.cross(a).normalize();

        float grow = easeOutCubic(progress);
        float radius = stroke.width * (0.25F + 0.75F * grow);
        float hop = Mth.sin(Mth.clamp(progress * 1.6F - cube.across * 0.3F, 0.0F, 1.0F) * Mth.PI) * 0.3F;
        float size = cube.size * (1.0F - Mth.clamp((progress - 0.6F) / 0.4F, 0.0F, 1.0F));

        if (size <= 0.01F) {
            return;
        }

        Vec3 position = stroke.center
                .add(a.scale(Mth.cos(cube.s) * radius))
                .add(b.scale(Mth.sin(cube.s) * radius))
                .add(axis.scale(hop + size * 0.5F));

        cube(buffer, position, size, cube.tilt, cube.color);
    }

    private static void cube(VertexConsumer buffer, Vec3 center, float size, Vec3 rotation, int rgb) {
        size *= nearFade(center);

        if (size < 0.01F) {
            return;
        }

        cubesThisFrame++;

        float half = size * 0.5F;
        ROTATION.identity().rotateXYZ((float) rotation.x, (float) rotation.y, (float) rotation.z);

        Vec3 x = axis(1.0F, 0.0F, 0.0F).scale(half);
        Vec3 y = axis(0.0F, 1.0F, 0.0F).scale(half);
        Vec3 z = axis(0.0F, 0.0F, 1.0F).scale(half);

        float red = ((rgb >> 16) & 0xFF) / 255.0F;
        float green = ((rgb >> 8) & 0xFF) / 255.0F;
        float blue = (rgb & 0xFF) / 255.0F;

        face(buffer, center, x, y, z, red, green, blue);
        face(buffer, center, x.scale(-1.0D), y, z, red, green, blue);
        face(buffer, center, y, z, x, red, green, blue);
        face(buffer, center, y.scale(-1.0D), z, x, red, green, blue);
        face(buffer, center, z, x, y, red, green, blue);
        face(buffer, center, z.scale(-1.0D), x, y, red, green, blue);
    }

    private static Vec3 axis(float x, float y, float z) {
        AXIS.set(x, y, z).rotate(ROTATION);
        return new Vec3(AXIS.x(), AXIS.y(), AXIS.z());
    }

    private static void face(VertexConsumer buffer, Vec3 center, Vec3 n, Vec3 u, Vec3 v, float red, float green, float blue) {
        Vec3 middle = center.add(n);

        if (n.dot(camera.subtract(middle)) <= 0.0D) {
            return;
        }

        float shade = 0.8F + 0.2F * (float) (n.y / Math.max(1.0E-4D, n.length()));

        quad(buffer,
                middle.add(u).add(v), middle.add(u).subtract(v),
                middle.subtract(u).subtract(v), middle.subtract(u).add(v),
                0.0F, 1.0F, 0.0F, 1.0F, red * shade, green * shade, blue * shade, 1.0F, 1.0F);
    }

    // -------------------------------------------------------------------------
    // Vertex output
    // -------------------------------------------------------------------------

    private static void quad(VertexConsumer buffer, Vec3 a, Vec3 b, Vec3 c, Vec3 d,
                             float u0, float u1, float v0, float v1,
                             float red, float green, float blue, float k0, float k1) {
        Vec3 normal = b.subtract(a).cross(c.subtract(a));
        float r0 = red * k0, g0 = green * k0, b0 = blue * k0;
        float r1 = red * k1, g1 = green * k1, b1 = blue * k1;

        if (normal.dot(camera.subtract(a)) >= 0.0D) {
            vertex(buffer, a, u0, v0, r0, g0, b0);
            vertex(buffer, b, u0, v1, r0, g0, b0);
            vertex(buffer, c, u1, v1, r1, g1, b1);
            vertex(buffer, d, u1, v0, r1, g1, b1);
        } else {
            vertex(buffer, a, u0, v0, r0, g0, b0);
            vertex(buffer, d, u1, v0, r1, g1, b1);
            vertex(buffer, c, u1, v1, r1, g1, b1);
            vertex(buffer, b, u0, v1, r0, g0, b0);
        }
    }

    private static void vertex(VertexConsumer buffer, Vec3 position, float u, float v, float red, float green, float blue) {
        buffer.addVertex(MATRIX, (float) position.x, (float) position.y, (float) position.z)
                .setColor(red, green, blue, 1.0F)
                .setUv(u, v)
                .setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(LightTexture.FULL_BRIGHT)
                .setNormal(0.0F, 1.0F, 0.0F);
    }

    // -------------------------------------------------------------------------
    // Curve helpers
    // -------------------------------------------------------------------------

    private static int segmentAt(float[] length, float s) {
        int low = 0;
        int high = Math.max(0, length.length - 2);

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

    private static Vec3 pointAt(Stroke stroke, float s) {
        if (stroke.points.length < 2) {
            return stroke.points[0];
        }

        int i = segmentAt(stroke.length, s);
        float span = stroke.length[i + 1] - stroke.length[i];
        float k = span <= 1.0E-6F ? 0.0F : Mth.clamp((s - stroke.length[i]) / span, 0.0F, 1.0F);
        return stroke.points[i].add(stroke.points[i + 1].subtract(stroke.points[i]).scale(k));
    }

    private static Vec3 tangentAt(Stroke stroke, float s) {
        int i = segmentAt(stroke.length, s);
        Vec3 previous = stroke.points[Math.max(0, i - 1)];
        Vec3 next = stroke.points[Math.min(stroke.points.length - 1, i + 2)];
        Vec3 tangent = next.subtract(previous);
        return tangent.lengthSqr() < 1.0E-8D ? new Vec3(1.0D, 0.0D, 0.0D) : tangent.normalize();
    }

    private static Vec3 outwardAt(Stroke stroke, Vec3 point, Vec3 tangent) {
        Vec3 outward = point.subtract(stroke.center);

        if (outward.lengthSqr() < 0.04D || Math.abs(outward.normalize().dot(tangent)) > 0.9D) {
            outward = UP;
        }

        outward = outward.subtract(tangent.scale(outward.dot(tangent)));

        if (outward.lengthSqr() < 1.0E-6D) {
            outward = Math.abs(tangent.y) > 0.9D ? new Vec3(1.0D, 0.0D, 0.0D) : UP.subtract(tangent.scale(tangent.y));
        }

        return outward.normalize();
    }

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
                double t2 = t * t;
                double t3 = t2 * t;
                out.add(new Vec3(cr(p0.x, p1.x, p2.x, p3.x, t, t2, t3), cr(p0.y, p1.y, p2.y, p3.y, t, t2, t3), cr(p0.z, p1.z, p2.z, p3.z, t, t2, t3)));
            }
        }

        out.add(control.get(n - 1));
        return out;
    }

    private static double cr(double p0, double p1, double p2, double p3, double t, double t2, double t3) {
        return 0.5D * ((2.0D * p1) + (-p0 + p2) * t + (2.0D * p0 - 5.0D * p1 + 4.0D * p2 - p3) * t2 + (-p0 + 3.0D * p1 - 3.0D * p2 + p3) * t3);
    }

    private static float[] cumulativeLength(List<Vec3> points) {
        float[] length = new float[points.size()];

        for (int i = 1; i < points.size(); i++) {
            length[i] = length[i - 1] + (float) points.get(i).distanceTo(points.get(i - 1));
        }

        return length;
    }

    private static Vec3 centroid(List<Vec3> points) {
        double x = 0.0D, y = 0.0D, z = 0.0D;

        for (Vec3 point : points) {
            x += point.x;
            y += point.y;
            z += point.z;
        }

        int n = Math.max(1, points.size());
        return new Vec3(x / n, y / n, z / n);
    }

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

    // -------------------------------------------------------------------------
    // Data
    // -------------------------------------------------------------------------

    private record Stroke(VfxPalette palette, Vec3[] points, float[] length, Vec3 center, float width,
                          int lifetime, int style, long start, int seed, List<Cube> cubes) {
        boolean expired(long now) {
            return now - start > lifetime * 50L + (long) (BREAK_SECONDS * 1000.0F) + 300L;
        }
    }

    private record Frame(Stroke stroke, float elapsed, float progress, float tail, float head, float width, float fade) {
        boolean isBand() {
            return (stroke.style == BODY || stroke.style == FLAT) && progress < 1.0F && head - tail > 0.05F;
        }
    }

    private static final class Cube {
        float s;
        float across;
        float depth;
        float size;
        int color;
        float appearMs;
        float breakMs;
        Vec3 tilt = Vec3.ZERO;
        Vec3 spin = Vec3.ZERO;
        Vec3 velocity = Vec3.ZERO;
    }
}
