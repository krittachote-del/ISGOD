package com.sovereign.entity;

import com.sovereign.SovereignConfig;
import com.sovereign.registry.ModEntities;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.Difficulty;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.Vec3;

/**
 * The Sovereign. Phase 1: untouchable (every normal hit shows an INFINITY error) but it still dies to /kill.
 * Phase 2: real health, but any erase attempt (/kill, discard, setHealth(0), ...) is refused and answered
 * with THE WORLD IS END. All state lives in private fields, never only in vanilla health/attributes.
 */
public class SovereignEntity extends PathfinderMob implements EraseImmune {

    public static final int ST_NORMAL = 0;
    public static final int ST_P1_DEATH = 1;
    public static final int ST_P2_AWAKEN = 2;
    public static final int ST_WORLD_END = 3;
    public static final int ST_FINAL = 4;

    public static final int P1_FLIP_AT = 250;
    public static final int P2_AWAKEN_LEN = 100;
    public static final int WORLD_END_BLAST_AT = 140;
    public static final int WORLD_END_LEN = 200;
    public static final int FINAL_LEN = 420;
    public static final double P1_HEALTH = 1024.0D;

    private static final EntityDataAccessor<Integer> DATA_PHASE =
            SynchedEntityData.defineId(SovereignEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_STATE =
            SynchedEntityData.defineId(SovereignEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_STATE_TICK =
            SynchedEntityData.defineId(SovereignEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_INFINITY =
            SynchedEntityData.defineId(SovereignEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> DATA_HEALTH_FRAC =
            SynchedEntityData.defineId(SovereignEntity.class, EntityDataSerializers.FLOAT);

    private static final Component NAME_P1 =
            Component.translatable("entity.sovereign.sovereign").withStyle(ChatFormatting.WHITE, ChatFormatting.BOLD);
    private static final Component NAME_P2 = Component.literal("THE SOVEREIGN").withStyle(
            Style.EMPTY.withColor(0x000000).withBold(true).withFont(new ResourceLocation("minecraft", "alt")));

    private final ServerBossEvent bossEvent =
            new ServerBossEvent(NAME_P1, BossEvent.BossBarColor.WHITE, BossEvent.BossBarOverlay.PROGRESS);

    // Private authoritative state (not SynchedEntityData / AttributeInstance).
    private double realHealth;
    private boolean allowRemoval;
    private boolean pendingLethal;
    private int eraseCooldown;
    private int savedDifficulty = -1;
    private Vec3 lastSafePos;
    private int skillCooldown = 300;

    public SovereignEntity(EntityType<? extends SovereignEntity> type, Level level) {
        super(type, level);
        this.xpReward = 0;
        this.noCulling = true;
        this.realHealth = p2MaxHealth();
        this.setPersistenceRequired();
    }

    public static double p2MaxHealth() {
        try {
            return SovereignConfig.PHASE2_HEALTH.get();
        } catch (Throwable t) {
            return 20000.0D;
        }
    }

    private static double p2MaxHitFraction() {
        try {
            return SovereignConfig.PHASE2_MAX_HIT_FRACTION.get();
        } catch (Throwable t) {
            return 0.02D;
        }
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob_createMobAttributes()
                .add(Attributes.MAX_HEALTH, P1_HEALTH)
                .add(Attributes.MOVEMENT_SPEED, 0.30D)
                .add(Attributes.ATTACK_DAMAGE, 45.0D)
                .add(Attributes.ATTACK_KNOCKBACK, 2.0D)
                .add(Attributes.FOLLOW_RANGE, 96.0D)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1.0D)
                .add(Attributes.ARMOR, 30.0D);
    }

    private static AttributeSupplier.Builder Mob_createMobAttributes() {
        return net.minecraft.world.entity.Mob.createMobAttributes();
    }

    // ------------------------------------------------------------------ data

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(DATA_PHASE, 1);
        this.entityData.define(DATA_STATE, ST_NORMAL);
        this.entityData.define(DATA_STATE_TICK, 0);
        this.entityData.define(DATA_INFINITY, 0);
        this.entityData.define(DATA_HEALTH_FRAC, 1.0F);
    }

    public int getPhase() {
        return this.entityData.get(DATA_PHASE);
    }

    public int getState() {
        return this.entityData.get(DATA_STATE);
    }

    public int getStateTick() {
        return this.entityData.get(DATA_STATE_TICK);
    }

    public int getInfinityTicks() {
        return this.entityData.get(DATA_INFINITY);
    }

    public float getHealthFraction() {
        return this.entityData.get(DATA_HEALTH_FRAC);
    }

    public boolean isRemovalAllowed() {
        return allowRemoval;
    }

    public void setPendingLethal(boolean value) {
        this.pendingLethal = value;
    }

    private void setState(int state) {
        this.entityData.set(DATA_STATE, state);
    }

    private void setStateTick(int tick) {
        this.entityData.set(DATA_STATE_TICK, tick);
    }

    private void syncHealthFraction() {
        float frac = getPhase() == 2 ? (float) Mth.clamp(realHealth / p2MaxHealth(), 0.0D, 1.0D) : 1.0F;
        this.entityData.set(DATA_HEALTH_FRAC, frac);
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (DATA_PHASE.equals(key)) {
            this.refreshDimensions();
        }
    }

    @Override
    public EntityDimensions getDimensions(Pose pose) {
        EntityDimensions base = super.getDimensions(pose);
        return getPhase() == 2 ? base.scale(1.5F) : base;
    }

    // ------------------------------------------------------------------ AI

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.1D, true));
        this.goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.6D));
        this.goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 48.0F));
        this.goalSelector.addGoal(7, new RandomLookAroundGoal(this));
        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    @Override
    protected boolean isImmobile() {
        return getState() != ST_NORMAL || super.isImmobile();
    }

    // ------------------------------------------------------- anti-erasure

    @Override
    public float getMaxHealth() {
        return (float) (getPhase() == 2 ? p2MaxHealth() : P1_HEALTH);
    }

    @Override
    public float getHealth() {
        if (this.level().isClientSide) {
            return getHealthFraction() * getMaxHealth();
        }
        if (getPhase() != 2) {
            return (float) P1_HEALTH;
        }
        return (float) Math.max(realHealth, 0.0001D);
    }

    /** External callers (other mods, commands) cannot touch our health. */
    @Override
    public void setHealth(float health) {
        // intentionally ignored
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (this.level().isClientSide) {
            return false;
        }
        if (source.is(DamageTypes.FELL_OUT_OF_WORLD)) {
            rescueFromVoid();
            return false;
        }
        if (source.is(DamageTypeTags.IS_EXPLOSION)) {
            return false;
        }
        if (source.is(DamageTypes.GENERIC_KILL)) {
            onLethalAttempt();
            return false;
        }
        if (getState() != ST_NORMAL) {
            return false;
        }
        if (source.getEntity() instanceof LivingEntity) {
            this.setTarget((LivingEntity) source.getEntity());
        }
        if (getPhase() == 1) {
            this.entityData.set(DATA_INFINITY, 24);
            this.level().playSound(null, this.blockPosition(), SoundEvents.BEACON_DEACTIVATE, SoundSource.HOSTILE, 1.5F, 0.5F);
            return false;
        }
        double cap = p2MaxHealth() * p2MaxHitFraction();
        double dmg = Math.min((double) amount, cap);
        if (dmg <= 0.0D) {
            return false;
        }
        this.realHealth -= dmg;
        this.hurtTime = 10;
        this.hurtDuration = 10;
        this.level().broadcastEntityEvent(this, (byte) 2);
        if (this.realHealth <= 0.0D) {
            this.realHealth = 0.0001D;
            beginState(ST_FINAL);
        }
        syncHealthFraction();
        return true;
    }

    @Override
    public void kill() {
        if (!this.level().isClientSide) {
            onLethalAttempt();
        }
    }

    @Override
    public void die(DamageSource source) {
        if (allowRemoval) {
            super.die(source);
        } else if (!this.level().isClientSide) {
            onLethalAttempt();
        }
    }

    @Override
    public void remove(Entity.RemovalReason reason) {
        if (!this.level().isClientSide && !allowRemoval
                && (reason == Entity.RemovalReason.KILLED || reason == Entity.RemovalReason.DISCARDED)) {
            onLethalAttempt();
            return;
        }
        super.remove(reason);
    }

    @Override
    public boolean canBeAffected(MobEffectInstance effect) {
        return false;
    }

    @Override
    public void knockback(double strength, double x, double z) {
        // immovable
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    public boolean causeFallDamage(float distance, float multiplier, DamageSource source) {
        return false;
    }

    @Override
    public boolean canChangeDimensions() {
        return false;
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return false;
    }

    private void rescueFromVoid() {
        if (lastSafePos != null) {
            this.moveTo(lastSafePos.x, lastSafePos.y, lastSafePos.z);
            this.setDeltaMovement(Vec3.ZERO);
        }
    }

    /** /kill, discard(), die(), remove(KILLED) ... all end up here. */
    private void onLethalAttempt() {
        if (this.level().isClientSide || getState() != ST_NORMAL) {
            return;
        }
        if (getPhase() == 1) {
            beginState(ST_P1_DEATH);
        } else if (eraseCooldown <= 0) {
            beginState(ST_WORLD_END);
        }
    }

    // ---------------------------------------------------------- state machine

    private void beginState(int state) {
        setState(state);
        setStateTick(0);
        this.setTarget(null);
        this.getNavigation().stop();
    }

    @Override
    public void tick() {
        super.tick();
        if (this.level().isClientSide) {
            return;
        }
        ServerLevel level = (ServerLevel) this.level();
        BossGuardian.track(this);

        if (this.onGround() && !this.isInWater()) {
            lastSafePos = this.position();
        }
        if (eraseCooldown > 0) {
            eraseCooldown--;
        }
        int infinity = getInfinityTicks();
        if (infinity > 0) {
            this.entityData.set(DATA_INFINITY, infinity - 1);
        }
        if (pendingLethal) {
            pendingLethal = false;
            onLethalAttempt();
        }
        if (getState() == ST_NORMAL && savedDifficulty >= 0) {
            restoreDifficulty(level.getServer());
        }
        tickState(level);
        updateBossBar();
    }

    private void tickState(ServerLevel level) {
        int state = getState();
        if (state == ST_NORMAL) {
            if (getPhase() == 2 && eraseCooldown <= 0 && this.getTarget() != null
                    && this.random.nextInt(2400) == 0) {
                beginState(ST_WORLD_END);
            }
            if (getPhase() == 2 && this.getTarget() != null) {
                if (skillCooldown > 0) {
                    skillCooldown--;
                } else if (this.random.nextInt(100) == 0) {
                    castSkill(level);
                }
            }
            return;
        }
        int t = getStateTick();
        this.setTarget(null);
        this.getNavigation().stop();

        switch (state) {
            case ST_P1_DEATH:
                if (t == 0) {
                    level.playSound(null, this.blockPosition(), SoundEvents.ENDER_DRAGON_GROWL, SoundSource.HOSTILE, 8.0F, 0.5F);
                }
                if (t == 88) {
                    level.playSound(null, this.blockPosition(), SoundEvents.GENERIC_EXPLODE, SoundSource.HOSTILE, 6.0F, 0.4F);
                }
                if (t == 170) {
                    level.playSound(null, this.blockPosition(), SoundEvents.WITHER_SPAWN, SoundSource.HOSTILE, 6.0F, 0.6F);
                }
                if (t >= P1_FLIP_AT) {
                    flipToPhase2(level);
                    return;
                }
                break;
            case ST_P2_AWAKEN:
                if (t >= P2_AWAKEN_LEN) {
                    setState(ST_NORMAL);
                    setStateTick(0);
                    return;
                }
                break;
            case ST_WORLD_END:
                if (t == 0) {
                    level.playSound(null, this.blockPosition(), SoundEvents.ENDER_DRAGON_GROWL, SoundSource.HOSTILE, 8.0F, 0.35F);
                }
                if (t == 80) {
                    level.playSound(null, this.blockPosition(), SoundEvents.WARDEN_HEARTBEAT, SoundSource.HOSTILE, 8.0F, 0.6F);
                }
                if (t == WORLD_END_BLAST_AT) {
                    worldEndBlast(level);
                }
                if (t == WORLD_END_LEN - 5) {
                    restoreDifficulty(level.getServer());
                }
                if (t >= WORLD_END_LEN) {
                    setState(ST_NORMAL);
                    setStateTick(0);
                    eraseCooldown = 600;
                    return;
                }
                break;
            case ST_FINAL:
                if (t == 0) {
                    level.playSound(null, this.blockPosition(), SoundEvents.WITHER_DEATH, SoundSource.HOSTILE, 8.0F, 0.5F);
                }
                if (t == 70) {
                    level.playSound(null, this.blockPosition(), SoundEvents.ENDER_DRAGON_DEATH, SoundSource.HOSTILE, 8.0F, 0.4F);
                }
                if (t == 220) {
                    level.playSound(null, this.blockPosition(), SoundEvents.WARDEN_ROAR, SoundSource.HOSTILE, 8.0F, 0.4F);
                }
                if (t >= FINAL_LEN) {
                    finish(level);
                    return;
                }
                break;
            default:
                break;
        }
        setStateTick(t + 1);
    }

    private void castSkill(ServerLevel level) {
        LivingEntity target = this.getTarget();
        if (target == null) {
            return;
        }
        SkillEntity skill;
        if (this.random.nextBoolean()) {
            skill = ModEntities.HEAVENLY_DRAGON.get().create(level);
        } else {
            skill = ModEntities.BLACK_HOLE.get().create(level);
        }
        if (skill == null) {
            return;
        }
        skill.setPos(target.getX(), target.getY(), target.getZ());
        level.addFreshEntity(skill);
        skillCooldown = 900;
    }

    private void flipToPhase2(ServerLevel level) {
        this.entityData.set(DATA_PHASE, 2);
        this.realHealth = p2MaxHealth();
        applyPhaseAttributes();
        syncHealthFraction();
        this.refreshDimensions();
        beginState(ST_P2_AWAKEN);
        level.playSound(null, this.blockPosition(), SoundEvents.ENDER_DRAGON_GROWL, SoundSource.HOSTILE, 10.0F, 0.3F);
    }

    private void worldEndBlast(ServerLevel level) {
        MinecraftServer server = level.getServer();
        if (savedDifficulty < 0) {
            savedDifficulty = server.getWorldData().getDifficulty().getId();
        }
        server.setDifficulty(Difficulty.PEACEFUL, true);
        level.playSound(null, this.blockPosition(), SoundEvents.GENERIC_EXPLODE, SoundSource.HOSTILE, 12.0F, 0.3F);
        boolean killPlayers;
        try {
            killPlayers = SovereignConfig.WORLD_END_KILLS_PLAYERS.get();
        } catch (Throwable t) {
            killPlayers = true;
        }
        TickQueue.eraseEverything(server, killPlayers);
    }

    private void restoreDifficulty(MinecraftServer server) {
        if (savedDifficulty >= 0 && server != null) {
            server.setDifficulty(Difficulty.byId(savedDifficulty), true);
        }
        savedDifficulty = -1;
    }

    private void finish(ServerLevel level) {
        allowRemoval = true;
        bossEvent.removeAllPlayers();
        ExperienceOrb.award(level, this.position(), 12000);
        this.dropAllDeathLoot(this.damageSources().genericKill());
        this.gameEvent(GameEvent.ENTITY_DIE);
        this.remove(Entity.RemovalReason.KILLED);
    }

    private void applyPhaseAttributes() {
        boolean p2 = getPhase() == 2;
        AttributeInstance dmg = this.getAttribute(Attributes.ATTACK_DAMAGE);
        if (dmg != null) {
            dmg.setBaseValue(p2 ? 150.0D : 45.0D);
        }
        AttributeInstance speed = this.getAttribute(Attributes.MOVEMENT_SPEED);
        if (speed != null) {
            speed.setBaseValue(p2 ? 0.38D : 0.30D);
        }
    }

    private void updateBossBar() {
        bossEvent.setProgress(getHealthFraction());
        if (getPhase() == 2) {
            bossEvent.setName(NAME_P2);
            bossEvent.setColor((this.tickCount / 3) % 2 == 0
                    ? BossEvent.BossBarColor.WHITE : BossEvent.BossBarColor.PURPLE);
            bossEvent.setDarkenScreen(true);
        } else {
            bossEvent.setName(NAME_P1);
            bossEvent.setColor(BossEvent.BossBarColor.WHITE);
        }
    }

    @Override
    public void startSeenByPlayer(ServerPlayer player) {
        super.startSeenByPlayer(player);
        bossEvent.addPlayer(player);
    }

    @Override
    public void stopSeenByPlayer(ServerPlayer player) {
        super.stopSeenByPlayer(player);
        bossEvent.removePlayer(player);
    }

    // ------------------------------------------------------------------ NBT

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("SovPhase", getPhase());
        tag.putInt("SovState", getState());
        tag.putInt("SovStateTick", getStateTick());
        tag.putDouble("SovHealth", realHealth);
        tag.putInt("SovSavedDifficulty", savedDifficulty);
        tag.putInt("SovEraseCooldown", eraseCooldown);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains("SovPhase")) {
            this.entityData.set(DATA_PHASE, Mth.clamp(tag.getInt("SovPhase"), 1, 2));
        }
        if (tag.contains("SovState")) {
            setState(tag.getInt("SovState"));
            setStateTick(tag.getInt("SovStateTick"));
        }
        this.realHealth = tag.contains("SovHealth") ? tag.getDouble("SovHealth") : p2MaxHealth();
        if (tag.contains("SovSavedDifficulty")) {
            this.savedDifficulty = tag.getInt("SovSavedDifficulty");
        }
        this.eraseCooldown = tag.getInt("SovEraseCooldown");
        applyPhaseAttributes();
        syncHealthFraction();
        this.refreshDimensions();
    }
}
