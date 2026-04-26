package com.abytzu.arcanebackpacks.upgrade;

import com.abytzu.arcanebackpacks.BackpackItem;
import net.minecraft.component.ComponentType;
import net.minecraft.entity.player.PlayerEntity;
import com.abytzu.arcanebackpacks.upgrade.TankUpgradeItem;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.util.Identifier;

/**
 * @author Abytzu
 */
public class UpgradeRegistry {

    public static final String MOD_ID = "arcanebackpacks";

    public static ComponentType<BackpackUpgrades> UPGRADES_COMPONENT;

    public static UpgradeItem STACK_STARTER;
    public static UpgradeItem STACK_TIER_1;
    public static UpgradeItem STACK_TIER_2;
    public static UpgradeItem STACK_TIER_3;
    public static UpgradeItem STACK_TIER_4;
    public static UpgradeItem STACK_OMEGA;
    public static UpgradeItem REFILL_UPGRADE;
    public static TankUpgradeItem TANK_UPGRADE;
    public static TankUpgradeItem TANK_UPGRADE_2;
    public static TankUpgradeItem TANK_UPGRADE_3;
    public static UpgradeItem MAGNET_UPGRADE;
    public static UpgradeItem FILTER_UPGRADE;
    public static UpgradeItem FILTER_UPGRADE_ADVANCED;
    public static UpgradeItem VOID_UPGRADE;
    public static UpgradeItem VOID_UPGRADE_ADVANCED;

    public static void register() {
        UPGRADES_COMPONENT = Registry.register(
            Registries.DATA_COMPONENT_TYPE,
            Identifier.of(MOD_ID, "upgrades"),
            ComponentType.<BackpackUpgrades>builder()
                .codec(BackpackUpgrades.CODEC)
                .packetCodec(BackpackUpgrades.PACKET_CODEC)
                .build()
        );

        STACK_STARTER = registerItem("stack_starter",
            "arcanebackpacks.upgrade.stack_starter.desc");
        STACK_TIER_1  = registerItem("stack_tier_1",
            "arcanebackpacks.upgrade.stack_tier_1.desc");
        STACK_TIER_2  = registerItem("stack_tier_2",
            "arcanebackpacks.upgrade.stack_tier_2.desc");
        STACK_TIER_3  = registerItem("stack_tier_3",
            "arcanebackpacks.upgrade.stack_tier_3.desc");
        STACK_TIER_4  = registerItem("stack_tier_4",
            "arcanebackpacks.upgrade.stack_tier_4.desc");
        REFILL_UPGRADE   = registerItem("refill_upgrade",
            "arcanebackpacks.upgrade.refill_upgrade.desc");
        STACK_OMEGA = registerItem("stack_omega",
            "arcanebackpacks.upgrade.stack_omega.desc");
        TANK_UPGRADE = registerTankItem("tank_upgrade",
            "arcanebackpacks.upgrade.tank_upgrade.desc");
        TANK_UPGRADE_2 = registerTankItem("tank_upgrade_2",
            "arcanebackpacks.upgrade.tank_upgrade_2.desc");
        TANK_UPGRADE_3 = registerTankItem("tank_upgrade_3",
            "arcanebackpacks.upgrade.tank_upgrade_3.desc");
        MAGNET_UPGRADE  = registerItem("magnet_upgrade",
            "arcanebackpacks.upgrade.magnet_upgrade.desc");
        VOID_UPGRADE    = registerItem("void_upgrade",
            "arcanebackpacks.upgrade.void_upgrade.desc");
        VOID_UPGRADE_ADVANCED = registerItem("void_upgrade_advanced",
            "arcanebackpacks.upgrade.void_upgrade_advanced.desc");

        FILTER_UPGRADE = registerItem("filter_upgrade",
            "arcanebackpacks.upgrade.filter_upgrade.desc");
        FILTER_UPGRADE_ADVANCED = registerItem("filter_upgrade_advanced",
            "arcanebackpacks.upgrade.filter_upgrade_advanced.desc");
    }

    private static UpgradeItem registerItem(String id, String descKey) {
        Identifier itemId = Identifier.of(MOD_ID, id);
        RegistryKey<Item> key = RegistryKey.of(RegistryKeys.ITEM, itemId);
        UpgradeItem item = new UpgradeItem(new Item.Settings().registryKey(key).maxCount(1), descKey);
        Registry.register(Registries.ITEM, itemId, item);
        return item;
    }

