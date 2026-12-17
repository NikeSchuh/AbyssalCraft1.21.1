// SPDX-License-Identifier: LGPL-3.0-only
package com.shinoow.abyssalcraft.world.omothol;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.pools.DimensionPadding;
import net.minecraft.world.level.levelgen.structure.pools.JigsawPlacement;
import net.minecraft.world.level.levelgen.structure.pools.StructureTemplatePool;
import net.minecraft.world.level.levelgen.structure.pools.alias.PoolAliasLookup;
import net.minecraft.world.level.levelgen.structure.templatesystem.LiquidSettings;

/** One original rigid pool piece, placed only if Omothol ground supports its approach. */
public final class OmotholStructure extends Structure {
    public static final MapCodec<OmotholStructure> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            settingsCodec(instance),
            StructureTemplatePool.CODEC.fieldOf("start_pool").forGetter(structure -> structure.pool),
            Codec.intRange(4, 24).fieldOf("support_radius").forGetter(structure -> structure.radius)
    ).apply(instance, OmotholStructure::new));

    private final Holder<StructureTemplatePool> pool;
    private final int radius;

    OmotholStructure(StructureSettings settings, Holder<StructureTemplatePool> pool, int radius) {
        super(settings);
        this.pool = pool;
        this.radius = radius;
    }

    @Override
    public StructureType<?> type() {
        return OmotholContent.GROUNDED_CITY.get();
    }

    @Override
    protected Optional<GenerationStub> findGenerationPoint(GenerationContext context) {
        int x = context.chunkPos().getMiddleBlockX();
        int z = context.chunkPos().getMiddleBlockZ();
        int center = surface(context, x, z);
        if (center < 30 || center > context.heightAccessor().getMaxBuildHeight() - 34) return Optional.empty();
        int r = radius;
        int connectedEntrances = 0;
        for (int[] offset : new int[][]{{r, 0}, {-r, 0}, {0, r}, {0, -r}}) {
            int side = surface(context, x + offset[0], z + offset[1]);
            // At least three sides must be island-supported. The stepped lower
            // plinth takes up the remaining four-block local variation.
            if (Math.abs(side - center) <= 4) connectedEntrances++;
        }
        if (connectedEntrances < 3) return Optional.empty();

        return JigsawPlacement.addPieces(context, pool, Optional.of(OmotholContent.id("omothol_anchor")),
                1, new BlockPos(x, center, z), false, Optional.empty(), 62,
                PoolAliasLookup.EMPTY, DimensionPadding.ZERO, LiquidSettings.IGNORE_WATERLOGGING);
    }

    private static int surface(GenerationContext context, int x, int z) {
        return context.chunkGenerator().getFirstFreeHeight(x, z, Heightmap.Types.WORLD_SURFACE_WG,
                context.heightAccessor(), context.randomState());
    }
}
