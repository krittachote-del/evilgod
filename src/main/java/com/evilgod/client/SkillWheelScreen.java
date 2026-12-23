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
import net.minecraft.util.Mth;
import org.joml.Matrix4f;

/** วงล้อสกิลทรงกลม: มีอนิเมชันเปิด ไฮไลต์เมื่อชี้ คำอธิบายสกิล ลากตรงกลางเพื่อย้าย คลิกขวาเพื่อใช้ */
public class SkillWheelScreen extends Screen {
    private static final int BASE_R = 96;
    private static final int INNER = 34;
    private static final double GAP = 0.035;
    private static final int RIM = 0xFFE8B84A;

    private static final String[] DESC = {
            "เรียกดาบคู่ Sogetsu วงเวทย์แดง แล้วคลิกขวาเพื่อรับพลัง",
            "เรียก Lucifer อมตะ ท้องฟ้าแดง และลบทุกอย่างรอบตัว",
            "ปีก 4 ข้างด้านขวา ไม่รับดาเมจ ตีครั้งเดียวลบเป้าหมาย",
            "ปีก 8 ข้าง หัวใจเป็น Ω∞ ค่าทุกอย่างเป็นอนันต์"
    };
    /** สีในและสีนอกของแต่ละสกิล (ARGB) */
    private static final int[][] COLORS = {
            {0xFF3A0610, 0xFFD0202A},
            {0xFF3D1A00, 0xFFF08A1E},
            {0xFF1E0A3D, 0xFF9A3BF0},
            {0xFF3D3000, 0xFFFFD84A}
    };

    private static int cx = -1, cy = -1;
    private final SkillHandler.Skill[] skills = SkillHandler.Skill.values();
    private final long openedAt = System.currentTimeMillis();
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
        if (cx < 0) {
            cx = width / 2;
            cy = height / 2;
        }
        float elapsed = System.currentTimeMillis() - openedAt;
        float p = easeOutBack(Mth.clamp(elapsed / 260F, 0F, 1F));
        float fade = Mth.clamp(elapsed / 150F, 0F, 1F);
        g.fill(0, 0, width, height, ((int) (150 * fade)) << 24);
        hover = sectorAt(mx, my);

        drawWheel(g, p);

        int n = skills.length;
        if (p > 0.6F) {
            float rMid = (INNER + BASE_R) * 0.5F * p;
            for (int i = 0; i < n; i++) {
                double mid = -Math.PI / 2 + (i + 0.5) * 2 * Math.PI / n;
                int tx = (int) (cx + Math.cos(mid) * rMid);
                int ty = (int) (cy + Math.sin(mid) * rMid);
                drawOutlined(g, skills[i].label, tx, ty - 4, i == hover ? 0xFFFFE8A0 : 0xFFFFFFFF);
            }
            drawOutlined(g, "ปีศาจ", cx, cy - 4, 0xFFFFD0D0);
        }

