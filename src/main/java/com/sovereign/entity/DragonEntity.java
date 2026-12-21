package com.sovereign.entity;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Heavenly Dragon: a dimensional crack opens in the sky, a long white dragon with golden seals spirals down. */
public class DragonEntity extends SkillEntity {
    public static final int RIFT_END = 60;
    public static final int LIFE = 300;
    public static final int SEGMENTS = 56;
    public static final float SPACING = 1.15F;

    public DragonEntity(EntityType<? extends DragonEntity> type, Level level) {
        super(type, level);
    }

    @Override
    public int getLifeTicks() {
        return LIFE;
    }

    @Override
    public int getIntroLen() {
        return RIFT_END + 12;
    }

    @Override
    public Vec3 getFocus() {
        return this.position().add(head(RIFT_END));
    }

    /** Head position relative to the entity at time t (shared by server damage and client rendering). */
    public static Vec3 head(float t) {
        float u = Math.max(t - RIFT_END, 0.0F);
        double a = u * 0.07D;
        double r = 20.0D + 6.0D * Math.sin(u * 0.05D);
        double y;
        if (u <= 180.0F) {
            y = 46.0D - 38.0D * Math.sin(Math.PI * u / 180.0D) + 2.5D * Math.sin(u * 0.25D);
        } else {
            y = 46.0D + (u - 180.0F) * 2.5D;
        }
        return new Vec3(r * Math.cos(a), y, r * Math.sin(a));
    }

    @Override
    protected void serverTick(ServerLevel level) {
        if (this.tickCount == 0) {
            level.playSound(null, this.blockPosition(), SoundEvents.ENDER_DRAGON_GROWL, SoundSource.HOSTILE, 10.0F, 0.4F);
        }
        if (this.tickCount == RIFT_END) {
            level.playSound(null, this.blockPosition(), SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.HOSTILE, 12.0F, 0.5F);
        }
        if (this.tickCount < RIFT_END || this.tickCount % 2 != 0) {
            return;
        }
        for (int i = 0; i < SEGMENTS; i += 3) {
            float tt = this.tickCount - i * SPACING;
            if (tt < RIFT_END) {
                continue;
            }
            Vec3 p = this.position().add(head(tt));
            AABB box = new AABB(p.x - 4.5D, p.y - 4.5D, p.z - 4.5D, p.x + 4.5D, p.y + 4.5D, p.z + 4.5D);
            for (Entity e : level.getEntities((Entity) null, box, x -> canHarm(x))) {
                if (e instanceof LivingEntity) {
                    e.hurt(level.damageSources().magic(), 500.0F);
                }
            }
        }
    }
}
