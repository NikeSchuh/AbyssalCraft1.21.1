// SPDX-License-Identifier: LGPL-3.0-only
package com.shinoow.abyssalcraft.ritual;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.Container;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

final class TransmutatorBlockEntity extends BlockEntity implements WorldlyContainer, MenuProvider {
    static final int INPUT = 0;
    static final int FUEL = 1;
    static final int OUTPUT = 2;
    static final int SLOT_COUNT = 3;
    private static final int[] TOP_SLOTS = {INPUT};
    private static final int[] SIDE_SLOTS = {FUEL};
    private static final int[] BOTTOM_SLOTS = {OUTPUT, FUEL};

    private final NonNullList<ItemStack> slots = NonNullList.withSize(SLOT_COUNT, ItemStack.EMPTY);
    private int burn;
    private int burnDuration;
    private int progress;

    private final ContainerData fields = new ContainerData() {
        @Override public int get(int index) {
            return switch (index) {
                case 0 -> burn;
                case 1 -> burnDuration;
                case 2 -> progress;
                default -> 0;
            };
        }
        // Server data are authoritative; the client menu has its own SimpleContainerData.
        @Override public void set(int index, int value) {}
        @Override public int getCount() { return 3; }
    };

    TransmutatorBlockEntity(BlockPos pos, BlockState state) {
        super(TransmutatorContent.ENTITY.get(), pos, state);
    }

    static void tick(Level level, BlockPos pos, BlockState state, TransmutatorBlockEntity machine) {
        if (level.isClientSide) return;
        int previousBurn = machine.burn;
        int previousTicks = machine.progress;
        if (machine.burn > 0) machine.burn--;

        ItemStack input = machine.getItem(INPUT);
        Transmutations.Recipe recipe = Transmutations.recipe(input);
        ItemStack product = recipe == null ? ItemStack.EMPTY : recipe.newOutput();
        boolean fits = machine.canAcceptOutput(product);
        boolean changedSlots = false;

        if (machine.burn == 0 && fits) {
            ItemStack fuel = machine.getItem(FUEL);
            int supply = Transmutations.fuel(fuel);
            if (supply > 0) {
                machine.burn = supply;
                machine.burnDuration = supply;
                ItemStack remainder = fuel.getCraftingRemainingItem();
                fuel.shrink(1);
                if (fuel.isEmpty()) machine.slots.set(FUEL, remainder);
                changedSlots = true;
            }
        }

        if (machine.burn > 0 && fits) {
            if (++machine.progress >= Transmutations.CYCLE) {
                machine.finish(input, product);
                machine.progress = 0;
                changedSlots = true;
            }
        } else {
            // The legacy machine resets rather than banking partial processing without heat.
            machine.progress = 0;
        }

        if (state.getValue(TransmutatorBlock.LIT) != (machine.burn > 0)) {
            level.setBlock(pos, state.setValue(TransmutatorBlock.LIT, machine.burn > 0), Block.UPDATE_ALL);
        }
        if (changedSlots || previousBurn != machine.burn || previousTicks != machine.progress) {
            machine.setChanged();
        }
    }

    private boolean canAcceptOutput(ItemStack product) {
        if (product.isEmpty() || product.getCount() > getMaxStackSize(product)) return false;
        ItemStack existing = getItem(OUTPUT);
        return existing.isEmpty() || (ItemStack.isSameItemSameComponents(existing, product)
                && existing.getCount() + product.getCount() <= getMaxStackSize(existing));
    }

    private void finish(ItemStack input, ItemStack product) {
        if (getItem(OUTPUT).isEmpty()) slots.set(OUTPUT, product.copy());
        else getItem(OUTPUT).grow(product.getCount());
        input.shrink(1);
        if (input.isEmpty()) slots.set(INPUT, ItemStack.EMPTY);
    }

    // Package-private views used by GameTests; synchronization is through container data.
    int progress() { return progress; }
    int burn() { return burn; }

    @Override public int getContainerSize() { return SLOT_COUNT; }
    @Override public boolean isEmpty() { return slots.stream().allMatch(ItemStack::isEmpty); }
    @Override public ItemStack getItem(int slot) { return slots.get(slot); }

    @Override
    public ItemStack removeItem(int slot, int count) {
        ItemStack removed = ContainerHelper.removeItem(slots, slot, count);
        if (!removed.isEmpty()) {
            if (slot == INPUT && slots.get(INPUT).isEmpty()) progress = 0;
            setChanged();
        }
        return removed;
    }

    @Override
    public ItemStack removeItemNoUpdate(int slot) {
        ItemStack removed = ContainerHelper.takeItem(slots, slot);
        if (slot == INPUT) progress = 0;
        return removed;
    }

    @Override
    public void setItem(int slot, ItemStack stack) {
        ItemStack prior = getItem(slot);
        if (slot == INPUT && !ItemStack.isSameItemSameComponents(prior, stack)) progress = 0;
        slots.set(slot, stack.isEmpty() ? ItemStack.EMPTY : stack.copyWithCount(
                Math.min(stack.getCount(), getMaxStackSize(stack))));
        setChanged();
    }

    @Override
    public void clearContent() {
        for (int i = 0; i < slots.size(); i++) slots.set(i, ItemStack.EMPTY);
        progress = 0;
        setChanged();
    }

    @Override public boolean stillValid(Player player) { return Container.stillValidBlockEntity(this, player); }

    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        return slot == INPUT || (slot == FUEL && Transmutations.fuel(stack) > 0);
    }

    @Override
    public int[] getSlotsForFace(Direction side) {
        if (side == Direction.UP) return TOP_SLOTS.clone();
        if (side == Direction.DOWN) return BOTTOM_SLOTS.clone();
        return SIDE_SLOTS.clone();
    }

    @Override
    public boolean canPlaceItemThroughFace(int slot, ItemStack stack, Direction side) {
        return canPlaceItem(slot, stack)
                && (side == Direction.UP ? slot == INPUT : side != Direction.DOWN && slot == FUEL);
    }

    @Override
    public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) {
        return side == Direction.DOWN && (slot == OUTPUT || (slot == FUEL && stack.is(Items.BUCKET)));
    }

    @Override public Component getDisplayName() {
        return Component.translatable("block.abyssalcraft.transmutator");
    }

    @Override
    public AbstractContainerMenu createMenu(int windowId, Inventory inventory, Player player) {
        return new TransmutatorMenu(windowId, inventory, this, fields);
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider lookup) {
        super.saveAdditional(tag, lookup);
        ContainerHelper.saveAllItems(tag, slots, lookup);
        tag.putInt("burn", burn);
        tag.putInt("burn_duration", burnDuration);
        tag.putInt("progress", progress);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider lookup) {
        super.loadAdditional(tag, lookup);
        for (int i = 0; i < slots.size(); i++) slots.set(i, ItemStack.EMPTY);
        ContainerHelper.loadAllItems(tag, slots, lookup);
        burnDuration = Math.clamp(tag.getInt("burn_duration"), 0, 20_000);
        burn = Math.clamp(tag.getInt("burn"), 0, burnDuration);
        progress = slots.get(INPUT).isEmpty() ? 0 : Math.clamp(tag.getInt("progress"), 0, Transmutations.CYCLE - 1);
    }
}
