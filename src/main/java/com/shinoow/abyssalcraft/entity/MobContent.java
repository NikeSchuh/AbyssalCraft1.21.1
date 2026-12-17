package com.shinoow.abyssalcraft.entity;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.DeferredSpawnEggItem;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.event.entity.RegisterSpawnPlacementsEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.List;
import java.util.function.Supplier;

/** Initial mob tranche. Legacy resource paths match Shinoow/AbyssalCraft EntityHandler. */
public final class MobContent {
    public static final String MOD_ID = "abyssalcraft";
    private static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(Registries.ENTITY_TYPE, MOD_ID);
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(MOD_ID);

    public static final DeferredHolder<EntityType<?>, EntityType<AbyssalZombie>> ABYSSAL_ZOMBIE =
            mob("abyssalzombie", AbyssalZombie::new, 0.6F, 1.95F, 8);
    public static final DeferredHolder<EntityType<?>, EntityType<DepthsGhoul>> DEPTHS_GHOUL =
            mob("depthsghoul", DepthsGhoul::new, 0.67F, 1.95F, 8);
    public static final DeferredHolder<EntityType<?>, EntityType<LesserShoggoth>> LESSER_SHOGGOTH =
            mob("lessershoggoth", LesserShoggoth::new, 1.18F, 1.18F, 8);
    public static final DeferredHolder<EntityType<?>, EntityType<ShadowCreature>> SHADOW_CREATURE =
            mob("shadowcreature", ShadowCreature::new, 0.6F, 1.8F, 8);
    public static final DeferredHolder<EntityType<?>, EntityType<DragonMinion>> DRAGON_MINION =
            mob("dragonminion", DragonMinion::new, 1.05F, 0.6F, 12);
    public static final DeferredHolder<EntityType<?>, EntityType<Asorah>> ASORAH =
            mob("dragonboss", Asorah::new, 2.8F, 1.4F, 16);

    public static final DeferredItem<Item> CORALIUM_FLESH = ITEMS.registerSimpleItem("corflesh");
    public static final DeferredItem<Item> ABYSSAL_GHOUL_FLESH = ITEMS.registerSimpleItem("abyssal_ghoul_flesh");
    public static final DeferredItem<Item> SHOGGOTH_FLESH = ITEMS.registerSimpleItem("shoggothflesh_overworld");
    public static final DeferredItem<Item> EYE_OF_THE_ABYSS = ITEMS.registerSimpleItem("eoa", new Item.Properties().stacksTo(1));

    private static final List<DeferredItem<DeferredSpawnEggItem>> EGGS = List.of(
            egg("abyssalzombie", ABYSSAL_ZOMBIE, 0x29675C, 0xA1D49E),
            egg("depthsghoul", DEPTHS_GHOUL, 0x1B3546, 0x71D8C0),
            egg("lessershoggoth", LESSER_SHOGGOTH, 0x16312D, 0x91D251),
            egg("shadowcreature", SHADOW_CREATURE, 0x170F28, 0xD6DBFC),
            egg("dragonminion", DRAGON_MINION, 0x3B4D63, 0xA2D8D6),
            egg("dragonboss", ASORAH, 0x173F4B, 0x70D7DF)
    );

    public static void register(IEventBus modBus) {
        ENTITIES.register(modBus);
        ITEMS.register(modBus);
        modBus.addListener(MobContent::attributes);
        modBus.addListener(MobContent::placements);
        modBus.addListener(MobContent::creative);
    }

    private static <M extends Mob> DeferredHolder<EntityType<?>, EntityType<M>> mob(
            String path, EntityType.EntityFactory<M> factory, float width, float height, int range) {
        return ENTITIES.register(path, () -> EntityType.Builder.<M>of(factory, MobCategory.MONSTER)
                .sized(width, height)
                .clientTrackingRange(range)
                .build(MOD_ID + ":" + path));
    }

    private static DeferredItem<DeferredSpawnEggItem> egg(String name,
            Supplier<? extends EntityType<? extends Mob>> type, int base, int spot) {
        return ITEMS.register(name + "_spawn_egg", () -> new DeferredSpawnEggItem(type, base, spot, new Item.Properties()));
    }

    private static void attributes(EntityAttributeCreationEvent event) {
        event.put(ABYSSAL_ZOMBIE.get(), AbyssalZombie.attributes().build());
        event.put(DEPTHS_GHOUL.get(), DepthsGhoul.attributes().build());
        event.put(LESSER_SHOGGOTH.get(), LesserShoggoth.attributes().build());
        event.put(SHADOW_CREATURE.get(), ShadowCreature.attributes().build());
        event.put(DRAGON_MINION.get(), DragonMinion.attributes().build());
        event.put(ASORAH.get(), Asorah.attributes().build());
    }

    private static void placements(RegisterSpawnPlacementsEvent event) {
        event.register(ABYSSAL_ZOMBIE.get(), SpawnPlacementTypes.ON_GROUND,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Monster::checkMonsterSpawnRules,
                RegisterSpawnPlacementsEvent.Operation.REPLACE);
        event.register(DEPTHS_GHOUL.get(), SpawnPlacementTypes.ON_GROUND,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Monster::checkMonsterSpawnRules,
                RegisterSpawnPlacementsEvent.Operation.REPLACE);
        event.register(SHADOW_CREATURE.get(), SpawnPlacementTypes.ON_GROUND,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Monster::checkMonsterSpawnRules,
                RegisterSpawnPlacementsEvent.Operation.REPLACE);
        event.register(LESSER_SHOGGOTH.get(), SpawnPlacementTypes.ON_GROUND,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Monster::checkMonsterSpawnRules,
                RegisterSpawnPlacementsEvent.Operation.REPLACE);
    }

    private static void creative(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey().equals(tab("spawn_eggs"))) {
            EGGS.forEach(entry -> event.accept(entry.get()));
        }
        if (event.getTabKey().equals(tab("ingredients"))) {
            event.accept(CORALIUM_FLESH.get());
            event.accept(ABYSSAL_GHOUL_FLESH.get());
            event.accept(SHOGGOTH_FLESH.get());
            event.accept(EYE_OF_THE_ABYSS.get());
        }
    }

    private static ResourceKey<CreativeModeTab> tab(String path) {
        return ResourceKey.create(Registries.CREATIVE_MODE_TAB, ResourceLocation.withDefaultNamespace(path));
    }

    private MobContent() {}
}
