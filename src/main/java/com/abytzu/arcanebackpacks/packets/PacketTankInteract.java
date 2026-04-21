package com.abytzu.arcanebackpacks.packets;

import com.abytzu.arcanebackpacks.ArcaneBackpacks;
import com.abytzu.arcanebackpacks.BackpackItem;
import com.abytzu.arcanebackpacks.ArcaneBackpacksConfig;
import com.abytzu.arcanebackpacks.block.BackpackBlockEntity;
import com.abytzu.arcanebackpacks.tank.BackpackTank;
import com.abytzu.arcanebackpacks.upgrade.BackpackUpgrades;
import com.abytzu.arcanebackpacks.upgrade.UpgradeRegistry;
import com.abytzu.arcanebackpacks.upgrade.UpgradeType;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidConstants;
import com.abytzu.arcanebackpacks.packets.PacketTankSync;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.fluid.Fluids;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;

/**
 * Client → Server: interact with a backpack tank bar.
 *
 * Modes:
 *   0 = fill water   (left-click water bar with water bucket)
 *   1 = drain water  (right-click water bar with empty bucket)
 *   2 = fill lava    (left-click lava bar with lava bucket)
 *   3 = drain lava   (right-click lava bar with empty bucket)
 *   4 = deposit all player XP  (left-click XP bar)
 *   5 = drain partial XP       (custom amount from XpWithdrawScreen)
 *   6 = drain all XP           (right-click XP bar)
 *   7 = clear all
 *   8 = deposit custom XP amount (from XpWithdrawScreen)
 *
 * @author Abytzu
 */
public class PacketTankInteract implements BasePacket {

    private int bagSlot;
    private BlockPos blockPos;
    private int mode;
    private int amount; // custom amount for mode 5 (partial XP drain), 0 = use default 100

    public PacketTankInteract() {}

    public PacketTankInteract(int bagSlot, BlockPos blockPos, int mode) {
        this.bagSlot  = bagSlot;
        this.blockPos = blockPos;
        this.mode     = mode;
        this.amount   = 0;
    }

    public PacketTankInteract(int bagSlot, BlockPos blockPos, int mode, int amount) {
        this.bagSlot  = bagSlot;
        this.blockPos = blockPos;
        this.mode     = mode;
        this.amount   = amount;
    }

    @Override
    public void write(PacketByteBuf buf) {
        buf.writeVarInt(bagSlot);
        buf.writeBoolean(blockPos != null);
        if (blockPos != null) buf.writeLong(blockPos.asLong());
        buf.writeVarInt(mode);
        buf.writeVarInt(amount);
    }

    @Override
    public void read(PacketByteBuf buf) {
        bagSlot  = buf.readVarInt();
        blockPos = buf.readBoolean() ? BlockPos.fromLong(buf.readLong()) : null;
        mode     = buf.readVarInt();
        amount   = buf.readVarInt();
    }

