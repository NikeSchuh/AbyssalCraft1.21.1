// SPDX-License-Identifier: LGPL-3.0-only
package com.shinoow.abyssalcraft.world.lair;

import java.util.Locale;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.TemplateStructurePiece;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;
import net.minecraft.world.level.levelgen.structure.templatesystem.LiquidSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;

final class DreadLairPieces {
    private static final BlockState WALL = Blocks.POLISHED_BLACKSTONE_BRICKS.defaultBlockState();
    private static final BlockState FLOOR = Blocks.DEEPSLATE_TILES.defaultBlockState();
    private static final BlockState CARVED = Blocks.CHISELED_POLISHED_BLACKSTONE.defaultBlockState();
    private static final BlockState CAVE = Blocks.CAVE_AIR.defaultBlockState();
    private static final BlockState LAMP = Blocks.SHROOMLIGHT.defaultBlockState();

    private DreadLairPieces() {}

    static final class Room extends TemplateStructurePiece {
        Room(StructureTemplateManager manager, DreadLairPlan.Room room, BlockPos center) {
            super(LairContent.ROOM.get(), 0, manager, template(room), template(room).toString(),
                    settings(room.radius(), room.quarterTurns()), center.offset(-room.radius(), -1, -room.radius()));
        }

        Room(StructureTemplateManager manager, CompoundTag saved) {
            super(LairContent.ROOM.get(), saved, manager, key ->
                    settings(key.getPath().endsWith("/boss") ? DreadLairPlan.BOSS_RADIUS : DreadLairPlan.ROOM_RADIUS,
                            saved.getInt("Turn")));
        }

        private static ResourceLocation template(DreadLairPlan.Room room) {
            return LairContent.id("dread_lair/" + room.style().name().toLowerCase(Locale.ROOT));
        }

        private static StructurePlaceSettings settings(int radius, int turns) {
            return new StructurePlaceSettings().setRotation(Rotation.values()[Math.floorMod(turns, 4)])
                    .setRotationPivot(new BlockPos(radius, 0, radius))
                    .setLiquidSettings(LiquidSettings.IGNORE_WATERLOGGING);
        }

        @Override
        protected void addAdditionalSaveData(StructurePieceSerializationContext ctx, CompoundTag tag) {
            super.addAdditionalSaveData(ctx, tag);
            tag.putInt("Turn", getRotation().ordinal());
        }

        @Override
        protected void handleDataMarker(String marker, BlockPos pos, ServerLevelAccessor world,
                                        RandomSource seed, BoundingBox bounds) {}
    }

    /** Overwrites the wall sockets only on connected graph edges. Always generated after rooms. */
    static final class Hall extends StructurePiece {
        private final BlockPos from, to;
        private final boolean bossDoor;

        static Hall connect(BlockPos a, int radiusA, BlockPos b, int radiusB, boolean bossDoor) {
            var forward = along(a,b);
            var first = a.relative(forward, radiusA);
            var last = b.relative(forward.getOpposite(), radiusB);
            return first.getY() <= last.getY() ? new Hall(first,last,bossDoor) : new Hall(last,first,bossDoor);
        }

        private Hall(BlockPos from, BlockPos to, boolean bossDoor) {
            super(LairContent.HALL.get(), 0, new BoundingBox(Math.min(from.getX(),to.getX())-2,from.getY()-2,
                    Math.min(from.getZ(),to.getZ())-2,Math.max(from.getX(),to.getX())+2,to.getY()+4,Math.max(from.getZ(),to.getZ())+2));
            this.from=from;
            this.to=to;
            this.bossDoor=bossDoor;
        }

        Hall(CompoundTag saved) {
            super(LairContent.HALL.get(), saved);
            from=BlockPos.of(saved.getLong("From"));
            to=BlockPos.of(saved.getLong("To"));
            bossDoor=saved.getBoolean("BossDoor");
        }

        @Override
        protected void addAdditionalSaveData(StructurePieceSerializationContext ctx, CompoundTag tag) {
            tag.putLong("From", from.asLong());
            tag.putLong("To", to.asLong());
            tag.putBoolean("BossDoor", bossDoor);
        }

