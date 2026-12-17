package com.shinoow.abyssalcraft.entity;

import com.shinoow.abyssalcraft.plague.DreadPlagueContent;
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
    private static final EntityDataAccessor<Long> PHASE_START =
            SynchedEntityData.defineId(Chagaroth.class, EntityDataSerializers.LONG);
    private static final DustParticleOptions CRIMSON = new DustParticleOptions(new Vector3f(0.86F, 0.10F, 0.22F), 1.3F);
    private static final DustParticleOptions ROOT_GOLD = new DustParticleOptions(new Vector3f(1.0F, 0.62F, 0.18F), 1.4F);
    private static final DustParticleOptions HALO_VIOLET = new DustParticleOptions(new Vector3f(0.78F, 0.40F, 1.0F), 1.5F);
    private static final double PURSUIT_SQUARED = 36.0 * 36.0;
    private static final double SLAM_RADIUS = 5.0;
    private static final double RUPTURE_RADIUS = 2.8;
    private static final int MAX_RUPTURE_TARGETS = 3;
    private static final double REND_LENGTH = 16.0;
    private static final double REND_HALF_WIDTH = 2.75;
    private static final double HALO_INNER = 5.25;
    private static final double HALO_OUTER = 11.5;
    private static final double GROUND_HEIGHT = 1.65;
    private static final int STARTUP_TICKS = 34;

    private final ServerBossEvent bar = new ServerBossEvent(
            getDisplayName(), BossEvent.BossBarColor.RED, BossEvent.BossBarOverlay.PROGRESS);
    private Attack attack = Attack.IDLE;
    private Phase phase = Phase.IDLE;
    private int phaseTicks;
    private int initialCooldown = STARTUP_TICKS;
    private int attackIndex;
    private List<Vec3> ruptureMarks = List.of();
    private Vec3 volleyAim;
    private GroundStrike groundStrike;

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
        builder.define(POSE, 0);
        builder.define(PHASE_START, 0L);
    }

    /** The animations are snapshots of server combat state, not independent client timers. */
    public Animation animation(float age) {
        int state = entityData.get(POSE);
        Attack active = Attack.VALUES[state & 7];
        Phase activePhase = Phase.VALUES[(state >> 3) & 3];
        int duration = state >> 5;
        float elapsed = (float) (level().getGameTime() - entityData.get(PHASE_START))
                + Mth.clamp(age - tickCount, 0.0F, 1.0F);
        return new Animation(active, activePhase, duration == 0 ? 0
                : Mth.clamp(elapsed / duration, 0.0F, 1.0F));
    }

    public record Animation(Attack attack, Phase phase, float progress) {}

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
        if (phase == Phase.RECOVER && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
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
            if (phase != Phase.IDLE) clearAttack();
            return;
        }
        if (phase != Phase.IDLE) {
            tickAttack(server, server.players());
            return;
        }
        if (initialCooldown > 0) {
            --initialCooldown;
            return;
        }
        LivingEntity target = getTarget();
        if (!eligibleTarget(target)) {
            return;
        }
        double horizontal = horizontalDistanceSquared(target.position(), position());
        boolean near = horizontal <= SLAM_RADIUS * SLAM_RADIUS && Math.abs(getY() - target.getY()) < 2.4;
        boolean haloReach = horizontal <= HALO_OUTER * HALO_OUTER;
        boolean rendReach = horizontal <= REND_LENGTH * REND_LENGTH;
        Attack selected = chooseAttack(++attackIndex, getHealth() <= getMaxHealth() * 0.65F, near, haloReach, rendReach);
        beginAttack(server, selected, target);
    }

    static Attack chooseAttack(int index, boolean ruptureUnlocked, boolean close, boolean haloReach, boolean rendReach) {
        if (ruptureUnlocked && index % 3 == 0) return Attack.RUPTURE;
        return switch (index % 5) {
            case 2 -> close ? Attack.SLAM : (rendReach ? Attack.REND : Attack.VOLLEY);
            case 3 -> haloReach ? Attack.HALO : Attack.VOLLEY;
            case 4 -> rendReach ? Attack.REND : Attack.VOLLEY;
            case 0 -> close ? Attack.SLAM : Attack.VOLLEY;
            default -> Attack.VOLLEY;
        };
    }

    void tickAttack(ServerLevel server, Iterable<? extends LivingEntity> arenaTargets) {
        if (attack == Attack.REND && groundStrike != null) face(groundStrike.forward());
        switch (phase) {
            case WINDUP -> {
                if (--phaseTicks <= 0) {
                    setPhase(Phase.STRIKE, attack.strikeTicks);
                    releaseAttack(server, arenaTargets);
                } else if (phaseTicks % 6 == 0 || phaseTicks == 2) {
                    tell(server);
                }
            }
            case STRIKE -> {
                if (--phaseTicks <= 0) {
                    volleyAim = null;
                    ruptureMarks = List.of();
                    groundStrike = null;
                    setPhase(Phase.RECOVER, enraged() ? 28 : 40);
                }
            }
            case RECOVER -> {
                if (--phaseTicks <= 0) clearAttack();
            }
            case IDLE -> { }
        }
    }

    private void releaseAttack(ServerLevel server, Iterable<? extends LivingEntity> arenaTargets) {
        switch (attack) {
            case SLAM -> hitSlam(server);
            case VOLLEY -> sendVolley(server);
            case RUPTURE -> hitRuptures(server);
            case REND, HALO -> hitGroundStrike(server, arenaTargets);
            case IDLE -> { }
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

    void beginAttack(ServerLevel server, Attack selected, LivingEntity target) {
        if (phase != Phase.IDLE || selected == Attack.IDLE) return;
        attack = selected;
        switch (selected) {
            case SLAM -> playSound(SoundEvents.WARDEN_HEARTBEAT, 1.6F, 0.68F);
            case VOLLEY -> {
                volleyAim = target.getEyePosition();
                face(volleyAim.subtract(position()));
                playSound(SoundEvents.WITHER_AMBIENT, 1.35F, 0.68F);
            }
            case RUPTURE -> {
                ArrayList<Vec3> marks = new ArrayList<>();
                marks.add(target.position());
                server.players().stream().filter(p -> p != target && eligibleTarget(p))
                        .sorted(Comparator.comparingDouble(this::distanceToSqr))
                        .limit(MAX_RUPTURE_TARGETS - 1).map(ServerPlayer::position).forEach(marks::add);
                ruptureMarks = List.copyOf(marks);
                playSound(SoundEvents.EVOKER_PREPARE_ATTACK, 1.5F, 0.5F);
            }
            case REND -> {
                Vec3 toward = target.position().subtract(position()).multiply(1.0, 0.0, 1.0);
                if (toward.lengthSqr() < 0.001) toward = Vec3.directionFromRotation(0, getYRot());
                groundStrike = GroundStrike.rend(position(), toward.normalize());
                face(groundStrike.forward());
                playSound(SoundEvents.RAVAGER_ROAR, 1.55F, 0.62F);
            }
            case HALO -> {
                groundStrike = GroundStrike.halo(position());
                playSound(SoundEvents.BEACON_POWER_SELECT, 1.65F, 0.53F);
            }
            case IDLE -> { }
        }
        setPhase(Phase.WINDUP, selected.windupTicks);
        tell(server);
    }

    private void face(Vec3 direction) {
        float facing = (float) (Mth.atan2(direction.z, direction.x) * Mth.RAD_TO_DEG) - 90.0F;
        setYRot(facing);
        setYBodyRot(facing);
        setYHeadRot(facing);
    }

    GroundStrike activeGroundStrike() {
        return groundStrike;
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
            case REND, HALO -> tellGroundStrike(server, false);
            default -> { }
        }
    }

    private static void ring(ServerLevel server, Vec3 point, double radius, int steps) {
        ring(server, point, radius, steps, CRIMSON);
    }

    private static void ring(ServerLevel server, Vec3 point, double radius, int steps, DustParticleOptions color) {
        for (int i = 0; i < steps; i++) {
            double theta = 2.0 * Math.PI * i / steps;
            server.sendParticles(color, point.x + Math.cos(theta) * radius, point.y + 0.18,
                    point.z + Math.sin(theta) * radius, 1, 0.0, 0.0, 0.0, 0.0);
        }
    }

    private void tellGroundStrike(ServerLevel server, boolean impact) {
        GroundStrike strike = groundStrike;
        Vec3 center = strike.origin();
        if (strike.attack() == Attack.REND) {
            for (int i = 0; i <= 16; ++i) {
                double along = REND_LENGTH * i / 16.0;
                mark(server, strike.lanePoint(along, -REND_HALF_WIDTH), ROOT_GOLD);
                mark(server, strike.lanePoint(along, REND_HALF_WIDTH), ROOT_GOLD);
                if (impact) {
                    Vec3 point = strike.lanePoint(REND_LENGTH * i / 16.0, 0);
                    server.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, point.x, point.y + 0.24, point.z,
                            2, 0.38, 0.07, 0.38, 0.02);
                }
            }
            for (int i = -4; i <= 4; ++i) {
                mark(server, strike.lanePoint(0, REND_HALF_WIDTH * i / 4.0), ROOT_GOLD);
                mark(server, strike.lanePoint(REND_LENGTH, REND_HALF_WIDTH * i / 4.0), ROOT_GOLD);
            }
        } else {
            ring(server, center, HALO_INNER, 30, HALO_VIOLET);
            ring(server, center, HALO_OUTER, 51, HALO_VIOLET);
            if (impact) {
                double midpoint = (HALO_INNER + HALO_OUTER) * 0.5;
                for (int i = 0; i < 24; ++i) {
                    double theta = 2.0 * Math.PI * i / 24;
                    server.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, center.x + Math.cos(theta) * midpoint,
                            center.y + 0.22, center.z + Math.sin(theta) * midpoint, 3, 0.17, 0.12, 0.17, 0.055);
                }
            }
        }
    }

    private static void mark(ServerLevel server, Vec3 point, DustParticleOptions color) {
        server.sendParticles(color, point.x, point.y + 0.19, point.z, 1, 0, 0, 0, 0);
    }

    private void hitGroundStrike(ServerLevel server, Iterable<? extends LivingEntity> arenaTargets) {
        for (LivingEntity target : arenaTargets) {
            applyGroundStrike(target);
        }
        tellGroundStrike(server, true);
        if (attack == Attack.REND) playSound(SoundEvents.RAVAGER_ATTACK, 1.5F, 0.60F);
        else playSound(SoundEvents.WARDEN_SONIC_BOOM, 1.18F, 0.76F);
    }

    private boolean applyGroundStrike(LivingEntity target) {
        if (groundStrike == null || phase != Phase.STRIKE || !groundStrike.contains(target.position())
                || !damageArenaTarget(target, attack == Attack.REND ? 14.0F : 12.0F)) return false;
        if (attack == Attack.REND) {
            target.knockback(0.75, getX() - target.getX(), getZ() - target.getZ());
        } else {
            DreadPlagueContent.apply(target, 460, enraged() ? 1 : 0);
        }
        return true;
    }

    /** One immutable footprint feeds both the warning samples and impact check. */
    record GroundStrike(Attack attack, Vec3 origin, Vec3 forward) {
        static GroundStrike rend(Vec3 origin, Vec3 forward) {
            return new GroundStrike(Attack.REND, origin, forward);
        }

        static GroundStrike halo(Vec3 origin) {
            return new GroundStrike(Attack.HALO, origin, Vec3.ZERO);
        }

        Vec3 lanePoint(double along, double across) {
            return origin.add(forward.scale(along)).add(-forward.z * across, 0, forward.x * across);
        }

        boolean contains(Vec3 point) {
            if (Math.abs(point.y - origin.y) > GROUND_HEIGHT) return false;
            if (attack == Attack.HALO) {
                double distance = horizontalDistanceSquared(point, origin);
                return distance >= HALO_INNER * HALO_INNER && distance <= HALO_OUTER * HALO_OUTER;
            }
            Vec3 offset = point.subtract(origin);
            double along = offset.dot(forward);
            double across = offset.x * -forward.z + offset.z * forward.x;
            return along >= 0.0 && along <= REND_LENGTH && Math.abs(across) <= REND_HALF_WIDTH;
        }
    }

    private void hitSlam(ServerLevel server) {
        for (ServerPlayer player : server.players()) {
            if (insideGroundRing(player.position(), position(), SLAM_RADIUS, 2.4)
                    && damageArenaTarget(player, 15.0F)) {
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
                    && damageArenaTarget(player, 11.0F)) {
                player.addEffect(new MobEffectInstance(MobEffects.WITHER, 60), this);
            }
        }
        for (Vec3 point : ruptureMarks) {
            server.sendParticles(ParticleTypes.SMALL_FLAME, point.x, point.y + 0.3, point.z, 33, 1.1, 0.26, 1.1, 0.07);
        }
        playSound(SoundEvents.ENDER_DRAGON_HURT, 1.4F, 0.61F);
    }

    private boolean damageArenaTarget(LivingEntity target, float amount) {
        return target.isAlive() && (!(target instanceof Player player) || (!player.isCreative() && !player.isSpectator()))
                && getSensing().hasLineOfSight(target) && target.hurt(damageSources().mobAttack(this), amount);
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

    private void setPhase(Phase next, int duration) {
        phase = next;
        phaseTicks = duration;
        entityData.set(POSE, attack.ordinal() | (next.ordinal() << 3) | (duration << 5));
        entityData.set(PHASE_START, level().getGameTime());
    }

    private void clearAttack() {
        attack = Attack.IDLE;
        setPhase(Phase.IDLE, 0);
        volleyAim = null;
        ruptureMarks = List.of();
        groundStrike = null;
    }

    public enum Phase {
        IDLE, WINDUP, STRIKE, RECOVER;
        private static final Phase[] VALUES = values();
    }

    public enum Attack {
        IDLE(0, 0), VOLLEY(26, 8), SLAM(30, 8), RUPTURE(38, 10), REND(34, 9), HALO(46, 12);
        private static final Attack[] VALUES = values();
        final int windupTicks;
        final int strikeTicks;

        Attack(int windupTicks, int strikeTicks) {
            this.windupTicks = windupTicks;
            this.strikeTicks = strikeTicks;
        }
    }
}
