package com.abytzu.arcanebackpacks;

import com.abytzu.arcanebackpacks.compat.TrinketsCompat;
import com.abytzu.arcanebackpacks.config.BackpackConfig;
import com.abytzu.arcanebackpacks.event.BackpackCommands;
import com.abytzu.arcanebackpacks.event.BackpackDeathHandler;
import com.abytzu.arcanebackpacks.registry.ModRegistries;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.loader.api.FabricLoader;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class ArcaneBackpacks implements ModInitializer {

    public static final String MOD_ID = "arcanebackpacks";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    @Override
    public void onInitialize() {
        LOGGER.info("[Arcane Backpacks] Initializing...");

        // Load config first
        BackpackConfig.load();
        LOGGER.info("[Arcane Backpacks] Config loaded. Soulbound={}, Nested={}",
                BackpackConfig.get().soulbound, BackpackConfig.get().nestedBackpacks);

        // Register items, components, screen handler
        ModRegistries.init();

        // Register death handler (soulbound)
        BackpackDeathHandler.register();

        // Register /backpack commands
        BackpackCommands.register();

        // Register C2S network packet for keybind opening from inventory
        com.abytzu.arcanebackpacks.network.OpenBackpackPayload.register();

        // Register S2C packet to open customize screen
        com.abytzu.arcanebackpacks.network.OpenCustomizePayload.register();

        // Register C2S packet to save customization
        com.abytzu.arcanebackpacks.network.SaveCustomizationPayload.register();

        // Soft-load Trinkets compat
        if (FabricLoader.getInstance().isModLoaded("trinkets")) {
            LOGGER.info("[Arcane Backpacks] Trinkets detected — registering compat.");
            TrinketsCompat.register();
        }

        LOGGER.info("[Arcane Backpacks] Ready!");
    }
}
