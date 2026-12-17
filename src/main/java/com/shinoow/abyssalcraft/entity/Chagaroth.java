package com.shinoow.abyssalcraft.entity;

import net.minecraft.core.particles.DustParticleOptions;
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
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.fluids.FluidType;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Modern arena implementation of Shinoow's stationary, three-headed Cha'garoth
 * design in EntityChagaroth (LGPL-3.0). Original models/sounds are not used.
 */
public final class Chagaroth extends Monster {
    private static final EntityDataAccessor<Integer> POSE =
            SynchedEntityData.defineId(Chagaroth.class, EntityDataSerializers.INT);
    private static final DustParticleOptions CRIMSON = new DustParticleOptions(new Vector3f(0.86F, 0.10F, 0.22F), 1.3F);
    private static final double PURSUIT_SQUARED = 36.0 * 36.0;
    private static final double SLAM_RADIUS = 5.0;
    private static final double RUPTURE_RADIUS = 2.8;
    private static final int MAX_RUPTURE_TARGETS = 3;

    private final ServerBossEvent bar = new ServerBossEvent(
            getDisplayName(), BossEvent.BossBarColor.RED, BossEvent.BossBarOverlay.PROGRESS);
    private Attack attack = Attack.IDLE;
    private int windup;
    private int recovery = 34;
    private int attackIndex;
    private List<Vec3> ruptureMarks = List.of();
    private Vec3 volleyAim;

    public Chagaroth(EntityType<? extends Chagaroth> type, Level level) {
        super(type, level);
        setPersistenceRequired();
        xpReward = 400;
    }

