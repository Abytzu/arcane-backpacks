package com.abytzu.arcanebackpacks.mixin;

import com.abytzu.arcanebackpacks.BackpackItem;
import com.abytzu.arcanebackpacks.ArcaneBackpacksConfig;
import net.minecraft.entity.ItemEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * @author Abytzu
 */
@Mixin(ItemEntity.class)
public class ItemEntityMixin {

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
}
