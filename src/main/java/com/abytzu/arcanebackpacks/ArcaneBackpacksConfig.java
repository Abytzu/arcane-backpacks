package com.abytzu.arcanebackpacks;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.io.*;
import java.nio.file.Path;

/**
 * @author Abytzu
 */
public class ArcaneBackpacksConfig {

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path CONFIG_PATH = FabricLoader.getInstance().getConfigDir().resolve("arcanebackpacks.json");
    private static ArcaneBackpacksConfig INSTANCE;

    public boolean allowBagInBag = true;
    public int maxBagInBagLayer = -1;
    public boolean keepBackpacksOnDeath = false;
    public boolean canBackpacksBurn = true;

    // Preview tooltip settings
    public boolean previewEnabled    = true;
    public boolean previewAlwaysOn   = false;
    public boolean previewCompact    = false;
    public int     previewMaxRowSize = 9;

    public boolean basicEnable = true;
    public int basicRows = 3;
    public int basicColumns = 9;
    public boolean ironEnable = true;
    public int ironRows = 4;
    public int ironColumns = 9;
    public boolean copperEnable = true;
    public int copperRows = 4;
    public int copperColumns = 9;
    public boolean silverEnable = true;
    public int silverRows = 5;
    public int silverColumns = 9;
    public boolean goldEnable = true;
    public int goldRows = 5;
    public int goldColumns = 9;
    public boolean diamondEnable = true;
    public int diamondRows = 7;
    public int diamondColumns = 9;
    public boolean obsidianEnable = true;
    public int obsidianRows = 8;
    public int obsidianColumns = 9;

    // Per-tier upgrade slot counts
    public int basicUpgradeSlots    = 1;
    public int ironUpgradeSlots     = 2;
    public int copperUpgradeSlots   = 2;
    public int silverUpgradeSlots   = 3;
    public int goldUpgradeSlots     = 3;
    public int diamondUpgradeSlots  = 4;
    public int obsidianUpgradeSlots = 6;

    // Per-tier tank capacity in mB (0 = tank upgrade disabled for that tier)
    // 1 bucket = 81000 droplets (FluidConstants.BUCKET). We store in buckets for readability.
    public int basicTankBuckets    = 4;
    public int ironTankBuckets     = 8;
    public int copperTankBuckets   = 8;
    public int silverTankBuckets   = 16;
    public int goldTankBuckets     = 16;
    public int diamondTankBuckets  = 32;
    public int obsidianTankBuckets = 64;

    public static int getUpgradeSlots(BackpackType type) {
        return switch (type) {
            case BASIC    -> get().basicUpgradeSlots;
            case IRON     -> get().ironUpgradeSlots;
            case COPPER   -> get().copperUpgradeSlots;
            case SILVER   -> get().silverUpgradeSlots;
            case GOLD     -> get().goldUpgradeSlots;
            case DIAMOND  -> get().diamondUpgradeSlots;
            case OBSIDIAN -> get().obsidianUpgradeSlots;
        };
    }

    public static int getTankBuckets(BackpackType type) {
        return switch (type) {
            case BASIC    -> get().basicTankBuckets;
            case IRON     -> get().ironTankBuckets;
            case COPPER   -> get().copperTankBuckets;
            case SILVER   -> get().silverTankBuckets;
            case GOLD     -> get().goldTankBuckets;
            case DIAMOND  -> get().diamondTankBuckets;
            case OBSIDIAN -> get().obsidianTankBuckets;
        };
    }

    public static boolean allowBagInBag()        { return get().allowBagInBag; }
    public static int maxBagInBagLayer()          { return get().maxBagInBagLayer; }
    public static boolean keepBackpacksOnDeath()  { return get().keepBackpacksOnDeath; }
    public static boolean canBackpacksBurn()      { return get().canBackpacksBurn; }

    public static ArcaneBackpacksConfig get() {
        if (INSTANCE == null) load();
        return INSTANCE;
    }

    public static void load() {
        if (CONFIG_PATH.toFile().exists()) {
            try (Reader r = new FileReader(CONFIG_PATH.toFile())) {
                INSTANCE = GSON.fromJson(r, ArcaneBackpacksConfig.class);
                if (INSTANCE == null) INSTANCE = new ArcaneBackpacksConfig();
            } catch (Exception e) { INSTANCE = new ArcaneBackpacksConfig(); }
        } else {
            INSTANCE = new ArcaneBackpacksConfig();
            save();
        }
    }

    public static void save() {
        try (Writer w = new FileWriter(CONFIG_PATH.toFile())) {
            GSON.toJson(INSTANCE, w);
        } catch (Exception e) { e.printStackTrace(); }
    }
}
