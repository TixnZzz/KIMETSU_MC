package com.kimetsu.eternalnight.client.shadow;

import com.kimetsu.eternalnight.character.Appearance;
import com.kimetsu.eternalnight.client.ClientSkillMode;
import com.kimetsu.eternalnight.client.glow.GfxConfig;
import com.kimetsu.eternalnight.client.glow.GlowTarget;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import net.fabricmc.fabric.api.client.rendering.v1.LivingEntityFeatureRendererRegistrationCallback;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents;

import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.util.Mth;

/**
 * Demon players' eyes glow red: two small quads over the painted eyes, drawn only into
 * {@link GlowTarget#SOURCE}, so they bloom softly over the face (the skin keeps its own eyes).
 */
public class DemonEyeLayer extends RenderLayer<AvatarRenderState, PlayerModel> {

    /** True between Fabric's BEFORE_ENTITIES and AFTER_ENTITIES: skips GUI dolls (no world glow pass there). */
    private static boolean inWorld;

    public DemonEyeLayer(RenderLayerParent<AvatarRenderState, PlayerModel> parent) {
        super(parent);
    }

    public static void register() {
        WorldRenderEvents.BEFORE_ENTITIES.register(context -> inWorld = true);
        WorldRenderEvents.AFTER_ENTITIES.register(context -> inWorld = false);
        LivingEntityFeatureRendererRegistrationCallback.EVENT.register((type, renderer, helper, context) -> {
            if (renderer instanceof AvatarRenderer<?> avatarRenderer) {
                @SuppressWarnings("unchecked")
                var parent = (RenderLayerParent<AvatarRenderState, PlayerModel>) (Object) avatarRenderer;
                helper.register(new DemonEyeLayer(parent));
            }
        });
    }

    @Override
    public void submit(PoseStack poseStack, SubmitNodeCollector collector, int light, AvatarRenderState state,
                       float yRot, float xRot) {
        if (!inWorld || state.isInvisible || !GfxConfig.active() || !isDemon(state)) {
            return;
        }
        PlayerModel model = getParentModel();
        if (!model.head.visible) {
            return;
        }
        float a = 0.8F + 0.2F * Mth.sin(state.ageInTicks * 0.12F);
        int rgb = eyeColour(state);
        int r = (rgb >> 16) & 0xFF, g = (rgb >> 8) & 0xFF, b = rgb & 0xFF;
        // Glow version of the eye colour: brightest channel pushed to 255 so dark eyes still glow.
        float boost = 255F / Math.max(1, Math.max(r, Math.max(g, b)));
        int gr = (int) (r * boost), gg = (int) (g * boost), gb = (int) (b * boost);
        poseStack.pushPose();
        model.head.translateAndRotate(poseStack);
        // Eye row on the painted face is row 5 (y -3..-2; row 4 is the brow, user check 2026-12-10), irises on columns 2 and 5 (head x -4..4, face z -4).
        // Lit irises on the face itself (additive, full bright)...
        collector.submitCustomGeometry(poseStack, RenderType.lightning(), (pose, vc) -> {
            eye(vc, pose, -2.0F, -1.0F, -3.0F, -2.0F, gr, gg, gb, (int) (200 * a));
            eye(vc, pose, 1.0F, 2.0F, -3.0F, -2.0F, gr, gg, gb, (int) (200 * a));
        });
        // ...and a wider, doubled patch into the glow target: a 1-pixel eye alone blurs away at 1/4 res.
        VertexConsumer vc = GlowTarget.SOURCE.getBuffer(RenderType.lightning());
        PoseStack.Pose pose = poseStack.last();
        for (int k = 0; k < 2; k++) {
            eye(vc, pose, -3.6F, -0.4F, -3.9F, -1.1F, gr, gg, gb, (int) (255 * a));
            eye(vc, pose, 0.4F, 3.6F, -3.9F, -1.1F, gr, gg, gb, (int) (255 * a));
        }
        poseStack.popPose();
    }

    /** One quad on the face (pixel units of the head box), both windings so culling does not matter. */
    private static void eye(VertexConsumer vc, PoseStack.Pose pose, float x0, float x1, float y0, float y1,
                            int r, int g, int b, int al) {
        float u = 1.0F / 16.0F;
        float z = -4.05F * u;
        vc.addVertex(pose, x0 * u, y0 * u, z).setColor(r, g, b, al);
        vc.addVertex(pose, x0 * u, y1 * u, z).setColor(r, g, b, al);
        vc.addVertex(pose, x1 * u, y1 * u, z).setColor(r, g, b, al);
        vc.addVertex(pose, x1 * u, y0 * u, z).setColor(r, g, b, al);
        vc.addVertex(pose, x1 * u, y0 * u, z).setColor(r, g, b, al);
        vc.addVertex(pose, x1 * u, y1 * u, z).setColor(r, g, b, al);
        vc.addVertex(pose, x0 * u, y1 * u, z).setColor(r, g, b, al);
        vc.addVertex(pose, x0 * u, y0 * u, z).setColor(r, g, b, al);
    }

    /** The character's own eye colour (Appearance char 5 in the skin id), red-orange if unknown or grey. */
    private static int eyeColour(AvatarRenderState state) {
        int v = appearanceDigit(state, 5);
        if (v < 0 || v >= Appearance.EYE_COLOURS.length) return 0xFF5A28;
        int c = Appearance.EYE_COLOURS[v] & 0xFFFFFF;
        int r = c >> 16, g = (c >> 8) & 0xFF, b = c & 0xFF;
        // Grey/black/white eyes have no hue to glow with: keep the demon red-orange.
        return Math.max(r, Math.max(g, b)) - Math.min(r, Math.min(g, b)) < 40 ? 0xFF5A28 : c;
    }

    /** Value {@code index} of Appearance.key() read from the painted skin id, or -1. */
    private static int appearanceDigit(AvatarRenderState state, int index) {
        if (state.skin == null) return -1;
        String path = state.skin.body().texturePath().getPath();
        int i = path.indexOf("character_skin/");
        if (i < 0 || path.length() <= i + 15 + index) return -1;
        return Character.digit(path.charAt(i + 15 + index), 36) - 16;
    }

    /** Own player: the synced faction. Others: their look has the demon-only eye shape. */
    private static boolean isDemon(AvatarRenderState state) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null && state.id == mc.player.getId() && ClientSkillMode.isDemon()) {
            return true;
        }
        // shortcut: reads the eye shape from the painted skin id "character_skin/<Appearance.key()>"
        // (eyes are char 4, base36 value+16); swap for a synced faction if other players need it.
        return appearanceDigit(state, 4) == Appearance.DEMON_EYES;
    }
}