    private static TankUpgradeItem registerTankItem(String id, String descKey) {
        Identifier itemId = Identifier.of(MOD_ID, id);
        RegistryKey<Item> key = RegistryKey.of(RegistryKeys.ITEM, itemId);
        TankUpgradeItem item = new TankUpgradeItem(new Item.Settings().registryKey(key).maxCount(1), descKey);
        Registry.register(Registries.ITEM, itemId, item);
        return item;
    }

    // ── helpers ────────────────────────────────────────────────────────────

    public static BackpackUpgrades getUpgrades(ItemStack backpack) {
        BackpackUpgrades u = backpack.get(UPGRADES_COMPONENT);
        return u == null ? BackpackUpgrades.EMPTY : u;
    }

    public static void setUpgrades(ItemStack backpack, BackpackUpgrades upgrades) {
        if (upgrades.upgrades().isEmpty()) backpack.remove(UPGRADES_COMPONENT);
        else backpack.set(UPGRADES_COMPONENT, upgrades);
    }

    public static boolean hasUpgrade(ItemStack backpack, UpgradeType type) {
        return getUpgrades(backpack).has(type);
    }

    public static boolean canInstall(ItemStack backpack, UpgradeType type) {
        if (!(backpack.getItem() instanceof BackpackItem)) return false;
        BackpackUpgrades u = getUpgrades(backpack);
        // Stack upgrades are allowed in multiple slots (multiplicative stacking)
        // Stack upgrades can coexist (multiplicative stacking)
        // Tank tiers are mutually exclusive with each other
        if (type == UpgradeType.TANK_UPGRADE || type == UpgradeType.TANK_UPGRADE_2
                || type == UpgradeType.TANK_UPGRADE_3) {
            if (u.has(UpgradeType.TANK_UPGRADE) || u.has(UpgradeType.TANK_UPGRADE_2)
                    || u.has(UpgradeType.TANK_UPGRADE_3))
                return false;
        }
        // Void upgrades are mutually exclusive
        if (type == UpgradeType.FILTER_UPGRADE || type == UpgradeType.FILTER_UPGRADE_ADVANCED) {
            if (u.has(UpgradeType.FILTER_UPGRADE) || u.has(UpgradeType.FILTER_UPGRADE_ADVANCED))
                return false;
        }
        if (type == UpgradeType.VOID_UPGRADE || type == UpgradeType.VOID_UPGRADE_ADVANCED) {
            if (u.has(UpgradeType.VOID_UPGRADE) || u.has(UpgradeType.VOID_UPGRADE_ADVANCED))
                return false;
        }
        return !u.has(type);
    }

    public static Item upgradeTypeToItem(UpgradeType type) {
        return switch (type) {
            case STACK_STARTER -> STACK_STARTER;
            case STACK_TIER_1  -> STACK_TIER_1;
            case STACK_TIER_2  -> STACK_TIER_2;
            case STACK_TIER_3  -> STACK_TIER_3;
            case STACK_TIER_4  -> STACK_TIER_4;
            case REFILL_UPGRADE   -> REFILL_UPGRADE;
            case STACK_OMEGA    -> STACK_OMEGA;
            case TANK_UPGRADE     -> TANK_UPGRADE;
            case TANK_UPGRADE_2   -> TANK_UPGRADE_2;
            case TANK_UPGRADE_3   -> TANK_UPGRADE_3;
            case MAGNET_UPGRADE   -> MAGNET_UPGRADE;
            case VOID_UPGRADE     -> VOID_UPGRADE;
            case VOID_UPGRADE_ADVANCED -> VOID_UPGRADE_ADVANCED;
            case FILTER_UPGRADE         -> FILTER_UPGRADE;
            case FILTER_UPGRADE_ADVANCED -> FILTER_UPGRADE_ADVANCED;
        };
    }

    /** Removes one upgrade item of the given type from the player's inventory. */
    public static void consumeUpgradeItem(PlayerEntity player, UpgradeType type) {
        Item target = upgradeTypeToItem(type);
        for (int i = 0; i < player.getInventory().size(); i++) {
            ItemStack s = player.getInventory().getStack(i);
            if (!s.isEmpty() && s.getItem() == target) {
                s.decrement(1);
                if (s.isEmpty()) player.getInventory().setStack(i, ItemStack.EMPTY);
                return;
            }
        }
    }

    /** Gives the player back one upgrade item of the given type. */
    public static void returnUpgradeItem(PlayerEntity player, UpgradeType type) {
        player.getInventory().offerOrDrop(new ItemStack(upgradeTypeToItem(type)));
    }
}
