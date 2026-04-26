package com.abytzu.arcanebackpacks.mixin;

import com.abytzu.arcanebackpacks.BackpackItem;
import com.abytzu.arcanebackpacks.ArcaneBackpacksConfig;
import com.abytzu.arcanebackpacks.storage.BackpackInventory;
import com.abytzu.arcanebackpacks.storage.BackpackStorageManager;
import com.abytzu.arcanebackpacks.upgrade.BackpackUpgrades;
import com.abytzu.arcanebackpacks.upgrade.UpgradeRegistry;
import com.abytzu.arcanebackpacks.upgrade.UpgradeTickHandler;
import com.abytzu.arcanebackpacks.upgrade.UpgradeType;
import net.minecraft.entity.ItemEntity;
import com.abytzu.arcanebackpacks.mixin.ItemEntityPickupAccessor;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.server.world.ServerWorld;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * @author Abytzu
 */
@Mixin(ItemEntity.class)
public class ItemEntityMixin {

    /** Mirrors ItemEntity.pickupDelay — 'pickupDelay' is the un-obfuscated intermediary name. */
    @Shadow private int pickupDelay;

    /**
     * True when this entity was dropped by a player via Q-key (pickupDelay=40 on first tick).
     * Stays true permanently so void upgrade never deletes it.
     */
    @Unique private boolean arcanebackpacks_playerDropped = false;
    @Unique private boolean arcanebackpacks_checkedDrop = false;



    /**
     * On the entity's very first tick, check if pickupDelay == 40.
     * Value 40 (ITEM_PICKUP_DELAY) is exclusively set by player Q-drops in vanilla MC.
     * Block drops = 10, mob drops = 0. We mark this entity permanently.
     */
    @Inject(method = "tick", at = @At("HEAD"))
    private void arcanebackpacks_onTick(CallbackInfo ci) {
        if (!arcanebackpacks_checkedDrop) {
            arcanebackpacks_checkedDrop = true;
            if (this.pickupDelay == 40) {
                arcanebackpacks_playerDropped = true;
                com.abytzu.arcanebackpacks.upgrade.UpgradeTickHandler.markPlayerDropped(
                    ((net.minecraft.entity.ItemEntity)(Object)this).getId());
            }
        }
    }

    @Inject(
        method = "isFireImmune()Z",
        at = @At("RETURN"),
        cancellable = true
    )
    private void isFireImmune(CallbackInfoReturnable<Boolean> ci) {
        //noinspection ConstantValue,DataFlowIssue
        if (!ci.getReturnValue()
            && !ArcaneBackpacksConfig.canBackpacksBurn()
            && ((ItemEntity)(Object)this).getStack().getItem() instanceof BackpackItem)
            ci.setReturnValue(true);
    }

    /**
     * Void upgrade: when a player walks into a nearby item, apply the void filter.
     * Handles both basic and advanced void upgrades, respects VoidSettings filter + overflow mode.
     */
    @Inject(method = "onPlayerCollision", at = @At("HEAD"), cancellable = true, require = 0)
    private void voidOnPickup(PlayerEntity player, CallbackInfo ci) {
        if (player.getEntityWorld().isClient()) return;
        ItemEntity self = (ItemEntity)(Object)this;
        if (self.isRemoved()) return;
        ItemStack dropped = self.getStack();
        if (dropped.isEmpty()) return;
        // Never void items explicitly dropped by a player (permanent)
        if (com.abytzu.arcanebackpacks.upgrade.UpgradeTickHandler.PLAYER_DROPPED_ENTITY_IDS
                .contains(self.getId())) return;

        // Search all backpacks in inventory + trinket slot
        java.util.List<ItemStack> allBackpacks = new java.util.ArrayList<>();
        for (int i = 0; i < player.getInventory().size(); i++) {
            ItemStack s = player.getInventory().getStack(i);
            if (!s.isEmpty() && s.getItem() instanceof BackpackItem) allBackpacks.add(s);
        }
        if (player instanceof net.minecraft.server.network.ServerPlayerEntity sp) {
            try {
                var opt = dev.emi.trinkets.api.TrinketsApi.getTrinketComponent(sp);
                if (opt.isPresent())
                    for (var pair : opt.get().getAllEquipped())
                        if (!pair.getRight().isEmpty() && pair.getRight().getItem() instanceof BackpackItem)
                            allBackpacks.add(pair.getRight());
            } catch (Exception ignored) {}
        }

        for (ItemStack bp : allBackpacks) {
            BackpackUpgrades upgrades = UpgradeRegistry.getUpgrades(bp);
            boolean hasVoid = upgrades.has(UpgradeType.VOID_UPGRADE)
                           || upgrades.has(UpgradeType.VOID_UPGRADE_ADVANCED);
            if (!hasVoid) continue;

            Integer invId = bp.get(BackpackItem.INVENTORY_ID);
            if (invId == null) continue;
            BackpackInventory bpInv = BackpackStorageManager.getInventory(invId);
            if (bpInv == null) continue;

            // Read filter settings
            com.abytzu.arcanebackpacks.upgrade.VoidSettings settings =
                bp.get(BackpackItem.VOID_SETTINGS);
            if (settings == null)
                settings = upgrades.has(UpgradeType.VOID_UPGRADE_ADVANCED)
                    ? com.abytzu.arcanebackpacks.upgrade.VoidSettings.EMPTY_ADVANCED
                    : com.abytzu.arcanebackpacks.upgrade.VoidSettings.EMPTY_BASIC;

            // Check if item matches filter
            if (!settings.matches(dropped)) continue;

            if (settings.voidOnOverflow()) {
                // Insert what fits, void the overflow
                ItemStack remainder = UpgradeTickHandler.insertIntoBagPublic(bpInv, dropped.copy(), upgrades);
                if (remainder.isEmpty()) {
                    // All inserted — discard entity
                    self.discard();
                    ci.cancel();
                } else if (remainder.getCount() < dropped.getCount()) {
                    // Some inserted — update entity with remainder
                    dropped.setCount(remainder.getCount());
                } else {
                    // Nothing fit (backpack full) — void it
                    self.discard();
                    ci.cancel();
                }
            } else {
                // Void immediately — discard without inserting
                self.discard();
                ci.cancel();
            }
            return;
        }
    }
}
