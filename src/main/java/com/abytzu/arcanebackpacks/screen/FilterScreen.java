package com.abytzu.arcanebackpacks.screen;

import com.abytzu.arcanebackpacks.ArcaneBackpacks;
import com.abytzu.arcanebackpacks.packets.PacketFilterSettings;
import com.abytzu.arcanebackpacks.upgrade.FilterSettings;
import com.abytzu.arcanebackpacks.upgrade.FilterSettings.FilterMode;
import com.abytzu.arcanebackpacks.upgrade.FilterSettings.FilterScope;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Item Filter configuration screen — mirrors VoidFilterScreen structure exactly.
 * @author Abytzu
 */
public class FilterScreen extends Screen {

    // ── Layout constants — SAME as VoidFilterScreen ───────────────────────
    private static final int SLOT_SIZE = 16;   // matches VoidFilterScreen
    private static final int INV_SLOT  = 16;   // matches VoidFilterScreen
    private static final int PAD       = 6;
    private static final int SEC_GAP   = 8;

    private static final int COL_BORDER    = 0xFF4488FF;
    private static final int COL_BG        = 0xDD101020;
    private static final int COL_SLOT_IDLE = 0x33FFFFFF;
    private static final int COL_SLOT_HOV  = 0x55FFFFFF;
    private static final int COL_SLOT_SEL  = 0x88FFCC00;
    private static final int COL_INV_IDLE  = 0x44FFFFFF;
    private static final int COL_INV_HOV   = 0x66FFCC44;

    // ── Static client-side cache (survives screen close/reopen) ──────────
    public static FilterSettings lastSaved = null;

    // ── State ─────────────────────────────────────────────────────────────
    private final ItemStack backpackStack;
    private final int bagSlot;
    private final int slotCount;
    private FilterSettings settings;
    private final List<ItemStack> filterSlots;
    private int selectedFilterSlot = -1;

    // ── Hover (updated every render frame) ───────────────────────────────
    private int hoveredFilterSlot = -1;
    private int hoveredInvSlot    = -1;

    // ── Layout (set in init) ──────────────────────────────────────────────
    private int bgX, bgY, bgW, bgH;
    private int filterOriginX, filterOriginY;
    private int invOriginX, invOriginMainY, invOriginHotbarY;

    public FilterScreen(ItemStack backpackStack, int bagSlot,
                        int slotCount, FilterSettings initial) {
        super(Text.literal("Item Filter"));
        this.backpackStack = backpackStack;
        this.bagSlot       = bagSlot;
        this.slotCount     = slotCount;
        this.settings      = initial;
        this.filterSlots   = new ArrayList<>(initial.filterSlots());
        while (this.filterSlots.size() < slotCount) this.filterSlots.add(ItemStack.EMPTY);
    }

    private int filterCols() { return Math.min(slotCount, 9); }
    private int filterRows() { return (int) Math.ceil((double) slotCount / filterCols()); }

    @Override
    protected void init() {
        int fGridW   = filterCols() * SLOT_SIZE;
        int fGridH   = filterRows() * SLOT_SIZE;
        int invW     = 9 * INV_SLOT;
        int contentW = Math.max(fGridW, invW);
        int invH     = 3 * INV_SLOT + SEC_GAP / 2 + INV_SLOT;

        int totalContentH = 10 + SEC_GAP + fGridH + SEC_GAP + 9
                          + SEC_GAP + 9 + 4 + invH + SEC_GAP + 20;

        bgW = contentW + PAD * 2;
        bgH = totalContentH + PAD * 2;
        bgX = (this.width  - bgW) / 2;
        bgY = (this.height - bgH) / 2;

        filterOriginX = bgX + PAD + (contentW - fGridW) / 2;
        filterOriginY = bgY + PAD + 10 + SEC_GAP;

        invOriginX       = bgX + PAD + (contentW - invW) / 2;
        int invTop       = filterOriginY + fGridH + SEC_GAP + 9 + SEC_GAP + 9 + 4;
        invOriginMainY   = invTop;
        invOriginHotbarY = invTop + 3 * INV_SLOT + SEC_GAP / 2;

        int btnY    = invOriginHotbarY + INV_SLOT + SEC_GAP;
        int cx      = bgX + PAD;
        int btnUnit = (contentW - 4) / 3;

        clearChildren();

        addDrawableChild(ButtonWidget.builder(getModeLabel(),
            btn -> {
                settings = settings.withMode(settings.mode() == FilterMode.WHITELIST
                    ? FilterMode.BLACKLIST : FilterMode.WHITELIST);
                btn.setMessage(getModeLabel());
                syncSettings();
            }
        ).dimensions(cx, btnY, btnUnit, 20).build());

        addDrawableChild(ButtonWidget.builder(getScopeLabel(),
            btn -> {
                settings = settings.withScope(settings.scope() == FilterScope.MAGNET_ONLY
                    ? FilterScope.ALL : FilterScope.MAGNET_ONLY);
                btn.setMessage(getScopeLabel());
                syncSettings();
            }
        ).dimensions(cx + btnUnit + 2, btnY, btnUnit, 20).build());

        addDrawableChild(ButtonWidget.builder(Text.literal("Clear All"),
            btn -> {
                for (int i = 0; i < filterSlots.size(); i++) filterSlots.set(i, ItemStack.EMPTY);
                selectedFilterSlot = -1;
                syncSettings();
            }
        ).dimensions(cx + (btnUnit + 2) * 2, btnY, btnUnit, 20).build());
    }

