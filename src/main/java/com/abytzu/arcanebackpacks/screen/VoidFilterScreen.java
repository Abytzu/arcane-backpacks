package com.abytzu.arcanebackpacks.screen;

import com.abytzu.arcanebackpacks.ArcaneBackpacks;
import com.abytzu.arcanebackpacks.packets.PacketVoidSettings;
import com.abytzu.arcanebackpacks.upgrade.VoidSettings;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

import java.util.ArrayList;
import java.util.List;

/**
 * Client-side screen for configuring the Void Upgrade filter slots.
 *
 * UX: shows filter slots at the top, then the player's inventory below.
 *  · Left-click a filter slot  → selects it (gold highlight)
 *  · Right-click a filter slot → clears it immediately
 *  · Left-click an inventory item while a slot is selected → assigns that item
 *  · Left-click an inventory item with nothing selected → fills first empty filter slot
 *  · "Clear All" button clears the whole filter
 *
 * @author Abytzu
 */
public class VoidFilterScreen extends Screen {

    // ── Layout constants ─────────────────────────────────────────────────
    private static final int SLOT_SIZE    = 18;
    private static final int INV_SLOT     = 18;
    private static final int PAD          = 6;
    private static final int SEC_GAP      = 8;

    private static final int COL_BORDER    = 0xFF9966CC;
    private static final int COL_BG        = 0xDD101020;
    private static final int COL_SLOT_IDLE = 0x33FFFFFF;
    private static final int COL_SLOT_HOV  = 0x55FFFFFF;
    private static final int COL_SLOT_SEL  = 0x88FFCC00;
    private static final int COL_INV_IDLE  = 0x44FFFFFF;
    private static final int COL_INV_HOV   = 0x66FFCC00;

    // ── State ─────────────────────────────────────────────────────────────
    private final ItemStack backpackStack;
    private final int bagSlot;
    private final int slotCount;
    private VoidSettings settings;
    private final List<ItemStack> filterSlots;
    private final Screen parent;

    private int selectedFilterSlot = -1;

    // ── Hover tracking (updated each render frame) ────────────────────────
    private int hoveredFilterSlot = -1;
    private int hoveredInvSlot    = -1;  // 0-35 sequential, -1 = none

    // ── Layout state (computed in init) ──────────────────────────────────
    private int bgX, bgY, bgW, bgH;
    private int filterOriginX, filterOriginY;
    private int invOriginX, invOriginMainY, invOriginHotbarY;

    public VoidFilterScreen(Screen parent, ItemStack backpackStack,
                            int bagSlot, VoidSettings settings, int slotCount) {
        super(Text.translatable("arcanebackpacks.screen.void_filter"));
        this.parent        = parent;
        this.backpackStack = backpackStack;
        this.bagSlot       = bagSlot;
        this.settings      = settings;
        this.slotCount     = slotCount;
        this.filterSlots   = new ArrayList<>(settings.filterSlots());
        while (this.filterSlots.size() < slotCount)
            this.filterSlots.add(ItemStack.EMPTY);
    }

    // ── Layout ────────────────────────────────────────────────────────────
    private int filterCols() { return Math.min(slotCount, 9); }
    private int filterRows() { return (int) Math.ceil((double) slotCount / filterCols()); }

    @Override
    protected void init() {
        int fGridW  = filterCols() * SLOT_SIZE;
        int fGridH  = filterRows() * SLOT_SIZE;
        int invW    = 9 * INV_SLOT;   // 162

        int contentW = Math.max(fGridW, invW);

        // Vertical breakdown:
        //  PAD + title(10) + SEC_GAP + fGridH + SEC_GAP + status(9) + SEC_GAP + hint(9)
        //  + SEC_GAP + invLabel(9) + 4 + 3xINV_SLOT + SEC_GAP/2 + INV_SLOT + SEC_GAP + buttons(20) + PAD
        int invH = 3 * INV_SLOT + SEC_GAP / 2 + INV_SLOT;
        int totalContentH = 10 + SEC_GAP + fGridH + SEC_GAP + 9 + SEC_GAP + 9
                          + SEC_GAP + 9 + 4 + invH + SEC_GAP + 20;

        bgW = contentW + PAD * 2;
        bgH = totalContentH + PAD * 2;
        bgX = (this.width  - bgW) / 2;
        bgY = (this.height - bgH) / 2;

        filterOriginX = bgX + PAD + (contentW - fGridW) / 2;
        filterOriginY = bgY + PAD + 10 + SEC_GAP;

        invOriginX       = bgX + PAD + (contentW - invW) / 2;
        int invTop       = filterOriginY + fGridH + SEC_GAP + 9 + SEC_GAP + 9 + SEC_GAP + 9 + 4;
        invOriginMainY   = invTop;
        invOriginHotbarY = invTop + 3 * INV_SLOT + SEC_GAP / 2;

        int btnY    = invOriginHotbarY + INV_SLOT + SEC_GAP;
        int cx      = bgX + PAD;
        int btnUnit = (contentW - 4) / 3;

        clearChildren();

        addDrawableChild(ButtonWidget.builder(getOverflowLabel(),
            btn -> {
                settings = settings.withVoidOnOverflow(!settings.voidOnOverflow());
                btn.setMessage(getOverflowLabel());
                sendUpdate();
            }
        ).dimensions(cx, btnY, btnUnit, 20).build());

        addDrawableChild(ButtonWidget.builder(Text.literal("Clear All"),
            btn -> {
                for (int i = 0; i < filterSlots.size(); i++)
                    filterSlots.set(i, ItemStack.EMPTY);
                selectedFilterSlot = -1;
                syncFilter();
            }
        ).dimensions(cx + btnUnit + 2, btnY, btnUnit, 20).build());

        addDrawableChild(ButtonWidget.builder(Text.translatable("gui.done"),
            btn -> this.close()
        ).dimensions(cx + (btnUnit + 2) * 2, btnY, btnUnit, 20).build());
    }

