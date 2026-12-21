package com.sovereign;

import com.mojang.logging.LogUtils;
import com.sovereign.registry.ModEntities;
import com.sovereign.registry.ModItems;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import org.slf4j.Logger;

@Mod(SovereignMod.MODID)
public class SovereignMod {
    public static final String MODID = "sovereign";
    public static final Logger LOGGER = LogUtils.getLogger();

    public SovereignMod() {
        IEventBus bus = FMLJavaModLoadingContext.get().getModEventBus();
        ModEntities.ENTITY_TYPES.register(bus);
        ModItems.ITEMS.register(bus);
        ModLoadingContext.get().registerConfig(ModConfig.Type.COMMON, SovereignConfig.SPEC);
    }
}
