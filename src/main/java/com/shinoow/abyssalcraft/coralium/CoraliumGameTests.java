// SPDX-License-Identifier: LGPL-3.0-only
package com.shinoow.abyssalcraft.coralium;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(CoraliumContent.MOD_ID)
@PrefixGameTestTemplate(false)
public final class CoraliumGameTests {
    private CoraliumGameTests() {}

    @GameTest(template = "port_smoke_empty")
    public static void liquidCoraliumHasAWorkingSourceBucket(GameTestHelper helper) {
        BlockPos at = helper.absolutePos(new BlockPos(1, 1, 1));
        helper.setBlock(1, 0, 1, Blocks.STONE);
        helper.setBlock(1, 1, 1, CoraliumContent.LIQUID.get());
        BlockState source = helper.getLevel().getBlockState(at);
        helper.assertTrue(source.getFluidState().isSource(), "Liquid Coralium should have a source state");
        helper.assertTrue(source.getFluidState().getType() == CoraliumContent.SOURCE.get(), "The source must use the registered fluid");
        var filled = CoraliumContent.LIQUID.get().pickupBlock(null, helper.getLevel(), at, source);
        helper.assertTrue(filled.is(CoraliumContent.BUCKET.get()), "Scooping must return the Liquid Coralium bucket");
        helper.assertTrue(helper.getLevel().getBlockState(at).isAir(), "Scooping must remove the source");
        helper.assertTrue(filled.getCraftingRemainingItem().is(Items.BUCKET), "A recipe must return one empty bucket");
        helper.succeed();
    }
}
