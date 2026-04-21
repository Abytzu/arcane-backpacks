package com.abytzu.arcanebackpacks.component;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.util.Identifier;

import java.util.Optional;

/**
 * Stores optional custom display name and icon (item identifier) for a backpack.
 */
public record BackpackIconComponent(Optional<String> customName, Optional<Identifier> iconItem) {

    public static final BackpackIconComponent EMPTY =
            new BackpackIconComponent(Optional.empty(), Optional.empty());

    // ── Codec ─────────────────────────────────────────────────────────────
    public static final Codec<BackpackIconComponent> CODEC = RecordCodecBuilder.create(inst -> inst.group(
            Codec.STRING.optionalFieldOf("custom_name").forGetter(BackpackIconComponent::customName),
            Identifier.CODEC.optionalFieldOf("icon_item").forGetter(BackpackIconComponent::iconItem)
    ).apply(inst, BackpackIconComponent::new));

    // ── Packet codec ──────────────────────────────────────────────────────
    // PacketCodecs.optional() wraps a codec with a boolean presence flag
    private static final PacketCodec<RegistryByteBuf, Optional<String>> OPT_STRING =
            PacketCodecs.optional(PacketCodecs.STRING);

    private static final PacketCodec<RegistryByteBuf, Optional<Identifier>> OPT_IDENTIFIER =
            PacketCodecs.optional(Identifier.PACKET_CODEC);

    public static final PacketCodec<RegistryByteBuf, BackpackIconComponent> PACKET_CODEC =
            PacketCodec.tuple(
                    OPT_STRING,     BackpackIconComponent::customName,
                    OPT_IDENTIFIER, BackpackIconComponent::iconItem,
                    BackpackIconComponent::new
            );

    // ── Wither helpers ────────────────────────────────────────────────────
    public BackpackIconComponent withName(String name) {
        return new BackpackIconComponent(Optional.of(name), this.iconItem);
    }

    public BackpackIconComponent withIcon(Identifier icon) {
        return new BackpackIconComponent(this.customName, Optional.of(icon));
    }
}
