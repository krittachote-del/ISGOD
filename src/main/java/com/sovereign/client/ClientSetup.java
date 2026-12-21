package com.sovereign.client;

import com.sovereign.SovereignMod;
import com.sovereign.registry.ModEntities;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = SovereignMod.MODID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class ClientSetup {

    @SubscribeEvent
    public static void onLayers(EntityRenderersEvent.RegisterLayerDefinitions event) {
        event.registerLayerDefinition(SovereignModel.LAYER, SovereignModel::createBodyLayer);
        event.registerLayerDefinition(DragonRenderer.LAYER, DragonRenderer::createLayer);
    }

    @SubscribeEvent
    public static void onRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(ModEntities.SOVEREIGN.get(), SovereignRenderer::new);
        event.registerEntityRenderer(ModEntities.HEAVENLY_DRAGON.get(), DragonRenderer::new);
        event.registerEntityRenderer(ModEntities.BLACK_HOLE.get(), BlackHoleRenderer::new);
    }

    private ClientSetup() {
    }
}
