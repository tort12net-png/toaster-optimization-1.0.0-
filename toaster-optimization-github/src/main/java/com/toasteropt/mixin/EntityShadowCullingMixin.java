package com.toasteropt.mixin;

import com.toasteropt.culling.OcclusionCullingManager;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.EntityRenderDispatcher;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.Entity;
import net.minecraft.world.WorldView;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(EntityRenderDispatcher.class)
public abstract class EntityShadowCullingMixin {
    @Inject(method = "renderShadow", at = @At("HEAD"), cancellable = true)
    private static void toasteropt$cullEntityShadow(
            MatrixStack matrices, VertexConsumerProvider vertexConsumers, Entity entity,
            float opacity, float tickDelta, WorldView world, float radius, CallbackInfo ci
    ) {
        if (OcclusionCullingManager.getInstance().shouldSkipEntityShadow(entity)) {
            ci.cancel();
        }
    }
}
