package com.abytzu.arcanebackpacks.screen;

import net.minecraft.inventory.Inventory;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.screen.slot.Slot;
import net.minecraft.item.ItemStack;

/**
 * @author Abytzu
 */
public class DummySlot extends Slot {

    private static final Inventory EMPTY_INVENTORY = new Inventory() {
        @Override
        public int size() { return 0; }

        @Override
        public boolean isEmpty() { return true; }

        @Override
        public ItemStack getStack(int slot) { return ItemStack.EMPTY; }

        @Override
        public ItemStack removeStack(int slot, int amount) { return ItemStack.EMPTY; }

        @Override
        public ItemStack removeStack(int slot) { return ItemStack.EMPTY; }

        @Override
        public void setStack(int slot, ItemStack stack) {}

        @Override
        public void markDirty() {}

        @Override
        public boolean canPlayerUse(PlayerEntity player) { return false; }

        @Override
        public void clear() {}
    };

    public DummySlot(int index, int x, int y) {
        super(EMPTY_INVENTORY, index, x, y);
    }

    @Override
    public ItemStack getStack() { return ItemStack.EMPTY; }

    @Override
    public void setStack(ItemStack stack) {}

    @Override
    public void markDirty() {}

    @Override
    public int getMaxItemCount() {
        ItemStack stack = this.getStack();
        return stack.isEmpty() ? 64 : stack.getMaxCount();
    }

    @Override
    public ItemStack takeStack(int count) { return ItemStack.EMPTY; }
}
