// SPDX-License-Identifier: LGPL-3.0-only
package com.shinoow.abyssalcraft.world.omothol;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class OmotholContent {
    public static final String MOD_ID = "abyssalcraft";
    static final ResourceLocation OMOTHOL = id("omothol");
    static final ResourceLocation JZAHAR = id("jzahar");
    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(MOD_ID);
    private static final DeferredRegister<StructureType<?>> STRUCTURES =
            DeferredRegister.create(Registries.STRUCTURE_TYPE, MOD_ID);

    public static final DeferredHolder<Block, SanctumAltarBlock> SANCTUM_ALTAR = BLOCKS.register(
            "jzahar_sanctum_altar", () -> new SanctumAltarBlock(BlockBehaviour.Properties.of()
                    .strength(-1.0F, 3_600_000.0F).sound(SoundType.DEEPSLATE).noLootTable().lightLevel(state -> 9)));
    public static final DeferredHolder<StructureType<?>, StructureType<OmotholStructure>> GROUNDED_CITY =
            STRUCTURES.register("grounded_omothol_structure", () -> () -> OmotholStructure.CODEC);

    private OmotholContent() {}

    static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(MOD_ID, path);
    }

    public static void register(IEventBus modBus) {
        BLOCKS.register(modBus);
        STRUCTURES.register(modBus);
        NeoForge.EVENT_BUS.addListener(SanctumTrials::onEntityLeave);
    }
}
