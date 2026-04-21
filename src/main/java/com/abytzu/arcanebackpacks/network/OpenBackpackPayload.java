package com.abytzu.arcanebackpacks.network;

import com.abytzu.arcanebackpacks.ArcaneBackpacks;
import com.abytzu.arcanebackpacks.item.BackpackItem;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.item.ItemStack;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Identifier;

/**
 * Sent by the client when the player presses the open-backpack keybind
 * and the backpack is in the main inventory (not hotbar/off-hand).
 *
 * Payload: int slotIndex (0-35 = main inventory)
 */
public record OpenBackpackPayload(int slotIndex) implements CustomPayload {

    public static final CustomPayload.Id<OpenBackpackPayload> ID =
            new CustomPayload.Id<>(Identifier.of(ArcaneBackpacks.MOD_ID, "open_backpack"));

    public static final PacketCodec<PacketByteBuf, OpenBackpackPayload> CODEC =
            PacketCodec.of(
                    (value, buf) -> buf.writeInt(value.slotIndex()),
                    buf -> new OpenBackpackPayload(buf.readInt())
            );

    @Override
    public CustomPayload.Id<? extends CustomPayload> getId() {
        return ID;
    }

    /** Register payload type and server-side handler. Call from onInitialize. */
    public static void register() {
        PayloadTypeRegistry.playC2S().register(ID, CODEC);

        ServerPlayNetworking.registerGlobalReceiver(ID, (payload, context) -> {
            int slot = payload.slotIndex();
            ServerPlayerEntity player = context.player();

            context.server().execute(() -> {
                // Validate slot range
                if (slot < 0 || slot >= player.getInventory().size()) return;

                ItemStack stack = player.getInventory().getStack(slot);
                if (stack.isEmpty() || !(stack.getItem() instanceof BackpackItem bp)) return;

                // Security: make sure player isn't already in a screen
                if (player.currentScreenHandler != player.playerScreenHandler) return;

                bp.openBackpack(player, stack, slot);
            });
        });
    }
}
