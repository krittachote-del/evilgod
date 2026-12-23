package com.evilgod.client;

import com.evilgod.DemonState;
import com.evilgod.Net;
import com.evilgod.SkillHandler;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import org.joml.Matrix4f;

import java.util.ArrayList;
import java.util.List;

/** เอฟเฟกต์ 3 มิติ วาดด้วยรูปทรงทั้งหมด ไม่ใช้ particle ของ Minecraft */
public final class WorldFx {
    private record Fx(int type, Vec3 pos, long start, int duration) {}

    private static final List<Fx> FX = new ArrayList<>();
    private static final float[] RED = {1.0F, 0.12F, 0.08F};
    private static final float[] DARK = {0.45F, 0.0F, 0.02F};
    private static final float[] SKY = {0.7F, 0.03F, 0.03F};
    private static final float[] GOLD = {1.0F, 0.78F, 0.2F};

    private WorldFx() {}

    public static void spawn(Net.Cutscene c) {
        FX.add(new Fx(c.type(), new Vec3(c.x(), c.y(), c.z()), DemonState.clientTick, c.duration()));
    }

    public static void render(RenderLevelStageEvent e) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) return;
        long now = DemonState.clientTick;
        FX.removeIf(f -> now - f.start() > f.duration());

        Vec3 cam = e.getCamera().getPosition();
        PoseStack ps = e.getPoseStack();
        ps.pushPose();
        ps.translate(-cam.x, -cam.y, -cam.z);
        Matrix4f m = ps.last().pose();

        if (e.getStage() == RenderLevelStageEvent.Stage.AFTER_SKY) {
            float red = redSkyAlpha(now);
            if (red > 0F) drawSkyDome(m, red);
        } else if (e.getStage() == RenderLevelStageEvent.Stage.AFTER_TRANSLUCENT_BLOCKS) {
            for (Fx f : FX) {
                if (f.type() != SkillHandler.CS_SKY_RED) drawCutscene(m, f, now);
            }
            drawHalos(m, mc, now);
        }
        ps.popPose();
    }

    // ----- ท้องฟ้าแดง -----
    private static float redSkyAlpha(long now) {
        float a = 0F;
        for (Fx f : FX) {
            if (f.type() != SkillHandler.CS_SKY_RED) continue;
            float t = Mth.clamp((now - f.start()) / (float) f.duration(), 0F, 1F);
            a = Math.max(a, Mth.sin((float) Math.PI * t) * 0.8F);
        }
        return a;
    }

    private static void drawSkyDome(Matrix4f m, float alpha) {
        BufferBuilder b = begin();
        int rings = 10, n = 24;
        float r = 180F;
        for (int i = 0; i < rings; i++) {
            double pa = Math.PI * i / rings;
            double pb = Math.PI * (i + 1) / rings;
            for (int j = 0; j < n; j++) {
                double ta = 2 * Math.PI * j / n;
                double tb = 2 * Math.PI * (j + 1) / n;
                float[] p00 = sphere(r, pa, ta);
                float[] p01 = sphere(r, pa, tb);
                float[] p10 = sphere(r, pb, ta);
                float[] p11 = sphere(r, pb, tb);
                tri(b, m, p00, p10, p01, SKY, alpha);
                tri(b, m, p01, p10, p11, SKY, alpha);
            }
        }
        end();
    }

    private static float[] sphere(float r, double pol, double azi) {
        return new float[]{
                (float) (r * Math.sin(pol) * Math.cos(azi)),
                (float) (r * Math.cos(pol)),
                (float) (r * Math.sin(pol) * Math.sin(azi))};
    }

    // ----- วงเวทย์ -----
    private static void drawCutscene(Matrix4f m, Fx f, long now) {
        long age = now - f.start();
        if (age < 0) return;
        float radius = switch (f.type()) {
            case SkillHandler.CS_LUCIFER -> 14F;
            case SkillHandler.CS_FULL -> 4F;
            case SkillHandler.CS_HALF -> 2.5F;
            default -> 3F;
        };
        float t = Mth.clamp(age / (float) f.duration(), 0F, 1F);
        float grow = Mth.clamp(t * 4F, 0F, 1F);
        float alpha = grow * (1F - Mth.clamp((t - 0.8F) / 0.2F, 0F, 1F));
        BufferBuilder b = begin();
        circle(b, m, f.pos().add(0, 0.03, 0), radius * grow, age * 0.08F, alpha);
        end();
    }

    private static void circle(BufferBuilder b, Matrix4f m, Vec3 c, float r, float rot, float a) {
        if (r <= 0.01F) return;
        ring(b, m, c, r * 0.92F, r, rot, RED, a);
        ring(b, m, c, r * 0.80F, r * 0.84F, -rot * 1.5F, RED, a);
        ring(b, m, c, r * 0.30F, r * 0.34F, rot * 2F, RED, a);
        ring(b, m, c, 0F, r * 0.2F, 0F, DARK, a);
        // ดาวห้าแฉกแบบ Satan
        for (int i = 0; i < 5; i++) {
            double a1 = rot - Math.PI / 2 + 2 * Math.PI * i / 5;
            double a2 = rot - Math.PI / 2 + 2 * Math.PI * ((i + 2) % 5) / 5;
            seg(b, m, c, a1, r * 0.8F, a2, r * 0.8F, r * 0.03F, RED, a);
        }
        // ขีดรอบวง
        for (int i = 0; i < 24; i++) {
            double t = rot + 2 * Math.PI * i / 24;
            seg(b, m, c, t, r * 0.84F, t, r * 0.92F, r * 0.04F, RED, a);
        }
    }

    // ----- วงแหวนบนหัวผู้เล่นในร่างปีศาจ -----
    private static void drawHalos(Matrix4f m, Minecraft mc, long now) {
        for (Player pl : mc.level.players()) {
            DemonState.Snap s = DemonState.snap(pl.getUUID());
            if (!s.active() || s.form() < DemonState.FORM_HALF) continue;
            Vec3 head = pl.position().add(0, pl.getBbHeight() + 0.35, 0);
            BufferBuilder b = begin();
            ring(b, m, head, 0.42F, 0.5F, now * 0.1F, GOLD, 0.9F);
            if (s.form() >= DemonState.FORM_FULL) {
                ring(b, m, head.add(0, 0.25, 0), 0.6F, 0.66F, -now * 0.07F, GOLD, 0.7F);
            }
            end();
        }
    }

    // ----- รูปทรงพื้นฐาน -----
    private static void ring(BufferBuilder b, Matrix4f m, Vec3 c, float r0, float r1, float rot, float[] col, float a) {
        int n = 48;
        for (int i = 0; i < n; i++) {
            double ta = rot + 2 * Math.PI * i / n;
            double tb = rot + 2 * Math.PI * (i + 1) / n;
            float[] i0 = pt(c, r0, ta);
            float[] o0 = pt(c, r1, ta);
            float[] i1 = pt(c, r0, tb);
            float[] o1 = pt(c, r1, tb);
            tri(b, m, i0, o0, o1, col, a);
            tri(b, m, i0, o1, i1, col, a);
        }
    }

    /** เส้นหนาในระนาบแนวนอน ระหว่างจุดสองจุดบนวงกลม */
    private static void seg(BufferBuilder b, Matrix4f m, Vec3 c, double a1, float r1, double a2, float r2,
                            float w, float[] col, float a) {
        float[] p = pt(c, r1, a1);
        float[] q = pt(c, r2, a2);
        float dx = q[0] - p[0];
        float dz = q[2] - p[2];
        float len = (float) Math.sqrt(dx * dx + dz * dz);
        if (len < 1e-4F) return;
        float nx = -dz / len * w * 0.5F;
        float nz = dx / len * w * 0.5F;
        float[] p1 = {p[0] + nx, p[1], p[2] + nz};
        float[] p2 = {p[0] - nx, p[1], p[2] - nz};
        float[] q1 = {q[0] + nx, q[1], q[2] + nz};
        float[] q2 = {q[0] - nx, q[1], q[2] - nz};
        tri(b, m, p1, p2, q1, col, a);
        tri(b, m, p2, q2, q1, col, a);
    }

    private static float[] pt(Vec3 c, float r, double t) {
        return new float[]{(float) (c.x + r * Math.cos(t)), (float) c.y, (float) (c.z + r * Math.sin(t))};
    }

    private static void tri(BufferBuilder b, Matrix4f m, float[] p, float[] q, float[] r, float[] col, float a) {
        vtx(b, m, p, col, a);
        vtx(b, m, q, col, a);
        vtx(b, m, r, col, a);
    }

    private static void vtx(BufferBuilder b, Matrix4f m, float[] p, float[] col, float a) {
        b.vertex(m, p[0], p[1], p[2]).color(col[0], col[1], col[2], a).endVertex();
    }

    private static BufferBuilder begin() {
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        RenderSystem.disableCull();
        RenderSystem.depthMask(false);
        BufferBuilder b = Tesselator.getInstance().getBuilder();
        b.begin(VertexFormat.Mode.TRIANGLES, DefaultVertexFormat.POSITION_COLOR);
        return b;
    }

    private static void end() {
        Tesselator.getInstance().end();
        RenderSystem.depthMask(true);
        RenderSystem.enableCull();
        RenderSystem.disableBlend();
    }
}
