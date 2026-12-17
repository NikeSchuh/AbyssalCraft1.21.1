// SPDX-License-Identifier: LGPL-3.0-only
package com.shinoow.abyssalcraft.world.lair;

import com.mojang.serialization.MapCodec;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureType;

/** Vanilla structure start: existing saves keep legacy Jigsaw pieces, while new starts use tiled rooms. */
public final class DreadLairStructure extends Structure {
    public static final MapCodec<DreadLairStructure> CODEC = simpleCodec(DreadLairStructure::new);

    public DreadLairStructure(StructureSettings settings) { super(settings); }

    @Override
    public StructureType<?> type() { return LairContent.DUNGEON.get(); }

    @Override
    protected Optional<GenerationStub> findGenerationPoint(GenerationContext context) {
        var plan = DreadLairPlan.fromSeed(context.random().nextLong());
        int wx = context.chunkPos().getMiddleBlockX(), wz = context.chunkPos().getMiddleBlockZ();
        // Keep the entire underground footprint below the lowest sampled terrain.
        int ground = plan.rooms().stream().mapToInt(room -> terrain(context,wx+room.x(),wz+room.z())).min().orElseThrow();
        int bottomLimit = context.heightAccessor().getMinBuildHeight()+10;
        int feetY = ground-23;
        if (feetY < bottomLimit || ground > context.heightAccessor().getMaxBuildHeight()-7) return Optional.empty();
        int shaftX = wx + plan.entry().x() - 15, shaftZ = wz + plan.entry().z();
        int topY = dryShaftSurface(context,shaftX,shaftZ);
        if (topY <= feetY+9 || topY-feetY>100) return Optional.empty();
        BlockPos locate = new BlockPos(shaftX,topY,shaftZ);
        return Optional.of(new GenerationStub(locate,builder -> {
            for (var room : plan.rooms()) {
                builder.addPiece(new DreadLairPieces.Room(context.structureTemplateManager(),room,position(wx,feetY,wz,room)));
            }
            for (var link : plan.halls()) {
                var a=plan.room(link.start());
                var b=plan.room(link.end());
                builder.addPiece(DreadLairPieces.Hall.connect(position(wx,feetY,wz,a),a.radius(),
                        position(wx,feetY,wz,b),b.radius(),a.style()==DreadLairPlan.Style.BOSS || b.style()==DreadLairPlan.Style.BOSS));
            }
            BlockPos foot = locate.atY(feetY);
            builder.addPiece(DreadLairPieces.Hall.connect(foot,3,position(wx,feetY,wz,plan.entry()),plan.entry().radius(),false));
            builder.addPiece(new DreadLairPieces.Shaft(foot,topY));
        }));
    }

    private static int dryShaftSurface(GenerationContext context,int x,int z) {
        int base = terrain(context,x,z);
        int smallest=base, tallest=base;
        for (int[] sample : new int[][]{{0,0},{-4,0},{4,0},{0,-5},{0,5}}) {
            int dx=x+sample[0], dz=z+sample[1];
            int top=terrain(context,dx,dz);
            int solid=context.chunkGenerator().getFirstFreeHeight(dx,dz,Heightmap.Types.OCEAN_FLOOR_WG,
                    context.heightAccessor(),context.randomState());
            if (top<=context.chunkGenerator().getSeaLevel()+1 || top-solid>1) return Integer.MIN_VALUE;
            smallest=Math.min(top,smallest);
            tallest=Math.max(top,tallest);
        }
        // Both north and south aprons will meet walkable land within a one-block step.
        return tallest-smallest<=1 ? tallest : Integer.MIN_VALUE;
    }

    private static BlockPos position(int x,int y,int z,DreadLairPlan.Room room) {
        return new BlockPos(x+room.x(),y+room.dy(),z+room.z());
    }

    private static int terrain(GenerationContext context,int x,int z) {
        return context.chunkGenerator().getFirstFreeHeight(x,z,Heightmap.Types.WORLD_SURFACE_WG,
                context.heightAccessor(),context.randomState());
    }
}
