package com.evilgod;

import net.minecraft.world.item.Item;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tiers;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;

import java.util.function.Consumer;

/** ดาบหนึ่งเล่มในคู่ Sogetsu (ซ้ายหรือขวา) */
public class SogetsuBladeItem extends SwordItem {
    private final boolean left;

    public SogetsuBladeItem(boolean left) {
        super(Tiers.NETHERITE, 4, -2.2F, new Item.Properties().stacksTo(1).fireResistant());
        this.left = left;
    }

    public boolean isLeft() {
        return left;
    }

    @Override
    public void initializeClient(Consumer<IClientItemExtensions> consumer) {
        consumer.accept(new IClientItemExtensions() {
            @Override
            public net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer getCustomRenderer() {
                return com.evilgod.client.SogetsuRenderer.get();
            }
        });
    }
}