    private Text getModeLabel() {
        boolean wl = settings.mode() == FilterMode.WHITELIST;
        return Text.literal(wl ? "Whitelist" : "Blacklist")
            .formatted(wl ? Formatting.GREEN : Formatting.RED);
    }

    private Text getScopeLabel() {
        return Text.literal(settings.scope() == FilterScope.MAGNET_ONLY ? "Magnet" : "All")
            .formatted(Formatting.AQUA);
    }

    // ── Rendering ─────────────────────────────────────────────────────────
    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        renderBackground(ctx, mouseX, mouseY, delta);

        ctx.fill(bgX, bgY, bgX + bgW, bgY + bgH, COL_BG);
        drawBorder(ctx, bgX, bgY, bgW, bgH, COL_BORDER);

        ctx.drawText(textRenderer,
            Text.literal("Item Filter").formatted(Formatting.AQUA),
            bgX + PAD, bgY + PAD, 0xFFFFFFFF, true);

        // Filter grid
        hoveredFilterSlot = -1;
        int cols = filterCols(), rows = filterRows();
        for (int i = 0; i < slotCount; i++) {
            int col = i % cols, row = i / cols;
            int sx = filterOriginX + col * SLOT_SIZE;
            int sy = filterOriginY + row * SLOT_SIZE;
            boolean hov = mouseX >= sx && mouseX < sx + SLOT_SIZE && mouseY >= sy && mouseY < sy + SLOT_SIZE;
            boolean sel = selectedFilterSlot == i;
            if (hov) hoveredFilterSlot = i;
            ctx.fill(sx, sy, sx + SLOT_SIZE, sy + SLOT_SIZE,
                sel ? COL_SLOT_SEL : hov ? COL_SLOT_HOV : COL_SLOT_IDLE);
            drawBorder(ctx, sx, sy, SLOT_SIZE, SLOT_SIZE, hov ? 0xFFFFCC44 : 0x44888888);
            if (!filterSlots.get(i).isEmpty())
                ctx.drawItem(filterSlots.get(i), sx, sy);
        }

        // Hint
        int hintY = filterOriginY + rows * SLOT_SIZE + SEC_GAP;
        String line1 = hoveredFilterSlot >= 0
            ? "L-click: select  R-click: clear"
            : selectedFilterSlot >= 0
                ? "Slot " + (selectedFilterSlot + 1) + " selected - click an item"
                : "Click an item to add it to filter";
        ctx.drawText(textRenderer, Text.literal(line1).formatted(Formatting.GRAY),
            bgX + PAD, hintY, 0xFFAAAAAA, false);

        // Inventory label
        ctx.drawText(textRenderer, Text.literal("Inventory").formatted(Formatting.GRAY),
            invOriginX, invOriginMainY - 10, 0xFFAAAAAA, false);

