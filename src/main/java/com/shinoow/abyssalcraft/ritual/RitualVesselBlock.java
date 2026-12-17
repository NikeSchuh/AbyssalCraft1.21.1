package com.shinoow.abyssalcraft.ritual;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

final class RitualVesselBlock extends Block implements EntityBlock {
    enum Role { ALTAR, PEDESTAL, CHARGER }
    private static final VoxelShape ALTAR_SHAPE = Shapes.or(
            Block.box(1, 0, 1, 15, 3, 15), Block.box(4, 3, 4, 12, 11, 12), Block.box(1, 11, 1, 15, 16, 15));
    private static final VoxelShape PEDESTAL_SHAPE = Shapes.or(
            Block.box(2, 0, 2, 14, 3, 14), Block.box(5, 3, 5, 11, 12, 11), Block.box(3, 12, 3, 13, 16, 13));

    final Role role;
    final int tier;

    RitualVesselBlock(Properties props, Role role, int tier) {
        super(props);
        this.role = role;
        this.tier = tier;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new RitualVesselEntity(pos, state);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return role == Role.ALTAR ? ALTAR_SHAPE : PEDESTAL_SHAPE;
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (level.isClientSide || role != Role.CHARGER || type != RitualContent.VESSEL.get()) return null;
        return (world, pos, block, entity) -> RitualVesselEntity.charge(world, pos, block, (RitualVesselEntity) entity);
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack held, BlockState state, Level level, BlockPos pos,
            Player player, InteractionHand hand, BlockHitResult hit) {
        if (held.isEmpty()) return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        if (!(level.getBlockEntity(pos) instanceof RitualVesselEntity vessel)) return ItemInteractionResult.FAIL;

        if (held.getItem() instanceof NecronomiconItem book) {
            if (level instanceof ServerLevel server && player instanceof ServerPlayer user) {
                switch (role) {
                    case ALTAR -> RitualCircle.perform(server, pos, this, vessel, user, held, book);
                    case CHARGER -> {
                        int moved = book.addEnergy(held, vessel.energy());
                        vessel.deductEnergy(moved);
                        player.displayClientMessage(Component.translatable(moved > 0
                                ? "abyssalcraft.ritual.charge" : "abyssalcraft.ritual.charge_none",
                                moved, book.energy(held), book.capacity(), vessel.energy()), true);
                    }
                    case PEDESTAL -> player.displayClientMessage(Component.translatable(
                            "abyssalcraft.ritual.pedestal_book"), true);
                }
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide);
        }

        if (role == Role.CHARGER) return ItemInteractionResult.SKIP_DEFAULT_BLOCK_INTERACTION;
        if (!vessel.offering().isEmpty()) {
            if (!level.isClientSide) player.displayClientMessage(Component.translatable(
                    "abyssalcraft.ritual.occupied", vessel.offering().getHoverName()), true);
            return ItemInteractionResult.sidedSuccess(level.isClientSide);
        }

        if (!level.isClientSide) {
            vessel.setOffering(held.copyWithCount(1));
            if (!player.getAbilities().instabuild) held.shrink(1);
            player.displayClientMessage(Component.translatable("abyssalcraft.ritual.placed",
                    vessel.offering().getHoverName()), true);
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos,
            Player player, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof RitualVesselEntity vessel)) return InteractionResult.PASS;
        if (!level.isClientSide) {
            if (role == Role.CHARGER) {
                player.displayClientMessage(Component.translatable(
                        "abyssalcraft.ritual.buffer", vessel.energy(), RitualVesselEntity.BUFFER_CAPACITY), true);
            } else if (!vessel.offering().isEmpty()) {
                ItemStack offering = vessel.offering().copy();
                vessel.setOffering(ItemStack.EMPTY);
                if (!player.addItem(offering)) player.drop(offering, false);
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState replacement, boolean moving) {
        if (!state.is(replacement.getBlock()) && !level.isClientSide &&
                level.getBlockEntity(pos) instanceof RitualVesselEntity vessel && !vessel.offering().isEmpty()) {
            Containers.dropItemStack(level, pos.getX() + .5, pos.getY() + .75, pos.getZ() + .5, vessel.offering().copy());
            vessel.setOffering(ItemStack.EMPTY);
        }
        super.onRemove(state, level, pos, replacement, moving);
    }
}
