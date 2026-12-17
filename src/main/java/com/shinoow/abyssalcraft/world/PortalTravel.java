// SPDX-License-Identifier: LGPL-3.0-only
package com.shinoow.abyssalcraft.world;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.portal.DimensionTransition;
import net.minecraft.world.phys.Vec3;

final class PortalTravel {
    private static final int ARRIVAL_SEARCH = 12;
    private static final Direction[] EXITS = {Direction.EAST, Direction.WEST, Direction.NORTH, Direction.SOUTH};
    private static final int[][] NEARBY = {
            {0, 0}, {8, 0}, {-8, 0}, {0, 8}, {0, -8}, {16, 0}, {-16, 0}, {0, 16}, {0, -16},
            {8, 8}, {-8, 8}, {8, -8}, {-8, -8}
    };

    private PortalTravel() {}

    static boolean openSource(ServerLevel level, BlockPos pos, Direction.Axis facing, RealmRoute target,
                              boolean exists) {
        if (level.isOutsideBuildHeight(pos) || level.isOutsideBuildHeight(pos.above())
                || !level.getWorldBorder().isWithinBounds(pos)) return false;
        BlockState gateway = level.getBlockState(pos.above());
        if (!gateway.isAir() && !gateway.is(WorldContent.GATEWAY_FIELD.get())) return false;
        if (!exists) {
            if (!level.getBlockState(pos).isAir() || !level.getBlockState(pos.above(2)).isAir()) return false;
            if (!level.setBlock(pos, WorldContent.PORTAL_ANCHOR.get().defaultBlockState(), Block.UPDATE_ALL))
                return false;
        }
        if (!(level.getBlockEntity(pos) instanceof PortalAnchorEntity anchor)) return false;
        if (anchor.target() != null && anchor.target() != target) return false;
        if (!gateway.is(WorldContent.GATEWAY_FIELD.get()) &&
                !level.setBlock(pos.above(), field(facing), Block.UPDATE_ALL)) return false;
        if (anchor.target() == null) anchor.bind(target, null);
        return true;
    }

    static void travel(ServerLevel source, BlockPos anchorPos, ServerPlayer player) {
        if (player.isOnPortalCooldown() || player.isSpectator() || !player.isAlive()
                || player.isPassenger() || player.isVehicle()) return;
        if (!(source.getBlockEntity(anchorPos) instanceof PortalAnchorEntity anchor)) return;
        RealmRoute origin = RealmRoute.byLocation(source.dimension().location().toString());
        RealmRoute target = anchor.target();
        if (origin == null || !origin.isAdjacentTo(target)) return;
        ServerLevel destination = source.getServer().getLevel(WorldContent.dimension(target));
        if (destination == null || !player.canChangeDimensions(source, destination)) return;

        BlockPos partner = anchor.reciprocal();
        if (!isReciprocal(destination, partner, origin, anchorPos)) {
            partner = createDestination(destination, anchorPos, origin, anchorPos);
            if (partner == null) {
                deny(player);
                return;
            }
            anchor.bind(target, partner);
        }

        BlockPos arrival = nearbyExit(destination, partner);
        if (arrival == null) {
            deny(player);
            return;
        }
        change(player, destination, arrival);
    }

    static void voidFall(ServerPlayer player) {
        ServerLevel source = player.serverLevel();
        ServerLevel destination = source.getServer().getLevel(WorldContent.dimension(RealmRoute.DARK_REALM));
        if (destination == null || !player.canChangeDimensions(source, destination)) return;

        // A void fall has no source anchor. Reset on dry terrain, avoiding a fragile
        // portal deposited at the immaterial fall position.
        BlockPos preferred = player.blockPosition();
        BlockPos stand = findGround(destination, preferred);
        if (stand == null) stand = createFloor(destination, preferred);
        if (stand == null) return;
        change(player, destination, stand);
        player.displayClientMessage(Component.translatable("message.abyssalcraft.omothol_fall"), true);
    }

    private static void change(ServerPlayer player, ServerLevel destination, BlockPos stand) {
        DimensionTransition transition = new DimensionTransition(destination, Vec3.atBottomCenterOf(stand),
                Vec3.ZERO, player.getYRot(), player.getXRot(),
                DimensionTransition.PLAY_PORTAL_SOUND.then(DimensionTransition.PLACE_PORTAL_TICKET));
        player.setPortalCooldown(60);
        player.fallDistance = 0.0F;
        player.changeDimension(transition);
    }

    private static void deny(ServerPlayer player) {
        player.setPortalCooldown(60);
        player.displayClientMessage(Component.translatable("message.abyssalcraft.gateway_exit_blocked"), true);
    }

    private static boolean isReciprocal(ServerLevel level, BlockPos paired, RealmRoute origin, BlockPos source) {
        return paired != null && level.getWorldBorder().isWithinBounds(paired)
                && level.getBlockState(paired.above()).is(WorldContent.GATEWAY_FIELD.get())
                && level.getBlockEntity(paired) instanceof PortalAnchorEntity partner
                && partner.target() == origin && source.equals(partner.reciprocal());
    }

