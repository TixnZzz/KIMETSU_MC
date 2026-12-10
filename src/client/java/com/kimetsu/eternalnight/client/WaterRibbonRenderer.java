package com.kimetsu.eternalnight.client;

import com.kimetsu.eternalnight.network.WaterRibbonPayload;

import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents;

import com.mojang.blaze3d.vertex.VertexConsumer;

import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/**
 * Client renderer for Water Breathing strokes, in a blocky, pixel-art style.
 *
 * <p>Every stroke the server sends ({@link WaterRibbonPayload}) is drawn as:</p>
 * <ul>
 *     <li><b>Core band</b>: a camera-facing strip with a 32x8 pixel-art texture
 *     (white core, cyan, royal blue, navy rim, stair-stepped edges). The texture
 *     is tiled by world length and pinned to the curve, so its texels never
 *     stretch or slide. Drawn full-bright and opaque.</li>
 *     <li><b>Glow band</b>: a wider cyan pixel band behind the core, drawn
 *     additively, which makes the stroke glow without any soft blur.</li>
 *     <li><b>Voxels</b>: a chain of small 3D cubes in several lanes across the
 *     stroke (navy and royal on the inside, cyan in the middle, ice and white
 *     foam on the outside). Cubes pop in as the head passes, drift outward, then
 *     fall with gravity and shrink once the tail passes; foam cubes break into
 *     tiny white cubes.</li>
 * </ul>
 *
 * <p>Two extra styles carry no curve, only a centre and an axis: a burst of
 * cubes (hits) and an expanding ring of cubes on the ground (ripples).</p>
 */
public final class WaterRibbonRenderer {

    /** Style ids carried in {@link WaterRibbonPayload#style()}. */
    public static final int STYLE_BODY = 0;
    public static final int STYLE_AFTERIMAGE = 1;
    public static final int STYLE_BURST = 2;
    public static final int STYLE_RING = 3;

    private static final ResourceLocation BAND_TEXTURE = texture("water_band");
    private static final ResourceLocation GLOW_TEXTURE = texture("water_band_glow");
    private static final ResourceLocation SPIKE_TEXTURE = texture("water_band_spikes");
    private static final ResourceLocation VOXEL_TEXTURE = texture("water_voxel");

    /*
     * Opaque layers use the no-cull entity cutout pipeline: it writes depth (so
     * clouds and later passes cannot paint over a stroke) and, with an up normal
     * on a camera-facing quad, the entity lighting is always full.
     * Glow, spikes and bloom use the energy-swirl pipeline (the charged creeper
     * aura): additive, emissive, no lighting, so they only ever brighten.
     */
    private static final RenderType BAND_TYPE = RenderType.entityCutoutNoCull(BAND_TEXTURE);
    private static final RenderType VOXEL_TYPE = RenderType.entityCutoutNoCull(VOXEL_TEXTURE);
    private static final RenderType GLOW_TYPE = RenderType.energySwirl(GLOW_TEXTURE, 0.0F, 0.0F);
    private static final RenderType SPIKE_TYPE = RenderType.energySwirl(SPIKE_TEXTURE, 0.0F, 0.0F);
    private static final RenderType BLOOM_TYPE = RenderType.energySwirl(BAND_TEXTURE, 0.0F, 0.0F);

    /** The band texture is 32 x 8: one tile is four strip widths long. */
    private static final float BAND_TILE = 4.0F;
    private static final float GLOW_WIDTH = 1.3F;
    private static final float SPIKE_WIDTH = 1.8F;

    /*
     * Camera proximity. Additive layers and cubes fade from full strength at
     * NEAR_FULL blocks to nothing at NEAR_ZERO; the opaque strip is hidden
     * closer than NEAR_OPAQUE. A camera inside a stroke skips it entirely, so
     * a stroke wrapped around the player never fills the screen.
     */
    private static final float NEAR_FULL = 4.0F;
    private static final float NEAR_ZERO = 1.5F;
    private static final float NEAR_OPAQUE = 1.0F;
    /**
     * Close strokes (the first-person sword trail, drawn on the blade about
     * 1.7 blocks from the eye): the same fade, much nearer. See {@link #addClose}.
     */
    private static final float CLOSE_FULL = 1.1F;
    private static final float CLOSE_ZERO = 0.4F;
    private static final float CLOSE_OPAQUE = 0.3F;
    private static boolean nextClose;
    /** The stroke being drawn is a close one. */
    private static boolean drawingClose;

    /** How fast the spiky fringe flickers along the stroke, in tiles per second. */
    private static final float SPIKE_SCROLL = 2.5F;

