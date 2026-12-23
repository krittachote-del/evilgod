package com.evilgod.client;

import com.evilgod.EvilGod;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.*;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Matrix4f;

/** Every 3D effect, built from triangles/quads in code. */
@Mod.EventBusSubscriber(modid = EvilGod.ID, value = Dist.CLIENT)
public class Fx {
    static Vec3 luciferPos(ClientHandler.State s, float t) {
        float p = Mth.clamp((t - 40) / 100f, 0, 1);
        float ease = 1 - (1 - p) * (1 - p) * (1 - p);
        Vec3 f = Vec3.directionFromRotation(0, s.yaw);
        return s.origin.add(f.x * 16, 55 - 52 * ease + Math.sin(t / 15) * 0.4, f.z * 16);
    }

    private static float redness() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return 0;
        float best = 0;
        for (var s : ClientHandler.STATES.values()) {
            if (s.action != 2) continue;
            float t = mc.level.getGameTime() - s.start;
            if (t < 340) best = Math.max(best, Mth.clamp(Math.min(t / 40f, (340 - t) / 60f), 0, 1));
        }
        return best;
    }

    @SubscribeEvent public static void fog(ViewportEvent.ComputeFogColor e) {
        float r = redness();
        e.setRed(Mth.lerp(r, e.getRed(), 0.45f));
        e.setGreen(Mth.lerp(r, e.getGreen(), 0.0f));
        e.setBlue(Mth.lerp(r, e.getBlue(), 0.02f));
    }

    private static void sky(PoseStack ps, float a) {
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.depthMask(false);
        RenderSystem.disableCull();
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        BufferBuilder b = Tesselator.getInstance().getBuilder();
        b.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        Matrix4f m = ps.last().pose();
        for (int i = 0; i < 8; i++) for (int j = 0; j < 24; j++) {
            for (int[] c : new int[][]{{0, 0}, {1, 0}, {1, 1}, {0, 1}}) {
                float lat = (-0.5f + (i + c[1]) / 8f) * Mth.PI, lon = (j + c[0]) / 24f * Mth.TWO_PI;
                float up = Math.max(0, Mth.sin(lat));
                b.vertex(m, 90 * Mth.cos(lat) * Mth.cos(lon), 90 * Mth.sin(lat), 90 * Mth.cos(lat) * Mth.sin(lon))
                        .color(0.55f - 0.4f * up, 0f, 0.02f, a * 0.95f).endVertex();
            }
        }
        BufferUploader.drawWithShader(b.end());
        RenderSystem.enableCull();
        RenderSystem.depthMask(true);
    }

    // ---- primitives (glow = additive, needs both windings) ----
    private static void quad(VertexConsumer v, PoseStack ps, Vec3 a, Vec3 b, Vec3 c, Vec3 d, int rgb, int alpha, boolean both) {
        Matrix4f m = ps.last().pose();
        Vec3[] q = {a, b, c, d};
        for (Vec3 p : q) v.vertex(m, (float) p.x, (float) p.y, (float) p.z).color(rgb >> 16 & 255, rgb >> 8 & 255, rgb & 255, alpha).endVertex();
        if (both) for (int i = 3; i >= 0; i--) v.vertex(m, (float) q[i].x, (float) q[i].y, (float) q[i].z).color(rgb >> 16 & 255, rgb >> 8 & 255, rgb & 255, alpha).endVertex();
    }
    /** tapered round limb from a to b */
    private static void limb(VertexConsumer v, PoseStack ps, Vec3 a, Vec3 b, double ra, double rb, int rgb) {
        Vec3 d = b.subtract(a).normalize();
        Vec3 u = d.cross(Math.abs(d.y) > 0.9 ? new Vec3(1, 0, 0) : new Vec3(0, 1, 0)).normalize(), w = d.cross(u);
        for (int i = 0; i < 10; i++) {
            double p = i * Math.PI / 5, q = (i + 1) * Math.PI / 5;
            Vec3 e = u.scale(Math.cos(p)).add(w.scale(Math.sin(p))), f = u.scale(Math.cos(q)).add(w.scale(Math.sin(q)));
            double light = 0.55 + 0.45 * Math.abs(Math.cos(p));
            int c = (int) ((rgb >> 16 & 255) * light) << 16 | (int) ((rgb >> 8 & 255) * light) << 8 | (int) ((rgb & 255) * light);
            quad(v, ps, a.add(e.scale(ra)), a.add(f.scale(ra)), b.add(f.scale(rb)), b.add(e.scale(rb)), c, 255, false);
        }
    }
    /** satanic magic circle in the XY plane */
    private static void circle(VertexConsumer v, PoseStack ps, double r, float spin, int alpha) {
        if (r <= 0.01) return;
        double[] radii = {1, 0.93, 0.74, 0.3};
        for (double k : radii) for (int i = 0; i < 72; i++) line(v, ps, pt(r * k, i / 72.0), pt(r * k, (i + 1) / 72.0), r * 0.012, alpha);
        double s = spin / 360.0;
        for (int i = 0; i < 5; i++) line(v, ps, pt(r * 0.93, s + i / 5.0), pt(r * 0.93, s + (i + 2) / 5.0), r * 0.012, alpha);
        for (int i = 0; i < 24; i++) {
            double a = -s + i / 24.0;
            line(v, ps, pt(r * 0.76, a), pt(r * 0.90, a + (i % 3) * 0.008), r * 0.008, alpha);
            line(v, ps, pt(r * 0.86, a - 0.008), pt(r * (i % 2 == 0 ? 0.82 : 0.79), a + 0.012), r * 0.008, alpha);
        }
    }
    private static Vec3 pt(double r, double turn) { return new Vec3(Math.cos(turn * Math.PI * 2) * r, Math.sin(turn * Math.PI * 2) * r, 0); }
    private static void line(VertexConsumer v, PoseStack ps, Vec3 a, Vec3 b, double width, int alpha) {
        Vec3 n = new Vec3(a.y - b.y, b.x - a.x, 0).normalize().scale(width);
        quad(v, ps, a.add(n), b.add(n), b.subtract(n), a.subtract(n), 0xFF1810, alpha, true);
    }
    /** one feathered wing; side = +1 right, -1 left */
    private static void wing(VertexConsumer v, PoseStack ps, int side, double lift, double size, double flap) {
        Vec3 root = new Vec3(-0.15 * side, 0, -0.1);
        Vec3 elbow = new Vec3(-0.8 * side * size, (lift + 0.5) * size, -0.35 - flap * 0.3);
        Vec3 tip = new Vec3(-1.9 * side * size, (lift * 1.6 + flap * 0.4) * size, -0.5 - flap);
        limb(v, ps, root, elbow, 0.07 * size, 0.05 * size, 0x300408);
        limb(v, ps, elbow, tip, 0.05 * size, 0.01, 0x300408);
        for (int i = 0; i < 14; i++) {
            double k = i / 13.0;
            Vec3 base = k < 0.5 ? root.lerp(elbow, k * 2) : elbow.lerp(tip, k * 2 - 1);
            Vec3 end = base.add(-side * size * (0.1 + 0.7 * k), -size * (0.7 + 0.5 * Math.sin(k * Math.PI)), -0.05 - flap * 0.2 * k);
            Vec3 half = new Vec3(0.09 * size, 0, 0), mid = base.lerp(end, 0.55);
            quad(v, ps, base, mid.add(half), end, mid.subtract(half), i % 2 == 0 ? 0x17070A : 0x4A060C, 240, false);
        }
    }

    private static void demon(VertexConsumer solid, PoseStack ps, Player p, int form, float time, float pt, float grow) {
        ps.pushPose();
        ps.mulPose(Axis.YP.rotationDegrees(-Mth.rotLerp(pt, p.yBodyRotO, p.yBodyRot)));
        double flap = Math.sin(time / 9.0) * 0.35;
        ps.translate(0, p.getBbHeight() * 0.72, -0.2);
        // local +z is the player's front, local -x is the player's right
        for (int i = 0; i < 4; i++) {
            double lift = 0.75 - i * 0.42, size = (1.25 - i * 0.14) * grow;
            wing(solid, ps, 1, lift, size, flap * (1 - i * 0.15));
            if (form == 4) wing(solid, ps, -1, lift, size, flap * (1 - i * 0.15));
        }
        ps.translate(0, p.getBbHeight() * 0.28 + 0.45 + Math.sin(time / 12.0) * 0.05, 0.2);
        for (int i = 0; i < 9; i++) {
            double a = i * Math.PI * 2 / 9 + time / 30.0, b = a + Math.PI * 2 / 9;
            Vec3 x = new Vec3(Math.cos(a) * 0.34, 0, Math.sin(a) * 0.34), y = new Vec3(Math.cos(b) * 0.34, 0, Math.sin(b) * 0.34);
            limb(solid, ps, x, y, 0.035, 0.035, 0xD9A020);
            limb(solid, ps, x, x.scale(1.15).add(0, i % 2 == 0 ? 0.32 : 0.18, 0), 0.04, 0.003, form == 4 ? 0xFF2010 : 0xD9A020);
        }
        ps.popPose();
    }

    private static void lucifer(VertexConsumer v, PoseStack ps, float time) {
        int skin = 0x2A1014, armor = 0x140A0E;
        limb(v, ps, new Vec3(0, 6, 0), new Vec3(0, 8.5, 0), 0.9, 1.0, armor);      // waist
        limb(v, ps, new Vec3(0, 8.5, 0), new Vec3(0, 11.2, 0), 1.0, 2.0, skin);    // chest
        limb(v, ps, new Vec3(0, 11.2, 0), new Vec3(0, 12.2, 0), 2.0, 0.5, skin);
        limb(v, ps, new Vec3(0, 12, 0), new Vec3(0, 13, 0), 0.45, 0.8, skin);      // head
        limb(v, ps, new Vec3(0, 13, 0), new Vec3(0, 13.9, 0), 0.8, 0.3, skin);
        for (int s : new int[]{-1, 1}) {
            limb(v, ps, new Vec3(s * 1.8, 11.2, 0), new Vec3(s * 3.2, 8.6, 0.3), 0.8, 0.5, skin);
            limb(v, ps, new Vec3(s * 3.2, 8.6, 0.3), new Vec3(s * 3.6, 5.8, 1.2), 0.55, 0.3, armor);
            for (int f = -1; f <= 1; f++) limb(v, ps, new Vec3(s * 3.6, 5.8, 1.2), new Vec3(s * 3.6 + f * 0.4, 4.4, 1.7), 0.15, 0.01, 0xC01010);
            limb(v, ps, new Vec3(s * 0.6, 6.2, 0), new Vec3(s * 1.1, 3.2, 0.5), 0.7, 0.45, armor);
            limb(v, ps, new Vec3(s * 1.1, 3.2, 0.5), new Vec3(s * 1.2, 0, -0.2), 0.5, 0.15, skin);
            limb(v, ps, new Vec3(s * 0.45, 13.5, 0), new Vec3(s * 1.7, 14.6, 0), 0.35, 0.2, 0x6A0A0A);   // horns
            limb(v, ps, new Vec3(s * 1.7, 14.6, 0), new Vec3(s * 1.4, 16.4, 0.5), 0.2, 0.01, 0x8A1010);
            limb(v, ps, new Vec3(s * 0.2, 13.1, 0.7), new Vec3(s * 0.5, 13.25, 0.75), 0.1, 0.06, 0xFFF040); // eyes
        }
        ps.pushPose();
        ps.translate(0, 10.5, -0.8);
        for (int i = 0; i < 3; i++) for (int s : new int[]{-1, 1}) wing(v, ps, s, 0.9 - i * 0.55, 5.5 - i, Math.sin(time / 14.0) * 0.4);
        ps.popPose();
    }

    @SubscribeEvent public static void world(RenderLevelStageEvent e) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;
        if (e.getStage() == RenderLevelStageEvent.Stage.AFTER_SKY) { if (redness() > 0) sky(e.getPoseStack(), redness()); return; }
        if (e.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES) return;
        float pt = e.getPartialTick(), now = mc.level.getGameTime() + pt;
        Vec3 cam = e.getCamera().getPosition();
        PoseStack ps = e.getPoseStack();
        MultiBufferSource.BufferSource buf = mc.renderBuffers().bufferSource();
        ps.pushPose();
        ps.translate(-cam.x, -cam.y, -cam.z);
        for (var entry : ClientHandler.STATES.entrySet()) {
            var s = entry.getValue();
            if (!s.on) continue;
            float t = now - s.start;
            Player p = mc.level.getPlayerByUUID(entry.getKey());
            boolean self = mc.player != null && mc.player.getUUID().equals(entry.getKey());
            boolean firstPerson = self && mc.options.getCameraType().isFirstPerson() && !ClientHandler.inScene();

            if (p != null && s.form >= 3 && !firstPerson && !p.isInvisible()) {
                Vec3 at = p.getPosition(pt);
                ps.pushPose(); ps.translate(at.x, at.y, at.z);
                demon(buf.getBuffer(RenderType.debugQuads()), ps, p, s.form, now, pt, s.action == s.form ? Mth.clamp((t - 30) / 50f, 0.01f, 1) : 1);
                if (s.form == 4) {
                    ps.mulPose(Axis.YP.rotationDegrees(-p.yBodyRot));
                    ps.translate(0, 1.6, -1.1);
                    circle(buf.getBuffer(RenderType.lightning()), ps, 2.6 * Mth.clamp(t / 40f, 0, 1), now, 200);
                }
                ps.popPose();
            }
            // ground circle for transformations and the sword summon
            boolean summoning = s.action == 1 && (t < 80 || (self ? ClientHandler.waitingClaim : t < 200));
            if (summoning || ((s.action == 3 || s.action == 4) && s.form > 0 && t < ClientHandler.length(s.action))) {
                ps.pushPose(); ps.translate(s.origin.x, s.origin.y + 0.05, s.origin.z);
                ps.mulPose(Axis.XP.rotationDegrees(90));
                circle(buf.getBuffer(RenderType.lightning()), ps, 3.5 * Mth.clamp(t / 30f, 0, 1), now * 2, 220);
                ps.popPose();
            }
            if (summoning && t > 25) {
                Vec3 f = Vec3.directionFromRotation(0, s.yaw);
                float rise = Mth.clamp((t - 25) / 40f, 0, 1);
                for (int side : new int[]{-1, 1}) {
                    ps.pushPose();
                    ps.translate(s.origin.x + f.x * 1.6 - f.z * side * 0.6, s.origin.y - 0.4 + 2.0 * rise + Math.sin(now / 8) * 0.08, s.origin.z + f.z * 1.6 + f.x * side * 0.6);
                    ps.mulPose(Axis.YP.rotationDegrees(-s.yaw + (1 - rise) * 720));
                    ps.mulPose(Axis.ZP.rotationDegrees(side * 20));
                    ps.scale(1.4f, 1.4f, 1.4f);
                    mc.getItemRenderer().renderStatic(new ItemStack(EvilGod.SOGETSU.get()), ItemDisplayContext.NONE, 0xF000F0, OverlayTexture.NO_OVERLAY, ps, buf, mc.level, 0);
                    ps.popPose();
                }
            }
            if (s.action == 2 && t < 340) {
                Vec3 at = luciferPos(s, t);
                VertexConsumer glow = buf.getBuffer(RenderType.lightning());
                ps.pushPose(); ps.translate(at.x, s.origin.y + 60, at.z); ps.mulPose(Axis.XP.rotationDegrees(90));
                circle(glow, ps, 24 * Mth.clamp(t / 40f, 0, 1), now, 230);
                ps.popPose();
                if (t > 150 && t < 250) {   // shockwave matching the server-side destruction
                    ps.pushPose(); ps.translate(s.origin.x, s.origin.y + 1, s.origin.z); ps.mulPose(Axis.XP.rotationDegrees(90));
                    circle(glow, ps, Math.min((t - 150) * 0.5, EvilGod.DESTROY_RADIUS), now * 4, 200);
                    ps.popPose();
                }
                if (t > 40) {
                    ps.pushPose(); ps.translate(at.x, at.y, at.z); ps.mulPose(Axis.YP.rotationDegrees(180 - s.yaw));
                    lucifer(buf.getBuffer(RenderType.debugQuads()), ps, now);
                    ps.popPose();
                }
            }
        }
        ps.popPose();
        buf.endBatch();
    }
}