    private Text getOverflowLabel() {
        return Text.literal("Overflow Only: ")
            .append(Text.literal(settings.voidOnOverflow() ? "ON" : "OFF")
                .formatted(settings.voidOnOverflow() ? Formatting.GREEN : Formatting.RED));
    }

    // ── Rendering ─────────────────────────────────────────────────────────
    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        ctx.fill(bgX, bgY, bgX + bgW, bgY + bgH, COL_BG);
        drawBorder(ctx, bgX, bgY, bgW, bgH, COL_BORDER);

        // Title
        ctx.drawCenteredTextWithShadow(textRenderer,
            Text.translatable("arcanebackpacks.screen.void_filter").formatted(Formatting.LIGHT_PURPLE),
            this.width / 2, bgY + PAD, 0xFFFFFF);

        renderFilterGrid(ctx, mouseX, mouseY);
        renderStatusAndHint(ctx);
        renderPlayerInventory(ctx, mouseX, mouseY);

        // Buttons
        super.render(ctx, mouseX, mouseY, delta);

        // Tooltips always on top
        renderTooltips(ctx, mouseX, mouseY);
    }

    private void renderFilterGrid(DrawContext ctx, int mouseX, int mouseY) {
        int fCols = filterCols();
        hoveredFilterSlot = -1;

        for (int i = 0; i < slotCount; i++) {
            int sx = filterOriginX + (i % fCols) * SLOT_SIZE;
            int sy = filterOriginY + (i / fCols) * SLOT_SIZE;

            boolean hov = mouseX >= sx && mouseX < sx + 16 && mouseY >= sy && mouseY < sy + 16;
            boolean sel = (i == selectedFilterSlot);
            if (hov) hoveredFilterSlot = i;

            ctx.fill(sx, sy, sx + 16, sy + 16,
                sel ? COL_SLOT_SEL : (hov ? COL_SLOT_HOV : COL_SLOT_IDLE));
            drawBorder(ctx, sx, sy, 16, 16,
                sel ? 0xFFFFCC00 : (hov ? 0xFFCCAA00 : 0x55AAAAAA));

            ItemStack s = filterSlots.get(i);
            if (!s.isEmpty()) {
                ctx.drawItem(s, sx, sy);
                ctx.drawStackOverlay(textRenderer, s, sx, sy);
            }
        }
    }

    private void renderStatusAndHint(DrawContext ctx) {
        int baseY = filterOriginY + filterRows() * SLOT_SIZE + SEC_GAP;

        boolean hasFilter = filterSlots.stream().anyMatch(s -> !s.isEmpty());
        ctx.drawCenteredTextWithShadow(textRenderer,
            Text.literal(hasFilter ? "Voiding filtered items only" : "Voiding ALL items (no filter set)")
                .formatted(Formatting.GRAY),
            this.width / 2, baseY, 0xAAAAAA);

        String hint = selectedFilterSlot >= 0
            ? "Click inventory item to assign to slot " + (selectedFilterSlot + 1)
            : "Left-click to select  \u2022  Right-click to clear";
        ctx.drawCenteredTextWithShadow(textRenderer,
            Text.literal(hint).formatted(Formatting.DARK_GRAY),
            this.width / 2, baseY + SEC_GAP + 9, 0x888888);
    }

    private void renderPlayerInventory(DrawContext ctx, int mouseX, int mouseY) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null) return;
        PlayerInventory inv = mc.player.getInventory();

        // Section label
        ctx.drawTextWithShadow(textRenderer,
            Text.literal("Your Inventory:").formatted(Formatting.GRAY),
            invOriginX, invOriginMainY - 9 - 4, 0x888888);

        hoveredInvSlot = -1;

        // Main inventory (Minecraft slots 9-35)
        for (int row = 0; row < 3; row++)
            for (int col = 0; col < 9; col++)
                drawInvSlot(ctx, mouseX, mouseY, inv,
                    9 + row * 9 + col,
                    invOriginX + col * INV_SLOT,
                    invOriginMainY + row * INV_SLOT,
                    row * 9 + col);

        // Hotbar (Minecraft slots 0-8)
        for (int col = 0; col < 9; col++)
            drawInvSlot(ctx, mouseX, mouseY, inv,
                col,
                invOriginX + col * INV_SLOT,
                invOriginHotbarY,
                27 + col);
    }

    private void drawInvSlot(DrawContext ctx, int mouseX, int mouseY,
                              PlayerInventory inv, int mcSlot,
                              int sx, int sy, int trackIdx) {
        boolean hov = mouseX >= sx && mouseX < sx + 16 && mouseY >= sy && mouseY < sy + 16;
        if (hov) hoveredInvSlot = trackIdx;

        ctx.fill(sx, sy, sx + 16, sy + 16, hov ? COL_INV_HOV : COL_INV_IDLE);
        drawBorder(ctx, sx, sy, 16, 16, hov ? 0xFFFFCC44 : 0x44888888);

        ItemStack s = inv.getStack(mcSlot);
        if (!s.isEmpty()) {
            ctx.drawItem(s, sx, sy);
            ctx.drawStackOverlay(textRenderer, s, sx, sy);
        }
    }

    private void renderTooltips(DrawContext ctx, int mouseX, int mouseY) {
        if (hoveredFilterSlot >= 0 && !filterSlots.get(hoveredFilterSlot).isEmpty()) {
            ctx.drawItemTooltip(textRenderer, filterSlots.get(hoveredFilterSlot), mouseX, mouseY);
            return;
        }
        if (hoveredInvSlot < 0) return;
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null) return;
        int mcSlot = hoveredInvSlot < 27 ? 9 + hoveredInvSlot : hoveredInvSlot - 27;
        ItemStack s = mc.player.getInventory().getStack(mcSlot);
        if (!s.isEmpty()) ctx.drawItemTooltip(textRenderer, s, mouseX, mouseY);
    }

    // ── Mouse input ───────────────────────────────────────────────────────
    @Override
    public boolean mouseClicked(Click click, boolean bl) {
        double mouseX = click.x(), mouseY = click.y();
        int button = click.buttonInfo().getKeycode();
        if (hoveredFilterSlot >= 0) {
            if (button == 1) {
                // Right-click → clear slot
                filterSlots.set(hoveredFilterSlot, ItemStack.EMPTY);
                if (selectedFilterSlot == hoveredFilterSlot) selectedFilterSlot = -1;
                syncFilter();
            } else if (button == 0) {
                // Left-click → select / deselect
                selectedFilterSlot = (selectedFilterSlot == hoveredFilterSlot)
                    ? -1 : hoveredFilterSlot;
            }
            return true;
        }

        if (hoveredInvSlot >= 0 && button == 0) {
            MinecraftClient mc = MinecraftClient.getInstance();
            if (mc.player != null) {
                int mcSlot = hoveredInvSlot < 27 ? 9 + hoveredInvSlot : hoveredInvSlot - 27;
                ItemStack picked = mc.player.getInventory().getStack(mcSlot);
                if (!picked.isEmpty()) {
                    if (selectedFilterSlot >= 0) {
                        // Dedup: don't allow the same item in two slots
                        boolean alreadyInFilter = false;
                        for (int j = 0; j < filterSlots.size(); j++) {
                            if (j != selectedFilterSlot && ItemStack.areItemsEqual(filterSlots.get(j), picked)) {
                                alreadyInFilter = true; break;
                            }
                        }
                        if (!alreadyInFilter) {
                            filterSlots.set(selectedFilterSlot, picked.copyWithCount(1));
                        }
                        selectedFilterSlot = -1;
                    } else {
                        // Fill first empty slot (skip if item already in filter)
                        boolean alreadyPresent = filterSlots.stream()
                            .anyMatch(f -> ItemStack.areItemsEqual(f, picked));
                        if (!alreadyPresent) {
                            for (int i = 0; i < filterSlots.size(); i++) {
                                if (filterSlots.get(i).isEmpty()) {
                                    filterSlots.set(i, picked.copyWithCount(1));
                                    break;
                                }
                            }
                        }
                    }
                    syncFilter();
                    return true;
                }
            }
        }

        return super.mouseClicked(click, bl);
    }

    // ── Helpers ───────────────────────────────────────────────────────────
    private void syncFilter() {
        settings = new VoidSettings(new ArrayList<>(filterSlots),
            settings.voidManualInsert(), settings.voidOnOverflow());
        sendUpdate();
    }

    private void sendUpdate() {
        ArcaneBackpacks.CHANNEL.sendToServer(new PacketVoidSettings(bagSlot, settings));
    }

    private void drawBorder(DrawContext ctx, int x, int y, int w, int h, int color) {
        ctx.fill(x,         y,         x + w,     y + 1,     color);
        ctx.fill(x,         y + h - 1, x + w,     y + h,     color);
        ctx.fill(x,         y,         x + 1,     y + h,     color);
        ctx.fill(x + w - 1, y,         x + w,     y + h,     color);
    }

    @Override
    public void close() {
        if (this.client != null) this.client.setScreen(parent);
    }

    @Override
    public boolean shouldPause() { return false; }

    @Override
    public void renderBackground(DrawContext ctx, int mx, int my, float delta) {
        // No blur — we draw our own background in render()
    }
}
