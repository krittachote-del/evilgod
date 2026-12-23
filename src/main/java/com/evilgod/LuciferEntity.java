package com.evilgod;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.UUID;

/** Lucifer: ไม่มี HP ไม่ตาย ไม่โดนดาเมจ ลอยวนรอบผู้ร่าย และลบทุกอย่างในรัศมี */
public class LuciferEntity extends Monster {
    public static final int LIFETIME = 20 * 120;   // อยู่ 2 นาทีแล้วหายไปเอง (ปรับได้)
    public static final int ERASE_RADIUS = 10;     // รัศมีที่ลบบล็อก
    public static final boolean ERASE_PLAYERS = true;

    private final ServerBossEvent bossBar = new ServerBossEvent(
            Component.literal("Lucifer  ∞"), BossEvent.BossBarColor.RED, BossEvent.BossBarOverlay.PROGRESS);
    private UUID ownerId;
    private boolean expired;

    public LuciferEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level);
        this.setNoGravity(true);
        this.setInvulnerable(true);
        this.setPersistenceRequired();
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 1024.0D)
                .add(Attributes.FLYING_SPEED, 1.0D);
    }

    public void setOwner(UUID id) {
        this.ownerId = id;
    }

    private Player owner() {
        return ownerId == null ? null : this.level().getPlayerByUUID(ownerId);
    }

    @Override
    public void tick() {
        super.tick();
        if (this.level().isClientSide) return;
        ServerLevel sl = (ServerLevel) this.level();
        Player owner = owner();

        if (owner != null) {
            // ค่อย ๆ ลงมาแล้วลอยวนรอบผู้ร่าย
            double t = this.tickCount * 0.03;
            Vec3 hover = owner.position().add(Math.cos(t) * 14, 12 + Math.sin(t * 2) * 2, Math.sin(t) * 14);
            Vec3 next = this.position().lerp(hover, 0.04);
            this.setPos(next.x, next.y, next.z);
        }
        this.setDeltaMovement(Vec3.ZERO);

        if (this.tickCount % 2 == 0) erase(sl, owner);
        updateBossBar(sl);

        if (this.tickCount > LIFETIME) {
            expired = true;
            this.discard();
        }
    }

    private void erase(ServerLevel sl, Player owner) {
        BlockPos c = this.blockPosition();
        int r = ERASE_RADIUS, r2 = r * r;
        for (int dx = -r; dx <= r; dx++) {
            for (int dy = -r; dy <= r; dy++) {
                for (int dz = -r; dz <= r; dz++) {
                    if (dx * dx + dy * dy + dz * dz > r2) continue;
                    BlockPos p = c.offset(dx, dy, dz);
                    BlockState s = sl.getBlockState(p);
                    if (s.isAir() || s.getDestroySpeed(sl, p) < 0) continue; // ข้ามบล็อกที่พังไม่ได้ เช่น bedrock
                    sl.setBlock(p, Blocks.AIR.defaultBlockState(), 3);
                }
            }
        }

        AABB box = this.getBoundingBox().inflate(ERASE_RADIUS * 3.0);
        for (Entity e : sl.getEntities(this, box)) {
            if (e == owner || e instanceof LuciferEntity) continue;
            if (e instanceof Player pl) {
                if (ERASE_PLAYERS) pl.kill();
            } else {
                e.discard();
            }
        }
    }

    private void updateBossBar(ServerLevel sl) {
        for (ServerPlayer sp : sl.players()) {
            if (sp.distanceTo(this) < 96) bossBar.addPlayer(sp);
            else bossBar.removePlayer(sp);
        }
    }

    // ----- อมตะ -----
    @Override
    public boolean hurt(DamageSource src, float amount) {
        return false;
    }

    @Override
    public boolean isInvulnerableTo(DamageSource src) {
        return true;
    }

    @Override
    public void die(DamageSource src) {
        // ไม่มีวันตาย
    }

    @Override
    public void remove(Entity.RemovalReason reason) {
        boolean allowed = expired
                || reason == Entity.RemovalReason.UNLOADED_TO_CHUNK
                || reason == Entity.RemovalReason.UNLOADED_WITH_PLAYER
                || reason == Entity.RemovalReason.CHANGED_DIMENSION;
        if (!allowed) return; // ลบด้วย /kill หรือ discard ไม่ได้
        bossBar.removeAllPlayers();
        super.remove(reason);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (ownerId != null) tag.putUUID("owner", ownerId);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.hasUUID("owner")) ownerId = tag.getUUID("owner");
    }
}
