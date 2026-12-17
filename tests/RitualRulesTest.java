package com.shinoow.abyssalcraft.ritual;

import java.util.List;

public final class RitualRulesTest {
    private RitualRulesTest() {}

    public static void main(String[] args) {
        expect(RitualRules.capacity(0) == 5_000, "starter capacity");
        expect(RitualRules.capacity(1) == 10_000, "Wasteland capacity");
        expect(RitualRules.capacity(2) == 20_000, "Dreadlands capacity");
        expect(RitualRules.capacity(3) == 40_000, "Omothol capacity");
        expect(RitualRules.capacity(4) == 100_000, "Abyssalnomicon capacity");
        expect(RitualRules.energyToAdd(0, 4_900, 600) == 100, "clamp partially full");
        expect(RitualRules.energyToAdd(0, 5_000, 600) == 0, "reject a full book");
        expect(RitualRules.energyToAdd(0, 0, -600) == 0, "ignore a negative request");
        expect(RitualRules.energyToAdd(0, -1, 6_000) == 5_000, "sanitize negative stored PE");
        expect(RitualRules.energyToAdd(0, 6_000, 600) == 0, "sanitize oversize stored PE");
        expect(RitualRules.gate(1).equals("abyssalcraft:abyssal_wasteland"), "Wasteland dimension ID");
        expect(RitualRules.gate(2).equals("abyssalcraft:dreadlands"), "Dreadlands dimension ID");
        expect(RitualRules.gate(3).equals("abyssalcraft:omothol"), "Omothol dimension ID");
        expect(RitualRules.matches(List.of("a", "a", "b"), List.of("b", "a", "a")), "unordered match");
        expect(!RitualRules.matches(List.of("a", "a", "b"), List.of("b", "a", "b")), "reject wrong counts");
        expect(!RitualRules.matches(List.of("a", "a", "b"), List.of("a", "b")), "reject missing offering");
        expect(!RitualRules.matches(List.of("a", "a", "b"), List.of("a", "a", "b", "c")), "reject extra offering");
        System.out.println("RitualRules: all 16 checks passed.");
    }

    private static void expect(boolean condition, String reason) {
        if (!condition) throw new AssertionError(reason);
    }
}
