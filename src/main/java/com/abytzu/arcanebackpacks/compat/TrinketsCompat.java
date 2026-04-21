package com.abytzu.arcanebackpacks.compat;

/**
 * Trinkets Canary (3.11.x) compat for 1.21.11.
 *
 * In Trinkets Canary, slot assignment is purely data-driven via item tags —
 * there is no TrinketsApi.registerTrinket(Class, ...) method.
 *
 * All backpacks are tagged in:
 *   data/trinkets/tags/items/back.json
 *
 * That tag file is already included in this mod's resources, so no
 * runtime registration code is needed here. This class is kept as a
 * placeholder and for any future event callbacks (equip sounds, etc.).
 */
public class TrinketsCompat {

    public static void register() {
        // No-op: Trinkets Canary uses item tags for slot assignment.
        // See: src/main/resources/data/trinkets/tags/items/back.json
    }
}
