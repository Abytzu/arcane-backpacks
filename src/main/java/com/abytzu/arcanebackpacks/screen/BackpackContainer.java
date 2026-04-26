package com.abytzu.arcanebackpacks.screen;

import com.abytzu.arcanebackpacks.BackpackItem;
import com.abytzu.arcanebackpacks.BackpackType;
import com.abytzu.arcanebackpacks.ArcaneBackpacksConfig;
import com.abytzu.arcanebackpacks.ArcaneBackpacks;
import com.abytzu.arcanebackpacks.ArcaneBackpacksCommon;
import com.abytzu.arcanebackpacks.storage.BackpackInventory;
import com.abytzu.arcanebackpacks.storage.BackpackStorageManager;
import com.abytzu.arcanebackpacks.upgrade.UpgradeRegistry;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.item.ItemStack;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.screen.slot.Slot;
import net.minecraft.screen.slot.SlotActionType;
import net.minecraft.text.Text;

import java.util.Set;

/**
 * @author Abytzu
 */
public class BackpackContainer extends ScreenHandler {

    public final BackpackType type;
    public final int bagSlot;
    public final Text bagName;
    public final BackpackInventory inventory;
    public final PlayerEntity player;

    /** Max possible upgrade slots. */
    public static final int MAX_UPGRADE_SLOTS = 7;
    /** Actual number of upgrade slots for this backpack (from config). */
    public final int upgradeSlotCount;
    private UpgradeSlotInventory upgradeInventory;
    /** Index of first upgrade slot in this.slots list. */
    public final int upgradeSlotStart;

    /** The ItemStack that represents this backpack — used for upgrade slot inventory. */
    public final ItemStack sourceStack;
    /** Block position if this backpack is placed in the world (bagSlot == -2). */
    public final BlockPos blockPos;

    public BackpackContainer(int syncId, PlayerEntity player, int bagSlot, Text bagName,
                             int inventoryIndex, BackpackType type,
                             Set<Integer> bagsInThisBag, Set<Integer> bagsThisBagIsIn, int layer) {
        this(syncId, player, bagSlot, bagName, inventoryIndex, type, bagsInThisBag, bagsThisBagIsIn, layer, null, null);
    }

    /** Used server-side (reads from config) */
    public BackpackContainer(int syncId, PlayerEntity player, int bagSlot, Text bagName,
                             int inventoryIndex, BackpackType type,
                             Set<Integer> bagsInThisBag, Set<Integer> bagsThisBagIsIn, int layer,
                             ItemStack sourceStack, BlockPos blockPos) {
        this(syncId, player, bagSlot, bagName, inventoryIndex, type, bagsInThisBag, bagsThisBagIsIn, layer, sourceStack, blockPos, -1);
    }

    /** Used client-side (upgradeSlotCount sent from server) */
    public BackpackContainer(int syncId, PlayerEntity player, int bagSlot, Text bagName,
                             int inventoryIndex, BackpackType type,
                             Set<Integer> bagsInThisBag, Set<Integer> bagsThisBagIsIn, int layer,
                             ItemStack sourceStack, BlockPos blockPos, int upgradeSlotCountOverride) {
        super(ArcaneBackpacks.CONTAINER_TYPE, syncId);
        this.player  = player;
        this.bagSlot = bagSlot;
        this.bagName = bagName;
        this.type             = type;
        this.upgradeSlotCount = (upgradeSlotCountOverride >= 0)
            ? Math.max(0, Math.min(MAX_UPGRADE_SLOTS, upgradeSlotCountOverride))
            : Math.max(0, Math.min(MAX_UPGRADE_SLOTS, ArcaneBackpacksConfig.getUpgradeSlots(type)));
        this.inventory = player.getEntityWorld().isClient()
            ? new BackpackInventory(true, inventoryIndex, type.getSlots(), bagsInThisBag, bagsThisBagIsIn, layer)
            : BackpackStorageManager.getInventory(inventoryIndex);
        this.sourceStack = sourceStack;
        this.blockPos    = blockPos;
        addSlots(player, inventoryIndex);
        this.upgradeSlotStart = this.slots.size() - upgradeSlotCount;
    }

