package com.sovereign.entity;

import com.sovereign.SovereignConfig;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkHooks;

/** Base for the boss' 3D powers. They have no HP: nothing can hurt, kill or discard them until their time is up. */
public abstract class SkillEntity extends Entity implements EraseImmune {
    protected boolean allowRemoval;

    protected SkillEntity(EntityType<?> type, Level level) {
        super(type, level);
        this.noCulling = true;
        this.noPhysics = true;
    }

    public abstract int getLifeTicks();

    /** Length of the opening cutscene in ticks. */
    public abstract int getIntroLen();

    /** World position the cutscene camera looks at. */
    public abstract Vec3 getFocus();

    protected abstract void serverTick(ServerLevel level);

    @Override
    public void tick() {
        super.tick();
        if (!this.level().isClientSide) {
            serverTick((ServerLevel) this.level());
            if (this.tickCount >= getLifeTicks()) {
                allowRemoval = true;
                this.discard();
            }
        }
    }

    protected static boolean playersAllowed() {
        try {
            return SovereignConfig.WORLD_END_KILLS_PLAYERS.get();
        } catch (Throwable t) {
            return true;
        }
    }

    protected boolean canHarm(Entity e) {
        return !TickQueue.isProtected(e) && (playersAllowed() || !(e instanceof Player));
    }

    @Override
    protected void defineSynchedData() {
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        return false;
    }

    @Override
    public boolean isPickable() {
        return false;
    }

    @Override
    public void kill() {
    }

    @Override
    public boolean shouldBeSaved() {
        return false;
    }

    @Override
    public void remove(Entity.RemovalReason reason) {
        if (!this.level().isClientSide && !allowRemoval
                && (reason == Entity.RemovalReason.KILLED || reason == Entity.RemovalReason.DISCARDED)) {
            return;
        }
        super.remove(reason);
    }

    @Override
    public Packet<ClientGamePacketListener> getAddEntityPacket() {
        return NetworkHooks.getEntitySpawningPacket(this);
    }
}
