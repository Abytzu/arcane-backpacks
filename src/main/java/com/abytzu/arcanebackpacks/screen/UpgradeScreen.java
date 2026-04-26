package com.abytzu.arcanebackpacks.screen;

import com.abytzu.arcanebackpacks.ArcaneBackpacks;
import com.abytzu.arcanebackpacks.packets.PacketUpgrade;
import com.abytzu.arcanebackpacks.upgrade.BackpackUpgrades;
import com.abytzu.arcanebackpacks.upgrade.UpgradeRegistry;
import com.abytzu.arcanebackpacks.upgrade.UpgradeType;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.input.KeyInput;
import net.minecraft.item.ItemStack;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Hand;

/**
 * Screen for managing backpack upgrades. Opened by Shift+Right-Click.
 * @author Abytzu
 */
@Environment(EnvType.CLIENT)
public class UpgradeScreen extends Screen {

    private final Hand hand;

    private record UpgradeRow(UpgradeType type, String nameKey) {}

    private static final UpgradeRow[] ROWS = {
        new UpgradeRow(UpgradeType.STACK_STARTER, "arcanebackpacks.upgrade.stack_starter"),
        new UpgradeRow(UpgradeType.STACK_TIER_1,  "arcanebackpacks.upgrade.stack_tier_1"),
        new UpgradeRow(UpgradeType.STACK_TIER_2,  "arcanebackpacks.upgrade.stack_tier_2"),
        new UpgradeRow(UpgradeType.STACK_TIER_3,  "arcanebackpacks.upgrade.stack_tier_3"),
        new UpgradeRow(UpgradeType.STACK_TIER_4,  "arcanebackpacks.upgrade.stack_tier_4"),
        new UpgradeRow(UpgradeType.STACK_OMEGA,   "arcanebackpacks.upgrade.stack_omega"),
        new UpgradeRow(UpgradeType.REFILL_UPGRADE,  "arcanebackpacks.upgrade.refill_upgrade"),
        new UpgradeRow(UpgradeType.MAGNET_UPGRADE,  "arcanebackpacks.upgrade.magnet_upgrade"),
        new UpgradeRow(UpgradeType.VOID_UPGRADE,    "arcanebackpacks.upgrade.void_upgrade"),
        new UpgradeRow(UpgradeType.VOID_UPGRADE_ADVANCED, "arcanebackpacks.upgrade.void_upgrade_advanced"),
    };

    public UpgradeScreen(Hand hand) {
        super(Text.translatable("arcanebackpacks.upgrade_screen.title"));
        this.hand = hand;
    }

    @Override
    protected void init() {
        int cx = this.width / 2;
        int panelTop = this.height / 2 - (ROWS.length * 24 + 40) / 2;

        for (int i = 0; i < ROWS.length; i++) {
            final UpgradeRow row = ROWS[i];
            int y = panelTop + 22 + i * 24;

            ItemStack backpack = this.client.player.getStackInHand(hand);
            BackpackUpgrades upgrades = UpgradeRegistry.getUpgrades(backpack);
            boolean installed = upgrades.has(row.type);
            boolean canAdd    = !installed && UpgradeRegistry.canInstall(backpack, row.type)
                && playerHasUpgradeItem(row.type);

            Text btnText = installed
                ? Text.literal("Remove").formatted(Formatting.RED)
                : Text.literal("Install").formatted(canAdd ? Formatting.GREEN : Formatting.DARK_GRAY);

            final boolean finalInstalled = installed;
            this.addDrawableChild(ButtonWidget.builder(btnText, b -> {
                    int slot = this.client.player.getInventory().selectedSlot;
                    ArcaneBackpacks.CHANNEL.sendToServer(new PacketUpgrade(slot, row.type, !finalInstalled));
                    // Reopen the screen to reflect the change
                    MinecraftClient.getInstance().setScreen(new UpgradeScreen(hand));
                })
                .dimensions(cx + 62, y, 68, 18)
                .build()
            );
        }

        // Back button
        this.addDrawableChild(ButtonWidget.builder(
            Text.translatable("gui.back"),
            b -> this.client.setScreen(null))
            .dimensions(cx - 34, panelTop + 22 + ROWS.length * 24 + 6, 68, 18)
            .build());
    }

    private boolean playerHasUpgradeItem(UpgradeType type) {
        net.minecraft.item.Item target = UpgradeRegistry.upgradeTypeToItem(type);
        var inv = this.client.player.getInventory();
        for (int i = 0; i < inv.size(); i++)
            if (!inv.getStack(i).isEmpty() && inv.getStack(i).getItem() == target) return true;
        return false;
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        int cx = this.width / 2;
        int panelTop = this.height / 2 - (ROWS.length * 24 + 40) / 2;
        int panelW = 270, panelH = ROWS.length * 24 + 52;
        int px = cx - panelW / 2;

        // Panel background
        ctx.fill(px, panelTop, px + panelW, panelTop + panelH, 0xCC101010);
        ctx.fill(px, panelTop,             px + panelW, panelTop + 1,          0xFF888888);
        ctx.fill(px, panelTop + panelH -1, px + panelW, panelTop + panelH,     0xFF888888);
        ctx.fill(px, panelTop,             px + 1,      panelTop + panelH,     0xFF888888);
        ctx.fill(px + panelW - 1, panelTop, px + panelW, panelTop + panelH,   0xFF888888);

        ctx.drawCenteredTextWithShadow(textRenderer, this.title, cx, panelTop + 7, 0xFFFFFF);

        // Held backpack name
        Text bpName = this.client.player.getStackInHand(hand).getName();
        ctx.drawCenteredTextWithShadow(textRenderer,
            bpName.copy().formatted(Formatting.YELLOW), cx, panelTop + 16, 0xFFFFFF);

        ItemStack backpack = this.client.player.getStackInHand(hand);
        BackpackUpgrades upgrades = UpgradeRegistry.getUpgrades(backpack);

        for (int i = 0; i < ROWS.length; i++) {
            UpgradeRow row = ROWS[i];
            int y = panelTop + 22 + i * 24;
            boolean installed = upgrades.has(row.type);

            // Row background
            ctx.fill(px + 4, y - 1, px + panelW - 4, y + 19,
                installed ? 0x3300AA33 : 0x22FFFFFF);

            // Icon
            ctx.drawItem(new ItemStack(UpgradeRegistry.upgradeTypeToItem(row.type)), px + 8, y + 1);

            // Name
            Text name = Text.translatable(row.nameKey)
                .formatted(installed ? Formatting.AQUA : Formatting.WHITE);
            ctx.drawTextWithShadow(textRenderer, name, px + 30, y + 5, 0xFFFFFF);

            if (installed) {
                ctx.drawTextWithShadow(textRenderer,
                    Text.literal(" ✔").formatted(Formatting.GREEN),
                    px + 30 + textRenderer.getWidth(name), y + 5, 0xFFFFFF);
            }
        }

        super.render(ctx, mouseX, mouseY, delta);
    }

    @Override
    public boolean keyPressed(KeyInput input) {
        if (input.key() == 256) {
            this.client.setScreen(null);
            return true;
        }
        return super.keyPressed(input);
    }

    @Override public boolean shouldCloseOnEsc() { return true; }
    @Override public boolean shouldPause()      { return false; }
}
