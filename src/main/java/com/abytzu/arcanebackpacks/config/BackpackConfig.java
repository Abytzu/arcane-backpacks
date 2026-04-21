package com.abytzu.arcanebackpacks.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.io.*;
import java.nio.file.Path;

/**
 * Simple JSON config for Arcane Backpacks.
 * Saved to config/arcanebackpacks.json
 */
public class BackpackConfig {

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path CONFIG_PATH =
            FabricLoader.getInstance().getConfigDir().resolve("arcanebackpacks.json");

    private static BackpackConfig INSTANCE;

    // ── Config fields ──────────────────────────────────────────────────────
    public boolean soulbound = true;
    public boolean nestedBackpacks = true;

    // Per-tier slot counts (rows * 9). 0 = use default.
    public int standardSlots  = 0;
    public int ironSlots      = 0;
    public int copperSlots    = 0;
    public int goldSlots      = 0;
    public int silverSlots    = 0;
    public int diamondSlots   = 0;
    public int obsidianSlots  = 0;

    // ── Defaults ───────────────────────────────────────────────────────────
    public static final int DEFAULT_STANDARD  = 27; // 3 rows
    public static final int DEFAULT_IRON      = 36; // 4 rows
    public static final int DEFAULT_COPPER    = 36; // 4 rows
    public static final int DEFAULT_GOLD      = 45; // 5 rows
    public static final int DEFAULT_SILVER    = 45; // 5 rows
    public static final int DEFAULT_DIAMOND   = 54; // 6 rows
    public static final int DEFAULT_OBSIDIAN  = 54; // 6 rows

    // ── Accessors (clamp to 9-54) ──────────────────────────────────────────
    public int getStandardSlots()  { return resolve(standardSlots,  DEFAULT_STANDARD); }
    public int getIronSlots()      { return resolve(ironSlots,      DEFAULT_IRON); }
    public int getCopperSlots()    { return resolve(copperSlots,    DEFAULT_COPPER); }
    public int getGoldSlots()      { return resolve(goldSlots,      DEFAULT_GOLD); }
    public int getSilverSlots()    { return resolve(silverSlots,    DEFAULT_SILVER); }
    public int getDiamondSlots()   { return resolve(diamondSlots,   DEFAULT_DIAMOND); }
    public int getObsidianSlots()  { return resolve(obsidianSlots,  DEFAULT_OBSIDIAN); }

    private static int resolve(int configured, int def) {
        if (configured <= 0) return def;
        // Round to nearest multiple of 9, clamp 9-54
        int rows = Math.max(1, Math.min(6, Math.round(configured / 9f)));
        return rows * 9;
    }

    // ── Load / Save ────────────────────────────────────────────────────────
    public static BackpackConfig get() {
        if (INSTANCE == null) load();
        return INSTANCE;
    }

    public static void load() {
        if (CONFIG_PATH.toFile().exists()) {
            try (Reader r = new FileReader(CONFIG_PATH.toFile())) {
                INSTANCE = GSON.fromJson(r, BackpackConfig.class);
                if (INSTANCE == null) INSTANCE = new BackpackConfig();
            } catch (Exception e) {
                INSTANCE = new BackpackConfig();
            }
        } else {
            INSTANCE = new BackpackConfig();
            save();
        }
    }

    public static void save() {
        try (Writer w = new FileWriter(CONFIG_PATH.toFile())) {
            GSON.toJson(INSTANCE, w);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}
