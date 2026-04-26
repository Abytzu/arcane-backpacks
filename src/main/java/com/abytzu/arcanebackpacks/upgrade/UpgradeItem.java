package com.abytzu.arcanebackpacks.upgrade;

import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.text.Text;
import java.util.List;

/**
 * Base class for all upgrade items.
 * Tooltips are injected via ItemTooltipCallback in ArcaneBackpacksClient.
 * @author Abytzu
 */
public class UpgradeItem extends Item {
    private final String descKey;

    public UpgradeItem(Settings settings, String descKey) {
        super(settings);
        this.descKey = descKey;
    }

    /** Translation key for the one-line description shown in the tooltip. */
    public String getDescKey() { return descKey; }

    /**
     * Override to add extra lines shown when the player holds Shift.
     * Called by ArcaneBackpacksClient's ItemTooltipCallback.
     */
    public void addShiftTooltip(ItemStack stack, List<Text> tooltip) {
        // Default: nothing extra — subclasses override for stored-data display
    }

    /** Return true if this upgrade has shift-content worth showing. */
    public boolean hasShiftContent(ItemStack stack) { return false; }
}
