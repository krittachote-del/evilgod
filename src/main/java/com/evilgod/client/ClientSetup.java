package com.evilgod.client;

import com.evilgod.DemonState;
import com.evilgod.ModContent;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.RegisterGuiOverlaysEvent;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.IEventBus;

public final class ClientSetup {
    private ClientSetup() {}

    public static void init(IEventBus modBus) {
        modBus.addListener(ClientSetup::onKeys);
        modBus.addListener(ClientSetup::onLayerDefs);
        modBus.addListener(ClientSetup::onRenderers);
        modBus.addListener(ClientSetup::onAddLayers);
        modBus.addListener(ClientSetup::onOverlays);
        MinecraftForge.EVENT_BUS.register(new ClientEvents());
    }

    private static void onKeys(RegisterKeyMappingsEvent e) {
        e.register(ClientEvents.OPEN_WHEEL);
    }

    private static void onLayerDefs(EntityRenderersEvent.RegisterLayerDefinitions e) {
        e.registerLayerDefinition(WingsLayer.LAYER, WingsLayer::createLayer);
        e.registerLayerDefinition(LuciferRenderer.LAYER, LuciferRenderer::createLayer);
        e.registerLayerDefinition(SogetsuRenderer.LAYER, SogetsuRenderer::createLayer);
    }

    private static void onRenderers(EntityRenderersEvent.RegisterRenderers e) {
        e.registerEntityRenderer(ModContent.LUCIFER.get(), LuciferRenderer::new);
    }

    private static void onAddLayers(EntityRenderersEvent.AddLayers e) {
        for (String skin : e.getSkins()) {
            if (e.getSkin(skin) instanceof PlayerRenderer pr) {
                pr.addLayer(new WingsLayer<>(pr,
                        (AbstractClientPlayer p) -> WingsLayer.forPlayer(DemonState.snap(p.getUUID()))));
            }
        }
    }

    private static void onOverlays(RegisterGuiOverlaysEvent e) {
        e.registerAboveAll("demon_hp", ClientEvents::drawHud);
    }
}
