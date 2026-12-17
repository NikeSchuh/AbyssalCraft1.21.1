package com.shinoow.abyssalcraft.entity;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.DeferredSpawnEggItem;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.minecraft.world.item.Item;

public final class ChagarothContent {
    public static final String MOD_ID = "abyssalcraft";
    private static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(Registries.ENTITY_TYPE, MOD_ID);
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(MOD_ID);

    public static final DeferredHolder<EntityType<?>, EntityType<Chagaroth>> CHAGAROTH =
            ENTITIES.register("chagaroth", () -> EntityType.Builder.<Chagaroth>of(Chagaroth::new, MobCategory.MONSTER)
                    .sized(2.25F, 4.5F).fireImmune().clientTrackingRange(10).build(MOD_ID + ":chagaroth"));
    public static final DeferredHolder<EntityType<?>, EntityType<DreadCharge>> DREAD_CHARGE =
            ENTITIES.register("dreadedcharge", () -> EntityType.Builder.<DreadCharge>of(DreadCharge::new, MobCategory.MISC)
                    .sized(0.42F, 0.42F).noSave().clientTrackingRange(8).updateInterval(2).build(MOD_ID + ":dreadedcharge"));
    private static final DeferredItem<DeferredSpawnEggItem> EGG = ITEMS.register("chagaroth_spawn_egg",
            () -> new DeferredSpawnEggItem(CHAGAROTH, 0x60132A, 0xEE694D, new Item.Properties()));

    public static void register(IEventBus modBus) {
        ENTITIES.register(modBus);
        ITEMS.register(modBus);
        modBus.addListener(ChagarothContent::attributes);
        modBus.addListener(ChagarothContent::creative);
    }

    private static void attributes(EntityAttributeCreationEvent event) {
        event.put(CHAGAROTH.get(), Chagaroth.attributes().build());
    }

    private static void creative(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey().equals(ResourceKey.create(Registries.CREATIVE_MODE_TAB,
                ResourceLocation.withDefaultNamespace("spawn_eggs")))) {
            event.accept(EGG.get());
        }
    }

    private ChagarothContent() {}
}
