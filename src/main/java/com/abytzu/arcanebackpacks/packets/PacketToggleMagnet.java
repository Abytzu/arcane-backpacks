package com.abytzu.arcanebackpacks.packets;

import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

/**
 * C2S: toggles the magnet upgrade on/off for the sending player.
 * State is stored in a server-side static set of disabled players.
 * @author Abytzu
 */
public class PacketToggleMagnet implements BasePacket {

    public PacketToggleMagnet() {}

    @Override public void write(PacketByteBuf buf) {}
    @Override public void read(PacketByteBuf buf) {}

    @Override
    public void handle(PacketContext ctx) {
        if (ctx.isClient()) return;
        PlayerEntity player = ctx.getSendingPlayer();
        if (!(player instanceof ServerPlayerEntity sp)) return;

        boolean nowEnabled = com.abytzu.arcanebackpacks.upgrade.MagnetState.toggle(sp.getUuid());
        sp.sendMessage(
            Text.literal("Magnet Upgrade: ")
                .append(Text.literal(nowEnabled ? "ON" : "OFF")
                    .formatted(nowEnabled ? Formatting.GREEN : Formatting.RED)),
            true);  // action bar
    }
}
