// SPDX-License-Identifier: LGPL-3.0-only
package com.shinoow.abyssalcraft.content.qa;

import java.util.List;

import com.shinoow.abyssalcraft.content.Content;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.Block;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Dedicated-server checks for the first progression's actual loot and recipe codecs. */
@GameTestHolder("abyssalcraft")
@PrefixGameTestTemplate(false)
public final class ContentGameTests {
    private static final String TEMPLATE = "port_smoke_empty";

    private ContentGameTests() {}

    @GameTest(template = TEMPLATE)
    public static void coraliumMiningAndPearlCrafting(GameTestHelper helper) {
        BlockPos pos = helper.absolutePos(BlockPos.ZERO);
        var level = helper.getLevel();
        var iron = new ItemStack(Items.IRON_PICKAXE);
        var diamond = new ItemStack(Items.DIAMOND_PICKAXE);
        var silk = new ItemStack(Items.DIAMOND_PICKAXE);
        var silkTouch = level.registryAccess().registryOrThrow(Registries.ENCHANTMENT)
                .getHolderOrThrow(Enchantments.SILK_TOUCH);
        silk.enchant(silkTouch, 1);

        Block ore = Content.block("coraliumore");
        var oreState = ore.defaultBlockState();
        helper.assertTrue(iron.isCorrectToolForDrops(oreState), "Coralium Ore must be mineable by an iron pickaxe");

        var oreLoot = Block.getDrops(oreState, level, pos, null, null, iron);
        helper.assertTrue(oreLoot.size() == 1 && oreLoot.getFirst().is(Content.item("coralium"))
                        && oreLoot.getFirst().getCount() >= 1 && oreLoot.getFirst().getCount() <= 3,
                "Overworld Coralium Ore must drop 1–3 Coralium Gems without Fortune");
        var silkLoot = Block.getDrops(oreState, level, pos, null, null, silk);
        helper.assertTrue(silkLoot.size() == 1 && silkLoot.getFirst().is(ore.asItem()),
                "Silk Touch must preserve the ore block rather than giving gems");

        var clusterInput = CraftingInput.of(3, 1, List.of(
                new ItemStack(Content.item("coralium")), new ItemStack(Content.item("coralium")),
                new ItemStack(Content.item("coralium"))));
        var recipes = level.getRecipeManager();
        var clusterRecipe = recipes.getRecipeFor(RecipeType.CRAFTING, clusterInput, level);
        helper.assertTrue(clusterRecipe.isPresent() && clusterRecipe.orElseThrow().id().equals(id("content/ccluster3")),
                "Three Coralium Gems must match the cluster recipe");
        ItemStack cluster = clusterRecipe.orElseThrow().value().assemble(clusterInput, level.registryAccess());
        helper.assertTrue(cluster.is(Content.item("ccluster3")) && cluster.getCount() == 1,
                "Cluster recipe must yield one cluster");

        var infusedInput = CraftingInput.of(3, 3, List.of(
                new ItemStack(Items.STONE), new ItemStack(Items.STONE), new ItemStack(Items.STONE),
                cluster.copy(), cluster.copy(), cluster.copy(),
                new ItemStack(Items.STONE), new ItemStack(Items.STONE), new ItemStack(Items.STONE)));
        var infusedRecipe = recipes.getRecipeFor(RecipeType.CRAFTING, infusedInput, level);
        helper.assertTrue(infusedRecipe.isPresent() && infusedRecipe.orElseThrow().id().equals(id("content/coraliumstone")),
                "Stone–cluster–stone rows must match the infused stone recipe");
        ItemStack infusedResult = infusedRecipe.orElseThrow().value().assemble(infusedInput, level.registryAccess());
        Block infused = Content.block("coraliumstone");
        helper.assertTrue(infusedResult.is(infused.asItem()) && infusedResult.getCount() == 1,
                "Recipe must yield one Coralium Infused Stone");
        var infusedState = infused.defaultBlockState();
        helper.assertTrue(!iron.isCorrectToolForDrops(infusedState) && diamond.isCorrectToolForDrops(infusedState),
                "Infused stone must require a diamond-or-better pickaxe");
        var pearlLoot = Block.getDrops(infusedState, level, pos, null, null, diamond);
        helper.assertTrue(pearlLoot.size() == 1 && pearlLoot.getFirst().is(Content.item("cpearl"))
                        && pearlLoot.getFirst().getCount() == 1, "Infused stone must drop exactly one Coralium Pearl");
        helper.succeed();
    }

    private static ResourceLocation id(String key) {
        return ResourceLocation.fromNamespaceAndPath("abyssalcraft", key);
    }
}
