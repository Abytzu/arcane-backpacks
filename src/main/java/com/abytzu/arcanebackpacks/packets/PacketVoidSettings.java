package com.abytzu.arcanebackpacks.packets;

import com.abytzu.arcanebackpacks.BackpackItem;
import com.abytzu.arcanebackpacks.upgrade.VoidSettings;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.server.network.ServerPlayerEntity;

/**
 * C2S: client sends updated void filter settings to server.
 * @author Abytzu
 */
public class PacketVoidSettings implements BasePacket {

    private int bagSlot;
    private VoidSettings settings;

    public PacketVoidSettings() {}

    public PacketVoidSettings(int bagSlot, VoidSettings settings) {
        this.bagSlot = bagSlot;
        this.settings = settings;
    }

    @Override
    public void write(PacketByteBuf buf) {
        buf.writeVarInt(bagSlot);
        VoidSettings.PACKET_CODEC.encode(buf, settings);
    }

    @Override
    public void read(PacketByteBuf buf) {
        bagSlot = buf.readVarInt();
        settings = VoidSettings.PACKET_CODEC.decode(buf);
    }

    @Override
    public void handle(PacketContext ctx) {
        if (ctx.isClient()) return;
        PlayerEntity player = ctx.getSendingPlayer();
        if (!(player instanceof ServerPlayerEntity)) return;

        ItemStack backpack = ItemStack.EMPTY;
        if (bagSlot >= 0 && bagSlot < player.getInventory().size()) {
            backpack = player.getInventory().getStack(bagSlot);
        } else {
            // Trinket slot
            try {
                var opt = dev.emi.trinkets.api.TrinketsApi.getTrinketComponent(player);
                if (opt.isPresent()) {
                    for (var pair : opt.get().getAllEquipped()) {
                        if (pair.getRight().getItem() instanceof BackpackItem) {
                            backpack = pair.getRight();
                            break;
                        }
                    }
                }
            } catch (Exception ignored) {}
        }

        if (backpack.isEmpty() || !(backpack.getItem() instanceof BackpackItem)) return;
        backpack.set(BackpackItem.VOID_SETTINGS, settings);
    }
}
