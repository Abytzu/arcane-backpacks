package com.abytzu.arcanebackpacks.screen.customization;

import com.abytzu.arcanebackpacks.BackpackItem;
import com.abytzu.arcanebackpacks.ArcaneBackpacks;
import com.abytzu.arcanebackpacks.packets.PacketSetIcon;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.input.KeyInput;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.Hand;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.ItemStack;

/**
 * @author Abytzu
 */
public class IconSelectionScreen extends Screen {

    private static final Identifier SLOT_HIGHLIGHT =
        Identifier.of("arcanebackpacks", "gui/slot_highlight");
    private static final Identifier BACKGROUND =
        Identifier.of("arcanebackpacks", "gui/preview_frame");

    private final Hand hand;
    private final Screen parent;
    private int panelX, panelY;
    private static final int PANEL_W = 176, PANEL_H = 151;

    public IconSelectionScreen(Hand hand, Screen parent) {
        super(Text.translatable("arcanebackpacks.icon_selection_screen.icon.title"));
        this.hand = hand;
        this.parent = parent;
    }

    @Override
    protected void init() {
        panelX = (this.width - PANEL_W) / 2;
        panelY = (this.height - PANEL_H) / 2;
    }

    @Override
    public void render(DrawContext graphics, int mouseX, int mouseY, float delta) {
        // Avoid blur re-entry crashes when switching screens in the same frame.
        graphics.fill(0, 0, this.width, this.height, 0x88000000);
        graphics.drawGuiTexture(RenderPipelines.GUI_TEXTURED, BACKGROUND, panelX, panelY, PANEL_W, PANEL_H);

        ItemStack backpack = this.client.player.getStackInHand(hand);
        if (backpack.isEmpty() || !(backpack.getItem() instanceof BackpackItem)) {
            this.client.setScreen(null);
            return;
        }

        ItemStack currentIcon = BackpackItem.getIcon(backpack);
        PlayerInventory inv = this.client.player.getInventory();
        ItemStack hovered = null;

        for (int[] slot : getSlots()) {
            int x = panelX + slot[0], y = panelY + slot[1], idx = slot[2];
            ItemStack item = inv.getStack(idx);
            if (mouseX >= x && mouseX < x + 18 && mouseY >= y && mouseY < y + 18) {
                graphics.drawGuiTexture(RenderPipelines.GUI_TEXTURED, SLOT_HIGHLIGHT, x - 1, y - 1, 20, 20);
                hovered = item;
            }
            if (!currentIcon.isEmpty() && ItemStack.areItemsEqual(currentIcon, item))
                graphics.drawGuiTexture(RenderPipelines.GUI_TEXTURED, SLOT_HIGHLIGHT, x - 1, y - 1, 20, 20);
            graphics.drawItem(item, x + 1, y + 1);
        }

        graphics.getMatrices().pushMatrix();
        graphics.getMatrices().translate(panelX + 67, panelY + 7);
        graphics.getMatrices().scale(42f / 16f, 42f / 16f);
        ItemStack preview = backpack;
        if (hovered != null) {
            preview = backpack.copy();
            BackpackItem.setIcon(preview, hovered);
        }
        graphics.drawItem(preview, 0, 0);
        graphics.getMatrices().popMatrix();

        super.render(graphics, mouseX, mouseY, delta);
    }

    // Keep legacy signature for this mappings target; this is intentionally not an @Override.
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0) {
            PlayerInventory inv = this.client.player.getInventory();
            for (int[] slot : getSlots()) {
                int x = panelX + slot[0], y = panelY + slot[1], idx = slot[2];
                if (mouseX >= x && mouseX < x + 18 && mouseY >= y && mouseY < y + 18) {
                    ArcaneBackpacks.CHANNEL.sendToServer(new PacketSetIcon(hand, inv.getStack(idx)));
                    this.client.setScreen(parent);
                    return true;
                }
            }
        }
        return false;
    }

    @Override
    public boolean keyPressed(KeyInput input) {
        if (this.client.options.inventoryKey.matchesKey(input) || input.key() == 256) {
            this.client.setScreen(parent);
            return true;
        }
        return super.keyPressed(input);
    }

    private static int[][] getSlots() {
        int[][] slots = new int[36][3];
        int i = 0;
        for (int row = 0; row < 3; row++)
            for (int col = 0; col < 9; col++)
                slots[i++] = new int[]{7 + col * 18, 68 + row * 18, row * 9 + col + 9};
        for (int col = 0; col < 9; col++)
            slots[i++] = new int[]{7 + col * 18, 126, col};
        return slots;
    }
}
