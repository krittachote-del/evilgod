package com.evilgod.client;

import com.evilgod.Net;
import com.evilgod.SkillHandler;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.network.chat.Component;
import org.joml.Matrix4f;

/** วงล้อสกิลทรงกลม: ลากตรงกลางเพื่อย้าย, เอาเมาส์ไปชี้เพื่อเลือก, คลิกขวาเพื่อใช้ */
public class SkillWheelScreen extends Screen {
    private static final int RADIUS = 90;
    private static final int INNER = 28;
    private static int cx = -1;   // จำตำแหน่งไว้ระหว่างเปิด-ปิด
    private static int cy = -1;

    private final SkillHandler.Skill[] skills = SkillHandler.Skill.values();
    private boolean dragging;
    private int hover = -1;

    public SkillWheelScreen() {
        super(Component.literal("Demon Wheel"));
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    protected void init() {
        if (cx < 0) {
            cx = width / 2;
            cy = height / 2;
        }
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float partial) {
        g.fill(0, 0, width, height, 0x55000000);
        hover = sectorAt(mx, my);
        drawWheel(g);

        int n = skills.length;
        for (int i = 0; i < n; i++) {
            double mid = Math.toRadians(-90 + (i + 0.5) * 360.0 / n);
            int tx = (int) (cx + Math.cos(mid) * (RADIUS + INNER) / 2.0);
            int ty = (int) (cy + Math.sin(mid) * (RADIUS + INNER) / 2.0);
            g.drawCenteredString(font, skills[i].label, tx, ty - 4, i == hover ? 0xFFFFFFFF : 0xFFCCCCCC);
        }
        g.drawCenteredString(font, "ลาก", cx, cy - 4, 0xFFFFFFFF);
        g.drawCenteredString(font, "คลิกขวาที่สกิลเพื่อใช้", width / 2, height - 20, 0xFFAAAAAA);
    }

    private void drawWheel(GuiGraphics g) {
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        Matrix4f m = g.pose().last().pose();
        BufferBuilder b = Tesselator.getInstance().getBuilder();
        b.begin(VertexFormat.Mode.TRIANGLES, DefaultVertexFormat.POSITION_COLOR);

        int n = skills.length;
        double step = 2 * Math.PI / n;
        for (int i = 0; i < n; i++) {
            double a0 = Math.toRadians(-90) + i * step;
            sector(b, m, RADIUS, a0, a0 + step, i == hover ? 0xCCFF2A2A : 0x88551018);
        }
        sector(b, m, INNER, 0, 2 * Math.PI, 0xDD1A0004);

        Tesselator.getInstance().end();
        RenderSystem.disableBlend();
    }

    private void sector(BufferBuilder b, Matrix4f m, double r, double a0, double a1, int argb) {
        int a = (argb >>> 24) & 0xFF;
        int rr = (argb >> 16) & 0xFF;
        int gg = (argb >> 8) & 0xFF;
        int bb = argb & 0xFF;
        int segs = 16;
        for (int s = 0; s < segs; s++) {
            double t0 = a0 + (a1 - a0) * s / segs;
            double t1 = a0 + (a1 - a0) * (s + 1) / segs;
            b.vertex(m, cx, cy, 0).color(rr, gg, bb, a).endVertex();
            b.vertex(m, (float) (cx + Math.cos(t0) * r), (float) (cy + Math.sin(t0) * r), 0)
                    .color(rr, gg, bb, a).endVertex();
            b.vertex(m, (float) (cx + Math.cos(t1) * r), (float) (cy + Math.sin(t1) * r), 0)
                    .color(rr, gg, bb, a).endVertex();
        }
    }

    private int sectorAt(double mx, double my) {
        double dx = mx - cx;
        double dy = my - cy;
        double d = Math.hypot(dx, dy);
        if (d < INNER || d > RADIUS) return -1;
        double ang = Math.toDegrees(Math.atan2(dy, dx)) + 90;
        if (ang < 0) ang += 360;
        return (int) (ang / (360.0 / skills.length)) % skills.length;
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (button == 0 && Math.hypot(mx - cx, my - cy) <= INNER) {
            dragging = true;
            return true;
        }
        if (button == 1) {
            int i = sectorAt(mx, my);
            if (i >= 0) {
                Net.CH.sendToServer(new Net.UseSkill(i));
                onClose();
                return true;
            }
        }
        return super.mouseClicked(mx, my, button);
    }

    @Override
    public boolean mouseDragged(double mx, double my, int button, double dx, double dy) {
        if (dragging) {
            cx = (int) mx;
            cy = (int) my;
            return true;
        }
        return super.mouseDragged(mx, my, button, dx, dy);
    }

    @Override
    public boolean mouseReleased(double mx, double my, int button) {
        dragging = false;
        return super.mouseReleased(mx, my, button);
    }
}
