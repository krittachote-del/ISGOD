package com.sovereign.entity;

import com.sovereign.SovereignMod;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.entity.PartEntity;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Queue;
import java.util.concurrent.ConcurrentLinkedQueue;

/**
 * Safe tick-queued cleanup. Work is submitted from anywhere (thread-safe inbox) but only ever
 * executed at the END of a server tick on the main thread, so we never mutate entity lists while
 * the game is iterating them (no ConcurrentModificationException).
 */
@Mod.EventBusSubscriber(modid = SovereignMod.MODID)
public final class TickQueue {

    private static final class Task {
        final int delay;
        final Runnable action;

        Task(int delay, Runnable action) {
            this.delay = delay;
            this.action = action;
        }
    }

    private static final class Pending {
        final long due;
        final Runnable action;

        Pending(long due, Runnable action) {
            this.due = due;
            this.action = action;
        }
    }

    private static final Queue<Task> INBOX = new ConcurrentLinkedQueue<>();
    private static final List<Pending> PENDING = new ArrayList<>();
    private static long now;

    private TickQueue() {
    }

    public static void later(int delayTicks, Runnable action) {
        INBOX.add(new Task(Math.max(0, delayTicks), action));
    }

    public static boolean isProtected(Entity e) {
        return e instanceof EraseImmune || e instanceof PartEntity<?>;
    }

    /** Erase every erasable entity in every loaded dimension (end of tick). */
    public static void eraseEverything(MinecraftServer server, boolean includePlayers) {
        later(0, () -> {
            List<Entity> victims = new ArrayList<>();
            for (ServerLevel level : server.getAllLevels()) {
                for (Entity e : level.getAllEntities()) {
                    if (isProtected(e)) {
                        continue;
                    }
                    if (e instanceof ServerPlayer && !includePlayers) {
                        continue;
                    }
                    victims.add(e);
                }
            }
            for (Entity victim : victims) {
                erase(victim);
            }
        });
    }

    /** Erase every erasable entity inside a box around c (end of tick). */
    public static void eraseInRadius(ServerLevel level, Vec3 c, double r, boolean includePlayers) {
        AABB box = new AABB(c.x - r, c.y - r, c.z - r, c.x + r, c.y + r, c.z + r);
        List<Entity> victims = new ArrayList<>(level.getEntities((Entity) null, box,
                e -> !isProtected(e) && (includePlayers || !(e instanceof ServerPlayer))));
        later(0, () -> {
            for (Entity v : victims) {
                erase(v);
            }
        });
    }

    /** Kill politely first, then force removal two ticks later if it is still around. */
    public static void erase(Entity victim) {
        if (victim == null || victim.isRemoved()) {
            return;
        }
        if (victim instanceof LivingEntity) {
            LivingEntity living = (LivingEntity) victim;
            living.hurt(living.damageSources().genericKill(), Float.MAX_VALUE);
        }
        if (victim instanceof ServerPlayer) {
            return;
        }
        later(2, () -> forceRemove(victim));
    }

    public static void forceRemove(Entity target) {
        if (target == null || target.isRemoved() || isProtected(target) || target instanceof ServerPlayer) {
            return;
        }
        target.ejectPassengers();
        target.stopRiding();
        target.setRemoved(Entity.RemovalReason.KILLED);
    }

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        now++;
        Task task;
        while ((task = INBOX.poll()) != null) {
            PENDING.add(new Pending(now + task.delay, task.action));
        }
        if (PENDING.isEmpty()) {
            return;
        }
        List<Pending> due = new ArrayList<>();
        Iterator<Pending> it = PENDING.iterator();
        while (it.hasNext()) {
            Pending p = it.next();
            if (p.due <= now) {
                due.add(p);
                it.remove();
            }
        }
        for (Pending p : due) {
            try {
                p.action.run();
            } catch (Throwable ex) {
                SovereignMod.LOGGER.error("Tick-queued task failed", ex);
            }
        }
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        INBOX.clear();
        PENDING.clear();
    }
}
