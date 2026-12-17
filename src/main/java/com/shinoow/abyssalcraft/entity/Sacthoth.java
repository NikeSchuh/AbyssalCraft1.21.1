// SPDX-License-Identifier: LGPL-3.0-only
package com.shinoow.abyssalcraft.entity;

import net.minecraft.core.BlockPos;
import java.util.ArrayList;
import java.util.List;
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
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

import static com.shinoow.abyssalcraft.entity.SacthothAttack.*;

/** Adapted from Shinoow's LGPL-3.0 EntitySacthoth for the modern entity API. */
public final class Sacthoth extends Monster {
    private static final EntityDataAccessor<Integer> STANCE =
            SynchedEntityData.defineId(Sacthoth.class, EntityDataSerializers.INT);
    private static final DustParticleOptions SWEEP_TELL = new DustParticleOptions(new Vector3f(.92F, .29F, .67F), 1.18F);
    private static final DustParticleOptions RIFT_TELL = new DustParticleOptions(new Vector3f(.43F, .61F, 1.0F), 1.12F);
    private static final double BLIND_RANGE = 30.0;

    private final ServerBossEvent bar = new ServerBossEvent(
            getDisplayName(), BossEvent.BossBarColor.BLUE, BossEvent.BossBarOverlay.PROGRESS);
    private Frame frame = Frame.READY;
    private Move previous = Move.NONE;
    private int cooldown = 65;
    private Plan plan;

