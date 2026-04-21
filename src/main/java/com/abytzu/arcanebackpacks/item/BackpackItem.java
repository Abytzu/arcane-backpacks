package com.abytzu.arcanebackpacks.item;

import com.abytzu.arcanebackpacks.component.BackpackContentsComponent;
import com.abytzu.arcanebackpacks.component.BackpackIconComponent;
import com.abytzu.arcanebackpacks.handler.BackpackScreenHandler;
import com.abytzu.arcanebackpacks.inventory.BackpackInventory;
import com.abytzu.arcanebackpacks.registry.ModRegistries;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.inventory.Inventory;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.world.World;

/**
 * Base class for all Arcane Backpack tiers.
 * Subclasses implement getRows() only.
 */
public abstract class BackpackItem extends Item {

    public BackpackItem(Settings settings) {
        super(settings.maxCount(1));
    }

    /** Inventory row count for this tier. */
    public abstract int getRows();

    public int getSlotCount() { return getRows() * 9; }

    public boolean isSoulbound() {
        return com.abytzu.arcanebackpacks.config.BackpackConfig.get().soulbound;
    }

    // ── Use (right-click / shift+right-click) ─────────────────────────────
    @Override
    public ActionResult use(World world, PlayerEntity player, Hand hand) {
        ItemStack stack = player.getStackInHand(hand);
        if (world.isClient()) {
            // Client: return SUCCESS to play arm swing animation
            return ActionResult.SUCCESS;
        }
        // Server side
        ServerPlayerEntity serverPlayer = (ServerPlayerEntity) player;
        if (player.isSneaking()) {
            openCustomizeScreen(serverPlayer, stack, hand);
        } else {
            int playerSlot = hand == Hand.MAIN_HAND
                    ? player.getInventory().getSelectedSlot()
                    : 40; // vanilla off-hand slot index
            openBackpack(serverPlayer, stack, playerSlot);
        }
        return ActionResult.SUCCESS;
    }

    /** Open the backpack GUI from the player's hand. */
    public void openBackpack(ServerPlayerEntity player, ItemStack stack, int playerSlot) {
        BackpackInventory inv = new BackpackInventory(stack, getSlotCount());
        player.openHandledScreen(BackpackScreenHandler.factory(inv, getRows(), getDisplayTitle(stack)));
    }

    /** Open this backpack when it is inside another inventory (nested). */
    public void openFromInventory(ServerPlayerEntity player, Inventory parentInv, int parentSlot) {
        ItemStack stack = parentInv.getStack(parentSlot);
        BackpackInventory inv = new BackpackInventory(stack, getSlotCount());
        player.openHandledScreen(BackpackScreenHandler.factory(inv, getRows(), getDisplayTitle(stack)));
    }

    /** Shift+right-click: send hint to use /backpack commands. */
    protected void openCustomizeScreen(ServerPlayerEntity player, ItemStack stack, Hand hand) {
        com.abytzu.arcanebackpacks.network.OpenCustomizePayload.send(player, hand);
    }

    /** Returns the display name, honouring custom name if set. */
    public Text getDisplayTitle(ItemStack stack) {
        BackpackIconComponent icon = stack.get(ModRegistries.BACKPACK_ICON);
        if (icon != null && icon.customName().isPresent()) {
            return Text.literal(icon.customName().get());
        }
        return Text.translatable(stack.getItem().getTranslationKey());
    }

    // ── Tooltip ───────────────────────────────────────────────────────────
    // NOTE: appendTooltip was removed in 1.21.11.
    // Tooltips are registered via ItemTooltipCallback in ArcaneBackpacks.java.
}
