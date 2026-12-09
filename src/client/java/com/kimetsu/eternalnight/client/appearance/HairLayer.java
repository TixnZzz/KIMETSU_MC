package com.kimetsu.eternalnight.client.appearance;

import com.kimetsu.eternalnight.KIMETSUETERNALNIGHT;
import com.kimetsu.eternalnight.character.Appearance;
import com.kimetsu.eternalnight.character.HairStyles;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.vertex.PoseStack;

import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;

import java.util.HashMap;
import java.util.Map;

/**
 * The 3D part of a character's hair: crown volume, bangs, side locks, back
 * length, tails, braids, buns and spikes that stand out from the head
 * ({@link HairStyles}). Drawn on the head model, so it follows every head turn,
 * sneak and animation. Which look a player wears comes from their painted skin
 * ({@link ClientAppearance#lookOf}), so it also works for the preview doll on the
 * creation screen.
 *
 * <p>Colours come from a small palette texture per hair colour pair: main, dark,
 * light, tip (the second hair colour) and a cloth accent, one solid block each.</p>
 */
public class HairLayer extends RenderLayer<AvatarRenderState, PlayerModel> {

    /** Texture of one palette: 6 blocks of 40x32 px in a row. */
    private static final int TEX_W = 256;
    private static final int TEX_H = 64;
    private static final int BLOCK_W = 40;
    private static final int BLOCK_H = 32;
    private static final int ACCENT = 0xFFC8283A;

    private static final Map<Integer, ModelPart> MODELS = new HashMap<>();
    private static final Map<String, RenderType> TYPES = new HashMap<>();

    public HairLayer(RenderLayerParent<AvatarRenderState, PlayerModel> parent) {
        super(parent);
    }

    @Override
    public void submit(PoseStack poseStack, SubmitNodeCollector collector, int light, AvatarRenderState state,
                       float yRot, float xRot) {
        if (state.isInvisible || state.skin == null) {
            return;
        }
        Appearance look = ClientAppearance.lookOf(state.skin.body().texturePath());
        if (look == null) {
            return;
        }
        ModelPart model = model(look.female(), look.hair);
        RenderType type = type(look);
        poseStack.pushPose();
        getParentModel().head.translateAndRotate(poseStack);
        collector.submitModelPart(model, poseStack, type, light, OverlayTexture.NO_OVERLAY, null);
        poseStack.popPose();
    }

    // ---------------------------------------------------------------------
    // Models
    // ---------------------------------------------------------------------

    private static ModelPart model(boolean female, int index) {
        int key = (female ? 100 : 0) + index;
        return MODELS.computeIfAbsent(key, k -> bake(HairStyles.get(female, index)));
    }

    private static ModelPart bake(HairStyles.Style style) {
        MeshDefinition mesh = new MeshDefinition();
        int n = 0;
        for (HairStyles.Box b : style.boxes()) {
            mesh.getRoot().addOrReplaceChild("b" + n++,
                    CubeListBuilder.create().texOffs(b.slot().ordinal() * BLOCK_W, 0)
                            .addBox(b.x0(), b.y0(), b.z0(), b.w(), b.h(), b.d()),
                    PartPose.offsetAndRotation(b.px(), b.py(), b.pz(),
                            (float) Math.toRadians(b.rx()), (float) Math.toRadians(b.ry()), (float) Math.toRadians(b.rz())));
        }
        return LayerDefinition.create(mesh, TEX_W, TEX_H).bakeRoot();
    }

    // ---------------------------------------------------------------------
    // Palette textures
    // ---------------------------------------------------------------------

    private static RenderType type(Appearance look) {
        String key = look.hairColour + "_" + look.hairColour2;
        return TYPES.computeIfAbsent(key, k -> {
            ResourceLocation id = KIMETSUETERNALNIGHT.id("hair_palette/" + k);
            int main = Appearance.HAIR_COLOURS[look.hairColour];
            int tip = look.hairColour2 > 0 ? Appearance.HAIR_COLOURS[look.hairColour2 - 1] : main;
            int[] colours = {
                    main, SkinPainter.shade(main, 0.72F), SkinPainter.mix(main, 0xFFFFFFFF, 0.3F),
                    tip, SkinPainter.shade(tip, 0.72F), ACCENT
            };
            NativeImage image = new NativeImage(TEX_W, TEX_H, true);
            for (int y = 0; y < TEX_H; y++) {
                for (int x = 0; x < TEX_W; x++) {
                    int block = x / BLOCK_W;
                    image.setPixel(x, y, block < colours.length && y < BLOCK_H ? colours[block] : 0);
                }
            }
            Minecraft.getInstance().getTextureManager().register(id, new DynamicTexture(id::toString, image));
            return RenderType.entityCutoutNoCull(id);
        });
    }

    /** Forgets palette textures (client leaves the world). */
    static void clear() {
        var textures = Minecraft.getInstance().getTextureManager();
        for (String key : TYPES.keySet()) {
            textures.release(KIMETSUETERNALNIGHT.id("hair_palette/" + key));
        }
        TYPES.clear();
    }
}
