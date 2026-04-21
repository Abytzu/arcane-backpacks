package com.abytzu.arcanebackpacks.storage;

import com.mojang.serialization.DataResult;
import com.abytzu.arcanebackpacks.BackpackItem;
import com.abytzu.arcanebackpacks.BackpackType;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.NbtOps;
import net.minecraft.item.BlockItem;
import net.minecraft.item.ItemStack;
import net.minecraft.component.type.ContainerComponent;
import net.minecraft.block.ShulkerBoxBlock;

import java.nio.file.Path;
import java.util.*;

import net.minecraft.inventory.Inventory;
import net.minecraft.entity.player.PlayerEntity;

/**
 * @author Abytzu
 */
public class BackpackInventory implements Inventory {

    private final boolean remote;
    private final ArrayList<ItemStack> stacks = new ArrayList<>();

    private final int inventoryIndex;
    public Set<Integer> bagsInThisBag = new HashSet<>();
    public Set<Integer> bagsDirectlyInThisBag = new HashSet<>();
    public Set<Integer> bagsThisBagIsIn = new HashSet<>();
    public Set<Integer> bagsThisBagIsDirectlyIn = new HashSet<>();
    public int layer;

    public BackpackInventory(boolean remote, int inventoryIndex, int slots, Set<Integer> bagsInThisBag, Set<Integer> bagsThisBagIsIn, int layer) {
        this.remote = remote;
        this.inventoryIndex = inventoryIndex;
        for (int a = 0; a < slots; a++) this.stacks.add(ItemStack.EMPTY);
        this.bagsInThisBag.addAll(bagsInThisBag);
        this.bagsThisBagIsIn.addAll(bagsThisBagIsIn);
        this.layer = layer;
    }

    public BackpackInventory(boolean remote, int inventoryIndex, int slots) {
        this.remote = remote;
        this.inventoryIndex = inventoryIndex;
        for (int a = 0; a < slots; a++) this.stacks.add(ItemStack.EMPTY);
    }

    public BackpackInventory(boolean remote, int inventoryIndex) {
        this.remote = remote;
        this.inventoryIndex = inventoryIndex;
    }

    public int getInventoryIndex() { return this.inventoryIndex; }
    public ItemStack getStackInSlot(int slot) { return this.stacks.get(slot); }

    public ItemStack extractItem(int slot, int amount) {
        ItemStack stack = this.stacks.get(slot);
        int count = Math.min(amount, stack.getCount());
        ItemStack result = stack.copy();
        stack.decrement(count);
        if (!this.remote && result.getItem() instanceof BackpackItem && result.contains(BackpackItem.INVENTORY_ID)) {
            //noinspection DataFlowIssue
            int index = result.get(BackpackItem.INVENTORY_ID);
            boolean contains = this.stacks.stream().anyMatch(s ->
                s.getItem() instanceof BackpackItem && s.contains(BackpackItem.INVENTORY_ID)
                && Objects.equals(s.get(BackpackItem.INVENTORY_ID), index));
            if (!contains) BackpackStorageManager.onExtract(index, this.inventoryIndex);
        }
        result.setCount(count);
        return result;
    }

    public boolean isItemValid(ItemStack stack) {
        if (stack.getItem() instanceof BackpackItem && !this.isBagAllowed(stack)) return false;
        if (stack.getItem() instanceof BlockItem && ((BlockItem) stack.getItem()).getBlock() instanceof ShulkerBoxBlock && stack.contains(DataComponentTypes.CONTAINER)) {
            ContainerComponent container = stack.get(DataComponentTypes.CONTAINER);
            if (container != null && container.stream().anyMatch(s -> s.getItem() instanceof BackpackItem)) return false;
        }
        return true;
    }

    public void save(Path path, RegistryWrapper.WrapperLookup provider) {
        NbtCompound compound = new NbtCompound();
        compound.putInt("stacks", this.stacks.size());
        var ops = provider.getOps(NbtOps.INSTANCE);
        for (int slot = 0; slot < this.stacks.size(); slot++) {
            ItemStack stack = this.stacks.get(slot);
            if (stack.isEmpty()) continue;
            // Clamp count to 1 for the codec (which enforces [1;99] range),
            // then store the real count separately so oversized stacks survive saves.
            int realCount = stack.getCount();
            ItemStack toEncode = stack.copyWithCount(Math.min(realCount, 1));
            compound.put("stack" + slot,
                ItemStack.CODEC.encodeStart(ops, toEncode).getOrThrow());
            if (realCount != toEncode.getCount()) {
                compound.putInt("count" + slot, realCount);
            }
        }
        compound.putIntArray("bagsInThisBag", this.bagsInThisBag.stream().mapToInt(Integer::intValue).toArray());
        compound.putIntArray("bagsThisBagIsIn", this.bagsThisBagIsIn.stream().mapToInt(Integer::intValue).toArray());
        compound.putInt("layer", this.layer);
        try { NbtIo.write(compound, path); } catch (Exception e) { e.printStackTrace(); }
    }

