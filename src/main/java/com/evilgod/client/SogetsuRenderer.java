package com.evilgod.client;

import com.evilgod.EvilGod;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.model.ItemTransforms;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

public class SogetsuRenderer extends BlockEntityWithoutLevelRenderer {
    public static final ModelLayerLocation LAYER =
            new ModelLayerLocation(new ResourceLocation(EvilGod.MOD_ID, "sogetsu"), "main");
    private static final ResourceLocation TEX =
            new ResourceLocation(EvilGod.MOD_ID, "textures/item/sogetsu.png");

    private static SogetsuRenderer instance;

    private final ModelPart blade;
    private final ModelPart guard;
    private final ModelPart grip;

    private SogetsuRenderer() {
        super(Minecraft.getInstance().getBlockEntityRenderDispatcher(), Minecraft.getInstance().getEntityModels());
        ModelPart root = Minecraft.getInstance().getEntityModels().bakeLayer(LAYER);
        this.blade = root.getChild("blade");
        this.guard = root.getChild("guard");
        this.grip = root.getChild("grip");
    }

    public static SogetsuRenderer get() {
        if (instance == null) instance = new SogetsuRenderer();
        return instance;
    }

    @Override
    public void renderByItem(ItemStack stack, ItemTransforms.TransformType type, PoseStack ps,
                             MultiBufferSource buf, int light, int overlay) {
        ps.pushPose();
        ps.translate(0.5, 0.0, 0.5);
        ps.mulPose(Axis.XP.rotationDegrees(180));   // พลิกให้ใบดาบชี้ขึ้น
        ps.scale(1 / 16F, 1 / 16F, 1 / 16F);       // หน่วยของโมเดลเป็นพิกเซล
        VertexConsumer vc = buf.getBuffer(RenderType.entityCutoutNoCull(TEX));
        blade.render(ps, vc, light, overlay);
        guard.render(ps, vc, light, overlay);
        grip.render(ps, vc, light, overlay);
        ps.popPose();
    }

    public static LayerDefinition createLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("blade", CubeListBuilder.create().texOffs(0, 0)
                .addBox(-0.6F, -14F, -0.5F, 1.2F, 14F, 1F), PartPose.ZERO);
        root.addOrReplaceChild("guard", CubeListBuilder.create().texOffs(0, 16)
                .addBox(-3F, -0.5F, -1F, 6F, 1F, 2F), PartPose.ZERO);
        root.addOrReplaceChild("grip", CubeListBuilder.create().texOffs(8, 16)
                .addBox(-0.5F, 0.5F, -0.5F, 1F, 4F, 1F), PartPose.ZERO);
        return LayerDefinition.create(mesh, 16, 32);
    }
}
