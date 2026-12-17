package com.shinoow.abyssalcraft.ritual;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

public final class RitualVesselEntity extends BlockEntity {
    static final int BUFFER_CAPACITY = 4_000;
    private static final int ENERGY_PER_PULSE = 500;
    private static final int SOURCE_RADIUS = 3;

    private ItemStack offering = ItemStack.EMPTY;
    private int energy;

    RitualVesselEntity(BlockPos pos, BlockState state) { super(RitualContent.VESSEL.get(), pos, state); }

    ItemStack offering() { return offering; }
    int energy() { return energy; }

    void setOffering(ItemStack next) {
        offering = next.isEmpty() ? ItemStack.EMPTY : next.copyWithCount(1);
        setChanged();
        if (level != null && !level.isClientSide) {
            BlockState state = getBlockState();
            level.sendBlockUpdated(worldPosition, state, state, Block.UPDATE_CLIENTS);
        }
    }

    void deductEnergy(int amount) {
        energy = Math.max(0, energy - Math.max(0, amount));
        setChanged();
    }

    static void charge(Level level, BlockPos pos, BlockState state, RitualVesselEntity vessel) {
        if (level.isClientSide || vessel.energy == BUFFER_CAPACITY
                || Math.floorMod(level.getGameTime() + pos.asLong(), 20) != 0) return;
        for (BlockPos target : BlockPos.betweenClosed(
                pos.offset(-SOURCE_RADIUS, -1, -SOURCE_RADIUS),
                pos.offset(SOURCE_RADIUS, 2, SOURCE_RADIUS))) {
            if (level.hasChunkAt(target) && level.getBlockState(target).is(RitualContent.STATUE.get())) {
                vessel.energy = Math.min(BUFFER_CAPACITY, vessel.energy + ENERGY_PER_PULSE);
                vessel.setChanged();
                return;
            }
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        if (!offering.isEmpty()) tag.put("offering", offering.save(registries));
        tag.putInt("potential_energy", energy);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        ItemStack stored = ItemStack.parseOptional(registries, tag.getCompound("offering"));
        offering = stored.isEmpty() ? ItemStack.EMPTY : stored.copyWithCount(1);
        energy = Math.clamp(tag.getInt("potential_energy"), 0, BUFFER_CAPACITY);
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return saveWithoutMetadata(registries);
    }

    @Override
    public ClientboundBlockEntityDataPacket getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
