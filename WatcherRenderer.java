package com.watcher;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.EyesLayer;
import net.minecraft.resources.ResourceLocation;

public class WatcherRenderer extends MobRenderer<WatcherEntity, WatcherModel> {
    private static final ResourceLocation TEX = ResourceLocation.fromNamespaceAndPath(WatcherMod.MODID, "textures/entity/watcher.png");
    private static final ResourceLocation EYES = ResourceLocation.fromNamespaceAndPath(WatcherMod.MODID, "textures/entity/watcher_eyes.png");

    public WatcherRenderer(EntityRendererProvider.Context ctx) {
        super(ctx, new WatcherModel(ctx.bakeLayer(WatcherModel.LAYER)), 0.5f);
        // the eye glows in the dark (full-bright layer)
        addLayer(new EyesLayer<WatcherEntity, WatcherModel>(this) {
            @Override public RenderType renderType() { return RenderType.eyes(EYES); }
            @Override public void render(PoseStack ps, MultiBufferSource buf, int light, WatcherEntity e, float ls, float lsa,
                                         float pt, float age, float yaw, float pitch) {
                if (e.isInvisible()) return;
                super.render(ps, buf, light, e, ls, lsa, pt, age, yaw, pitch);
            }
        });
    }

    @Override public ResourceLocation getTextureLocation(WatcherEntity e) { return TEX; }
}
