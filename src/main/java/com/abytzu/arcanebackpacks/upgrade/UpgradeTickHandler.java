package com.abytzu.arcanebackpacks.upgrade;

import com.abytzu.arcanebackpacks.BackpackItem;
import com.abytzu.arcanebackpacks.storage.BackpackInventory;
import com.abytzu.arcanebackpacks.storage.BackpackStorageManager;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Server-tick handler for Refill and Omega upgrades.
 * @author Abytzu
 */
public class UpgradeTickHandler {

    /** Per-player hotbar snapshot (item type per slot) for Refill detection. */
    private static final Map<UUID, Item[]> lastHotbar = new HashMap<>();


    public static void register() {
        ServerTickEvents.END_SERVER_TICK.register(UpgradeTickHandler::onServerTick);
    }

    private static void onServerTick(MinecraftServer server) {
        for (ServerPlayerEntity player : server.getPlayerManager().getPlayerList()) {
            tickPlayer(player);
        }
    }

    private static void tickPlayer(PlayerEntity player) {
        UUID id = player.getUuid();
        Item[] prev = lastHotbar.computeIfAbsent(id, k -> new Item[9]);
        Item[] current = new Item[9];
        for (int i = 0; i < 9; i++) {
            ItemStack s = player.getInventory().getStack(i);
            current[i] = s.isEmpty() ? null : s.getItem();
        }

        for (int i = 0; i < player.getInventory().size(); i++) {
            ItemStack backpack = player.getInventory().getStack(i);
            if (backpack.isEmpty() || !(backpack.getItem() instanceof BackpackItem)) continue;

            BackpackUpgrades upgrades = UpgradeRegistry.getUpgrades(backpack);
            if (upgrades.upgrades().isEmpty()) continue;

            Integer invId = backpack.get(BackpackItem.INVENTORY_ID);
            if (invId == null) continue;
            BackpackInventory bpInv = BackpackStorageManager.getInventory(invId);
            if (bpInv == null) continue;

            if (upgrades.has(UpgradeType.REFILL_UPGRADE))   tickRefill(player, bpInv, prev, current);
        }

        lastHotbar.put(id, current);
    }

    /**
     * Refill: when a hotbar slot just became empty, find the same item in
     * the backpack and move a stack to the hotbar.
     */
    private static void tickRefill(PlayerEntity player, BackpackInventory bpInv,
                                   Item[] prev, Item[] current) {
        for (int hotbar = 0; hotbar < 9; hotbar++) {
            if (prev[hotbar] == null || current[hotbar] != null) continue;
            Item wanted = prev[hotbar];
            for (int s = 0; s < bpInv.getStacks().size(); s++) {
                ItemStack bpStack = bpInv.getStackInSlot(s);
                if (bpStack.isEmpty() || bpStack.getItem() != wanted) continue;
                int take = Math.min(bpStack.getCount(), bpStack.getMaxCount());
                player.getInventory().setStack(hotbar, bpStack.copyWithCount(take));
                bpStack.decrement(take);
                if (bpStack.isEmpty()) bpInv.setStackInSlot(s, ItemStack.EMPTY);
                current[hotbar] = wanted;
                break;
            }
        }
    }
}
