package com.kimetsu.eternalnight.client.vfx;

import com.mojang.blaze3d.vertex.VertexConsumer;

import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;

import org.joml.Matrix4f;

/**
 * Oriented voxel boxes in the Water style (VFX_STYLE_GUIDE §3 "Cubes"):
 * the same {@code water_voxel} texture, flat shade (top 100 %, sides 80 %,
 * bottom 60 %), only faces turned to the camera, every quad wound to face the
 * camera with an up normal and full-bright light (never grey). Additive
 * shells use the energy-swirl pipeline, so they only brighten.
 *
 * <p>Call {@link #begin} once per frame, then {@link #box}. Boxes shrink
 * away near the camera ({@link #nearFade}) so an effect wrapped around the
 * player never fills the screen.</p>
 */
public final class VoxelDraw {

    public static final ResourceLocation VOXEL_TEXTURE =
            ResourceLocation.fromNamespaceAndPath("kimetsu", "textures/particle/water_voxel.png");
    public static final RenderType SOLID = RenderType.entityCutoutNoCull(VOXEL_TEXTURE);
    public static final RenderType GLOW = RenderType.energySwirl(VOXEL_TEXTURE, 0.0F, 0.0F);

    // Water palette (VFX_STYLE_GUIDE §2).
    public static final int WHITE = 0xFFFFFF;
    public static final int ICE = 0xCDF2FF;
    public static final int CYAN = 0x5AC8FA;
    public static final int MID = 0x2896EB;
    public static final int ROYAL = 0x1E64DC;
    public static final int NAVY = 0x0C1640;

    private static final float NEAR_FULL = 2.6F;
    private static final float NEAR_ZERO = 1.0F;

    private static final Matrix4f MATRIX = new Matrix4f();
    private static Vec3 camera = Vec3.ZERO;
    private static int boxes;

    private VoxelDraw() {
    }

    public static void begin(Vec3 cameraPosition) {
        camera = cameraPosition;
        MATRIX.identity().translate((float) -camera.x, (float) -camera.y, (float) -camera.z);
        boxes = 0;
    }

    public static Vec3 camera() {
        return camera;
    }

    /** Boxes drawn since {@link #begin} (for the per-frame cap). */
    public static int count() {
        return boxes;
    }

    /** 1 far away, 0 at the lens. */
    public static float nearFade(Vec3 point) {
        float d = (float) point.distanceTo(camera);
        if (d >= NEAR_FULL) {
            return 1.0F;
        }
        if (d <= NEAR_ZERO) {
            return 0.0F;
        }
        float t = (d - NEAR_ZERO) / (NEAR_FULL - NEAR_ZERO);
        return t * t * (3.0F - 2.0F * t);
    }

    /**
     * One box: centre, three half-extent axes (any orientation), colour.
     * {@code glow} = additive pass (colour is light added, scale it down to fade).
     */
    public static void box(VertexConsumer buffer, Vec3 center, Vec3 ax, Vec3 ay, Vec3 az, int rgb, float brightness, boolean glow) {
        float fade = nearFade(center);
        if (fade <= 0.02F) {
            return;
        }
        if (fade < 1.0F) {
            ax = ax.scale(fade);
            ay = ay.scale(fade);
            az = az.scale(fade);
        }
        boxes++;
        float r = ((rgb >> 16) & 0xFF) / 255.0F * brightness;
        float g = ((rgb >> 8) & 0xFF) / 255.0F * brightness;
        float b = (rgb & 0xFF) / 255.0F * brightness;

        face(buffer, center, ax, ay, az, r, g, b, glow);
        face(buffer, center, ax.scale(-1.0D), ay, az, r, g, b, glow);
        face(buffer, center, ay, az, ax, r, g, b, glow);
        face(buffer, center, ay.scale(-1.0D), az, ax, r, g, b, glow);
        face(buffer, center, az, ax, ay, r, g, b, glow);
        face(buffer, center, az.scale(-1.0D), ax, ay, r, g, b, glow);
    }

    /** Axis-aligned cube of edge {@code size}. */
    public static void cube(VertexConsumer buffer, Vec3 center, double size, int rgb) {
        double h = size * 0.5D;
        box(buffer, center, new Vec3(h, 0, 0), new Vec3(0, h, 0), new Vec3(0, 0, h), rgb, 1.0F, false);
    }

    private static void face(VertexConsumer buffer, Vec3 center, Vec3 n, Vec3 u, Vec3 v,
                             float r, float g, float b, boolean glow) {
        Vec3 middle = center.add(n);
        if (!glow && n.dot(camera.subtract(middle)) <= 0.0D) {
            return;
        }
        float shade = glow ? 1.0F : 0.8F + 0.2F * (float) (n.y / Math.max(1.0E-4D, n.length()));
        Vec3 a = middle.add(u).add(v);
        Vec3 bb = middle.add(u).subtract(v);
        Vec3 c = middle.subtract(u).subtract(v);
        Vec3 d = middle.subtract(u).add(v);
        quad(buffer, a, bb, c, d, r * shade, g * shade, b * shade);
    }

    private static void quad(VertexConsumer buffer, Vec3 a, Vec3 b, Vec3 c, Vec3 d, float r, float g, float bl) {
        Vec3 normal = b.subtract(a).cross(c.subtract(a));
        if (normal.dot(camera.subtract(a)) >= 0.0D) {
            vertex(buffer, a, 0.0F, 0.0F, r, g, bl);
            vertex(buffer, b, 0.0F, 1.0F, r, g, bl);
            vertex(buffer, c, 1.0F, 1.0F, r, g, bl);
            vertex(buffer, d, 1.0F, 0.0F, r, g, bl);
        } else {
            vertex(buffer, a, 0.0F, 0.0F, r, g, bl);
            vertex(buffer, d, 1.0F, 0.0F, r, g, bl);
            vertex(buffer, c, 1.0F, 1.0F, r, g, bl);
            vertex(buffer, b, 0.0F, 1.0F, r, g, bl);
        }
    }

    private static void vertex(VertexConsumer buffer, Vec3 p, float u, float v, float r, float g, float b) {
        buffer.addVertex(MATRIX, (float) p.x, (float) p.y, (float) p.z)
                .setColor(r, g, b, 1.0F)
                .setUv(u, v)
                .setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(LightTexture.FULL_BRIGHT)
                .setNormal(0.0F, 1.0F, 0.0F);
    }
}
