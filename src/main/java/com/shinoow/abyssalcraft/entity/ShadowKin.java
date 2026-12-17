// SPDX-License-Identifier: LGPL-3.0-only
package com.shinoow.abyssalcraft.entity;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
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
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Adaptation of the original Shadow Monster, Shadow Beast and Shadow Ghoul. */
public final class ShadowKin extends Monster {
    enum Kind { MONSTER, BEAST, GHOUL }
    private final Kind kind;
    private int breathDelay = 65;
    private int inhale;
    private Vec3 breathDirection;

    ShadowKin(EntityType<? extends ShadowKin> type, Level level, Kind kind) {
        super(type, level);
        this.kind = kind;
        this.xpReward = kind == Kind.BEAST ? 15 : 8;
    }

    static AttributeSupplier.Builder attributes(Kind kind) {
        return Monster.createMonsterAttributes()
                .add(Attributes.FOLLOW_RANGE, 42.0)
                .add(Attributes.KNOCKBACK_RESISTANCE, kind == Kind.BEAST ? 0.3 : 0.2)
                .add(Attributes.MAX_HEALTH, kind == Kind.BEAST ? 60.0 : kind == Kind.MONSTER ? 40.0 : 35.0)
                .add(Attributes.ATTACK_DAMAGE, kind == Kind.BEAST ? 10.0 : kind == Kind.MONSTER ? 8.0 : 6.0)
                .add(Attributes.MOVEMENT_SPEED, kind == Kind.GHOUL ? 0.30 : 0.27);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.02, true) {
            @Override public boolean canUse() { return inhale == 0 && super.canUse(); }
            @Override public boolean canContinueToUse() { return inhale == 0 && super.canContinueToUse(); }
        });
        goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.8));
        goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 8.0F));
        goalSelector.addGoal(7, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new HurtByTargetGoal(this).setAlertOthers());
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    @Override
    public boolean canBeAffected(MobEffectInstance effect) {
        return !effect.is(MobEffects.POISON) && super.canBeAffected(effect);
    }

    @Override
    public boolean doHurtTarget(Entity entity) {
        if (!super.doHurtTarget(entity)) return false;
        if (!level().isClientSide && kind == Kind.GHOUL && entity instanceof LivingEntity living) {
            living.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 60), this);
        }
        return true;
    }

    @Override
    protected SoundEvent getAmbientSound() { return SoundEvents.ENDERMAN_AMBIENT; }
    @Override
    protected SoundEvent getHurtSound(DamageSource source) { return SoundEvents.ENDERMAN_HURT; }
    @Override
    protected SoundEvent getDeathSound() { return SoundEvents.ENDERMAN_DEATH; }

    @Override
    public void aiStep() {
        super.aiStep();
        if (!(level() instanceof ServerLevel server) || !isAlive() || isNoAi()) return;
        if (tickCount % 8 == 0) {
            server.sendParticles(ParticleTypes.SMOKE, getX(), getY() + getBbHeight() * .65, getZ(), 2, .28, .4, .28, .005);
        }
        if (kind != Kind.BEAST) return;
        if (inhale > 0) {
            getNavigation().stop();
            if (inhale % 3 == 0) ShadowFlame.tell(server, getEyePosition(), breathDirection, 7.0);
            if (--inhale == 0) {
                ShadowFlame.burst(server, this, getEyePosition(), breathDirection, 7.0, 5.0F, 55);
                breathDelay = 110;
                breathDirection = null;
            }
        } else if (breathDelay > 0) {
            breathDelay--;
        } else if (getTarget() instanceof Player p && distanceToSqr(p) <= 49.0 && hasLineOfSight(p)) {
            breathDirection = ShadowFlame.aim(this, p);
            inhale = 24;
            playSound(SoundEvents.BLAZE_AMBIENT, .65F, .72F);
        }
    }
}
