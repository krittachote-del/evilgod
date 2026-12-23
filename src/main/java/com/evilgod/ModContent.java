package com.evilgod;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.Item;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModContent {
    public static final DeferredRegister<Item> ITEMS =
            DeferredRegister.create(ForgeRegistries.ITEMS, EvilGod.MOD_ID);
    public static final DeferredRegister<EntityType<?>> ENTITIES =
            DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, EvilGod.MOD_ID);

    // ดาบคู่ Sogetsu: ข้างขวาและข้างซ้าย
    public static final RegistryObject<SogetsuBladeItem> SOGETSU_RIGHT =
            ITEMS.register("sogetsu_right", () -> new SogetsuBladeItem(false));
    public static final RegistryObject<SogetsuBladeItem> SOGETSU_LEFT =
            ITEMS.register("sogetsu_left", () -> new SogetsuBladeItem(true));

    public static final RegistryObject<EntityType<LuciferEntity>> LUCIFER = ENTITIES.register("lucifer", () ->
            EntityType.Builder.of(LuciferEntity::new, MobCategory.MONSTER)
                    .sized(1.2F, 2.8F)
                    .fireImmune()
                    .clientTrackingRange(16)
                    .build("lucifer"));

    private ModContent() {}

    public static void register(IEventBus bus) {
        ITEMS.register(bus);
        ENTITIES.register(bus);
        bus.addListener(ModContent::onAttributes);
    }

    private static void onAttributes(EntityAttributeCreationEvent e) {
        e.put(LUCIFER.get(), LuciferEntity.createAttributes().build());
    }
}
