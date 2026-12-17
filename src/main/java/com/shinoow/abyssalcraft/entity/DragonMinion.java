package com.shinoow.abyssalcraft.entity;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.monster.Phantom;
import net.minecraft.world.level.Level;

/** A swift spectral escort. A living escort can be consumed by Asorah. */
public final class DragonMinion extends Phantom {
    public DragonMinion(EntityType<? extends DragonMinion> type, Level level) {
        super(type, level);
        xpReward = 8;
    }

    static AttributeSupplier.Builder attributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 18.0)
                .add(Attributes.ATTACK_DAMAGE, 5.0)
                .add(Attributes.FLYING_SPEED, 0.25)
                .add(Attributes.FOLLOW_RANGE, 32.0);
    }

    @Override
    protected boolean isSunBurnTick() {
        return false;
    }
}
