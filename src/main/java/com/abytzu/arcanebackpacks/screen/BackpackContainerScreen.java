package com.abytzu.arcanebackpacks.screen;

import com.abytzu.arcanebackpacks.ArcaneBackpacksClient;
import com.abytzu.arcanebackpacks.ArcaneBackpacks;
import com.abytzu.arcanebackpacks.BackpackItem;
import com.abytzu.arcanebackpacks.BackpackType;
import com.abytzu.arcanebackpacks.ArcaneBackpacksConfig;
import com.abytzu.arcanebackpacks.client.PreviewCache;
import com.abytzu.arcanebackpacks.client.BackpackTooltipComponent;
import com.abytzu.arcanebackpacks.client.BackpackTooltipData;
import com.abytzu.arcanebackpacks.packets.PacketTankInteract;
import com.abytzu.arcanebackpacks.tank.BackpackTank;
import com.abytzu.arcanebackpacks.upgrade.UpgradeType;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidConstants;


import com.abytzu.arcanebackpacks.upgrade.UpgradeRegistry;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.client.input.KeyInput;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Hand;
import net.minecraft.util.Identifier;

import java.util.ArrayList;
import java.util.List;

/**
 * @author Abytzu
 */
public class BackpackContainerScreen extends HandledScreen<BackpackContainer> {

    private static final Identifier CHEST_TEXTURE =
        Identifier.ofVanilla("textures/gui/container/generic_54.png");

    private int titleScreenX, titleScreenY, titleW;
    // Sidebar screen coords (computed in init)
    private int sidebarScreenX, sidebarScreenY, sidebarTankY;
    /** Set every render frame — true when mouse is over the filter/void button. */
    private boolean filterBtnHovered = false;
    private boolean voidBtnHovered   = false;


    /** Gets the backpack ItemStack for tank panel rendering/clicking.
     *  Handles inventory slot, placed block, and trinket slot. */
    public net.minecraft.item.ItemStack getBackpackForTank() {
        if (this.handler.blockPos != null) {
            // For placed blocks: read from the world block entity (kept in sync via toUpdatePacket)
            // This reflects tank changes immediately without needing to reopen
            net.minecraft.util.math.BlockPos bp = this.handler.blockPos;
            if (this.client.world != null) {
                net.minecraft.block.entity.BlockEntity be = this.client.world.getBlockEntity(bp);
                if (be instanceof com.abytzu.arcanebackpacks.block.BackpackBlockEntity bpe) {
                    return bpe.backpackStack.isEmpty() ? net.minecraft.item.ItemStack.EMPTY : bpe.backpackStack;
                }
            }
            return this.handler.sourceStack != null ? this.handler.sourceStack : net.minecraft.item.ItemStack.EMPTY;
        }
        int slot = this.handler.bagSlot;
        if (slot >= 0 && slot < this.client.player.getInventory().size()) {
            return this.client.player.getInventory().getStack(slot);
        }
        // bagSlot < 0: check trinkets
        try {
            var opt = dev.emi.trinkets.api.TrinketsApi.getTrinketComponent(this.client.player);
            if (opt.isPresent()) {
                for (var pair : opt.get().getAllEquipped()) {
                    if (pair.getRight().getItem() instanceof com.abytzu.arcanebackpacks.BackpackItem) {
                        return pair.getRight();
                    }
                }
            }
        } catch (Exception ignored) {}
        return net.minecraft.item.ItemStack.EMPTY;
    }

    /** Called by PacketTankSync to update the sourceStack's tank component client-side. */
    public void applyTankSync(com.abytzu.arcanebackpacks.tank.BackpackTank tank) {
        net.minecraft.item.ItemStack src = this.handler.sourceStack;
        if (src != null && !src.isEmpty() && com.abytzu.arcanebackpacks.ArcaneBackpacks.TANK_COMPONENT != null) {
            if (tank == null || tank.isEmpty()) {
                src.remove(com.abytzu.arcanebackpacks.ArcaneBackpacks.TANK_COMPONENT);
            } else {
                src.set(com.abytzu.arcanebackpacks.ArcaneBackpacks.TANK_COMPONENT, tank);
            }
        }
    }

    public BackpackContainerScreen(BackpackContainer container, PlayerInventory inv, Text title) {
        super(container, inv, container.bagName);
        this.backgroundHeight = 114 + container.type.getRows() * 18;
        this.playerInventoryTitleY = this.backgroundHeight - 94;
    }

