package com.sovereign.entity;

import com.sovereign.SovereignMod;
import com.sovereign.registry.ModEntities;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Last line of defence. The overridden remove()/kill()/hurt()/die() cover almost everything, but some
 * code calls Entity#setRemoved directly (it cannot be overridden). If the boss is removed with the
 * reason KILLED/DISCARDED without permission, we re-create it from its last snapshot at the end of
 * the same server tick, and the clone reacts as if it had received a lethal/erase attempt.
 */
@Mod.EventBusSubscriber(modid = SovereignMod.MODID)
public final class BossGuardian {

    private static final class Entry {
        SovereignEntity entity;
        CompoundTag snapshot;
    }

    private static final Map<UUID, Entry> TRACKED = new HashMap<>();

    private BossGuardian() {
    }

    public static void track(SovereignEntity boss) {
        Entry entry = TRACKED.get(boss.getUUID());
        if (entry == null) {
            entry = new Entry();
            TRACKED.put(boss.getUUID(), entry);
        }
        entry.entity = boss;
        if (entry.snapshot == null || boss.tickCount % 20 == 0) {
            entry.snapshot = boss.saveWithoutId(new CompoundTag());
        }
    }

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || TRACKED.isEmpty()) {
            return;
        }
        List<Entry> toRespawn = new ArrayList<>();
        Iterator<Entry> it = TRACKED.values().iterator();
        while (it.hasNext()) {
            Entry entry = it.next();
            SovereignEntity boss = entry.entity;
            if (boss == null || !boss.isRemoved()) {
                continue;
            }
            Entity.RemovalReason reason = boss.getRemovalReason();
            it.remove();
            boolean illegal = (reason == Entity.RemovalReason.KILLED || reason == Entity.RemovalReason.DISCARDED)
                    && !boss.isRemovalAllowed();
            if (illegal && entry.snapshot != null) {
                toRespawn.add(entry);
            }
        }
        for (Entry entry : toRespawn) {
            respawn(entry);
        }
    }

    private static void respawn(Entry entry) {
        Level level = entry.entity.level();
        if (!(level instanceof ServerLevel)) {
            return;
        }
        ServerLevel serverLevel = (ServerLevel) level;
        SovereignEntity clone = ModEntities.SOVEREIGN.get().create(serverLevel);
        if (clone == null) {
            return;
        }
        clone.load(entry.snapshot);
        clone.setPendingLethal(true);
        if (!serverLevel.addFreshEntity(clone)) {
            clone.setUUID(UUID.randomUUID());
            serverLevel.addFreshEntity(clone);
        }
        SovereignMod.LOGGER.warn("Sovereign was removed illegally; restored from snapshot.");
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        TRACKED.clear();
    }
}
