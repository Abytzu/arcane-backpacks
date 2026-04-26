package com.abytzu.arcanebackpacks.mixin;

import com.abytzu.arcanebackpacks.client.BackpackTooltipComponent;
import com.abytzu.arcanebackpacks.client.PreviewState;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.tooltip.TooltipComponent;
import net.minecraft.client.gui.tooltip.TooltipPositioner;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

import java.util.ArrayList;
import java.util.List;

/**
 * Appends the backpack preview grid to the tooltip component list before rendering.
 * @author Abytzu
 */
@Mixin(DrawContext.class)
public class ScreenTooltipMixin {

    @ModifyArg(
        method = "drawTooltip(Lnet/minecraft/client/font/TextRenderer;Ljava/util/List;IILnet/minecraft/client/gui/tooltip/TooltipPositioner;)V",
        at = @At("HEAD"),
        index = 1,
        require = 0
    )
    private List<TooltipComponent> arcane_addPreview(List<TooltipComponent> original) {
        if (PreviewState.pending == null) return original;
        for (TooltipComponent c : original) {
            if (c instanceof BackpackTooltipComponent) {
                PreviewState.pending = null;
                return original;
            }
        }
        List<TooltipComponent> mutable = new ArrayList<>(original);
        mutable.add(PreviewState.pending);
        PreviewState.pending = null;
        return mutable;
    }
}
