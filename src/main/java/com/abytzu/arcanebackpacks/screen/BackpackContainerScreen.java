package com.abytzu.arcanebackpacks.screen;

import com.abytzu.arcanebackpacks.ArcaneBackpacksClient;
import com.abytzu.arcanebackpacks.ArcaneBackpacks;
import com.abytzu.arcanebackpacks.BackpackItem;
import com.abytzu.arcanebackpacks.BackpackType;
import com.abytzu.arcanebackpacks.ArcaneBackpacksConfig;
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


    /** Gets the backpack ItemStack for tank panel rendering/clicking.
     *  Handles inventory slot, placed block, and trinket slot. */
    private net.minecraft.item.ItemStack getBackpackForTank() {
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
        renderSidebarOverlay(ctx, mouseX, mouseY);
        renderTankPanel(ctx, mouseX, mouseY);
        renderTitleOverlay(ctx, mouseX, mouseY);
        this.drawMouseoverTooltip(ctx, mouseX, mouseY);
    }

    /** Draws upgrade slot labels and hover tooltips. */
    private void renderSidebarOverlay(DrawContext ctx, int mouseX, int mouseY) {
        if (UpgradeRegistry.UPGRADES_COMPONENT == null) return;

        int slotCount = this.handler.upgradeSlotCount;
        for (int i = 0; i < slotCount; i++) {
            int sy = sidebarScreenY + i * 22;

            // Small slot number label above each slot
            ctx.drawText(this.textRenderer,
                Text.literal(String.valueOf(i + 1)).formatted(Formatting.DARK_GRAY),
                sidebarScreenX + 6, sy - 8, 0x888888, false);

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
                lines.add(Text.literal("Multiple stack upgrades allowed per backpack.").formatted(Formatting.DARK_GRAY));
                ctx.drawTooltip(this.textRenderer, lines, mouseX, mouseY);
            }
        }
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
        int panelY = sidebarScreenY - 12;
        int panelW = 26;
        int slotCountForPanel = this.handler.upgradeSlotCount;
        int panelH = slotCountForPanel * 22 + 14;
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
     * Override click-outside check so sidebar slot clicks aren't treated as "drop item".
     * HandledScreen calls isClickOutsideBounds(mouseX, mouseY, bgX, bgY) and if true,
     * drops the held item. We return false when the click is within the sidebar.
     */
    @Override
    public boolean isClickOutsideBounds(double mx, double my, int bgX, int bgY) {
        // If click is within our sidebar area, it's NOT outside bounds
        // Sidebar: upgrade slots + 3-bar tank panel further left
        int totalBarsW = 10 * 3 + 3 * 2; // barW*3 + barGap*2
        boolean inSidebar = mx >= sidebarScreenX - totalBarsW - 8 && mx < sidebarScreenX + 22
                         && my >= sidebarScreenY - 12 && my < sidebarScreenY + this.handler.upgradeSlotCount * 22 + 14;
        if (inSidebar) return false;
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
        // Tank panel interaction — 3 bars: water (left), lava (middle), XP (right)
        int imx = (int) click.x(), imy = (int) click.y();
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
                int barsX = sidebarScreenX - totalBarsW - 4;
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
        int barsX = sidebarScreenX - totalBarsW - 4;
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
}