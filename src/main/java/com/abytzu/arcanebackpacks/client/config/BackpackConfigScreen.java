package com.abytzu.arcanebackpacks.client.config;

import com.abytzu.arcanebackpacks.config.BackpackConfig;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.SliderWidget;
import net.minecraft.text.Text;

@Environment(EnvType.CLIENT)

public class BackpackConfigScreen extends Screen {

    private final Screen parent;
    private final BackpackConfig cfg;

    // Track widget states locally so we can save on close
    private boolean soulbound;
    private boolean nestedBackpacks;
    private int[] slots; // indexed 0-6: standard, iron, copper, gold, silver, diamond, obsidian

    private static final String[] TIER_NAMES = {
        "Standard", "Iron", "Copper", "Gold", "Silver", "Diamond", "Obsidian"
    };
    private static final int[] DEFAULTS = {
        BackpackConfig.DEFAULT_STANDARD,
        BackpackConfig.DEFAULT_IRON,
        BackpackConfig.DEFAULT_COPPER,
        BackpackConfig.DEFAULT_GOLD,
        BackpackConfig.DEFAULT_SILVER,
        BackpackConfig.DEFAULT_DIAMOND,
        BackpackConfig.DEFAULT_OBSIDIAN,
    };

    public BackpackConfigScreen(Screen parent) {
        super(Text.literal("Arcane Backpacks Config"));
        this.parent = parent;
        this.cfg = BackpackConfig.get();
        this.soulbound = cfg.soulbound;
        this.nestedBackpacks = cfg.nestedBackpacks;
        this.slots = new int[]{
            cfg.standardSlots  > 0 ? cfg.standardSlots  : BackpackConfig.DEFAULT_STANDARD,
            cfg.ironSlots      > 0 ? cfg.ironSlots      : BackpackConfig.DEFAULT_IRON,
            cfg.copperSlots    > 0 ? cfg.copperSlots    : BackpackConfig.DEFAULT_COPPER,
            cfg.goldSlots      > 0 ? cfg.goldSlots      : BackpackConfig.DEFAULT_GOLD,
            cfg.silverSlots    > 0 ? cfg.silverSlots    : BackpackConfig.DEFAULT_SILVER,
            cfg.diamondSlots   > 0 ? cfg.diamondSlots   : BackpackConfig.DEFAULT_DIAMOND,
            cfg.obsidianSlots  > 0 ? cfg.obsidianSlots  : BackpackConfig.DEFAULT_OBSIDIAN,
        };
    }

    @Override
    protected void init() {
        int cx = this.width / 2;
        int y = 40;

        // ── Soulbound toggle ──────────────────────────────────────────────
        final ButtonWidget[] sbBtn = new ButtonWidget[1];
        sbBtn[0] = ButtonWidget.builder(
                soulboundText(),
                b -> { soulbound = !soulbound; b.setMessage(soulboundText()); })
                .dimensions(cx - 100, y, 200, 20)
                .build();
        this.addDrawableChild(sbBtn[0]);
        y += 26;

        // ── Nested backpacks toggle ───────────────────────────────────────
        final ButtonWidget[] nbBtn = new ButtonWidget[1];
        nbBtn[0] = ButtonWidget.builder(
                nestedText(),
                b -> { nestedBackpacks = !nestedBackpacks; b.setMessage(nestedText()); })
                .dimensions(cx - 100, y, 200, 20)
                .build();
        this.addDrawableChild(nbBtn[0]);
        y += 34;

        // ── Per-tier slot sliders ─────────────────────────────────────────
        for (int i = 0; i < 7; i++) {
            final int idx = i;
            // Slot value: 9 to 54 in steps of 9 (1-6 rows)
            // Map current slot count to 0-5 for slider position
            int rows = Math.max(1, Math.min(6, slots[i] / 9));
            double sliderVal = (rows - 1) / 5.0;

            SliderWidget slider = new SliderWidget(cx - 100, y, 200, 20, sliderText(idx, slots[idx]), sliderVal) {
                @Override
                protected void updateMessage() {
                    int r = 1 + (int) Math.round(value * 5);
                    slots[idx] = r * 9;
                    setMessage(sliderText(idx, slots[idx]));
                }
                @Override
                protected void applyValue() { /* handled in updateMessage */ }
            };
            this.addDrawableChild(slider);
            y += 26;
        }

        // ── Done / Reset buttons ──────────────────────────────────────────
        y += 8;
        this.addDrawableChild(ButtonWidget.builder(Text.literal("Reset Defaults"),
                b -> resetDefaults())
                .dimensions(cx - 102, y, 98, 20)
                .build());
        this.addDrawableChild(ButtonWidget.builder(Text.translatable("gui.done"),
                b -> { saveAndClose(); })
                .dimensions(cx + 4, y, 98, 20)
                .build());
    }

    private Text soulboundText() {
        return Text.literal("Soulbound: " + (soulbound ? "§aON" : "§cOFF"));
    }

    private Text nestedText() {
        return Text.literal("Backpack in Backpack: " + (nestedBackpacks ? "§aON" : "§cOFF"));
    }

    private Text sliderText(int idx, int slotCount) {
        int rows = slotCount / 9;
        return Text.literal(TIER_NAMES[idx] + ": " + slotCount + " slots (" + rows + " rows)");
    }

    private void resetDefaults() {
        soulbound = true;
        nestedBackpacks = true;
        for (int i = 0; i < 7; i++) slots[i] = DEFAULTS[i];
        // Rebuild widgets
        this.clearChildren();
        this.init();
    }

    private void saveAndClose() {
        cfg.soulbound       = soulbound;
        cfg.nestedBackpacks = nestedBackpacks;
        cfg.standardSlots   = slots[0];
        cfg.ironSlots       = slots[1];
        cfg.copperSlots     = slots[2];
        cfg.goldSlots       = slots[3];
        cfg.silverSlots     = slots[4];
        cfg.diamondSlots    = slots[5];
        cfg.obsidianSlots   = slots[6];
        BackpackConfig.save();
        this.client.setScreen(parent);
    }

    @Override
    public void close() {
        saveAndClose();
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        super.render(context, mouseX, mouseY, delta);
        context.drawCenteredTextWithShadow(this.textRenderer, this.title, this.width / 2, 16, 0xFFFFFF);
        // Column header
        context.drawCenteredTextWithShadow(this.textRenderer,
                Text.literal("§7Backpack Sizes"), this.width / 2, 86, 0xAAAAAA);
    }
}