    @Override
    public void handle(PacketContext ctx) {
        PlayerEntity player = ctx.getSendingPlayer();
        if (player == null) return;

        ItemStack backpack;
        if (blockPos != null && player.getEntityWorld() instanceof ServerWorld sw) {
            if (!(sw.getBlockEntity(blockPos) instanceof BackpackBlockEntity bpe)) return;
            backpack = bpe.backpackStack;
        } else if (bagSlot >= 0 && bagSlot < player.getInventory().size()) {
            backpack = player.getInventory().getStack(bagSlot);
        } else {
            // bagSlot < 0: backpack may be in a trinket slot — search equipped trinkets
            backpack = ItemStack.EMPTY;
            try {
                var component = dev.emi.trinkets.api.TrinketsApi.getTrinketComponent(player);
                if (component.isPresent()) {
                    for (var pair : component.get().getAllEquipped()) {
                        if (pair.getRight().getItem() instanceof BackpackItem) {
                            backpack = pair.getRight();
                            break;
                        }
                    }
                }
            } catch (Exception ignored) {}
            if (backpack.isEmpty()) return;
        }

        if (!(backpack.getItem() instanceof BackpackItem bp)) return;
        BackpackUpgrades upgrades = UpgradeRegistry.getUpgrades(backpack);
        if (upgrades.tankTierMultiplier() == 0) return;

        int buckets   = ArcaneBackpacksConfig.getTankBuckets(bp.type);
        int tankMult  = upgrades.tankTierMultiplier();
        long fluidCap = BackpackTank.getCapacity(buckets, tankMult);
        int xpCap     = BackpackTank.getXpCapacity(buckets, tankMult);

        BackpackTank tank = backpack.getOrDefault(ArcaneBackpacks.TANK_COMPONENT, BackpackTank.EMPTY);

        tank = switch (mode) {
            case 0 -> fillWater(player, tank, fluidCap);
            case 1 -> drainWater(player, tank);
            case 2 -> fillLava(player, tank, fluidCap);
            case 3 -> drainLava(player, tank);
            case 4 -> addXpFromPlayer(player, tank, xpCap);
            case 5 -> drainXpPartial(player, tank, amount > 0 ? amount : 100);
            case 6 -> drainXpToPlayer(player, tank);
            case 7 -> BackpackTank.EMPTY;
            case 8 -> addXpFromPlayerCustom(player, tank, xpCap, amount);
            default -> tank;
        };

        if (tank.isEmpty()) backpack.remove(ArcaneBackpacks.TANK_COMPONENT);
        else backpack.set(ArcaneBackpacks.TANK_COMPONENT, tank);

        if (blockPos != null && player.getEntityWorld() instanceof ServerWorld sw2) {
            if (sw2.getBlockEntity(blockPos) instanceof BackpackBlockEntity bpe2) {
                bpe2.markDirty();
                // Send updated tank state to the client so bars refresh without reopening
                if (player instanceof net.minecraft.server.network.ServerPlayerEntity sp) {
                    BackpackTank syncTank = backpack.getOrDefault(ArcaneBackpacks.TANK_COMPONENT, BackpackTank.EMPTY);
                    ArcaneBackpacks.CHANNEL.sendToPlayer(sp, new PacketTankSync(syncTank));
                }
            }
        } else {
            player.getInventory().markDirty();
        }
    }

    // ── bucket helpers ────────────────────────────────────────────────────────

    private static void giveOrDrop(PlayerEntity player, ItemStack stack) {
        if (!player.getInventory().insertStack(stack)) player.dropItem(stack, false);
    }

    // ── fill / drain per fluid ────────────────────────────────────────────────

    /** Returns the item the player is "holding" for tank interaction:
     *  cursor stack first (if not a backpack), then off-hand, then nothing.
     *  We deliberately exclude main hand and inventory slots that hold a backpack
     *  to prevent accidentally consuming the backpack itself. */
    private static ItemStack getHeldItem(PlayerEntity player) {
        ItemStack cursor = player.currentScreenHandler.getCursorStack();
        if (!cursor.isEmpty() && !(cursor.getItem() instanceof com.abytzu.arcanebackpacks.BackpackItem))
            return cursor;
        // Check off-hand — never the main hand (that's where the backpack usually lives)
        ItemStack offhand = player.getOffHandStack();
        if (!offhand.isEmpty() && !(offhand.getItem() instanceof com.abytzu.arcanebackpacks.BackpackItem))
            return offhand;
        return ItemStack.EMPTY;
    }

    /** Whether the held item is a cursor stack (as opposed to a hotbar item). */
    private static boolean isOnCursor(PlayerEntity player, ItemStack held) {
        return held == player.currentScreenHandler.getCursorStack();
    }

    /** Replace one item of the held stack with the given replacement.
     *  Works for both cursor stacks and hotbar items. */
    private static void replaceOne(PlayerEntity player, ItemStack held, ItemStack replacement) {
        if (isOnCursor(player, held)) {
            if (held.getCount() == 1) {
                player.currentScreenHandler.setCursorStack(replacement);
            } else {
                held.decrement(1);
                giveOrDrop(player, replacement);
            }
        } else {
            // Must be main hand (hotbar slot)
            int sel = player.getInventory().selectedSlot;
            if (held.getCount() == 1) {
                player.getInventory().setStack(sel, replacement);
            } else {
                held.decrement(1);
                giveOrDrop(player, replacement);
            }
        }
    }

