package com.evilgod;

import com.evilgod.client.ClientHandler;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.*;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.network.*;
import net.minecraftforge.network.simple.SimpleChannel;
import net.minecraftforge.registries.*;
import java.util.*;
import java.util.function.Supplier;

@Mod(EvilGod.ID)
public class EvilGod {
    public static final String ID = "evilgod";
    public static final int DESTROY_RADIUS = 48;
    static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, ID);
    public static final RegistryObject<Item> SOGETSU = ITEMS.register("sogetsu",
            () -> new SwordItem(Tiers.NETHERITE, 12, -2.0F, new Item.Properties().fireResistant().rarity(Rarity.EPIC)));
    public static final SimpleChannel NET = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(ID, "main"), () -> "1", "1"::equals, "1"::equals);

    /** client -> server: skill 1..4, or 5 = claim the swords */
    public record Use(int skill) {}
    /** server -> clients: state of one demon-god player */
    public record Sync(UUID id, boolean on, int form, int action, double x, double y, double z, float yaw) {
        void write(FriendlyByteBuf b) {
            b.writeUUID(id); b.writeBoolean(on); b.writeInt(form); b.writeInt(action);
            b.writeDouble(x); b.writeDouble(y); b.writeDouble(z); b.writeFloat(yaw);
        }
        static Sync read(FriendlyByteBuf b) {
            return new Sync(b.readUUID(), b.readBoolean(), b.readInt(), b.readInt(),
                    b.readDouble(), b.readDouble(), b.readDouble(), b.readFloat());
        }
    }

    private record Ruin(ServerLevel level, BlockPos center, UUID caster, int[] tick) {}
    private final List<Ruin> ruins = new ArrayList<>();
    private final Set<Entity> erase = new HashSet<>();
    private final Set<UUID> pendingSword = new HashSet<>();
    private final Map<UUID, Long> busyUntil = new HashMap<>();

    public EvilGod() {
        ITEMS.register(FMLJavaModLoadingContext.get().getModEventBus());
        NET.registerMessage(0, Use.class, (m, b) -> b.writeInt(m.skill()), b -> new Use(b.readInt()), this::onUse);
        NET.registerMessage(1, Sync.class, Sync::write, Sync::read, (m, c) -> {
            c.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientHandler.onSync(m)));
            c.get().setPacketHandled(true);
        });
        MinecraftForge.EVENT_BUS.register(this);
    }

    static boolean isGod(Entity e) { return e instanceof Player && e.getPersistentData().getBoolean("evilgod"); }
    static int form(Entity e) { return e.getPersistentData().getInt("evilgod_form"); }
    static boolean invincible(Entity e) { return isGod(e) && form(e) >= 3; }

    static Sync state(ServerPlayer p, int action) {
        return new Sync(p.getUUID(), isGod(p), form(p), action, p.getX(), p.getY(), p.getZ(), p.getYRot());
    }
    static void broadcast(ServerPlayer p, int action) {
        NET.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> p), state(p, action));
    }

    static void setForm(ServerPlayer p, int form) {
        p.getPersistentData().putInt("evilgod_form", form);
        if (form >= 3) { p.getAbilities().mayfly = true; p.setHealth(p.getMaxHealth()); }
        else if (!p.isCreative() && !p.isSpectator()) { p.getAbilities().mayfly = false; p.getAbilities().flying = false; }
        p.onUpdateAbilities();
    }

    private void onUse(Use msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ServerPlayer p = ctx.get().getSender();
            if (p == null || !isGod(p)) return;
            long now = p.serverLevel().getGameTime();
            if (now < busyUntil.getOrDefault(p.getUUID(), 0L)) return;
            int s = msg.skill();
            int length = switch (s) { case 1 -> 80; case 2 -> 260; case 3 -> 100; case 4 -> 130; default -> 10; };
            if (s == 1) pendingSword.add(p.getUUID());
            else if (s == 2) ruins.add(new Ruin(p.serverLevel(), p.blockPosition(), p.getUUID(), new int[]{0}));
            else if (s == 3 || s == 4) setForm(p, form(p) == s ? 0 : s);
            else if (s == 5) {
                if (!pendingSword.remove(p.getUUID())) return;
                for (var slot : new net.minecraft.world.InteractionHand[]{net.minecraft.world.InteractionHand.MAIN_HAND, net.minecraft.world.InteractionHand.OFF_HAND}) {
                    ItemStack old = p.getItemInHand(slot);
                    if (old.is(SOGETSU.get())) continue;
                    p.setItemInHand(slot, new ItemStack(SOGETSU.get()));
                    if (!old.isEmpty() && !p.getInventory().add(old)) p.drop(old, false);
                }
            } else return;
            busyUntil.put(p.getUUID(), now + length);
            broadcast(p, s);
        });
        ctx.get().setPacketHandled(true);
    }

    @SubscribeEvent
    public void commands(RegisterCommandsEvent e) {
        e.getDispatcher().register(Commands.literal("evilgod").requires(s -> s.hasPermission(2))
                .executes(c -> toggle(c.getSource().getPlayerOrException(), true))
                .then(Commands.literal("off").executes(c -> toggle(c.getSource().getPlayerOrException(), false))));
    }

    private int toggle(ServerPlayer p, boolean on) {
        p.getPersistentData().putBoolean("evilgod", on);
        if (!on) { setForm(p, 0); pendingSword.remove(p.getUUID()); ruins.removeIf(r -> r.caster().equals(p.getUUID())); }
        broadcast(p, 0);
        p.sendSystemMessage(Component.literal(on ? "§4§lคุณคือเทพปีศาจ §7(กด R เปิดวงล้อสกิล)" : "§7กลับเป็นมนุษย์"));
        return 1;
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public void attack(LivingAttackEvent e) {
        LivingEntity victim = e.getEntity();
        if (victim.level().isClientSide) return;
        if (invincible(victim)) { e.setCanceled(true); return; }
        Entity by = e.getSource().getEntity();
        if (by != null && by != victim && invincible(by)) { e.setCanceled(true); erase.add(victim); }
    }
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public void death(LivingDeathEvent e) {
        if (invincible(e.getEntity())) { e.setCanceled(true); e.getEntity().setHealth(e.getEntity().getMaxHealth()); }
    }

    private static void eraseNow(Entity t) {
        if (invincible(t)) return;
        if (t instanceof Player pl) { if (!pl.isCreative() && !pl.isSpectator()) pl.kill(); }
        else t.discard();
    }

    @SubscribeEvent
    public void tick(TickEvent.ServerTickEvent e) {
        if (e.phase != TickEvent.Phase.END) return;
        List<Entity> targets = new ArrayList<>(erase);
        erase.clear();
        targets.forEach(EvilGod::eraseNow);
        for (Iterator<Ruin> it = ruins.iterator(); it.hasNext(); ) {
            Ruin r = it.next();
            int t = ++r.tick()[0] - 150;          // wait for Lucifer to land
            if (t < 0) continue;
            double outer = t * 0.5, inner = outer - 0.5;
            if (outer > DESTROY_RADIUS) { it.remove(); continue; }
            BlockState air = Blocks.AIR.defaultBlockState();
            BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
            int n = (int) Math.ceil(outer);
            for (int x = -n; x <= n; x++) for (int z = -n; z <= n; z++) {
                double d = Math.sqrt(x * x + z * z);
                if (d > outer || d <= inner) continue;
                for (int y = -6; y <= 40; y++) {
                    m.set(r.center().getX() + x, r.center().getY() + y, r.center().getZ() + z);
                    if (!r.level().isLoaded(m)) break;
                    BlockState s = r.level().getBlockState(m);
                    if (!s.isAir() && s.getDestroySpeed(r.level(), m) >= 0) r.level().setBlock(m, air, 2 | 16);
                }
            }
            AABB box = new AABB(r.center()).inflate(outer, 48, outer);
            r.level().getEntities((Entity) null, box, en -> !en.getUUID().equals(r.caster()) && !isGod(en))
                    .forEach(EvilGod::eraseNow);
        }
    }

    @SubscribeEvent
    public void playerTick(TickEvent.PlayerTickEvent e) {
        if (e.phase != TickEvent.Phase.END || !(e.player instanceof ServerPlayer p) || !invincible(p)) return;
        p.setHealth(p.getMaxHealth());
        p.getFoodData().setFoodLevel(20);
        p.clearFire();
        p.setAirSupply(p.getMaxAirSupply());
        if (!p.getAbilities().mayfly) { p.getAbilities().mayfly = true; p.onUpdateAbilities(); }
    }

    @SubscribeEvent
    public void login(PlayerEvent.PlayerLoggedInEvent e) {
        if (e.getEntity() instanceof ServerPlayer p) NET.send(PacketDistributor.PLAYER.with(() -> p), state(p, 0));
    }
    @SubscribeEvent
    public void track(PlayerEvent.StartTracking e) {
        if (e.getTarget() instanceof ServerPlayer t && e.getEntity() instanceof ServerPlayer viewer)
            NET.send(PacketDistributor.PLAYER.with(() -> viewer), state(t, 0));
    }
    @SubscribeEvent
    public void clone(PlayerEvent.Clone e) {
        var from = e.getOriginal().getPersistentData();
        e.getEntity().getPersistentData().putBoolean("evilgod", from.getBoolean("evilgod"));
        e.getEntity().getPersistentData().putInt("evilgod_form", from.getInt("evilgod_form"));
    }
}
