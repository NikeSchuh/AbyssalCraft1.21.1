// SPDX-License-Identifier: LGPL-3.0-only
package com.shinoow.abyssalcraft.world.lair;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class LairContent {
    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks("abyssalcraft");

    public static final DeferredHolder<Block, LairSealBlock> CHAGAROTH_SEAL = BLOCKS.register(
            "chagaroth_lair_seal", () -> new LairSealBlock(BlockBehaviour.Properties.of()
                    .strength(5.5F, 60F).sound(SoundType.DEEPSLATE).noLootTable()
                    .lightLevel(state -> state.getValue(LairSealBlock.SPENT) ? 2 : 8)));

    private LairContent() {}

    public static void register(IEventBus modBus) {
        BLOCKS.register(modBus);
    }
}
