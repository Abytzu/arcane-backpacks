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
 * Stored on backpack ItemStack: item filter slots + behavior options.
 * @author Abytzu
 */
public record FilterSettings(
    List<ItemStack> filterSlots,
    FilterMode mode,    // WHITELIST = only allow listed items | BLACKLIST = block listed items
    FilterScope scope   // MAGNET_ONLY | ALL
) {
    public static final int BASIC_SLOTS    = 9;
    public static final int ADVANCED_SLOTS = 18;

    public enum FilterMode  { WHITELIST, BLACKLIST }
    public enum FilterScope { MAGNET_ONLY, ALL }

    public static final FilterSettings EMPTY_BASIC = new FilterSettings(
        emptyList(BASIC_SLOTS), FilterMode.WHITELIST, FilterScope.MAGNET_ONLY);
    public static final FilterSettings EMPTY_ADVANCED = new FilterSettings(
        emptyList(ADVANCED_SLOTS), FilterMode.WHITELIST, FilterScope.MAGNET_ONLY);

    private static List<ItemStack> emptyList(int size) {
        List<ItemStack> list = new ArrayList<>(size);
        for (int i = 0; i < size; i++) list.add(ItemStack.EMPTY);
        return Collections.unmodifiableList(list);
    }

    public static final Codec<FilterSettings> CODEC = RecordCodecBuilder.create(inst -> inst.group(
        ItemStack.OPTIONAL_CODEC.listOf().fieldOf("filter").forGetter(FilterSettings::filterSlots),
        Codec.STRING.optionalFieldOf("mode", "WHITELIST")
            .xmap(s -> FilterMode.valueOf(s), Enum::name).forGetter(FilterSettings::mode),
        Codec.STRING.optionalFieldOf("scope", "MAGNET_ONLY")
            .xmap(s -> FilterScope.valueOf(s), Enum::name).forGetter(FilterSettings::scope)
    ).apply(inst, FilterSettings::new));

    public static final PacketCodec<PacketByteBuf, FilterSettings> PACKET_CODEC =
        PacketCodec.of(
            (v, buf) -> {
                buf.writeVarInt(v.filterSlots.size());
                for (ItemStack s : v.filterSlots) {
                    if (s.isEmpty()) { buf.writeBoolean(false); }
                    else {
                        buf.writeBoolean(true);
                        buf.writeVarInt(net.minecraft.registry.Registries.ITEM.getRawId(s.getItem()));
                    }
                }
                buf.writeVarInt(v.mode.ordinal());
                buf.writeVarInt(v.scope.ordinal());
            },
            buf -> {
                int size = buf.readVarInt();
                List<ItemStack> slots = new ArrayList<>(size);
                for (int i = 0; i < size; i++) {
                    slots.add(buf.readBoolean()
                        ? new ItemStack(net.minecraft.registry.Registries.ITEM.get(buf.readVarInt()))
                        : ItemStack.EMPTY);
                }
                FilterMode  mode  = FilterMode.values() [buf.readVarInt()];
                FilterScope scope = FilterScope.values()[buf.readVarInt()];
                return new FilterSettings(slots, mode, scope);
            }
        );

    /**
     * Returns true if this item is ALLOWED into the backpack under the current filter.
     * No filter slots set → always allowed (empty filter = pass-through).
     */
    public boolean allows(ItemStack stack) {
        if (stack.isEmpty()) return true;
        boolean hasFilter = filterSlots.stream().anyMatch(s -> !s.isEmpty());
        if (!hasFilter) return true;
        boolean matches = filterSlots.stream()
            .anyMatch(f -> !f.isEmpty() && f.getItem() == stack.getItem());
        return mode == FilterMode.WHITELIST ? matches : !matches;
    }

    public FilterSettings withFilter(int slot, ItemStack stack) {
        List<ItemStack> copy = new ArrayList<>(filterSlots);
        while (copy.size() <= slot) copy.add(ItemStack.EMPTY);
        copy.set(slot, stack.isEmpty() ? ItemStack.EMPTY : stack.copyWithCount(1));
        return new FilterSettings(Collections.unmodifiableList(copy), mode, scope);
    }
    public FilterSettings withMode(FilterMode m)   { return new FilterSettings(filterSlots, m, scope); }
    public FilterSettings withScope(FilterScope s) { return new FilterSettings(filterSlots, mode, s); }
}
