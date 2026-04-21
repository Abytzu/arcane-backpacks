package com.abytzu.arcanebackpacks.packets;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;
import net.minecraft.server.network.ServerPlayerEntity;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Supplier;

/**
 * @author Abytzu
 */
public class PacketChannel {

    public static PacketChannel create(String modId) {
        return new PacketChannel(modId);
    }

    private final String modId;
    private int nextId = 0;
    private final Map<Class<?>, ChannelEntry<?>> registry = new HashMap<>();

    private PacketChannel(String modId) { this.modId = modId; }

    @SuppressWarnings("unchecked")
    public <T extends BasePacket> void registerMessage(
            Class<T> clazz, Supplier<T> factory, boolean bidirectional) {

        CustomPayload.Id<Payload<T>> payloadType =
            new CustomPayload.Id<>(Identifier.of(modId, "p" + (nextId++)));

        PacketCodec<RegistryByteBuf, Payload<T>> codec = PacketCodec.of(
            (Payload<T> payload, RegistryByteBuf buf) -> payload.innerPacket().write(buf),
            (RegistryByteBuf buf) -> { T p = factory.get(); p.read(buf); return new Payload<>(payloadType, p); }
        );

        PayloadTypeRegistry.playC2S().register(payloadType, codec);
        ServerPlayNetworking.registerGlobalReceiver(payloadType, (payload, ctx) ->
            ctx.server().execute(() ->
                payload.innerPacket().handle(new PacketContext(ctx.player(), false))));

        if (bidirectional) {
            PayloadTypeRegistry.playS2C().register(payloadType, codec);
            ClientPlayNetworking.registerGlobalReceiver(payloadType, (payload, ctx) ->
                ctx.client().execute(() ->
                    payload.innerPacket().handle(new PacketContext(ctx.player(), true))));
        }

        registry.put(clazz, new ChannelEntry<>(payloadType));
    }

    @SuppressWarnings("unchecked")
    public <T extends BasePacket> void sendToServer(T packet) {
        ChannelEntry<T> entry = (ChannelEntry<T>) registry.get(packet.getClass());
        if (entry == null) throw new IllegalStateException("Packet not registered: " + packet.getClass());
        ClientPlayNetworking.send(new Payload<>(entry.payloadType(), packet));
    }

    @SuppressWarnings("unchecked")
    public <T extends BasePacket> void sendToPlayer(ServerPlayerEntity player, T packet) {
        ChannelEntry<T> entry = (ChannelEntry<T>) registry.get(packet.getClass());
        if (entry == null) throw new IllegalStateException("Packet not registered: " + packet.getClass());
        ServerPlayNetworking.send(player, new Payload<>(entry.payloadType(), packet));
    }

    static final class Payload<T extends BasePacket> implements CustomPayload {
        private final CustomPayload.Id<Payload<T>> payloadType;
        private final T packet;

        Payload(CustomPayload.Id<Payload<T>> payloadType, T packet) {
            this.payloadType = payloadType;
            this.packet = packet;
        }

        public T innerPacket() { return packet; }

        @Override
        public CustomPayload.Id<? extends CustomPayload> getId() { return payloadType; }
    }

    record ChannelEntry<T extends BasePacket>(CustomPayload.Id<Payload<T>> payloadType) {}
}
