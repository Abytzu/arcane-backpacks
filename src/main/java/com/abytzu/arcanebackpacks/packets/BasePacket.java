package com.abytzu.arcanebackpacks.packets;

import net.minecraft.network.PacketByteBuf;

/** Drop-in interface replacing core lib BasePacket. @author Abytzu */
public interface BasePacket {
    void write(PacketByteBuf buffer);
    void read(PacketByteBuf buffer);
    void handle(PacketContext context);
}
