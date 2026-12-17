// SPDX-License-Identifier: LGPL-3.0-only
package com.shinoow.abyssalcraft.entity;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ThrowableItemProjectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;

/** A non-destructive equivalent of the Gatekeeper's legacy wither-skull barrage. */
public final class GatekeeperBolt extends ThrowableItemProjectile {
    public GatekeeperBolt(EntityType<? extends GatekeeperBolt> type, Level level) {
        super(type, level);
        setNoGravity(true);
    }

    @Override protected Item getDefaultItem() { return Items.ECHO_SHARD; }

    @Override public void tick() {
        super.tick();
        if (level().isClientSide) {
            level().addParticle(ParticleTypes.SOUL_FIRE_FLAME, getX(), getY(), getZ(), 0, 0, 0);
        } else if (tickCount >= 100) {
            discard();
        }
    }

    @Override protected boolean canHitEntity(Entity entity) {
        return !(entity instanceof Jzahar) && super.canHitEntity(entity);
    }

    @Override protected void onHitEntity(EntityHitResult hit) {
        super.onHitEntity(hit);
        if (!level().isClientSide && hit.getEntity() instanceof LivingEntity victim && !(victim instanceof Jzahar)) {
            Entity owner = getOwner();
            if (victim.hurt(damageSources().indirectMagic(this, owner), 8.0F)) {
                victim.addEffect(new MobEffectInstance(MobEffects.WITHER, 60), owner);
            }
        }
    }

    @Override protected void onHit(HitResult hit) {
        super.onHit(hit);
        if (level() instanceof ServerLevel server) {
            server.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, getX(), getY(), getZ(), 9, .18, .18, .18, .015);
            playSound(SoundEvents.SOUL_ESCAPE.value(), .75F, .95F);
            discard();
        }
    }
}
