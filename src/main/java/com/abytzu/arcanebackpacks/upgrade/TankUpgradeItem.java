package com.abytzu.arcanebackpacks.upgrade;

import com.abytzu.arcanebackpacks.ArcaneBackpacks;
import com.abytzu.arcanebackpacks.tank.BackpackTank;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidConstants;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.tooltip.TooltipType;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import java.util.List;

/**
 * Tank Upgrade item — always shows stored fluid/XP contents in the tooltip.
 * @author Abytzu
 */
public class TankUpgradeItem extends UpgradeItem {

    public TankUpgradeItem(Settings settings, String descKey) {
        super(settings, descKey);
    }

    @Override
    public void appendTooltip(ItemStack stack, Item.TooltipContext ctx,
                               List<Text> tooltip, TooltipType type) {
        super.appendTooltip(stack, ctx, tooltip, type);
        if (ArcaneBackpacks.TANK_COMPONENT == null) return;

        BackpackTank tank = stack.getOrDefault(ArcaneBackpacks.TANK_COMPONENT, BackpackTank.EMPTY);

        long waterMb = (tank.waterDroplets() * 1000) / FluidConstants.BUCKET;
        long lavaMb  = (tank.lavaDroplets()  * 1000) / FluidConstants.BUCKET;
        int  xp      = tank.xpPoints();

        tooltip.add(Text.literal("Stored contents:").formatted(Formatting.DARK_AQUA));
        tooltip.add(fluidLine("Water", waterMb, Formatting.AQUA));
        tooltip.add(fluidLine("Lava",  lavaMb,  Formatting.GOLD));
        tooltip.add(xpLine(xp));
    }

    private static Text fluidLine(String name, long mB, Formatting full) {
        Formatting color = mB > 0 ? full : Formatting.GRAY;
        return Text.literal(" ● " + name + ": ")
                   .formatted(Formatting.GRAY)
                   .append(Text.literal(fmt(mB) + " mB").formatted(color));
    }

    private static Text xpLine(int xp) {
        Formatting color = xp > 0 ? Formatting.GREEN : Formatting.GRAY;
        return Text.literal(" ● XP: ")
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