    public void load(Path path, RegistryWrapper.WrapperLookup provider) {
        NbtCompound compound;
        try { compound = NbtIo.read(path); } catch (Exception e) { e.printStackTrace(); return; }
        if (compound == null) return;
        this.stacks.clear();
        var ops = provider.getOps(NbtOps.INSTANCE);
        int size = compound.getInt("stacks")
            .or(() -> compound.getInt("rows").map(i -> i * 9))
            .or(() -> compound.getInt("slots"))
            .orElse(0);
        for (int slot = 0; slot < size; slot++) {
            final int slotFinal = slot;
            ItemStack stack = compound.getCompound("stack" + slot)
                .map(tag -> ItemStack.CODEC.decode(ops, tag))
                .filter(r -> r.isSuccess())
                .map(r -> r.getOrThrow().getFirst())
                .orElse(ItemStack.EMPTY);
            // Restore oversized count if it was saved separately
            if (!stack.isEmpty()) {
                compound.getInt("count" + slot).ifPresent(stack::setCount);
            }
            this.stacks.add(stack);
        }
        this.bagsInThisBag.clear();
        compound.getIntArray("bagsInThisBag").ifPresent(arr -> Arrays.stream(arr).forEach(this.bagsInThisBag::add));
        this.bagsThisBagIsIn.clear();
        compound.getIntArray("bagsThisBagIsIn").ifPresent(arr -> Arrays.stream(arr).forEach(this.bagsThisBagIsIn::add));
        this.layer = compound.getInt("layer").orElse(0);
    }

    public void setStackInSlot(int slot, ItemStack stack) {
        ItemStack oldStack = this.stacks.get(slot);
        this.stacks.set(slot, ItemStack.EMPTY);
        if (!this.remote && oldStack.getItem() instanceof BackpackItem && oldStack.contains(BackpackItem.INVENTORY_ID)) {
            //noinspection DataFlowIssue
            int index = oldStack.get(BackpackItem.INVENTORY_ID);
            boolean contains = this.stacks.stream().anyMatch(s ->
                s.getItem() instanceof BackpackItem && s.contains(BackpackItem.INVENTORY_ID)
                && Objects.equals(s.get(BackpackItem.INVENTORY_ID), index));
            if (!contains) BackpackStorageManager.onExtract(index, this.inventoryIndex);
        }
        this.stacks.set(slot, stack);
        if (!this.remote && stack.getItem() instanceof BackpackItem && stack.contains(BackpackItem.INVENTORY_ID)) {
            //noinspection DataFlowIssue
            int index = stack.get(BackpackItem.INVENTORY_ID);
            if (!this.bagsDirectlyInThisBag.contains(index))
                BackpackStorageManager.onInsert(index, this.inventoryIndex);
        }
    }

    public void adjustSize(BackpackType type) {
        while (this.stacks.size() < type.getSlots()) this.stacks.add(ItemStack.EMPTY);
    }

    public List<ItemStack> getStacks() { return this.stacks; }

    // ── net.minecraft.inventory.Inventory implementation ──────────────────
    @Override public int size()    { return this.stacks.size(); }
    @Override public boolean isEmpty() { return this.stacks.stream().allMatch(ItemStack::isEmpty); }
    @Override public ItemStack getStack(int slot) { return this.stacks.get(slot); }
    @Override public ItemStack removeStack(int slot, int amount) { return extractItem(slot, amount); }
    @Override public ItemStack removeStack(int slot) {
        ItemStack s = this.stacks.get(slot).copy();
        setStackInSlot(slot, ItemStack.EMPTY);
        return s;
    }
    @Override public void setStack(int slot, ItemStack stack) { setStackInSlot(slot, stack); }
    @Override public void markDirty() {}
    @Override public boolean canPlayerUse(PlayerEntity player) { return true; }
    @Override public void clear() { for (int i = 0; i < this.stacks.size(); i++) this.stacks.set(i, ItemStack.EMPTY); }

    private boolean isBagAllowed(ItemStack bag) {
        if (BackpackStorageManager.maxLayers() != -1 && this.layer >= BackpackStorageManager.maxLayers()) return false;
        if (!bag.contains(BackpackItem.INVENTORY_ID)) return true;
        //noinspection DataFlowIssue
        int index = bag.get(BackpackItem.INVENTORY_ID);
        return index != this.inventoryIndex && !this.bagsThisBagIsIn.contains(index);
    }
}
