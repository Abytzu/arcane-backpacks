package com.abytzu.arcanebackpacks.component;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.item.ItemStack;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * Stores a backpack's inventory as a sparse list of (slot → stack) pairs.
 * Empty slots are omitted so the component stays compact on disk and in packets.
 */
public record BackpackContentsComponent(List<SlotEntry> slots) {

    public static final BackpackContentsComponent EMPTY =
            new BackpackContentsComponent(List.of());

    // ── Codec (disk / NBT) ────────────────────────────────────────────────
    public static final Codec<BackpackContentsComponent> CODEC =
            SlotEntry.CODEC.listOf()
                    .xmap(BackpackContentsComponent::new, BackpackContentsComponent::slots);

    // ── Packet codec (network) ────────────────────────────────────────────
    public static final PacketCodec<RegistryByteBuf, BackpackContentsComponent> PACKET_CODEC =
            SlotEntry.PACKET_CODEC
                    .collect(PacketCodecs.toList())
                    .xmap(BackpackContentsComponent::new, BackpackContentsComponent::slots);

    // ── Helpers ───────────────────────────────────────────────────────────
    /** Expand the sparse list into a fixed-size array, padding with EMPTY. */
    public ItemStack[] toArray(int size) {
        ItemStack[] stacks = new ItemStack[size];
        Arrays.fill(stacks, ItemStack.EMPTY);
        for (SlotEntry e : slots) {
            if (e.slot() >= 0 && e.slot() < size) {
                stacks[e.slot()] = e.stack().copy();
            }
        }
        return stacks;
    }

    /** Compress a fixed-size array into a component, skipping empty stacks. */
    public static BackpackContentsComponent fromArray(ItemStack[] stacks) {
        List<SlotEntry> entries = new ArrayList<>();
        for (int i = 0; i < stacks.length; i++) {
            if (!stacks[i].isEmpty()) {
                entries.add(new SlotEntry(i, stacks[i].copy()));
            }
        }
        return entries.isEmpty() ? EMPTY : new BackpackContentsComponent(Collections.unmodifiableList(entries));
    }

    // ── SlotEntry record ──────────────────────────────────────────────────
    public record SlotEntry(int slot, ItemStack stack) {

        public static final Codec<SlotEntry> CODEC = RecordCodecBuilder.create(inst -> inst.group(
                Codec.INT.fieldOf("slot").forGetter(SlotEntry::slot),
                ItemStack.CODEC.fieldOf("item").forGetter(SlotEntry::stack)
        ).apply(inst, SlotEntry::new));

        public static final PacketCodec<RegistryByteBuf, SlotEntry> PACKET_CODEC =
                PacketCodec.tuple(
                        PacketCodecs.INTEGER, SlotEntry::slot,
                        ItemStack.PACKET_CODEC, SlotEntry::stack,
                        SlotEntry::new
                );
    }
}
