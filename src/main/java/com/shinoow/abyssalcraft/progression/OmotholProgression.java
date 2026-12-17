// SPDX-License-Identifier: LGPL-3.0-only
package com.shinoow.abyssalcraft.progression;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.DeferredSpawnEggItem;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.event.entity.RegisterSpawnPlacementsEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Late-campaign acquisition registrations separate from the shared block and item catalogue. */
public final class OmotholProgression {
    public static final String MOD_ID = "abyssalcraft";
    private static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(Registries.ENTITY_TYPE, MOD_ID);
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(MOD_ID);
    public static final DeferredHolder<EntityType<?>, EntityType<Remnant>> REMNANT =
            ENTITIES.register("remnant", () -> EntityType.Builder.<Remnant>of(Remnant::new, MobCategory.CREATURE)
                    .sized(0.65F, 2.0F).clientTrackingRange(10).build(MOD_ID + ":remnant"));
    private static final DeferredHolder<Item, DeferredSpawnEggItem> EGG = ITEMS.register("remnant_spawn_egg",
            () -> new DeferredSpawnEggItem(REMNANT, 0x454161, 0x9DE1BC, new Item.Properties()));

    private OmotholProgression() {}

    public static void register(IEventBus modBus) {
        ENTITIES.register(modBus);
        ITEMS.register(modBus);
        modBus.addListener((EntityAttributeCreationEvent e) -> e.put(REMNANT.get(), Remnant.attributes().build()));
        modBus.addListener((RegisterSpawnPlacementsEvent e) -> e.register(REMNANT.get(),
                SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                Mob::checkMobSpawnRules, RegisterSpawnPlacementsEvent.Operation.REPLACE));
        modBus.addListener((BuildCreativeModeTabContentsEvent e) -> {
            if (e.getTabKey().equals(CreativeModeTabs.SPAWN_EGGS)) e.accept(EGG.get());
        });
    }
}
