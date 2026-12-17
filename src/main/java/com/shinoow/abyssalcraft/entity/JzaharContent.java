// SPDX-License-Identifier: LGPL-3.0-only
package com.shinoow.abyssalcraft.entity;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.Item;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.DeferredSpawnEggItem;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class JzaharContent {
    public static final String MOD_ID = "abyssalcraft";
    private static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(Registries.ENTITY_TYPE, MOD_ID);
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(MOD_ID);

    public static final DeferredHolder<EntityType<?>, EntityType<Jzahar>> JZAHAR =
            ENTITIES.register("jzahar", () -> EntityType.Builder.<Jzahar>of(Jzahar::new, MobCategory.MONSTER)
                    .sized(1.5F, 5.7F).fireImmune().clientTrackingRange(12).build("abyssalcraft:jzahar"));
    public static final DeferredHolder<EntityType<?>, EntityType<GatekeeperBolt>> GATEKEEPER_BOLT =
            ENTITIES.register("gatekeeper_bolt", () -> EntityType.Builder.<GatekeeperBolt>of(GatekeeperBolt::new, MobCategory.MISC)
                    .sized(0.35F, 0.35F).noSave().clientTrackingRange(8).updateInterval(2).build("abyssalcraft:gatekeeper_bolt"));
    private static final DeferredItem<DeferredSpawnEggItem> EGG = ITEMS.register("jzahar_spawn_egg",
            () -> new DeferredSpawnEggItem(JZAHAR, 0x141C35, 0x66D5D4, new Item.Properties()));

    private JzaharContent() {}

    public static void register(IEventBus modBus) {
        ENTITIES.register(modBus);
        ITEMS.register(modBus);
        modBus.addListener(JzaharContent::attributes);
        modBus.addListener(JzaharContent::creative);
    }

    private static void attributes(EntityAttributeCreationEvent event) {
        event.put(JZAHAR.get(), Jzahar.attributes().build());
    }

    private static void creative(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey().equals(ResourceKey.create(Registries.CREATIVE_MODE_TAB,
                ResourceLocation.withDefaultNamespace("spawn_eggs")))) {
            event.accept(EGG.get());
        }
    }
}
