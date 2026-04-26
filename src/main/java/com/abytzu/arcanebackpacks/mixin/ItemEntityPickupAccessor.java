package com.abytzu.arcanebackpacks.mixin;

import net.minecraft.entity.ItemEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/**
 * Exposes ItemEntity.pickupDelay (which IS the intermediary name —
 * the field was never obfuscated in MC source).
 */
@Mixin(ItemEntity.class)
public interface ItemEntityPickupAccessor {
    @Accessor("pickupDelay")
    int arcanebackpacks_getPickupDelay();
}
