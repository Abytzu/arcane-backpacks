package com.abytzu.arcanebackpacks;

import com.terraformersmc.modmenu.api.ConfigScreenFactory;
import com.terraformersmc.modmenu.api.ModMenuApi;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

/**
 * Mod Menu integration - opens the Arcane Backpacks config screen.
 * @author Abytzu
 */
@Environment(EnvType.CLIENT)
public class ArcaneBackpacksModMenu implements ModMenuApi {

    @Override
    public ConfigScreenFactory<?> getModConfigScreenFactory() {
        return parent -> new ArcaneBackpacksConfigScreen(parent);
    }
}
