// SPDX-License-Identifier: LGPL-3.0-only
package com.shinoow.abyssalcraft.coralium;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.FlowingFluid;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.fluids.BaseFlowingFluid;
import net.neoforged.neoforge.fluids.FluidType;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

/** The legacy Liquid Coralium, with non-destructive modern fluid behavior. */
public final class CoraliumContent {
    public static final String MOD_ID = "abyssalcraft";
    private static final DeferredRegister<FluidType> TYPES =
            DeferredRegister.create(NeoForgeRegistries.Keys.FLUID_TYPES, MOD_ID);
    private static final DeferredRegister<Fluid> FLUIDS = DeferredRegister.create(Registries.FLUID, MOD_ID);
    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(MOD_ID);
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(MOD_ID);

    static final DeferredHolder<FluidType, FluidType> TYPE = TYPES.register("liquidcoralium",
            () -> new FluidType(FluidType.Properties.create().canConvertToSource(false)
                    .density(1200).viscosity(1250).lightLevel(10)));
    public static final DeferredHolder<Fluid, FlowingFluid> SOURCE = FLUIDS.register("liquidcoralium",
            () -> new BaseFlowingFluid.Source(properties()));
    public static final DeferredHolder<Fluid, FlowingFluid> FLOWING = FLUIDS.register("flowing_liquidcoralium",
            () -> new BaseFlowingFluid.Flowing(properties()));
    public static final DeferredBlock<LiquidBlock> LIQUID = BLOCKS.register("cwater",
            () -> new LiquidBlock(SOURCE.get(), BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_CYAN)
                    .noCollission().replaceable().strength(100f).noLootTable().liquid()
                    .lightLevel(state -> 10)));
    public static final DeferredItem<BucketItem> BUCKET = ITEMS.register("liquid_coralium_bucket",
            () -> new BucketItem(SOURCE.get(), new Item.Properties().stacksTo(1).craftRemainder(Items.BUCKET)));

    private CoraliumContent() {}

    private static BaseFlowingFluid.Properties properties() {
        return new BaseFlowingFluid.Properties(TYPE, SOURCE, FLOWING)
                .block(LIQUID).bucket(BUCKET).tickRate(8).explosionResistance(100f);
    }

    public static void register(IEventBus modBus) {
        TYPES.register(modBus);
        FLUIDS.register(modBus);
        BLOCKS.register(modBus);
        ITEMS.register(modBus);
    }
}
