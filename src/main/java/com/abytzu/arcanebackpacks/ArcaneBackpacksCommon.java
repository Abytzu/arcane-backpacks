package com.abytzu.arcanebackpacks;

import com.abytzu.arcanebackpacks.extensions.ArcaneBackpacksPlayer;
import com.abytzu.arcanebackpacks.screen.BackpackContainer;
import com.abytzu.arcanebackpacks.storage.BackpackInventory;
import com.abytzu.arcanebackpacks.storage.BackpackStorageManager;
import net.fabricmc.fabric.api.screenhandler.v1.ExtendedScreenHandlerFactory;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.text.Text;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;

/**
 * @author Abytzu
 */
public class ArcaneBackpacksCommon {

    public static void openBackpackInventory(ItemStack stack, PlayerEntity player, int bagSlot) {
        openBackpackInventory(stack, player, bagSlot, null);
    }

    public static void openBackpackInventory(ItemStack stack, PlayerEntity player, int bagSlot, BlockPos blockPos) {
        BackpackType type = ((BackpackItem) stack.getItem()).type;
        Text name = stack.getName();
        Integer inventoryIndex = stack.get(BackpackItem.INVENTORY_ID);
        if (inventoryIndex == null || BackpackStorageManager.getInventory(inventoryIndex) == null) {
            inventoryIndex = BackpackStorageManager.createInventoryIndex(type);
            stack.set(BackpackItem.INVENTORY_ID, inventoryIndex);
        } else {
            BackpackStorageManager.getInventory(inventoryIndex).adjustSize(type);
        }
        BackpackInventory inventory = BackpackStorageManager.getInventory(inventoryIndex);
        final int finalIndex = inventoryIndex;

        if (player instanceof ServerPlayerEntity serverPlayer) {
            serverPlayer.openHandledScreen(new ExtendedScreenHandlerFactory<ArcaneBackpacks.BackpackScreenData>() {
                @Override
                public ArcaneBackpacks.BackpackScreenData getScreenOpeningData(ServerPlayerEntity p) {
                    return new ArcaneBackpacks.BackpackScreenData(
                        type, bagSlot, name, finalIndex,
                        new HashSet<>(inventory.bagsInThisBag),
                        new HashSet<>(inventory.bagsThisBagIsIn),
                        inventory.layer, blockPos,
                        com.abytzu.arcanebackpacks.ArcaneBackpacksConfig.getUpgradeSlots(type),
                        stack
                    );
                }

                @Override public Text getDisplayName() { return name; }

                @Override
                public ScreenHandler createMenu(int syncId, PlayerInventory inv, PlayerEntity p) {
                    ItemStack liveStack2 = bagSlot >= 0 && bagSlot < p.getInventory().size()
                        ? p.getInventory().getStack(bagSlot) : stack;
                    return new BackpackContainer(syncId, p, bagSlot, name, finalIndex, type,
                        inventory.bagsInThisBag, inventory.bagsThisBagIsIn, inventory.layer, liveStack2, blockPos);
                }
            });
            // Send real (uncapped) counts to client for preview tooltip
            java.util.List<net.minecraft.item.ItemStack> stacks = new java.util.ArrayList<>();
            for (int i = 0; i < inventory.size(); i++) stacks.add(inventory.getStack(i));
            ArcaneBackpacks.CHANNEL.sendToPlayer(serverPlayer,
                new com.abytzu.arcanebackpacks.packets.PacketInventorySync(finalIndex, stacks));
        }
    }

    /**
     * Called at HEAD of PlayerEntity.onDeath — handles regular inventory backpacks.
     * Trinket slot backpacks are handled separately via TrinketDropCallback.
     */
    public static void onPlayerDeath(PlayerEntity player) {
        if (!ArcaneBackpacksConfig.keepBackpacksOnDeath()) return;

        List<ItemStack> toSave = ((ArcaneBackpacksPlayer) player).getBackpacks();
        if (toSave == null) {
            toSave = new ArrayList<>();
            ((ArcaneBackpacksPlayer) player).setBackpacks(toSave);
        }

        // Scan regular inventory
        for (int i = 0; i < player.getInventory().size(); i++) {
            ItemStack stack = player.getInventory().getStack(i);
            if (!stack.isEmpty() && stack.getItem() instanceof BackpackItem) {
                toSave.add(stack.copy());
                player.getInventory().setStack(i, ItemStack.EMPTY);
            }
        }

        if (toSave.isEmpty()) {
            ((ArcaneBackpacksPlayer) player).setBackpacks(null);
        }
    }

    public static void onPlayerClone(PlayerEntity newPlayer, PlayerEntity oldPlayer) {
        List<ItemStack> backpacks = ((ArcaneBackpacksPlayer) oldPlayer).getBackpacks();
        if (backpacks != null && !backpacks.isEmpty()) {
            for (ItemStack stack : backpacks)
                newPlayer.getInventory().offerOrDrop(stack);
            ((ArcaneBackpacksPlayer) oldPlayer).setBackpacks(null);
        }
    }
}
