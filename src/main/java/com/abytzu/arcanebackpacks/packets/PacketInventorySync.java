package com.abytzu.arcanebackpacks.packets;

import com.abytzu.arcanebackpacks.client.PreviewCache;
import net.minecraft.item.ItemStack;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.registry.Registries;

import java.util.ArrayList;
import java.util.List;

/**
 * S2C packet: sends full backpack inventory with real (uncapped) counts to client.
 * Used to populate PreviewCache with accurate stack sizes.
 * @author Abytzu
 */
public class PacketInventorySync implements BasePacket {

    private int inventoryId;
    private List<int[]> entries; // [rawItemId, count] per slot, null = empty

    public PacketInventorySync() {}

    public PacketInventorySync(int inventoryId, List<ItemStack> stacks) {
        this.inventoryId = inventoryId;
        this.entries = new ArrayList<>();
        for (ItemStack s : stacks) {
            if (!s.isEmpty()) {
                entries.add(new int[]{Registries.ITEM.getRawId(s.getItem()), s.getCount()});
            } else {
                entries.add(null);
            }
        }
    }

    @Override
    public void write(PacketByteBuf buf) {
        buf.writeVarInt(inventoryId);
        buf.writeVarInt(entries.size());
        for (int[] e : entries) {
            if (e == null) {
                buf.writeBoolean(false);
            } else {
                buf.writeBoolean(true);
                buf.writeVarInt(e[0]);
                buf.writeVarInt(e[1]);
            }
        }
    }

    @Override
    public void read(PacketByteBuf buf) {
        inventoryId = buf.readVarInt();
        int size = buf.readVarInt();
        entries = new ArrayList<>(size);
        for (int i = 0; i < size; i++) {
            if (buf.readBoolean()) {
                entries.add(new int[]{buf.readVarInt(), buf.readVarInt()});
            } else {
                entries.add(null);
            }
        }
    }

    @Override
    public void handle(PacketContext ctx) {
        if (!ctx.isClient()) return;
        List<ItemStack> stacks = new ArrayList<>();
        for (int[] e : entries) {
            if (e == null) {
                stacks.add(ItemStack.EMPTY);
            } else {
                stacks.add(new ItemStack(Registries.ITEM.get(e[0]), e[1]));
            }
        }
        PreviewCache.put(inventoryId, stacks);
    }
}
