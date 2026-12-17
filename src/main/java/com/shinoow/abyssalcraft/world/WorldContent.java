// SPDX-License-Identifier: LGPL-3.0-only
package com.shinoow.abyssalcraft.world;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class WorldContent {
    public static final String MOD_ID = "abyssalcraft";
    private static final ResourceKey<CreativeModeTab> TOOLS_TAB = ResourceKey.create(Registries.CREATIVE_MODE_TAB,
            ResourceLocation.withDefaultNamespace("tools_and_utilities"));
    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(MOD_ID);
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(MOD_ID);
    private static final DeferredRegister<BlockEntityType<?>> TILE_TYPES =
            DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, MOD_ID);

    static final DeferredHolder<Block, PortalAnchorBlock> PORTAL_ANCHOR = BLOCKS.register("portal_anchor",
            () -> new PortalAnchorBlock(BlockBehaviour.Properties.of().strength(3)));
    static final DeferredHolder<Block, GatewayFieldBlock> GATEWAY_FIELD = BLOCKS.register("gateway_field",
            () -> new GatewayFieldBlock(BlockBehaviour.Properties.of().strength(-1).noCollission().noOcclusion()
                    .lightLevel(state -> 9).noLootTable()));
    static final DeferredHolder<BlockEntityType<?>, BlockEntityType<PortalAnchorEntity>> PORTAL_ANCHOR_TYPE =
            TILE_TYPES.register("portal_anchor", () -> BlockEntityType.Builder.of(PortalAnchorEntity::new,
                    PORTAL_ANCHOR.get()).build(null));

    public static final DeferredHolder<Item, GatewayKey> GATEWAY_KEY = ITEMS.register("gatewaykey",
            () -> new GatewayKey(0, new Item.Properties().stacksTo(1)));
    public static final DeferredHolder<Item, GatewayKey> DREADLANDS_KEY = ITEMS.register("gatewaykeydl",
            () -> new GatewayKey(1, new Item.Properties().stacksTo(1)));
    public static final DeferredHolder<Item, GatewayKey> OMOTHOL_KEY = ITEMS.register("gatewaykeyjzh",
            () -> new GatewayKey(2, new Item.Properties().stacksTo(1)));
    public static final DeferredHolder<Item, BlockItem> ANCHOR_ITEM = ITEMS.register("portal_anchor",
            () -> new BlockItem(PORTAL_ANCHOR.get(), new Item.Properties()));

    private WorldContent() {}

    public static void register(IEventBus modBus) {
        BLOCKS.register(modBus);
        ITEMS.register(modBus);
        TILE_TYPES.register(modBus);
        modBus.addListener(WorldContent::creative);
        NeoForge.EVENT_BUS.addListener(WorldContent::checkOmotholFall);
    }

    public static ResourceKey<Level> dimension(RealmRoute realm) {
        return ResourceKey.create(Registries.DIMENSION, ResourceLocation.parse(realm.location()));
    }

    private static void creative(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey().equals(TOOLS_TAB)) {
            event.accept(GATEWAY_KEY.get());
            event.accept(DREADLANDS_KEY.get());
            event.accept(OMOTHOL_KEY.get());
            event.accept(ANCHOR_ITEM.get());
        }
    }

    private static void checkOmotholFall(PlayerTickEvent.Post event) {
        if (event.getEntity() instanceof ServerPlayer player && !player.isSpectator() && player.isAlive()
                && player.serverLevel().dimension().equals(dimension(RealmRoute.OMOTHOL))
                && player.getY() < player.serverLevel().getMinBuildHeight()) {
            PortalTravel.voidFall(player);
        }
    }
}
