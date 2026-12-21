package com.sovereign.registry;

import com.sovereign.SovereignMod;
import net.minecraft.world.item.Item;
import net.minecraftforge.common.ForgeSpawnEggItem;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModItems {
    public static final DeferredRegister<Item> ITEMS =
            DeferredRegister.create(ForgeRegistries.ITEMS, SovereignMod.MODID);

    public static final RegistryObject<Item> SOVEREIGN_SPAWN_EGG = ITEMS.register("sovereign_spawn_egg",
            () -> new ForgeSpawnEggItem(ModEntities.SOVEREIGN, 0xF2F2F2, 0x111111, new Item.Properties()));

    private ModItems() {
    }
}
