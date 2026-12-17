// SPDX-License-Identifier: LGPL-3.0-only
package com.shinoow.abyssalcraft.entity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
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
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/**
 * Modern arena interpretation of Shinoow's J'zahar: legacy stats and health
 * phases, ranged shards, shout, earthquake, implosion and singularity.
 * Source design: EntityJzahar.java, AbyssalCraft 3301772d (LGPL v3).
 * Attacks do not mine terrain, delete unrelated entities, or force dimension travel.
 */
public final class Jzahar extends Monster {
    public enum Pose {
        IDLE, VOLLEY, SHOUT, QUAKE, IMPLOSION, SINGULARITY, RECOVER
    }

    private static final EntityDataAccessor<Integer> STANCE =
            SynchedEntityData.defineId(Jzahar.class, EntityDataSerializers.INT);
    private static final DustParticleOptions TEAL = new DustParticleOptions(new Vector3f(0.13F, .91F, .81F), 1.12F);
    private static final DustParticleOptions AMBER = new DustParticleOptions(new Vector3f(.9F, .56F, .13F), 1.15F);
    private static final DustParticleOptions VIOLET = new DustParticleOptions(new Vector3f(.64F, .28F, 1F), 1.15F);
    private static final double BATTLE_RANGE = 30;
    private static final double ARRIVAL_LIMIT = 31;
    private static final double SHOUT_RADIUS = 12;
    private static final double SHOUT_ANGLE_COS = .62;
    private static final double QUAKE_RADIUS = 8.5;
    private static final double IMPLOSION_RADIUS = 4;
    private static final double SINGULARITY_FIELD = 8;
    private static final double SINGULARITY_CORE = 2.5;
    private static final Pose[][] MOVE_SETS = {
            {Pose.VOLLEY, Pose.SHOUT, Pose.VOLLEY, Pose.QUAKE},
            {Pose.VOLLEY, Pose.QUAKE, Pose.SHOUT, Pose.IMPLOSION},
            {Pose.IMPLOSION, Pose.VOLLEY, Pose.SHOUT, Pose.QUAKE},
            {Pose.SINGULARITY, Pose.VOLLEY, Pose.IMPLOSION, Pose.SHOUT, Pose.QUAKE}
    };
    private static final BossEvent.BossBarColor[] PHASE_COLORS = {
            BossEvent.BossBarColor.BLUE, BossEvent.BossBarColor.GREEN,
            BossEvent.BossBarColor.YELLOW, BossEvent.BossBarColor.RED
    };

    private final ServerBossEvent bar = new ServerBossEvent(
            getDisplayName(), BossEvent.BossBarColor.BLUE, BossEvent.BossBarOverlay.PROGRESS);
    private BlockPos arena;
    private Pose current = Pose.IDLE;
    private int windup;
    private int cooldown = 30;
    private int serial;
    private int phase; // updated on the server from actual health
    private Vec3 anchor = Vec3.ZERO;
    private Vec3 direction = new Vec3(0, 0, 1);
    private Vec3 shardAim = Vec3.ZERO;

    public Jzahar(EntityType<? extends Jzahar> type, Level level) {
        super(type, level);
        setPersistenceRequired();
        xpReward = 500;
    }