    @Override
    protected void init() {
        super.init();
        // Populate preview cache immediately on open
        BackpackContainer c = this.handler;
        if (c != null && c.inventory != null) {
            java.util.List<net.minecraft.item.ItemStack> snap = new java.util.ArrayList<>();
            for (int i = 0; i < c.inventory.size(); i++) snap.add(c.inventory.getStack(i).copy());
            PreviewCache.put(c.inventory.getInventoryIndex(), snap);
        }
        int bgX = (this.width  - this.backgroundWidth)  / 2;
        int bgY = (this.height - this.backgroundHeight) / 2;

        titleW       = this.textRenderer.getWidth(this.handler.bagName);
        titleScreenX = bgX + 8;
        titleScreenY = bgY + 6;

        // Sidebar left of panel — container slot coords are (-26, 8) and (-26, 30)
        // Screen coords = bgX + containerX, bgY + containerY
        sidebarScreenX = bgX - 26;
        sidebarScreenY = bgY + 8;
        sidebarTankY = sidebarScreenY + 4; // top of tank panel (LEFT of upgrade panel)
        // sidebarTankX: further left of the upgrade panel

    }

    // ── Rendering ──────────────────────────────────────────────────────────

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        this.renderBackground(ctx, mouseX, mouseY, delta);
        super.render(ctx, mouseX, mouseY, delta);
        // Draw formatted counts AFTER all 3D item rendering — clean 2D GL state
        renderFormattedCounts(ctx);
        renderSidebarOverlay(ctx, mouseX, mouseY);
        renderTankPanel(ctx, mouseX, mouseY);
        renderTitleOverlay(ctx, mouseX, mouseY);
        this.drawMouseoverTooltip(ctx, mouseX, mouseY);
    }


    private void renderFormattedCounts(net.minecraft.client.gui.DrawContext ctx) {
        boolean shift = com.abytzu.arcanebackpacks.ArcaneBackpacksClient.SHIFT_HELD;
        int bpSlots = this.handler.type.getSlots();
        for (int i = 0; i < bpSlots && i < this.handler.slots.size(); i++) {
            net.minecraft.screen.slot.Slot slot = this.handler.slots.get(i);
            net.minecraft.item.ItemStack stack = slot.getStack();
            int count = stack.getCount();
            if (stack.isEmpty() || count <= 999) continue;
            String label = shift ? String.valueOf(count) : fmtCount(count);
            int sx = this.x + slot.x, sy = this.y + slot.y;
            int tw = this.textRenderer.getWidth(label);
            ctx.drawText(this.textRenderer, label, sx + 16 - tw + 1, sy + 10, 0xFF000000, false);
            ctx.drawText(this.textRenderer, label, sx + 16 - tw,     sy + 9,  0xFFFFFFFF, false);
        }
    }

    @Override
    protected void drawSlot(net.minecraft.client.gui.DrawContext ctx,
                            net.minecraft.screen.slot.Slot slot, int mouseX, int mouseY) {
        net.minecraft.item.ItemStack stack = slot.getStack();
        int realCount = stack.getCount();
        if (realCount > 999) stack.setCount(1); // suppress default count
        super.drawSlot(ctx, slot, mouseX, mouseY);
        if (realCount > 999) stack.setCount(realCount); // restore immediately
    }

    private static String fmtCount(int n) {
        if (n >= 1_000_000) return (n / 1_000_000) + "M";
        return (n / 1_000) + "k";
    }

    /** Draws upgrade slot labels and hover tooltips. */
    private void renderSidebarOverlay(DrawContext ctx, int mouseX, int mouseY) {
        if (UpgradeRegistry.UPGRADES_COMPONENT == null) return;

        // Sidebar buttons — each only visible when its upgrade is installed
        boolean hasFilter = hasFilterUpgrade();
        boolean hasVoidBtn = hasVoidUpgrade();

        // Filter button: at -32 alone, or -56 when void button also present
        if (hasFilter) {
            int fbX = sidebarScreenX - 3;
            int fbY = hasVoidBtn ? sidebarScreenY - 56 : sidebarScreenY - 32;
            int fbW = 24, fbH = 20;
            boolean fbHov = mouseX >= fbX && mouseX < fbX + fbW && mouseY >= fbY && mouseY < fbY + fbH;
            this.filterBtnHovered = fbHov;
            ctx.fill(fbX, fbY, fbX+fbW, fbY+fbH, 0xFF2C2C2C);
            ctx.fill(fbX, fbY, fbX+fbW, fbY+1,   fbHov ? 0xFF88AAFF : 0xFF888888);
            ctx.fill(fbX, fbY, fbX+1,   fbY+fbH, fbHov ? 0xFF88AAFF : 0xFF888888);
            ctx.fill(fbX, fbY+fbH-1, fbX+fbW, fbY+fbH, 0xFF444444);
            ctx.fill(fbX+fbW-1, fbY, fbX+fbW, fbY+fbH, 0xFF444444);
            boolean isAdv = hasFilterUpgradeAdvanced();
            net.minecraft.item.ItemStack filterIcon = isAdv
                ? new net.minecraft.item.ItemStack(UpgradeRegistry.FILTER_UPGRADE_ADVANCED)
                : new net.minecraft.item.ItemStack(UpgradeRegistry.FILTER_UPGRADE);
            ctx.drawItem(filterIcon, fbX + 4, fbY + 2);
            if (fbHov) ctx.drawTooltip(textRenderer,
                Text.literal("Configure Item Filter").formatted(Formatting.AQUA), mouseX, mouseY);
        }

        if (hasVoidBtn) {
            int vbX = sidebarScreenX - 3;
            int vbY = sidebarScreenY - 32; // always at -32
            int vbW = 24;
            int vbH = 20;
            boolean vbHov = mouseX >= vbX && mouseX < vbX + vbW
                         && mouseY >= vbY && mouseY < vbY + vbH;
            this.voidBtnHovered = vbHov;
            // Button background
            ctx.fill(vbX,       vbY,       vbX+vbW, vbY+vbH, 0xFF2C2C2C);
            ctx.fill(vbX,       vbY,       vbX+vbW, vbY+1,   vbHov ? 0xFFDD88FF : 0xFF888888);
            ctx.fill(vbX,       vbY,       vbX+1,   vbY+vbH, vbHov ? 0xFFDD88FF : 0xFF888888);
            ctx.fill(vbX,       vbY+vbH-1, vbX+vbW, vbY+vbH, 0xFF444444);
            ctx.fill(vbX+vbW-1, vbY,       vbX+vbW, vbY+vbH, 0xFF444444);
            // Draw the void upgrade item as the icon (centered in button)
            boolean isAdvanced = false;
            for (int si = 0; si < this.handler.upgradeSlotCount; si++) {
                if (this.handler.upgradeSlotStart + si >= this.handler.slots.size()) continue;
                net.minecraft.item.ItemStack us = this.handler.slots.get(this.handler.upgradeSlotStart + si).getStack();
                if (us.getItem() == UpgradeRegistry.VOID_UPGRADE_ADVANCED) { isAdvanced = true; break; }
            }
            net.minecraft.item.ItemStack iconStack = isAdvanced
                ? new net.minecraft.item.ItemStack(UpgradeRegistry.VOID_UPGRADE_ADVANCED)
                : new net.minecraft.item.ItemStack(UpgradeRegistry.VOID_UPGRADE);
            ctx.drawItem(iconStack, vbX + 4, vbY + 2);
            if (vbHov) {
                ctx.drawTooltip(textRenderer,
                    Text.literal("Configure Void Filter").formatted(Formatting.LIGHT_PURPLE),
                    mouseX, mouseY);
            }
        } // end hasVoidBtn

        int slotCount = this.handler.upgradeSlotCount;
        for (int i = 0; i < slotCount; i++) {
            int sy = sidebarScreenY + i * 22;

            // Void upgrade slot — show configure button (gear icon area)
            if (this.handler.upgradeSlotStart + i < this.handler.slots.size()) {
                net.minecraft.item.ItemStack upgradeStack =
                    this.handler.slots.get(this.handler.upgradeSlotStart + i).getStack();
                com.abytzu.arcanebackpacks.upgrade.BackpackUpgrades up =
                    UpgradeRegistry.getUpgrades(getBackpackItemStack());
                boolean hasVoid = up.has(com.abytzu.arcanebackpacks.upgrade.UpgradeType.VOID_UPGRADE)
                    || up.has(com.abytzu.arcanebackpacks.upgrade.UpgradeType.VOID_UPGRADE_ADVANCED);
                if (hasVoid && !upgradeStack.isEmpty()
                        && (upgradeStack.getItem() == UpgradeRegistry.VOID_UPGRADE
                            || upgradeStack.getItem() == UpgradeRegistry.VOID_UPGRADE_ADVANCED)) {
                    // (Void Filter button is now at the top of the GUI)
                }
            }

            // Only show tooltip for empty slots
            boolean slotEmpty = (this.handler.upgradeSlotStart + i >= this.handler.slots.size())
                || this.handler.slots.get(this.handler.upgradeSlotStart + i).getStack().isEmpty();
            if (slotEmpty && mouseX >= sidebarScreenX && mouseX < sidebarScreenX + 18
                    && mouseY >= sy && mouseY < sy + 18) {
                List<Text> lines = new ArrayList<>();
                lines.add(Text.literal("Upgrade Slot " + (i + 1)).formatted(Formatting.YELLOW));
                lines.add(Text.literal("Accepts any upgrade:").formatted(Formatting.GRAY));
                lines.add(Text.literal("• Stack: Starter/T1/T2/T3/T4/Omega (stackable)").formatted(Formatting.DARK_GRAY));
                lines.add(Text.literal("• Refill  • Tank I/II/III").formatted(Formatting.DARK_GRAY));
                lines.add(Text.literal("• Magnet  • Void / Advanced Void").formatted(Formatting.DARK_GRAY));
                lines.add(Text.literal("• Filter  • Advanced Filter").formatted(Formatting.DARK_GRAY));
                lines.add(Text.literal("Multiple stack upgrades allowed per backpack.").formatted(Formatting.DARK_GRAY));
                ctx.drawTooltip(this.textRenderer, lines, mouseX, mouseY);
            }
        }
    }

    /** Returns the backpack ItemStack this screen is for. */
    private net.minecraft.item.ItemStack getBackpackItemStack() {
        if (this.handler.bagSlot >= 0 && this.client != null && this.client.player != null)
            return this.client.player.getInventory().getStack(this.handler.bagSlot);
        return net.minecraft.item.ItemStack.EMPTY;
    }

    private void renderTitleOverlay(DrawContext ctx, int mouseX, int mouseY) {
        boolean hover = isHoveringTitle(mouseX, mouseY);
        ctx.drawText(this.textRenderer, this.handler.bagName,
            titleScreenX, titleScreenY, hover ? 0xFFFFFF : 0x404040, false);
        if (hover) {
            ctx.fill(titleScreenX, titleScreenY+9, titleScreenX+titleW, titleScreenY+10, 0xFFAAAAAA);
            ctx.drawTooltip(this.textRenderer,
                Text.translatable("arcanebackpacks.screen.click_to_rename").formatted(Formatting.GRAY),
                mouseX, mouseY);
        }
        if (UpgradeRegistry.UPGRADES_COMPONENT != null) {
            ItemStack bp = getBackpackForTank();
            if (!bp.isEmpty() && !UpgradeRegistry.getUpgrades(bp).upgrades().isEmpty())
                ctx.drawText(this.textRenderer, Text.literal(" ✦").formatted(Formatting.GOLD),
                    titleScreenX + titleW, titleScreenY, 0xFFFFFF, false);
        }
    }

    @Override
    protected void drawBackground(DrawContext ctx, float delta, int mouseX, int mouseY) {
        int rows = this.handler.type.getRows();
        int x = (this.width  - this.backgroundWidth)  / 2;
        int y = (this.height - this.backgroundHeight) / 2;

        // Main chest panel
        ctx.drawTexture(RenderPipelines.GUI_TEXTURED, CHEST_TEXTURE, x, y, 0, 0, backgroundWidth, 17, 256, 256);
        for (int row = 0; row < rows; row++)
            ctx.drawTexture(RenderPipelines.GUI_TEXTURED, CHEST_TEXTURE, x, y+17+row*18, 0, 17, backgroundWidth, 18, 256, 256);
        ctx.drawTexture(RenderPipelines.GUI_TEXTURED, CHEST_TEXTURE, x, y+rows*18+17, 0, 126, backgroundWidth, 96, 256, 256);

        // Sidebar panel background
        int panelX = sidebarScreenX - 4;
        int slotCountForPanel = this.handler.upgradeSlotCount;
        // Align panel top with chest panel top (bgY), bottom just below last slot
        int panelY = y;  // y == bgY
        int panelW = 26;
        int panelH = (sidebarScreenY - y) + slotCountForPanel * 22 + 6;
        ctx.fill(panelX,       panelY,       panelX + panelW, panelY + panelH, 0xFF2C2C2C);
        ctx.fill(panelX,       panelY,       panelX + panelW, panelY + 1,      0xFF888888); // top
        ctx.fill(panelX,       panelY + panelH - 1, panelX + panelW, panelY + panelH, 0xFF444444); // bot
        ctx.fill(panelX,       panelY,       panelX + 1, panelY + panelH,      0xFF888888); // left
        ctx.fill(panelX + panelW - 1, panelY, panelX + panelW, panelY + panelH, 0xFF444444); // right

        // Slot backgrounds (always visible, not just on hover)
        // Tank panel bg: LEFT of upgrade sidebar
        ItemStack bpForTank = getBackpackForTank();
        boolean hasTankUpgrade = !bpForTank.isEmpty()
            && com.abytzu.arcanebackpacks.upgrade.UpgradeRegistry.getUpgrades(bpForTank)
               .has(com.abytzu.arcanebackpacks.upgrade.UpgradeType.TANK_UPGRADE);
        if (hasTankUpgrade) {
            // Old single-bar panel removed — replaced by 3-bar panel in renderTankPanel()
        }

        for (int i = 0; i < slotCountForPanel; i++) {
            int sx = sidebarScreenX;
            int sy = sidebarScreenY + i * 22;
            // Slot inset (dark with bevel like vanilla slot)
            ctx.fill(sx,    sy,    sx+18, sy+18, 0xFF373737);
            ctx.fill(sx,    sy,    sx+18, sy+1,  0xFF555555); // top highlight
            ctx.fill(sx,    sy,    sx+1,  sy+18, 0xFF555555); // left highlight
            ctx.fill(sx+1,  sy+17, sx+18, sy+18, 0xFF888888); // bot shadow
            ctx.fill(sx+17, sy+1,  sx+18, sy+18, 0xFF888888); // right shadow
            ctx.fill(sx+1,  sy+1,  sx+17, sy+17, 0xFF141414); // inner dark
        }
    }

    // ── Input ──────────────────────────────────────────────────────────────

    /**
     * Any click to the left of the background is in our sidebar — not outside bounds.
     */
    @Override
    public boolean isClickOutsideBounds(double mx, double my, int bgX, int bgY) {
        // If either button is currently hovered, never treat as outside bounds
        if (filterBtnHovered || voidBtnHovered) return false;
        // Also cover the whole sidebar area to the left
        if (mx < bgX && mx > bgX - 80) return false;
        return super.isClickOutsideBounds(mx, my, bgX, bgY);
    }

    @Override
    public boolean mouseClicked(Click click, boolean bl) {
        if (click.buttonInfo().getKeycode() == 0 && isHoveringTitle((int)click.x(), (int)click.y())) {
            // Convert handler.bagName (the displayed name Text) back to &-codes for editing
            // This works for both held AND placed backpacks since bagName comes from the stack
            String currentRawName = getRawColorCodedName(this.handler.bagName);
            ArcaneBackpacksClient.openBackpackRenameScreen(this.handler.bagSlot, currentRawName,
                this.handler.type, this.handler.blockPos);
            return true;
        }
        // Sidebar buttons — filter and void, each independent
        int imx = (int) click.x(), imy = (int) click.y();
        if (click.buttonInfo().getKeycode() == 0) {
            // Filter button — visible regardless of void upgrade
            if (hasFilterUpgrade()) {
                // Primary: hover state from last render frame
                // Fallback: direct coordinate check using same formula as render
                boolean hasVoid = hasVoidUpgrade();
                int fbX = sidebarScreenX - 3;
                int fbY = hasVoid ? sidebarScreenY - 56 : sidebarScreenY - 32;
                if (filterBtnHovered || (imx >= fbX - 2 && imx < fbX + 26 && imy >= fbY - 2 && imy < fbY + 22)) {
                    openFilterScreen();
                    return true;
                }
            }
        }
        if (hasVoidUpgrade() && click.buttonInfo().getKeycode() == 0) {
            if (voidBtnHovered) {
                openVoidFilterScreen();
                return true;
            }
        }

        // Tank panel interaction — 3 bars: water (left), lava (middle), XP (right)
        if (ArcaneBackpacks.TANK_COMPONENT != null) {
            int slot = this.handler.bagSlot;
            ItemStack bp2 = getBackpackForTank();
            if (!bp2.isEmpty()
                    && com.abytzu.arcanebackpacks.upgrade.UpgradeRegistry.getUpgrades(bp2)
                       .tankTierMultiplier() > 0) {
                int slotH = Math.max(40, this.handler.upgradeSlotCount * 22);
                int barW = 10;
                int barGap = 3;
                int totalBarsW = barW * 3 + barGap * 2;
                int barsX = sidebarScreenX - totalBarsW - 8;
                int barsY = sidebarTankY;

                int btn = click.buttonInfo().getKeycode();
                // Water bar
                if (imx >= barsX && imx < barsX + barW && imy >= barsY && imy < barsY + slotH) {
                    int mode = (btn == 0) ? 0 : 1;
                    ArcaneBackpacks.CHANNEL.sendToServer(new PacketTankInteract(slot, this.handler.blockPos, mode));
                    return true;
                }
                // Lava bar
                int lavaX = barsX + barW + barGap;
                if (imx >= lavaX && imx < lavaX + barW && imy >= barsY && imy < barsY + slotH) {
                    int mode = (btn == 0) ? 2 : 3;
                    ArcaneBackpacks.CHANNEL.sendToServer(new PacketTankInteract(slot, this.handler.blockPos, mode));
                    return true;
                }
                // XP bar — LClick=add XP, MClick=custom amount, RClick=drain 100 XP
                int xpX = barsX + (barW + barGap) * 2;
                if (imx >= xpX && imx < xpX + barW && imy >= barsY && imy < barsY + slotH) {
                    if (btn == 2) {
                        // Middle click — open custom amount screen
                        BackpackTank currentTank = bp2.getOrDefault(
                            ArcaneBackpacks.TANK_COMPONENT, BackpackTank.EMPTY);
                        int playerXp = this.client.player.totalExperience;
                        this.client.setScreen(new com.abytzu.arcanebackpacks.screen.XpWithdrawScreen(
                            this, slot, this.handler.blockPos,
                            currentTank.xpPoints(), playerXp));
                        return true;
                    }
                    int mode = (btn == 0) ? 4 : 6; // left=deposit all, right=drain all
                    ArcaneBackpacks.CHANNEL.sendToServer(new PacketTankInteract(slot, this.handler.blockPos, mode));
                    return true;
                }
            }
        }

        return super.mouseClicked(click, bl);
    }

    @Override
    public boolean keyPressed(KeyInput input) {
        if (ArcaneBackpacksClient.OPEN_BAG_KEY != null && ArcaneBackpacksClient.OPEN_BAG_KEY.matchesKey(input)) {
            this.client.player.closeHandledScreen();
            return true;
        }
        return super.keyPressed(input);
    }

    private void renderTankPanel(DrawContext ctx, int mouseX, int mouseY) {
        if (ArcaneBackpacks.TANK_COMPONENT == null) return;

        ItemStack bp = getBackpackForTank();
        if (bp.isEmpty() || !(bp.getItem() instanceof BackpackItem bpItem)) return;
        if (com.abytzu.arcanebackpacks.upgrade.UpgradeRegistry.getUpgrades(bp)
                .tankTierMultiplier() == 0) return;

        BackpackTank tank = bp.getOrDefault(ArcaneBackpacks.TANK_COMPONENT, BackpackTank.EMPTY);

        int buckets   = ArcaneBackpacksConfig.getTankBuckets(bpItem.type);
        int tankMult  = com.abytzu.arcanebackpacks.upgrade.UpgradeRegistry.getUpgrades(bp).tankTierMultiplier();
        long fluidCap = BackpackTank.getCapacity(buckets, tankMult);
        int xpCap     = BackpackTank.getXpCapacity(buckets, tankMult);

        int slotH = Math.max(40, this.handler.upgradeSlotCount * 22);
        int barW  = 10;
        int barGap = 3;
        int totalBarsW = barW * 3 + barGap * 2;
        int barsX = sidebarScreenX - totalBarsW - 8;
        int barsY = sidebarTankY;

        // ── Water bar ──
        renderBar(ctx, barsX, barsY, barW, slotH,
            tank.waterDroplets(), fluidCap, 0xFF2255DD, "Water");

        // ── Lava bar ──
        renderBar(ctx, barsX + barW + barGap, barsY, barW, slotH,
            tank.lavaDroplets(), fluidCap, 0xFFDD5500, "Lava");

        // ── XP bar ──
        renderBar(ctx, barsX + (barW + barGap) * 2, barsY, barW, slotH,
            tank.xpPoints(), xpCap, 0xFF55DD00, "XP");

        // ── Labels above bars ──
        int labelY = barsY - 9;
        ctx.drawText(this.textRenderer, "W", barsX + 2, labelY, 0xFF6699FF, true);
        ctx.drawText(this.textRenderer, "L", barsX + barW + barGap + 2, labelY, 0xFFFF8833, true);
        ctx.drawText(this.textRenderer, "X", barsX + (barW + barGap) * 2 + 2, labelY, 0xFF88FF33, true);

        // ── Tooltips ──
        if (mouseX >= barsX && mouseX < barsX + totalBarsW && mouseY >= barsY && mouseY < barsY + slotH) {
            List<Text> lines = new ArrayList<>();
            if (mouseX < barsX + barW) {
                // Water
                long mbAmt  = (tank.waterDroplets() * 1000) / FluidConstants.BUCKET;
                long mbCap  = (fluidCap * 1000) / FluidConstants.BUCKET;
                lines.add(Text.literal("Water").formatted(Formatting.AQUA));
                lines.add(Text.literal(mbAmt + " mB / " + mbCap + " mB").formatted(Formatting.GRAY));
                lines.add(Text.literal("Left-click with Water Bucket to fill").formatted(Formatting.DARK_GRAY));
                lines.add(Text.literal("Right-click with Empty Bucket to drain").formatted(Formatting.DARK_GRAY));
            } else if (mouseX < barsX + (barW + barGap) * 2) {
                // Lava
                long mbAmt  = (tank.lavaDroplets() * 1000) / FluidConstants.BUCKET;
                long mbCap  = (fluidCap * 1000) / FluidConstants.BUCKET;
                lines.add(Text.literal("Lava").formatted(Formatting.GOLD));
                lines.add(Text.literal(mbAmt + " mB / " + mbCap + " mB").formatted(Formatting.GRAY));
                lines.add(Text.literal("Left-click with Lava Bucket to fill").formatted(Formatting.DARK_GRAY));
                lines.add(Text.literal("Right-click with Empty Bucket to drain").formatted(Formatting.DARK_GRAY));
            } else {
                // XP
                lines.add(Text.literal("Experience").formatted(Formatting.GREEN));
                lines.add(Text.literal(tank.xpPoints() + " XP / " + xpCap + " XP").formatted(Formatting.GRAY));
                lines.add(Text.literal("Left-click to deposit XP").formatted(Formatting.DARK_GRAY));
                lines.add(Text.literal("Right-click to withdraw all XP").formatted(Formatting.DARK_GRAY));
                lines.add(Text.literal("Middle-click to deposit/withdraw custom amount").formatted(Formatting.DARK_GRAY));
            }
            ctx.drawTooltip(this.textRenderer, lines, mouseX, mouseY);
        }
    }

    /** Draws a single vertical fill bar with a dark background and border. */
    private static void renderBar(DrawContext ctx, int x, int y, int w, int h,
                                  long amount, long cap, int fillColor, String label) {
        // Background
        ctx.fill(x, y, x + w, y + h, 0xFF111111);
        // Fill
        if (cap > 0 && amount > 0) {
            int fillH = (int)(h * amount / cap);
            fillH = Math.max(1, Math.min(fillH, h - 2));
            ctx.fill(x + 1, y + h - fillH - 1, x + w - 1, y + h - 1, fillColor);
        }
        // Border
        ctx.fill(x,     y,     x + w, y + 1,     0xFF888888);
        ctx.fill(x,     y + h - 1, x + w, y + h, 0xFF444444);
        ctx.fill(x,     y,     x + 1, y + h,     0xFF888888);
        ctx.fill(x + w - 1, y, x + w, y + h,     0xFF444444);
    }


    private boolean isHoveringTitle(int mx, int my) {
        return mx >= titleScreenX && mx <= titleScreenX + titleW
            && my >= titleScreenY && my <= titleScreenY + 9;
    }

    /**
     * Convert a Text (possibly with color formatting) back to an &-code editable string.
     * Uses visit(StyledVisitor) which correctly handles all Text content types
     * (LiteralText, TranslatableText, etc.) including after TextCodecs roundtrip.
     */
    static String getRawColorCodedName(net.minecraft.text.Text nameText) {
        if (nameText == null) return "";
        StringBuilder sb = new StringBuilder();
        nameText.visit((style, str) -> {
            if (str == null || str.isEmpty()) return java.util.Optional.empty();
            if (style.getColor() != null) {
                net.minecraft.util.Formatting f =
                    net.minecraft.util.Formatting.byName(style.getColor().getName());
                if (f != null) sb.append('&').append(f.getCode());
            }
            if (Boolean.TRUE.equals(style.isBold()))          sb.append("&l");
            if (Boolean.TRUE.equals(style.isItalic()))         sb.append("&o");
            if (Boolean.TRUE.equals(style.isUnderlined()))     sb.append("&n");
            if (Boolean.TRUE.equals(style.isStrikethrough()))  sb.append("&m");
            if (Boolean.TRUE.equals(style.isObfuscated()))     sb.append("&k");
            sb.append(str);
            return java.util.Optional.empty();
        }, net.minecraft.text.Style.EMPTY);
        return sb.toString();
    }
    @Override
    public void removed() {
        super.removed();
        // Populate preview cache so tooltip works without reopening
        BackpackContainer c = this.handler;
        if (c != null && c.inventory != null) {
            java.util.List<net.minecraft.item.ItemStack> snap = new java.util.ArrayList<>();
            for (int i = 0; i < c.inventory.size(); i++) {
                snap.add(c.inventory.getStack(i).copy());
            }
            PreviewCache.put(c.inventory.getInventoryIndex(), snap);
        }
    }


    @Override
    protected void drawMouseoverTooltip(DrawContext ctx, int x, int y) {
        net.minecraft.screen.slot.Slot slot = this.focusedSlot;
        if (slot != null && !slot.getStack().isEmpty()
                && slot.getStack().getItem() instanceof com.abytzu.arcanebackpacks.BackpackItem bp) {

            ArcaneBackpacksConfig cfg = ArcaneBackpacksConfig.get();
            boolean show = cfg.previewEnabled && (cfg.previewAlwaysOn || isShiftHeld());

            if (show) {
                Integer invId = slot.getStack().get(com.abytzu.arcanebackpacks.BackpackItem.INVENTORY_ID);
                java.util.List<net.minecraft.item.ItemStack> preview = invId != null ? PreviewCache.get(invId) : null;
                if (preview == null) preview = java.util.Collections.emptyList();

                // Get the standard tooltip lines as Text
                java.util.List<net.minecraft.text.Text> lines = slot.getStack().getTooltip(
                    net.minecraft.item.Item.TooltipContext.create(this.client != null ? this.client.world : null),
                    this.client != null ? this.client.player : null,
                    net.minecraft.item.tooltip.TooltipType.Default.BASIC);

                // Wrap our grid as TooltipData and pass via Optional
                com.abytzu.arcanebackpacks.client.BackpackTooltipData data =
                    new com.abytzu.arcanebackpacks.client.BackpackTooltipData(
                        preview, bp.getType().getColumns(), bp.getType());
                ctx.drawTooltip(this.textRenderer, lines, java.util.Optional.of(data), x, y);
                return;
            }
        }
        super.drawMouseoverTooltip(ctx, x, y);
    }

    private static boolean isShiftHeld() {
        long win = net.minecraft.client.MinecraftClient.getInstance().getWindow().getHandle();
        return org.lwjgl.glfw.GLFW.glfwGetKey(win, org.lwjgl.glfw.GLFW.GLFW_KEY_LEFT_SHIFT)  == org.lwjgl.glfw.GLFW.GLFW_PRESS
            || org.lwjgl.glfw.GLFW.glfwGetKey(win, org.lwjgl.glfw.GLFW.GLFW_KEY_RIGHT_SHIFT) == org.lwjgl.glfw.GLFW.GLFW_PRESS;
    }


    /** True when a Void or Advanced Void upgrade is in any upgrade slot (reads from handler — always synced). */
    private boolean hasFilterUpgrade() {
        for (int i = 0; i < this.handler.upgradeSlotCount; i++) {
            if (this.handler.upgradeSlotStart + i >= this.handler.slots.size()) continue;
            net.minecraft.item.ItemStack us =
                this.handler.slots.get(this.handler.upgradeSlotStart + i).getStack();
            if (us.getItem() == UpgradeRegistry.FILTER_UPGRADE
                    || us.getItem() == UpgradeRegistry.FILTER_UPGRADE_ADVANCED)
                return true;
        }
        return false;
    }

    private boolean hasFilterUpgradeAdvanced() {
        for (int i = 0; i < this.handler.upgradeSlotCount; i++) {
            if (this.handler.upgradeSlotStart + i >= this.handler.slots.size()) continue;
            if (this.handler.slots.get(this.handler.upgradeSlotStart + i).getStack()
                    .getItem() == UpgradeRegistry.FILTER_UPGRADE_ADVANCED) return true;
        }
        return false;
    }

    private boolean hasVoidUpgrade() {
        for (int i = 0; i < this.handler.upgradeSlotCount; i++) {
            if (this.handler.upgradeSlotStart + i >= this.handler.slots.size()) continue;
            net.minecraft.item.ItemStack us =
                this.handler.slots.get(this.handler.upgradeSlotStart + i).getStack();
            if (us.getItem() == UpgradeRegistry.VOID_UPGRADE
                    || us.getItem() == UpgradeRegistry.VOID_UPGRADE_ADVANCED)
                return true;
        }
        return false;
    }

    /** Opens the VoidFilterScreen for the current backpack. */
    private void openFilterScreen() {
        if (this.client == null) return;
        boolean advanced = hasFilterUpgradeAdvanced(); // scan slots directly — no stale component
        int slots = advanced
            ? com.abytzu.arcanebackpacks.upgrade.FilterSettings.ADVANCED_SLOTS
            : com.abytzu.arcanebackpacks.upgrade.FilterSettings.BASIC_SLOTS;
        // Prefer cached settings (client-side) over backpack item lookup
        // because server sync may not have arrived yet when screen is reopened
        com.abytzu.arcanebackpacks.upgrade.FilterSettings current =
            com.abytzu.arcanebackpacks.screen.FilterScreen.lastSaved != null
            ? com.abytzu.arcanebackpacks.screen.FilterScreen.lastSaved
            : getBackpackItemStack().getOrDefault(
                com.abytzu.arcanebackpacks.BackpackItem.FILTER_SETTINGS,
                advanced ? com.abytzu.arcanebackpacks.upgrade.FilterSettings.EMPTY_ADVANCED
                         : com.abytzu.arcanebackpacks.upgrade.FilterSettings.EMPTY_BASIC);
        this.client.setScreen(new com.abytzu.arcanebackpacks.screen.FilterScreen(
            getBackpackItemStack(), this.handler.bagSlot, slots, current));
    }

    private void openVoidFilterScreen() {
        net.minecraft.item.ItemStack bp = getBackpackItemStack();
        com.abytzu.arcanebackpacks.upgrade.BackpackUpgrades upg = UpgradeRegistry.getUpgrades(bp);
        boolean advanced = upg.has(UpgradeType.VOID_UPGRADE_ADVANCED);
        com.abytzu.arcanebackpacks.upgrade.VoidSettings vs = bp.get(BackpackItem.VOID_SETTINGS);
        if (vs == null) vs = advanced
            ? com.abytzu.arcanebackpacks.upgrade.VoidSettings.EMPTY_ADVANCED
            : com.abytzu.arcanebackpacks.upgrade.VoidSettings.EMPTY_BASIC;
        int slots = advanced
            ? com.abytzu.arcanebackpacks.upgrade.VoidSettings.ADVANCED_SLOTS
            : com.abytzu.arcanebackpacks.upgrade.VoidSettings.BASIC_SLOTS;
        this.client.setScreen(new VoidFilterScreen(this, bp, this.handler.bagSlot, vs, slots));
    }

}