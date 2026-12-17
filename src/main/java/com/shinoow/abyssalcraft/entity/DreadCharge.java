package com.shinoow.abyssalcraft.entity;

import com.shinoow.abyssalcraft.plague.DreadPlagueContent;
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

/** Dread projectile: dissipates on solid cover, deals no terrain damage. */
public final class DreadCharge extends ThrowableItemProjectile {
    private static final int MAX_LIFETIME = 100;

    public DreadCharge(EntityType<? extends DreadCharge> type, Level level) {
        super(type, level);
        setNoGravity(true);
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) {
            level().addParticle(ParticleTypes.CRIMSON_SPORE, getX(), getY(), getZ(), 0.0, 0.0, 0.0);
        } else if (tickCount >= MAX_LIFETIME) {
            discard();
        }
    }

    @Override
    protected boolean canHitEntity(Entity entity) {
        return !(entity instanceof Chagaroth) && super.canHitEntity(entity);
    }

    @Override
    protected Item getDefaultItem() {
        return Items.MAGMA_CREAM;
    }

    @Override
    protected void onHitEntity(EntityHitResult hit) {
        super.onHitEntity(hit);
        if (!level().isClientSide && hit.getEntity() instanceof LivingEntity victim && !(victim instanceof Chagaroth)) {
            Entity owner = getOwner();
            boolean harmed = victim.hurt(damageSources().indirectMagic(this, owner), 8.0F);
            if (harmed) {
                victim.addEffect(new MobEffectInstance(MobEffects.WITHER, 60), owner);
                DreadPlagueContent.apply(victim, 200, 0);
            }
        }
    }

    @Override
    protected void onHit(HitResult hit) {
        super.onHit(hit);
        if (level() instanceof ServerLevel server) {
            server.sendParticles(ParticleTypes.SMALL_FLAME, getX(), getY(), getZ(), 11, 0.2, 0.2, 0.2, 0.02);
            playSound(SoundEvents.FIRE_EXTINGUISH, 0.45F, 1.05F);
            discard();
        }
    }
}
