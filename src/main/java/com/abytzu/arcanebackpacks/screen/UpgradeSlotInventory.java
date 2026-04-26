package com.abytzu.arcanebackpacks.screen;

import com.abytzu.arcanebackpacks.ArcaneBackpacks;
import com.abytzu.arcanebackpacks.BackpackItem;
import com.abytzu.arcanebackpacks.tank.BackpackTank;
import com.abytzu.arcanebackpacks.upgrade.UpgradeRegistry;
import com.abytzu.arcanebackpacks.upgrade.UpgradeType;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.inventory.Inventory;
import net.minecraft.item.ItemStack;

import java.util.EnumSet;
import java.util.Set;

/**
 * N universal upgrade slots — each slot accepts ANY upgrade item.
 * Stack upgrades stack multiplicatively (multiple allowed). Tank upgrades are mutually exclusive tiers.
 * Changes are synced back to the backpack ItemStack's upgrade component.
 * @author Abytzu
 */
public class UpgradeSlotInventory implements Inventory {

    // Stack upgrades stack multiplicatively — no mutual exclusion needed
    /** Upgrades that share the "tank" category — only one tier allowed at a time. */
    private static final Set<UpgradeType> TANK_CATEGORY = EnumSet.of(
        UpgradeType.TANK_UPGRADE,
        UpgradeType.TANK_UPGRADE_2,
        UpgradeType.TANK_UPGRADE_3
    );

    private final ItemStack[] slots;
    private final ItemStack backpackStack;
    private final int bagInventorySlot;
    private final PlayerEntity player;
    private final Runnable extraDirtyCallback;

    public UpgradeSlotInventory(ItemStack backpackStack, int bagInventorySlot,
                                PlayerEntity player, int slotCount) {
        this(backpackStack, bagInventorySlot, player, slotCount, null);
    }

    public UpgradeSlotInventory(ItemStack backpackStack, int bagInventorySlot,
                                PlayerEntity player, int slotCount, Runnable extraDirtyCallback) {
        this.backpackStack       = backpackStack;
        this.bagInventorySlot    = bagInventorySlot;
        this.player              = player;
        this.extraDirtyCallback  = extraDirtyCallback;
        this.slots            = new ItemStack[slotCount];
        for (int i = 0; i < slotCount; i++) this.slots[i] = ItemStack.EMPTY;

        // Load installed upgrades into slots (first slotCount upgrades)
        if (UpgradeRegistry.UPGRADES_COMPONENT != null) {
            var upgrades = UpgradeRegistry.getUpgrades(backpackStack);
            int idx = 0;
            for (UpgradeType t : upgrades.upgrades()) {
                if (idx >= slotCount) break;
                slots[idx++] = new ItemStack(UpgradeRegistry.upgradeTypeToItem(t));
            }
        }
    }

    @Override public int size() { return slots.length; }
    @Override public boolean isEmpty() {
        for (ItemStack s : slots) if (!s.isEmpty()) return false;
        return true;
    }
    @Override public ItemStack getStack(int slot) {
        return slot < slots.length ? slots[slot] : ItemStack.EMPTY;
    }
    @Override public ItemStack removeStack(int slot, int amount) {
        if (slot >= slots.length || slots[slot].isEmpty()) return ItemStack.EMPTY;
        ItemStack original = slots[slot];
        ItemStack removed = original.copy();
        removed.setCount(Math.min(amount, removed.getCount()));
        original.decrement(removed.getCount());
        if (original.isEmpty()) slots[slot] = ItemStack.EMPTY;
        // If this is a tank upgrade, save tank data to the returned item NOW
        // (before markDirty, which runs on the server side and clears the component)
        if (isTankUpgrade(removed)) {
            saveTankDataToStack(removed);
        }
        markDirty();
        return removed;
    }

    @Override public ItemStack removeStack(int slot) {
        if (slot >= slots.length) return ItemStack.EMPTY;
        ItemStack removed = slots[slot];
        slots[slot] = ItemStack.EMPTY;
        if (isTankUpgrade(removed)) {
            saveTankDataToStack(removed);
        }
        markDirty();
        return removed;
    }

    /** Copy current tank data from the backpack onto a tank upgrade ItemStack,
     *  and write it as lore so every tooltip system (REI, JEI, vanilla) shows it. */
    public void saveTankDataToStack(ItemStack tankUpgradeItem) {
        if (ArcaneBackpacks.TANK_COMPONENT == null) return;
        BackpackTank tank = backpackStack.getOrDefault(
            ArcaneBackpacks.TANK_COMPONENT, com.abytzu.arcanebackpacks.tank.BackpackTank.EMPTY);

        // Always set the component (even if empty, so lore reflects current state)
        if (!tank.isEmpty()) {
            tankUpgradeItem.set(ArcaneBackpacks.TANK_COMPONENT, tank);
        } else {
            tankUpgradeItem.remove(ArcaneBackpacks.TANK_COMPONENT);
        }

    }


    /** Returns true if stack is any tier of tank upgrade. */
    private static boolean isTankUpgrade(ItemStack stack) {
        UpgradeType t = itemToType(stack);
        return t != null && TANK_CATEGORY.contains(t);
    }
    @Override public void setStack(int slot, ItemStack stack) {
        if (slot >= slots.length) return;
        slots[slot] = stack;
        markDirty();
    }