    /** Hard limits so a spammed form stays cheap. */
    private static final int MAX_ACTIVE = 160;
    private static final int MAX_CUBES_PER_FRAME = 1500;
    private static final int MAX_CUBES_PER_STROKE = 300;

    /** Catmull-Rom samples inserted between two server points. */
    private static final int SUBDIVISIONS = 5;

    /** Target length of one strip segment, in blocks. */
    private static final float SEGMENT_LENGTH = 0.25F;

    private static final double MAX_RENDER_DISTANCE_SQR = 96.0D * 96.0D;

    /** How long a cube takes to fall apart after the tail passes it. */
    private static final float BREAK_SECONDS = 0.55F;
    private static final float GRAVITY = 14.0F;

    // Palette.
    private static final int NAVY = 0x0C1640;
    private static final int ROYAL = 0x1E64DC;
    private static final int MID = 0x2896EB;
    private static final int CYAN = 0x5AC8FA;
    private static final int ICE = 0xCDF2FF;
    private static final int WHITE = 0xFFFFFF;

    private static final Vec3 UP = new Vec3(0.0D, 1.0D, 0.0D);

    /**
     * Element palette of a stroke: the high bits of the payload style
     * ({@code style >> 4}) pick it, the low 4 bits stay the shape style.
     * 0 = Water (old packets), 1 = Flame. Same layers, same cubes, other colours.
     */
    public static final int ELEMENT_SHIFT = 4;
    public static final int ELEMENT_WATER = 0;
    public static final int ELEMENT_FLAME = 1;
    /** No breath: plain white sword cut (client-side only, the server never sends it). */
    public static final int ELEMENT_PLAIN = 2;

    private record Element(RenderType band, RenderType voxel, RenderType glow, RenderType spike, RenderType bloom,
                           int outline, int dark, int cube, int mid, int light, int core,
                           float[] spikeTint, float[] glowTint, float[] afterTint, float[] bloomTint, float gravity) {

        static Element of(String prefix, int outline, int dark, int cube, int mid, int light, int core,
                          float[] spikeTint, float[] glowTint, float[] afterTint, float[] bloomTint, float gravity) {
            ResourceLocation band = texture(prefix + "_band");
            return new Element(RenderType.entityCutoutNoCull(band), VOXEL_TYPE,
                    RenderType.energySwirl(texture(prefix + "_band_glow"), 0.0F, 0.0F),
                    RenderType.energySwirl(texture(prefix + "_band_spikes"), 0.0F, 0.0F),
                    RenderType.energySwirl(band, 0.0F, 0.0F),
                    outline, dark, cube, mid, light, core, spikeTint, glowTint, afterTint, bloomTint, gravity);
        }
    }

    private static final Element WATER_EL = new Element(BAND_TYPE, VOXEL_TYPE, GLOW_TYPE, SPIKE_TYPE, BLOOM_TYPE,
            NAVY, ROYAL, MID, CYAN, ICE, WHITE,
            new float[]{0.35F, 0.8F, 1.0F}, new float[]{0.30F, 0.75F, 1.0F}, new float[]{0.22F, 0.55F, 0.8F},
            new float[]{0.35F, 0.45F, 0.5F}, 1.0F);

    /** Flame: docs/art/VFX_STYLE_GUIDE.md section 2. Broken cubes rise like embers instead of falling. */
    private static final Element FLAME_EL = Element.of("flame",
            0x3A0A05, 0xD8380E, 0xEC6414, 0xFF9A1F, 0xFFE27A, 0xFFFDF0,
            new float[]{1.0F, 0.72F, 0.45F}, new float[]{1.0F, 0.68F, 0.40F}, new float[]{0.85F, 0.52F, 0.30F},
            new float[]{0.50F, 0.44F, 0.38F}, -0.22F);

    /**
     * Plain: no breath, a bare sword cut (normal combo without a learned art).
     * White core, pale steel, slate rim so it still reads on snow. Cubes drift
     * down slowly like a gust instead of dropping like water.
     */
    private static final Element PLAIN_EL = Element.of("slash",
            0x3A4250, 0x8A96A6, 0xB4C0CE, 0xC9D3DE, 0xEEF3F8, 0xFFFFFF,
            new float[]{0.55F, 0.58F, 0.62F}, new float[]{0.50F, 0.53F, 0.57F}, new float[]{0.40F, 0.42F, 0.46F},
            new float[]{0.40F, 0.40F, 0.40F}, 0.35F);

