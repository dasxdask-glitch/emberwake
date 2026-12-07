package com.emberwake;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.*;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Blaze;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.SmallFireball;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * Ember Tyrant - a 3-phase boss.
 *  Phase 1 (100-50%): melee + Shockwave Slam (telegraphed)
 *  Phase 2 (50-25%):  + Flame Barrage + Infernal Leap
 *  Phase 3 (<25%):    enraged: faster, shorter cooldowns, summons Blazes
 * Damage per hit is capped so the fight can't be cheesed with burst damage.
 */
public class EmberTyrant extends Monster {
    public enum Ability { NONE, SLAM, BARRAGE, LEAP }

    private static final EntityDataAccessor<Integer> DATA_ABILITY =
            SynchedEntityData.defineId(EmberTyrant.class, EntityDataSerializers.INT);

    private final ServerBossEvent bossEvent = new ServerBossEvent(
            this.getDisplayName(), BossEvent.BossBarColor.RED, BossEvent.BossBarOverlay.NOTCHED_10);

    private final Set<UUID> hitSet = new HashSet<>();
    private int abilityTick = 0;
    private int cooldown = 60;
    private int introTicks = 80;
    private int phase = 1;
    private boolean leapAirborne = false;

    public EmberTyrant(EntityType<? extends Monster> type, Level level) {
        super(type, level);
        this.xpReward = 500;
        this.setPersistenceRequired();
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 300.0)
                .add(Attributes.MOVEMENT_SPEED, 0.27)
                .add(Attributes.ATTACK_DAMAGE, 14.0)
                .add(Attributes.ATTACK_KNOCKBACK, 1.5)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1.0)
                .add(Attributes.ARMOR, 10.0)
                .add(Attributes.FOLLOW_RANGE, 48.0);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_ABILITY, 0);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(1, new MeleeAttackGoal(this, 1.1, true) {
            @Override public boolean canUse() { return getAbility() == Ability.NONE && introTicks <= 0 && super.canUse(); }
            @Override public boolean canContinueToUse() { return getAbility() == Ability.NONE && super.canContinueToUse(); }
        });
        this.goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.7));
        this.goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 16f));
        this.goalSelector.addGoal(7, new RandomLookAroundGoal(this));
        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    public Ability getAbility() { return Ability.values()[this.entityData.get(DATA_ABILITY)]; }
    private void setAbility(Ability a) {
        this.entityData.set(DATA_ABILITY, a.ordinal());
        this.setAggressive(a != Ability.NONE); // raises the arms on the model = visible telegraph
    }

    // ---------------------------------------------------------------- boss bar
    @Override public void setCustomName(Component name) { super.setCustomName(name); bossEvent.setName(getDisplayName()); }
    @Override public void startSeenByPlayer(ServerPlayer p) { super.startSeenByPlayer(p); bossEvent.addPlayer(p); }
    @Override public void stopSeenByPlayer(ServerPlayer p) { super.stopSeenByPlayer(p); bossEvent.removePlayer(p); }
    @Override public boolean removeWhenFarAway(double d) { return false; }

    // ---------------------------------------------------------------- damage
    @Override
    public boolean hurt(DamageSource src, float amount) {
        if (introTicks > 0 && !src.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return false;
        return super.hurt(src, Math.min(amount, 25f)); // damage cap
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        bossEvent.setProgress(getHealth() / getMaxHealth());

        if (introTicks > 0) {
            introTicks--;
            getNavigation().stop();
            ((ServerLevel) level()).sendParticles(ParticleTypes.LAVA, getX(), getY() + 0.2, getZ(), 3, 1.0, 0.1, 1.0, 0.1);
            if (introTicks == 0) playSound(SoundEvents.ENDER_DRAGON_GROWL, 3f, 0.5f);
            return;
        }

        updatePhase();
        tickAbilities();
    }

    private void updatePhase() {
        float r = getHealth() / getMaxHealth();
        int newPhase = r > 0.5f ? 1 : (r > 0.25f ? 2 : 3);
        if (newPhase > phase) {
            phase = newPhase;
            onPhaseChange();
        }
        double speed = phase == 3 ? 0.35 : 0.27;
        getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(speed);
    }

    private void onPhaseChange() {
        ServerLevel sl = (ServerLevel) level();
        sl.playSound(null, blockPosition(), SoundEvents.ENDER_DRAGON_GROWL, SoundSource.HOSTILE, 4f, 0.6f);
        sl.sendParticles(ParticleTypes.EXPLOSION_EMITTER, getX(), getY() + 1, getZ(), 1, 0, 0, 0, 0);
        bossEvent.setColor(phase == 3 ? BossEvent.BossBarColor.PURPLE : BossEvent.BossBarColor.YELLOW);
        setAbility(Ability.NONE);
        cooldown = 40;
        if (phase == 3) {
            for (int i = 0; i < 2; i++) {
                Blaze b = EntityType.BLAZE.create(level());
                if (b == null) continue;
                b.moveTo(getX() + (random.nextDouble() - 0.5) * 6, getY() + 1, getZ() + (random.nextDouble() - 0.5) * 6);
                b.setTarget(getTarget());
                level().addFreshEntity(b);
            }
        }
    }

    // ---------------------------------------------------------------- abilities
    private void tickAbilities() {
        LivingEntity target = getTarget();
        Ability a = getAbility();

        if (a == Ability.NONE) {
            if (target == null || !target.isAlive()) return;
            if (--cooldown > 0) return;
            chooseAbility(target);
            return;
        }

        abilityTick++;
        switch (a) {
            case SLAM -> tickSlam(target);
            case BARRAGE -> tickBarrage(target);
            case LEAP -> tickLeap(target);
            default -> {}
        }
    }

    private void chooseAbility(LivingEntity t) {
        double d = distanceTo(t);
        java.util.List<Ability> pool = new java.util.ArrayList<>();
        if (d < 8) pool.add(Ability.SLAM);
        if (phase >= 2 && d > 5) pool.add(Ability.BARRAGE);
        if (phase >= 2 && d > 7 && d < 22) pool.add(Ability.LEAP);
        if (pool.isEmpty()) { cooldown = 20; return; }

        Ability pick = pool.get(random.nextInt(pool.size()));
        setAbility(pick);
        abilityTick = 0;
        hitSet.clear();
        leapAirborne = false;
    }

    private void endAbility() {
        setAbility(Ability.NONE);
        abilityTick = 0;
        cooldown = phase == 3 ? 30 : (phase == 2 ? 50 : 70);
    }

    private void freezeAndFace(LivingEntity t) {
        getNavigation().stop();
        setDeltaMovement(0, getDeltaMovement().y, 0);
        if (t != null) getLookControl().setLookAt(t, 40f, 40f);
    }

    private static final int SLAM_WINDUP = 28;
    private void tickSlam(LivingEntity t) {
        ServerLevel sl = (ServerLevel) level();
        if (abilityTick < SLAM_WINDUP) {
            freezeAndFace(t);
            // telegraph: shrinking ring of flames
            double r = 8.0 * (1.0 - (double) abilityTick / SLAM_WINDUP) + 1.5;
            for (int i = 0; i < 16; i++) {
                double ang = i * Math.PI / 8;
                sl.sendParticles(ParticleTypes.SMALL_FLAME, getX() + Math.cos(ang) * r, getY() + 0.1,
                        getZ() + Math.sin(ang) * r, 1, 0, 0.05, 0, 0.01);
            }
            if (abilityTick == 1) playSound(SoundEvents.WITHER_AMBIENT, 2f, 0.5f);
            return;
        }
        int t2 = abilityTick - SLAM_WINDUP;
        if (t2 == 0) playSound(SoundEvents.ANVIL_LAND, 3f, 0.4f);
        double radius = t2 * 0.65;
        for (int i = 0; i < 32; i++) {
            double ang = i * Math.PI / 16;
            double x = getX() + Math.cos(ang) * radius, z = getZ() + Math.sin(ang) * radius;
            sl.sendParticles(ParticleTypes.FLAME, x, getY() + 0.1, z, 1, 0.1, 0.2, 0.1, 0.03);
            sl.sendParticles(ParticleTypes.LARGE_SMOKE, x, getY() + 0.2, z, 1, 0.1, 0.1, 0.1, 0.01);
        }
        float dmg = phase == 3 ? 22f : 16f;
        for (LivingEntity e : level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(11, 3, 11),
                e -> e != this && e.isAlive() && !(e instanceof Enemy))) {
            double dist = Math.sqrt(distanceToSqr(e.getX(), getY(), e.getZ()));
            if (Math.abs(dist - radius) < 1.7 && e.getY() - getY() < 1.5 && hitSet.add(e.getUUID())) {
                e.hurt(damageSources().mobAttack(this), dmg);
                e.knockback(1.6, getX() - e.getX(), getZ() - e.getZ());
                e.igniteForSeconds(4);
                e.hurtMarked = true;
            }
        }
        if (t2 >= 16) endAbility();
    }

    private void tickBarrage(LivingEntity t) {
        freezeAndFace(t);
        if (t == null) { endAbility(); return; }
        ServerLevel sl = (ServerLevel) level();
        if (abilityTick < 20) {
            sl.sendParticles(ParticleTypes.FLAME, getX(), getY() + 3.2, getZ(), 4, 0.5, 0.3, 0.5, 0.02);
            if (abilityTick == 1) playSound(SoundEvents.BLAZE_AMBIENT, 2f, 0.5f);
            return;
        }
        int interval = phase == 3 ? 3 : 5;
        if (abilityTick % interval == 0) {
            Vec3 from = new Vec3(getX(), getEyeY() - 0.3, getZ());
            Vec3 dir = t.getEyePosition().subtract(from).normalize();
            dir = dir.add((random.nextDouble() - 0.5) * 0.25, (random.nextDouble() - 0.5) * 0.12,
                    (random.nextDouble() - 0.5) * 0.25);
            SmallFireball fb = new SmallFireball(level(), this, dir.scale(1.2));
            fb.setPos(from.x + dir.x, from.y, from.z + dir.z);
            level().addFreshEntity(fb);
            playSound(SoundEvents.BLAZE_SHOOT, 1.5f, 0.7f);
        }
        if (abilityTick >= 55) endAbility();
    }

    private void tickLeap(LivingEntity t) {
        ServerLevel sl = (ServerLevel) level();
        if (abilityTick < 16) {
            freezeAndFace(t);
            sl.sendParticles(ParticleTypes.LAVA, getX(), getY() + 0.2, getZ(), 2, 0.8, 0.1, 0.8, 0.1);
            if (abilityTick == 1) playSound(SoundEvents.RAVAGER_ROAR, 2f, 0.6f);
            return;
        }
        if (abilityTick == 16) {
            if (t == null) { endAbility(); return; }
            Vec3 flat = new Vec3(t.getX() - getX(), 0, t.getZ() - getZ());
            double len = Math.max(flat.length(), 0.001);
            double power = Math.min(1.6, 0.18 + len * 0.075);
            Vec3 v = flat.scale(power / len);
            setDeltaMovement(v.x, 1.0, v.z);
            leapAirborne = true;
            hasImpulse = true;
            return;
        }
        sl.sendParticles(ParticleTypes.FLAME, getX(), getY() + 0.3, getZ(), 6, 0.4, 0.2, 0.4, 0.02);
        if (leapAirborne && abilityTick > 20 && onGround()) {
            playSound(SoundEvents.DRAGON_FIREBALL_EXPLODE, 3f, 0.5f);
            sl.sendParticles(ParticleTypes.EXPLOSION, getX(), getY() + 0.5, getZ(), 6, 2, 0.3, 2, 0);
            for (LivingEntity e : level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(5, 2, 5),
                    e -> e != this && e.isAlive() && !(e instanceof Enemy))) {
                e.hurt(damageSources().mobAttack(this), phase == 3 ? 20f : 14f);
                e.knockback(1.4, getX() - e.getX(), getZ() - e.getZ());
                e.igniteForSeconds(5);
                e.hurtMarked = true;
            }
            endAbility();
        } else if (abilityTick > 90) {
            endAbility();
        }
    }

    // ---------------------------------------------------------------- ambience
    @Override
    public void aiStep() {
        super.aiStep();
        if (level().isClientSide && random.nextInt(2) == 0) {
            level().addParticle(ParticleTypes.FLAME, getRandomX(0.7), getRandomY(), getRandomZ(0.7), 0, 0.03, 0);
            if (random.nextInt(4) == 0)
                level().addParticle(ParticleTypes.LARGE_SMOKE, getRandomX(0.7), getRandomY(), getRandomZ(0.7), 0, 0.05, 0);
        }
    }

    @Override protected SoundEvent getAmbientSound() { return SoundEvents.WITHER_AMBIENT; }
    @Override protected SoundEvent getHurtSound(DamageSource s) { return SoundEvents.WITHER_SKELETON_HURT; }
    @Override protected SoundEvent getDeathSound() { return SoundEvents.WITHER_DEATH; }
    @Override public boolean isPushedByFluid() { return false; }
}