    private void addSlots(PlayerEntity player, int inventoryIndex) {
        // ── Backpack storage slots ─────────────────────────────────────────
        int startX = Math.max(0, 9 - this.type.getColumns()) * 18 / 2 + 8;
        int startY = 17;
        for (int row = 0; row < this.type.getRows(); row++)
            for (int col = 0; col < this.type.getColumns(); col++)
                this.addSlot(new BackpackSlot(this.inventory, this,
                    row * this.type.getColumns() + col,
                    startX + 18 * col, startY + 18 * row));

        // ── Player inventory ───────────────────────────────────────────────
        int startX2 = Math.max(0, this.type.getColumns() - 9) * 18 / 2 + 8;
        int startY2 = startY + this.type.getRows() * 18 + 13;
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                int invSlot = row * 9 + col + 9;
                if (this.bagSlot == invSlot)
                    this.addSlot(new Slot(player.getInventory(), invSlot,
                        startX2 + 18 * col, startY2 + 18 * row) {
                        @Override public boolean canTakeItems(PlayerEntity p) { return false; }
                    });
                else
                    this.addSlot(new Slot(player.getInventory(), invSlot,
                        startX2 + 18 * col, startY2 + 18 * row));
            }
        }
        for (int col = 0; col < 9; col++) {
            if (this.bagSlot == col)
                this.addSlot(new Slot(player.getInventory(), col,
                    startX2 + 18 * col, startY2 + 58) {
                    @Override public boolean canTakeItems(PlayerEntity p) { return false; }
                });
            else
                this.addSlot(new Slot(player.getInventory(), col,
                    startX2 + 18 * col, startY2 + 58));
        }

        // ── Upgrade slots (top-right of panel header) ──────────────────────
        // Position: right side of the title bar
        // x = backgroundWidth - 2*18 - 4  (right-aligned), y = 1
        // backgroundWidth is always 176 for standard containers
        int ux = -26;
        int uy = 8;

        // Find the actual backpack ItemStack for the upgrade inventory
        ItemStack backpackStack;
        if (sourceStack != null && !sourceStack.isEmpty()) {
            backpackStack = sourceStack; // placed block scenario
        } else if (bagSlot >= 0 && bagSlot < player.getInventory().size()) {
            backpackStack = player.getInventory().getStack(bagSlot);
        } else {
            backpackStack = ItemStack.EMPTY;
        }

        // On client side, UpgradeRegistry may not be initialized — guard
        // For placed blocks: pass a callback to mark the block entity dirty on upgrade changes
        Runnable dirtyCallback = null;
        if (blockPos != null && !player.getEntityWorld().isClient()) {
            var beRef = player.getEntityWorld().getBlockEntity(blockPos);
            if (beRef instanceof com.abytzu.arcanebackpacks.block.BackpackBlockEntity bpeRef) {
                dirtyCallback = bpeRef::markDirty;
            }
        }
        final Runnable finalDirtyCallback = dirtyCallback;
        UpgradeSlotInventory upgradeInv = UpgradeRegistry.UPGRADES_COMPONENT != null
            ? new UpgradeSlotInventory(backpackStack, bagSlot, player, upgradeSlotCount, finalDirtyCallback)
            : null;
        this.upgradeInventory = upgradeInv;

        for (int i = 0; i < upgradeSlotCount; i++) {
            final int slotIndex = i;
            final UpgradeSlotInventory finalInv = upgradeInv;
            final int finalSlotCount = upgradeSlotCount;
            this.addSlot(new Slot(
                    upgradeInv != null ? upgradeInv : new DummyUpgradeInventory(),
                    i, ux, uy + i * 22) {
                @Override
                public boolean canInsert(ItemStack stack) {
                    // Filter upgrade (ALL scope): block disallowed items
                    com.abytzu.arcanebackpacks.upgrade.FilterSettings fs =
                        backpackStack.getOrDefault(
                            com.abytzu.arcanebackpacks.BackpackItem.FILTER_SETTINGS, null);
                    if (fs != null
                            && fs.scope() == com.abytzu.arcanebackpacks.upgrade.FilterSettings.FilterScope.ALL
                            && !fs.allows(stack)) return false;
                    return finalInv != null && finalInv.isValidForSlot(slotIndex, stack);
                }
                @Override
                public int getMaxItemCount(ItemStack stack) { return 1; }
                @Override
                public int getMaxItemCount() { return 1; }
            });
        }
    }

    @Override
    public ItemStack quickMove(PlayerEntity player, int index) {
        ItemStack result = ItemStack.EMPTY;
        Slot slot = this.slots.get(index);
        if (!slot.getStack().isEmpty()) {
            ItemStack stack = slot.getStack();
            result = stack.copy();
            int bpSlots  = this.type.getSlots();
            int invEnd   = this.slots.size(); // includes upgrade slots

            if (index < bpSlots) {
                // Backpack → player inventory
                if (!this.insertItem(stack, bpSlots, bpSlots + 36, true))
                    return ItemStack.EMPTY;
            } else if (index >= upgradeSlotStart) {
                // Upgrade slot → player inventory
                // Save tank data onto the item BEFORE insertItem splits/copies it,
                // so the resulting copy in the player's inventory retains the component.
                if (this.upgradeInventory != null
                        && stack.getItem() instanceof com.abytzu.arcanebackpacks.upgrade.TankUpgradeItem) {
                    this.upgradeInventory.saveTankDataToStack(stack);
                }
                if (!this.insertItem(stack, bpSlots, bpSlots + 36, true))
                    return ItemStack.EMPTY;
            } else {
                // Player inventory → try upgrade slots first, then backpack
                if (!this.insertItem(stack, upgradeSlotStart, invEnd, false))
                    if (!this.insertItem(stack, 0, bpSlots, false))
                        return ItemStack.EMPTY;
            }
            if (stack.isEmpty()) slot.setStack(ItemStack.EMPTY);
            else slot.markDirty();
        }
        return result;
    }

    @Override
    public void onSlotClick(int index, int dragType, SlotActionType clickType, PlayerEntity player) {
        if (clickType == SlotActionType.SWAP && dragType == this.bagSlot) return;
        if (clickType == SlotActionType.PICKUP && dragType == 1 && index >= 0
                && index < upgradeSlotStart) {
            ItemStack stack = this.getSlot(index).getStack();
            if (stack.getItem() instanceof BackpackItem) {
                int playerSlot = index - this.type.getSlots();
                if (playerSlot >= 0) playerSlot += playerSlot < 27 ? 9 : -27;
                if (!player.getEntityWorld().isClient())
                    ArcaneBackpacksCommon.openBackpackInventory(stack, player,
                        playerSlot < 0 ? this.bagSlot : playerSlot);
                return;
            }
        }
        super.onSlotClick(index, dragType, clickType, player);
    }

    @Override
    public boolean canUse(PlayerEntity player) { return true; }

    @Override
    public void onClosed(PlayerEntity player) {
        super.onClosed(player);
        // Send real counts to client for accurate preview tooltip
        if (player instanceof net.minecraft.server.network.ServerPlayerEntity sp) {
            java.util.List<net.minecraft.item.ItemStack> stacks = new java.util.ArrayList<>();
            for (int i = 0; i < this.inventory.size(); i++) stacks.add(this.inventory.getStack(i));
            com.abytzu.arcanebackpacks.ArcaneBackpacks.CHANNEL.sendToPlayer(sp,
                new com.abytzu.arcanebackpacks.packets.PacketInventorySync(
                    this.inventory.getInventoryIndex(), stacks));
        }
    }

    /** Writes current inventory contents as a preview component on the backpack ItemStack. */
    public void updatePreviewSnapshot(PlayerEntity player) {
        if (player.getEntityWorld().isClient()) return;
        // Get the backpack stack to update
        ItemStack backpackStack = null;
        if (blockPos != null) {
            if (player.getEntityWorld().getBlockEntity(blockPos)
                    instanceof com.abytzu.arcanebackpacks.block.BackpackBlockEntity bpe)
                backpackStack = bpe.backpackStack;
        } else if (bagSlot >= 0 && bagSlot < player.getInventory().size()) {
            backpackStack = player.getInventory().getStack(bagSlot);
        } else {
            // Trinket slot
            try {
                var opt = dev.emi.trinkets.api.TrinketsApi.getTrinketComponent(player);
                if (opt.isPresent()) {
                    for (var pair : opt.get().getAllEquipped()) {
                        if (pair.getRight().getItem() instanceof com.abytzu.arcanebackpacks.BackpackItem) {
                            backpackStack = pair.getRight();
                            break;
                        }
                    }
                }
            } catch (Exception ignored) {}
        }
        if (backpackStack == null || backpackStack.isEmpty()) return;

        // Collect non-empty stacks (up to 54 for performance)
        // Cap count at 99 — ItemStack codec enforces [1;99] range
        java.util.List<ItemStack> preview = new java.util.ArrayList<>();
        for (int i = 0; i < inventory.size() && preview.size() < 54; i++) {
            ItemStack s = inventory.getStack(i);
            if (!s.isEmpty()) preview.add(s.copyWithCount(Math.min(s.getCount(), 99)));
        }
        backpackStack.set(com.abytzu.arcanebackpacks.BackpackItem.PREVIEW_ITEMS,
            java.util.Collections.unmodifiableList(preview));
    }

    /** Dummy inventory used on client side before UpgradeRegistry initializes. */
    private static class DummyUpgradeInventory implements net.minecraft.inventory.Inventory {
        public int size() { return 2; }
        public boolean isEmpty() { return true; }
        public ItemStack getStack(int s) { return ItemStack.EMPTY; }
        public ItemStack removeStack(int s, int a) { return ItemStack.EMPTY; }
        public ItemStack removeStack(int s) { return ItemStack.EMPTY; }
        public void setStack(int s, ItemStack st) {}
        public void markDirty() {}
        public boolean canPlayerUse(PlayerEntity p) { return true; }
        public void clear() {}
    }
}
