package com.emberwake;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.ZombieModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.resources.ResourceLocation;

public class EmberTyrantRenderer extends HumanoidMobRenderer<EmberTyrant, ZombieModel<EmberTyrant>> {
    private static final ResourceLocation TEX =
            ResourceLocation.fromNamespaceAndPath(EmberwakeMod.MODID, "textures/entity/ember_tyrant.png");

    public EmberTyrantRenderer(EntityRendererProvider.Context ctx) {
        super(ctx, new ZombieModel<>(ctx.bakeLayer(ModelLayers.ZOMBIE)), 1.0f);
    }

    @Override public ResourceLocation getTextureLocation(EmberTyrant e) { return TEX; }

    @Override
    protected void scale(EmberTyrant e, PoseStack ps, float partialTick) {
        ps.scale(1.9f, 1.9f, 1.9f);
    }
}