    static AttributeSupplier.Builder attributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 500.0)
                .add(Attributes.ARMOR, 10.0)
                .add(Attributes.ARMOR_TOUGHNESS, 3.0)
                .add(Attributes.ATTACK_DAMAGE, 30.0)
                .add(Attributes.MOVEMENT_SPEED, .26)
                .add(Attributes.KNOCKBACK_RESISTANCE, .92)
                .add(Attributes.FOLLOW_RANGE, 80.0);
    }

    @Override protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(STANCE, Pose.IDLE.ordinal());
    }

    public Pose animationPose() {
        int value = entityData.get(STANCE);
        return value >= 0 && value < Pose.values().length ? Pose.values()[value] : Pose.IDLE;
    }

    @Override protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(4, new LookAtPlayerGoal(this, Player.class, 15F));
        goalSelector.addGoal(5, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new HurtByTargetGoal(this));
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, ServerPlayer.class, true));
    }

    @Override protected SoundEvent getAmbientSound() { return SoundEvents.WARDEN_AMBIENT; }
    @Override protected SoundEvent getHurtSound(DamageSource source) { return SoundEvents.WITHER_HURT; }
    @Override protected SoundEvent getDeathSound() { return SoundEvents.WARDEN_DEATH; }

    @Override public boolean hurt(DamageSource source, float amount) {
        if (source.is(DamageTypeTags.IS_FALL)) return false;
        if (current == Pose.RECOVER && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            amount *= 1.15F;
        }
        return super.hurt(source, amount);
    }

    @Override public boolean canBeAffected(MobEffectInstance effect) {
        return !effect.is(MobEffects.WITHER) && !effect.is(MobEffects.POISON) && super.canBeAffected(effect);
    }

    @Override public void stopSeenByPlayer(ServerPlayer player) {
        super.stopSeenByPlayer(player);
        bar.removePlayer(player);
    }

    @Override public void die(DamageSource source) {
        super.die(source);
        bar.removeAllPlayers();
        if (level() instanceof ServerLevel server) {
            for (int i = 1; i <= 3; i++) ring(server, position(), i * 1.7, 18, VIOLET);
            server.sendParticles(ParticleTypes.REVERSE_PORTAL, getX(), getY() + 2.5, getZ(), 80, 1.5, 2, 1.5, .08);
        }
    }

    @Override public void aiStep() {
        super.aiStep();
        if (!(level() instanceof ServerLevel server) || !isAlive()) return;
        if (arena == null) arena = blockPosition();
        updateBossBar(server);
        if (isNoAi()) {
            select(Pose.IDLE);
            return;
        }

        if (current == Pose.RECOVER) {
            if (--cooldown <= 0) select(Pose.IDLE);
            return;
        }
        if (current != Pose.IDLE) {
            getNavigation().stop();
            Vec3 v = getDeltaMovement();
            setDeltaMovement(v.x * .27, v.y, v.z * .27);
            if (--windup <= 0) {
                finish(server);
                cooldown = phase == 3 ? 32 : 46;
                select(Pose.RECOVER);
            } else {
                if (windup % 6 == 0) telegraph(server);
                if (current == Pose.SINGULARITY && windup <= 32 && windup % 4 == 0) pull(server);
            }
            return;
        }
        if (cooldown > 0) {
            --cooldown;
            return;
        }

        if (distanceToSqr(Vec3.atCenterOf(arena)) > ARRIVAL_LIMIT * ARRIVAL_LIMIT) {
            if (tickCount % 8 == 0) getNavigation().moveTo(arena.getX() + .5, arena.getY(), arena.getZ() + .5, 1.1);
            return;
        }
        LivingEntity target = getTarget();
        if (!(target instanceof ServerPlayer player) || !combatPlayer(player)
                || distanceToSqr(player) > BATTLE_RANGE * BATTLE_RANGE
                || player.distanceToSqr(Vec3.atCenterOf(arena)) > ARRIVAL_LIMIT * ARRIVAL_LIMIT) {
            return;
        }
        if (!getSensing().hasLineOfSight(player)) {
            if (tickCount % 8 == 0) getNavigation().moveTo(player, 1.06);
            return;
        }

        Pose[] moves = MOVE_SETS[phase];
        Pose choice = moves[Math.floorMod(serial++, moves.length)];
        float distance = distanceTo(player);
        if ((choice == Pose.QUAKE && distance > QUAKE_RADIUS + 2)
                || (choice == Pose.SHOUT && distance > SHOUT_RADIUS + 2)) {
            choice = Pose.VOLLEY;
        }
        if (distance < 3.8 && choice == Pose.VOLLEY && player.onGround()) choice = Pose.QUAKE;
        begin(server, player, choice);
    }

    private void updateBossBar(ServerLevel server) {
        phase = phase(getHealth(), getMaxHealth());
        bar.setName(getDisplayName());
        bar.setProgress(getHealth() / getMaxHealth());
        bar.setColor(PHASE_COLORS[phase]);
        if (tickCount % 10 == 0) {
            for (ServerPlayer player : server.players()) {
                if (distanceToSqr(player) <= 52 * 52) bar.addPlayer(player);
                else bar.removePlayer(player);
            }
        }
    }

    private static boolean combatPlayer(ServerPlayer player) {
        return player.isAlive() && !player.isCreative() && !player.isSpectator();
    }

    private void begin(ServerLevel server, ServerPlayer target, Pose choice) {
        getNavigation().stop();
        shardAim = target.getEyePosition();
        direction = horizontal(target.position().subtract(position())).normalize();
        if (direction.lengthSqr() < 1E-6) direction = horizontal(getLookAngle()).normalize();
        if (direction.lengthSqr() < 1E-6) direction = new Vec3(0, 0, 1);
        float yaw = (float)(Mth.atan2(direction.z, direction.x) * Mth.RAD_TO_DEG) - 90F;
        setYRot(yaw);
        setYBodyRot(yaw);
        setYHeadRot(yaw);
        anchor = switch (choice) {
            case IMPLOSION, SINGULARITY -> target.position();
            default -> position();
        };
        windup = switch (choice) {
            case VOLLEY -> 26;
            case SHOUT -> 38;
            case QUAKE -> 42;
            case IMPLOSION -> 44;
            case SINGULARITY -> 56;
            default -> throw new IllegalStateException("Cannot wind up " + choice);
        };
        select(choice);
        SoundEvent warning = switch (choice) {
            case QUAKE -> SoundEvents.WARDEN_HEARTBEAT;
            case SHOUT -> SoundEvents.WARDEN_SONIC_CHARGE;
            case IMPLOSION, SINGULARITY -> SoundEvents.ENDERMAN_STARE;
            default -> SoundEvents.WITHER_AMBIENT;
        };
        playSound(warning, 1.4F, .76F);
        telegraph(server);
    }

    private void select(Pose pose) {
        current = pose;
        entityData.set(STANCE, pose.ordinal());
    }

    private void telegraph(ServerLevel level) {
        switch (current) {
            case VOLLEY -> {
                Vec3 mouth = position().add(direction.scale(.7)).add(0, 4.77, 0);
                level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, mouth.x, mouth.y, mouth.z, 7, .33, .24, .33, .024);
            }
            case SHOUT -> {
                double central = Math.atan2(direction.z, direction.x);
                double half = Math.acos(SHOUT_ANGLE_COS);
                for (int i = 0; i <= 18; i++) {
                    double a = central - half + i * (2 * half / 18);
                    groundDust(level, anchor, a, SHOUT_RADIUS, TEAL);
                }
                for (int i = 1; i <= 6; i++) {
                    groundDust(level, anchor, central - half, 2 * i, TEAL);
                    groundDust(level, anchor, central + half, 2 * i, TEAL);
                }
            }
            case QUAKE -> {
                ring(level, anchor, QUAKE_RADIUS, 37, AMBER);
                ring(level, anchor, QUAKE_RADIUS * .67, 24, AMBER);
            }
            case IMPLOSION -> ring(level, anchor, IMPLOSION_RADIUS, 30, VIOLET);
            case SINGULARITY -> {
                ring(level, anchor, SINGULARITY_FIELD, 39, TEAL);
                ring(level, anchor, SINGULARITY_CORE, 24, VIOLET);
                level.sendParticles(ParticleTypes.REVERSE_PORTAL, anchor.x, anchor.y + 1.0, anchor.z,
                        17, .9, .8, .9, .035);
            }
            default -> {}
        }
    }

    private static void ring(ServerLevel level, Vec3 point, double radius, int steps, DustParticleOptions dust) {
        for (int i = 0; i < steps; i++) groundDust(level, point, 2.0 * Math.PI * i / steps, radius, dust);
    }

    private static void groundDust(ServerLevel level, Vec3 point, double angle, double radius, DustParticleOptions dust) {
        level.sendParticles(dust, point.x + Math.cos(angle) * radius, point.y + .16,
                point.z + Math.sin(angle) * radius, 1, 0, 0, 0, 0);
    }

    private void finish(ServerLevel server) {
        switch (current) {
            case VOLLEY -> volley(server);
            case SHOUT -> {
                telegraph(server);
                playSound(SoundEvents.WARDEN_SONIC_BOOM, 1.6F, .84F);
                for (ServerPlayer player : server.players()) {
                    if (inCone(player.position(), anchor, direction, SHOUT_RADIUS, SHOUT_ANGLE_COS, 3.5)
                            && strike(player, 15F)) {
                        player.knockback(1.25, -direction.x, -direction.z);
                    }
                }
            }
            case QUAKE -> {
                telegraph(server);
                playSound(SoundEvents.GENERIC_EXPLODE.value(), 1.2F, .7F);
                for (ServerPlayer player : server.players()) {
                    if (inDisc(player.position(), anchor, QUAKE_RADIUS, 2.0) && player.onGround()
                            && strike(player, distanceTo(player) < 3.8F ? 30F : 13F)) {
                        player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 45, 1), this);
                    }
                }
            }
            case IMPLOSION, SINGULARITY -> {
                boolean singularity = current == Pose.SINGULARITY;
                double radius = singularity ? SINGULARITY_CORE : IMPLOSION_RADIUS;
                ring(server, anchor, radius, 34, VIOLET);
                server.sendParticles(ParticleTypes.REVERSE_PORTAL, anchor.x, anchor.y + .55, anchor.z, 46,
                        radius * .4, .45, radius * .4, .09);
                playSound(SoundEvents.ENDERMAN_TELEPORT, 1.5F, .65F);
                for (ServerPlayer player : server.players()) {
                    if (inDisc(player.position(), anchor, radius, 2.6) && strike(player, singularity ? 22F : 17F)) {
                        Vec3 pull = horizontal(anchor.subtract(player.position())).normalize().scale(.54);
                        player.push(pull.x, .14, pull.z);
                        player.hurtMarked = true;
                    }
                }
            }
            default -> {}
        }
    }

    private boolean strike(ServerPlayer player, float amount) {
        return combatPlayer(player) && getSensing().hasLineOfSight(player) && player.hurt(damageSources().mobAttack(this), amount);
    }

    private void pull(ServerLevel server) {
        for (ServerPlayer player : server.players()) {
            if (!combatPlayer(player) || !inDisc(player.position(), anchor, SINGULARITY_FIELD, 3)
                    || !getSensing().hasLineOfSight(player)) continue;
            Vec3 offset = horizontal(anchor.subtract(player.position()));
            if (offset.lengthSqr() < .08) continue;
            Vec3 pull = offset.normalize().scale(.17);
            player.push(pull.x, 0, pull.z);
            player.hurtMarked = true;
        }
    }

    private void volley(ServerLevel server) {
        Vec3 mouth = position().add(direction.scale(.8)).add(0, 4.77, 0);
        Vec3 side = new Vec3(-direction.z, 0, direction.x);
        int width = phase == 3 ? 2 : 1;
        for (int i = -width; i <= width; i++) {
            GatekeeperBolt bolt = JzaharContent.GATEKEEPER_BOLT.get().create(server);
            if (bolt == null) continue;
            bolt.setOwner(this);
            Vec3 origin = mouth.add(side.scale(i * .22));
            bolt.setPos(origin);
            Vec3 delta = shardAim.subtract(origin).normalize().add(side.scale(i * .085));
            bolt.shoot(delta.x, delta.y, delta.z, .82F, 0);
            server.addFreshEntity(bolt);
        }
        playSound(SoundEvents.WITHER_SHOOT, 1.2F, .9F);
    }

    static int phase(float health, float maxHealth) {
        float fraction = health / maxHealth;
        return fraction > .75F ? 0 : fraction > .5F ? 1 : fraction > .25F ? 2 : 3;
    }

    static boolean inDisc(Vec3 subject, Vec3 center, double radius, double vertical) {
        return Math.abs(subject.y - center.y) <= vertical
                && horizontal(subject.subtract(center)).lengthSqr() <= radius * radius;
    }

    static boolean inCone(Vec3 subject, Vec3 center, Vec3 direction, double radius, double cos, double vertical) {
        if (!inDisc(subject, center, radius, vertical)) return false;
        Vec3 delta = horizontal(subject.subtract(center));
        return delta.lengthSqr() < 1E-6 || delta.normalize().dot(horizontal(direction).normalize()) >= cos;
    }

    private static Vec3 horizontal(Vec3 value) { return new Vec3(value.x, 0, value.z); }

    @Override public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (arena != null) tag.putLong("GatekeeperArena", arena.asLong());
        tag.putInt("GatekeeperCast", serial);
    }

    @Override public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains("GatekeeperArena")) arena = BlockPos.of(tag.getLong("GatekeeperArena"));
        serial = tag.getInt("GatekeeperCast");
        cooldown = 36;
        select(Pose.IDLE);
    }
}
