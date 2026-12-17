// SPDX-License-Identifier: LGPL-3.0-only
package com.shinoow.abyssalcraft.entity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Adapted from Shinoow's LGPL-3.0 EntitySacthoth for the modern entity API. */
public final class Sacthoth extends Monster {
    private static final EntityDataAccessor<Integer> STANCE =
            SynchedEntityData.defineId(Sacthoth.class, EntityDataSerializers.INT);
    private static final double FLAME_RANGE = 10.0;
    private static final double BLIND_RANGE = 30.0;

    private final ServerBossEvent bar = new ServerBossEvent(
            getDisplayName(), BossEvent.BossBarColor.BLUE, BossEvent.BossBarOverlay.PROGRESS);
    private State state = State.HUNT;
    private int stateTicks;
    private int cooldown = 65;
    private Vec3 flameDirection = Vec3.ZERO;

    public Sacthoth(EntityType<? extends Sacthoth> type, Level level) {
        super(type, level);
        setPersistenceRequired();
        xpReward = 500;
    }

    static AttributeSupplier.Builder attributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 300.0)
                .add(Attributes.ARMOR, 20.0)
                .add(Attributes.ATTACK_DAMAGE, 15.0)
                .add(Attributes.KNOCKBACK_RESISTANCE, .4)
                .add(Attributes.MOVEMENT_SPEED, .32)
                .add(Attributes.FOLLOW_RANGE, 40.0);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(STANCE, State.HUNT.ordinal());
    }

    public boolean isBreathing() {
        return entityData.get(STANCE) == State.WINDUP.ordinal() || entityData.get(STANCE) == State.FLAME.ordinal();
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.12, true) {
            @Override
            public boolean canUse() {
                return state == State.HUNT && super.canUse();
            }
            @Override
            public boolean canContinueToUse() {
                return state == State.HUNT && super.canContinueToUse();
            }
        });
        goalSelector.addGoal(4, new LookAtPlayerGoal(this, Player.class, 14.0F));
        goalSelector.addGoal(5, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new HurtByTargetGoal(this));
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.WITHER_AMBIENT;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.WITHER_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.WITHER_DEATH;
    }

    @Override
    public boolean canBeAffected(MobEffectInstance effect) {
        return false;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            return super.hurt(source, amount);
        }
        if (source.is(DamageTypeTags.IS_PROJECTILE) || source.is(DamageTypeTags.IS_EXPLOSION)) {
            return false;
        }
        if (source.is(net.minecraft.world.damagesource.DamageTypes.IN_WALL) && level() instanceof ServerLevel server
                && tryShadowStep(server, position(), 4)) return false;
        return super.hurt(source, Math.min(30.0F, amount));
    }

    @Override
    public boolean doHurtTarget(Entity target) {
        boolean hit = super.doHurtTarget(target);
        if (hit && target instanceof LivingEntity living) {
            living.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 100, 0), this);
        }
        return hit;
    }

    @Override
    public void startSeenByPlayer(ServerPlayer player) {
        super.startSeenByPlayer(player);
        bar.addPlayer(player);
    }

    @Override
    public void stopSeenByPlayer(ServerPlayer player) {
        super.stopSeenByPlayer(player);
        bar.removePlayer(player);
    }

    @Override
    public void die(DamageSource source) {
        boolean aliveBefore = !isDeadOrDying() || getHealth() <= 0.0F && deathTime == 0;
        super.die(source);
        bar.removeAllPlayers();
        if (aliveBefore && !isNoAi() && !deathSummonsReleased && level() instanceof ServerLevel server) {
            deathSummonsReleased = true;
            releaseShadows(server);
        }
    }

    private boolean deathSummonsReleased;

    @Override
    public void aiStep() {
        super.aiStep();
        if (!(level() instanceof ServerLevel server) || !isAlive()) return;
        updateBar();
        if (isNoAi()) {
            switchState(State.HUNT, 0);
            return;
        }
        if (cooldown > 0) cooldown--;
        LivingEntity target = getTarget();
        if (tickCount % 60 == 0) spreadDarkness(server);

        if (state == State.HUNT) {
            if (target == null || !target.isAlive()) return;
            double distance = distanceToSqr(target);
            boolean sight = getSensing().hasLineOfSight(target);
            if (tickCount % 85 == 0 && distance < 38 * 38 && (distance > 16 * 16 || (!sight && distance > 7 * 7))) {
                tryShadowStep(server, target.position(), 5);
                return;
            }
            if (cooldown == 0 && distance <= FLAME_RANGE * FLAME_RANGE && sight) {
                flameDirection = ShadowFlame.aim(this, target);
                switchState(State.WINDUP, 26);
                ShadowFlame.tell(server, getEyePosition(), flameDirection, FLAME_RANGE);
                playSound(SoundEvents.WITHER_AMBIENT, .85F, .64F);
            }
            return;
        }
        navigation.stop();
        getMoveControl().setWantedPosition(getX(), getY(), getZ(), 0.0);
        if (isBreathing()) {
            Vec3 lookPoint = getEyePosition().add(flameDirection.scale(8));
            getLookControl().setLookAt(lookPoint.x, lookPoint.y, lookPoint.z, 65.0F, 65.0F);
        }

        // Lock aim during the warning so a sidestep or a solid block is a real counter.
        if (state == State.WINDUP && stateTicks % 6 == 0) {
            ShadowFlame.tell(server, getEyePosition(), flameDirection, FLAME_RANGE);
        } else if (state == State.FLAME && stateTicks % 9 == 0) {
            ShadowFlame.burst(server, this, getEyePosition(), flameDirection, FLAME_RANGE, 9.0F, 105);
        }
        if (--stateTicks > 0) return;
        switch (state) {
            case WINDUP -> switchState(State.FLAME, 36);
            case FLAME -> switchState(State.RECOVER, 24);
            case RECOVER -> {
                cooldown = getHealth() < getMaxHealth() * .5F ? 35 : 55;
                switchState(State.HUNT, 0);
            }
            default -> { }
        }
    }

    private void updateBar() {
        float hp = getHealth() / getMaxHealth();
        bar.setName(getDisplayName());
        bar.setProgress(hp);
        bar.setColor(hp > .75F ? BossEvent.BossBarColor.BLUE : hp > .5F ? BossEvent.BossBarColor.GREEN
                : hp > .25F ? BossEvent.BossBarColor.YELLOW : BossEvent.BossBarColor.RED);
    }

    private void spreadDarkness(ServerLevel server) {
        if (getTarget() == null) return;
        for (ServerPlayer player : server.players()) {
            if (player.isAlive() && !player.isCreative() && !player.isSpectator()
                    && distanceToSqr(player) <= BLIND_RANGE * BLIND_RANGE) {
                player.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 78, 0, true, false), this);
            }
        }
    }

    private boolean tryShadowStep(ServerLevel server, Vec3 anchor, int radius) {
        for (int attempt = 0; attempt < 8; attempt++) {
            double theta = random.nextDouble() * Math.TAU;
            double length = Math.max(2.4, radius + random.nextDouble() * 4.0 - 2.0);
            Vec3 start = position();
            double x = anchor.x + Math.cos(theta) * length;
            double z = anchor.z + Math.sin(theta) * length;
            if (!server.hasChunkAt(BlockPos.containing(x, anchor.y, z))) continue;
            if (randomTeleport(x, anchor.y + 2.0, z, true)) {
                server.sendParticles(ParticleTypes.LARGE_SMOKE, start.x, start.y + 1, start.z, 16, .6, .9, .6, .02);
                playSound(SoundEvents.ENDERMAN_TELEPORT, .85F, .72F);
                return true;
            }
        }
        return false;
    }

    private void releaseShadows(ServerLevel server) {
        for (int index = 0; index < 3; index++) {
            ShadowKin shadow = (index == 2 ? DarkRealmContent.SHADOW_BEAST.get() : DarkRealmContent.SHADOW_MONSTER.get())
                    .create(server);
            if (shadow == null) continue;
            double angle = index * Math.TAU / 3.0;
            shadow.moveTo(getX() + Math.cos(angle) * 2.6, getY(), getZ() + Math.sin(angle) * 2.6,
                    getYRot(), 0.0F);
            if (server.noCollision(shadow) && !server.containsAnyLiquid(shadow.getBoundingBox())
                    && !server.isEmptyBlock(shadow.blockPosition().below())) {
                server.addFreshEntity(shadow);
            }
        }
    }

    private void switchState(State next, int duration) {
        state = next;
        stateTicks = duration;
        entityData.set(STANCE, next.ordinal());
    }

    private enum State { HUNT, WINDUP, FLAME, RECOVER }
}