        g.drawCenteredString(font, "ลากตรงกลางเพื่อย้ายวง · คลิกขวาที่สกิลเพื่อใช้", width / 2, 14, 0xFFBBBBBB);
        if (hover >= 0 && p > 0.8F) {
            drawDescription(g, DESC[hover]);
        }
    }

    private void drawWheel(GuiGraphics g, float p) {
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        Matrix4f m = g.pose().last().pose();
        BufferBuilder b = Tesselator.getInstance().getBuilder();
        b.begin(VertexFormat.Mode.TRIANGLES, DefaultVertexFormat.POSITION_COLOR);

        int n = skills.length;
        double step = 2 * Math.PI / n;
        float outer = BASE_R * p;
        float inner = INNER * p;
        for (int i = 0; i < n; i++) {
            double a0 = -Math.PI / 2 + i * step + GAP;
            double a1 = a0 + step - 2 * GAP;
            boolean hv = i == hover;
            float ro = outer + (hv ? 10F * p : 0F);
            int cOut = hv ? brighten(COLORS[i][1]) : COLORS[i][1];
            fan(b, m, a0, a1, inner, ro, COLORS[i][0], cOut);
        }
        // ขอบทอง
        fan(b, m, -Math.PI, Math.PI, outer + 2F * p, outer + 4F * p, RIM, RIM);
        // แกนกลาง
        fan(b, m, -Math.PI, Math.PI, 0F, inner, 0xFF080006, 0xFF2A0410);

        Tesselator.getInstance().end();
        RenderSystem.disableBlend();
    }

    /** ส่วนโค้งเป็นวงแหวนไล่สี: ด้านในสี cIn ด้านนอกสี cOut */
    private static void fan(BufferBuilder b, Matrix4f m, double a0, double a1, float r0, float r1, int cIn, int cOut) {
        int seg = 28;
        for (int s = 0; s < seg; s++) {
            double t0 = a0 + (a1 - a0) * s / seg;
            double t1 = a0 + (a1 - a0) * (s + 1) / seg;
            float i0x = (float) (cx + Math.cos(t0) * r0), i0y = (float) (cy + Math.sin(t0) * r0);
            float i1x = (float) (cx + Math.cos(t1) * r0), i1y = (float) (cy + Math.sin(t1) * r0);
            float o0x = (float) (cx + Math.cos(t0) * r1), o0y = (float) (cy + Math.sin(t0) * r1);
            float o1x = (float) (cx + Math.cos(t1) * r1), o1y = (float) (cy + Math.sin(t1) * r1);
            vtx(b, m, i0x, i0y, cIn);
            vtx(b, m, o0x, o0y, cOut);
            vtx(b, m, o1x, o1y, cOut);
            vtx(b, m, i0x, i0y, cIn);
            vtx(b, m, o1x, o1y, cOut);
            vtx(b, m, i1x, i1y, cIn);
        }
    }

    private static void vtx(BufferBuilder b, Matrix4f m, float x, float y, int argb) {
        b.vertex(m, x, y, 0F).color((argb >> 16) & 0xFF, (argb >> 8) & 0xFF, argb & 0xFF, (argb >>> 24) & 0xFF).endVertex();
    }

    private static int brighten(int c) {
        int a = c >>> 24;
        int r = Math.min(255, ((c >> 16) & 0xFF) + 45);
        int g = Math.min(255, ((c >> 8) & 0xFF) + 45);
        int b = Math.min(255, (c & 0xFF) + 45);
        return (a << 24) | (r << 16) | (g << 8) | b;
    }

    private void drawOutlined(GuiGraphics g, String text, int x, int y, int color) {
        for (int dx = -1; dx <= 1; dx++) {
            for (int dy = -1; dy <= 1; dy++) {
                if (dx != 0 || dy != 0) {
                    g.drawCenteredString(font, text, x + dx, y + dy, 0xFF000000);
                }
            }
        }
        g.drawCenteredString(font, text, x, y, color);
    }

    private void drawDescription(GuiGraphics g, String text) {
        int w = font.width(text) + 24;
        int x0 = width / 2 - w / 2;
        int y0 = height - 46;
        g.fill(x0, y0, x0 + w, y0 + 24, 0xDD000000);
        g.fill(x0, y0, x0 + w, y0 + 1, RIM);
        g.drawCenteredString(font, text, width / 2, y0 + 8, 0xFFFFFFFF);
    }

    private static float easeOutBack(float x) {
        float c1 = 1.70158F, c3 = c1 + 1F;
        float d = x - 1F;
        return 1F + c3 * d * d * d + c1 * d * d;
    }

    private int sectorAt(double mx, double my) {
        double dx = mx - cx, dy = my - cy;
        double d = Math.hypot(dx, dy);
        if (d < INNER || d > BASE_R + 10) return -1;
        double ang = Math.atan2(dy, dx) + Math.PI / 2;
        if (ang < 0) ang += 2 * Math.PI;
        return (int) (ang / (2 * Math.PI / skills.length)) % skills.length;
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
