package com.abytzu.arcanebackpacks.upgrade;

import net.minecraft.item.Item;
import net.minecraft.item.Item.TooltipContext;
import net.minecraft.item.ItemStack;
import net.minecraft.item.tooltip.TooltipType;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import java.util.List;

/**
 * @author Abytzu
 */
public class UpgradeItem extends Item {
    private final String descKey;
    public UpgradeItem(Settings settings, String descKey) {
        super(settings);
        this.descKey = descKey;
    }
    public void appendTooltip(ItemStack stack, Item.TooltipContext ctx, List<Text> tooltip, TooltipType type) {
        tooltip.add(Text.translatable(descKey).formatted(Formatting.GRAY));
    }
}
