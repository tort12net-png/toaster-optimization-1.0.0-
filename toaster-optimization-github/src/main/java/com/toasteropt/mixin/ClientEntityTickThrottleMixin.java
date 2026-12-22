package com.toasteropt.mixin;

import com.toasteropt.culling.OcclusionCullingManager;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientWorld.class)
public abstract class ClientEntityTickThrottleMixin {
    @Inject(method = "tickEntity", at = @At("HEAD"), cancellable = true)
    private void toasteropt$throttleOccludedEntityTick(Entity entity, CallbackInfo ci) {
        ClientWorld self = (ClientWorld) (Object) this;
        if (OcclusionCullingManager.getInstance().shouldThrottleEntityTick(entity, self.getTime())) {
            ci.cancel();
        }
    }
}
