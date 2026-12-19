package com.watcher;

import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;

public class HandRenderer extends MobRenderer<HandEntity, HandModel> {
    private static final ResourceLocation TEX = ResourceLocation.fromNamespaceAndPath(WatcherMod.MODID, "textures/entity/black.png");

    public HandRenderer(EntityRendererProvider.Context ctx) {
        super(ctx, new HandModel(ctx.bakeLayer(HandModel.LAYER)), 0f);
    }

    @Override public ResourceLocation getTextureLocation(HandEntity e) { return TEX; }
}
