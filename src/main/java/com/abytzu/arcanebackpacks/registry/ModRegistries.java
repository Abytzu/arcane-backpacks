package com.abytzu.arcanebackpacks.registry;

import com.abytzu.arcanebackpacks.component.BackpackContentsComponent;
import com.abytzu.arcanebackpacks.component.BackpackIconComponent;
import com.abytzu.arcanebackpacks.item.*;
import net.minecraft.component.ComponentType;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.util.Identifier;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.minecraft.item.Item;
import net.minecraft.item.ItemGroups;

public class ModRegistries {

    // ── Items (declared null, populated in init()) ─────────────────────────
    public static BackpackItem STANDARD_BACKPACK;
    public static BackpackItem IRON_BACKPACK;
    public static BackpackItem COPPER_BACKPACK;
    public static BackpackItem GOLD_BACKPACK;
    public static BackpackItem SILVER_BACKPACK;
    public static BackpackItem DIAMOND_BACKPACK;
    public static BackpackItem OBSIDIAN_BACKPACK;

    // ── Data Components ────────────────────────────────────────────────────
    public static final ComponentType<BackpackContentsComponent> BACKPACK_CONTENTS =
            Registry.register(
                    Registries.DATA_COMPONENT_TYPE,
                    Identifier.of("arcanebackpacks", "contents"),
                    ComponentType.<BackpackContentsComponent>builder()
                            .codec(BackpackContentsComponent.CODEC)
                            .packetCodec(BackpackContentsComponent.PACKET_CODEC)
                            .build()
            );

    public static final ComponentType<BackpackIconComponent> BACKPACK_ICON =
            Registry.register(
                    Registries.DATA_COMPONENT_TYPE,
                    Identifier.of("arcanebackpacks", "icon"),
                    ComponentType.<BackpackIconComponent>builder()
                            .codec(BackpackIconComponent.CODEC)
                            .packetCodec(BackpackIconComponent.PACKET_CODEC)
                            .build()
            );

    // ── init() — called from ArcaneBackpacks.onInitialize() ───────────────
    public static void init() {
        // In 1.21.11, Item.Settings requires a RegistryKey before instantiation.
        // We must create the key first, pass it to settings, THEN register.
        STANDARD_BACKPACK = registerItem("standard_backpack",
                settings -> new StandardBackpackItem(settings));
        IRON_BACKPACK = registerItem("iron_backpack",
                settings -> new IronBackpackItem(settings));
        COPPER_BACKPACK = registerItem("copper_backpack",
                settings -> new CopperBackpackItem(settings));
        GOLD_BACKPACK = registerItem("gold_backpack",
                settings -> new GoldBackpackItem(settings));
        SILVER_BACKPACK = registerItem("silver_backpack",
                settings -> new SilverBackpackItem(settings));
        DIAMOND_BACKPACK = registerItem("diamond_backpack",
                settings -> new DiamondBackpackItem(settings));
        OBSIDIAN_BACKPACK = registerItem("obsidian_backpack",
                settings -> new ObsidianBackpackItem(settings));

        // Creative tab
        ItemGroupEvents.modifyEntriesEvent(ItemGroups.TOOLS).register(entries -> {
            entries.add(STANDARD_BACKPACK);
            entries.add(IRON_BACKPACK);
            entries.add(COPPER_BACKPACK);
            entries.add(GOLD_BACKPACK);
            entries.add(SILVER_BACKPACK);
            entries.add(DIAMOND_BACKPACK);
            entries.add(OBSIDIAN_BACKPACK);
        });
    }

    // ── Helper: creates key → settings → item → registers ─────────────────
    @FunctionalInterface
    interface ItemFactory<T extends BackpackItem> {
        T create(Item.Settings settings);
    }

    private static <T extends BackpackItem> T registerItem(String id, ItemFactory<T> factory) {
        Identifier identifier = Identifier.of("arcanebackpacks", id);
        RegistryKey<Item> key = RegistryKey.of(RegistryKeys.ITEM, identifier);
        // Pass the registry key into settings BEFORE constructing the item
        Item.Settings settings = new Item.Settings().registryKey(key);
        T item = factory.create(settings);
        return Registry.register(Registries.ITEM, key, item);
    }
}