    @Override
    public void markDirty() {
        if (UpgradeRegistry.UPGRADES_COMPONENT == null) return;
        if (player.getEntityWorld().isClient()) return;

        // Check if any tank upgrade is still present
        boolean tankPresent = false;
        ItemStack tankItem = ItemStack.EMPTY;
        for (ItemStack slot : slots) {
            if (slot.isEmpty()) continue;
            UpgradeType t = itemToType(slot);
            if (t != null && TANK_CATEGORY.contains(t)) {
                tankPresent = true;
                tankItem = slot;
                break;
            }
        }

        // Tank removed: clear tank data from backpack
        // (data was already written to the returned ItemStack in removeStack)
        if (!tankPresent && ArcaneBackpacks.TANK_COMPONENT != null) {
            backpackStack.remove(ArcaneBackpacks.TANK_COMPONENT);
        }

        // Tank inserted: load stored tank data from the upgrade item into backpack
        if (tankPresent && !tankItem.isEmpty() && ArcaneBackpacks.TANK_COMPONENT != null) {
            BackpackTank storedTank = tankItem.get(ArcaneBackpacks.TANK_COMPONENT);
            if (storedTank != null && !storedTank.isEmpty()) {
                backpackStack.set(ArcaneBackpacks.TANK_COMPONENT, storedTank);
                tankItem.remove(ArcaneBackpacks.TANK_COMPONENT);
            }
        }

        // Rebuild upgrade component from current slots (allows duplicate stack upgrades)
        var upgrades = com.abytzu.arcanebackpacks.upgrade.BackpackUpgrades.EMPTY;
        for (ItemStack slot : slots) {
            if (slot.isEmpty()) continue;
            UpgradeType type = itemToType(slot);
            if (type != null) upgrades = upgrades.with(type);
        }
        UpgradeRegistry.setUpgrades(backpackStack, upgrades);
        player.getInventory().markDirty();
        if (extraDirtyCallback != null) extraDirtyCallback.run();
    }

    @Override public boolean canPlayerUse(PlayerEntity player) { return true; }
    @Override public void clear() {
        for (int i = 0; i < slots.length; i++) slots[i] = ItemStack.EMPTY;
        markDirty();
    }

    /**
     * Whether a given item can be placed in the given slot.
     * Stack upgrades (Starter–Tier4) may be duplicated.
     * Tank upgrades are mutually exclusive (only one tier).
     * All other upgrade types allow one copy each.
     */
    private static final Set<UpgradeType> STACK_UPGRADES = java.util.EnumSet.of(
        UpgradeType.STACK_STARTER, UpgradeType.STACK_TIER_1, UpgradeType.STACK_TIER_2,
        UpgradeType.STACK_TIER_3,  UpgradeType.STACK_TIER_4
        // STACK_OMEGA intentionally excluded — unlimited already, no point stacking it
    );

    public boolean isValidForSlot(int slotIdx, ItemStack stack) {
        if (UpgradeRegistry.UPGRADES_COMPONENT == null) return false;
        UpgradeType incoming = itemToType(stack);
        if (incoming == null) return false;

        for (int i = 0; i < slots.length; i++) {
            if (i == slotIdx || slots[i].isEmpty()) continue;
            UpgradeType existing = itemToType(slots[i]);
            if (existing == null) continue;
            // Stack upgrades CAN be duplicated — allow multiples
            if (existing == incoming && STACK_UPGRADES.contains(incoming)) continue;
            // All other upgrades: no duplicates
            if (existing == incoming) return false;
            // Tank upgrades: mutually exclusive tiers
            if (TANK_CATEGORY.contains(incoming) && TANK_CATEGORY.contains(existing))
                return false;
        }
        return true;
    }

    private static UpgradeType itemToType(ItemStack stack) {
        if (stack.getItem() == UpgradeRegistry.STACK_STARTER) return UpgradeType.STACK_STARTER;
        if (stack.getItem() == UpgradeRegistry.STACK_TIER_1)  return UpgradeType.STACK_TIER_1;
        if (stack.getItem() == UpgradeRegistry.STACK_TIER_2)  return UpgradeType.STACK_TIER_2;
        if (stack.getItem() == UpgradeRegistry.STACK_TIER_3)  return UpgradeType.STACK_TIER_3;
        if (stack.getItem() == UpgradeRegistry.STACK_TIER_4)  return UpgradeType.STACK_TIER_4;
        if (stack.getItem() == UpgradeRegistry.STACK_OMEGA)   return UpgradeType.STACK_OMEGA;
        if (stack.getItem() == UpgradeRegistry.REFILL_UPGRADE)   return UpgradeType.REFILL_UPGRADE;
        if (stack.getItem() == UpgradeRegistry.TANK_UPGRADE)     return UpgradeType.TANK_UPGRADE;
        if (stack.getItem() == UpgradeRegistry.TANK_UPGRADE_2)   return UpgradeType.TANK_UPGRADE_2;
        if (stack.getItem() == UpgradeRegistry.TANK_UPGRADE_3)   return UpgradeType.TANK_UPGRADE_3;
        if (stack.getItem() == UpgradeRegistry.MAGNET_UPGRADE)   return UpgradeType.MAGNET_UPGRADE;
        if (stack.getItem() == UpgradeRegistry.VOID_UPGRADE)     return UpgradeType.VOID_UPGRADE;
        if (stack.getItem() == UpgradeRegistry.VOID_UPGRADE_ADVANCED)    return UpgradeType.VOID_UPGRADE_ADVANCED;
        if (stack.getItem() == UpgradeRegistry.FILTER_UPGRADE)           return UpgradeType.FILTER_UPGRADE;
        if (stack.getItem() == UpgradeRegistry.FILTER_UPGRADE_ADVANCED)  return UpgradeType.FILTER_UPGRADE_ADVANCED;
        return null;
    }
}