        @Override
        public void postProcess(WorldGenLevel world, StructureManager manager, ChunkGenerator generator,
                                RandomSource rng, BoundingBox clip, ChunkPos chunk, BlockPos pivot) {
            Direction axis=along(from,to);
            Direction cross=axis.getClockWise();
            int len=Math.abs(from.getX()-to.getX())+Math.abs(from.getZ()-to.getZ());
            int climb=to.getY()-from.getY();
            for (int step=0;step<=len;step++) {
                boolean stair=step>0 && step<=climb;
                int rise=Math.min(Math.max(0,step-1),climb);
                BlockPos middle=from.relative(axis,step).above(rise);
                for (int side=-2;side<=2;side++) {
                    BlockPos cell=middle.relative(cross,side);
                    set(world,clip,cell.below(2),WALL);
                    set(world,clip,cell.below(), side==0 && bossDoor ? CARVED : FLOOR);
                    for (int y=0;y<=3;y++) {
                        BlockState state;
                        if (Math.abs(side)==2) state=y==2 && (step==1 || step==len-1) ? LAMP : WALL;
                        else if (y==0 && stair) state=Blocks.POLISHED_BLACKSTONE_BRICK_STAIRS.defaultBlockState()
                                .setValue(BlockStateProperties.HORIZONTAL_FACING,axis);
                        else state=CAVE;
                        set(world,clip,cell.above(y),state);
                    }
                    set(world,clip,cell.above(4),WALL);
                }
            }
        }
    }

    /** Sealed, lit ladder shaft with a weather-covered surface entrance and unobstructed return. */
    static final class Shaft extends StructurePiece {
        private final BlockPos lower;
        private final int topY;

        Shaft(BlockPos lower,int topY) {
            super(LairContent.SHAFT.get(),0,new BoundingBox(lower.getX()-4,lower.getY()-2,lower.getZ()-4,
                    lower.getX()+4,topY+4,lower.getZ()+4));
            this.lower=lower;
            this.topY=topY;
        }

        Shaft(CompoundTag saved) {
            super(LairContent.SHAFT.get(),saved);
            lower=BlockPos.of(saved.getLong("Lower"));
            topY=saved.getInt("TopY");
        }

        @Override
        protected void addAdditionalSaveData(StructurePieceSerializationContext ctx, CompoundTag tag) {
            tag.putLong("Lower",lower.asLong());
            tag.putInt("TopY",topY);
        }

        @Override
        public void postProcess(WorldGenLevel world, StructureManager manager, ChunkGenerator generator,
                                RandomSource rng, BoundingBox clip, ChunkPos chunk, BlockPos pivot) {
            for (int y=lower.getY()-1;y<=topY+4;y++) {
                for (int dx=-3;dx<=3;dx++) for (int dz=-3;dz<=3;dz++) {
                    boolean ladder=dx==-2 && dz==0;
                    boolean wall=Math.abs(dx)==3 || Math.abs(dz)==3;
                    boolean lowerDoor=dx==3 && Math.abs(dz)<=1 && y>=lower.getY() && y<=lower.getY()+3;
                    boolean topDoor=Math.abs(dz)==3 && Math.abs(dx)<=1 && y>=topY && y<topY+3;
                    BlockState state;
                    if (y==lower.getY()-1 || y==topY+4) state=WALL;
                    else if (wall && !lowerDoor && !topDoor)
                        state=(dz==3 && dx==2 && (y-lower.getY())%5==1) ? LAMP : WALL;
                    else if (ladder && y<topY) state=Blocks.LADDER.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING,Direction.EAST);
                    else if (y==topY-1) state=FLOOR;
                    else if (y==topY && dx==-1 && dz==0) state=LAMP;
                    else state=CAVE;
                    set(world,clip,new BlockPos(lower.getX()+dx,y,lower.getZ()+dz),state);
                }
            }
            // Stone apron beyond both openings; no drop through an unknown cliff edge.
            for (int dz : new int[]{-4,4}) {
                for (int dx=-1;dx<=1;dx++) {
                    set(world,clip,new BlockPos(lower.getX()+dx,topY-2,lower.getZ()+dz),WALL);
                    set(world,clip,new BlockPos(lower.getX()+dx,topY-1,lower.getZ()+dz),FLOOR);
                    for (int y=topY;y<=topY+2;y++) set(world,clip,new BlockPos(lower.getX()+dx,y,lower.getZ()+dz),CAVE);
                }
            }
        }
    }

    private static Direction along(BlockPos a, BlockPos b) {
        if (a.getX()!=b.getX()) return a.getX()<b.getX() ? Direction.EAST : Direction.WEST;
        return a.getZ()<b.getZ() ? Direction.SOUTH : Direction.NORTH;
    }

    private static void set(WorldGenLevel world, BoundingBox clip, BlockPos pos, BlockState state) {
        if (clip.isInside(pos)) world.setBlock(pos,state,Block.UPDATE_CLIENTS);
    }
}
