// SPDX-License-Identifier: LGPL-3.0-only
package com.shinoow.abyssalcraft.ritual;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.items.wrapper.SidedInvWrapper;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class TransmutatorContent {
    public static final String MOD_ID = "abyssalcraft";
    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(MOD_ID);
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(MOD_ID);
    private static final DeferredRegister<BlockEntityType<?>> ENTITIES =
            DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, MOD_ID);
    private static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(Registries.MENU, MOD_ID);

    static final DeferredHolder<net.minecraft.world.level.block.Block, TransmutatorBlock> BLOCK = BLOCKS.register(
            "transmutator", () -> new TransmutatorBlock(BlockBehaviour.Properties.of().strength(2.5F, 12F)
                    .requiresCorrectToolForDrops().lightLevel(state -> state.getValue(TransmutatorBlock.LIT) ? 13 : 0)));
    public static final DeferredHolder<Item, BlockItem> ITEM = ITEMS.register(
            "transmutator", () -> new BlockItem(BLOCK.get(), new Item.Properties()));
    static final DeferredHolder<BlockEntityType<?>, BlockEntityType<TransmutatorBlockEntity>> ENTITY =
            ENTITIES.register("transmutator", () -> BlockEntityType.Builder.of(TransmutatorBlockEntity::new, BLOCK.get()).build(null));
    static final DeferredHolder<MenuType<?>, MenuType<TransmutatorMenu>> MENU =
            MENUS.register("transmutator", () -> new MenuType<>(TransmutatorMenu::new, FeatureFlags.DEFAULT_FLAGS));

    private TransmutatorContent() {}

    public static void register(IEventBus modBus) {
        BLOCKS.register(modBus);
        ITEMS.register(modBus);
        ENTITIES.register(modBus);
        MENUS.register(modBus);
        modBus.addListener(TransmutatorContent::registerCapabilities);
    }

    private static void registerCapabilities(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, ENTITY.get(),
                (blockEntity, side) -> side == null ? null : new SidedInvWrapper(blockEntity, side));
    }
}
