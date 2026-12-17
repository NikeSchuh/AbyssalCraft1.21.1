package com.shinoow.abyssalcraft.ritual;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(RitualContent.MOD_ID)
@PrefixGameTestTemplate(false)
public final class RitualGameTests {
    private RitualGameTests() {}

    @GameTest(template = "ritual_smoke_room", timeoutTicks = 80)
    public static void formationAndRitualTransaction(GameTestHelper test) {
        BlockPos center = new BlockPos(4, 2, 4);
        BlockPos real = test.absolutePos(center);
        var level = test.getLevel();
        var user = FakePlayerFactory.getMinecraft(level);
        var book = (NecronomiconItem) RitualContent.NECRONOMICON.get();
        var stack = new ItemStack(book);

        test.setBlock(center, Blocks.COBBLESTONE);
        var ring = RitualCircle.OFFSETS;
        for (int i = 0; i < ring.size() - 1; i++) test.setBlock(center.offset(ring.get(i)), Blocks.COBBLESTONE);
        RitualCircle.form(level, real, RitualStone.STONE, user, book);
        test.assertBlockPresent(Blocks.COBBLESTONE, center);

        test.setBlock(center.offset(ring.getLast()), Blocks.COBBLESTONE);
        RitualCircle.form(level, real, RitualStone.STONE, user, book);
        test.assertBlockPresent(RitualStone.STONE.altar.get(), center);
        for (BlockPos offset : ring) test.assertBlockPresent(RitualStone.STONE.pedestal.get(), center.offset(offset));

        var altar = (RitualVesselEntity) level.getBlockEntity(real);
        var pearl = BuiltInRegistries.ITEM.getOptional(ResourceLocation.parse("abyssalcraft:cpearl")).orElseThrow();
        altar.setOffering(new ItemStack(pearl));
        var offers = List.of(Items.DIAMOND, Items.DIAMOND, Items.ENDER_PEARL, Items.ENDER_PEARL,
                Items.BLAZE_POWDER, Items.BLAZE_POWDER, Items.BLAZE_POWDER, Items.BLAZE_POWDER);
        for (int i = 0; i < ring.size(); i++) {
            var station = (RitualVesselEntity) level.getBlockEntity(real.offset(ring.get(i)));
            station.setOffering(new ItemStack(offers.get(i), 4));
            test.assertValueEqual(station.offering().getCount(), 1, "one offering per pedestal");
        }

        RitualCircle.perform(level, real, RitualStone.STONE.altar.get(), altar, user, stack, book);
        test.assertTrue(altar.offering().is(pearl), "underpowered ritual must preserve altar ingredient");
        test.assertValueEqual(book.energy(stack), 0, "underpowered ritual must preserve PE");

        test.assertValueEqual(book.addEnergy(stack, 350), 350, "fixture should charge 350 PE");
        RitualCircle.perform(level, real, RitualStone.STONE.altar.get(), altar, user, stack, book);
        test.assertTrue(altar.offering().is(RitualContent.TRANSMUTATION_GEM.get()), "creates exactly one gem");
        test.assertValueEqual(book.energy(stack), 50, "spends 300 PE");
        for (BlockPos offset : ring) {
            var station = (RitualVesselEntity) level.getBlockEntity(real.offset(offset));
            test.assertTrue(station.offering().isEmpty(), "successful ritual empties each pedestal");
        }
        RitualCircle.perform(level, real, RitualStone.STONE.altar.get(), altar, user, stack, book);
        test.assertValueEqual(altar.offering().getCount(), 1, "retry cannot duplicate output");
        test.assertValueEqual(book.energy(stack), 50, "failed retry does not spend PE");

        var saved = altar.saveWithFullMetadata(level.registryAccess());
        var loaded = (RitualVesselEntity) BlockEntity.loadStatic(real, altar.getBlockState(), saved, level.registryAccess());
        test.assertTrue(loaded != null && loaded.offering().is(RitualContent.TRANSMUTATION_GEM.get()),
                "altar ingredient persists through block entity NBT");
        var bookData = ItemStack.parse(level.registryAccess(), stack.save(level.registryAccess())).orElseThrow();
        test.assertValueEqual(book.energy(bookData), 50, "book PE persists through item codec");
        test.succeed();
    }

    @GameTest(template = "ritual_smoke_room", timeoutTicks = 85)
    public static void energyPedestalChargesOnlyNearStatue(GameTestHelper test) {
        BlockPos center = new BlockPos(4, 2, 4);
        BlockPos statue = center.offset(2, 0, 0);
        var level = test.getLevel();
        test.setBlock(center, RitualContent.ENERGY_PEDESTAL.get());
        test.runAfterDelay(22, () -> {
            var vessel = (RitualVesselEntity) level.getBlockEntity(test.absolutePos(center));
            test.assertValueEqual(vessel.energy(), 0, "no statue means no PE");
            test.setBlock(statue, RitualContent.STATUE.get());
            test.runAfterDelay(23, () -> {
                test.assertTrue(vessel.energy() >= 500, "statue should generate PE");
                var book = (NecronomiconItem) RitualContent.NECRONOMICON.get();
                var stack = new ItemStack(book);
                book.addEnergy(stack, 4999);
                int stored = vessel.energy();
                int moved = book.addEnergy(stack, stored);
                vessel.deductEnergy(moved);
                test.assertValueEqual(moved, 1, "only room remaining in the book is transferred");
                test.assertValueEqual(vessel.energy(), stored - 1, "unused PE remains in buffer");
                test.succeed();
            });
        });
    }
}
