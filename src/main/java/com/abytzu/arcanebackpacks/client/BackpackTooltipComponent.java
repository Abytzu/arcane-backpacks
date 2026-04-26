package com.abytzu.arcanebackpacks.client;

import com.abytzu.arcanebackpacks.ArcaneBackpacksConfig;
import com.abytzu.arcanebackpacks.BackpackType;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.tooltip.TooltipComponent;
import net.minecraft.item.ItemStack;

import java.util.*;

/**
 * Renders a grid of items in the backpack tooltip.
 * @author Abytzu
 */
public class BackpackTooltipComponent implements TooltipComponent {

    private static final int SLOT = 18;
    private static final int PAD  = 2;
    private static final int TOP_MARGIN = 2; // gap between text lines and grid

    private final List<ItemStack> items;
    private final int cols;
    private final int rows;
    private final int bgColor;

    public BackpackTooltipComponent(BackpackTooltipData data) {
        ArcaneBackpacksConfig cfg = ArcaneBackpacksConfig.get();
        List<ItemStack> source = data.items();

        if (cfg.previewCompact) {
            List<ItemStack> merged = new ArrayList<>();
            for (ItemStack s : source) {
                if (s.isEmpty()) continue;
                boolean found = false;
                for (ItemStack m : merged) {
                    if (ItemStack.areItemsAndComponentsEqual(m, s)) {
                        m.increment(Math.min(s.getCount(), Integer.MAX_VALUE - m.getCount()));
                        found = true; break;
                    }
                }
                if (!found) merged.add(s.copy());
            }
            source = merged;
        } else {
            source = new ArrayList<>(source);
            int last = source.size() - 1;
            while (last >= 0 && source.get(last).isEmpty()) last--;
            source = last < 0 ? List.of() : source.subList(0, last + 1);
        }

        this.items  = source;
        int maxCols = Math.max(1, Math.min(cfg.previewMaxRowSize, data.columns()));
        this.cols   = source.isEmpty() ? 1 : Math.min(maxCols, source.size());
        this.rows   = source.isEmpty() ? 0 : (int) Math.ceil((double) source.size() / cols);
        this.bgColor = tierColor(data.tier());
    }

    @Override public int getHeight(TextRenderer tr) {
        return rows == 0 ? 0 : TOP_MARGIN + rows * SLOT + PAD * 2 + 2;
    }

    @Override public int getWidth(TextRenderer tr) {
        return cols == 0 ? 0 : cols * SLOT + PAD * 2;
    }

    @Override
    public void drawItems(TextRenderer tr, int x, int y, int width, int height, DrawContext ctx) {
        if (rows == 0) return;
        int w = getWidth(tr);
        int gy = y + TOP_MARGIN; // grid starts after the margin
        int gh = rows * SLOT + PAD * 2 + 2;

        ctx.fill(x, gy, x + w, gy + gh, bgColor);
        ctx.fill(x,       gy,        x + w,     gy + 1,      0xAAFFFFFF);
        ctx.fill(x,       gy + gh-1, x + w,     gy + gh,     0xAAFFFFFF);
        ctx.fill(x,       gy,        x + 1,     gy + gh,     0xAAFFFFFF);
        ctx.fill(x + w-1, gy,        x + w,     gy + gh,     0xAAFFFFFF);

        for (int i = 0; i < items.size(); i++) {
            ItemStack s = items.get(i);
            if (s == null || s.isEmpty()) continue;
            int ix = x + PAD + (i % cols) * SLOT + 1;
            int iy = gy + PAD + (i / cols) * SLOT + 1;
            int count = s.getCount();
            ctx.drawItem(s, ix, iy);
            if (count != 1) {
                // Use a clean copy to avoid rendering durability/cooldown overlays
                net.minecraft.item.ItemStack overlay = new net.minecraft.item.ItemStack(
                    s.getItem(), count);
                ctx.drawStackOverlay(tr, overlay, ix, iy);
            }
        }
    }

    private static int tierColor(BackpackType tier) {
        if (tier == null) return 0xDD101020;
        return switch (tier) {
            case BASIC    -> 0xDD1A1008;
            case IRON     -> 0xDD141418;
            case COPPER   -> 0xDD1A1008;
            case GOLD     -> 0xDD1A1800;
            case SILVER   -> 0xDD141418;
            case DIAMOND  -> 0xDD00141A;
            case OBSIDIAN -> 0xDD100018;
        };
    }
}
