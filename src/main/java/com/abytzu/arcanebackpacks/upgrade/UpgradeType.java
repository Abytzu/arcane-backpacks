package com.abytzu.arcanebackpacks.upgrade;

/**
 * Every distinct upgrade that can be installed in a backpack.
 * Multiple stack upgrades can coexist and stack multiplicatively.
 * @author Abytzu
 */
public enum UpgradeType {
    STACK_STARTER,  // ×1.5 stack size
    STACK_TIER_1,   // ×2   stack size
    STACK_TIER_2,   // ×4   stack size
    STACK_TIER_3,   // ×8   stack size
    STACK_TIER_4,   // ×16  stack size
    STACK_OMEGA,    // unlimited (Integer.MAX_VALUE)
    REFILL_UPGRADE,
    TANK_UPGRADE,      // fluid + XP storage (tier 1)
    TANK_UPGRADE_2,    // tier 2 — 2× capacity
    TANK_UPGRADE_3     // tier 3 — 4× capacity
}
