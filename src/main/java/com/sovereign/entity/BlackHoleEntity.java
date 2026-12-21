package com.sovereign.entity;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.List;
import java.util.Random;

/** Singularity: a miniature world is born, collapses into a black hole, then endless universes are thrown at Minecraft. */
public class BlackHoleEntity extends SkillEntity {
    public static final int LIFE = 380;
    public static final int FIRST_IMPACT = 112;
    public static final int STEP = 8;
    public static final int FALL = 14;
    public static final int IMPACTS = 31;
    public static final double CENTER_Y = 24.0D;

    public BlackHoleEntity(EntityType<? extends BlackHoleEntity> type, Level level) {
        super(type, level);
    }

    @Override
    public int getLifeTicks() {
        return LIFE;
    }

    @Override
    public int getIntroLen() {
        return 100;
    }

    @Override
    public Vec3 getFocus() {
        return this.position().add(0.0D, CENTER_Y, 0.0D);
    }

    public long seed() {
        return this.getUUID().getLeastSignificantBits();
    }

    /** dx, dz (relative to the entity) and hue of impact i. Same result on client and server. */
    public static float[] impact(long seed, int i) {
        Random r = new Random(seed * 31L + i * 7919L);
        double ang = r.nextDouble() * Math.PI * 2.0D;
        double dist = 4.0D + r.nextDouble() * 30.0D;
        return new float[] {(float) (Math.cos(ang) * dist), (float) (Math.sin(ang) * dist), r.nextFloat()};
    }

    @Override
    protected void serverTick(ServerLevel level) {
        int t = this.tickCount;
        Vec3 c = this.getFocus();
        if (t == 0) {
            level.playSound(null, this.blockPosition(), SoundEvents.ENDER_DRAGON_GROWL, SoundSource.HOSTILE, 10.0F, 0.3F);
        }
        if (t == 60) {
            level.playSound(null, this.blockPosition(), SoundEvents.WARDEN_SONIC_BOOM, SoundSource.HOSTILE, 12.0F, 0.4F);
        }
        if (t >= 40 && t < LIFE - 20) {
            AABB box = new AABB(c.x - 60.0D, c.y - 60.0D, c.z - 60.0D, c.x + 60.0D, c.y + 60.0D, c.z + 60.0D);
            for (Entity e : level.getEntities((Entity) null, box, x -> !TickQueue.isProtected(x))) {
                Vec3 d = c.subtract(e.position());
                double dist = Math.max(d.length(), 1.0D);
                Vec3 pull = d.scale((0.05D + 1.4D / (dist + 4.0D)) / dist);
                Vec3 m = e.getDeltaMovement().add(pull);
                if (m.length() > 2.0D) {
                    m = m.scale(2.0D / m.length());
                }
                e.setDeltaMovement(m);
                e.fallDistance = 0.0F;
                e.hurtMarked = true;
            }
        }
        if (t >= 70 && t < LIFE - 20 && t % 4 == 0) {
            TickQueue.eraseInRadius(level, c, 7.0D, playersAllowed());
        }
        if (t >= FIRST_IMPACT && (t - FIRST_IMPACT) % STEP == 0) {
            int i = (t - FIRST_IMPACT) / STEP;
            if (i < IMPACTS) {
                bang(level, i);
            }
        }
    }

    private void bang(ServerLevel level, int i) {
        float[] imp = impact(seed(), i);
        double x = this.getX() + imp[0];
        double z = this.getZ() + imp[1];
        int gy = level.getHeight(Heightmap.Types.MOTION_BLOCKING, (int) Math.floor(x), (int) Math.floor(z));
        level.explode(null, x, gy, z, 7.0F, Level.ExplosionInteraction.MOB);
        TickQueue.eraseInRadius(level, new Vec3(x, gy, z), 11.0D, playersAllowed());
    }
}
