package com.abytzu.arcanebackpacks.packets;

import com.abytzu.arcanebackpacks.BackpackItem;
import com.abytzu.arcanebackpacks.storage.BackpackStorageManager;
import com.abytzu.arcanebackpacks.storage.BackpackInventory;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.network.PacketByteBuf;
import com.abytzu.arcanebackpacks.packets.BasePacket;
import com.abytzu.arcanebackpacks.packets.PacketContext;

/**
 * Sent when the player shift-clicks a backpack in their inventory.
 * Server moves all eligible items from player inventory into the backpack.
 * @author Abytzu
 */
public class PacketQuickTransfer implements BasePacket {

    private int bagSlot;

    public PacketQuickTransfer() {}
    public PacketQuickTransfer(int bagSlot) { this.bagSlot = bagSlot; }

    @Override
    public void write(PacketByteBuf buf) { buf.writeVarInt(bagSlot); }

    @Override
    public void read(PacketByteBuf buf) { bagSlot = buf.readVarInt(); }

    @Override
    public void handle(PacketContext context) {
        PlayerEntity player = context.getSendingPlayer();
        if (player == null) return;

        ItemStack bagStack = ItemStack.EMPTY;
        if (bagSlot >= 0 && bagSlot < player.getInventory().size()) {
            bagStack = player.getInventory().getStack(bagSlot);
        } else if (bagSlot < 0) {
            // Trinket slot
            try {
                var opt = dev.emi.trinkets.api.TrinketsApi.getTrinketComponent(player);
                if (opt.isPresent()) {
                    for (var pair : opt.get().getAllEquipped()) {
                        if (pair.getRight().getItem() instanceof BackpackItem) {
                            bagStack = pair.getRight();
                            break;
                        }
                    }
                }
            } catch (Exception ignored) {}
        }
        if (!(bagStack.getItem() instanceof BackpackItem bp)) return;

        Integer invId = bagStack.get(BackpackItem.INVENTORY_ID);
        if (invId == null) return;

        BackpackInventory inv = BackpackStorageManager.getInventory(invId);

        // Transfer all non-backpack items from player inventory into the backpack
        var playerInv = player.getInventory();
        boolean changed = false;
        for (int i = 0; i < playerInv.size(); i++) {
            if (bagSlot >= 0 && i == bagSlot) continue;
            ItemStack s = playerInv.getStack(i);
            if (s.isEmpty() || s.getItem() instanceof BackpackItem) continue;
            if (!inv.isItemValid(s)) continue;
            // Filter upgrade check
            com.abytzu.arcanebackpacks.upgrade.FilterSettings fs =
                bagStack.getOrDefault(com.abytzu.arcanebackpacks.BackpackItem.FILTER_SETTINGS, null);
            if (fs != null && !fs.allows(s)) continue;

            // Try to insert into backpack
            // Get stack multiplier from backpack upgrades
            com.abytzu.arcanebackpacks.upgrade.BackpackUpgrades upgrades =
                com.abytzu.arcanebackpacks.upgrade.UpgradeRegistry.getUpgrades(bagStack);
            int multiplier = upgrades.stackMultiplier();
            int remaining = insertInto(inv, s, multiplier);
            if (remaining < s.getCount()) {
                s.setCount(remaining);
                if (remaining == 0) playerInv.setStack(i, ItemStack.EMPTY);
                changed = true;
            }
        }

        if (changed) {
            playerInv.markDirty();
            // Update preview snapshot (cap at 99 — codec enforces [1;99])
            java.util.List<ItemStack> preview = new java.util.ArrayList<>();
            for (int i = 0; i < inv.size() && preview.size() < 54; i++) {
                ItemStack s = inv.getStack(i);
                if (s.isEmpty()) {
                    preview.add(ItemStack.EMPTY);
                } else {
                    preview.add(s.copy());
                }
            }
            bagStack.set(BackpackItem.PREVIEW_ITEMS,
                java.util.Collections.unmodifiableList(preview));
        }
    }

    /** Insert as much of stack into inv as possible, respecting upgrade multipliers. */
    private static int insertInto(BackpackInventory inv, ItemStack stack, int multiplier) {
        int remaining = stack.getCount();
        // Max count per slot respecting stack upgrades
        int slotMax = multiplier == -1
            ? 2_000_000_000
            : (int) Math.min((long) stack.getMaxCount() * multiplier, 2_000_000_000);
        if (stack.getMaxCount() <= 1) slotMax = 1; // don't stack unstackable items

        for (int i = 0; i < inv.size() && remaining > 0; i++) {
            ItemStack slot = inv.getStack(i);
            if (slot.isEmpty()) {
                int take = Math.min(remaining, slotMax);
                inv.setStack(i, stack.copyWithCount(take));
                remaining -= take;
            } else if (ItemStack.areItemsAndComponentsEqual(slot, stack)) {
                int space = slotMax - slot.getCount();
                int take = Math.min(remaining, space);
                if (take > 0) {
                    slot.increment(take);
                    remaining -= take;
                }
            }
        }
        return remaining;
    }
}
