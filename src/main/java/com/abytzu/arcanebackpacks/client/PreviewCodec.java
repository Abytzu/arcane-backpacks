package com.abytzu.arcanebackpacks.client;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.registry.Registries;

import java.util.ArrayList;
import java.util.List;

/**
 * Custom codec for preview item lists with no count restrictions.
 * Stores only non-empty stacks as {id, count} pairs.
 * @author Abytzu
 */
public class PreviewCodec {

    public record Entry(Item item, int count) {
        public ItemStack toStack() { return new ItemStack(item, count); }
        public static Entry of(ItemStack s) { return new Entry(s.getItem(), s.getCount()); }
    }

    public static final Codec<Entry> ENTRY_CODEC = RecordCodecBuilder.create(inst -> inst.group(
        Registries.ITEM.getCodec().fieldOf("id").forGetter(Entry::item),
        Codec.INT.fieldOf("count").forGetter(Entry::count)
    ).apply(inst, Entry::new));

    public static final Codec<List<Entry>> CODEC = ENTRY_CODEC.listOf();

    /** Manual PacketByteBuf codec - stores item by raw registry ID + VAR_INT count */
    public static final PacketCodec<PacketByteBuf, List<Entry>> PACKET_CODEC =
        new PacketCodec<>() {
            @Override
            public List<Entry> decode(PacketByteBuf buf) {
                int size = buf.readVarInt();
                List<Entry> list = new ArrayList<>(size);
                for (int i = 0; i < size; i++) {
                    int rawId = buf.readVarInt();
                    int count = buf.readVarInt();
                    Item item = Registries.ITEM.get(rawId);
                    list.add(new Entry(item, count));
                }
                return list;
            }
            @Override
            public void encode(PacketByteBuf buf, List<Entry> entries) {
                buf.writeVarInt(entries.size());
                for (Entry e : entries) {
                    buf.writeVarInt(Registries.ITEM.getRawId(e.item()));
                    buf.writeVarInt(e.count());
                }
            }
        };

    public static List<ItemStack> toStacks(List<Entry> entries) {
        return entries.stream().map(Entry::toStack).toList();
    }

    public static List<Entry> fromStacks(List<ItemStack> stacks) {
        return stacks.stream()
            .filter(s -> !s.isEmpty())
            .map(Entry::of)
            .toList();
    }
}
