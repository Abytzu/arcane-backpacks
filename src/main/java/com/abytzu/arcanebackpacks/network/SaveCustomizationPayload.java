package com.abytzu.arcanebackpacks.network;

import com.abytzu.arcanebackpacks.ArcaneBackpacks;
import com.abytzu.arcanebackpacks.component.BackpackIconComponent;
import com.abytzu.arcanebackpacks.registry.ModRegistries;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Identifier;

/**
 * C2S: client sends customization data back to server to apply to the ItemStack.
 * Payload: int hand, String name, boolean clear
 */
public record SaveCustomizationPayload(int hand, String name, boolean clear) implements CustomPayload {

    public static final CustomPayload.Id<SaveCustomizationPayload> ID =
            new CustomPayload.Id<>(Identifier.of(ArcaneBackpacks.MOD_ID, "save_customization"));

    public static final PacketCodec<PacketByteBuf, SaveCustomizationPayload> CODEC =
            PacketCodec.of(
                    (value, buf) -> {
                        buf.writeInt(value.hand());
                        buf.writeString(value.name());
                        buf.writeBoolean(value.clear());
                    },
                    buf -> new SaveCustomizationPayload(buf.readInt(), buf.readString(64), buf.readBoolean())
            );

    @Override
    public CustomPayload.Id<? extends CustomPayload> getId() {
        return ID;
    }

    public static void register() {
        PayloadTypeRegistry.playC2S().register(ID, CODEC);

        ServerPlayNetworking.registerGlobalReceiver(ID, (payload, context) -> {
            context.server().execute(() -> {
                ServerPlayerEntity player = context.player();
                net.minecraft.util.Hand hand = payload.hand() == 0
                        ? net.minecraft.util.Hand.MAIN_HAND
                        : net.minecraft.util.Hand.OFF_HAND;
                net.minecraft.item.ItemStack stack = player.getStackInHand(hand);
                if (stack.isEmpty()) return;

                if (payload.clear()) {
                    stack.remove(ModRegistries.BACKPACK_ICON);
                } else {
                    String name = payload.name().trim();
                    if (!name.isEmpty()) {
                        BackpackIconComponent existing = stack.get(ModRegistries.BACKPACK_ICON);
                        stack.set(ModRegistries.BACKPACK_ICON,
                                existing != null ? existing.withName(name)
                                        : new BackpackIconComponent(java.util.Optional.of(name), java.util.Optional.empty()));
                    }
                }
            });
        });
    }
}
