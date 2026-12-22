package com.toasteropt.mixin;

import com.toasteropt.culling.OcclusionCullingManager;
import net.minecraft.client.particle.BillboardParticle;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.world.ClientWorld;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = BillboardParticle.class, priority = 900)
public abstract class BillboardParticleCullingMixin extends Particle {
    protected BillboardParticleCullingMixin(ClientWorld world, double x, double y, double z) {
        super(world, x, y, z);
    }

    @Inject(method = "buildGeometry", at = @At("HEAD"), cancellable = true)
    private void toasteropt$cullParticle(VertexConsumer vertexConsumer, Camera camera, float tickDelta, CallbackInfo ci) {
        if (OcclusionCullingManager.getInstance().isParticleCulled(this.x, this.y, this.z, camera)) {
            ci.cancel();
        }
    }
}
