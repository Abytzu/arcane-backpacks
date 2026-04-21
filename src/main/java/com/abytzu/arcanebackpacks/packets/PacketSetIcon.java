package com.abytzu.arcanebackpacks.packets;

import net.minecraft.network.PacketByteBuf;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.registry.DynamicRegistryManager;
import net.minecraft.util.Hand;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import com.abytzu.arcanebackpacks.BackpackItem;

/**
 * @author Abytzu
 */
public class PacketSetIcon implements BasePacket {

    private Hand hand;
    private ItemStack icon;

    public PacketSetIcon(Hand hand, ItemStack icon) {
        this.hand = hand;
        this.icon = sanitizeIcon(icon);
    }

    public PacketSetIcon() {}

    private static ItemStack sanitizeIcon(ItemStack icon) {
        return icon.isEmpty() ? ItemStack.EMPTY : new ItemStack(icon.getItem());
    }

    @Override
    public void write(PacketByteBuf buffer) {
        buffer.writeBoolean(this.hand == Hand.MAIN_HAND);
        ItemStack.OPTIONAL_PACKET_CODEC.encode(
            new RegistryByteBuf(buffer, DynamicRegistryManager.EMPTY), this.icon);
    }

    @Override
    public void read(PacketByteBuf buffer) {
        this.hand = buffer.readBoolean() ? Hand.MAIN_HAND : Hand.OFF_HAND;
        this.icon = sanitizeIcon(ItemStack.OPTIONAL_PACKET_CODEC.decode(
            new RegistryByteBuf(buffer, DynamicRegistryManager.EMPTY)));
    }

    @Override
    public void handle(PacketContext context) {
        PlayerEntity player = context.getSendingPlayer();
        if (player != null) {
            ItemStack stack = player.getStackInHand(this.hand);
            if (stack.isEmpty() || !(stack.getItem() instanceof BackpackItem)) return;
            stack = stack.copy();
            BackpackItem.setIcon(stack, this.icon);
            player.setStackInHand(this.hand, stack);
        }
    }
}
