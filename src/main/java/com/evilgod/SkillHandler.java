package com.evilgod;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public final class SkillHandler {
    // รหัสคัตซีน (ต้องตรงกับฝั่ง client ใน WorldFx)
    public static final int CS_SOGETSU = 1, CS_SKY_RED = 2, CS_LUCIFER = 3, CS_FULL = 4, CS_HALF = 5;

    public enum Skill {
        SOGETSU("Sogetsu", 20 * 30),
        LUCIFER("Lucifer", 20 * 150),
        HALF_DEMON("ครึ่งปีศาจ", 20 * 20),
        FULL_DEMON("เทพปีศาจ", 20 * 60);

        public final String label;
        public final int cooldown;

        Skill(String label, int cooldown) {
            this.label = label;
            this.cooldown = cooldown;
        }

        public static Skill byId(int id) {
            return id >= 0 && id < values().length ? values()[id] : null;
        }
    }

    private record Task(long due, Runnable run) {}

    private static long serverTick;
    private static final List<Task> TASKS = new ArrayList<>();
    private static final Map<UUID, Map<Skill, Long>> COOLDOWN = new HashMap<>();

    private SkillHandler() {}

    /** เรียกทุก server tick เพื่อรันงานที่ตั้งเวลาไว้ */
    public static void onServerTick() {
        serverTick++;
        List<Task> due = new ArrayList<>();
        TASKS.removeIf(t -> {
            if (t.due() <= serverTick) {
                due.add(t);
                return true;
            }
            return false;
        });
        for (Task t : due) t.run().run();
    }

    private static void after(int ticks, Runnable r) {
        TASKS.add(new Task(serverTick + ticks, r));
    }

    /** ผู้เล่นกดใช้สกิลจากวงล้อ */
    public static void use(ServerPlayer p, int id) {
        if (!DemonState.isActive(p)) {
            p.displayClientMessage(Component.literal("ยังไม่ได้เปิดโหมด ให้พิมพ์ /evilgod ก่อน"), false);
            return;
        }
        Skill s = Skill.byId(id);
        if (s == null) return;

        long ready = COOLDOWN.computeIfAbsent(p.getUUID(), k -> new EnumMap<>(Skill.class)).getOrDefault(s, 0L);
        if (serverTick < ready) {
            p.displayClientMessage(Component.literal(s.label + " คูลดาวน์อีก " + (ready - serverTick) / 20 + " วิ"), true);
            return;
        }
        COOLDOWN.get(p.getUUID()).put(s, serverTick + s.cooldown);

        switch (s) {
            case SOGETSU -> summonSogetsu(p);
            case LUCIFER -> summonLucifer(p);
            case HALF_DEMON -> applyForm(p, DemonState.FORM_HALF, CS_HALF, 100);
            case FULL_DEMON -> applyForm(p, DemonState.FORM_FULL, CS_FULL, 120);
        }
    }

    // ----- สกิล 1: Sogetsu -----
    private static void summonSogetsu(ServerPlayer p) {
        ServerLevel sl = (ServerLevel) p.level();
        Vec3 base = p.position();
        Net.cutsceneNear(sl, base.x, base.y, base.z, 96,
                new Net.Cutscene(CS_SOGETSU, base.x, base.y, base.z, 80));

        after(80, () -> {
            if (!p.isAlive()) return;
            Vec3 at = p.position().add(0, 2.2, 0);
            spawnFloating(sl, p, ModContent.SOGETSU_RIGHT.get(), at.add(1.0, 0, 0));
            spawnFloating(sl, p, ModContent.SOGETSU_LEFT.get(), at.add(-1.0, 0, 0));
            DemonState.setClaimReady(p, true);
            Net.syncTracking(p);
        });
    }

    private static void spawnFloating(ServerLevel sl, ServerPlayer owner, Item item, Vec3 pos) {
        ItemEntity e = new ItemEntity(sl, pos.x, pos.y, pos.z, new ItemStack(item));
        e.setNoGravity(true);
        e.setDeltaMovement(Vec3.ZERO);
        e.setPickUpDelay(32767);       // เก็บไม่ได้จนกว่าจะกดคลิกขวารับพลัง
        e.setUnlimitedLifetime();
        e.getPersistentData().putUUID("owner", owner.getUUID());
        sl.addFreshEntity(e);
    }

    /** คลิกขวารับพลังปีศาจและดาบคู่ */
    public static void claim(ServerPlayer p) {
        if (!DemonState.claimReady(p)) return;
        ServerLevel sl = (ServerLevel) p.level();
        List<ItemEntity> mine = sl.getEntitiesOfClass(ItemEntity.class, p.getBoundingBox().inflate(64),
                e -> e.getPersistentData().hasUUID("owner") && p.getUUID().equals(e.getPersistentData().getUUID("owner")));
        if (mine.isEmpty()) return;

        for (ItemEntity e : mine) {
            ItemStack stack = e.getItem().copy();
            boolean left = stack.getItem() instanceof SogetsuBladeItem b && b.isLeft();
            e.discard();
            InteractionHand hand = left ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND;
            if (p.getItemInHand(hand).isEmpty()) p.setItemInHand(hand, stack);
            else if (!p.getInventory().add(stack)) p.drop(stack, false);
        }

        DemonState.setClaimReady(p, false);
        DemonState.setForm(p, Math.max(DemonState.form(p), DemonState.FORM_SWORD));
        p.displayClientMessage(Component.literal("รับพลังปีศาจและดาบ Sogetsu แล้ว"), true);
        sl.playSound(null, p.getX(), p.getY(), p.getZ(), SoundEvents.WITHER_SPAWN, SoundSource.PLAYERS, 0.8F, 0.8F);
        Net.syncTracking(p);
    }

    // ----- สกิล 2: Lucifer -----
    private static void summonLucifer(ServerPlayer p) {
        ServerLevel sl = (ServerLevel) p.level();
        Vec3 base = p.position();
        Net.cutsceneNear(sl, base.x, base.y, base.z, 160,
                new Net.Cutscene(CS_SKY_RED, base.x, base.y, base.z, 220));

        after(60, () -> {
            if (!p.isAlive()) return;
            Net.cutsceneNear(sl, base.x, base.y, base.z, 160,
                    new Net.Cutscene(CS_LUCIFER, base.x, base.y, base.z, 120));
            LuciferEntity boss = ModContent.LUCIFER.get().create(sl);
            if (boss == null) return;
            boss.setOwner(p.getUUID());
            boss.moveTo(base.x, base.y + 40, base.z);
            sl.addFreshEntity(boss);
        });
    }

    // ----- สกิล 3 และ 4: ครึ่งปีศาจ / เทพปีศาจ -----
    private static void applyForm(ServerPlayer p, int form, int cutscene, int duration) {
        DemonState.setForm(p, Math.max(DemonState.form(p), form));
        ServerLevel sl = (ServerLevel) p.level();
        Net.cutsceneNear(sl, p.getX(), p.getY(), p.getZ(), 96,
                new Net.Cutscene(cutscene, p.getX(), p.getY(), p.getZ(), duration));
        Net.syncTracking(p);
        sl.playSound(null, p.getX(), p.getY(), p.getZ(), SoundEvents.WITHER_SPAWN, SoundSource.PLAYERS, 0.6F, 1.4F);
    }
}
