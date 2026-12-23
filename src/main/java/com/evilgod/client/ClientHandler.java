package com.evilgod.client;

import com.evilgod.EvilGod;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.CameraType;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.*;
import net.minecraftforge.client.gui.overlay.VanillaGuiOverlay;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.lwjgl.glfw.GLFW;
import java.util.*;

public class ClientHandler {
    public static final KeyMapping WHEEL = new KeyMapping("key.evilgod.wheel", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_R, "key.categories.evilgod");

    public static class State {
        public boolean on; public int form, action; public long start; public Vec3 origin = Vec3.ZERO; public float yaw;
    }
    public static final Map<UUID, State> STATES = new HashMap<>();
    public static int armed = 0;
    static boolean waitingClaim = false;
    private static ArmorStand camera;
    private static CameraType oldCamera;
    private static State scene;

    public static void onSync(EvilGod.Sync m) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;
        State s = STATES.computeIfAbsent(m.id(), k -> new State());
        s.on = m.on(); s.form = m.form();
        boolean self = mc.player != null && mc.player.getUUID().equals(m.id());
        if (!m.on()) { s.action = 0; if (self) { armed = 0; waitingClaim = false; stopScene(); } return; }
        if (m.action() == 0) return;
        s.action = m.action(); s.start = mc.level.getGameTime();
        s.origin = new Vec3(m.x(), m.y(), m.z()); s.yaw = m.yaw();
        if (self) {
            waitingClaim = m.action() == 1;
            if (m.action() <= 4 && !(m.action() >= 3 && m.form() == 0)) startScene(s);
        }
    }

    static int length(int action) { return switch (action) { case 1 -> 80; case 2 -> 260; case 3 -> 100; case 4 -> 130; default -> 0; }; }
    public static boolean inScene() { return scene != null; }

    private static void startScene(State s) {
        Minecraft mc = Minecraft.getInstance();
        stopScene();
        scene = s;
        oldCamera = mc.options.getCameraType();
        mc.options.setCameraType(CameraType.FIRST_PERSON);
        camera = new ArmorStand(EntityType.ARMOR_STAND, mc.level);
        camera.setInvisible(true);
        moveCamera(0, true);
        mc.setCameraEntity(camera);
    }

    private static void stopScene() {
        Minecraft mc = Minecraft.getInstance();
        if (scene == null) return;
        scene = null;
        if (mc.player != null) mc.setCameraEntity(mc.player);
        mc.options.setCameraType(oldCamera);
    }

    private static void moveCamera(float t, boolean snap) {
        float p = Mth.clamp(t / length(scene.action), 0, 1);
        float ease = p * p * (3 - 2 * p);
        Vec3 o = scene.origin, fwd = Vec3.directionFromRotation(0, scene.yaw);
        Vec3 pos, look;
        if (scene.action == 2) {
            Vec3 lucifer = Fx.luciferPos(scene, t);
            pos = o.add(fwd.scale(-10 - 14 * ease)).add(0, 3 + 8 * ease, 0);
            look = lucifer.add(0, 8, 0);
        } else {
            float angle = (scene.yaw + 180 * ease - 90 * (scene.action == 4 ? 1 : 0)) * Mth.DEG_TO_RAD;
            double dist = 3.5 + 3.5 * ease;
            pos = o.add(-Mth.sin(angle) * dist, 1.0 + 1.8 * ease, Mth.cos(angle) * dist);
            look = o.add(0, 1.4, 0);
        }
        Vec3 d = look.subtract(pos);
        float yaw = (float) (Mth.atan2(d.z, d.x) * Mth.RAD_TO_DEG) - 90;
        float pitch = (float) -(Mth.atan2(d.y, d.horizontalDistance()) * Mth.RAD_TO_DEG);
        double eye = camera.getEyeHeight();
        float oy = snap ? yaw : camera.getYRot(), op = snap ? pitch : camera.getXRot();
        Vec3 old = snap ? pos.add(0, -eye, 0) : camera.position();
        camera.setPos(pos.x, pos.y - eye, pos.z);
        camera.xo = camera.xOld = old.x; camera.yo = camera.yOld = old.y; camera.zo = camera.zOld = old.z;
        camera.setYRot(oy + Mth.wrapDegrees(yaw - oy)); camera.setXRot(pitch);
        camera.yRotO = oy; camera.xRotO = op; camera.yHeadRot = camera.yHeadRotO = camera.getYRot();
    }

    @Mod.EventBusSubscriber(modid = EvilGod.ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
    public static class Setup {
        @SubscribeEvent public static void keys(RegisterKeyMappingsEvent e) { e.register(WHEEL); }
    }

    @Mod.EventBusSubscriber(modid = EvilGod.ID, value = Dist.CLIENT)
    public static class Events {
        private static boolean god() {
            var p = Minecraft.getInstance().player;
            State s = p == null ? null : STATES.get(p.getUUID());
            return s != null && s.on;
        }

        @SubscribeEvent public static void tick(TickEvent.ClientTickEvent e) {
            if (e.phase != TickEvent.Phase.END) return;
            Minecraft mc = Minecraft.getInstance();
            if (mc.level == null) { STATES.clear(); if (scene != null) { scene = null; mc.options.setCameraType(oldCamera); } armed = 0; waitingClaim = false; return; }
            while (WHEEL.consumeClick()) if (god() && scene == null) mc.setScreen(new WheelScreen());
            if (scene != null) {
                float t = mc.level.getGameTime() - scene.start;
                if (t >= length(scene.action)) stopScene(); else moveCamera(t, false);
            }
        }

        @SubscribeEvent public static void rightClick(InputEvent.InteractionKeyMappingTriggered e) {
            if (!e.isUseItem() || !god()) return;
            if (scene == null && armed == 0 && !waitingClaim) return;
            e.setCanceled(true); e.setSwingHand(false);
            if (scene != null) return;
            if (waitingClaim) { waitingClaim = false; EvilGod.NET.sendToServer(new EvilGod.Use(5)); }
            else { EvilGod.NET.sendToServer(new EvilGod.Use(armed)); armed = 0; }
        }

        @SubscribeEvent public static void hand(RenderHandEvent e) { if (scene != null) e.setCanceled(true); }

        @SubscribeEvent public static void hideOverlay(RenderGuiOverlayEvent.Pre e) {
            var id = e.getOverlay().id();
            if (scene != null) { e.setCanceled(true); return; }
            State s = god() ? STATES.get(Minecraft.getInstance().player.getUUID()) : null;
            if (s != null && s.form >= 3 && (id.equals(VanillaGuiOverlay.PLAYER_HEALTH.id())
                    || id.equals(VanillaGuiOverlay.ARMOR_LEVEL.id()) || id.equals(VanillaGuiOverlay.FOOD_LEVEL.id())))
                e.setCanceled(true);
        }

        @SubscribeEvent public static void hud(RenderGuiEvent.Post e) {
            Minecraft mc = Minecraft.getInstance();
            GuiGraphics g = e.getGuiGraphics();
            int w = e.getWindow().getGuiScaledWidth(), h = e.getWindow().getGuiScaledHeight();
            if (scene != null) {
                g.fill(0, 0, w, h / 9, 0xFF000000); g.fill(0, h - h / 9, w, h, 0xFF000000);
                String title = switch (scene.action) { case 1 -> "蒼月  SOGETSU"; case 2 -> "LUCIFER"; case 3 -> "ครึ่งเทพปีศาจ"; default -> "เทพปีศาจ"; };
                g.pose().pushPose(); g.pose().translate(w / 2f, h - h / 9f - 30, 0); g.pose().scale(2, 2, 1);
                g.drawCenteredString(mc.font, "§4§l" + title, 0, 0, 0xFFFFFF); g.pose().popPose();
                return;
            }
            if (!god()) return;
            State s = STATES.get(mc.player.getUUID());
            if (s.form >= 3) {
                int x = w / 2 - 91, y = h - 42, pulse = (int) (60 + 50 * Math.sin(System.currentTimeMillis() / 200.0));
                g.fillGradient(x, y, x + 182, y + 10, 0xFF000000 | (120 + pulse) << 16, 0xFF200000);
                g.renderOutline(x - 1, y - 1, 184, 12, 0xFFFFC040);
                g.drawCenteredString(mc.font, s.form == 3 ? "§lHP  ∞" : "§lΩ  ABSOLUTE ∞  Ω", w / 2, y + 1, 0xFFFFFF);
            }
            if (waitingClaim) g.drawCenteredString(mc.font, "§c§lคลิกขวาเพื่อรับพลังปีศาจและอาวุธ", w / 2, h / 2 + 24, 0xFFFFFF);
            else if (armed > 0) g.drawCenteredString(mc.font, "§4◆ §f" + WheelScreen.NAMES[armed - 1] + " §7— คลิกขวาเพื่อใช้ §4◆", w / 2, h / 2 + 24, 0xFFFFFF);
        }
    }
}
