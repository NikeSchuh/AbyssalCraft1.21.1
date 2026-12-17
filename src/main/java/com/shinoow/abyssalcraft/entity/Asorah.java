package com.shinoow.abyssalcraft.entity;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.BossEvent;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.monster.Phantom;
import net.minecraft.world.entity.projectile.DragonFireball;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** First Asorah encounter: flying sweep, warned breath and a single escort phase. */
public final class Asorah extends Phantom {
    private static final float ENRAGE_FRACTION = 0.5F;
    private final ServerBossEvent bar = new ServerBossEvent(
            getDisplayName(), BossEvent.BossBarColor.BLUE, BossEvent.BossBarOverlay.PROGRESS);
    private int breathCooldown = 70;
    private int breathWindup;
    private int drainCooldown = 120;
    private boolean calledEscorts;

    public Asorah(EntityType<? extends Asorah> type, Level level) {
        super(type, level);
        xpReward = 175;
        setPersistenceRequired();
    }

    static AttributeSupplier.Builder attributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 220.0)
                .add(Attributes.ATTACK_DAMAGE, 14.0)
                .add(Attributes.ARMOR, 8.0)
                .add(Attributes.FLYING_SPEED, 0.24)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1.0)
                .add(Attributes.FOLLOW_RANGE, 56.0);
    }

    @Override
    protected boolean isSunBurnTick() {
        return false;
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
    public void aiStep() {
        super.aiStep();
        if (!(level() instanceof ServerLevel server)) {
            return;
        }
        bar.setName(getDisplayName());
        bar.setProgress(getHealth() / getMaxHealth());
        if (!isAlive() || isNoAi()) {
            return;
        }
        boolean enraged = getHealth() <= getMaxHealth() * ENRAGE_FRACTION;
        LivingEntity victim = getTarget();
        if (enraged && !calledEscorts && victim != null && victim.isAlive()) {
            calledEscorts = true;
            callEscorts(server, victim);
        }
        if (enraged && getHealth() < getMaxHealth() && --drainCooldown <= 0) {
            drainCooldown = 120;
            drainEscort(server);
        }
        if (victim == null || !victim.isAlive() || distanceToSqr(victim) > 1024.0
                || !getSensing().hasLineOfSight(victim)) {
            breathWindup = 0; // Cover interrupts the wind-up.
            return;
        }
        if (breathWindup > 0) {
            --breathWindup;
            if (breathWindup == 0) {
                breathe(server, victim);
                breathCooldown = enraged ? 55 : 90;
            } else if (breathWindup % 4 == 0) {
                server.sendParticles(ParticleTypes.DRAGON_BREATH, getX(), getEyeY(), getZ(),
                        9, 0.7, 0.18, 0.7, 0.02);
            }
        } else if (--breathCooldown <= 0) {
            breathWindup = 24;
            playSound(SoundEvents.ENDER_DRAGON_GROWL, 1.3F, 0.85F);
        }
    }

    private void breathe(ServerLevel level, LivingEntity victim) {
        Vec3 mouth = new Vec3(getX(), getEyeY(), getZ());
        Vec3 delta = victim.getEyePosition().subtract(mouth);
        if (delta.lengthSqr() < 0.01) {
            return;
        }
        Vec3 direction = delta.normalize();
        Vec3 start = mouth.add(direction.scale(1.65));
        DragonFireball fireball = new DragonFireball(level, this, direction);
        fireball.setPos(start.x, start.y, start.z);
        level.addFreshEntity(fireball);
        playSound(SoundEvents.ENDER_DRAGON_SHOOT, 1.2F, 0.9F);
    }

    private void callEscorts(ServerLevel level, LivingEntity victim) {
        for (int i = 0; i < 2; i++) {
            DragonMinion minion = MobContent.DRAGON_MINION.get().create(level);
            if (minion == null) {
                continue;
            }
            double offset = i == 0 ? 2.2 : -2.2;
            minion.moveTo(getX() + offset, getY(), getZ(), getYRot(), 0.0F);
            if (level.noCollision(minion)) {
                minion.setTarget(victim);
                level.addFreshEntity(minion);
            }
        }
        level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, getX(), getY(), getZ(),
                32, 1.2, 0.5, 1.2, 0.03);
    }

    private void drainEscort(ServerLevel level) {
        DragonMinion nearest = null;
        double distance = 144.0;
        for (DragonMinion minion : level.getEntitiesOfClass(DragonMinion.class, getBoundingBox().inflate(12))) {
            double candidate = distanceToSqr(minion);
            if (minion.isAlive() && candidate < distance && getSensing().hasLineOfSight(minion)) {
                distance = candidate;
                nearest = minion;
            }
        }
        if (nearest != null) {
            level.sendParticles(ParticleTypes.SOUL, nearest.getX(), nearest.getY() + 0.35, nearest.getZ(),
                    20, 0.3, 0.3, 0.3, 0.03);
            nearest.discard();
            heal(16.0F);
        }
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("CalledEscorts", calledEscorts);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        calledEscorts = tag.getBoolean("CalledEscorts");
    }
}
