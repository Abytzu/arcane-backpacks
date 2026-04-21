package com.abytzu.arcanebackpacks.compat;

import com.abytzu.arcanebackpacks.BackpackItem;
import com.abytzu.arcanebackpacks.ArcaneBackpacksCommon;
import com.abytzu.arcanebackpacks.ArcaneBackpacksConfig;
import com.abytzu.arcanebackpacks.extensions.ArcaneBackpacksPlayer;
import dev.emi.trinkets.api.SlotReference;
import dev.emi.trinkets.api.TrinketEnums.DropRule;
import dev.emi.trinkets.api.TrinketsApi;
import dev.emi.trinkets.api.event.TrinketDropCallback;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Pair;

import java.util.ArrayList;
import java.util.List;

/**
 * @author Abytzu
 */
public class ArcaneBackpacksTrinketsIntegration {

    /**
     * Register the TrinketDropCallback so backpacks in trinket slots are
     * intercepted on death and saved for keep-on-death instead of dropped.
     * Call this from ArcaneBackpacks.onInitialize().
     */
    public static void registerDropCallback() {
        TrinketDropCallback.EVENT.register((rule, stack, slot, entity) -> {
            // Only intercept for players with keep-on-death enabled
            if (!(entity instanceof PlayerEntity player)) return rule;
            if (!ArcaneBackpacksConfig.keepBackpacksOnDeath()) return rule;
            if (!(stack.getItem() instanceof BackpackItem)) return rule;

            // Save this backpack into the player's save list
            List<ItemStack> saved = ((ArcaneBackpacksPlayer) player).getBackpacks();
            if (saved == null) {
                saved = new ArrayList<>();
                ((ArcaneBackpacksPlayer) player).setBackpacks(saved);
            }
            saved.add(stack.copy());

            // Return KEEP so Trinkets does not drop or destroy the item
            return DropRule.KEEP;
        });
    }

    public static boolean openBackpack(PlayerEntity player) {
        return TrinketsApi.getTrinketComponent(player).map(handler -> {
            for (Pair<SlotReference, ItemStack> slot : handler.getAllEquipped()) {
                if (slot.getRight().getItem() instanceof BackpackItem) {
                    ArcaneBackpacksCommon.openBackpackInventory(slot.getRight(), player, -1);
                    return true;
                }
            }
            return false;
        }).orElse(false);
    }
}
