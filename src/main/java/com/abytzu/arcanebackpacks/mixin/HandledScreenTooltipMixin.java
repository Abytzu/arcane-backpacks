package com.abytzu.arcanebackpacks.mixin;

import com.abytzu.arcanebackpacks.ArcaneBackpacksConfig;
import com.abytzu.arcanebackpacks.BackpackItem;
import com.abytzu.arcanebackpacks.client.BackpackTooltipData;
import com.abytzu.arcanebackpacks.client.PreviewCache;
import com.abytzu.arcanebackpacks.screen.BackpackContainerScreen;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.item.ItemStack;
import net.minecraft.screen.slot.Slot;
import net.minecraft.text.Text;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Collections;
import java.util.List;
import java.util.Optional;

/**
 * Injects into drawMouseoverTooltip to draw backpack preview tooltip.
 * At RETURN we know vanilla just drew the normal tooltip, so we draw OURS
 * as an overlay in the same position by calling drawTooltip with our data.
 * @author Abytzu
 */
@Mixin(HandledScreen.class)
public class HandledScreenTooltipMixin {

    @Shadow protected Slot focusedSlot;

    @Inject(method = "drawMouseoverTooltip", at = @At("HEAD"), require = 0, cancellable = true)
    private void arcane_drawPreviewTooltip(DrawContext ctx, int mouseX, int mouseY, CallbackInfo ci) {
        if ((Object) this instanceof BackpackContainerScreen) return;

        if (focusedSlot == null || focusedSlot.getStack().isEmpty()) return;
        ItemStack stack = focusedSlot.getStack();
        if (!(stack.getItem() instanceof BackpackItem bp)) return;

        ArcaneBackpacksConfig cfg = ArcaneBackpacksConfig.get();
        if (!cfg.previewEnabled) return;

        if (!cfg.previewAlwaysOn) {
            MinecraftClient mc = MinecraftClient.getInstance();
            if (mc == null || mc.getWindow() == null) return;
            long win = mc.getWindow().getHandle();
            boolean shiftHeld =
                org.lwjgl.glfw.GLFW.glfwGetKey(win, org.lwjgl.glfw.GLFW.GLFW_KEY_LEFT_SHIFT)  == org.lwjgl.glfw.GLFW.GLFW_PRESS
             || org.lwjgl.glfw.GLFW.glfwGetKey(win, org.lwjgl.glfw.GLFW.GLFW_KEY_RIGHT_SHIFT) == org.lwjgl.glfw.GLFW.GLFW_PRESS;
            if (!shiftHeld) return;
        }

        Integer invId = stack.get(BackpackItem.INVENTORY_ID);
        if (invId == null) return;

        List<ItemStack> preview = PreviewCache.get(invId);
        if (preview == null) preview = Collections.emptyList();

        // Get standard tooltip lines
        List<Text> lines = stack.getTooltip(
            net.minecraft.item.Item.TooltipContext.create(
                MinecraftClient.getInstance() != null ? MinecraftClient.getInstance().world : null),
            MinecraftClient.getInstance() != null ? MinecraftClient.getInstance().player : null,
            net.minecraft.item.tooltip.TooltipType.Default.BASIC);

        BackpackTooltipData data = new BackpackTooltipData(
            preview, bp.getType().getColumns(), bp.getType());

        ctx.drawTooltip(MinecraftClient.getInstance().textRenderer, lines, Optional.of(data), mouseX, mouseY);
        ci.cancel(); // prevent vanilla from drawing its own tooltip on top
    }
}
