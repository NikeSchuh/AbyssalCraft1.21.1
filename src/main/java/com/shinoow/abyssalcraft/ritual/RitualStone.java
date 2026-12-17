package com.shinoow.abyssalcraft.ritual;

import java.util.Arrays;
import java.util.Optional;
import java.util.function.Supplier;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.state.BlockState;

/** Legacy altar material families, with distinct registered blocks at each tier. */
enum RitualStone {
    STONE("stone", 0, "minecraft:cobblestone"),
    DARKSTONE("darkstone", 0, "abyssalcraft:darkstone_cobble"),
    ABYSSAL("abyssal_stone", 1, "abyssalcraft:abyssalcobblestone", "abyssalcraft:abystone"),
    CORALIUM("coralium_stone", 1, "abyssalcraft:coraliumcobblestone", "abyssalcraft:cstone"),
    DREADSTONE("dreadstone", 2, "abyssalcraft:dreadstonecobblestone", "abyssalcraft:dreadstone"),
    ELYSIAN("elysian_stone", 2, "abyssalcraft:elysian_stone_brick", "abyssalcraft:elysian_stone"),
    ETHAXIUM("ethaxium", 3, "abyssalcraft:ethaxiumbrick"),
    DARK_ETHAXIUM("dark_ethaxium", 3, "abyssalcraft:darkethaxiumbrick");

    final String path;
    final int tier;
    final String[] materials;
    Supplier<RitualVesselBlock> altar;
    Supplier<RitualVesselBlock> pedestal;

    RitualStone(String path, int tier, String... materials) {
        this.path = path;
        this.tier = tier;
        this.materials = materials;
    }

    static Optional<RitualStone> from(BlockState state) {
        String id = BuiltInRegistries.BLOCK.getKey(state.getBlock()).toString();
        return Arrays.stream(values())
                .filter(stone -> Arrays.asList(stone.materials).contains(id)).findFirst();
    }
}
