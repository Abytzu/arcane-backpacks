package com.abytzu.arcanebackpacks.mixin;

import com.abytzu.arcanebackpacks.storage.BackpackStorageManager;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.ProgressListener;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * @author Abytzu
 */
@Mixin(ServerWorld.class)
public class ServerLevelMixin {

    @Inject(
        method = "save",
        at = @At("TAIL")
    )
    private void save(ProgressListener progressListener, boolean bl, boolean bl2, CallbackInfo ci){
        if(!bl2)
            //noinspection DataFlowIssue
            BackpackStorageManager.onLevelSave((ServerWorld)(Object)this);
    }
}
