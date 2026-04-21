package com.abytzu.arcanebackpacks.screen;

import com.abytzu.arcanebackpacks.ArcaneBackpacks;
import com.abytzu.arcanebackpacks.packets.PacketTankInteract;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.math.BlockPos;

/**
 * Popup for entering a custom XP amount to deposit or withdraw.
 * Middle-click the XP bar to open.
 * @author Abytzu
 */
public class XpWithdrawScreen extends Screen {

    private final Screen parent;
    private final int bagSlot;
    private final BlockPos blockPos;
    private final int storedXp;
    private final int playerXp;
    private TextFieldWidget amountField;

    // Panel dimensions
    private int px, py, pw, ph;

    public XpWithdrawScreen(Screen parent, int bagSlot, BlockPos blockPos,
                            int storedXp, int playerXp) {
        super(Text.literal("Custom XP Transfer"));
        this.parent   = parent;
        this.bagSlot  = bagSlot;
        this.blockPos = blockPos;
        this.storedXp = storedXp;
        this.playerXp = playerXp;
    }

    @Override
    protected void init() {
        super.init();
        int cx = this.width  / 2;
        int cy = this.height / 2;
        pw = 220; ph = 90;
        px = cx - pw / 2;
        py = cy - ph / 2;

        // Title label
        addDrawableChild(ButtonWidget.builder(
            Text.literal("Custom XP Transfer").formatted(Formatting.YELLOW), b -> {})
            .dimensions(px + 10, py + 6, pw - 20, 14).build());

        // Info label
        String info = "Stored: " + fmt(storedXp) + " XP  |  You: " + fmt(playerXp) + " XP";
        addDrawableChild(ButtonWidget.builder(
            Text.literal(info).formatted(Formatting.GRAY), b -> {})
            .dimensions(px + 10, py + 22, pw - 20, 14).build());

        // Amount field
        amountField = new TextFieldWidget(this.textRenderer,
            cx - 55, py + 42, 110, 18, Text.empty());
        amountField.setMaxLength(8); // supports e.g. "1.5M"
        amountField.setText(storedXp >= 1000 ? fmt(storedXp) : Integer.toString(storedXp));
        amountField.setSelectionStart(0);
        amountField.setSelectionEnd(3);
        addSelectableChild(amountField);
        setFocused(amountField);

        int btnY = py + 64;
        int btnW = 62;

        addDrawableChild(ButtonWidget.builder(
            Text.literal("▲ Deposit").formatted(Formatting.GREEN),
            b -> transfer(true))
            .dimensions(cx - 100, btnY, btnW, 18).build());

        addDrawableChild(ButtonWidget.builder(
            Text.literal("▼ Withdraw").formatted(Formatting.AQUA),
            b -> transfer(false))
            .dimensions(cx - 32, btnY, btnW, 18).build());

        addDrawableChild(ButtonWidget.builder(
            Text.literal("Cancel").formatted(Formatting.GRAY),
            b -> this.client.setScreen(parent))
            .dimensions(cx + 36, btnY, 62, 18).build());
    }

    private void transfer(boolean deposit) {
        int amount;
        try { amount = parseAmount(amountField.getText().trim()); }
        catch (Exception e) { this.client.setScreen(parent); return; }
        if (amount <= 0) { this.client.setScreen(parent); return; }

        if (deposit) {
            ArcaneBackpacks.CHANNEL.sendToServer(
                new PacketTankInteract(bagSlot, blockPos, 8,
                    Math.min(amount, playerXp)));
        } else {
            ArcaneBackpacks.CHANNEL.sendToServer(
                new PacketTankInteract(bagSlot, blockPos, 5,
                    Math.min(amount, storedXp)));
        }
        this.client.setScreen(parent);
    }

    @Override
    public void render(DrawContext g, int mx, int my, float delta) {
        // Panel background + border
        g.fill(px,          py,          px + pw, py + ph,     0xF00D0D1A);
        g.fill(px,          py,          px + pw, py + 1,      0xFF4455BB);
        g.fill(px,          py + ph - 1, px + pw, py + ph,     0xFF4455BB);
        g.fill(px,          py,          px + 1,  py + ph,     0xFF4455BB);
        g.fill(px + pw - 1, py,          px + pw, py + ph,     0xFF4455BB);
        // Divider under info
        g.fill(px + 4, py + 38, px + pw - 4, py + 39, 0xFF2233AA);

        amountField.render(g, mx, my, delta);
        super.render(g, mx, my, delta);
    }

    /**
     * Parses shorthand XP amounts: "5k" → 5000, "2.5k" → 2500, "1M" → 1000000,
     * "100" → 100. Case-insensitive. Throws NumberFormatException on bad input.
     */
    private static int parseAmount(String s) {
        if (s == null || s.isEmpty()) throw new NumberFormatException("empty");
        s = s.trim().toLowerCase();
        double multiplier = 1;
        if (s.endsWith("m")) {
            multiplier = 1_000_000;
            s = s.substring(0, s.length() - 1);
        } else if (s.endsWith("k")) {
            multiplier = 1_000;
            s = s.substring(0, s.length() - 1);
        }
        double value = Double.parseDouble(s) * multiplier;
        if (value <= 0 || !Double.isFinite(value)) throw new NumberFormatException("non-positive");
        return (int) Math.min(value, Integer.MAX_VALUE);
    }

    private static String fmt(int n) {
        if (n >= 1_000_000) {
            int m = n / 1_000_000, r = (n % 1_000_000) / 100_000;
            return r == 0 ? m + "M" : m + "." + r + "M";
        }
        if (n >= 1_000) {
            int k = n / 1_000, r = (n % 1_000) / 100;
            return r == 0 ? k + "k" : k + "." + r + "k";
        }
        return String.valueOf(n);
    }

    @Override public boolean shouldCloseOnEsc() { return true; }
    @Override public void close() { this.client.setScreen(parent); }
}
