package com.kimetsu.eternalnight.client.sheath;

import com.kimetsu.eternalnight.KIMETSUETERNALNIGHT;
import com.mojang.blaze3d.vertex.PoseStack;

import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.component.DataComponents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import org.joml.Matrix3f;
import org.joml.Quaternionf;

/**
 * The saya worn at the left hip, edge up, the way a Demon Slayer carries the
 * Nichirin blade. While the blade is sheathed it is drawn in the saya too:
 * both use the katana model frame (tools/models/gen_nichirin_saya.py), so the
 * blade hides inside and only the tsuba and tsuka show at the mouth.
 */
public class SheathLayer extends RenderLayer<AvatarRenderState, PlayerModel> {

    /** The saya is an item model only (items/nichirin_saya.json), not a real item. */
    private static final ItemStack SAYA = sayaStack();

    /** Size at the hip: model units to blocks (the held katana uses 0.8). */
    public static float scale = 0.72F;
    /** Downward tilt of the saya towards the back, degrees. */
    public static float tilt = 16.0F;
    /** Koiguchi (mouth) height in model units: placed on the anchor. */
    private static final float MOUTH_Y = 4.6F;
    /** Mouth position on the body, model pixels (x+ = left side of the player, y+ down, z- front). */
    public static float ax = 4.35F;
    public static float ay = 10.6F;
    public static float az = -2.2F;

    private final ItemStackRenderState saya = new ItemStackRenderState();
    private final ItemStackRenderState blade = new ItemStackRenderState();

    public SheathLayer(RenderLayerParent<AvatarRenderState, PlayerModel> parent) {
        super(parent);
    }

    private static ItemStack sayaStack() {
        ItemStack stack = new ItemStack(Items.STICK);
        stack.set(DataComponents.ITEM_MODEL, KIMETSUETERNALNIGHT.id("nichirin_saya"));
        return stack;
    }

    /**
     * Item frame to body frame. The columns are where the item axes go in body
     * model space (x+ = left of the player, y+ = down, z+ = back): the edge (+X)
     * points up (square to the blade), the blade (+Y) back and a little down, and
     * +Z = X cross Y.
     */
    private static Quaternionf orientation() {
        float s = Mth.sin(tilt * Mth.DEG_TO_RAD);
        float c = Mth.cos(tilt * Mth.DEG_TO_RAD);
        float[] edge = {0.0F, -c, s};
        float[] blade = {0.0F, s, c};
        float[] flat = {edge[1] * blade[2] - edge[2] * blade[1], edge[2] * blade[0] - edge[0] * blade[2],
                edge[0] * blade[1] - edge[1] * blade[0]};
        // JOML Matrix3f(m00, m01, m02, m10, ...) takes column by column.
        Matrix3f m = new Matrix3f(
                edge[0], edge[1], edge[2],
                blade[0], blade[1], blade[2],
                flat[0], flat[1], flat[2]);
        return new Quaternionf().setFromNormalized(m);
    }

    @Override
    public void submit(PoseStack poseStack, SubmitNodeCollector collector, int light, AvatarRenderState state,
                       float yRot, float xRot) {
        Minecraft mc = Minecraft.getInstance();
        if (state.isInvisible || mc.level == null) {
            return;
        }
        Entity entity = mc.level.getEntity(state.id);
        if (!(entity instanceof Player player) || !SheathClient.wearsSaya(player)) {
            return;
        }
        boolean sheathed = !SheathClient.bladeInHand(player);

        poseStack.pushPose();
        getParentModel().body.translateAndRotate(poseStack);
        poseStack.translate(ax / 16.0F, ay / 16.0F, az / 16.0F);
        poseStack.mulPose(orientation());
        poseStack.scale(scale, scale, scale);
        // Mouth on the anchor; then undo the item renderer's own -0.5 centring.
        poseStack.translate(0.0F, -MOUTH_Y / 16.0F, 0.0F);
        poseStack.translate(0.5F, 0.5F, 0.5F);

        mc.getItemModelResolver().updateForTopItem(saya, SAYA, ItemDisplayContext.NONE, mc.level, null, 0);
        saya.submit(poseStack, collector, light, OverlayTexture.NO_OVERLAY, 0);
        if (sheathed) {
            mc.getItemModelResolver().updateForTopItem(blade, player.getMainHandItem(), ItemDisplayContext.NONE,
                    mc.level, null, 0);
            blade.submit(poseStack, collector, light, OverlayTexture.NO_OVERLAY, 0);
        }
        poseStack.popPose();
    }
}
