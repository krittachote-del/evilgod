package com.evilgod.client;

import com.evilgod.EvilGod;
import com.evilgod.LuciferEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/** Lucifer: ร่างสูงจากรูปทรง 3 มิติ มีมงกุฎ ฮาโลหมุน ดวงตาแดง และปีก 6 ข้างที่กระพือช้า ๆ */
public class LuciferRenderer extends EntityRenderer<LuciferEntity> {
    private static final ResourceLocation TEX = new ResourceLocation(EvilGod.MOD_ID, "textures/entity/demon.png");
    private static final float[] SPANS = {2.2F, 1.7F, 1.25F};
    private static final float[] FANS = {-0.25F, -0.6F, -0.95F};

    private static ProcMesh body, crown, eyes, halo;

    public LuciferRenderer(EntityRendererProvider.Context ctx) {
        super(ctx);
        this.shadowRadius = 0F;
        if (body == null) {
            buildMeshes();
        }
    }

    private static void buildMeshes() {
        body = new ProcMesh();
        // ขา
        body.append(ProcMesh.tube(ProcMesh.pt(-0.12F, 1.05F, 0F), ProcMesh.pt(-0.13F, 0.05F, 0F), 0.12F, 0.075F, 8));
        body.append(ProcMesh.tube(ProcMesh.pt(0.12F, 1.05F, 0F), ProcMesh.pt(0.13F, 0.05F, 0F), 0.12F, 0.075F, 8));
        // ชายคลุมบานออกด้านล่าง
        body.append(ProcMesh.tube(ProcMesh.pt(0F, 1.25F, 0F), ProcMesh.pt(0F, 0.02F, 0F), 0.34F, 0.52F, 14));
        body.append(ProcMesh.ellipsoid(0F, 1.3F, 0F, 0.3F, 0.25F, 0.2F, 6, 12));   // สะโพก
        body.append(ProcMesh.ellipsoid(0F, 1.95F, 0F, 0.3F, 0.4F, 0.2F, 8, 12));   // ลำตัว
        body.append(ProcMesh.tube(ProcMesh.pt(0F, 2.3F, 0F), ProcMesh.pt(0F, 2.45F, 0F), 0.1F, 0.09F, 8)); // คอ
        body.append(ProcMesh.ellipsoid(0F, 2.6F, 0F, 0.17F, 0.21F, 0.17F, 8, 12)); // หัว
        for (int s = -1; s <= 1; s += 2) {
            body.append(ProcMesh.tube(ProcMesh.pt(s * 0.3F, 2.25F, 0F), ProcMesh.pt(s * 0.48F, 1.75F, 0.02F), 0.1F, 0.085F, 8));
            body.append(ProcMesh.tube(ProcMesh.pt(s * 0.48F, 1.75F, 0.02F), ProcMesh.pt(s * 0.52F, 1.2F, 0.12F), 0.085F, 0.06F, 8));
            body.append(ProcMesh.ellipsoid(s * 0.54F, 1.1F, 0.15F, 0.07F, 0.08F, 0.07F, 5, 8)); // มือ
            body.append(ProcMesh.tube(ProcMesh.pt(s * 0.1F, 2.75F, 0F), ProcMesh.pt(s * 0.28F, 3.1F, -0.05F), 0.05F, 0.005F, 7)); // เขา
        }

        crown = new ProcMesh();
        for (int k = 0; k < 5; k++) {
            double a = 2 * Math.PI * k / 5;
            float bx = (float) (0.19 * Math.cos(a)), bz = (float) (0.19 * Math.sin(a));
            crown.append(ProcMesh.tube(ProcMesh.pt(bx, 2.72F, bz), ProcMesh.pt(bx * 1.05F, 3.0F, bz * 1.05F), 0.035F, 0F, 6));
        }

        eyes = new ProcMesh();
        for (int s = -1; s <= 1; s += 2) {
            eyes.append(ProcMesh.ellipsoid(s * 0.07F, 2.63F, -0.165F, 0.035F, 0.02F, 0.02F, 4, 6));
        }

        halo = ProcMesh.torus(0.42F, 0.03F, 24, 8);
    }

    @Override
    public void render(LuciferEntity e, float yaw, float partial, PoseStack ps, MultiBufferSource buf, int light) {
        float t = e.tickCount + partial;
        VertexConsumer solid = buf.getBuffer(RenderType.entityCutoutNoCull(TEX));
        VertexConsumer glow = buf.getBuffer(RenderType.entityTranslucent(TEX));

        ps.pushPose();
        ps.mulPose(Axis.YP.rotationDegrees(180F - yaw));

        body.draw(ps, solid, light, OverlayTexture.NO_OVERLAY, 0.95F, 0.9F, 0.9F, 1F);
        crown.draw(ps, glow, ProcMesh.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, 1F, 0.8F, 0.3F, 1F);
        eyes.draw(ps, glow, ProcMesh.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, 1F, 0.15F, 0.1F, 1F);

        ps.pushPose();
        ps.translate(0F, 3.38F, 0F);
        ps.mulPose(Axis.YP.rotationDegrees(t * 4F));
        ps.mulPose(Axis.XP.rotationDegrees(18F));
        halo.draw(ps, glow, ProcMesh.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, 1F, 0.8F, 0.35F, 0.9F);
        ps.popPose();

        for (int side = 0; side < 2; side++) {
            boolean left = side == 1;
            float[] root = {left ? -0.16F : 0.16F, 2.3F, 0.12F};
            for (int i = 0; i < SPANS.length; i++) {
                float flap = 0.5F * Mth.sin(t * 0.07F + i * 0.8F) + 0.15F;
                ProcMesh[] w = ProcMesh.wing(SPANS[i], 7, flap, FANS[i], root, left, false, 12, 6);
                w[0].draw(ps, glow, ProcMesh.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, 1F, 0.3F, 0.25F, 0.8F);
                w[1].draw(ps, glow, ProcMesh.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, 0.5F, 0.05F, 0.05F, 1F);
            }
        }
        ps.popPose();
    }

    @Override
    public ResourceLocation getTextureLocation(LuciferEntity entity) {
        return TEX;
    }
}