        // Player inventory
        hoveredInvSlot = -1;
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player != null) {
            PlayerInventory inv = mc.player.getInventory();
            for (int row = 0; row < 3; row++)
                for (int col = 0; col < 9; col++)
                    drawInvSlot(ctx, mouseX, mouseY, inv,
                        9 + row * 9 + col,
                        invOriginX + col * INV_SLOT,
                        invOriginMainY + row * INV_SLOT,
                        row * 9 + col);
            for (int col = 0; col < 9; col++)
                drawInvSlot(ctx, mouseX, mouseY, inv,
                    col,
                    invOriginX + col * INV_SLOT,
                    invOriginHotbarY,
                    27 + col);
        }

        super.render(ctx, mouseX, mouseY, delta);

        // Tooltips
        if (hoveredFilterSlot >= 0 && !filterSlots.get(hoveredFilterSlot).isEmpty())
            ctx.drawItemTooltip(textRenderer, filterSlots.get(hoveredFilterSlot), mouseX, mouseY);
        else if (hoveredInvSlot >= 0 && mc != null && mc.player != null) {
            int ms = hoveredInvSlot < 27 ? 9 + hoveredInvSlot : hoveredInvSlot - 27;
            ItemStack s = mc.player.getInventory().getStack(ms);
            if (!s.isEmpty()) ctx.drawItemTooltip(textRenderer, s, mouseX, mouseY);
        }
    }

    private void drawInvSlot(DrawContext ctx, int mouseX, int mouseY,
                              PlayerInventory inv, int mcSlot,
                              int sx, int sy, int trackIdx) {
        boolean hov = mouseX >= sx && mouseX < sx + INV_SLOT && mouseY >= sy && mouseY < sy + INV_SLOT;
        if (hov) hoveredInvSlot = trackIdx;
        ctx.fill(sx, sy, sx + INV_SLOT, sy + INV_SLOT, hov ? COL_INV_HOV : COL_INV_IDLE);
        drawBorder(ctx, sx, sy, INV_SLOT, INV_SLOT, hov ? 0xFFFFCC44 : 0x44888888);
        ItemStack s = inv.getStack(mcSlot);
        if (!s.isEmpty()) {
            ctx.drawItem(s, sx, sy);
            ctx.drawStackOverlay(textRenderer, s, sx, sy);
        }
    }

    // ── Mouse input ───────────────────────────────────────────────────────
    @Override
    public boolean mouseClicked(Click click, boolean bl) {
        double mouseX = click.x(), mouseY = click.y();
        int button = click.buttonInfo().getKeycode();

        if (hoveredFilterSlot >= 0) {
            if (button == 1) {
                filterSlots.set(hoveredFilterSlot, ItemStack.EMPTY);
                if (selectedFilterSlot == hoveredFilterSlot) selectedFilterSlot = -1;
                syncSettings();
            } else if (button == 0) {
                selectedFilterSlot = (selectedFilterSlot == hoveredFilterSlot) ? -1 : hoveredFilterSlot;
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
                        boolean dup = false;
                        for (int j = 0; j < filterSlots.size(); j++)
                            if (j != selectedFilterSlot && ItemStack.areItemsEqual(filterSlots.get(j), picked)) { dup = true; break; }
                        if (!dup) filterSlots.set(selectedFilterSlot, picked.copyWithCount(1));
                        selectedFilterSlot = -1;
                    } else {
                        boolean present = filterSlots.stream().anyMatch(f -> ItemStack.areItemsEqual(f, picked));
                        if (!present)
                            for (int i = 0; i < filterSlots.size(); i++)
                                if (filterSlots.get(i).isEmpty()) { filterSlots.set(i, picked.copyWithCount(1)); break; }
                    }
                    syncSettings();
                    return true;
                }
            }
        }

        return super.mouseClicked(click, bl);
    }

    private void syncSettings() {
        settings = new FilterSettings(
            Collections.unmodifiableList(new ArrayList<>(filterSlots)),
            settings.mode(), settings.scope());
        lastSaved = settings;  // cache client-side so screen shows saved state on reopen
        ArcaneBackpacks.CHANNEL.sendToServer(new PacketFilterSettings(bagSlot, settings));
    }

    private static void drawBorder(DrawContext ctx, int x, int y, int w, int h, int color) {
        ctx.fill(x, y, x + w, y + 1, color);
        ctx.fill(x, y + h - 1, x + w, y + h, color);
        ctx.fill(x, y, x + 1, y + h, color);
        ctx.fill(x + w - 1, y, x + w, y + h, color);
    }

    @Override public void renderBackground(DrawContext ctx, int mx, int my, float delta) {}
    @Override public boolean shouldPause() { return false; }
    @Override public boolean shouldCloseOnEsc() { return true; }
}
