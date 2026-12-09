package com.kimetsu.eternalnight.client.dummy;

import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;

/**
 * Makiwara: wooden post and base, a straw body with a sack head and a
 * crossbar for arms. The upper part sways back when hit.
 */
public class DummyModel extends EntityModel<DummyRenderState> {

    private final ModelPart sway;

    public DummyModel(ModelPart root) {
        super(root);
        this.sway = root.getChild("sway");
    }

    public static LayerDefinition createLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("post", CubeListBuilder.create().texOffs(32, 0)
                .addBox(-1.0F, 10.0F, -1.0F, 2.0F, 12.0F, 2.0F), PartPose.ZERO);
        root.addOrReplaceChild("base", CubeListBuilder.create().texOffs(0, 42)
                .addBox(-5.0F, 22.0F, -5.0F, 10.0F, 2.0F, 10.0F), PartPose.ZERO);

        PartDefinition sway = root.addOrReplaceChild("sway", CubeListBuilder.create(), PartPose.offset(0.0F, 12.0F, 0.0F));
        sway.addOrReplaceChild("body", CubeListBuilder.create().texOffs(0, 16)
                .addBox(-4.0F, -12.0F, -3.0F, 8.0F, 12.0F, 6.0F), PartPose.ZERO);
        sway.addOrReplaceChild("head", CubeListBuilder.create().texOffs(0, 0)
                .addBox(-4.0F, -20.0F, -4.0F, 8.0F, 8.0F, 8.0F), PartPose.ZERO);
        sway.addOrReplaceChild("arms", CubeListBuilder.create().texOffs(0, 36)
                .addBox(-10.0F, -9.0F, -1.0F, 20.0F, 2.0F, 2.0F), PartPose.ZERO);
        return LayerDefinition.create(mesh, 64, 64);
    }

    @Override
    public void setupAnim(DummyRenderState state) {
        super.setupAnim(state);
        float hurt = state.hurt;
        if (hurt > 0.0F) {
            float strength = hurt / 10.0F;
            sway.xRot = Mth.sin(hurt * 1.1F) * 0.22F * strength;
            sway.zRot = Mth.sin(hurt * 0.7F) * 0.06F * strength;
        }
    }
}
