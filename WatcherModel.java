package com.watcher;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/** ~4 blocks tall: 64 model units. Head front face (10x12 px) holds the eye. */
public class WatcherModel extends EntityModel<WatcherEntity> {
    public static final ModelLayerLocation LAYER =
        new ModelLayerLocation(ResourceLocation.fromNamespaceAndPath(WatcherMod.MODID, "watcher"), "main");
    private final ModelPart root, head, lArm, rArm;

    public WatcherModel(ModelPart root) {
        this.root = root;
        head = root.getChild("head");
        lArm = root.getChild("left_arm");
        rArm = root.getChild("right_arm");
    }

    public static LayerDefinition create() {
        MeshDefinition m = new MeshDefinition();
        PartDefinition r = m.getRoot();
        r.addOrReplaceChild("body", CubeListBuilder.create().texOffs(0, 24).addBox(-3, -52, -2, 6, 52, 4), PartPose.offset(0, 24, 0));
        r.addOrReplaceChild("head", CubeListBuilder.create().texOffs(0, 0).addBox(-5, -12, -5, 10, 12, 10), PartPose.offset(0, -28, 0));
        r.addOrReplaceChild("left_arm", CubeListBuilder.create().texOffs(32, 24).addBox(-1.5f, 0, -1.5f, 3, 44, 3), PartPose.offset(4.5f, -24, 0));
        r.addOrReplaceChild("right_arm", CubeListBuilder.create().texOffs(32, 24).addBox(-1.5f, 0, -1.5f, 3, 44, 3), PartPose.offset(-4.5f, -24, 0));
        return LayerDefinition.create(m, 64, 128);
    }

    @Override
    public void setupAnim(WatcherEntity e, float limbSwing, float limbSwingAmount, float age, float netHeadYaw, float headPitch) {
        head.yRot = netHeadYaw * 0.017453f;
        head.xRot = headPitch * 0.017453f;
        lArm.xRot = Mth.cos(age * 0.05f) * 0.05f;
        rArm.xRot = -Mth.cos(age * 0.05f) * 0.05f;
        lArm.zRot = -0.04f - Mth.sin(age * 0.07f) * 0.03f;
        rArm.zRot = 0.04f + Mth.sin(age * 0.07f) * 0.03f;
    }

    @Override
    public void renderToBuffer(PoseStack ps, VertexConsumer vc, int light, int overlay, int color) {
        root.render(ps, vc, light, overlay, color);
    }
}