    static AttributeSupplier.Builder attributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 1000.0)
                .add(Attributes.ARMOR, 10.0)
                .add(Attributes.ATTACK_DAMAGE, 15.0)
                .add(Attributes.MOVEMENT_SPEED, 0.0)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1.0)
                .add(Attributes.FOLLOW_RANGE, 36.0);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(POSE, Attack.IDLE.ordinal());
    }

    public int animationPose() {
        return entityData.get(POSE);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(4, new LookAtPlayerGoal(this, Player.class, 16.0F));
        goalSelector.addGoal(5, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new HurtByTargetGoal(this));
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    public boolean isPushedByFluid(FluidType fluid) {
        return false;
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.WARDEN_AMBIENT;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.WARDEN_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.WARDEN_DEATH;
    }

    @Override
    public void stopSeenByPlayer(ServerPlayer player) {
        super.stopSeenByPlayer(player);
        bar.removePlayer(player);
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (source.is(DamageTypeTags.IS_FALL)) {
            return false;
        }
        // The lean-back/recovery is the melee window; reward staying close enough to punish it.
        if (attack == Attack.RECOVER && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            amount *= 1.22F;
        }
        return super.hurt(source, amount);
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (!(level() instanceof ServerLevel server)) {
            return;
        }
        Vec3 motion = getDeltaMovement();
        setDeltaMovement(0.0, Math.min(0.0, motion.y), 0.0);
        if (!isAlive()) {
            bar.removeAllPlayers();
            return;
        }
        refreshBossBar(server);
        if (isNoAi()) {
            clearAttack(Attack.IDLE);
            return;
        }
        if (attack == Attack.RECOVER) {
            if (--recovery <= 0) setAttack(Attack.IDLE);
            return;
        }
        if (attack != Attack.IDLE) {
            if (--windup <= 0) {
                if (attack == Attack.SLAM) hitSlam(server);
                if (attack == Attack.VOLLEY) sendVolley(server);
                if (attack == Attack.RUPTURE) hitRuptures(server);
                recovery = enraged() ? 28 : 40;
                clearAttack(Attack.RECOVER);
            } else if (windup % 6 == 0) {
                tell(server);
            }
            return;
        }
        if (recovery > 0) {
            --recovery;
            return;
        }
        LivingEntity target = getTarget();
        if (!eligibleTarget(target)) {
            return;
        }
        ++attackIndex;
        if (getHealth() <= getMaxHealth() * 0.65F && attackIndex % 3 == 0) {
            beginRupture(server, target);
        } else if (horizontalDistanceSquared(target.position(), position()) <= SLAM_RADIUS * SLAM_RADIUS
                && Math.abs(getY() - target.getY()) < 2.4 && attackIndex % 3 != 1) {
            beginSlam(server);
        } else {
            beginVolley(server, target);
        }
    }

    private void refreshBossBar(ServerLevel server) {
        bar.setName(getDisplayName());
        bar.setProgress(getHealth() / getMaxHealth());
        bar.setColor(enraged() ? BossEvent.BossBarColor.PURPLE : BossEvent.BossBarColor.RED);
        if (tickCount % 10 == 0) {
            for (ServerPlayer player : server.players()) {
                if (player.distanceToSqr(this) < 42.0 * 42.0) bar.addPlayer(player);
                else bar.removePlayer(player);
            }
        }
    }

    private boolean eligibleTarget(LivingEntity target) {
        return target != null && target.isAlive() && distanceToSqr(target) <= PURSUIT_SQUARED
                && (!(target instanceof Player player) || (!player.isCreative() && !player.isSpectator()))
                && getSensing().hasLineOfSight(target);
    }

    private void beginSlam(ServerLevel server) {
        windup = 30;
        setAttack(Attack.SLAM);
        playSound(SoundEvents.WARDEN_HEARTBEAT, 1.6F, 0.68F);
        tell(server);
    }

    private void beginVolley(ServerLevel server, LivingEntity target) {
        volleyAim = target.getEyePosition();
        float facing = (float) (Mth.atan2(volleyAim.z - getZ(), volleyAim.x - getX()) * Mth.RAD_TO_DEG) - 90.0F;
        setYRot(facing);
        setYBodyRot(facing);
        setYHeadRot(facing);
        windup = 26;
        setAttack(Attack.VOLLEY);
        playSound(SoundEvents.WITHER_AMBIENT, 1.35F, 0.68F);
        tell(server);
    }

    private void beginRupture(ServerLevel server, LivingEntity primary) {
        ArrayList<Vec3> marks = new ArrayList<>();
        marks.add(primary.position());
        server.players().stream().filter(p -> p != primary && eligibleTarget(p))
                .sorted(Comparator.comparingDouble(this::distanceToSqr))
                .limit(MAX_RUPTURE_TARGETS - 1).map(ServerPlayer::position).forEach(marks::add);
        ruptureMarks = List.copyOf(marks);
        windup = 38;
        setAttack(Attack.RUPTURE);
        playSound(SoundEvents.EVOKER_PREPARE_ATTACK, 1.5F, 0.5F);
        tell(server);
    }

    private void tell(ServerLevel server) {
        switch (attack) {
            case SLAM -> ring(server, position(), SLAM_RADIUS, 31);
            case VOLLEY -> {
                for (int head = -1; head <= 1; ++head) {
                    Vec3 mouth = mouth(head, volleyAim);
                    server.sendParticles(ParticleTypes.SMALL_FLAME, mouth.x, mouth.y, mouth.z, 7, 0.13, 0.15, 0.13, 0.015);
                }
            }
            case RUPTURE -> ruptureMarks.forEach(mark -> ring(server, mark, RUPTURE_RADIUS, 18));
            default -> { }
        }
    }

    private static void ring(ServerLevel server, Vec3 point, double radius, int steps) {
        for (int i = 0; i < steps; i++) {
            double theta = 2.0 * Math.PI * i / steps;
            server.sendParticles(CRIMSON, point.x + Math.cos(theta) * radius, point.y + 0.18,
                    point.z + Math.sin(theta) * radius, 1, 0.0, 0.0, 0.0, 0.0);
        }
    }

    private void hitSlam(ServerLevel server) {
        for (ServerPlayer player : server.players()) {
            if (insideGroundRing(player.position(), position(), SLAM_RADIUS, 2.4)
                    && damageArenaPlayer(player, 15.0F)) {
                player.knockback(1.05, getX() - player.getX(), getZ() - player.getZ());
            }
        }
        ring(server, position(), SLAM_RADIUS, 38);
        playSound(SoundEvents.IRON_GOLEM_ATTACK, 1.7F, 0.52F);
    }

    private void hitRuptures(ServerLevel server) {
        // Overlapping marks cannot multiply damage against one player.
        for (ServerPlayer player : server.players()) {
            if (ruptureMarks.stream().anyMatch(mark -> insideGroundRing(player.position(), mark, RUPTURE_RADIUS, 2.0))
                    && damageArenaPlayer(player, 11.0F)) {
                player.addEffect(new MobEffectInstance(MobEffects.WITHER, 60), this);
            }
        }
        for (Vec3 point : ruptureMarks) {
            server.sendParticles(ParticleTypes.SMALL_FLAME, point.x, point.y + 0.3, point.z, 33, 1.1, 0.26, 1.1, 0.07);
        }
        playSound(SoundEvents.ENDER_DRAGON_HURT, 1.4F, 0.61F);
    }

    private boolean damageArenaPlayer(ServerPlayer player, float amount) {
        return player.isAlive() && !player.isCreative() && !player.isSpectator()
                && getSensing().hasLineOfSight(player) && player.hurt(damageSources().mobAttack(this), amount);
    }

    static boolean insideGroundRing(Vec3 subject, Vec3 center, double radius, double verticalTolerance) {
        return Math.abs(subject.y - center.y) <= verticalTolerance
                && horizontalDistanceSquared(subject, center) <= radius * radius;
    }

    private static double horizontalDistanceSquared(Vec3 a, Vec3 b) {
        double x = a.x - b.x;
        double z = a.z - b.z;
        return x * x + z * z;
    }

    private Vec3 mouth(int head, Vec3 target) {
        Vec3 horizontal = new Vec3(target.x - getX(), 0, target.z - getZ()).normalize();
        Vec3 across = new Vec3(-horizontal.z, 0, horizontal.x);
        return new Vec3(getX(), getY() + (head == 0 ? 3.9 : 3.3), getZ())
                .add(horizontal.scale(1.35)).add(across.scale(head * 0.9));
    }

    private void sendVolley(ServerLevel server) {
        for (int head = -1; head <= 1; ++head) {
            Vec3 mouth = mouth(head, volleyAim);
            Vec3 direction = volleyAim.subtract(mouth).yRot(head * (enraged() ? 0.15F : 0.10F));
            if (direction.lengthSqr() < 0.01) continue;
            DreadCharge charge = ChagarothContent.DREAD_CHARGE.get().create(server);
            if (charge != null) {
                charge.setOwner(this);
                charge.moveTo(mouth);
                charge.shoot(direction.x, direction.y, direction.z, enraged() ? 1.42F : 1.23F, 0.0F);
                server.addFreshEntity(charge);
            }
        }
        playSound(SoundEvents.WITHER_SHOOT, 1.35F, 0.63F);
    }

    private boolean enraged() {
        return getHealth() <= getMaxHealth() * 0.35F;
    }

    private void setAttack(Attack next) {
        attack = next;
        entityData.set(POSE, next.ordinal());
    }

    private void clearAttack(Attack next) {
        setAttack(next);
        volleyAim = null;
        ruptureMarks = List.of();
    }

    private enum Attack { IDLE, VOLLEY, SLAM, RUPTURE, RECOVER }
}
