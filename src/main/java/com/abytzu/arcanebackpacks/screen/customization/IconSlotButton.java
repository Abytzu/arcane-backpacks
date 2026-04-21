package com.abytzu.arcanebackpacks.screen.customization;

import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.tooltip.Tooltip;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Hand;
import net.minecraft.util.Identifier;

import java.util.function.Supplier;

/**
 * @author Abytzu
 */
public class IconSlotButton extends ButtonWidget {

    private static final Identifier ICON_SLOT_TEXTURE =
        Identifier.of("arcanebackpacks", "gui/icon_slot");
    private static final net.minecraft.text.Text ICON_TEXT =
        net.minecraft.text.Text.translatable("arcanebackpacks.customization_screen.icon");

    private final Hand hand;
    private final Supplier<ItemStack> backpackSupplier;

    public IconSlotButton(int x, int y, Hand hand,
                          Supplier<ItemStack> backpack, Runnable openSelectionScreen) {
        super(x, y, 20, 20,
            ICON_TEXT,
            b -> openSelectionScreen.run(),
            ButtonWidget.DEFAULT_NARRATION_SUPPLIER);
        this.hand = hand;
        this.backpackSupplier = backpack;
        this.setTooltip(Tooltip.of(ICON_TEXT));
    }

    @Override
    protected void drawIcon(DrawContext graphics, int mouseX, int mouseY, float delta) {
        graphics.drawGuiTexture(RenderPipelines.GUI_TEXTURED, ICON_SLOT_TEXTURE, this.getX(), this.getY(), this.width, this.height);
        graphics.drawItem(this.backpackSupplier.get(), this.getX() + 2, this.getY() + 2);
    }
}
