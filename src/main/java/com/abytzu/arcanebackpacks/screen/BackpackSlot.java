package com.abytzu.arcanebackpacks.screen;

import com.abytzu.arcanebackpacks.BackpackItem;
import com.abytzu.arcanebackpacks.upgrade.UpgradeRegistry;
import com.abytzu.arcanebackpacks.storage.BackpackInventory;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.screen.slot.Slot;

/**
 * A slot backed directly by BackpackInventory (which now implements Inventory).
 * Slot.inventory points to the real BackpackInventory so HandledScreen can see items.
 * Respects stack multiplier from Stack Upgrade.
 * @author Abytzu
 */
public class BackpackSlot extends Slot {

    private final BackpackInventory backpackInv;
    private final BackpackContainer container;

    public BackpackSlot(BackpackInventory inv, BackpackContainer container, int index, int x, int y) {
        super(inv, index, x, y);           // pass real inventory — fixes invisible items
        this.backpackInv = inv;
        this.container   = container;
    }

    @Override
    public boolean canInsert(ItemStack stack) {
        // Filter upgrade (ALL scope) check
        ItemStack bp = findBackpackStack();
        if (!bp.isEmpty()) {
            com.abytzu.arcanebackpacks.upgrade.FilterSettings fs =
                bp.getOrDefault(com.abytzu.arcanebackpacks.BackpackItem.FILTER_SETTINGS, null);
            if (fs != null
                    && fs.scope() == com.abytzu.arcanebackpacks.upgrade.FilterSettings.FilterScope.ALL
                    && !fs.allows(stack)) return false;
        }
        return backpackInv.isItemValid(stack);
    }

    @Override
    public boolean canTakeItems(PlayerEntity player) { return true; }

    private static final int INFINITY = 2_000_000_000;

    @Override
    public int getMaxItemCount(ItemStack stack) {
        int m = stackMultiplier();
        if (m == -1) {
            return stack.getMaxCount() > 1 ? INFINITY : stack.getMaxCount();
        }
        if (stack.getMaxCount() < 64) return stack.getMaxCount();
        // Use long multiplication to avoid overflow before clamping
        long result = (long) stack.getMaxCount() * m;
        return (int) Math.min(result, INFINITY);
    }

    @Override
    public int getMaxItemCount() {
        int m = stackMultiplier();
        if (m == -1) return INFINITY;
        return (int) Math.min((long) 64 * m, INFINITY);
    }

    /** Returns -1 for Omega (unlimited), or the multiplicative stack multiplier. */
    private int stackMultiplier() {
        if (UpgradeRegistry.UPGRADES_COMPONENT == null) return 1;
        ItemStack bp = findBackpackStack();
        return bp.isEmpty() ? 1 : UpgradeRegistry.getUpgrades(bp).stackMultiplier();
    }

    private ItemStack findBackpackStack() {
        // Case 1: placed block — sourceStack always holds the backpack ItemStack
        if (container.blockPos != null && container.sourceStack != null
                && !container.sourceStack.isEmpty()) {
            return container.sourceStack;
        }

        // Case 2: normal inventory slot
        int bpSlot = container.bagSlot;
        if (bpSlot >= 0 && bpSlot < container.player.getInventory().size()) {
            ItemStack s = container.player.getInventory().getStack(bpSlot);
            if (s.getItem() instanceof BackpackItem) return s;
        }

        // Case 3: search all inventory slots by inventory ID (covers trinket-opened bags)
        Integer targetId = backpackInv.getInventoryIndex();
        for (int i = 0; i < container.player.getInventory().size(); i++) {
            ItemStack s = container.player.getInventory().getStack(i);
            if (s.getItem() instanceof BackpackItem) {
                Integer id = s.get(BackpackItem.INVENTORY_ID);
                if (id != null && id.equals(targetId)) return s;
            }
        }

        // Case 4: trinket slot — bagSlot=-1 and not in main inventory
        if (bpSlot < 0) {
            try {
                var opt = dev.emi.trinkets.api.TrinketsApi.getTrinketComponent(container.player);
                if (opt.isPresent()) {
                    for (var pair : opt.get().getAllEquipped()) {
                        ItemStack s = pair.getRight();
                        if (s.getItem() instanceof BackpackItem) {
                            Integer id = s.get(BackpackItem.INVENTORY_ID);
                            if (id != null && id.equals(targetId)) return s;
                        }
                    }
                }
            } catch (Exception ignored) {}
        }

        return ItemStack.EMPTY;
    }
}