    /** The twelve data-driven breaths (element 3 + ordinal), palette from BreathElement. */
    private static final Element[] BREATH_EL = breathElements();

    private static final Element[] ELEMENTS = allElements();

    private static Element[] breathElements() {
        com.kimetsu.eternalnight.ability.breath.BreathElement[] all =
                com.kimetsu.eternalnight.ability.breath.BreathElement.values();
        Element[] out = new Element[all.length];
        for (int i = 0; i < all.length; i++) {
            com.kimetsu.eternalnight.ability.breath.BreathElement b = all[i];
            out[i] = Element.of(b.art, b.outline, b.dark, b.cube, b.mid, b.light, b.core,
                    tint(b.light, 1.0F), tint(b.mid, 0.95F), tint(b.mid, 0.75F), tint(b.dark, 0.5F), b.gravity);
        }
        return out;
    }

    private static Element[] allElements() {
        Element[] out = new Element[3 + BREATH_EL.length];
        out[0] = WATER_EL;
        out[1] = FLAME_EL;
        out[2] = PLAIN_EL;
        System.arraycopy(BREATH_EL, 0, out, 3, BREATH_EL.length);
        return out;
    }

    private static float[] tint(int rgb, float scale) {
        return new float[]{((rgb >> 16) & 0xFF) / 255.0F * scale, ((rgb >> 8) & 0xFF) / 255.0F * scale,
                (rgb & 0xFF) / 255.0F * scale};
    }

    private static Element element(int index) {
        if (index >= 3 && index < 3 + BREATH_EL.length) {
            return BREATH_EL[index - 3];
        }
        return switch (index) {
            case ELEMENT_FLAME -> FLAME_EL;
            case ELEMENT_PLAIN -> PLAIN_EL;
            default -> WATER_EL;
        };
    }

    /** Body stroke of a plain (no breath) sword cut. */
    public static final int STYLE_PLAIN_BODY = STYLE_BODY | (ELEMENT_PLAIN << ELEMENT_SHIFT);

    private static final List<Stroke> ACTIVE = new ArrayList<>();
    private static final Matrix4f MATRIX = new Matrix4f();
    private static final Quaternionf ROTATION = new Quaternionf();
    private static final Vector3f AXIS = new Vector3f();

    private static Vec3 camera = Vec3.ZERO;
    private static int cubesThisFrame = 0;
    private static int nextSeed = 1;

    private WaterRibbonRenderer() {
    }

    private static ResourceLocation texture(String name) {
        return ResourceLocation.fromNamespaceAndPath("kimetsu", "textures/particle/" + name + ".png");
    }

