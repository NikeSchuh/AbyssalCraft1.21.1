// SPDX-License-Identifier: LGPL-3.0-only
package com.shinoow.abyssalcraft.entity;

import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.monster.Phantom;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.DragonFireball;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/** Asorah's original sweep, breath and escort phase, plus two telegraphed spectral attacks. */
public final class Asorah extends Phantom {
    public enum Attack {
        NONE(0, 0, 0), BREATH(24, 6, 14), SOUL_LANCE(30, 7, 18), WING_RUPTURE(32, 8, 20);

        final int windup;
        final int strike;
        final int recover;

        Attack(int windup, int strike, int recover) {
            this.windup = windup;
            this.strike = strike;
            this.recover = recover;
        }

        int duration(Phase phase) {
            return switch (phase) {
                case WINDUP -> windup;
                case STRIKE -> strike;
                case RECOVER -> recover;
                case IDLE -> 0;
            };
        }
    }

    public enum Phase { IDLE, WINDUP, STRIKE, RECOVER }

    public record AttackPose(Attack attack, Phase phase, float progress) {}

    private static final Attack[] SEQUENCE = {Attack.BREATH, Attack.SOUL_LANCE, Attack.WING_RUPTURE};
    private static final Attack[] ATTACKS = Attack.values();
    private static final Phase[] PHASES = Phase.values();
    private static final EntityDataAccessor<Integer> ATTACK_POSE =
            SynchedEntityData.defineId(Asorah.class, EntityDataSerializers.INT);
    private static final float ENRAGE_FRACTION = 0.5F;
    private static final DustParticleOptions LANCE_WARNING =
            new DustParticleOptions(new Vector3f(0.22F, 0.84F, 1F), 1.45F);
    private static final DustParticleOptions RUPTURE_WARNING =
            new DustParticleOptions(new Vector3f(1F, 0.58F, 0.16F), 1.45F);

    private final ServerBossEvent bar = new ServerBossEvent(
            getDisplayName(), BossEvent.BossBarColor.BLUE, BossEvent.BossBarOverlay.PROGRESS);
    private int specialCooldown = 70;
    private int nextAttack;
    private int phaseAge;
    private int drainCooldown = 120;
    private boolean calledEscorts;
    private Attack attack = Attack.NONE;
    private Phase phase = Phase.IDLE;
    private Vec3 origin = Vec3.ZERO;
    private Vec3 aim = Vec3.ZERO;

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
    protected void defineSynchedData(SynchedEntityData.Builder data) {
        super.defineSynchedData(data);
        data.define(ATTACK_POSE, 0);
    }

    public AttackPose attackPose(float partialTick) {
        int packed = entityData.get(ATTACK_POSE);
        Attack visibleAttack = ATTACKS[packed & 3];
        Phase visiblePhase = PHASES[(packed >>> 2) & 3];
        int total = visibleAttack.duration(visiblePhase);
        float progress = total == 0 ? 0F : Mth.clamp(((packed >>> 4) + partialTick) / total, 0F, 1F);
        return new AttackPose(visibleAttack, visiblePhase, progress);
    }

