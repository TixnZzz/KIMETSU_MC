package com.kimetsu.eternalnight.client.dummy;

import com.kimetsu.eternalnight.KIMETSUETERNALNIGHT;
import com.kimetsu.eternalnight.dummy.KimetsuDummy;
import com.kimetsu.eternalnight.dummy.TrainingDummy;
import net.fabricmc.fabric.api.client.rendering.v1.EntityModelLayerRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.resources.ResourceLocation;

public class DummyRenderer extends LivingEntityRenderer<TrainingDummy, DummyRenderState, DummyModel> {

    public static final ModelLayerLocation LAYER =
            new ModelLayerLocation(KIMETSUETERNALNIGHT.id("training_dummy"), "main");
    private static final ResourceLocation TEXTURE =
            KIMETSUETERNALNIGHT.id("textures/entity/training_dummy.png");

    public DummyRenderer(EntityRendererProvider.Context context) {
        super(context, new DummyModel(context.bakeLayer(LAYER)), 0.45F);
    }

    public static void register() {
        EntityModelLayerRegistry.registerModelLayer(LAYER, DummyModel::createLayer);
        EntityRendererRegistry.register(KimetsuDummy.TYPE, DummyRenderer::new);
    }

    @Override
    public DummyRenderState createRenderState() {
        return new DummyRenderState();
    }

    @Override
    public void extractRenderState(TrainingDummy dummy, DummyRenderState state, float partialTick) {
        super.extractRenderState(dummy, state, partialTick);
        state.hurt = dummy.hurtTime > 0 ? Math.max(0.0F, dummy.hurtTime - partialTick) : 0.0F;
    }

    @Override
    public ResourceLocation getTextureLocation(DummyRenderState state) {
        return TEXTURE;
    }
}
