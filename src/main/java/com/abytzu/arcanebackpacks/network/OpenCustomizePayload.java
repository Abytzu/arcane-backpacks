package com.abytzu.arcanebackpacks.network;

import com.abytzu.arcanebackpacks.ArcaneBackpacks;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Hand;
import net.minecraft.util.Identifier;

/**
 * S2C: server tells client to open the backpack customize screen.
 * Payload: int hand (0=MAIN, 1=OFF)
 */
public record OpenCustomizePayload(int hand) implements CustomPayload {

    public static final CustomPayload.Id<OpenCustomizePayload> ID =
            new CustomPayload.Id<>(Identifier.of(ArcaneBackpacks.MOD_ID, "open_customize"));

    public static final PacketCodec<PacketByteBuf, OpenCustomizePayload> CODEC =
            PacketCodec.of(
                    (value, buf) -> buf.writeInt(value.hand()),
                    buf -> new OpenCustomizePayload(buf.readInt())
            );

    @Override
    public CustomPayload.Id<? extends CustomPayload> getId() {
        return ID;
    }

    public static void register() {
        PayloadTypeRegistry.playS2C().register(ID, CODEC);
    }

    public static void send(ServerPlayerEntity player, Hand hand) {
        ServerPlayNetworking.send(player, new OpenCustomizePayload(hand == Hand.MAIN_HAND ? 0 : 1));
    }
}
