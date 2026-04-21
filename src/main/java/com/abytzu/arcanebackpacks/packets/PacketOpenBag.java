package com.abytzu.arcanebackpacks.packets;

import com.abytzu.arcanebackpacks.ArcaneBackpacksCommon;
import com.abytzu.arcanebackpacks.compat.ArcaneBackpacksTrinketsIntegration;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import com.abytzu.arcanebackpacks.BackpackItem;

/**
 * @author Abytzu
 */
public class PacketOpenBag implements BasePacket {

    public PacketOpenBag() {}

    @Override public void write(PacketByteBuf buffer) {}
    @Override public void read(PacketByteBuf buffer) {}

    @Override
    public void handle(PacketContext context) {
        PlayerEntity player = context.getSendingPlayer();
        if (player != null) {
            PlayerInventory inventory = player.getInventory();
            if (!FabricLoader.getInstance().isModLoaded("trinkets")
                    || !ArcaneBackpacksTrinketsIntegration.openBackpack(player)) {
                for (int i = 0; i < inventory.size(); i++) {
                    ItemStack stack = inventory.getStack(i);
                    if (stack.getItem() instanceof BackpackItem)
                        ArcaneBackpacksCommon.openBackpackInventory(stack, player, i);
                }
            }
        }
    }
}
