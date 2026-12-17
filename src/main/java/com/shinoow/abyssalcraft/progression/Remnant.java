// SPDX-License-Identifier: LGPL-3.0-only
package com.shinoow.abyssalcraft.progression;

import com.shinoow.abyssalcraft.content.Content;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;

/** Basic legacy Remnant: leaves visitors alone and can be sheared once for eldritch scales. */
public final class Remnant extends PathfinderMob {
    private static final EntityDataAccessor<Boolean> SHEARED =
            SynchedEntityData.defineId(Remnant.class, EntityDataSerializers.BOOLEAN);
    private static final String SHEARED_TAG = "Sheared";

    public Remnant(EntityType<? extends PathfinderMob> type, Level level) {
        super(type, level);
    }

    static AttributeSupplier.Builder attributes() {
        return createMobAttributes().add(Attributes.MAX_HEALTH, 50).add(Attributes.ATTACK_DAMAGE, 10)
                .add(Attributes.MOVEMENT_SPEED, 0.25).add(Attributes.FOLLOW_RANGE, 64)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.2);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.15, false));
        goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.9));
        goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 8));
        goalSelector.addGoal(7, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new HurtByTargetGoal(this).setAlertOthers());
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder data) {
        super.defineSynchedData(data);
        data.define(SHEARED, false);
    }

    public boolean isSheared() {
        return entityData.get(SHEARED);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag data) {
        super.addAdditionalSaveData(data);
        data.putBoolean(SHEARED_TAG, isSheared());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag data) {
        super.readAdditionalSaveData(data);
        entityData.set(SHEARED, data.getBoolean(SHEARED_TAG));
    }

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack shears = player.getItemInHand(hand);
        if (!isAlive() || isSheared() || !shears.is(Items.SHEARS)) return super.mobInteract(player, hand);
        if (!level().isClientSide) {
            entityData.set(SHEARED, true);
            setPersistenceRequired();
            spawnAtLocation(new ItemStack(Content.item("eldritchscale"), 1 + random.nextInt(3)));
            shears.hurtAndBreak(5, player, getSlotForHand(hand));
            playSound(SoundEvents.SHEEP_SHEAR, 1F, 0.9F);
        }
        return InteractionResult.sidedSuccess(level().isClientSide);
    }
}
