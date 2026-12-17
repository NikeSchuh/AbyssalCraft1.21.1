package com.shinoow.abyssalcraft.ritual;

import com.mojang.serialization.Codec;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class RitualContent {
    static final String MOD_ID = "abyssalcraft";
    static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(MOD_ID);
    static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(MOD_ID);
    static final DeferredRegister<BlockEntityType<?>> ENTITIES = DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, MOD_ID);
    static final DeferredRegister.DataComponents COMPONENTS =
            DeferredRegister.createDataComponents(Registries.DATA_COMPONENT_TYPE, MOD_ID);

    static final List<Supplier<Block>> VESSELS = new ArrayList<>();
    static final List<Supplier<Item>> CREATIVE_ITEMS = new ArrayList<>();
    static final Supplier<DataComponentType<Integer>> POTENTIAL_ENERGY = COMPONENTS.registerComponentType(
            "potential_energy", builder -> builder.persistent(Codec.intRange(0, 100_000)).networkSynchronized(ByteBufCodecs.VAR_INT));

    static {
        for (RitualStone stone : RitualStone.values()) {
            stone.altar = vessel("ritual_altar_" + stone.path, RitualVesselBlock.Role.ALTAR, stone.tier);
            stone.pedestal = vessel("ritual_pedestal_" + stone.path, RitualVesselBlock.Role.PEDESTAL, stone.tier);
        }
    }

    static final Supplier<RitualVesselBlock> ENERGY_PEDESTAL =
            vessel("energypedestal", RitualVesselBlock.Role.CHARGER, 0);
    static final Supplier<Block> STATUE = BLOCKS.register("cthulhustatue",
            () -> new EnergyStatueBlock(BlockBehaviour.Properties.of().strength(3F, 6F).requiresCorrectToolForDrops()));
    static final Supplier<Item> STATUE_ITEM =
            ITEMS.register("cthulhustatue", () -> new BlockItem(STATUE.get(), new Item.Properties()));

    static final Supplier<BlockEntityType<RitualVesselEntity>> VESSEL = ENTITIES.register("ritual_vessel",
            () -> BlockEntityType.Builder.of(RitualVesselEntity::new,
                    VESSELS.stream().map(Supplier::get).toArray(Block[]::new)).build(null));

    static final Supplier<Item> NECRONOMICON = book("necronomicon", 0);
    static final Supplier<Item> WASTELAND_NECRONOMICON = book("necronomicon_cor", 1);
    static final Supplier<Item> DREADLANDS_NECRONOMICON = book("necronomicon_dre", 2);
    static final Supplier<Item> OMOTHOL_NECRONOMICON = book("necronomicon_omt", 3);
    static final Supplier<Item> ABYSSALNOMICON = book("abyssalnomicon", 4);
    static final Supplier<Item> TRANSMUTATION_GEM = ITEMS.register("transmutationgem", () -> new Item(new Item.Properties()));

    static {
        CREATIVE_ITEMS.add(STATUE_ITEM);
        CREATIVE_ITEMS.add(TRANSMUTATION_GEM);
    }

    private RitualContent() {}

    public static void register(IEventBus modBus) {
        BLOCKS.register(modBus);
        ITEMS.register(modBus);
        ENTITIES.register(modBus);
        COMPONENTS.register(modBus);
    }

    /** Suppliers are valid after the mod registries have finished loading. */
    public static List<Supplier<Item>> creativeItems() {
        return List.copyOf(CREATIVE_ITEMS);
    }

    private static Supplier<Item> book(String id, int tier) {
        Supplier<Item> holder = ITEMS.register(id,
                () -> new NecronomiconItem(new Item.Properties().stacksTo(1), tier));
        CREATIVE_ITEMS.add(holder);
        return holder;
    }

    private static Supplier<RitualVesselBlock> vessel(String id, RitualVesselBlock.Role role, int tier) {
        Supplier<RitualVesselBlock> holder = BLOCKS.register(id,
                () -> new RitualVesselBlock(BlockBehaviour.Properties.of().strength(3F, 8F)
                        .requiresCorrectToolForDrops().noOcclusion(), role, tier));
        VESSELS.add(holder::get);
        CREATIVE_ITEMS.add(ITEMS.register(id, () -> new BlockItem(holder.get(), new Item.Properties())));
        return holder;
    }
}
