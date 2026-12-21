package com.sovereign.registry;

import com.sovereign.SovereignMod;
import com.sovereign.entity.BlackHoleEntity;
import com.sovereign.entity.DragonEntity;
import com.sovereign.entity.SovereignEntity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModEntities {
    public static final DeferredRegister<EntityType<?>> ENTITY_TYPES =
            DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, SovereignMod.MODID);

    public static final RegistryObject<EntityType<SovereignEntity>> SOVEREIGN = ENTITY_TYPES.register("sovereign",
            () -> EntityType.Builder.<SovereignEntity>of(SovereignEntity::new, MobCategory.MONSTER)
                    .sized(1.4F, 3.8F).fireImmune().clientTrackingRange(24).updateInterval(2)
                    .build(SovereignMod.MODID + ":sovereign"));

    public static final RegistryObject<EntityType<DragonEntity>> HEAVENLY_DRAGON = ENTITY_TYPES.register("heavenly_dragon",
            () -> EntityType.Builder.<DragonEntity>of(DragonEntity::new, MobCategory.MISC)
                    .sized(0.5F, 0.5F).fireImmune().noSave().clientTrackingRange(32).updateInterval(20)
                    .build(SovereignMod.MODID + ":heavenly_dragon"));

    public static final RegistryObject<EntityType<BlackHoleEntity>> BLACK_HOLE = ENTITY_TYPES.register("black_hole",
            () -> EntityType.Builder.<BlackHoleEntity>of(BlackHoleEntity::new, MobCategory.MISC)
                    .sized(0.5F, 0.5F).fireImmune().noSave().clientTrackingRange(32).updateInterval(20)
                    .build(SovereignMod.MODID + ":black_hole"));

    private ModEntities() {
    }
}
