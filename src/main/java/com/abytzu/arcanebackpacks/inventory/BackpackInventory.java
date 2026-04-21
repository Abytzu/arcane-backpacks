package com.abytzu.arcanebackpacks.inventory;

import com.abytzu.arcanebackpacks.component.BackpackContentsComponent;
import com.abytzu.arcanebackpacks.registry.ModRegistries;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.inventory.Inventory;
import net.minecraft.item.ItemStack;

/**
 * A live Inventory backed by the DataComponent on the backpack ItemStack.
 * All mutations are immediately saved back into the stack's component.
 */
public class BackpackInventory implements Inventory {

    private final ItemStack backpackStack;
    private final ItemStack[] stacks;
    private final int size;

    public BackpackInventory(ItemStack backpackStack, int slots) {
        this.backpackStack = backpackStack;
        this.size = slots;

        BackpackContentsComponent component = backpackStack.get(ModRegistries.BACKPACK_CONTENTS);
        if (component != null) {
            this.stacks = component.toArray(slots);
        } else {
            this.stacks = new ItemStack[slots];
            java.util.Arrays.fill(this.stacks, ItemStack.EMPTY);
        }
    }

    @Override public int size() { return size; }
    @Override public boolean isEmpty() {
        for (ItemStack s : stacks) if (!s.isEmpty()) return false;
        return true;
    }

    @Override
    public ItemStack getStack(int slot) {
        return stacks[slot];
    }

    @Override
    public ItemStack removeStack(int slot, int amount) {
        ItemStack result = stacks[slot].split(amount);
        if (!result.isEmpty()) markDirty();
        return result;
    }

    @Override
    public ItemStack removeStack(int slot) {
        ItemStack s = stacks[slot];
        stacks[slot] = ItemStack.EMPTY;
        markDirty();
        return s;
    }

    @Override
    public void setStack(int slot, ItemStack stack) {
        stacks[slot] = stack;
        if (!stack.isEmpty() && stack.getCount() > getMaxCountPerStack()) {
            stack.setCount(getMaxCountPerStack());
        }
        markDirty();
    }

    @Override
    public void markDirty() {
        backpackStack.set(ModRegistries.BACKPACK_CONTENTS, BackpackContentsComponent.fromArray(stacks));
    }

    @Override
    public boolean canPlayerUse(PlayerEntity player) { return true; }

    @Override
    public void clear() {
        java.util.Arrays.fill(stacks, ItemStack.EMPTY);
        markDirty();
    }

    /** Prevent putting backpacks inside backpacks of the same type (no recursion crash). */
    @Override
    public boolean isValid(int slot, ItemStack stack) {
        return !(stack.getItem() == backpackStack.getItem());
    }
}
