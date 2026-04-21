package com.abytzu.arcanebackpacks.client;

import com.abytzu.arcanebackpacks.network.SaveCustomizationPayload;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.text.Text;
import net.minecraft.util.Hand;
import org.lwjgl.glfw.GLFW;

@Environment(EnvType.CLIENT)
public class BackpackCustomizeScreen extends Screen {

    private final Hand hand;
    private TextFieldWidget nameField;

    public BackpackCustomizeScreen(Hand hand) {
        super(Text.literal("Customize Backpack"));
        this.hand = hand;
    }

    @Override
    protected void init() {
        int cx = this.width / 2;
        int cy = this.height / 2;

        nameField = new TextFieldWidget(this.textRenderer, cx - 100, cy - 30, 200, 20,
                Text.literal("Custom Name"));
        nameField.setMaxLength(64);
        nameField.setPlaceholder(Text.literal("§7Enter custom name..."));
        this.addSelectableChild(nameField);
        this.setInitialFocus(nameField);

        this.addDrawableChild(ButtonWidget.builder(Text.literal("Save"), b -> save())
                .dimensions(cx - 51, cy + 10, 100, 20).build());
        this.addDrawableChild(ButtonWidget.builder(Text.literal("Clear"), b -> clear())
                .dimensions(cx - 51, cy + 34, 100, 20).build());
        this.addDrawableChild(ButtonWidget.builder(Text.translatable("gui.cancel"), b -> close())
                .dimensions(cx - 51, cy + 58, 100, 20).build());
    }

    private void save() {
        String name = nameField.getText().trim();
        ClientPlayNetworking.send(new SaveCustomizationPayload(hand == Hand.MAIN_HAND ? 0 : 1, name, false));
        this.client.setScreen(null);
    }

    private void clear() {
        ClientPlayNetworking.send(new SaveCustomizationPayload(hand == Hand.MAIN_HAND ? 0 : 1, "", true));
        this.client.setScreen(null);
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        super.render(context, mouseX, mouseY, delta);
        int cx = this.width / 2;
        int cy = this.height / 2;

        context.fill(cx - 110, cy - 50, cx + 110, cy + 85, 0xCC000000);
        // Manual border
        context.fill(cx - 110, cy - 50, cx + 110, cy - 49, 0xFF888888);
        context.fill(cx - 110, cy + 84, cx + 110, cy + 85, 0xFF888888);
        context.fill(cx - 110, cy - 50, cx - 109, cy + 85, 0xFF888888);
        context.fill(cx + 109, cy - 50, cx + 110, cy + 85, 0xFF888888);

        context.drawCenteredTextWithShadow(this.textRenderer,
                Text.literal("§6Customize Backpack"), cx, cy - 43, 0xFFFFFF);
        context.drawTextWithShadow(this.textRenderer,
                Text.literal("§7Name:"), cx - 100, cy - 14, 0xAAAAAA);

        nameField.render(context, mouseX, mouseY, delta);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == GLFW.GLFW_KEY_ENTER || keyCode == GLFW.GLFW_KEY_KP_ENTER) {
            save();
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }
}