    private record Plan(Vec3 eye, Vec3 ground, Vec3 direction, List<Vec3> rifts) {}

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
        builder.define(STANCE, Frame.READY.encode());
    }

    public Frame attackFrame() {
        return Frame.decode(entityData.get(STANCE));
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.12, true) {
            @Override
            public boolean canUse() {
                return frame.phase() == Phase.READY && super.canUse();
            }
            @Override
            public boolean canContinueToUse() {
                return frame.phase() == Phase.READY && super.canContinueToUse();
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
                && frame.phase() == Phase.READY && tryShadowStep(server, position(), 4)) return false;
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
        super.die(source);
        if (isDeadOrDying()) bar.removeAllPlayers();
    }

    @Override
    protected void dropAllDeathLoot(ServerLevel server, DamageSource source) {
        super.dropAllDeathLoot(server, source);
        if (!isNoAi()) releaseShadows(server);
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (!(level() instanceof ServerLevel server) || !isAlive()) return;
        updateBar();
        if (isNoAi()) {
            if (frame.phase() != Phase.READY) finishSpecial();
            return;
        }
        if (cooldown > 0) cooldown--;
        LivingEntity target = getTarget();
        if (frame.phase() == Phase.READY && tickCount % 80 == 0) spreadDarkness(server);

        if (frame.phase() != Phase.READY) {
            navigation.stop();
            getMoveControl().setWantedPosition(getX(), getY(), getZ(), 0.0);
            Vec3 velocity = getDeltaMovement();
            setDeltaMovement(0.0, velocity.y, 0.0);
            if (plan != null && frame.phase() != Phase.RECOVER) {
                Vec3 lookPoint = plan.eye.add(plan.direction.scale(8));
                getLookControl().setLookAt(lookPoint.x, lookPoint.y, lookPoint.z, 65.0F, 65.0F);
            }
            tickSpecial(server);
            return;
        }
        if (target == null || !target.isAlive()
                || target instanceof Player p && (p.isCreative() || p.isSpectator())) return;
        double distance = distanceToSqr(target);
        boolean sight = getSensing().hasLineOfSight(target);
        if (tickCount % 85 == 0 && distance < 38 * 38 && (distance > 16 * 16 || (!sight && distance > 7 * 7))) {
            tryShadowStep(server, target.position(), 5);
            return;
        }
        if (cooldown == 0 && sight) {
            Move move = chooseNext(previous, distance);
            if (move != Move.NONE) beginSpecial(server, move, target);
        }
    }

    void beginSpecial(ServerLevel server, Move move, LivingEntity target) {
        if (frame.phase() != Phase.READY) return;
        Vec3 eye = getEyePosition();
        Vec3 ground = position();
        Vec3 direction = move == Move.BREATH ? ShadowFlame.aim(this, target)
                : flatDirection(ground, target.position(), getLookAngle());
        List<Vec3> rifts = move == Move.RIFT ? plotRifts(server, target.position(), direction) : List.of();
        if (move == Move.RIFT && rifts.isEmpty()) {
            cooldown = 20;
            return;
        }
        navigation.stop();
        plan = new Plan(eye, ground, direction, rifts);
        previous = move;
        publish(Frame.start(move));
        showTell(server, 0);
        switch (move) {
            case BREATH -> playSound(SoundEvents.WITHER_AMBIENT, .85F, .64F);
            case SWEEP -> playSound(SoundEvents.IRON_GOLEM_ATTACK, .88F, .61F);
            case RIFT -> playSound(SoundEvents.RESPAWN_ANCHOR_CHARGE, .9F, .73F);
            default -> { }
        }
    }

    void tickSpecial(ServerLevel server) {
        if (frame.phase() == Phase.READY || plan == null) return;
        Frame next = frame.next();
        if (next.phase() == Phase.READY) {
            finishSpecial();
            return;
        }
        publish(next);
        if (frame.phase() == Phase.WINDUP && frame.tick() % 6 == 0) showTell(server, frame.tick());
        if (!frame.impacts()) return;
        switch (frame.move()) {
            case BREATH -> ShadowFlame.burst(server, this, plan.eye, plan.direction, FLAME_RANGE, 9.0F, 105);
            case SWEEP -> hitSweep(server);
            case RIFT -> hitRifts(server);
            default -> { }
        }
    }

    private void finishSpecial() {
        plan = null;
        cooldown = getHealth() < getMaxHealth() * .5F ? 35 : 55;
        publish(Frame.READY);
    }

    private void publish(Frame next) {
        frame = next;
        entityData.set(STANCE, next.encode());
    }

    private List<Vec3> plotRifts(ServerLevel server, Vec3 at, Vec3 direction) {
        Vec3 perpendicular = new Vec3(-direction.z, 0, direction.x);
        List<Vec3> marks = new ArrayList<>(3);
        for (int i = -1; i <= 1; i++) {
            Vec3 sample = at.add(perpendicular.scale(i * RIFT_SPACING));
            if (!server.hasChunkAt(BlockPos.containing(sample))) continue;
            HitResult floor = server.clip(new ClipContext(sample.add(0, 1.75, 0), sample.add(0, -3.25, 0),
                    ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
            if (floor instanceof BlockHitResult hit && hit.getType() == HitResult.Type.BLOCK
                    && hit.getDirection() == net.minecraft.core.Direction.UP
                    && Math.abs(hit.getLocation().y - at.y) < 1.5) {
                marks.add(hit.getLocation());
            }
        }
        return List.copyOf(marks);
    }

    private void showTell(ServerLevel server, int tick) {
        switch (frame.move()) {
            case BREATH -> ShadowFlame.tell(server, plan.eye, plan.direction, FLAME_RANGE);
            case SWEEP -> {
                for (int point = 0; point <= 16; ++point) {
                    double theta = (point / 8.0 - 1.0) * SWEEP_HALF_ANGLE;
                    spark(server, SWEEP_TELL, sweepEdge(plan.ground, plan.direction, theta, SWEEP_RADIUS));
                }
                for (int point = 1; point <= 4; point++) {
                    double r = point * SWEEP_RADIUS / 5;
                    spark(server, SWEEP_TELL, sweepEdge(plan.ground, plan.direction, SWEEP_HALF_ANGLE, r));
                    spark(server, SWEEP_TELL, sweepEdge(plan.ground, plan.direction, -SWEEP_HALF_ANGLE, r));
                }
            }
            case RIFT -> {
                for (Vec3 mark : plan.rifts) {
                    for (int dot = 0; dot < 14; dot++) {
                        double theta = dot * Math.TAU / 14.0;
                        spark(server, RIFT_TELL, mark.add(Math.cos(theta) * RIFT_RADIUS, 0, Math.sin(theta) * RIFT_RADIUS));
                    }
                    server.sendParticles(ParticleTypes.REVERSE_PORTAL, mark.x, mark.y + .28, mark.z,
                            2 + tick / 12, .23, .19, .23, .015);
                }
            }
            default -> { }
        }
    }

    private static void spark(ServerLevel server, DustParticleOptions color, Vec3 point) {
        server.sendParticles(color, point.x, point.y + .16, point.z, 1, .02, .02, .02, 0);
    }

    private void hitSweep(ServerLevel server) {
        playSound(SoundEvents.PLAYER_ATTACK_SWEEP, 1.3F, .66F);
        for (int point = 0; point <= 16; ++point) {
            double theta = (point / 8.0 - 1.0) * SWEEP_HALF_ANGLE;
            Vec3 place = sweepEdge(plan.ground, plan.direction, theta, SWEEP_RADIUS * .92);
            server.sendParticles(ParticleTypes.SWEEP_ATTACK, place.x, place.y + .57, place.z, 1, 0, 0, 0, 0);
        }
        Vec3 origin = plan.ground.add(0, .8, 0);
        for (Player p : server.getEntitiesOfClass(Player.class, AABB.ofSize(plan.ground, 12, 4, 12),
                Sacthoth::canHit)) {
            Vec3 center = p.position().add(0, p.getBbHeight() * .5, 0);
            if (insideSweep(p.position(), plan.ground, plan.direction) && visible(server, origin, center)
                    && p.hurt(server.damageSources().mobAttack(this), 12.0F)) {
                p.knockback(.75, plan.ground.x - p.getX(), plan.ground.z - p.getZ());
            }
        }
    }

    private void hitRifts(ServerLevel server) {
        playSound(SoundEvents.RESPAWN_ANCHOR_DEPLETE.value(), 1.25F, .58F);
        for (Vec3 mark : plan.rifts) {
            server.sendParticles(ParticleTypes.REVERSE_PORTAL, mark.x, mark.y + .65, mark.z, 28, .62, .5, .62, .08);
            server.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, mark.x, mark.y + .4, mark.z, 15, .55, .25, .55, .025);
        }
        for (Player p : server.getEntitiesOfClass(Player.class, AABB.ofSize(plan.ground, 42, 18, 42), Sacthoth::canHit)) {
            for (Vec3 mark : plan.rifts) {
                if (!insideRift(p.position(), mark)
                        || !visible(server, mark.add(0, .24, 0), p.position().add(0, .62, 0))) continue;
                if (p.hurt(server.damageSources().mobAttack(this), 10.0F)) {
                    p.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 60), this);
                }
                break; // Overlapping marks cannot deal the same strike twice.
            }
        }
    }

    private boolean visible(ServerLevel server, Vec3 start, Vec3 end) {
        return server.clip(new ClipContext(start, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this))
                .getType() == HitResult.Type.MISS;
    }

    private static boolean canHit(Player player) {
        return player.isAlive() && !player.isCreative() && !player.isSpectator();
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
                player.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 43, 0, true, false), this);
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

}
