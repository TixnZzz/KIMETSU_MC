package com.kimetsu.eternalnight.client.limb;

import com.kimetsu.eternalnight.KIMETSUETERNALNIGHT;
import com.kimetsu.eternalnight.character.SeveredLimb;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;

import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.state.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.DefaultPlayerSkin;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.PlayerModelType;
import net.minecraft.world.entity.player.PlayerSkin;

/**
 * Draws a {@link SeveredLimb} (ported from the P6 spike) with the owner's own
 * arm and skin: tumbling in the air, then lying flat on a growing blood pool.
 */
public class SeveredLimbRenderer extends EntityRenderer<SeveredLimb, SeveredLimbRenderer.State> {

    private static final ResourceLocation BLOOD = KIMETSUETERNALNIGHT.id("textures/entity/severed_blood.png");
    private static final float SCALE = 0.9375F;

    private final ModelPart wideRight;
    private final ModelPart wideLeft;
    private final ModelPart slimRight;
    private final ModelPart slimLeft;
    private final ModelPart pool;

    public SeveredLimbRenderer(EntityRendererProvider.Context context) {
        super(context);
        ModelPart wide = context.bakeLayer(ModelLayers.PLAYER);
        ModelPart slim = context.bakeLayer(ModelLayers.PLAYER_SLIM);
        this.wideRight = wide.getChild("right_arm");
        this.wideLeft = wide.getChild("left_arm");
        this.slimRight = slim.getChild("right_arm");
        this.slimLeft = slim.getChild("left_arm");
        MeshDefinition mesh = new MeshDefinition();
        mesh.getRoot().addOrReplaceChild("pool",
                CubeListBuilder.create().texOffs(0, 0).addBox(-6.0F, 0.0F, -6.0F, 12.0F, 0.0F, 12.0F),
                PartPose.ZERO);
        this.pool = LayerDefinition.create(mesh, 64, 16).bakeRoot().getChild("pool");
    }

    public static final class State extends EntityRenderState {
        int side;
        float yaw;
        float roll;
        float tumble;
        float poolGrow;
        PlayerSkin skin;
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(SeveredLimb limb, State state, float partialTick) {
        super.extractRenderState(limb, state, partialTick);
        state.side = limb.side();
        state.yaw = limb.getYRot();
        if (limb.clientSkin == null && Minecraft.getInstance().level != null
                && Minecraft.getInstance().level.getEntity(limb.ownerId()) instanceof AbstractClientPlayer owner) {
            limb.clientSkin = owner.getSkin();
        }
        state.skin = limb.clientSkin instanceof PlayerSkin skin ? skin : DefaultPlayerSkin.getDefaultSkin();
        if (limb.landedTick < 0) {
            float t = limb.tickCount + partialTick;
            state.roll = t * 28.0F;
            state.tumble = t * 17.0F;
            state.poolGrow = 0.0F;
        } else {
            state.roll = 90.0F;
            state.tumble = 0.0F;
            state.poolGrow = Math.min(1.0F, (limb.tickCount - limb.landedTick + partialTick) / 40.0F);
        }
    }

    @Override
    public void submit(State state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
        if (state.poolGrow > 0.0F) {
            poseStack.pushPose();
            poseStack.translate(0.0, 0.015, 0.0);
            poseStack.mulPose(Axis.YP.rotationDegrees(-state.yaw));
            float s = 0.4F + 1.3F * state.poolGrow;
            poseStack.scale(s, 1.0F, s);
            collector.submitModelPart(pool, poseStack, RenderType.entityCutoutNoCull(BLOOD),
                    state.lightCoords, OverlayTexture.NO_OVERLAY, null);
            poseStack.popPose();
        }
        boolean slim = state.skin.model() == PlayerModelType.SLIM;
        ModelPart arm = state.side == 0 ? (slim ? slimRight : wideRight) : (slim ? slimLeft : wideLeft);
        poseStack.pushPose();
        poseStack.translate(0.0, 2.0 / 16.0 * SCALE, 0.0); // half the arm's width: rests on the ground
        poseStack.mulPose(Axis.YP.rotationDegrees(-state.yaw));
        poseStack.mulPose(Axis.ZP.rotationDegrees(state.roll));
        poseStack.mulPose(Axis.XP.rotationDegrees(state.tumble));
        poseStack.scale(-SCALE, -SCALE, SCALE); // model space: y down, like living renderers
        poseStack.translate(0.0, -4.0 / 16.0, 0.0); // arm centre (4 px below the shoulder) to the origin
        arm.resetPose();
        arm.x = 0.0F;
        arm.y = 0.0F;
        arm.z = 0.0F;
        arm.xRot = 0.0F;
        arm.yRot = 0.0F;
        arm.zRot = 0.0F;
        arm.visible = true;
        collector.submitModelPart(arm, poseStack, RenderType.entityCutoutNoCull(state.skin.body().texturePath()),
                state.lightCoords, OverlayTexture.NO_OVERLAY, null);
        poseStack.popPose();
        super.submit(state, poseStack, collector, camera);
    }
}