    private void updatePose() {
        entityData.set(ATTACK_POSE, attack.ordinal() | phase.ordinal() << 2 | phaseAge << 4);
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

    private boolean isChargingOrStriking() {
        return phase == Phase.WINDUP || phase == Phase.STRIKE;
    }

    @Override
    public void travel(Vec3 movement) {
        if (!level().isClientSide && isChargingOrStriking()) {
            setDeltaMovement(Vec3.ZERO);
            return;
        }
        super.travel(movement);
    }

    @Override
    public boolean doHurtTarget(Entity target) {
        // Prevent the inherited contact sweep from landing during a special's tell.
        return !isChargingOrStriking() && super.doHurtTarget(target);
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (!(level() instanceof ServerLevel server)) return;
        bar.setName(getDisplayName());
        bar.setProgress(getHealth() / getMaxHealth());
        if (!isAlive() || isNoAi()) {
            if (attack != Attack.NONE) setPhase(Phase.IDLE);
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

        if (attack != Attack.NONE) {
            tickSpecial(server, victim);
        } else if (canAimAt(victim) && --specialCooldown <= 0) {
            Attack selected = SEQUENCE[nextAttack];
            if (beginSpecial(server, selected, victim)) {
                nextAttack = (nextAttack + 1) % SEQUENCE.length;
            } else {
                // A flying opponent above a void has no suitable ground for an area attack.
                nextAttack = (nextAttack + 1) % SEQUENCE.length;
                specialCooldown = 10;
            }
        }
    }

    private boolean canAimAt(LivingEntity victim) {
        return victim != null && victim.isAlive() && distanceToSqr(victim) <= 1024.0
                && getSensing().hasLineOfSight(victim);
    }

    boolean beginSpecial(ServerLevel server, Attack selection, LivingEntity victim) {
        if (attack != Attack.NONE || selection == Attack.NONE) return false;
        Vec3 mouth = getEyePosition();
        Vec3 destination = victim.getBoundingBox().getCenter();
        if (selection == Attack.SOUL_LANCE) {
            Vec3 delta = destination.subtract(mouth);
            if (delta.lengthSqr() < 0.01) return false;
            destination = mouth.add(delta.normalize().scale(Math.min(32.0, delta.length() + 2.0)));
        } else if (selection == Attack.WING_RUPTURE) {
            var floor = AsorahAttackGeometry.floor(server, this, victim.position());
            if (floor.isEmpty()) return false;
            destination = floor.get();
        }
        origin = mouth;
        aim = destination;
        attack = selection;
        setPhase(Phase.WINDUP);
        setDeltaMovement(Vec3.ZERO);
        faceAim();
        playSound(switch (selection) {
            case BREATH -> SoundEvents.ENDER_DRAGON_GROWL;
            case SOUL_LANCE -> SoundEvents.WARDEN_SONIC_CHARGE;
            case WING_RUPTURE -> SoundEvents.EVOKER_PREPARE_ATTACK;
            case NONE -> throw new IllegalArgumentException("Idle is not an attack");
        }, 1.3F, 0.85F);
        warn(server);
        return true;
    }

    void tickSpecial(ServerLevel server, LivingEntity victim) {
        if (attack == Attack.NONE) return;
        if (isChargingOrStriking()) faceAim();

        if (phase == Phase.WINDUP && attack == Attack.BREATH) {
            if (!canAimAt(victim)) {
                setPhase(Phase.RECOVER); // Retain the original breath cover interrupt.
                return;
            }
            aim = victim.getBoundingBox().getCenter();
        }

        if (++phaseAge < attack.duration(phase)) {
            if (phase == Phase.WINDUP && phaseAge % 4 == 0) warn(server);
            updatePose();
            return;
        }

        switch (phase) {
            case WINDUP -> {
                setPhase(Phase.STRIKE);
                switch (attack) {
                    case BREATH -> breathe(server, victim);
                    case SOUL_LANCE -> soulLance(server);
                    case WING_RUPTURE -> wingRupture(server);
                    case NONE -> throw new IllegalStateException("Idle cannot strike");
                }
            }
            case STRIKE -> setPhase(Phase.RECOVER);
            case RECOVER -> {
                setPhase(Phase.IDLE);
                specialCooldown = getHealth() <= getMaxHealth() * ENRAGE_FRACTION ? 55 : 90;
            }
            case IDLE -> { }
        }
    }

    private void setPhase(Phase next) {
        phase = next;
        phaseAge = 0;
        if (next == Phase.IDLE) attack = Attack.NONE;
        updatePose();
    }

    private void faceAim() {
        Vec3 relative = aim.subtract(origin);
        float yaw = (float) Math.toDegrees(Math.atan2(-relative.x, relative.z));
        float pitch = (float) -Math.toDegrees(Math.atan2(relative.y, relative.horizontalDistance()));
        setYRot(yaw);
        setYHeadRot(yaw);
        setYBodyRot(yaw);
        setXRot(pitch);
    }

    private void warn(ServerLevel server) {
        switch (attack) {
            case BREATH -> server.sendParticles(ParticleTypes.DRAGON_BREATH, origin.x, origin.y, origin.z,
                    9, 0.7, 0.18, 0.7, 0.02);
            case SOUL_LANCE -> beamParticles(server, LANCE_WARNING,
                    AsorahAttackGeometry.clip(server, this, origin, aim), 0.78);
            case WING_RUPTURE -> ruptureParticles(server, RUPTURE_WARNING, false);
            case NONE -> { }
        }
    }

    private void breathe(ServerLevel level, LivingEntity victim) {
        Vec3 mouth = getEyePosition();
        Vec3 delta = victim.getEyePosition().subtract(mouth);
        if (delta.lengthSqr() < 0.01) return;
        Vec3 direction = delta.normalize();
        Vec3 start = mouth.add(direction.scale(1.65));
        DragonFireball fireball = new DragonFireball(level, this, direction);
        fireball.setPos(start.x, start.y, start.z);
        level.addFreshEntity(fireball);
        playSound(SoundEvents.ENDER_DRAGON_SHOOT, 1.2F, 0.9F);
    }

    private void soulLance(ServerLevel world) {
        Vec3 end = AsorahAttackGeometry.clip(world, this, origin, aim);
        beamParticles(world, ParticleTypes.SOUL_FIRE_FLAME, end, 0.34);
        playSound(SoundEvents.WARDEN_SONIC_BOOM, 1.2F, 1.25F);
        if (origin.distanceToSqr(end) < 0.01) return;
        for (LivingEntity victim : world.getEntitiesOfClass(LivingEntity.class, new AABB(origin, end).inflate(1.0),
                this::canHitWithSpecial)) {
            if (AsorahAttackGeometry.inLance(origin, end, victim.getBoundingBox())
                    && AsorahAttackGeometry.clear(world, this, origin, victim.getBoundingBox().getCenter())) {
                victim.hurt(damageSources().mobAttack(this), 10F);
            }
        }
    }

    private void wingRupture(ServerLevel world) {
        double radius = AsorahAttackGeometry.RUPTURE_RADIUS;
        double height = AsorahAttackGeometry.RUPTURE_HEIGHT;
        ruptureParticles(world, ParticleTypes.FLAME, true);
        world.sendParticles(ParticleTypes.POOF, aim.x, aim.y + .2, aim.z, 20, .8, .25, .8, .04);
        playSound(SoundEvents.GENERIC_EXPLODE.value(), 1.15F, 1.25F);
        for (LivingEntity victim : world.getEntitiesOfClass(LivingEntity.class,
                AABB.ofSize(aim, radius * 2 + 0.1, height * 2 + 0.1, radius * 2 + 0.1), this::canHitWithSpecial)) {
            if (AsorahAttackGeometry.inRupture(aim, victim.position())
                    && AsorahAttackGeometry.clear(world, this, aim.add(0, .35, 0), victim.getBoundingBox().getCenter())
                    && victim.hurt(damageSources().mobAttack(this), 9F)) {
                victim.knockback(0.72, aim.x - victim.getX(), aim.z - victim.getZ());
            }
        }
    }

    private boolean canHitWithSpecial(LivingEntity entity) {
        return entity != this && !(entity instanceof Asorah) && !(entity instanceof DragonMinion)
                && entity.isAlive() && !entity.isSpectator() && !isAlliedTo(entity)
                && (!(entity instanceof Player player) || !player.getAbilities().invulnerable);
    }

    private void beamParticles(ServerLevel world, ParticleOptions particles, Vec3 end, double spacing) {
        int count = Math.max(1, (int) Math.ceil(origin.distanceTo(end) / spacing));
        for (int i = 0; i <= count; i++) {
            Vec3 p = origin.lerp(end, (double) i / count);
            world.sendParticles(particles, p.x, p.y, p.z, 1, 0, 0, 0, 0);
        }
    }

    private void ruptureParticles(ServerLevel world, ParticleOptions particles, boolean strike) {
        double radius = AsorahAttackGeometry.RUPTURE_RADIUS;
        int count = strike ? 36 : 24;
        for (int i = 0; i < count; i++) {
            double angle = i * Math.PI * 2 / count;
            world.sendParticles(particles, aim.x + radius * Math.cos(angle), aim.y + .13,
                    aim.z + radius * Math.sin(angle), 1, 0, 0, 0, 0);
        }
        world.sendParticles(particles, aim.x, aim.y + .13, aim.z, 1, 0, 0, 0, 0);
    }

    private void callEscorts(ServerLevel level, LivingEntity victim) {
        for (int i = 0; i < 2; i++) {
            DragonMinion minion = MobContent.DRAGON_MINION.get().create(level);
            if (minion == null) continue;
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
