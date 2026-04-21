package com.abytzu.arcanebackpacks.tank;

import com.abytzu.arcanebackpacks.ArcaneBackpacks;
import com.abytzu.arcanebackpacks.BackpackItem;
import com.abytzu.arcanebackpacks.ArcaneBackpacksConfig;
import com.abytzu.arcanebackpacks.upgrade.BackpackUpgrades;
import com.abytzu.arcanebackpacks.upgrade.UpgradeRegistry;
import com.abytzu.arcanebackpacks.upgrade.UpgradeType;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidConstants;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.base.SingleVariantStorage;
import net.minecraft.fluid.Fluids;
import net.minecraft.item.ItemStack;

/**
 * Fluid storage backed by a placed backpack's TANK_COMPONENT, used for pipe support.
 * Exposes whichever fluid (water or lava) is currently loaded, or water if both empty.
 * Pipes can insert/extract water or lava independently via separate load/commit cycles.
 * @author Abytzu
 */
public class TankFluidStorage extends SingleVariantStorage<FluidVariant> {

    private final ItemStack backpackStack;
    /** Which fluid slot is currently exposed to the pipe: true=water, false=lava */
    private boolean exposingWater = true;

    public TankFluidStorage(ItemStack backpackStack) {
        this.backpackStack = backpackStack;
    }

    @Override
    protected FluidVariant getBlankVariant() { return FluidVariant.blank(); }

    @Override
    protected long getCapacity(FluidVariant variant) {
        if (!(backpackStack.getItem() instanceof BackpackItem bp)) return 0;
        BackpackUpgrades upgrades = UpgradeRegistry.getUpgrades(backpackStack);
        if (upgrades.tankTierMultiplier() == 0) return 0;
        // Only accept water or lava
        if (!variant.isOf(Fluids.WATER) && !variant.isOf(Fluids.LAVA)) return 0;
        int buckets = ArcaneBackpacksConfig.getTankBuckets(bp.type);
        return BackpackTank.getCapacity(buckets, upgrades.tankTierMultiplier());
    }

    @Override
    protected void onFinalCommit() {
        BackpackTank tank = backpackStack.getOrDefault(ArcaneBackpacks.TANK_COMPONENT, BackpackTank.EMPTY);
        BackpackTank updated;
        if (variant == null || variant.isBlank() || amount <= 0) {
            // Drain committed — zero out the exposed slot
            updated = exposingWater ? tank.withWater(0) : tank.withLava(0);
        } else if (variant.isOf(Fluids.WATER)) {
            updated = tank.withWater(amount);
        } else if (variant.isOf(Fluids.LAVA)) {
            updated = tank.withLava(amount);
        } else {
            return; // unsupported fluid, do nothing
        }

        if (updated.isEmpty()) backpackStack.remove(ArcaneBackpacks.TANK_COMPONENT);
        else backpackStack.set(ArcaneBackpacks.TANK_COMPONENT, updated);
    }

    /**
     * Load current state from the ItemStack component.
     * Exposes water if present, otherwise lava, otherwise empty water slot.
     * Call before exposing to pipes.
     */
    public void loadFromStack() {
        BackpackTank tank = backpackStack.getOrDefault(ArcaneBackpacks.TANK_COMPONENT, BackpackTank.EMPTY);
        if (tank.hasWater()) {
            this.variant      = FluidVariant.of(Fluids.WATER);
            this.amount       = tank.waterDroplets();
            this.exposingWater = true;
        } else if (tank.hasLava()) {
            this.variant      = FluidVariant.of(Fluids.LAVA);
            this.amount       = tank.lavaDroplets();
            this.exposingWater = false;
        } else {
            this.variant      = FluidVariant.blank();
            this.amount       = 0;
            this.exposingWater = true;
        }
    }
}
