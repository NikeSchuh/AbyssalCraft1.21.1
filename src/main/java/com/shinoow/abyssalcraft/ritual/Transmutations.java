// SPDX-License-Identifier: LGPL-3.0-only
package com.shinoow.abyssalcraft.ritual;

import java.util.Map;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

/** Available 1.12.2 recipes and fuels, adapted without a dependency on old Forge registries. */
final class Transmutations {
    static final int CYCLE = 200;

    record Recipe(String output, int count, float experience) {
        ItemStack newOutput() {
            return BuiltInRegistries.ITEM.getOptional(ResourceLocation.parse(output))
                    .map(item -> new ItemStack(item, count)).orElse(ItemStack.EMPTY);
        }
    }

    private static final Map<String, Recipe> RECIPES = Map.ofEntries(
            port("abyssalcraft:dreadkey", "abyssalcraft:gatewaykeyjzh", 1, 1F),
            port("abyssalcraft:dreadshard", "abyssalcraft:dreadiumingot", 1, .2F),
            port("abyssalcraft:darkstone", "minecraft:stone", 1, 0F),
            port("minecraft:stone", "abyssalcraft:darkstone", 1, 0F),
            port("minecraft:stone_bricks", "abyssalcraft:darkstone_brick", 1, 0F),
            port("abyssalcraft:darkstone_brick", "minecraft:stone_bricks", 1, 0F),
            port("minecraft:cobblestone", "abyssalcraft:darkstone_cobble", 1, 0F),
            port("abyssalcraft:darkstone_cobble", "minecraft:cobblestone", 1, 0F),
            port("abyssalcraft:cstonebrick", "abyssalcraft:cbrick", 4, 0F),
            port("abyssalcraft:cbrick", "abyssalcraft:cstone", 1, 0F),
            port("abyssalcraft:ethaxiumbrick", "abyssalcraft:ethaxium", 1, 0F),
            port("minecraft:diamond", "minecraft:coal", 64, .2F),
            port("minecraft:water_bucket", "minecraft:ice", 8, 0F),
            port("minecraft:white_wool", "minecraft:string", 4, 0F),
            port("minecraft:gravel", "minecraft:flint", 2, 0F),
            port("minecraft:quartz_block", "minecraft:quartz", 4, 0F),
            port("minecraft:nether_bricks", "minecraft:nether_brick", 4, 0F),
            port("minecraft:nether_brick", "minecraft:netherrack", 1, 0F),
            port("minecraft:wheat", "minecraft:wheat_seeds", 1, 0F),
            port("minecraft:wheat_seeds", "minecraft:wheat", 1, 0F));

    private static final Map<String, Integer> FUELS = Map.ofEntries(
            Map.entry("abyssalcraft:corflesh", 100), Map.entry("abyssalcraft:abyssal_ghoul_flesh", 100),
            Map.entry("abyssalcraft:cbrick", 200), Map.entry("abyssalcraft:coralium", 200),
            Map.entry("abyssalcraft:ccluster2", 400), Map.entry("abyssalcraft:ccluster3", 600),
            Map.entry("abyssalcraft:ccluster4", 800), Map.entry("abyssalcraft:ccluster5", 1000),
            Map.entry("abyssalcraft:ccluster6", 1200), Map.entry("abyssalcraft:ccluster7", 1400),
            Map.entry("abyssalcraft:ccluster8", 1600), Map.entry("abyssalcraft:ccluster9", 1800),
            Map.entry("abyssalcraft:cpearl", 2000), Map.entry("abyssalcraft:transmutationgem", 10_000),
            Map.entry("abyssalcraft:cchunk", 16_200), Map.entry("minecraft:blaze_powder", 1200),
            Map.entry("minecraft:blaze_rod", 2400), Map.entry("abyssalcraft:methane", 10_000),
            Map.entry("abyssalcraft:liquid_coralium_bucket", 20_000));

    private Transmutations() {}

    static Recipe recipe(ItemStack input) { return RECIPES.get(id(input)); }
    static int fuel(ItemStack stack) { return FUELS.getOrDefault(id(stack), 0); }

    static float experience(ItemStack stack) {
        String product = id(stack);
        return RECIPES.values().stream().filter(recipe -> recipe.output.equals(product))
                .map(recipe -> recipe.experience * stack.getCount() / recipe.count)
                .findFirst().orElse(0F);
    }

    private static Map.Entry<String, Recipe> port(String input, String output, int count, float experience) {
        return Map.entry(input, new Recipe(output, count, experience));
    }

    private static String id(ItemStack stack) {
        return stack.isEmpty() ? "" : BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
    }
}
