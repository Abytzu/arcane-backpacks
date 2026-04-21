package com.abytzu.arcanebackpacks.extensions;

import net.minecraft.item.ItemStack;

import java.util.List;

/**
 * @author Abytzu
 */
public interface ArcaneBackpacksPlayer {

    void setBackpacks(List<ItemStack> backpacks);

    List<ItemStack> getBackpacks();
}
