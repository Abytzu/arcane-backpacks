package com.abytzu.arcanebackpacks.client;

import com.abytzu.arcanebackpacks.BackpackType;
import net.minecraft.item.ItemStack;
import net.minecraft.item.tooltip.TooltipData;

import java.util.List;

/**
 * Carries backpack inventory snapshot for tooltip grid rendering.
 * @author Abytzu
 */
public record BackpackTooltipData(List<ItemStack> items, int columns, BackpackType tier) implements TooltipData {}
