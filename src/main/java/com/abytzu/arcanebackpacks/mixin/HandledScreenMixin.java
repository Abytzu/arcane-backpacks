package com.abytzu.arcanebackpacks.mixin;

import com.abytzu.arcanebackpacks.ArcaneBackpacks;
import com.abytzu.arcanebackpacks.BackpackItem;
import com.abytzu.arcanebackpacks.packets.PacketQuickTransfer;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.item.ItemStack;
import net.minecraft.screen.slot.Slot;
import net.minecraft.screen.slot.SlotActionType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Intercepts shift-click on a backpack item to trigger quick transfer.
 * Uses mouseClicked which has a stable signature in 1.21.11.
 * @author Abytzu
 */
@Mixin(value = HandledScreen.class, priority = 900)
public class HandledScreenMixin {

    // mouseClicked(Click, boolean) — but Click is also a new class
    // Use a safe approach: inject into the method that processes slot actions
    // by targeting the ScreenHandler.onSlotClick call inside HandledScreen
    @Inject(
        method = "onMouseClick(Lnet/minecraft/screen/slot/Slot;IILnet/minecraft/screen/slot/SlotActionType;)V",
        at = @At("HEAD"),
        require = 0
    )
    private void arcane_onSlotClick(Slot slot, int slotNum, int button,
                                    SlotActionType actionType, CallbackInfo ci) {
        if (actionType != SlotActionType.QUICK_MOVE) return;
        if (slot == null || slot.getStack().isEmpty()) return;

        ItemStack stack = slot.getStack();
        if (!(stack.getItem() instanceof BackpackItem)) return;

        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null) return;
        // Only trigger quick transfer when we are INSIDE the backpack screen
        // Prevents accidental trigger when shift-clicking backpack to a chest etc.
        if (!(mc.currentScreen instanceof com.abytzu.arcanebackpacks.screen.BackpackContainerScreen)) return;

        Integer targetId = stack.get(BackpackItem.INVENTORY_ID);
        if (targetId == null) return;

        int playerSlot = -1;
        var playerInv = mc.player.getInventory();
        for (int i = 0; i < playerInv.size(); i++) {
            ItemStack s = playerInv.getStack(i);
            if (!(s.getItem() instanceof BackpackItem)) continue;
            if (targetId.equals(s.get(BackpackItem.INVENTORY_ID))) {
                playerSlot = i;
                break;
            }
        }
        if (playerSlot < 0) return;

        ArcaneBackpacks.CHANNEL.sendToServer(new PacketQuickTransfer(playerSlot));
    }
}
