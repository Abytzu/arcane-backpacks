package com.abytzu.arcanebackpacks.upgrade;

import com.abytzu.arcanebackpacks.BackpackItem;
import com.abytzu.arcanebackpacks.upgrade.VoidSettings;
import com.abytzu.arcanebackpacks.storage.BackpackInventory;
import com.abytzu.arcanebackpacks.storage.BackpackStorageManager;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.server.MinecraftServer;
import net.minecraft.entity.ItemEntity;
import net.minecraft.util.math.Box;
import java.util.List;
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

    /**
     * Entity IDs of items dropped by a player via Q-key.
     * Void upgrade skips these so players can intentionally discard items.
     */
    public static final java.util.Set<Integer> PLAYER_DROPPED_ENTITY_IDS =
        java.util.Collections.synchronizedSet(new java.util.HashSet<>());

    public static void markPlayerDropped(int entityId) {
        PLAYER_DROPPED_ENTITY_IDS.add(entityId);
    }


    public static void register() {
        ServerTickEvents.START_SERVER_TICK.register(UpgradeTickHandler::onServerTick);
    }

    private static final java.util.Map<java.util.UUID, Integer> previewTick = new java.util.HashMap<>();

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

        // Update preview snapshot every 40 ticks (2s) for all backpacks in inventory
        int pt = previewTick.getOrDefault(id, 0) + 1;
        previewTick.put(id, pt);

        // Collect all backpacks from inventory + trinket slot
        java.util.List<ItemStack> allBackpacks = new java.util.ArrayList<>();
        for (int i = 0; i < player.getInventory().size(); i++) {
            ItemStack s = player.getInventory().getStack(i);
            if (!s.isEmpty() && s.getItem() instanceof BackpackItem) allBackpacks.add(s);
        }
        // Check trinket slot
        if (player instanceof net.minecraft.server.network.ServerPlayerEntity sp) {
            try {
                var opt = dev.emi.trinkets.api.TrinketsApi.getTrinketComponent(sp);
                if (opt.isPresent()) {
                    for (var pair : opt.get().getAllEquipped()) {
                        if (!pair.getRight().isEmpty() && pair.getRight().getItem() instanceof BackpackItem)
                            allBackpacks.add(pair.getRight());
                    }
                }
            } catch (Exception ignored) {}
        }

        for (ItemStack backpack : allBackpacks) {
            Integer invId = backpack.get(BackpackItem.INVENTORY_ID);
            if (invId == null) continue;
            BackpackInventory bpInv = BackpackStorageManager.getInventory(invId);

            // Preview is now handled via PacketInventorySync — no tick update needed

            if (bpInv == null) continue;
            BackpackUpgrades upgrades = UpgradeRegistry.getUpgrades(backpack);
            if (upgrades.upgrades().isEmpty()) continue;

            if (upgrades.has(UpgradeType.REFILL_UPGRADE))   tickRefill(player, bpInv, prev, current);
            if (upgrades.has(UpgradeType.MAGNET_UPGRADE))   tickMagnet(player, bpInv, upgrades, backpack);
            if (upgrades.has(UpgradeType.VOID_UPGRADE) || upgrades.has(UpgradeType.VOID_UPGRADE_ADVANCED)) tickVoid(player, bpInv, upgrades, backpack);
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
    // ── Magnet ──────────────────────────────────────────────────────────────

    /** Pulls nearby dropped items into the backpack (radius 6 blocks). */
    private static void tickMagnet(PlayerEntity player, BackpackInventory bpInv,
                                   BackpackUpgrades upgrades, ItemStack backpack) {
        if (!MagnetState.isEnabled(player.getUuid())) return;
        if (!(player.getEntityWorld() instanceof net.minecraft.server.world.ServerWorld sw)) return;
        Box range = player.getBoundingBox().expand(6.0);
        List<ItemEntity> nearby = sw.getEntitiesByClass(
            ItemEntity.class, range, e -> !e.isRemoved());
        for (ItemEntity ie : nearby) {
            if (ie.isRemoved()) continue;
            ItemStack dropped = ie.getStack();
            if (dropped.isEmpty()) continue;
            // Try to insert into backpack
            // Check item filter (magnet scope always applies here)
            com.abytzu.arcanebackpacks.upgrade.FilterSettings filterSettings =
                backpack.getOrDefault(com.abytzu.arcanebackpacks.BackpackItem.FILTER_SETTINGS,
                    null);
            if (filterSettings != null && !filterSettings.allows(dropped)) continue;

            ItemStack remaining = insertIntoBag(bpInv, dropped, upgrades);
            if (remaining.isEmpty()) {
                ie.discard();
            } else {
                ie.setStack(remaining);
            }
        }
    }

    // ── Void ────────────────────────────────────────────────────────────────

    /**
     * Void: destroys nearby dropped items that match the void filter.
     * If voidOnOverflow=true, keeps one stack first then voids excess.
     * If voidOnOverflow=false, voids all matching items immediately.
     */
    private static void tickVoid(PlayerEntity player, BackpackInventory bpInv,
                                 BackpackUpgrades upgrades, ItemStack backpackStack) {
        if (!(player.getEntityWorld() instanceof net.minecraft.server.world.ServerWorld)) return;

        // Get void settings directly from the already-found backpack stack
        VoidSettings settings = backpackStack.get(com.abytzu.arcanebackpacks.BackpackItem.VOID_SETTINGS);
        if (settings == null) {
            // Default: void everything, keep one stack if overflow mode
            boolean advanced = upgrades.has(UpgradeType.VOID_UPGRADE_ADVANCED);
            settings = advanced ? VoidSettings.EMPTY_ADVANCED : VoidSettings.EMPTY_BASIC;
        }

        Box range = player.getBoundingBox().expand(4.0);
        List<ItemEntity> nearby = ((net.minecraft.server.world.ServerWorld) player.getEntityWorld()).getEntitiesByClass(
            ItemEntity.class, range, e -> !e.isRemoved());

        final VoidSettings finalSettings = settings;

        // ── 1. Void matching items on the ground ──────────────────────────
        for (ItemEntity ie : nearby) {
            if (ie.isRemoved()) continue;
            ItemStack dropped = ie.getStack();
            if (dropped.isEmpty()) continue;
            // Skip items with pickup delay: they were just spawned and their first tick()
            // hasn't run yet, so arcanebackpacks_onTick hasn't had a chance to mark them.
            // pickupDelay=40 = player Q-drop; pickupDelay=10 = block drop. Both are fine to
            // skip temporarily — after delay expires the set check handles player drops.
            if (((com.abytzu.arcanebackpacks.mixin.ItemEntityPickupAccessor) ie)
                    .arcanebackpacks_getPickupDelay() > 0) continue;
            // Permanently skip items the player explicitly dropped (marked by first tick)
            if (PLAYER_DROPPED_ENTITY_IDS.contains(ie.getId())) continue;
            if (!finalSettings.matches(dropped)) continue;

            if (finalSettings.voidOnOverflow()) {
                // Overflow Only mode: void ONLY when the backpack is full (can't accept this item)
                // If there's space, leave the item alone (magnet will handle pickup if installed)
                if (!canFitInBag(bpInv, dropped, upgrades)) {
                    ie.discard();
                }
            } else {
                ie.discard(); // Full void mode: always delete matching items
            }
        }

        // ── 2. Void matching items inside the backpack (manual inserts) ───
        // Only when overflow mode is OFF — full void mode should also clear the bag
        if (!finalSettings.voidOnOverflow()) {
            for (int i = 0; i < bpInv.size(); i++) {
                ItemStack slot = bpInv.getStackInSlot(i);
                if (!slot.isEmpty() && finalSettings.matches(slot)) {
                    bpInv.setStackInSlot(i, ItemStack.EMPTY);
                }
            }
        }
    }

    /** Finds the backpack ItemStack corresponding to the given inventory. */
    private static ItemStack findBackpackStack(PlayerEntity player, BackpackInventory bpInv) {
        int targetId = bpInv.getInventoryIndex();
        for (int i = 0; i < player.getInventory().size(); i++) {
            ItemStack s = player.getInventory().getStack(i);
            if (s.isEmpty() || !(s.getItem() instanceof com.abytzu.arcanebackpacks.BackpackItem)) continue;
            Integer id = s.get(com.abytzu.arcanebackpacks.BackpackItem.INVENTORY_ID);
            if (id != null && id == targetId) return s;
        }
        // Check trinket slot
        if (player instanceof net.minecraft.server.network.ServerPlayerEntity sp) {
            try {
                var opt = dev.emi.trinkets.api.TrinketsApi.getTrinketComponent(sp);
                if (opt.isPresent()) {
                    for (var pair : opt.get().getAllEquipped()) {
                        net.minecraft.item.ItemStack ts = pair.getRight();
                        if (!ts.isEmpty() && ts.getItem() instanceof com.abytzu.arcanebackpacks.BackpackItem) {
                            Integer id = ts.get(com.abytzu.arcanebackpacks.BackpackItem.INVENTORY_ID);
                            if (id != null && id == targetId) return ts;
                        }
                    }
                }
            } catch (Exception ignored) {}
        }
        return null;
    }

    // ── Feeding ─────────────────────────────────────────────────────────────


    // ── Shared helper ────────────────────────────────────────────────────────

    /** Insert as much of stack into bpInv as possible. Returns remainder. */
    public static ItemStack insertIntoBagPublic(BackpackInventory bpInv, ItemStack stack, BackpackUpgrades upgrades) {
        return insertIntoBag(bpInv, stack, upgrades);
    }

    private static ItemStack insertIntoBag(BackpackInventory bpInv, ItemStack stack,
                                           BackpackUpgrades upgrades) {
        int maxStack = upgrades.stackMultiplier() < 0
            ? Integer.MAX_VALUE
            : stack.getMaxCount() * upgrades.stackMultiplier();

        // Try to merge into existing stacks first
        for (int i = 0; i < bpInv.size() && !stack.isEmpty(); i++) {
            ItemStack existing = bpInv.getStack(i);
            if (existing.isEmpty() || !ItemStack.areItemsEqual(existing, stack)) continue;
            int space = maxStack - existing.getCount();
            if (space <= 0) continue;
            int move = Math.min(space, stack.getCount());
            existing.increment(move);
            stack.decrement(move);
        }
        // Then fill empty slots
        for (int i = 0; i < bpInv.size() && !stack.isEmpty(); i++) {
            if (!bpInv.getStack(i).isEmpty()) continue;
            int move = Math.min(maxStack, stack.getCount());
            bpInv.setStackInSlot(i, stack.copyWithCount(move));
            stack.decrement(move);
        }
        return stack;
    }

    /** Returns true if bpInv has space for at least 1 more of this item. */
    private static boolean canFitInBag(BackpackInventory bpInv, ItemStack stack,
                                       BackpackUpgrades upgrades) {
        int maxStack = upgrades.stackMultiplier() < 0
            ? Integer.MAX_VALUE
            : stack.getMaxCount() * upgrades.stackMultiplier();
        for (int i = 0; i < bpInv.size(); i++) {
            ItemStack slot = bpInv.getStack(i);
            if (slot.isEmpty()) return true;
            if (slot.getItem() == stack.getItem() && slot.getCount() < maxStack) return true;
        }
        return false;
    }

}