package com.abytzu.arcanebackpacks.mixin;

import com.abytzu.arcanebackpacks.ArcaneBackpacksCommon;
import com.abytzu.arcanebackpacks.extensions.ArcaneBackpacksPlayer;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.storage.ReadView;
import net.minecraft.storage.WriteView;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * @author Abytzu
 */
@Mixin(PlayerEntity.class)
public class PlayerMixin implements ArcaneBackpacksPlayer {

    private List<ItemStack> backpacks;

    /**
     * Inject at HEAD of onDeath so we run BEFORE Trinkets processes its death drops.
     * This removes backpacks from both the regular inventory and Trinket slots,
     * saving them for restoration on respawn.
     */
    @Inject(method = "onDeath", at = @At("HEAD"))
    private void onDeath(DamageSource source, CallbackInfo ci) {
        ArcaneBackpacksCommon.onPlayerDeath((PlayerEntity)(Object)this);
    }

    @Inject(method = "writeCustomData", at = @At("TAIL"))
    private void writeCustomData(WriteView view, CallbackInfo ci) {
        if (this.backpacks != null && !this.backpacks.isEmpty()) {
            int[] backpackIds = new int[this.backpacks.size()];
            for (int i = 0; i < this.backpacks.size(); i++) {
                ItemStack stack = this.backpacks.get(i);
                backpackIds[i] = stack.contains(com.abytzu.arcanebackpacks.BackpackItem.INVENTORY_ID)
                    ? stack.get(com.abytzu.arcanebackpacks.BackpackItem.INVENTORY_ID)
                    : -1;
            }
            view.putIntArray("arcanebackpacks:backpacks", backpackIds);
        }
    }

    @Inject(method = "readCustomData", at = @At("TAIL"))
    private void readCustomData(ReadView view, CallbackInfo ci) {
        Optional<int[]> backpackIds = view.getOptionalIntArray("arcanebackpacks:backpacks");
        if (backpackIds.isPresent()) {
            int[] ids = backpackIds.get();
            this.backpacks = new ArrayList<>(ids.length);
            for (int ignored : ids)
                this.backpacks.add(ItemStack.EMPTY);
            if (this.backpacks.isEmpty())
                this.backpacks = null;
        }
    }

    @Override
    public void setBackpacks(List<ItemStack> backpacks) {
        this.backpacks = backpacks == null || backpacks.isEmpty() ? null : backpacks;
    }

    @Override
    public List<ItemStack> getBackpacks() { return this.backpacks; }
}
