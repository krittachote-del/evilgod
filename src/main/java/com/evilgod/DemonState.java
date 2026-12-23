package com.evilgod;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.player.Player;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/** สถานะโหมดเทพปีศาจ: ฝั่งเซิร์ฟเวอร์เก็บใน NBT ของผู้เล่น ฝั่ง client เก็บสำเนาของทุกคนที่เห็นในโลก */
public final class DemonState {
    public static final String TAG = "evilgod";
    public static final int FORM_NONE = 0, FORM_SWORD = 1, FORM_HALF = 2, FORM_FULL = 3;

    /** สำเนาสถานะฝั่ง client */
    public record Snap(int form, boolean active, boolean claim, long changedAt) {}

    /** เวลาฝั่ง client (อัปเดตทุก client tick) ใช้ทำแอนิเมชันการงอกของปีก */
    public static long clientTick;

    private static final Map<UUID, Snap> CLIENT = new ConcurrentHashMap<>();

    private DemonState() {}

    // ----- ฝั่งเซิร์ฟเวอร์ -----
    private static CompoundTag data(Player p) {
        CompoundTag persist = p.getPersistentData();
        if (!persist.contains(TAG)) persist.put(TAG, new CompoundTag());
        return persist.getCompound(TAG);
    }

    public static boolean isActive(Player p) {
        return data(p).getBoolean("active");
    }

    public static void setActive(Player p, boolean v) {
        data(p).putBoolean("active", v);
    }

    public static int form(Player p) {
        return data(p).getInt("form");
    }

    public static void setForm(Player p, int form) {
        data(p).putInt("form", form);
    }

    public static boolean claimReady(Player p) {
        return data(p).getBoolean("claim");
    }

    public static void setClaimReady(Player p, boolean v) {
        data(p).putBoolean("claim", v);
    }

    // ----- ฝั่ง client -----
    public static void applySync(UUID id, int form, boolean active, boolean claim) {
        Snap old = CLIENT.get(id);
        long changedAt = (old == null || old.form() != form) ? clientTick : old.changedAt();
        CLIENT.put(id, new Snap(form, active, claim, changedAt));
    }

    public static Snap snap(UUID id) {
        return CLIENT.getOrDefault(id, new Snap(FORM_NONE, false, false, 0L));
    }
}
