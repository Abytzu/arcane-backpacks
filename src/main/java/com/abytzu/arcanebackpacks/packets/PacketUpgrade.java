package com.abytzu.arcanebackpacks.packets;

import com.abytzu.arcanebackpacks.BackpackItem;
import com.abytzu.arcanebackpacks.upgrade.BackpackUpgrades;
import com.abytzu.arcanebackpacks.upgrade.UpgradeRegistry;
import com.abytzu.arcanebackpacks.upgrade.UpgradeType;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.util.Hand;

/**
 * Client → Server: install or remove an upgrade on the currently open backpack.
 * Uses bagSlot (inventory index) to find the backpack, or -1 for Trinkets slot.
 * @author Abytzu
 */
public class PacketUpgrade implements BasePacket {

    private int bagSlot;       // inventory slot index, -1 or -2 = use main hand selected slot
    private int upgradeOrdinal;
    private boolean install;

    public PacketUpgrade() {}

    public PacketUpgrade(int bagSlot, UpgradeType type, boolean install) {
        this.bagSlot        = bagSlot;
        this.upgradeOrdinal = type.ordinal();
        this.install        = install;
    }

    @Override
    public void write(PacketByteBuf buf) {
        buf.writeVarInt(bagSlot);
        buf.writeVarInt(upgradeOrdinal);
        buf.writeBoolean(install);
    }

    @Override
    public void read(PacketByteBuf buf) {
        bagSlot        = buf.readVarInt();
        upgradeOrdinal = buf.readVarInt();
        install        = buf.readBoolean();
    }

    @Override
    public void handle(PacketContext ctx) {
        PlayerEntity player = ctx.getSendingPlayer();
        if (player == null) return;

        UpgradeType[] vals = UpgradeType.values();
        if (upgradeOrdinal < 0 || upgradeOrdinal >= vals.length) return;
        UpgradeType type = vals[upgradeOrdinal];

        // Find the backpack ItemStack by slot
        ItemStack stack;
        if (bagSlot >= 0 && bagSlot < player.getInventory().size()) {
            stack = player.getInventory().getStack(bagSlot);
        } else {
            // Fallback: use selected hand
            stack = player.getStackInHand(Hand.MAIN_HAND);
        }

        if (stack.isEmpty() || !(stack.getItem() instanceof BackpackItem)) return;

        BackpackUpgrades upgrades = UpgradeRegistry.getUpgrades(stack);

        if (install) {
            if (!UpgradeRegistry.canInstall(stack, type)) return;
            UpgradeRegistry.consumeUpgradeItem(player, type);
            UpgradeRegistry.setUpgrades(stack, upgrades.with(type));
        } else {
            if (!upgrades.has(type)) return;
            UpgradeRegistry.returnUpgradeItem(player, type);
            UpgradeRegistry.setUpgrades(stack, upgrades.without(type));
        }

        // Mark inventory dirty so changes sync to client
        player.getInventory().markDirty();
    }
}
