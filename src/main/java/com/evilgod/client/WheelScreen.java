package com.evilgod.client;

import com.mojang.math.Axis;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;

/** Round skill wheel: scroll to rotate, click to select. */
public class WheelScreen extends Screen {
    static final String[] NAMES = {"อัญเชิญ Sogetsu", "Lucifer จุติ", "ครึ่งเทพปีศาจ", "เทพปีศาจ"};
    static final String[] ICONS = {"⚔", "☠", "♛", "Ω"};
    private int index = 0;
    private float angle = 0;
    private final long opened = System.currentTimeMillis();

    public WheelScreen() { super(Component.literal("Evil God")); }
    @Override public boolean isPauseScreen() { return false; }

    private static void disc(GuiGraphics g, int cx, int cy, int r, int color) {
        for (int y = -r; y <= r; y++) {
            int x = (int) Math.sqrt(r * r - y * y);
            g.fill(cx - x, cy + y, cx + x + 1, cy + y + 1, color);
        }
    }
    private static void ring(GuiGraphics g, int cx, int cy, float r, float spin, int count, int color) {
        for (int i = 0; i < count; i++) {
            g.pose().pushPose();
            g.pose().translate(cx, cy, 0);
            g.pose().mulPose(Axis.ZP.rotationDegrees(spin + i * 360f / count));
            g.fill(-2, (int) -r, 3, (int) -r + 2, color);
            g.pose().popPose();
        }
    }

    @Override public void render(GuiGraphics g, int mx, int my, float pt) {
        renderBackground(g);
        float open = Mth.clamp((System.currentTimeMillis() - opened) / 250f, 0, 1);
        angle = Mth.rotLerp(0.2f, angle, index * 90);
        int cx = width / 2, cy = height / 2;
        float radius = Math.min(width, height) * 0.30f * open;
        float spin = (System.currentTimeMillis() % 36000) / 100f;
        disc(g, cx, cy, (int) (radius + 34), 0x90100004);
        ring(g, cx, cy, radius + 34, spin, 72, 0xFFC01018);
        ring(g, cx, cy, radius + 27, -spin, 36, 0x90FF5040);
        ring(g, cx, cy, radius * 0.45f, -spin * 2, 24, 0xC0FF2020);
        for (int i = 0; i < 4; i++) {
            float a = (i * 90 - angle - 90) * Mth.DEG_TO_RAD;
            int x = cx + (int) (Mth.cos(a) * radius), y = cy + (int) (Mth.sin(a) * radius);
            boolean sel = i == index;
            disc(g, x, y, sel ? 26 : 20, sel ? 0xFFFFC040 : 0xFF70000A);
            disc(g, x, y, sel ? 23 : 18, 0xFF140206);
            g.pose().pushPose(); g.pose().translate(x, y - 8, 0); g.pose().scale(2, 2, 1);
            g.drawCenteredString(font, ICONS[i], 0, 0, sel ? 0xFFFF5040 : 0xFF903030);
            g.pose().popPose();
        }
        g.drawCenteredString(font, "§c§l" + NAMES[index], cx, cy - 8, 0xFFFFFF);
        g.drawCenteredString(font, "§7เลื่อนเมาส์ • คลิกเพื่อเลือก", cx, cy + 6, 0xFFFFFF);
    }

    @Override public boolean mouseScrolled(double x, double y, double delta) {
        index = Math.floorMod(index - (int) Math.signum(delta), 4);
        return true;
    }
    @Override public boolean mouseClicked(double x, double y, int button) {
        ClientHandler.armed = index + 1;
        ClientHandler.waitingClaim = false;
        onClose();
        return true;
    }
}
