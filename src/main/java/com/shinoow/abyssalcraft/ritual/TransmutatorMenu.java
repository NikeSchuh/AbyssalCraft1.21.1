// SPDX-License-Identifier: LGPL-3.0-only
package com.shinoow.abyssalcraft.ritual;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

final class TransmutatorMenu extends AbstractContainerMenu {
    private static final int MACHINE_COUNT = 3;
    private static final int HOTBAR_START = MACHINE_COUNT + 27;
    private static final int LAST_SLOT = MACHINE_COUNT + 36;
    private final Container machine;
    private final ContainerData data;

    TransmutatorMenu(int id, Inventory player) {
        this(id, player, new SimpleContainer(MACHINE_COUNT), new SimpleContainerData(3));
    }

    TransmutatorMenu(int id, Inventory player, Container machine, ContainerData data) {
        super(TransmutatorContent.MENU.get(), id);
        checkContainerSize(machine, MACHINE_COUNT);
        checkContainerDataCount(data, 3);
        this.machine = machine;
        this.data = data;
        addSlot(new Slot(machine, TransmutatorBlockEntity.INPUT, 56, 17));
        addSlot(new Slot(machine, TransmutatorBlockEntity.FUEL, 56, 53) {
            @Override public boolean mayPlace(ItemStack stack) { return Transmutations.fuel(stack) > 0; }
        });
        addSlot(new Slot(machine, TransmutatorBlockEntity.OUTPUT, 116, 35) {
            @Override public boolean mayPlace(ItemStack stack) { return false; }
            @Override public void onTake(Player user, ItemStack stack) {
                if (user.level() instanceof ServerLevel level) {
                    float exact = Transmutations.experience(stack);
                    int xp = (int)exact;
                    if (user.getRandom().nextFloat() < exact - xp) xp++;
                    if (xp > 0) ExperienceOrb.award(level, user.position(), xp);
                }
                super.onTake(user, stack);
            }
        });

        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) addSlot(new Slot(player, 9 + row * 9 + col, 8 + col * 18, 84 + row * 18));
        }
        for (int col = 0; col < 9; col++) addSlot(new Slot(player, col, 8 + col * 18, 142));
        addDataSlots(data);
    }

    int progress() { return data.get(2); }
    int burn() { return data.get(0); }
    int duration() { return data.get(1); }

    @Override public boolean stillValid(Player player) { return machine.stillValid(player); }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        if (index < 0 || index >= slots.size()) return ItemStack.EMPTY;
        Slot slot = slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;

        ItemStack original = slot.getItem().copy();
        ItemStack remaining = original.copy();
        boolean moved;
        if (index < MACHINE_COUNT) {
            moved = moveItemStackTo(remaining, MACHINE_COUNT, LAST_SLOT, index == TransmutatorBlockEntity.OUTPUT);
        } else {
            // Some materials (Coralium Brick in particular) can be processed or fuel the
            // machine. Shift-click chooses input first; put it in the bottom slot for fuel.
            boolean canProcess = Transmutations.recipe(remaining) != null;
            boolean canBurn = Transmutations.fuel(remaining) > 0;
            moved = canProcess && moveItemStackTo(remaining, TransmutatorBlockEntity.INPUT, TransmutatorBlockEntity.INPUT + 1, false);
            if (!moved && canBurn) moved = moveItemStackTo(remaining, TransmutatorBlockEntity.FUEL, TransmutatorBlockEntity.FUEL + 1, false);
            if (!moved) moved = index < HOTBAR_START
                    ? moveItemStackTo(remaining, HOTBAR_START, LAST_SLOT, false)
                    : moveItemStackTo(remaining, MACHINE_COUNT, HOTBAR_START, false);
        }
        if (!moved || remaining.getCount() == original.getCount()) return ItemStack.EMPTY;
        int taken = original.getCount() - remaining.getCount();
        slot.set(remaining.isEmpty() ? ItemStack.EMPTY : remaining);
        slot.onTake(player, original.copyWithCount(taken));
        return original;
    }
}
