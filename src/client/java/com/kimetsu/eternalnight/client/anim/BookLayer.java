package com.kimetsu.eternalnight.client.anim;

import com.kimetsu.eternalnight.KIMETSUETERNALNIGHT;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;

import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/**
 * Draws the character book in a player's hands while they read it, so
 * everyone nearby sees them studying (state from {@link PlayerAnimator}).
 *
 * <p>The book is a Taisho-era Japanese thread-bound book: indigo cloth covers,
 * a title slip on the front cover, washi pages with vertical text. It is bound
 * on the right, so the front cover sits on the reader's right and pages turn
 * from the reader's left to their right. Texture: {@code tools/anim/gen_book_texture.py}.
 *
 * <p>Book space (pixels, y down): the spine runs along y at x = 0, the pages
 * face +z (towards the reader), the left half spans x &lt; 0.
 */
public class BookLayer extends RenderLayer<AvatarRenderState, PlayerModel> {

    private static final ResourceLocation TEXTURE =
            ResourceLocation.fromNamespaceAndPath(KIMETSUETERNALNIGHT.MOD_ID, "textures/entity/character_book.png");
    private static final float OPEN_ANGLE = 14.0F * Mth.DEG_TO_RAD;
    private static final float CLOSED_ANGLE = 90.0F * Mth.DEG_TO_RAD;
    private static final float PAGE_THICKNESS = 2.0F;
    private static final float FLIP_EVERY = 2.6F;
    private static final float FLIP_TIME = 0.5F;

    private final ModelPart root;
    private final ModelPart left;
    private final ModelPart right;
    private final ModelPart flip;

    public BookLayer(RenderLayerParent<AvatarRenderState, PlayerModel> parent) {
        super(parent);
        this.root = build();
        this.left = root.getChild("left");
        this.right = root.getChild("right");
        this.flip = root.getChild("flip");
    }

    private static ModelPart build() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition parts = mesh.getRoot();
        parts.addOrReplaceChild("left", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-13.0F, -8.5F, -1.0F, 13.0F, 17.0F, 1.0F)
                .texOffs(0, 20).addBox(-12.0F, -8.0F, 0.0F, 12.0F, 16.0F, PAGE_THICKNESS), PartPose.ZERO);
        parts.addOrReplaceChild("right", CubeListBuilder.create()
                .texOffs(32, 0).addBox(0.0F, -8.5F, -1.0F, 13.0F, 17.0F, 1.0F)
                .texOffs(32, 20).addBox(0.0F, -8.0F, 0.0F, 12.0F, 16.0F, PAGE_THICKNESS), PartPose.ZERO);
        parts.addOrReplaceChild("flip", CubeListBuilder.create()
                .texOffs(64, 0).addBox(0.0F, -8.0F, 0.0F, 12.0F, 16.0F, 0.0F),
                PartPose.offset(0.0F, 0.0F, PAGE_THICKNESS + 0.05F));
        return LayerDefinition.create(mesh, 128, 64).bakeRoot();
    }

    @Override
    public void submit(PoseStack poseStack, SubmitNodeCollector collector, int light, AvatarRenderState state,
                       float yRot, float xRot) {
        float age = state.ageInTicks / 20.0F;
        float open = PlayerAnimator.bookOpen(state.id, age);
        if (open < 0.0F || state.isInvisible) {
            return;
        }
        float reading = age - PlayerAnimator.readingSince(state.id);
        pose(Mth.clamp(open, 0.0F, 1.0F), reading);

        poseStack.pushPose();
        // Follow the upper body (torso turns move the body part), then sit between the hands.
        getParentModel().body.translateAndRotate(poseStack);
        poseStack.translate(0.0F, 0.40F, -0.64F);
        // Tilt the pages up towards the reader's eyes.
        poseStack.mulPose(Axis.XP.rotationDegrees(52.0F));
        poseStack.scale(0.4F, 0.4F, 0.4F);
        collector.submitModelPart(root, poseStack, RenderType.entityCutoutNoCull(TEXTURE), light,
                OverlayTexture.NO_OVERLAY, null);
        poseStack.popPose();
    }

    /** Opens the two halves and turns a page now and then. */
    private void pose(float open, float reading) {
        float half = Mth.lerp(open, CLOSED_ANGLE, OPEN_ANGLE);
        float slide = PAGE_THICKNESS * Mth.sin(half);
        left.yRot = half;
        left.x = -slide;
        right.yRot = -half;
        right.x = slide;

        float t = (reading - 0.8F) % FLIP_EVERY;
        flip.visible = open >= 1.0F && reading > 0.8F && t < FLIP_TIME;
        if (flip.visible) {
            float p = t / FLIP_TIME;
            p = p * p * (3.0F - 2.0F * p);
            // Starts lying on the reader's left half (book +x) and lands on the right half.
            flip.yRot = Mth.lerp(p, -half, -(Mth.PI - half));
        }
    }
}
