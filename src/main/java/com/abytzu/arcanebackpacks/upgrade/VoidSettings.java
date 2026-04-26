package com.abytzu.arcanebackpacks.upgrade;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.item.ItemStack;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.network.codec.PacketCodec;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Stored on backpack ItemStack: void filter slots + behavior options.
 * @author Abytzu
 */
public record VoidSettings(
    List<ItemStack> filterSlots,   // items to void (EMPTY = no filter = void everything)
    boolean voidManualInsert,      // also void items inserted via GUI
    boolean voidOnOverflow         // only void when slot would overflow (keep 1 stack)
) {
    public static final int BASIC_SLOTS    = 3;
    public static final int ADVANCED_SLOTS = 6;

    public static final VoidSettings EMPTY_BASIC = new VoidSettings(
        emptyList(BASIC_SLOTS), false, true);
    public static final VoidSettings EMPTY_ADVANCED = new VoidSettings(
        emptyList(ADVANCED_SLOTS), false, true);

    private static List<ItemStack> emptyList(int size) {
        List<ItemStack> list = new ArrayList<>(size);
        for (int i = 0; i < size; i++) list.add(ItemStack.EMPTY);
        return Collections.unmodifiableList(list);
    }

    public static final Codec<VoidSettings> CODEC = RecordCodecBuilder.create(inst -> inst.group(
        ItemStack.OPTIONAL_CODEC.listOf().fieldOf("filter").forGetter(VoidSettings::filterSlots),
        Codec.BOOL.optionalFieldOf("void_manual", false).forGetter(VoidSettings::voidManualInsert),
        Codec.BOOL.optionalFieldOf("void_overflow", true).forGetter(VoidSettings::voidOnOverflow)
    ).apply(inst, VoidSettings::new));

    public static final PacketCodec<PacketByteBuf, VoidSettings> PACKET_CODEC =
        PacketCodec.of(
            (v, buf) -> {
                buf.writeVarInt(v.filterSlots.size());
                for (ItemStack s : v.filterSlots) {
                    if (s.isEmpty()) {
                        buf.writeBoolean(false);
                    } else {
                        buf.writeBoolean(true);
                        buf.writeVarInt(net.minecraft.registry.Registries.ITEM.getRawId(s.getItem()));
                    }
                }
                buf.writeBoolean(v.voidManualInsert);
                buf.writeBoolean(v.voidOnOverflow);
            },
            buf -> {
                int size = buf.readVarInt();
                List<ItemStack> slots = new ArrayList<>(size);
                for (int i = 0; i < size; i++) {
                    if (buf.readBoolean()) {
                        slots.add(new ItemStack(net.minecraft.registry.Registries.ITEM.get(buf.readVarInt())));
                    } else {
                        slots.add(ItemStack.EMPTY);
                    }
                }
                return new VoidSettings(slots, buf.readBoolean(), buf.readBoolean());
            }
        );

    /** True if this item matches the filter (should be voided). */
    public boolean matches(ItemStack stack) {
        if (stack.isEmpty()) return false;
        boolean hasFilter = filterSlots.stream().anyMatch(s -> !s.isEmpty());
        if (!hasFilter) return true; // no filter = void everything
        // Compare item type only (ignore components) — standard filter behaviour
        return filterSlots.stream().anyMatch(f -> !f.isEmpty() && f.getItem() == stack.getItem());
    }

    public VoidSettings withFilter(int slot, ItemStack stack) {
        List<ItemStack> copy = new ArrayList<>(filterSlots);
        while (copy.size() <= slot) copy.add(ItemStack.EMPTY);
        copy.set(slot, stack.isEmpty() ? ItemStack.EMPTY : stack.copyWithCount(1));
        return new VoidSettings(Collections.unmodifiableList(copy), voidManualInsert, voidOnOverflow);
    }

    public VoidSettings withVoidManualInsert(boolean v) {
        return new VoidSettings(filterSlots, v, voidOnOverflow);
    }

    public VoidSettings withVoidOnOverflow(boolean v) {
        return new VoidSettings(filterSlots, voidManualInsert, v);
    }
}
