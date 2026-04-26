package com.abytzu.arcanebackpacks.client;

import net.minecraft.item.ItemStack;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Client-side only cache of backpack inventory snapshots for tooltip preview.
 * Populated when the player opens a backpack screen.
 * Never synced over the network — no codec issues.
 * @author Abytzu
 */
public class PreviewCache {
    private static final Map<Integer, List<ItemStack>> cache = new HashMap<>();

    public static void put(int invId, List<ItemStack> items) {
        cache.put(invId, items);
    }

    public static List<ItemStack> get(int invId) {
        return cache.get(invId);
    }

    public static void clear() {
        cache.clear();
    }
}
