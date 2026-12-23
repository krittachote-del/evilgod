package com.evilgod.client;

import com.evilgod.DemonState;
import com.evilgod.EvilGod;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;

import java.util.function.Function;

/** ปีกปีศาจ 3 มิติ สร้างจากรูปทรงในโค้ด กระพือและค่อย ๆ งอกออกมา */
public class WingsLayer<T extends LivingEntity, M extends HumanoidModel<T>> extends RenderLayer<T, M> {
    private static final ResourceLocation TEX = new ResourceLocation(EvilGod.MOD_ID, "textures/entity/demon.png");
    private static final float[] SPAN = {1.0F, 0.84F, 0.7F, 0.58F};

    /** จำนวนปีกด้านขวา, ด้านซ้าย และความงอกออก (0..1) */
    public record Spec(int right, int left, float grow) {}

    private final Function<T, Spec> spec;

    public WingsLayer(RenderLayerParent<T, M> parent, Function<T, Spec> spec) {
        super(parent);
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
        float t = entity.tickCount + partial;
        VertexConsumer vc = buf.getBuffer(RenderType.entityTranslucent(TEX));
        for (int i = 0; i < s.right(); i++) drawWing(ps, vc, t, i, s.grow(), false);
        for (int i = 0; i < s.left(); i++) drawWing(ps, vc, t, i, s.grow(), true);
        ps.popPose();
    }

    private static void drawWing(PoseStack ps, VertexConsumer vc, float t, int i, float grow, boolean left) {
        int k = Math.min(i, SPAN.length - 1);
        float span = 0.85F * SPAN[k] * grow;
        float fan = -0.2F - 0.2F * i;
        float flap = 0.5F * Mth.sin(t * 0.2F + i * 0.6F) + 0.2F;
        float[] root = {left ? -0.1F : 0.1F, 0.125F, 0.2F};
        ProcMesh[] w = ProcMesh.wing(span, 6, flap, fan, root, left, true, 10, 5);
        w[0].draw(ps, vc, ProcMesh.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, 1F, 0.25F, 0.2F, 0.8F);
        w[1].draw(ps, vc, ProcMesh.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, 0.5F, 0.05F, 0.05F, 1F);
    }
}
