package com.abytzu.arcanebackpacks.mixin;

import com.abytzu.arcanebackpacks.ArcaneBackpacksClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Replaces large item count rendering (>999) with compact notation (1k, 1M).
 * Targets the 5-param drawStackOverlay(TextRenderer,ItemStack,int,int,String)
 * which is what HandledScreen.drawSlot actually calls.
 * Holding Shift shows the exact number.
 * @author Abytzu
 */
@Mixin(HandledScreen.class)
public class DrawContextMixin {

    @Redirect(
        method = "drawSlot(Lnet/minecraft/screen/slot/Slot;)V",
        at = @At(value = "INVOKE",
                 target = "Lnet/minecraft/client/gui/DrawContext;drawStackOverlay(Lnet/minecraft/client/font/TextRenderer;Lnet/minecraft/item/ItemStack;IILjava/lang/String;)V"),
        require = 0
    )
    private void arcanebackpacks_redirectDrawStackOverlay(
            DrawContext ctx, TextRenderer textRenderer, ItemStack stack,
            int x, int y, String originalLabel) {
        int count = stack.getCount();
        if (count <= 999) {
            ctx.drawStackOverlay(textRenderer, stack, x, y, originalLabel);
            return;
        }

        String label = ArcaneBackpacksClient.SHIFT_HELD
            ? String.valueOf(count)
            : fmtCount(count);

        int textWidth = textRenderer.getWidth(label);
        int tx = x + 19 - 2 - textWidth;
        int ty = y + 6 + 3;
        ctx.drawText(textRenderer, label, tx + 1, ty + 1, 0xFF000000, false);
        ctx.drawText(textRenderer, label, tx,     ty,     0xFFFFFFFF, false);
    }

    private static String fmtCount(int n) {
        if (n >= 1_000_000) return (n / 1_000_000) + "M";
        return (n / 1_000) + "k";
    }
}
