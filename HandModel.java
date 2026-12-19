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

public class HandModel extends EntityModel<HandEntity> {
    public static final ModelLayerLocation LAYER =
        new ModelLayerLocation(ResourceLocation.fromNamespaceAndPath(WatcherMod.MODID, "hand"), "main");
    private final ModelPart root, hand;

    public HandModel(ModelPart root) {
        this.root = root;
        this.hand = root.getChild("hand");
    }

    public static LayerDefinition create() {
        MeshDefinition m = new MeshDefinition();
        PartDefinition r = m.getRoot();
        CubeListBuilder b = CubeListBuilder.create()
            .texOffs(0, 0).addBox(-2, -36, -2, 4, 36, 4)      // long arm
            .texOffs(0, 40).addBox(-4, -44, -4, 8, 8, 8)      // palm
            .texOffs(0, 56);
        for (int i = 0; i < 4; i++) b = b.addBox(-4 + 2 * i, -54, -1, 2, 10, 2); // fingers
        r.addOrReplaceChild("hand", b, PartPose.offset(0, 24, 0));
        // the "hole": two flat squares at 45 degrees = black octagon on the ground
        CubeListBuilder plate = CubeListBuilder.create().texOffs(0, 64).addBox(-12, -0.4f, -12, 24, 0.2f, 24);
        r.addOrReplaceChild("plate", plate, PartPose.offset(0, 24, 0));
        r.addOrReplaceChild("plate2", plate, PartPose.offsetAndRotation(0, 24, 0, 0, 0.785398f, 0));
        return LayerDefinition.create(m, 64, 128);
    }

    @Override
    public void setupAnim(HandEntity e, float limbSwing, float limbSwingAmount, float age, float netHeadYaw, float headPitch) {
        float rise = Mth.clamp(age / 12f, 0f, 1f);
        hand.y = 24 + (1 - rise) * 56;                 // rises out of the hole
        hand.zRot = Mth.sin(age * 0.2f) * 0.06f;       // creepy sway
        hand.xRot = Mth.cos(age * 0.17f) * 0.05f;
    }

    @Override
    public void renderToBuffer(PoseStack ps, VertexConsumer vc, int light, int overlay, int color) {
        root.render(ps, vc, light, overlay, color);
    }
}