    private BackpackTank fillWater(PlayerEntity player, BackpackTank tank, long cap) {
        long space = cap - tank.waterDroplets();
        if (space <= 0) return tank;
        ItemStack held = getHeldItem(player);
        if (!held.isOf(Items.WATER_BUCKET)) return tank;
        if (space < FluidConstants.BUCKET) return tank;
        replaceOne(player, held, new ItemStack(Items.BUCKET));
        return tank.addWater(FluidConstants.BUCKET);
    }

    private BackpackTank drainWater(PlayerEntity player, BackpackTank tank) {
        if (!tank.hasWater()) return tank;
        if (tank.waterDroplets() < FluidConstants.BUCKET) return tank;
        ItemStack held = getHeldItem(player);
        if (!canAcceptBucket(player, held)) return tank;
        giveBucketResult(player, held, new ItemStack(Items.WATER_BUCKET));
        return tank.removeWater(FluidConstants.BUCKET);
    }

    private BackpackTank fillLava(PlayerEntity player, BackpackTank tank, long cap) {
        long space = cap - tank.lavaDroplets();
        if (space <= 0) return tank;
        ItemStack held = getHeldItem(player);
        if (!held.isOf(Items.LAVA_BUCKET)) return tank;
        if (space < FluidConstants.BUCKET) return tank;
        replaceOne(player, held, new ItemStack(Items.BUCKET));
        return tank.addLava(FluidConstants.BUCKET);
    }

    private BackpackTank drainLava(PlayerEntity player, BackpackTank tank) {
        if (!tank.hasLava()) return tank;
        if (tank.lavaDroplets() < FluidConstants.BUCKET) return tank;
        ItemStack held = getHeldItem(player);
        if (!canAcceptBucket(player, held)) return tank;
        giveBucketResult(player, held, new ItemStack(Items.LAVA_BUCKET));
        return tank.removeLava(FluidConstants.BUCKET);
    }

    /** Returns true if the player has an empty bucket available (cursor, off-hand, or inventory). */
    private static boolean canAcceptBucket(PlayerEntity player, ItemStack held) {
        if (!held.isEmpty() && held.isOf(Items.BUCKET)) return true;
        return player.getInventory().getSlotWithStack(new ItemStack(Items.BUCKET)) != -1;
    }

    /** Give a filled bucket to the player: replaces empty bucket in cursor/off-hand/inventory,
     *  or drops if none available. */
    private static void giveBucketResult(PlayerEntity player, ItemStack held, ItemStack filled) {
        if (!held.isEmpty() && held.isOf(Items.BUCKET)) {
            replaceOne(player, held, filled);
        } else {
            // Find and consume empty bucket from inventory, give filled one
            int slot = player.getInventory().getSlotWithStack(new ItemStack(Items.BUCKET));
            if (slot != -1) {
                ItemStack invStack = player.getInventory().getStack(slot);
                if (invStack.getCount() == 1) {
                    player.getInventory().setStack(slot, filled);
                } else {
                    invStack.decrement(1);
                    giveOrDrop(player, filled);
                }
            }
        }
    }

    private BackpackTank addXpFromPlayerCustom(PlayerEntity player, BackpackTank tank,
                                               int cap, int amount) {
        if (amount <= 0) return tank;
        int space = cap - tank.xpPoints();
        int give = Math.min(Math.min(amount, player.totalExperience), space);
        if (give <= 0) return tank;
        player.addExperience(-give);
        return tank.addXp(give);
    }

    private BackpackTank addXpFromPlayer(PlayerEntity player, BackpackTank tank, int cap) {
        int give = Math.min(player.totalExperience, cap - tank.xpPoints());
        if (give <= 0) return tank;
        player.addExperience(-give);
        return tank.addXp(give);
    }

    private BackpackTank drainXpToPlayer(PlayerEntity player, BackpackTank tank) {
        if (!tank.hasXp()) return tank;
        player.addExperience(tank.xpPoints());
        return tank.withXp(0);
    }

    /** Drain up to {@code amount} XP from the tank to the player. */
    private BackpackTank drainXpPartial(PlayerEntity player, BackpackTank tank, int amount) {
        if (!tank.hasXp()) return tank;
        int take = Math.min(amount, tank.xpPoints());
        if (take <= 0) return tank;
        player.addExperience(take);
        return tank.removeXp(take);
    }
}
