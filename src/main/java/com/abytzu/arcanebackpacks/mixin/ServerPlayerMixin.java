package com.abytzu.arcanebackpacks.mixin;

import com.abytzu.arcanebackpacks.ArcaneBackpacksCommon;
import net.minecraft.server.network.ServerPlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * @author Abytzu
 */
@Mixin(ServerPlayerEntity.class)
public class ServerPlayerMixin {

    @Inject(
        method = "copyFrom",
        at = @At("TAIL")
    )
    private void onCopyFrom(ServerPlayerEntity oldPlayer, boolean alive, CallbackInfo ci){
        //noinspection DataFlowIssue
        ServerPlayerEntity player = (ServerPlayerEntity)(Object)this;
        ArcaneBackpacksCommon.onPlayerClone(player, oldPlayer);
    }
}
