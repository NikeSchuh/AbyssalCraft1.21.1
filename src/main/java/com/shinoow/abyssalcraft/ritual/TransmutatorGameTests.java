// SPDX-License-Identifier: LGPL-3.0-only
package com.shinoow.abyssalcraft.ritual;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(TransmutatorContent.MOD_ID)
@PrefixGameTestTemplate(false)
public final class TransmutatorGameTests {
    private static final BlockPos MACHINE = new BlockPos(1, 1, 1);

    private TransmutatorGameTests() {}

    @GameTest(template = "transmutator_test_room", timeoutTicks = 80)
    public static void exactlyOneOmotholKeyAtTheLegacyTick(GameTestHelper test) {
        TransmutatorBlockEntity machine = place(test);
        Item raw = item("abyssalcraft:dreadkey");
        Item result = item("abyssalcraft:gatewaykeyjzh");
        machine.setItem(TransmutatorBlockEntity.INPUT, new ItemStack(raw));
        machine.setItem(TransmutatorBlockEntity.FUEL, new ItemStack(item("abyssalcraft:coralium")));
        tick(test, machine, 199);
        test.assertTrue(machine.getItem(TransmutatorBlockEntity.OUTPUT).isEmpty(), "key must not finish at tick 199");
        test.assertTrue(machine.getItem(TransmutatorBlockEntity.INPUT).is(raw), "raw key remains before completion");
        test.assertValueEqual(machine.progress(), 199, "199 uninterrupted work ticks");
        tick(test, machine, 1);
        test.assertTrue(machine.getItem(TransmutatorBlockEntity.OUTPUT).is(result), "Omothol key produced on tick 200");
        test.assertValueEqual(machine.getItem(TransmutatorBlockEntity.OUTPUT).getCount(), 1, "one key only");
        test.assertTrue(machine.getItem(TransmutatorBlockEntity.INPUT).isEmpty(), "one raw key consumed");
        test.assertTrue(machine.getItem(TransmutatorBlockEntity.FUEL).isEmpty(), "one Coralium Gem consumed");
        tick(test, machine, 241);
        test.assertValueEqual(machine.burn(), 0, "burn expires");
        test.assertValueEqual(machine.getItem(TransmutatorBlockEntity.OUTPUT).getCount(), 1, "no repeat output without input");
        test.succeed();
    }

    @GameTest(template = "transmutator_test_room", timeoutTicks = 280)
    public static void scheduledTicksPersistThroughReload(GameTestHelper test) {
        TransmutatorBlockEntity machine = place(test);
        machine.setItem(TransmutatorBlockEntity.INPUT, new ItemStack(item("abyssalcraft:dreadkey")));
        machine.setItem(TransmutatorBlockEntity.FUEL, new ItemStack(Items.BLAZE_POWDER, 2));
        test.runAfterDelay(71, () -> {
            BlockPos pos = test.absolutePos(MACHINE);
            var level = test.getLevel();
            int progressBefore = machine.progress();
            int burnBefore = machine.burn();
            test.assertTrue(progressBefore > 0 && progressBefore < 200, "server ticker must advance the recipe");
            test.assertValueEqual(machine.getItem(TransmutatorBlockEntity.FUEL).getCount(), 1, "exactly one fuel was loaded");
            test.assertTrue(level.getBlockState(pos).getValue(TransmutatorBlock.LIT), "machine lit while burning");
            var snapshot = machine.saveWithFullMetadata(level.registryAccess());
            var loaded = (TransmutatorBlockEntity) BlockEntity.loadStatic(pos,
                    level.getBlockState(pos), snapshot, level.registryAccess());
            test.assertTrue(loaded != null, "saved machine must decode");
            test.assertValueEqual(loaded.progress(), progressBefore, "reload preserves exact progress");
            test.assertValueEqual(loaded.burn(), burnBefore, "reload preserves exact fuel time");
            test.assertTrue(loaded.getItem(TransmutatorBlockEntity.INPUT).is(item("abyssalcraft:dreadkey")), "input persists");
            test.assertValueEqual(loaded.getItem(TransmutatorBlockEntity.FUEL).getCount(), 1, "reserve fuel persists");
            level.setBlockEntity(loaded);
            test.succeedWhen(() -> {
                test.assertTrue(loaded.getItem(TransmutatorBlockEntity.OUTPUT).is(item("abyssalcraft:gatewaykeyjzh")),
                        "replacement ticker completes the saved recipe");
                test.assertValueEqual(loaded.getItem(TransmutatorBlockEntity.OUTPUT).getCount(), 1, "no duplication after reload");
                test.assertTrue(loaded.getItem(TransmutatorBlockEntity.INPUT).isEmpty(), "loaded input consumed exactly once");
                test.assertValueEqual(loaded.getItem(TransmutatorBlockEntity.FUEL).getCount(), 1, "reload cannot consume another fuel");
            });
        });
    }

    @GameTest(template = "transmutator_test_room", timeoutTicks = 80)
    public static void rejectsFullOutputAndIncorrectFuel(GameTestHelper test) {
        var machine = place(test);
        var key = item("abyssalcraft:dreadkey");
        var fuel = item("abyssalcraft:coralium");
        machine.setItem(TransmutatorBlockEntity.INPUT, new ItemStack(key));
        machine.setItem(TransmutatorBlockEntity.FUEL, new ItemStack(fuel));
        machine.setItem(TransmutatorBlockEntity.OUTPUT, new ItemStack(item("abyssalcraft:gatewaykeyjzh")));
        tick(test, machine, 4);
        test.assertValueEqual(machine.progress(), 0, "full output blocks all progress");
        test.assertTrue(machine.getItem(TransmutatorBlockEntity.INPUT).is(key), "does not lose the old key");
        test.assertTrue(machine.getItem(TransmutatorBlockEntity.FUEL).is(fuel), "does not waste new fuel");
        test.assertTrue(!machine.canPlaceItem(TransmutatorBlockEntity.FUEL, new ItemStack(Items.COAL)),
                "vanilla furnace fuel not registered for this machine");
        test.assertTrue(machine.canPlaceItemThroughFace(TransmutatorBlockEntity.INPUT, new ItemStack(key), Direction.UP),
                "hopper above accepts input");
        test.assertTrue(!machine.canPlaceItemThroughFace(TransmutatorBlockEntity.FUEL, new ItemStack(fuel), Direction.DOWN),
                "hopper below cannot insert fuel");
        test.assertTrue(machine.canTakeItemThroughFace(TransmutatorBlockEntity.FUEL, new ItemStack(Items.BUCKET), Direction.DOWN),
                "hopper below can collect an empty bucket");
        test.assertTrue(!machine.canTakeItemThroughFace(TransmutatorBlockEntity.FUEL, new ItemStack(fuel), Direction.DOWN),
                "hopper below cannot take working fuel");
        test.succeed();
    }

    private static TransmutatorBlockEntity place(GameTestHelper test) {
        test.setBlock(MACHINE, TransmutatorContent.BLOCK.get());
        return (TransmutatorBlockEntity)test.getLevel().getBlockEntity(test.absolutePos(MACHINE));
    }

    private static void tick(GameTestHelper test, TransmutatorBlockEntity machine, int count) {
        for (int i = 0; i < count; i++) {
            var level = test.getLevel();
            var pos = test.absolutePos(MACHINE);
            TransmutatorBlockEntity.tick(level, pos, level.getBlockState(pos), machine);
        }
    }

    private static Item item(String name) {
        return BuiltInRegistries.ITEM.getOptional(ResourceLocation.parse(name)).orElseThrow();
    }
}
