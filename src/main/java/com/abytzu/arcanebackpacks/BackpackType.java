package com.abytzu.arcanebackpacks;

import net.minecraft.item.Item;
import net.minecraft.registry.Registry;
import net.minecraft.registry.Registries;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.util.Identifier;
import net.minecraft.util.StringIdentifiable;

import java.util.Locale;
import java.util.function.Supplier;

/**
 * @author Abytzu
 */
public enum BackpackType implements StringIdentifiable {

    BASIC(3, 9,
        () -> ArcaneBackpacksConfig.get().basicEnable,
        () -> ArcaneBackpacksConfig.get().basicRows,
        () -> ArcaneBackpacksConfig.get().basicColumns),
    IRON(4, 9,
        () -> ArcaneBackpacksConfig.get().ironEnable,
        () -> ArcaneBackpacksConfig.get().ironRows,
        () -> ArcaneBackpacksConfig.get().ironColumns),
    COPPER(4, 9,
        () -> ArcaneBackpacksConfig.get().copperEnable,
        () -> ArcaneBackpacksConfig.get().copperRows,
        () -> ArcaneBackpacksConfig.get().copperColumns),
    SILVER(5, 9,
        () -> ArcaneBackpacksConfig.get().silverEnable,
        () -> ArcaneBackpacksConfig.get().silverRows,
        () -> ArcaneBackpacksConfig.get().silverColumns),
    GOLD(5, 9,
        () -> ArcaneBackpacksConfig.get().goldEnable,
        () -> ArcaneBackpacksConfig.get().goldRows,
        () -> ArcaneBackpacksConfig.get().goldColumns),
    DIAMOND(7, 9,
        () -> ArcaneBackpacksConfig.get().diamondEnable,
        () -> ArcaneBackpacksConfig.get().diamondRows,
        () -> ArcaneBackpacksConfig.get().diamondColumns),
    OBSIDIAN(8, 9,
        () -> ArcaneBackpacksConfig.get().obsidianEnable,
        () -> ArcaneBackpacksConfig.get().obsidianRows,
        () -> ArcaneBackpacksConfig.get().obsidianColumns);

    private final int defaultRows, defaultColumns;
    private final Supplier<Boolean> enabled;
    private final Supplier<Integer> rows, columns;
    private BackpackItem item;

    BackpackType(int defaultRows, int defaultColumns,
                 Supplier<Boolean> enabled,
                 Supplier<Integer> rows,
                 Supplier<Integer> columns) {
        this.defaultRows = defaultRows;
        this.defaultColumns = defaultColumns;
        this.enabled = enabled;
        this.rows = rows;
        this.columns = columns;
    }

    public String getRegistryName() {
        return this.name().toLowerCase(Locale.ROOT) + "backpack";
    }

    public int getDefaultRows()    { return defaultRows; }
    public int getDefaultColumns() { return defaultColumns; }
    public boolean isEnabled()     { return enabled.get(); }
    public int getRows()           { return Math.max(1, Math.min(9, rows.get())); }
    public int getColumns()        { return Math.max(1, Math.min(13, columns.get())); }
    public int getSlots()          { return getRows() * getColumns(); }

    public BackpackItem getItem() {
        if (item == null) throw new IllegalStateException("Item not registered: " + name());
        return item;
    }

    @Override
    public String asString() { return name().toLowerCase(Locale.ROOT); }

    public void registerItem() {
        Identifier itemId = Identifier.of("arcanebackpacks", getRegistryName());
        RegistryKey<Item> key = RegistryKey.of(RegistryKeys.ITEM, itemId);

        item = new BackpackItem(this, new Item.Settings().registryKey(key));
        Registry.register(Registries.ITEM, itemId, item);
    }
}
