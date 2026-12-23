package com.evilgod.client;

import com.evilgod.DemonState;
import com.evilgod.EvilGod;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;

import java.util.function.Function;

/** ปีก 3 มิติที่กระพือได้ และค่อย ๆ งอกออกมาเมื่อเปลี่ยนร่าง */
public class WingsLayer<T extends LivingEntity, M extends HumanoidModel<T>> extends RenderLayer<T, M> {
    public static final ModelLayerLocation LAYER =
            new ModelLayerLocation(new ResourceLocation(EvilGod.MOD_ID, "demon_wings"), "main");
    private static final ResourceLocation TEX =
            new ResourceLocation(EvilGod.MOD_ID, "textures/entity/demon.png");

    /** จำนวนปีกด้านขวา, ด้านซ้าย และความงอกออก (0..1) */
    public record Spec(int right, int left, float grow) {}

    private final ModelPart root;
    private final Function<T, Spec> spec;

    public WingsLayer(RenderLayerParent<T, M> parent, Function<T, Spec> spec) {
        super(parent);
        this.root = Minecraft.getInstance().getEntityModels().bakeLayer(LAYER);
        this.spec = spec;
    }

    /** ร่างครึ่งปีศาจ = 4 ปีกขวา, ร่างเทพปีศาจ = เพิ่ม 4 ปีกซ้าย */
    public static Spec forPlayer(DemonState.Snap s) {
        if (!s.active() || s.form() < DemonState.FORM_HALF) return new Spec(0, 0, 0F);
        float grow = Mth.clamp((DemonState.clientTick - s.changedAt()) / 40F, 0F, 1F);
        return new Spec(4, s.form() >= DemonState.FORM_FULL ? 4 : 0, grow);
    }

    @Override
    public void render(PoseStack ps, MultiBufferSource buf, int light, T entity, float limbSwing,
                       float limbSwingAmount, float partial, float age, float headYaw, float headPitch) {
        Spec s = spec.apply(entity);
        if (s.grow() <= 0F || s.right() + s.left() == 0) return;

        ps.pushPose();
        getParentModel().body.translateAndRotate(ps);
        ps.scale(s.grow(), s.grow(), s.grow());
        VertexConsumer vc = buf.getBuffer(RenderType.entityCutoutNoCull(TEX));
        float t = (entity.tickCount + partial) * 0.15F;
        for (int i = 0; i < s.right(); i++) drawWing(ps, vc, light, false, i, t);
        for (int i = 0; i < s.left(); i++) drawWing(ps, vc, light, true, i, t);
        ps.popPose();
    }

    private void drawWing(PoseStack ps, VertexConsumer vc, int light, boolean left, int index, float t) {
        ModelPart wing = root.getChild(left ? "wing_l" : "wing_r");
        ModelPart arm = wing.getChild("arm");
        float flap = Mth.sin(t + index * 0.7F) * 0.35F;
        arm.zRot = (left ? -1 : 1) * (0.25F + flap);

        float spread = 22F + index * 14F;
        ps.pushPose();
        ps.mulPose(Axis.YP.rotationDegrees(left ? -spread : spread));
        wing.render(ps, vc, light, OverlayTexture.NO_OVERLAY);
        ps.popPose();
    }

    public static LayerDefinition createLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        for (boolean left : new boolean[]{false, true}) {
            int dir = left ? 1 : -1;
            PartDefinition wing = root.addOrReplaceChild(left ? "wing_l" : "wing_r",
                    CubeListBuilder.create(), PartPose.offset(0, 2, 2.5F));
            PartDefinition arm = wing.addOrReplaceChild("arm",
                    CubeListBuilder.create().texOffs(0, 0)
                            .addBox(left ? 0 : -12, -1, -1, 12, 2, 2), PartPose.ZERO);
            PartDefinition membrane = arm.addOrReplaceChild("membrane",
                    CubeListBuilder.create().texOffs(0, 8)
                            .addBox(left ? 0 : -10, -1, -0.5F, 10, 9, 1), PartPose.offset(dir * 12, 0, 0));
            membrane.addOrReplaceChild("tips",
                    CubeListBuilder.create().texOffs(0, 20)
                            .addBox(left ? 0 : -8, 0, -0.5F, 8, 7, 1), PartPose.offset(dir * 10, 8, 0));
        }
        return LayerDefinition.create(mesh, 64, 64);
    }
}
