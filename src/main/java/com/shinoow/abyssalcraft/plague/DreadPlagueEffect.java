// SPDX-License-Identifier: LGPL-3.0-only
package com.shinoow.abyssalcraft.plague;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;

final class DreadPlagueEffect extends MobEffect {
    DreadPlagueEffect() {
        super(MobEffectCategory.HARMFUL, 0xAD1313);
        addAttributeModifier(Attributes.MOVEMENT_SPEED, DreadPlagueContent.id("plague_slow"),
                AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL, level -> -0.10 * Math.min(level + 1, 2));
    }

    @Override public boolean shouldApplyEffectTickThisTick(int duration, int amplifier) {
        return true;
    }

    @Override public boolean applyEffectTick(LivingEntity victim, int amplifier) {
        if (!(victim.level() instanceof ServerLevel level) || !victim.isAlive()
                || victim instanceof Player player && player.isSpectator()) return true;

        // A visible, predictable magical ailment rather than frame- or RNG-based damage.
        int elapsed = victim.tickCount;
        int damagePeriod = amplifier > 0 ? 20 : 40;
        if (elapsed % damagePeriod == 0 && victim.getHealth() > 1.0F) {
            victim.hurt(level.damageSources().magic(), 1);
            if (victim instanceof Player player) player.causeFoodExhaustion(0.25F);
        }
        if (amplifier > 0 && elapsed % DreadBiomeSpread.PULSE_TICKS == 0) {
            DreadBiomeSpread.pulse(level, victim);
        }
        return true;
    }
}
