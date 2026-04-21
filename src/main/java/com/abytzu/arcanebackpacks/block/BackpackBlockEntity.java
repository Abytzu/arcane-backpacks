package com.abytzu.arcanebackpacks.block;

import com.abytzu.arcanebackpacks.BackpackItem;
import com.abytzu.arcanebackpacks.storage.BackpackInventory;
import com.abytzu.arcanebackpacks.storage.BackpackStorageManager;
import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.inventory.Inventory;
import net.minecraft.item.ItemStack;
import net.minecraft.storage.ReadView;
import net.minecraft.storage.WriteView;
import net.minecraft.util.math.BlockPos;

/**
 * BlockEntity for a placed backpack. Delegates Inventory to BackpackInventory.
 * Hoppers can insert/extract via the Inventory interface.
 * @author Abytzu
 */
public class BackpackBlockEntity extends BlockEntity implements Inventory {

    public ItemStack backpackStack = ItemStack.EMPTY;

    public BackpackBlockEntity(BlockPos pos, BlockState state) {
        super(BackpackBlock.BLOCK_ENTITY_TYPE, pos, state);
    }

    private BackpackInventory getInv() {
        if (backpackStack.isEmpty() || !(backpackStack.getItem() instanceof BackpackItem)) return null;
        Integer id = backpackStack.get(BackpackItem.INVENTORY_ID);
        if (id == null) return null;
        return BackpackStorageManager.getInventory(id);
    }

    // ── Inventory ─────────────────────────────────────────────────────────

    @Override public int size() {
        BackpackInventory inv = getInv(); return inv == null ? 0 : inv.size(); }
    @Override public boolean isEmpty() {
        BackpackInventory inv = getInv(); return inv == null || inv.isEmpty(); }
    @Override public ItemStack getStack(int s) {
        BackpackInventory inv = getInv(); return inv == null ? ItemStack.EMPTY : inv.getStack(s); }
    @Override public ItemStack removeStack(int s, int a) {
        BackpackInventory inv = getInv(); return inv == null ? ItemStack.EMPTY : inv.removeStack(s, a); }
    @Override public ItemStack removeStack(int s) {
        BackpackInventory inv = getInv(); return inv == null ? ItemStack.EMPTY : inv.removeStack(s); }
    @Override public void setStack(int s, ItemStack st) {
        BackpackInventory inv = getInv(); if (inv != null) inv.setStack(s, st); }
    @Override
    public void markDirty() {
        super.markDirty();
        // flag 3 = notify neighbors + update block, triggers toUpdatePacket() on clients
        if (this.world != null && !this.world.isClient()) {
            this.world.updateListeners(this.pos, this.getCachedState(), this.getCachedState(), 3);
        }
    }

    @Override
    public net.minecraft.network.packet.s2c.play.BlockEntityUpdateS2CPacket toUpdatePacket() {
        return net.minecraft.network.packet.s2c.play.BlockEntityUpdateS2CPacket.create(this);
    }

    @Override
    public net.minecraft.nbt.NbtCompound toInitialChunkDataNbt(net.minecraft.registry.RegistryWrapper.WrapperLookup registries) {
        return createNbt(registries);
    }

    @Override public boolean canPlayerUse(PlayerEntity p) { return true; }
    @Override public void clear() {
        BackpackInventory inv = getInv(); if (inv != null) inv.clear(); }

    // ── Serialization ─────────────────────────────────────────────────────

    @Override
    public void writeData(WriteView view) {
        if (!backpackStack.isEmpty())
            view.put("BackpackItem", ItemStack.CODEC, backpackStack);
    }

    @Override
    public void readData(ReadView view) {
        view.read("BackpackItem", ItemStack.CODEC)
            .ifPresent(stack -> backpackStack = stack);
    }
}