    public static void register() {
        WorldRenderEvents.END_MAIN.register(context -> {
            if (ACTIVE.isEmpty()) {
                return;
            }

            MultiBufferSource consumers = context.consumers();
            Minecraft client = Minecraft.getInstance();

            if (consumers == null || client.level == null || client.gameRenderer == null) {
                return;
            }

            camera = client.gameRenderer.getMainCamera().getPosition();
            MATRIX.identity().translate((float) -camera.x, (float) -camera.y, (float) -camera.z);

            long now = Util.getMillis();
            List<Frame> frames = new ArrayList<>(ACTIVE.size());

            for (Stroke stroke : ACTIVE) {
                if (stroke.center.distanceToSqr(camera) <= MAX_RENDER_DISTANCE_SQR) {
                    Frame frame = frame(stroke, now);

                    if (frame != null) {
                        frames.add(frame);
                    }
                }
            }

            if (frames.isEmpty()) {
                return;
            }

            cubesThisFrame = 0;

            for (Element el : ELEMENTS) {
                if (frames.stream().noneMatch(frame -> frame.stroke.el == el)) {
                    continue;
                }
                VertexConsumer band = consumers.getBuffer(el.band());

                for (Frame frame : frames) {
                    if (frame.stroke.el != el) {
                        continue;
                    }
                    if (frame.stroke.style == STYLE_BODY && frame.bandVisible()) {
                        renderBand(band, frame, frame.width, true, 0.0F, 0.0F, 1.0F, 1.0F, 1.0F);
                    }
                }

                VertexConsumer voxels = consumers.getBuffer(el.voxel());

                // Newest strokes first, so the budget never starves the stroke being cast.
                for (int i = frames.size() - 1; i >= 0; i--) {
                    if (frames.get(i).stroke.el == el) {
                        renderCubes(voxels, frames.get(i));
                    }
                }

                // Additive layers, all emissive. Each is pushed back a little so the
                // opaque core hides it except around the rim.
                VertexConsumer spikes = consumers.getBuffer(el.spike());

                for (Frame frame : frames) {
                    if (frame.stroke.el != el) {
                        continue;
                    }
                    if (frame.stroke.style == STYLE_BODY && frame.bandVisible()) {
                        // Jagged pixel flames along both edges, flickering forward.
                        float shift = frame.elapsed / 1000.0F * SPIKE_SCROLL * frame.width * BAND_TILE;
                        renderBand(spikes, frame, frame.width * SPIKE_WIDTH, false, 0.10F, -shift, el.spikeTint()[0] * frame.fade, el.spikeTint()[1] * frame.fade, el.spikeTint()[2] * frame.fade);
                    }
                }

                // Also into the blurred glow target (client/glow), same vertices.
                VertexConsumer glow = com.mojang.blaze3d.vertex.VertexMultiConsumer.create(consumers.getBuffer(el.glow()),
                        com.kimetsu.eternalnight.client.glow.GlowTarget.SOURCE.getBuffer(el.glow()));

                for (Frame frame : frames) {
                    if (frame.stroke.el != el) {
                        continue;
                    }
                    if (!frame.bandVisible()) {
                        continue;
                    }

                    if (frame.stroke.style == STYLE_BODY) {
                        renderBand(glow, frame, frame.width * GLOW_WIDTH, false, 0.06F, 0.0F, el.glowTint()[0] * frame.fade, el.glowTint()[1] * frame.fade, el.glowTint()[2] * frame.fade);
                    } else if (frame.stroke.style == STYLE_AFTERIMAGE) {
                        renderBand(glow, frame, frame.width, false, 0.0F, 0.0F, el.afterTint()[0] * frame.fade, el.afterTint()[1] * frame.fade, el.afterTint()[2] * frame.fade);
                    }
                }

                // Bloom: the core band again, added on top, so the white core burns brighter.
                VertexConsumer bloom = consumers.getBuffer(el.bloom());

                for (Frame frame : frames) {
                    if (frame.stroke.el != el) {
                        continue;
                    }
                    if (frame.stroke.style == STYLE_BODY && frame.bandVisible()) {
                        renderBand(bloom, frame, frame.width, false, -0.02F, 0.0F, el.bloomTint()[0] * frame.fade, el.bloomTint()[1] * frame.fade, el.bloomTint()[2] * frame.fade);
                    }
                }
            }
        });
    }

