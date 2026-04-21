package com.abytzu.arcanebackpacks.event;

import com.abytzu.arcanebackpacks.item.BackpackItem;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Soulbound implementation:
 *
 * Step 1 – ALLOW_DEATH: fired BEFORE vanilla drops the player's inventory.
 *   We remove all soulbound backpacks from the player's inventory and stash
 *   them in a temporary map keyed by player UUID.
 *   We do NOT cancel the death — we just strip the items so they are never
 *   included in the death drop calculation.
 *
 * Step 2 – COPY_FROM: fired after the player respawns.
 *   We retrieve the stashed items and insert them into the new player's inventory.
 */
public class BackpackDeathHandler {

    // Temporary storage: UUID → list of stashed soulbound backpacks
    private static final Map<UUID, List<ItemStack>> STASH = new HashMap<>();

    public static void register() {
        // Step 1: strip before death drops
        ServerLivingEntityEvents.ALLOW_DEATH.register(BackpackDeathHandler::onAllowDeath);

        // Step 2: restore on respawn
        ServerPlayerEvents.COPY_FROM.register(BackpackDeathHandler::onCopyFrom);
    }

    private static boolean onAllowDeath(net.minecraft.entity.LivingEntity entity,
                                         DamageSource source, float amount) {
        if (!(entity instanceof ServerPlayerEntity player)) return true;
        if (!com.abytzu.arcanebackpacks.config.BackpackConfig.get().soulbound) return true;

        List<ItemStack> stash = new ArrayList<>();

        // Main inventory (slots 0-35) + hotbar (0-8 are already included)
        for (int i = 0; i < player.getInventory().size(); i++) {
            ItemStack stack = player.getInventory().getStack(i);
            if (!stack.isEmpty() && stack.getItem() instanceof BackpackItem bp && bp.isSoulbound()) {
                stash.add(stack.copy());
                player.getInventory().setStack(i, ItemStack.EMPTY);
            }
        }
        // Off-hand
        ItemStack offhand = player.getOffHandStack();
        if (!offhand.isEmpty() && offhand.getItem() instanceof BackpackItem bp && bp.isSoulbound()) {
            stash.add(offhand.copy());
            player.setStackInHand(net.minecraft.util.Hand.OFF_HAND, ItemStack.EMPTY);
        }

        if (!stash.isEmpty()) {
            STASH.put(player.getUuid(), stash);
        }

        return true; // always allow death
    }

    private static void onCopyFrom(ServerPlayerEntity oldPlayer,
                                    ServerPlayerEntity newPlayer, boolean alive) {
        if (alive) return; // spectator mode / end portal, not a real death

        List<ItemStack> stash = STASH.remove(oldPlayer.getUuid());
        if (stash == null || stash.isEmpty()) return;

        for (ItemStack stack : stash) {
            if (!newPlayer.getInventory().insertStack(stack)) {
                // Inventory full — drop at respawn point
                newPlayer.dropItem(stack, false);
            }
        }
    }
}
