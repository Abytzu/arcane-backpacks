package com.abytzu.arcanebackpacks.upgrade;

import com.abytzu.arcanebackpacks.ArcaneBackpacks;
import com.abytzu.arcanebackpacks.tank.BackpackTank;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidConstants;
import net.minecraft.item.ItemStack;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import java.util.List;

/**
 * Tank Upgrade item — shows stored fluid/XP on Shift.
 * @author Abytzu
 */
public class TankUpgradeItem extends UpgradeItem {

    public TankUpgradeItem(Settings settings, String descKey) {
        super(settings, descKey);
    }

    @Override
    public boolean hasShiftContent(ItemStack stack) {
        if (ArcaneBackpacks.TANK_COMPONENT == null) return false;
        return !resolveTank(stack).isEmpty();
    }

    @Override
    public void addShiftTooltip(ItemStack stack, List<Text> tooltip) {
        if (ArcaneBackpacks.TANK_COMPONENT == null) return;

        BackpackTank tank = resolveTank(stack);

        long waterMb = (tank.waterDroplets() * 1000) / FluidConstants.BUCKET;
        long lavaMb  = (tank.lavaDroplets()  * 1000) / FluidConstants.BUCKET;
        int  xp      = tank.xpPoints();

        tooltip.add(Text.literal("Stored contents:").formatted(Formatting.DARK_AQUA));
        tooltip.add(fluidLine("Water", waterMb, Formatting.AQUA));
        tooltip.add(fluidLine("Lava",  lavaMb,  Formatting.GOLD));
        tooltip.add(xpLine(xp));
    }

    /**
     * Resolve tank data with correct priority:
     * 1. If the item itself has TANK_COMPONENT (standalone / just removed from backpack) — use it.
     * 2. Otherwise if a BackpackContainerScreen is open — read from the backpack
     *    (item is installed in a slot; its data lives on the backpack).
     */
    private static BackpackTank resolveTank(ItemStack stack) {
        // Priority 1: own component (set when upgrade is removed from backpack)
        BackpackTank own = stack.getOrDefault(ArcaneBackpacks.TANK_COMPONENT, BackpackTank.EMPTY);
        if (!own.isEmpty()) return own;

        // Priority 2: backpack screen is open → item is installed, data is on the backpack
        net.minecraft.client.MinecraftClient mc =
            net.minecraft.client.MinecraftClient.getInstance();
        if (mc != null && mc.currentScreen instanceof
                com.abytzu.arcanebackpacks.screen.BackpackContainerScreen bcs) {
            net.minecraft.item.ItemStack bp = bcs.getBackpackForTank();
            return bp.getOrDefault(ArcaneBackpacks.TANK_COMPONENT, BackpackTank.EMPTY);
        }

        return BackpackTank.EMPTY;
    }

    // ── rendering helpers ──────────────────────────────────────────────────

    private static Text fluidLine(String name, long mB, Formatting full) {
        Formatting color = mB > 0 ? full : Formatting.GRAY;
        return Text.literal(" \u25CF " + name + ": ")
                   .formatted(Formatting.GRAY)
                   .append(Text.literal(fmt(mB) + " mB").formatted(color));
    }

    private static Text xpLine(int xp) {
        Formatting color = xp > 0 ? Formatting.GREEN : Formatting.GRAY;
        return Text.literal(" \u25CF XP: ")
                   .formatted(Formatting.GRAY)
                   .append(Text.literal(fmt(xp) + " XP").formatted(color));
    }

    private static String fmt(long n) {
        if (n <= 0) return "0";
        if (n >= 1_000_000) {
            long m = n / 1_000_000, r = (n % 1_000_000) / 100_000;
            return r == 0 ? m + "M" : m + "." + r + "M";
        }
        if (n >= 1_000) {
            long k = n / 1_000, r = (n % 1_000) / 100;
            return r == 0 ? k + "k" : k + "." + r + "k";
        }
        return String.valueOf(n);
    }
}