    /** Like {@link #add}, for a thin stroke meant to be seen close to the camera (first-person sword trail). */
    public static void addClose(WaterRibbonPayload payload) {
        nextClose = true;
        try {
            add(payload);
        } finally {
            nextClose = false;
        }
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

        int style = payload.style() & ((1 << ELEMENT_SHIFT) - 1);
        Element el = element(payload.style() >> ELEMENT_SHIFT);
        boolean curve = style == STYLE_BODY || style == STYLE_AFTERIMAGE;
        List<Vec3> points = curve ? catmullRom(control) : control;
        Vec3 center = curve ? centroid(points) : points.get(0);

        Stroke stroke = new Stroke(
                points.toArray(new Vec3[0]),
                cumulativeLength(points),
                center,
                Math.max(0.05F, payload.width()),
                Math.max(2, payload.lifetime()),
                style,
                Util.getMillis(),
                nextSeed++,
                new ArrayList<>(),
                nextClose,
                el
        );

        switch (style) {
            case STYLE_BODY -> buildStrokeCubes(stroke);
            case STYLE_BURST -> buildBurstCubes(stroke);
            case STYLE_RING -> buildRingCubes(stroke);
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

    // -------------------------------------------------------------------------
    // Timing
    // -------------------------------------------------------------------------

    /** Head races out during the first 28% of life, then the tail chases it. */
    private static float headAt(float progress) {
        return easeOutCubic(Mth.clamp(progress / 0.28F, 0.0F, 1.0F));
    }

    private static float tailAt(float progress) {
        float t = Mth.clamp((progress - 0.42F) / 0.58F, 0.0F, 1.0F);
        return t * t;
    }

    /** Inverse of {@link #headAt}: life fraction when the head reaches {@code f}. */
    private static float headReaches(float f) {
        return 0.28F * (1.0F - (float) Math.cbrt(1.0F - Mth.clamp(f, 0.0F, 1.0F)));
    }

    /** Inverse of {@link #tailAt}: life fraction when the tail reaches {@code f}. */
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

        // The band swells as the stroke lands, then thins while it drains away.
        float swell = 0.9F + 0.15F * Mth.sin(Mth.clamp(progress / 0.5F, 0.0F, 1.0F) * Mth.PI);

        float coreWidth = stroke.width * 0.5F * swell;

        // Camera inside the stroke: skip it, or it fills the whole screen.
        boolean curve = stroke.style == STYLE_BODY || stroke.style == STYLE_AFTERIMAGE;

        if (curve && nearestDistance(stroke) < coreWidth * 0.5F + 0.3F) {
            return null;
        }

        return new Frame(stroke, elapsed, progress, tail, head, coreWidth, fade);
    }

    /** Distance from the camera to the closest point of the stroke curve. */
    private static float nearestDistance(Stroke stroke) {
        double best = Double.MAX_VALUE;

        for (Vec3 point : stroke.points) {
            best = Math.min(best, point.distanceToSqr(camera));
        }

        return (float) Math.sqrt(best);
    }

    /** 1 at NEAR_FULL blocks from the camera or more, 0 at NEAR_ZERO or less. */
    private static float nearFade(Vec3 point) {
        float d = (float) point.distanceTo(camera);
        return drawingClose ? smoothstep(CLOSE_ZERO, CLOSE_FULL, d) : smoothstep(NEAR_ZERO, NEAR_FULL, d);
    }

    // -------------------------------------------------------------------------
    // Band (core and glow)
    // -------------------------------------------------------------------------

    /**
     * Draws a camera-facing band along the visible part of the stroke.
     *
     * @param opaque true for the cutout core strip (hidden near the camera); false
     *               for additive layers (faded near the camera)
     * @param push   how far to move it away from the camera (negative: towards), in core widths
     * @param shift  slides the texture along the stroke by this many blocks
     */
    private static void renderBand(VertexConsumer buffer, Frame frame, float width, boolean opaque, float push, float shift, float red, float green, float blue) {
        Stroke stroke = frame.stroke;
        drawingClose = stroke.close;
        float visible = frame.head - frame.tail;
        float tile = Math.max(0.2F, frame.width * BAND_TILE);

        // Stops along the curve, with exact breaks where a texture tile wraps.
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

            // Thin streaky tail, full belly; the head keeps its width.
            float local = (s - frame.tail) / Math.max(1.0E-4F, visible);
            float half = width * 0.5F * (0.35F + 0.65F * smoothstep(0.0F, 0.3F, local));
            Vec3 point = pointAt(stroke, s);
            Vec3 side = bandSide(stroke, s, point).scale(half);
            float near = nearFade(point);
            boolean tooClose = point.distanceTo(camera) < (drawingClose ? CLOSE_OPAQUE : NEAR_OPAQUE);

            if (push != 0.0F) {
                Vec3 away = point.subtract(camera);
                point = point.add(away.normalize().scale(push * frame.width * 2.0F));
            }

            if (previousPoint != null && !(opaque && (tooClose || previousTooClose)) && !(!opaque && near + previousNear <= 0.0F)) {
                // U from the tile the segment's midpoint sits in, so a wrap never lands mid-quad.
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

    /** Unit camera-facing side vector, oriented so +side is the outside of the curve. */
    private static Vec3 bandSide(Stroke stroke, float s, Vec3 point) {
        Vec3 tangent = tangentAt(stroke, s);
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

    private static void buildStrokeCubes(Stroke stroke) {
        float total = stroke.length[stroke.length.length - 1];

        if (total <= 1.0E-3F) {
            return;
        }

        // Cubes ride both edges of the band and leave its glowing core visible:
        // the inner edge in navy/royal, the outer edge in cyan/ice with white foam.
        float width = stroke.width;
        int lanesPerSide = Mth.clamp(Math.round(width / 0.9F), 1, 3);
        int lanes = lanesPerSide * 2;
        float size = Mth.clamp(width * 0.11F, 0.10F, 0.30F);
        float spacing = size * 1.25F;
        int slices = Math.max(2, Mth.floor(total / spacing));

        if (slices * lanes > MAX_CUBES_PER_STROKE) {
            slices = MAX_CUBES_PER_STROKE / lanes;
            spacing = total / slices;
        }

        int seed = stroke.seed;
        int index = 0;

        for (int slice = 0; slice <= slices; slice++) {
            for (int lane = 0; lane < lanes; lane++) {
                float r1 = hash(seed, index, 1);
                float r2 = hash(seed, index, 2);
                float r3 = hash(seed, index, 3);
                index++;

                boolean outer = lane >= lanesPerSide;
                int j = outer ? lane - lanesPerSide : lane;
                // 0 = next to the core, 1 = the far edge.
                float edge = lanesPerSide == 1 ? 1.0F : j / (float) (lanesPerSide - 1);

                // Thin out the lanes at random so the chain reads as loose cubes.
                if (r1 < (outer ? 0.15F : 0.35F)) {
                    continue;
                }

                float s = Mth.clamp((slice + (r2 - 0.5F) * 0.7F) * spacing, 0.0F, total);
                float f = s / total;
                float offset = (0.24F + 0.30F * (j + 0.5F) / lanesPerSide) * width;

                Cube cube = new Cube();
                cube.s = s;
                cube.across = (outer ? offset : -offset) + (r3 - 0.5F) * size * 0.6F;
                cube.depth = (hash(seed, index, 4) - 0.5F) * width * 0.3F;
                cube.size = size * (0.5F + 0.6F * f) * (0.75F + 0.5F * r2);
                cube.color = edgeColor(stroke.el, outer, edge, r3);
                cube.foam = outer && edge > 0.99F;
                cube.appearMs = headReaches(f) * stroke.lifetime * 50.0F;
                cube.breakMs = tailReaches(f) * stroke.lifetime * 50.0F + (r1 - 0.5F) * 120.0F;
                randomizeMotion(cube, seed, index);
                stroke.cubes.add(cube);

                // Extra foam lumps riding the outer edge.
                if (cube.foam && r2 > 0.5F) {
                    Cube lump = cube.copy();
                    lump.across += size * (0.8F + 0.6F * r3);
                    lump.s = Math.min(total, cube.s + spacing * 0.5F);
                    lump.size = cube.size * 0.7F;
                    lump.color = r3 > 0.4F ? stroke.el.core() : stroke.el.light();
                    randomizeMotion(lump, seed, index + 7919);
                    stroke.cubes.add(lump);
                }
            }
        }
    }

    private static int edgeColor(Element el, boolean outer, float edge, float random) {
        if (outer) {
            if (edge > 0.99F) {
                return el.core();
            }

            return random > 0.5F ? el.light() : el.mid();
        }

        if (edge > 0.99F) {
            return random > 0.7F ? el.outline() : el.dark();
        }

        return random > 0.5F ? el.cube() : el.mid();
    }
    /** A hit: cubes flung out of one point. points[0] is the centre, width the radius. */
    private static void buildBurstCubes(Stroke stroke) {
        float radius = stroke.width;
        int count = Mth.clamp(Math.round(radius * 30.0F), 10, 70);
        int seed = stroke.seed;

        for (int i = 0; i < count; i++) {
            float r1 = hash(seed, i, 1);
            float r2 = hash(seed, i, 2);
            float r3 = hash(seed, i, 3);

            // Spread over a sphere, biased upward.
            float y = 1.0F - 1.7F * hash(seed, i, 4);
            float ring = Mth.sqrt(Math.max(0.0F, 1.0F - y * y));
            float angle = i * 2.3999632F + r1;
            float speed = (2.5F + 4.0F * r2) * Math.max(0.6F, radius);

            Cube cube = new Cube();
            cube.velocity = new Vec3(Mth.cos(angle) * ring * speed, (y * 0.8F + 0.5F) * speed, Mth.sin(angle) * ring * speed);
            cube.size = 0.10F + 0.18F * r3;
            cube.color = r1 < 0.4F ? stroke.el.core() : r1 < 0.6F ? stroke.el.light() : r1 < 0.85F ? stroke.el.mid() : stroke.el.dark();
            cube.spin = new Vec3((r1 - 0.5F) * 14.0F, (r2 - 0.5F) * 14.0F, (r3 - 0.5F) * 14.0F);
            cube.tilt = new Vec3(r1 * 6.0F, r2 * 6.0F, r3 * 6.0F);
            stroke.cubes.add(cube);
        }
    }

    /** A ripple: a ring of cubes that expands on the ground. points[1] - points[0] is the axis. */
    private static void buildRingCubes(Stroke stroke) {
        float radius = stroke.width;
        int count = Mth.clamp(Math.round(radius * 11.0F), 12, 72);
        int seed = stroke.seed;

        for (int i = 0; i < count; i++) {
            float r1 = hash(seed, i, 1);

            Cube cube = new Cube();
            cube.s = (i + r1 * 0.4F) / count * Mth.TWO_PI;
            cube.size = 0.16F + 0.14F * hash(seed, i, 2);
            cube.color = i % 3 == 0 ? stroke.el.core() : i % 3 == 1 ? stroke.el.light() : stroke.el.mid();
            cube.tilt = new Vec3(r1 * 0.6F, hash(seed, i, 3) * 6.0F, 0.0F);
            cube.across = hash(seed, i, 4);
            stroke.cubes.add(cube);
        }
    }

    private static void randomizeMotion(Cube cube, int seed, int index) {
        float r4 = hash(seed, index, 5);
        float r5 = hash(seed, index, 6);
        float r6 = hash(seed, index, 7);

        cube.tilt = new Vec3((r4 - 0.5F) * 0.7F, r5 * Mth.TWO_PI, (r6 - 0.5F) * 0.7F);
        cube.spin = new Vec3((r4 - 0.5F) * 10.0F, (r5 - 0.5F) * 10.0F, (r6 - 0.5F) * 10.0F);
        // Break velocity in the stroke's local frame: x outward, y up, z along the swing.
        cube.velocity = new Vec3(0.8F + 2.0F * r4, 0.5F + 2.0F * r5, (r6 - 0.3F) * 2.5F);
    }

    // -------------------------------------------------------------------------
    // Cubes: animation and drawing
    // -------------------------------------------------------------------------

    private static void renderCubes(VertexConsumer buffer, Frame frame) {
        Stroke stroke = frame.stroke;
        drawingClose = stroke.close;

        for (Cube cube : stroke.cubes) {
            if (cubesThisFrame >= MAX_CUBES_PER_FRAME) {
                return;
            }

            switch (stroke.style) {
                case STYLE_BODY -> strokeCube(buffer, stroke, cube, frame.elapsed);
                case STYLE_BURST -> burstCube(buffer, stroke, cube, frame.elapsed);
                case STYLE_RING -> ringCube(buffer, stroke, cube, frame.progress);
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

        // Pop in with a small overshoot, then drift outward a little.
        float pop = Mth.clamp(age / 90.0F, 0.0F, 1.0F);
        float scale = pop < 1.0F ? pop * (1.0F + 0.35F * Mth.sin(pop * Mth.PI)) : 1.0F;
        float drift = 0.25F * Mth.clamp(age / 500.0F, 0.0F, 1.0F)
                * (0.5F + Math.abs(cube.across) / Math.max(0.1F, stroke.width));

        Vec3 position = base
                .add(outward.scale(cube.across + drift * Math.signum(cube.across + 1.0E-3F)))
                .add(normal.scale(cube.depth));

        float spinTime = age / 1000.0F * 0.15F;
        float broken = (elapsed - cube.breakMs) / 1000.0F;

        if (broken > 0.0F) {
            if (broken > BREAK_SECONDS) {
                return;
            }

            Vec3 velocity = outward.scale(cube.velocity.x).add(UP.scale(cube.velocity.y)).add(tangent.scale(cube.velocity.z));

            if (cube.foam) {
                // Foam bursts into tiny white cubes instead of falling as one.
                int salt = Float.floatToIntBits(cube.s);

                for (int i = 0; i < 3; i++) {
                    float r1 = hash(stroke.seed, i, salt);
                    float r2 = hash(stroke.seed, i + 3, salt);
                    Vec3 kick = velocity.add((r1 - 0.5F) * 3.0F, r2 * 2.0F, (r2 - 0.5F) * 3.0F);
                    Vec3 at = position.add(kick.scale(broken)).add(0.0D, -0.3F * GRAVITY * stroke.el.gravity() * broken * broken, 0.0D);
                    float small = cube.size * 0.4F * (1.0F - broken / BREAK_SECONDS);

                    if (small > 0.01F) {
                        cube(buffer, at, small, cube.tilt.add(cube.spin.scale(broken)), i == 0 ? stroke.el.light() : stroke.el.core());
                    }
                }
                return;
            }

            position = position.add(velocity.scale(broken)).add(0.0D, -0.5F * GRAVITY * stroke.el.gravity() * broken * broken, 0.0D);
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

        // Drag keeps the burst tight; gravity pulls the cubes down.
        float travel = (1.0F - (float) Math.exp(-3.0F * t)) / 3.0F;
        Vec3 position = stroke.center
                .add(cube.velocity.scale(travel))
                .add(0.0D, -0.25F * GRAVITY * stroke.el.gravity() * t * t, 0.0D);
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
        float hop = Mth.sin(Mth.clamp(progress * 1.6F - cube.across * 0.3F, 0.0F, 1.0F) * Mth.PI) * 0.45F;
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

    /**
     * One flat-shaded cube: top faces full colour, sides 80%, bottom 60%.
     * Only the faces turned towards the camera are emitted.
     */
    private static void cube(VertexConsumer buffer, Vec3 center, float size, Vec3 rotation, int rgb) {
        // Cubes shrink away as they get close to the camera.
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

    /** The face whose outward half-extent is {@code n}, spanned by {@code u} and {@code v}. */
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

    /**
     * Emits quad a-b-c-d (a, d on the {@code v0} edge; a, b on the {@code u0}
     * edge), wound so that it faces the camera.
     *
     * <p>The no-cull entity pipeline lights back faces with the light inverted,
     * which would turn half the quads dark. Facing the camera with an up normal,
     * a quad is always fully lit.</p>
     *
     * <p>{@code k0} and {@code k1} scale the colour on the u0 and u1 edges
     * (used to fade additive layers near the camera).</p>
     */
    private static void quad(
            VertexConsumer buffer,
            Vec3 a, Vec3 b, Vec3 c, Vec3 d,
            float u0, float u1, float v0, float v1,
            float red, float green, float blue,
            float k0, float k1
    ) {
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
    // Curve queries (by distance along the curve)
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
        return lerp(stroke.points[i], stroke.points[i + 1], k);
    }

    private static Vec3 tangentAt(Stroke stroke, float s) {
        int i = segmentAt(stroke.length, s);
        Vec3 previous = stroke.points[Math.max(0, i - 1)];
        Vec3 next = stroke.points[Math.min(stroke.points.length - 1, i + 2)];
        Vec3 tangent = next.subtract(previous);

        return tangent.lengthSqr() < 1.0E-8D ? new Vec3(1.0D, 0.0D, 0.0D) : tangent.normalize();
    }

    /** Unit vector pointing away from the curve's centre, perpendicular to the tangent. */
    private static Vec3 outwardAt(Stroke stroke, Vec3 point, Vec3 tangent) {
        Vec3 outward = point.subtract(stroke.center);

        // Straight strokes have no "outside": use up instead.
        if (outward.lengthSqr() < 0.04D || Math.abs(outward.normalize().dot(tangent)) > 0.9D) {
            outward = UP;
        }

        outward = outward.subtract(tangent.scale(outward.dot(tangent)));

        if (outward.lengthSqr() < 1.0E-6D) {
            outward = Math.abs(tangent.y) > 0.9D ? new Vec3(1.0D, 0.0D, 0.0D) : UP.subtract(tangent.scale(tangent.y));
        }

        return outward.normalize();
    }

    // -------------------------------------------------------------------------
    // Helpers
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
                double t2 = t * t;
                double t3 = t2 * t;

                out.add(new Vec3(
                        cr(p0.x, p1.x, p2.x, p3.x, t, t2, t3),
                        cr(p0.y, p1.y, p2.y, p3.y, t, t2, t3),
                        cr(p0.z, p1.z, p2.z, p3.z, t, t2, t3)
                ));
            }
        }

        out.add(control.get(n - 1));
        return out;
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

    /** Stable pseudo-random value in [0, 1). */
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

    private record Stroke(
            Vec3[] points,
            float[] length,
            Vec3 center,
            float width,
            int lifetime,
            int style,
            long start,
            int seed,
            List<Cube> cubes,
            boolean close,
            Element el
    ) {
        boolean expired(long now) {
            return now - start > lifetime * 50L + (long) (BREAK_SECONDS * 1000.0F) + 300L;
        }
    }

    /** The visible part of one stroke for the frame being drawn. */
    private record Frame(Stroke stroke, float elapsed, float progress, float tail, float head, float width, float fade) {
        boolean bandVisible() {
            return progress < 1.0F && head - tail > 0.05F;
        }
    }

    /**
     * One voxel. For strokes, {@code s} is the distance along the curve and
     * {@code across}/{@code depth} the offsets in the curve's frame; bursts and
     * rings reuse the fields for their own layout.
     */
    private static final class Cube {
        float s;
        float across;
        float depth;
        float size;
        int color;
        boolean foam;
        float appearMs;
        float breakMs;
        Vec3 tilt = Vec3.ZERO;
        Vec3 spin = Vec3.ZERO;
        Vec3 velocity = Vec3.ZERO;

        Cube copy() {
            Cube copy = new Cube();
            copy.s = s;
            copy.across = across;
            copy.depth = depth;
            copy.size = size;
            copy.color = color;
            copy.foam = foam;
            copy.appearMs = appearMs;
            copy.breakMs = breakMs;
            copy.tilt = tilt;
            copy.spin = spin;
            copy.velocity = velocity;
            return copy;
        }
    }
}
