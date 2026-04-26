package com.abytzu.arcanebackpacks.client;

import net.minecraft.client.gui.tooltip.TooltipComponent;

/**
 * Stores the pending backpack preview component to be appended to the next tooltip render.
 * Set each frame from the hovered slot, consumed during Screen.renderTooltip.
 * @author Abytzu
 */
public class PreviewState {
    /** The component to append to the next tooltip, or null if none. */
    public static TooltipComponent pending = null;
}
