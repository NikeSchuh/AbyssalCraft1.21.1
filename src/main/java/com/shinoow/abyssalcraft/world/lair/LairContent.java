// SPDX-License-Identifier: LGPL-3.0-only
package com.shinoow.abyssalcraft.world.lair;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class LairContent {
    private static final String MOD_ID = "abyssalcraft";
    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(MOD_ID);
    private static final DeferredRegister<StructureType<?>> STRUCTURES =
            DeferredRegister.create(Registries.STRUCTURE_TYPE, MOD_ID);
    private static final DeferredRegister<StructurePieceType> PIECES =
            DeferredRegister.create(Registries.STRUCTURE_PIECE, MOD_ID);

    static final DeferredHolder<StructureType<?>, StructureType<DreadLairStructure>> DUNGEON =
            STRUCTURES.register("procedural_dread_lair", () -> () -> DreadLairStructure.CODEC);
    static final DeferredHolder<StructurePieceType, StructurePieceType.StructureTemplateType> ROOM =
            PIECES.register("dread_lair_room", () -> DreadLairPieces.Room::new);
    static final DeferredHolder<StructurePieceType, StructurePieceType.ContextlessType> HALL =
            PIECES.register("dread_lair_hall", () -> DreadLairPieces.Hall::new);
    static final DeferredHolder<StructurePieceType, StructurePieceType.ContextlessType> SHAFT =
            PIECES.register("dread_lair_shaft", () -> DreadLairPieces.Shaft::new);

    public static final DeferredHolder<Block, LairSealBlock> CHAGAROTH_SEAL = BLOCKS.register(
            "chagaroth_lair_seal", () -> new LairSealBlock(BlockBehaviour.Properties.of()
                    .strength(5.5F, 60F).sound(SoundType.DEEPSLATE).noLootTable()
                    .lightLevel(state -> state.getValue(LairSealBlock.SPENT) ? 2 : 8)));

    private LairContent() {}

    static ResourceLocation id(String path) { return ResourceLocation.fromNamespaceAndPath(MOD_ID, path); }

    public static void register(IEventBus modBus) {
        BLOCKS.register(modBus);
        STRUCTURES.register(modBus);
        PIECES.register(modBus);
    }
}
