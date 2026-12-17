// SPDX-License-Identifier: LGPL-3.0-only
package com.shinoow.abyssalcraft.entity;

import com.mojang.serialization.Codec;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.common.DeferredSpawnEggItem;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.event.entity.RegisterSpawnPlacementsEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Alternate late-game branch ported from the legacy shadow family. */
public final class DarkRealmContent {
    public static final String MOD_ID = "abyssalcraft";
    private static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(Registries.ENTITY_TYPE, MOD_ID);
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(MOD_ID);
    private static final DeferredRegister.DataComponents COMPONENTS =
            DeferredRegister.createDataComponents(Registries.DATA_COMPONENT_TYPE, MOD_ID);

    public static final DeferredHolder<EntityType<?>, EntityType<Sacthoth>> SACTHOTH =
            mob("shadowboss", Sacthoth::new, 1.2F, 3.8F, 16);
    public static final DeferredHolder<EntityType<?>, EntityType<ShadowKin>> SHADOW_MONSTER =
            mob("shadowmonster", (type, level) -> new ShadowKin(type, level, ShadowKin.Kind.MONSTER), 0.6F, 1.95F, 8);
    public static final DeferredHolder<EntityType<?>, EntityType<ShadowKin>> SHADOW_BEAST =
            mob("shadowbeast", (type, level) -> new ShadowKin(type, level, ShadowKin.Kind.BEAST), 1.0F, 2.8F, 8);
    public static final DeferredHolder<EntityType<?>, EntityType<ShadowKin>> SHADOW_GHOUL =
            mob("shadowghoul", (type, level) -> new ShadowKin(type, level, ShadowKin.Kind.GHOUL), 0.6F, 1.95F, 8);

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> HARVESTED_SOULS =
            COMPONENTS.registerComponentType("harvested_souls", b -> b.persistent(Codec.intRange(0, SoulReaper.MAX_SOULS))
                    .networkSynchronized(ByteBufCodecs.VAR_INT));
    public static final DeferredItem<SoulReaper> SOUL_REAPER = ITEMS.register("soulreaper",
            () -> new SoulReaper(new Item.Properties().attributes(SwordItem.createAttributes(SoulReaper.TIER, 3, -2.4F))));

    private static final List<DeferredItem<DeferredSpawnEggItem>> EGGS = List.of(
            egg("shadowboss", SACTHOTH, 0x160D2A, 0xECBFFF),
            egg("shadowmonster", SHADOW_MONSTER, 0x211637, 0xCF9FFC),
            egg("shadowbeast", SHADOW_BEAST, 0x201321, 0xFC97D9),
            egg("shadowghoul", SHADOW_GHOUL, 0x140F27, 0x91B6FB));

    private DarkRealmContent() {}

    public static void register(IEventBus modBus) {
        ENTITIES.register(modBus);
        ITEMS.register(modBus);
        COMPONENTS.register(modBus);
        modBus.addListener(DarkRealmContent::attributes);
        modBus.addListener(DarkRealmContent::placements);
        modBus.addListener(DarkRealmContent::creative);
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, SoulReaper::harvestOnDeath);
    }

    private static <M extends Mob> DeferredHolder<EntityType<?>, EntityType<M>> mob(
            String path, EntityType.EntityFactory<M> factory, float width, float height, int tracking) {
        return ENTITIES.register(path, () -> EntityType.Builder.<M>of(factory, MobCategory.MONSTER)
                .sized(width, height).fireImmune().clientTrackingRange(tracking).build(MOD_ID + ":" + path));
    }

    private static DeferredItem<DeferredSpawnEggItem> egg(String name,
            Supplier<? extends EntityType<? extends Mob>> type, int base, int spots) {
        return ITEMS.register(name + "_spawn_egg", () -> new DeferredSpawnEggItem(type, base, spots, new Item.Properties()));
    }

    private static void attributes(EntityAttributeCreationEvent e) {
        e.put(SACTHOTH.get(), Sacthoth.attributes().build());
        e.put(SHADOW_MONSTER.get(), ShadowKin.attributes(ShadowKin.Kind.MONSTER).build());
        e.put(SHADOW_BEAST.get(), ShadowKin.attributes(ShadowKin.Kind.BEAST).build());
        e.put(SHADOW_GHOUL.get(), ShadowKin.attributes(ShadowKin.Kind.GHOUL).build());
    }

    private static void placements(RegisterSpawnPlacementsEvent e) {
        for (var holder : List.of(SHADOW_MONSTER, SHADOW_BEAST, SHADOW_GHOUL)) {
            e.register(holder.get(), SpawnPlacementTypes.ON_GROUND,
                    Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Monster::checkMonsterSpawnRules,
                    RegisterSpawnPlacementsEvent.Operation.REPLACE);
        }
    }

    private static void creative(BuildCreativeModeTabContentsEvent e) {
        if (e.getTabKey().equals(tab("spawn_eggs"))) EGGS.forEach(entry -> e.accept(entry.get()));
        if (e.getTabKey().equals(tab("combat"))) e.accept(SOUL_REAPER.get());
    }

    private static ResourceKey<CreativeModeTab> tab(String key) {
        return ResourceKey.create(Registries.CREATIVE_MODE_TAB, ResourceLocation.withDefaultNamespace(key));
    }
}
