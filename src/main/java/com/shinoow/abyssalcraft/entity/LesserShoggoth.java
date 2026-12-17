package com.shinoow.abyssalcraft.entity;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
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

public final class LesserShoggoth extends Monster {
    private static final int WINDUP_TICKS = 20;
    private static final double ACID_RADIUS = 1.55;
    private Vec3 acidTarget;
    private int acidRelease;
    private int acidCooldown;

    public LesserShoggoth(EntityType<? extends LesserShoggoth> type, Level level) {
        super(type, level);
        xpReward = 12;
    }

    static AttributeSupplier.Builder attributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 25.0)
                .add(Attributes.MOVEMENT_SPEED, 0.24)
                .add(Attributes.ATTACK_DAMAGE, 6.0)
                .add(Attributes.FOLLOW_RANGE, 24.0)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.35);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.06, true));
        goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(this, 0.85));
        goalSelector.addGoal(8, new LookAtPlayerGoal(this, Player.class, 8.0F));
        goalSelector.addGoal(9, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new HurtByTargetGoal(this));
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    @Override
    public boolean doHurtTarget(Entity target) {
        boolean damaged = super.doHurtTarget(target);
        if (damaged && target instanceof LivingEntity living && !level().isClientSide) {
            living.addEffect(new MobEffectInstance(MobEffects.POISON, 60), this);
        }
        return damaged;
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (!(level() instanceof ServerLevel server) || !isAlive() || isNoAi()) {
            return;
        }
        if (acidCooldown > 0) {
            --acidCooldown;
        }
        if (acidTarget != null) {
            if (--acidRelease <= 0) {
                burst(server, acidTarget);
                acidTarget = null;
                return;
            }
            if (acidRelease % 4 == 0) {
                ring(server, acidTarget);
            }
            return;
        }
        LivingEntity victim = getTarget();
        if (acidCooldown == 0 && victim != null && victim.isAlive()
                && distanceToSqr(victim) >= 9.0 && distanceToSqr(victim) <= 81.0
                && getSensing().hasLineOfSight(victim)) {
            acidTarget = victim.position();
            acidRelease = WINDUP_TICKS;
            acidCooldown = 100;
            ring(server, acidTarget);
            playSound(SoundEvents.SLIME_SQUISH, 0.8F, 0.65F);
        }
    }

    private static void ring(ServerLevel level, Vec3 point) {
        for (int step = 0; step < 12; ++step) {
            double theta = 2.0 * Math.PI * step / 12;
            level.sendParticles(ParticleTypes.HAPPY_VILLAGER,
                    point.x + Math.cos(theta) * ACID_RADIUS, point.y + 0.16,
                    point.z + Math.sin(theta) * ACID_RADIUS, 1, 0, 0, 0, 0);
        }
    }

    private void burst(ServerLevel level, Vec3 point) {
        level.sendParticles(ParticleTypes.ITEM_SLIME, point.x, point.y + 0.3, point.z,
                24, 0.54, 0.28, 0.54, 0.13);
        playSound(SoundEvents.SLIME_ATTACK, 0.9F, 0.55F);
        for (Player player : level.players()) {
            if (!player.isSpectator() && !player.isCreative() && player.distanceToSqr(point) < ACID_RADIUS * ACID_RADIUS
                    && getSensing().hasLineOfSight(player)) {
                if (player.hurt(damageSources().mobAttack(this), 4.0F)) {
                    player.addEffect(new MobEffectInstance(MobEffects.POISON, 80), this);
                }
            }
        }
    }
}
