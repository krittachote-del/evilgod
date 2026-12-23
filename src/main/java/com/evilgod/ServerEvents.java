package com.evilgod;

import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

public class ServerEvents {

    @SubscribeEvent
    public void onCommands(RegisterCommandsEvent e) {
        e.getDispatcher().register(Commands.literal("evilgod").executes(ctx -> {
            ServerPlayer p = ctx.getSource().getPlayerOrException();
            boolean on = !DemonState.isActive(p);
            DemonState.setActive(p, on);
            if (!on) {
                DemonState.setForm(p, DemonState.FORM_NONE);
                DemonState.setClaimReady(p, false);
            }
            Net.syncTracking(p);
            ctx.getSource().sendSuccess(() -> Component.literal(on
                    ? "เปิดโหมดเทพปีศาจแล้ว กด G เพื่อเปิดวงล้อสกิล"
                    : "ปิดโหมดเทพปีศาจแล้ว"), false);
            return 1;
        }));
    }

    @SubscribeEvent
    public void onLogin(PlayerEvent.PlayerLoggedInEvent e) {
        if (e.getEntity() instanceof ServerPlayer sp) Net.syncTracking(sp);
    }

    @SubscribeEvent
    public void onStartTracking(PlayerEvent.StartTracking e) {
        if (e.getTarget() instanceof ServerPlayer who && e.getEntity() instanceof ServerPlayer viewer) {
            Net.syncTo(viewer, who);
        }
    }

    @SubscribeEvent
    public void onClone(PlayerEvent.Clone e) {
        if (e.isWasDeath()) {
            e.getEntity().getPersistentData().put(DemonState.TAG,
                    e.getOriginal().getPersistentData().getCompound(DemonState.TAG).copy());
        }
    }

    @SubscribeEvent
    public void onServerTick(TickEvent.ServerTickEvent e) {
        if (e.phase == TickEvent.Phase.END) SkillHandler.onServerTick();
    }

    @SubscribeEvent
    public void onPlayerTick(TickEvent.PlayerTickEvent e) {
        if (e.phase != TickEvent.Phase.END || !(e.player instanceof ServerPlayer p)) return;
        if (p.tickCount % 40 == 0 && DemonState.isActive(p) && DemonState.form(p) >= DemonState.FORM_SWORD) {
            p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 120, 2, false, false, false));
        }
    }

    /** ร่างครึ่งปีศาจขึ้นไป: ไม่มีดาเมจเข้าตัว */
    @SubscribeEvent
    public void onAttack(LivingAttackEvent e) {
        if (e.getEntity() instanceof Player p && DemonState.isActive(p)
                && DemonState.form(p) >= DemonState.FORM_HALF) {
            e.setCanceled(true);
        }
    }

    /** ร่างครึ่งปีศาจขึ้นไป: ตีครั้งเดียวลบเป้าหมายทิ้ง */
    @SubscribeEvent
    public void onHurt(LivingHurtEvent e) {
        if (e.getSource().getEntity() instanceof Player p && DemonState.isActive(p)
                && DemonState.form(p) >= DemonState.FORM_HALF) {
            e.setAmount(Float.MAX_VALUE);
        }
    }
}
