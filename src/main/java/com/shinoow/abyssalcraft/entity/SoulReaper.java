// SPDX-License-Identifier: LGPL-3.0-only
package com.shinoow.abyssalcraft.entity;

import com.shinoow.abyssalcraft.content.Content;
import java.util.List;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;

/**
 * Modern component-backed adaptation of Shinoow's ItemSoulReaper.
 * Legacy milestone thresholds retained; each qualifying direct melee kill is counted once.
 */
public final class SoulReaper extends SwordItem {
    static final int MAX_SOULS = 1000;
    static final Tier TIER = new Tier() {
        @Override public int getUses() { return 2000; }
        @Override public float getSpeed() { return 1.0F; }
        @Override public float getAttackDamageBonus() { return 26.0F; }
        @Override public int getEnchantmentValue() { return 0; }
        @Override public Ingredient getRepairIngredient() { return Ingredient.of(Content.item("shadowgem")); }
        @Override public TagKey<Block> getIncorrectBlocksForDrops() {
            return TagKey.create(Registries.BLOCK, ResourceLocation.withDefaultNamespace("incorrect_for_wooden_tool"));
        }
    };

    SoulReaper(Properties settings) { super(TIER, settings); }

    static int souls(ItemStack stack) {
        return Math.clamp(stack.getOrDefault(DarkRealmContent.HARVESTED_SOULS.get(), 0), 0, MAX_SOULS);
    }

    static void harvestOnDeath(LivingDeathEvent event) {
        LivingEntity victim = event.getEntity();
        var source = event.getSource();
        if (event.isCanceled() || victim.level().isClientSide
                || !(source.is(DamageTypes.PLAYER_ATTACK) || source.is(DamageTypes.MOB_ATTACK))
                || !(source.getEntity() instanceof LivingEntity attacker)
                || source.getDirectEntity() != attacker || attacker == victim) {
            return;
        }
        // A sweep has a modern player-attack source as well; its genuine kills count.
        ItemStack stack = attacker.getMainHandItem();
        if (stack.is(DarkRealmContent.SOUL_REAPER.get()) && souls(stack) < MAX_SOULS) {
            stack.set(DarkRealmContent.HARVESTED_SOULS.get(), souls(stack) + 1);
        }
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        super.appendHoverText(stack, context, lines, flag);
        lines.add(Component.translatable("tooltip.abyssalcraft.soulreaper", souls(stack), MAX_SOULS));
    }

    @Override
    public void inventoryTick(ItemStack stack, Level level, Entity entity, int slot, boolean selected) {
        if (level.isClientSide || !selected || !(entity instanceof LivingEntity holder) || holder.tickCount % 10 != 0) return;
        int n = souls(stack);
        if (n >= 60) buff(holder, MobEffects.DAMAGE_BOOST, n >= 500 ? 2 : n >= 125 ? 1 : 0);
        if (n >= 125) buff(holder, MobEffects.MOVEMENT_SPEED, n >= 1000 ? 2 : n >= 500 ? 1 : 0);
        if (n >= 250) buff(holder, MobEffects.DAMAGE_RESISTANCE, 0);
        if (n >= 500) buff(holder, MobEffects.FIRE_RESISTANCE, 0);
        if (n >= 1000) {
            buff(holder, MobEffects.SATURATION, 0);
            if (!holder.hasEffect(MobEffects.HEALTH_BOOST)) {
                holder.addEffect(new MobEffectInstance(MobEffects.HEALTH_BOOST, 1200, 2, false, false));
            }
        }
    }

    private static void buff(LivingEntity holder, Holder<MobEffect> effect, int amplifier) {
        var current = holder.getEffect(effect);
        if (current == null || current.getAmplifier() < amplifier
                || (current.getAmplifier() == amplifier && current.getDuration() <= 11)) {
            holder.addEffect(new MobEffectInstance(effect, 20, amplifier, false, false));
        }
    }
}
