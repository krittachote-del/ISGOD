package com.sovereign.entity;

import com.sovereign.SovereignMod;
import net.minecraftforge.event.entity.EntityTeleportEvent;
import net.minecraftforge.event.entity.EntityTravelToDimensionEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = SovereignMod.MODID)
public final class BossEvents {

    @SubscribeEvent
    public static void onTeleport(EntityTeleportEvent event) {
        if (event.getEntity() instanceof SovereignEntity) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onTravel(EntityTravelToDimensionEvent event) {
        if (event.getEntity() instanceof SovereignEntity) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onDeath(LivingDeathEvent event) {
        if (event.getEntity() instanceof SovereignEntity) {
            SovereignEntity boss = (SovereignEntity) event.getEntity();
            if (!boss.isRemovalAllowed()) {
                event.setCanceled(true);
            }
        }
    }

    private BossEvents() {
    }
}
