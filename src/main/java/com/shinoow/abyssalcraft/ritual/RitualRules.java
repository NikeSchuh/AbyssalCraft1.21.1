package com.shinoow.abyssalcraft.ritual;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Server-independent matching rules for ritual offerings and book energy. */
final class RitualRules {
    private static final int[] CAPACITIES = {5_000, 10_000, 20_000, 40_000, 100_000};

    private RitualRules() {}

    static int capacity(int tier) { return CAPACITIES[tier]; }

    /** Empty cells in the ring are implicit. Matching is exact and order-independent. */
    static boolean matches(List<String> required, List<String> supplied) {
        if (required.size() != supplied.size()) return false;
        ArrayList<String> expected = new ArrayList<>(required);
        ArrayList<String> actual = new ArrayList<>(supplied);
        Collections.sort(expected);
        Collections.sort(actual);
        return expected.equals(actual);
    }

    static int energyToAdd(int tier, int current, int requested) {
        return Math.min(Math.max(0, requested), capacity(tier) - Math.clamp(current, 0, capacity(tier)));
    }

    static String gate(int tier) {
        return switch (tier) {
            case 0 -> "minecraft:overworld";
            case 1 -> "abyssalcraft:abyssal_wasteland";
            case 2 -> "abyssalcraft:dreadlands";
            case 3 -> "abyssalcraft:omothol";
            default -> throw new IllegalArgumentException("Invalid altar tier " + tier);
        };
    }
}
