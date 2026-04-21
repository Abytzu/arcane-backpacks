package com.abytzu.arcanebackpacks.packets;

import com.abytzu.arcanebackpacks.BackpackItem;
import net.minecraft.util.Formatting;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.text.Text;
import net.minecraft.text.MutableText;
import net.minecraft.util.Hand;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.item.ItemStack;

public class PacketRename implements BasePacket {

    private int bagSlot;
    private BlockPos blockPos; // non-null when backpack is placed as block
    private String name;

    public PacketRename(Hand hand, String name) {
        // Derive bagSlot from hand — for cases where hand is known
        this.bagSlot = -1; // will use hand fallback
        this.name = name == null ? null : name.trim();
    }

    public PacketRename(int bagSlot, String name) {
        this(bagSlot, null, name);
    }

    public PacketRename(int bagSlot, BlockPos blockPos, String name) {
        this.bagSlot   = bagSlot;
        this.blockPos  = blockPos;
        this.name      = name == null ? null : name.trim();
    }

    public PacketRename() {}

    private static Text parseColorCodes(String text) {
        String translated = text.replace("&", "\u00a7");
        MutableText result = Text.literal("").styled(s -> s.withItalic(false));
        String[] parts = translated.split("(?=\u00a7[0-9a-fk-or])", -1);
        for (String part : parts) {
            if (part.isEmpty()) continue;
            if (part.charAt(0) == '\u00a7' && part.length() >= 2) {
                char code = part.charAt(1);
                Formatting fmt = Formatting.byCode(code);
                if (fmt != null) {
                    String content = part.substring(2);
                    if (!content.isEmpty()) {
                        MutableText segment = Text.literal(content)
                            .styled(style -> style.withFormatting(fmt).withItalic(false));
                        result.append(segment);
                    }
                    continue;
                }
            }
            result.append(Text.literal(part).styled(s -> s.withItalic(false)));
        }
        return result;
    }

    @Override
    public void write(PacketByteBuf buffer) {
        buffer.writeVarInt(this.bagSlot);
        buffer.writeBoolean(this.blockPos != null);
        if (this.blockPos != null) buffer.writeLong(this.blockPos.asLong());
        buffer.writeBoolean(this.name != null);
        if (this.name != null) buffer.writeString(this.name);
    }

    @Override
    public void read(PacketByteBuf buffer) {
        this.bagSlot  = buffer.readVarInt();
        this.blockPos = buffer.readBoolean() ? BlockPos.fromLong(buffer.readLong()) : null;
        this.name     = buffer.readBoolean() ? buffer.readString(32767) : "";
    }

    @Override
    public void handle(PacketContext context) {
        PlayerEntity player = context.getSendingPlayer();
        if (player != null) {
            ItemStack stack;
            net.minecraft.block.entity.BlockEntity be = null;
            if (blockPos != null && player.getEntityWorld() instanceof net.minecraft.server.world.ServerWorld sw) {
                be = sw.getBlockEntity(blockPos);
            }
            if (be instanceof com.abytzu.arcanebackpacks.block.BackpackBlockEntity bpe) {
                stack = bpe.backpackStack;
            } else if (bagSlot >= 0 && bagSlot < player.getInventory().size()) {
                stack = player.getInventory().getStack(bagSlot);
            } else {
                // bagSlot < 0: check trinkets
                stack = ItemStack.EMPTY;
                try {
                    var opt = dev.emi.trinkets.api.TrinketsApi.getTrinketComponent(player);
                    if (opt.isPresent()) {
                        for (var pair : opt.get().getAllEquipped()) {
                            if (pair.getRight().getItem() instanceof BackpackItem) {
                                stack = pair.getRight();
                                break;
                            }
                        }
                    }
                } catch (Exception ignored) {}
                if (stack.isEmpty()) stack = player.getMainHandStack();
            }
            if (stack.isEmpty() || !(stack.getItem() instanceof BackpackItem)) return;
            stack = stack.copy();
            if (this.name == null || this.name.isEmpty()
                    || this.name.equals(stack.getItem().getDefaultStack().getName().getString())) {
                stack.remove(DataComponentTypes.CUSTOM_NAME);
            } else {
                stack.set(DataComponentTypes.CUSTOM_NAME, parseColorCodes(this.name));
            }
            if (be instanceof com.abytzu.arcanebackpacks.block.BackpackBlockEntity bpe2) {
                bpe2.backpackStack = stack;
                bpe2.markDirty();
            } else if (bagSlot >= 0 && bagSlot < player.getInventory().size()) {
                player.getInventory().setStack(bagSlot, stack);
                player.getInventory().markDirty();
            } else {
                // Write back to trinket slot if that's where it came from
                boolean savedToTrinket = false;
                try {
                    var opt = dev.emi.trinkets.api.TrinketsApi.getTrinketComponent(player);
                    if (opt.isPresent()) {
                        for (var entry : opt.get().getInventory().entrySet()) {
                            for (var slotEntry : entry.getValue().entrySet()) {
                                var inv = slotEntry.getValue();
                                for (int i = 0; i < inv.size(); i++) {
                                    if (inv.getStack(i).getItem() instanceof BackpackItem) {
                                        inv.setStack(i, stack);
                                        savedToTrinket = true;
                                        break;
                                    }
                                }
                                if (savedToTrinket) break;
                            }
                            if (savedToTrinket) break;
                        }
                    }
                } catch (Exception ignored) {}
                if (!savedToTrinket) player.setStackInHand(Hand.MAIN_HAND, stack);
            }
        }
    }
}
