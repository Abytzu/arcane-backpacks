package com.abytzu.arcanebackpacks.screen.customization;

import com.abytzu.arcanebackpacks.BackpackType;
import com.abytzu.arcanebackpacks.ArcaneBackpacks;
import com.abytzu.arcanebackpacks.packets.PacketRename;
import com.abytzu.arcanebackpacks.packets.PacketSetIcon;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.input.KeyInput;
import net.minecraft.item.ItemStack;
import net.minecraft.text.Text;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;

/**
 * @author Abytzu
 */
public class BackpackCustomizationScreen extends Screen {

    private final int bagSlot;
    private final String initialName;
    private final BackpackType backpackType;
    private final BlockPos blockPos; // non-null for placed blocks
    private TextFieldWidget nameField;
    private int iconX, iconY;
    private boolean focusApplied = false;

    public BackpackCustomizationScreen(int bagSlot, String initialName,
                                       BackpackType backpackType, BlockPos blockPos) {
        super(Text.translatable("arcanebackpacks.customization_screen.title"));
        this.bagSlot      = bagSlot;
        this.initialName  = initialName != null ? initialName : "";
        this.backpackType = backpackType;
        this.blockPos     = blockPos;
    }

    private ItemStack getDisplayItem() {
        if (this.client == null || this.client.player == null) return ItemStack.EMPTY;
        if (blockPos != null && backpackType != null) {
            return new ItemStack(backpackType.getItem());
        }
        if (bagSlot >= 0 && bagSlot < this.client.player.getInventory().size())
            return this.client.player.getInventory().getStack(bagSlot);
        // bagSlot < 0: check trinket slots
        try {
            var opt = dev.emi.trinkets.api.TrinketsApi.getTrinketComponent(this.client.player);
            if (opt.isPresent()) {
                for (var pair : opt.get().getAllEquipped()) {
                    if (pair.getRight().getItem() instanceof com.abytzu.arcanebackpacks.BackpackItem)
                        return pair.getRight();
                }
            }
        } catch (Exception ignored) {}
        return this.client.player.getMainHandStack();
    }

    @Override
    protected void init() {
        int cx = this.width / 2;
        int cy = this.height / 2;

        iconX = cx - 108;
        iconY = cy - 9;

        nameField = new TextFieldWidget(this.textRenderer, cx - 86, cy - 8, 170, 18,
            Text.translatable("arcanebackpacks.customization_screen.title"));
        nameField.setMaxLength(64);
        nameField.setText(initialName);
        nameField.setCursorToEnd(false);
        this.addSelectableChild(nameField);
        this.setInitialFocus(nameField);
        focusApplied = false;

        this.addDrawableChild(ButtonWidget.builder(Text.translatable("gui.done"), b -> sendAndClose())
            .dimensions(cx - 51, cy + 15, 100, 20).build());
    }

    @Override
    public void tick() {
        super.tick();
        if (!focusApplied) {
            this.setFocused(nameField);
            nameField.setFocused(true);
            focusApplied = true;
        }
    }

    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (mouseX >= iconX && mouseX < iconX + 20 && mouseY >= iconY && mouseY < iconY + 20) {
            Hand hand = (blockPos == null && bagSlot >= 0
                    && bagSlot == this.client.player.getInventory().selectedSlot)
                ? Hand.MAIN_HAND : Hand.OFF_HAND;
            if (button == 0) { this.client.setScreen(new IconSelectionScreen(hand, this)); return true; }
            if (button == 1) { ArcaneBackpacks.CHANNEL.sendToServer(new PacketSetIcon(hand, ItemStack.EMPTY)); return true; }
        }
        return false;
    }

    private void sendAndClose() {
        String name = nameField.getText().trim();
        ArcaneBackpacks.CHANNEL.sendToServer(
            new PacketRename(bagSlot, blockPos, name.isEmpty() ? null : name));
        this.client.player.closeHandledScreen();
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        ctx.fill(0, 0, this.width, this.height, 0x88000000);
        int cx = this.width / 2;
        int cy = this.height / 2;
        ctx.fill(cx - 110, cy - 25, cx + 110, cy + 42, 0xCC000000);
        ctx.fill(cx - 110, cy - 25, cx + 110, cy - 24, 0xFF888888);
        ctx.fill(cx - 110, cy + 41, cx + 110, cy + 42, 0xFF888888);
        ctx.fill(cx - 110, cy - 25, cx - 109, cy + 42, 0xFF888888);
        ctx.fill(cx + 109, cy - 25, cx + 110, cy + 42, 0xFF888888);
        ctx.drawText(this.textRenderer, this.title,
            cx - this.textRenderer.getWidth(this.title) / 2, cy - 20, 0x404040, false);
        nameField.render(ctx, mouseX, mouseY, delta);
        // Draw slot background (vanilla style)
        ctx.fill(iconX,    iconY,    iconX+18, iconY+18, 0xFF373737);
        ctx.fill(iconX,    iconY,    iconX+18, iconY+1,  0xFF555555);
        ctx.fill(iconX,    iconY,    iconX+1,  iconY+18, 0xFF555555);
        ctx.fill(iconX+1,  iconY+17, iconX+18, iconY+18, 0xFF888888);
        ctx.fill(iconX+17, iconY+1,  iconX+18, iconY+18, 0xFF888888);
        ctx.fill(iconX+1,  iconY+1,  iconX+17, iconY+17, 0xFF141414);
        // Draw item
        ctx.drawItem(getDisplayItem(), iconX + 1, iconY + 1);
        super.render(ctx, mouseX, mouseY, delta);
    }

    @Override
    public boolean keyPressed(KeyInput input) {
        if (input.key() == 257 || input.key() == 335) { sendAndClose(); return true; }
        return super.keyPressed(input);
    }

    @Override public boolean shouldCloseOnEsc() { return true; }
}
