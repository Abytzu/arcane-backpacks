package com.abytzu.arcanebackpacks.handler;

import com.abytzu.arcanebackpacks.inventory.BackpackInventory;
import com.abytzu.arcanebackpacks.item.BackpackItem;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.screen.GenericContainerScreenHandler;
import net.minecraft.screen.ScreenHandlerType;
import net.minecraft.screen.SimpleNamedScreenHandlerFactory;
import net.minecraft.screen.slot.Slot;
import net.minecraft.screen.slot.SlotActionType;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;

/**
 * Screen handler for backpack GUIs.
 *
 * Uses vanilla GenericContainerScreenHandler types (GENERIC_9X1..9X6) opened via
 * SimpleNamedScreenHandlerFactory — no custom extended handler needed.
 * This avoids the "Non-extended screen handler must not be opened with ExtendedScreenHandlerFactory" error.
 */
public class BackpackScreenHandler extends GenericContainerScreenHandler {

    private final BackpackInventory backpackInventory;

    // ── Server-side constructor ───────────────────────────────────────────
    public BackpackScreenHandler(int syncId, PlayerInventory playerInventory,
                                  BackpackInventory backpackInventory, int rows) {
        super(typeForRows(rows), syncId, playerInventory, backpackInventory, rows);
        this.backpackInventory = backpackInventory;
        backpackInventory.onOpen(playerInventory.player);
    }

    // ── Nested backpack: right-click opens inner backpack ─────────────────
    @Override
    public void onSlotClick(int slotIndex, int button, SlotActionType actionType, PlayerEntity player) {
        if (com.abytzu.arcanebackpacks.config.BackpackConfig.get().nestedBackpacks
                && slotIndex >= 0 && slotIndex < slots.size()
                && actionType == SlotActionType.PICKUP && button == 1
                && player instanceof ServerPlayerEntity serverPlayer) {
            Slot slot = slots.get(slotIndex);
            if (slot.inventory == backpackInventory) {
                ItemStack clicked = slot.getStack();
                if (!clicked.isEmpty() && clicked.getItem() instanceof BackpackItem nested) {
                    serverPlayer.closeHandledScreen();
                    nested.openFromInventory(serverPlayer, backpackInventory, slotIndex);
                    return;
                }
            }
        }
        super.onSlotClick(slotIndex, button, actionType, player);
    }

    @Override
    public boolean canUse(PlayerEntity player) {
        return backpackInventory.canPlayerUse(player);
    }

    @Override
    public void onClosed(PlayerEntity player) {
        super.onClosed(player);
        backpackInventory.onClose(player);
    }

    // ── Row count → vanilla ScreenHandlerType (max 6) ─────────────────────
    public static ScreenHandlerType<GenericContainerScreenHandler> typeForRows(int rows) {
        return switch (Math.min(rows, 6)) {
            case 1 -> ScreenHandlerType.GENERIC_9X1;
            case 2 -> ScreenHandlerType.GENERIC_9X2;
            case 3 -> ScreenHandlerType.GENERIC_9X3;
            case 4 -> ScreenHandlerType.GENERIC_9X4;
            case 5 -> ScreenHandlerType.GENERIC_9X5;
            default -> ScreenHandlerType.GENERIC_9X6;
        };
    }

    // ── Factory: use SimpleNamedScreenHandlerFactory (no custom packet needed) ──
    public static SimpleNamedScreenHandlerFactory factory(
            BackpackInventory inv, int rows, Text title) {
        int clampedRows = Math.min(rows, 6);
        return new SimpleNamedScreenHandlerFactory(
                (syncId, playerInventory, player) ->
                        new BackpackScreenHandler(syncId, playerInventory, inv, clampedRows),
                title
        );
    }
}
