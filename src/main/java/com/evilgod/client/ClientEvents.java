package com.evilgod.client;

import com.evilgod.DemonState;
import com.evilgod.Net;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraftforge.client.event.InputEvent;
import net.minecraftforge.client.event.RenderGuiOverlayEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.client.gui.overlay.ForgeGui;
import net.minecraftforge.client.gui.overlay.VanillaGuiOverlay;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import org.lwjgl.glfw.GLFW;

public class ClientEvents {
    public static final KeyMapping OPEN_WHEEL = new KeyMapping(
            "key.evilgod.wheel", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_G, "key.categories.evilgod");

    @SubscribeEvent
    public void onClientTick(TickEvent.ClientTickEvent e) {
        if (e.phase != TickEvent.Phase.END) return;
        DemonState.clientTick++;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;
        while (OPEN_WHEEL.consumeClick()) {
            if (mc.screen == null && DemonState.snap(mc.player.getUUID()).active()) {
                mc.setScreen(new SkillWheelScreen());
            }
        }
    }

    /** ถ้ามีดาบรอให้รับ คลิกขวาจะส่งคำขอรับพลังไปที่เซิร์ฟเวอร์ */
    @SubscribeEvent
    public void onUseItem(InputEvent.InteractionKeyMappingTriggered e) {
        Minecraft mc = Minecraft.getInstance();
        if (!e.isUseItem() || mc.player == null) return;
        if (DemonState.snap(mc.player.getUUID()).claim()) {
            Net.CH.sendToServer(new Net.Claim());
            e.setCanceled(true);
        }
    }

    /** ซ่อนหัวใจเดิม เมื่ออยู่ในร่างครึ่งปีศาจขึ้นไป */
    @SubscribeEvent
    public void onHideVanillaHearts(RenderGuiOverlayEvent.Pre e) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;
        if (e.getOverlay() == VanillaGuiOverlay.PLAYER_HEALTH.type()
                && DemonState.snap(mc.player.getUUID()).form() >= DemonState.FORM_HALF) {
            e.setCanceled(true);
        }
    }

    @SubscribeEvent
    public void onLevelRender(RenderLevelStageEvent e) {
        WorldFx.render(e);
    }

    // ----- รับข้อมูลจากเซิร์ฟเวอร์ -----
    public static void onSync(Net.Sync m) {
        DemonState.applySync(m.id(), m.form(), m.active(), m.claim());
    }

    public static void onCutscene(Net.Cutscene c) {
        WorldFx.spawn(c);
    }

    /** HUD: แทนหัวใจด้วย ∞ หรือ Ω∞ */
    public static void drawHud(ForgeGui gui, GuiGraphics g, float partial, int w, int h) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.options.hideGui) return;
        DemonState.Snap s = DemonState.snap(mc.player.getUUID());
        if (!s.active() || s.form() < DemonState.FORM_HALF) return;

        String text = s.form() >= DemonState.FORM_FULL ? "Ω∞" : "∞";
        float scale = 2.0F;
        int x = w / 2 - 91;
        int y = h - 39;
        g.pose().pushPose();
        g.pose().scale(scale, scale, 1F);
        g.drawString(mc.font, text, (int) (x / scale), (int) (y / scale), 0xFFFF3030, true);
        g.pose().popPose();
    }
}
