package com.abytzu.arcanebackpacks;

import net.minecraft.item.ItemStack;

/**
 * Stub for icon rendering. The 1.21.4+ ItemModel.Unbaked API is not available in 1.21.1.
 * Icon is still visible in the customization screen GUI via direct item rendering.
 * @author Abytzu
 */
public class BackpackIconRenderer {

    public static final net.minecraft.util.Identifier ID =
        net.minecraft.util.Identifier.of("arcanebackpacks", "icon_renderer");

    /** No-op: Icon overlay in-world rendering not supported on 1.21.1. */
    public static void register() {
        // No-op for 1.21.1 compatibility
    }
}
