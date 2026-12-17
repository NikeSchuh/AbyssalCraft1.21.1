// SPDX-License-Identifier: LGPL-3.0-only
package com.shinoow.abyssalcraft.plague;

import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.GameRules;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.MobEffectEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Fictional status effect and per-save controls. No spread exists without an active stage-II effect. */
public final class DreadPlagueContent {
    public static final String MOD_ID = "abyssalcraft";
    private static final DeferredRegister<MobEffect> EFFECTS = DeferredRegister.create(Registries.MOB_EFFECT, MOD_ID);
    public static final DeferredHolder<MobEffect, DreadPlagueEffect> DREAD_PLAGUE =
            EFFECTS.register("dplague", DreadPlagueEffect::new);
    public static final GameRules.Key<GameRules.BooleanValue> BIOME_SPREAD = GameRules.register(
            "dreadPlagueBiomeSpread", GameRules.Category.UPDATES, GameRules.BooleanValue.create(true));
    private static final TagKey<EntityType<?>> IMMUNE = TagKey.create(Registries.ENTITY_TYPE, id("dread_plague_immune"));

    private DreadPlagueContent() {}

    static ResourceLocation id(String key) {
        return ResourceLocation.fromNamespaceAndPath(MOD_ID, key);
    }

    public static void register(IEventBus modBus) {
        EFFECTS.register(modBus);
        NeoForge.EVENT_BUS.addListener(DreadPlagueContent::checkImmunity);
        NeoForge.EVENT_BUS.addListener(DreadPlagueContent::startEpisode);
    }

    /** Authoritative boss/combat hook. Amplifier 0 is stage I, amplifier 1 is stage II. */
    public static boolean apply(LivingEntity victim, int durationTicks, int amplifier) {
        if (!(victim.level() instanceof ServerLevel) || !victim.isAlive() || durationTicks <= 0
                || ignoredPlayer(victim) || victim.getType().is(IMMUNE)) return false;
        return victim.addEffect(new MobEffectInstance(effect(), Math.min(durationTicks, 20 * 60 * 8),
                Mth.clamp(amplifier, 0, 1), false, true, true));
    }

    public static Holder<MobEffect> effect() {
        return BuiltInRegistries.MOB_EFFECT.getHolderOrThrow(DREAD_PLAGUE.getKey());
    }

    private static boolean ignoredPlayer(LivingEntity entity) {
        return entity instanceof Player player && (player.isCreative() || player.isSpectator());
    }

    private static void checkImmunity(MobEffectEvent.Applicable event) {
        if (event.getEffectInstance().getEffect().is(DREAD_PLAGUE.getKey())
                && event.getEntity().getType().is(IMMUNE)) {
            event.setResult(MobEffectEvent.Applicable.Result.DO_NOT_APPLY);
        }
    }

    private static void startEpisode(MobEffectEvent.Added event) {
        var old = event.getOldEffectInstance();
        if (event.getEntity().level() instanceof ServerLevel && event.getEffectInstance().getEffect().is(DREAD_PLAGUE.getKey())
                && (old == null || (old.getAmplifier() == 0 && event.getEffectInstance().getAmplifier() > 0))) {
            // A refresh of a current stage-II effect cannot move or refill its patch.
            DreadBiomeSpread.clearEpisode(event.getEntity());
        }
    }

}
