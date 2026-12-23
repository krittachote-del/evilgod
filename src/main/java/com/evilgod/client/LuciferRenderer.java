package com.evilgod.client;

import com.evilgod.EvilGod;
import com.evilgod.LuciferEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;

public class LuciferRenderer extends MobRenderer<LuciferEntity, HumanoidModel<LuciferEntity>> {
    public static final ModelLayerLocation LAYER =
            new ModelLayerLocation(new ResourceLocation(EvilGod.MOD_ID, "lucifer"), "main");
    private static final ResourceLocation TEX =
            new ResourceLocation(EvilGod.MOD_ID, "textures/entity/demon.png");

    public LuciferRenderer(EntityRendererProvider.Context ctx) {
        super(ctx, new HumanoidModel<>(ctx.bakeLayer(LAYER)), 1.0F);
        this.addLayer(new WingsLayer<>(this, l -> new WingsLayer.Spec(3, 3, 1.0F)));
    }

    public static LayerDefinition createLayer() {
        return LayerDefinition.create(HumanoidModel.createMesh(CubeDeformation.NONE, 0.0F), 64, 64);
    }

    @Override
    public ResourceLocation getTextureLocation(LuciferEntity entity) {
        return TEX;
    }

    @Override
    protected void scale(LuciferEntity entity, PoseStack ps, float partial) {
        ps.scale(2.5F, 2.5F, 2.5F);
    }
}
