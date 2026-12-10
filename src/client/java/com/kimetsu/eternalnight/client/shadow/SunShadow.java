package com.kimetsu.eternalnight.client.shadow;

import com.kimetsu.eternalnight.client.glow.GfxConfig;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.phys.AABB;

import org.joml.Matrix4f;
import org.joml.Vector3f;

import java.util.List;

/**
 * Sun/moon shadows for players and mobs (MID/HIGH). Vanilla's round shadow stays on LOW,
 * in caves and with an Iris shaderpack. The shadow is vanilla's own blob, stretched along
 * the ground away from the sun (day) or moon (night), longer the lower the light.
 * Mixins: EntityRendererShadowMixin widens the ground search, EntityRenderDispatcherShadowMixin draws.
 */
public final class SunShadow {

    private static final RenderType TYPE = RenderType.entityShadow(ResourceLocation.withDefaultNamespace("textures/misc/shadow.png"));
    /** Most extra length, as a share of the round shadow (1.25 = 2.25x long). */
    private static final float MAX_STRETCH = 1.25F;

    private SunShadow() {
    }

    /**
     * Extra length k of this entity's shadow (shadow is (1+k) times as long); 0 = vanilla round.
     * Deterministic within a frame: extraction and submit both call it and must agree.
     */
    public static float stretch(EntityRenderState state) {
        if (!(state instanceof LivingEntityRenderState) || !GfxConfig.active()
                || GfxConfig.quality() == GfxConfig.Quality.LOW) {
            return 0.0F;
        }
        ClientLevel level = Minecraft.getInstance().level;
        if (level == null || !level.dimensionType().hasSkyLight()) {
            return 0.0F;
        }
        float h = Math.abs(Mth.cos(level.getSunAngle(1.0F))); // height of the sun or moon, 0..1
        float cot = Mth.sqrt(1.0F - h * h) / Math.max(h, 0.05F);
        float horizon = smooth(0.03F, 0.2F, h); // light at the horizon: fade back to round, no flip pop
        int sky = level.getBrightness(LightLayer.SKY, BlockPos.containing(state.x, state.y + 0.5D, state.z));
        float open = Mth.clamp((sky - 8) / 7.0F, 0.0F, 1.0F); // caves / under roofs: round
        float k = Math.min(MAX_STRETCH, 0.5F * cot) * horizon * open;
        return k < 0.05F ? 0.0F : k;
    }

    /** World X sign the shadow points to (the sun and moon cross the sky along X). */
    private static float dirX() {
        ClientLevel level = Minecraft.getInstance().level;
        float a = level.getSunAngle(1.0F);
        // Sun dir = (-sin a, cos a); light is the sun by day, the moon (opposite) by night.
        return Mth.cos(a) >= 0.0F ? Math.signum(Mth.sin(a)) : -Math.signum(Mth.sin(a));
    }

    /** Draws the stretched shadow from vanilla's pieces; {@code radius} is the widened search radius. */
    public static void submit(SubmitNodeCollector collector, PoseStack poseStack, float radius,
                              List<EntityRenderState.ShadowPiece> pieces, float k) {
        float dx = dirX();
        if (dx == 0.0F) {
            return;
        }
        float r = radius / (1.0F + 2.0F * k); // undo the widening in EntityRendererShadowMixin
        float s = 1.0F + k;
        float off = k * r; // centre moves out so the near edge stays under the feet
        float fade = 1.0F / Mth.sqrt(s); // same darkness spread over a longer patch
        List<EntityRenderState.ShadowPiece> list = List.copyOf(pieces);
        collector.submitCustomGeometry(poseStack, TYPE, (pose, vc) -> {
            Matrix4f m = pose.pose();
            for (EntityRenderState.ShadowPiece piece : list) {
                AABB b = piece.shapeBelow().bounds();
                float x0 = piece.relativeX() + (float) b.minX;
                float x1 = piece.relativeX() + (float) b.maxX;
                float y = piece.relativeY() + (float) b.minY;
                float z0 = piece.relativeZ() + (float) b.minZ;
                float z1 = piece.relativeZ() + (float) b.maxZ;
                int color = ARGB.white(piece.alpha() * fade);
                // Same corner order as vanilla ShadowFeatureRenderer.
                vertex(m, vc, color, x0, y, z0, r, s, off, dx);
                vertex(m, vc, color, x0, y, z1, r, s, off, dx);
                vertex(m, vc, color, x1, y, z1, r, s, off, dx);
                vertex(m, vc, color, x1, y, z0, r, s, off, dx);
            }
        });
    }

    private static void vertex(Matrix4f m, VertexConsumer vc, int color, float x, float y, float z,
                               float r, float s, float off, float dx) {
        // Ellipse: squeeze the along-shadow axis by s around a centre moved off along dx. Affine, so exact per quad.
        float along = (x * dx - off) / s;
        float u = -(along * dx) / (2.0F * r) + 0.5F;
        float v = -z / (2.0F * r) + 0.5F;
        Vector3f p = m.transformPosition(x, y, z, new Vector3f());
        vc.addVertex(p.x(), p.y(), p.z(), color, u, v, OverlayTexture.NO_OVERLAY, LightTexture.FULL_BRIGHT, 0.0F, 1.0F, 0.0F);
    }

    private static float smooth(float e0, float e1, float x) {
        float t = Mth.clamp((x - e0) / (e1 - e0), 0.0F, 1.0F);
        return t * t * (3.0F - 2.0F * t);
    }
}
