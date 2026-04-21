package com.abytzu.arcanebackpacks.packets;

import net.minecraft.entity.player.PlayerEntity;

/** Drop-in class replacing core lib PacketContext. @author Abytzu */
public class PacketContext {
    private final PlayerEntity player;
    private final boolean client;

    public PacketContext(PlayerEntity player, boolean client) {
        this.player = player;
        this.client = client;
    }

    public PlayerEntity getSendingPlayer() { return player; }
    public boolean isClient() { return client; }
    public boolean isServer() { return !client; }
}
