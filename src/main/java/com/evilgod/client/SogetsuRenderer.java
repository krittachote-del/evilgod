package com.evilgod.client;

import com.evilgod.EvilGod;
import com.evilgod.SogetsuBladeItem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

/** ดาบ Sogetsu 3 มิติ: ใบดาบเรียวโค้ง ด้ามและการ์ดโค้ง */
public class SogetsuRenderer extends BlockEntityWithoutLevelRenderer {
    private static final ResourceLocation TEX = new ResourceLocation(EvilGod.MOD_ID, "textures/item/sogetsu.png");
    private static SogetsuRenderer instance;

    private final ProcMesh bladeRight = ProcMesh.blade(1F);
    private final ProcMesh bladeLeft = ProcMesh.blade(-1F);
    private final ProcMesh hilt = ProcMesh.hilt();

    private SogetsuRenderer() {
        super(Minecraft.getInstance().getBlockEntityRenderDispatcher(), Minecraft.getInstance().getEntityModels());
    }

    public static SogetsuRenderer get() {
        if (instance == null) instance = new SogetsuRenderer();
        return instance;
    }

    @Override
    public void renderByItem(ItemStack stack, ItemDisplayContext type, PoseStack ps,
                             MultiBufferSource buf, int light, int overlay) {
        boolean left = stack.getItem() instanceof SogetsuBladeItem b && b.isLeft();
        ps.pushPose();
        ps.translate(0.5, 0.0, 0.5);
        VertexConsumer vc = buf.getBuffer(RenderType.entityCutoutNoCull(TEX));
        (left ? bladeLeft : bladeRight).draw(ps, vc, light, overlay, 1F, 1F, 1F, 1F);
        hilt.draw(ps, vc, light, overlay, 0.9F, 0.25F, 0.25F, 1F);
        ps.popPose();
    }
}