    private static BlockPos createDestination(ServerLevel level, BlockPos preferred, RealmRoute origin,
                                               BlockPos originAnchor) {
        BlockPos dest = null;
        for (int[] offset : NEARBY) {
            BlockPos stand = ground(level, preferred.getX() + offset[0], preferred.getZ() + offset[1]);
            if (stand != null && canAnchor(level, stand) && nearbyExit(level, stand) != null) {
                dest = stand;
                break;
            }
        }
        if (dest == null) {
            dest = createFloor(level, preferred);
            if (dest == null) return null;
        }
        if (!canAnchor(level, dest)) return null;
        if (!level.setBlock(dest, WorldContent.PORTAL_ANCHOR.get().defaultBlockState(), Block.UPDATE_ALL))
            return null;
        if (!(level.getBlockEntity(dest) instanceof PortalAnchorEntity anchor)) return null;
        if (!level.setBlock(dest.above(), field(Direction.Axis.X), Block.UPDATE_ALL)) {
            level.removeBlock(dest, false);
            return null;
        }
        anchor.bind(origin, originAnchor);
        return dest;
    }

    private static BlockState field(Direction.Axis playerAxis) {
        return WorldContent.GATEWAY_FIELD.get().defaultBlockState().setValue(
                BlockStateProperties.HORIZONTAL_AXIS, playerAxis == Direction.Axis.X ? Direction.Axis.Z : Direction.Axis.X);
    }

    private static BlockPos findGround(ServerLevel level, BlockPos origin) {
        for (int[] offset : NEARBY) {
            BlockPos stand = ground(level, origin.getX() + offset[0], origin.getZ() + offset[1]);
            if (stand != null) return stand;
        }
        return null;
    }

    private static BlockPos ground(ServerLevel level, int x, int z) {
        if (!level.getWorldBorder().isWithinBounds(new BlockPos(x, 64, z))) return null;
        int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
        BlockPos pos = new BlockPos(x, y, z);
        return canStand(level, pos) ? pos : null;
    }

    private static BlockPos nearbyExit(ServerLevel level, BlockPos anchor) {
        for (int distance = 1; distance <= ARRIVAL_SEARCH; distance++) {
            for (Direction side : EXITS) {
                BlockPos candidate = anchor.relative(side, distance);
                for (int dy : new int[]{0, 1, -1, 2, -2})
                    if (canStand(level, candidate.above(dy))) return candidate.above(dy);
            }
        }
        return null;
    }

    private static boolean canStand(ServerLevel level, BlockPos pos) {
        if (level.isOutsideBuildHeight(pos.below()) || level.isOutsideBuildHeight(pos.above())
                || !level.getWorldBorder().isWithinBounds(pos)) return false;
        BlockState floor = level.getBlockState(pos.below());
        return floor.isFaceSturdy(level, pos.below(), Direction.UP) && floor.getFluidState().isEmpty()
                && !floor.is(Blocks.MAGMA_BLOCK) && !floor.is(Blocks.CAMPFIRE) && !floor.is(Blocks.SOUL_CAMPFIRE)
                && level.getBlockState(pos).isAir() && level.getBlockState(pos.above()).isAir();
    }

    private static boolean canAnchor(ServerLevel level, BlockPos pos) {
        return canStand(level, pos) && !level.isOutsideBuildHeight(pos.above(2))
                && level.getBlockState(pos.above(2)).isAir();
    }

    /** Make a small floor only in a completely empty column. Never replace existing blocks or fluids. */
    private static BlockPos createFloor(ServerLevel level, BlockPos preferred) {
        int baseY = Math.max(level.getMinBuildHeight() + 8, Math.min(64, level.getMaxBuildHeight() - 8));
        // A void or ocean still gets a usable landing. Try nearby columns plus the world centre.
        for (BlockPos sample : new BlockPos[]{preferred, level.getSharedSpawnPos(), BlockPos.ZERO}) {
            for (int[] offset : NEARBY) {
                int x = sample.getX() + offset[0], z = sample.getZ() + offset[1];
                int column = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
                int y = Math.max(baseY, column + 2);
                BlockPos floor = new BlockPos(x, y, z);
                if (level.isOutsideBuildHeight(floor.above(3)) || !clearFloor(level, floor)) continue;
                for (int dx = -2; dx <= 2; dx++)
                    for (int dz = -2; dz <= 2; dz++)
                        level.setBlock(floor.offset(dx, 0, dz), Blocks.POLISHED_BLACKSTONE.defaultBlockState(),
                                Block.UPDATE_ALL);
                return floor.above();
            }
        }
        return null;
    }

    private static boolean clearFloor(ServerLevel level, BlockPos floor) {
        for (int dx = -2; dx <= 2; dx++)
            for (int dz = -2; dz <= 2; dz++)
                for (int dy = 0; dy <= 3; dy++) {
                    BlockPos p = floor.offset(dx, dy, dz);
                    if (!level.getWorldBorder().isWithinBounds(p) || !level.getBlockState(p).isAir())
                        return false;
                }
        return true;
    }
}
