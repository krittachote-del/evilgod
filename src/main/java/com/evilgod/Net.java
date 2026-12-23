package com.evilgod;

import com.evilgod.client.ClientEvents;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

import java.util.UUID;
import java.util.function.Supplier;

public final class Net {
    private static final String VERSION = "1";
    public static final SimpleChannel CH = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(EvilGod.MOD_ID, "main"), () -> VERSION, VERSION::equals, VERSION::equals);

    private Net() {}

    public static void init() {
        int id = 0;
        CH.registerMessage(id++, UseSkill.class, UseSkill::encode, UseSkill::decode, UseSkill::handle);
        CH.registerMessage(id++, Claim.class, Claim::encode, Claim::decode, Claim::handle);
        CH.registerMessage(id++, Sync.class, Sync::encode, Sync::decode, Sync::handle);
        CH.registerMessage(id++, Cutscene.class, Cutscene::encode, Cutscene::decode, Cutscene::handle);
    }

    // ----- ตัวช่วยส่งข้อความ -----
    public static void syncTracking(ServerPlayer p) {
        CH.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> p), syncOf(p));
    }

    public static void syncTo(ServerPlayer viewer, ServerPlayer who) {
        CH.send(PacketDistributor.PLAYER.with(() -> viewer), syncOf(who));
    }

    private static Sync syncOf(ServerPlayer p) {
        return new Sync(p.getUUID(), DemonState.form(p), DemonState.isActive(p), DemonState.claimReady(p));
    }

    public static void cutsceneNear(ServerLevel level, double x, double y, double z, double radius, Cutscene c) {
        CH.send(PacketDistributor.NEAR.with(() ->
                new PacketDistributor.TargetPoint(x, y, z, radius, level.dimension())), c);
    }

    // ----- ข้อความ client -> server -----
    public record UseSkill(int skill) {
        public void encode(FriendlyByteBuf buf) {
            buf.writeVarInt(skill);
        }

        public static UseSkill decode(FriendlyByteBuf buf) {
            return new UseSkill(buf.readVarInt());
        }

        public static void handle(UseSkill m, Supplier<NetworkEvent.Context> ctx) {
            NetworkEvent.Context c = ctx.get();
            c.enqueueWork(() -> {
                ServerPlayer p = c.getSender();
                if (p != null) SkillHandler.use(p, m.skill());
            });
            c.setPacketHandled(true);
        }
    }

    public record Claim() {
        public void encode(FriendlyByteBuf buf) {}

        public static Claim decode(FriendlyByteBuf buf) {
            return new Claim();
        }

        public static void handle(Claim m, Supplier<NetworkEvent.Context> ctx) {
            NetworkEvent.Context c = ctx.get();
            c.enqueueWork(() -> {
                ServerPlayer p = c.getSender();
                if (p != null) SkillHandler.claim(p);
            });
            c.setPacketHandled(true);
        }
    }

    // ----- ข้อความ server -> client -----
    public record Sync(UUID id, int form, boolean active, boolean claim) {
        public void encode(FriendlyByteBuf buf) {
            buf.writeUUID(id);
            buf.writeVarInt(form);
            buf.writeBoolean(active);
            buf.writeBoolean(claim);
        }

        public static Sync decode(FriendlyByteBuf buf) {
            return new Sync(buf.readUUID(), buf.readVarInt(), buf.readBoolean(), buf.readBoolean());
        }

        public static void handle(Sync m, Supplier<NetworkEvent.Context> ctx) {
            NetworkEvent.Context c = ctx.get();
            c.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientEvents.onSync(m)));
            c.setPacketHandled(true);
        }
    }

    public record Cutscene(int type, double x, double y, double z, int duration) {
        public void encode(FriendlyByteBuf buf) {
            buf.writeVarInt(type);
            buf.writeDouble(x);
            buf.writeDouble(y);
            buf.writeDouble(z);
            buf.writeVarInt(duration);
        }

        public static Cutscene decode(FriendlyByteBuf buf) {
            return new Cutscene(buf.readVarInt(), buf.readDouble(), buf.readDouble(), buf.readDouble(), buf.readVarInt());
        }

        public static void handle(Cutscene m, Supplier<NetworkEvent.Context> ctx) {
            NetworkEvent.Context c = ctx.get();
            c.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientEvents.onCutscene(m)));
            c.setPacketHandled(true);
        }
    }
}
