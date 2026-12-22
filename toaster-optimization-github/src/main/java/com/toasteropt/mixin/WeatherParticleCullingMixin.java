package com.toasteropt.mixin;

import com.toasteropt.config.ToasterConfig;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleManager;
import net.minecraft.client.render.Camera;
import net.minecraft.particle.ParticleEffect;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.util.math.Vec3d;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ParticleManager.class)
public abstract class WeatherParticleCullingMixin {
    @Inject(
            method = "addParticle(Lnet/minecraft/particle/ParticleEffect;DDDDDD)Lnet/minecraft/client/particle/Particle;",
            at = @At("HEAD"),
            cancellable = true
    )
    private void toasteropt$cullRainSplashParticles(
            ParticleEffect parameters, double x, double y, double z,
            double velocityX, double velocityY, double velocityZ,
            CallbackInfoReturnable<Particle> cir
    ) {
        ToasterConfig cfg = ToasterConfig.get();
        if (!cfg.enableWeatherOptimization) return;

        if (parameters.getType() == ParticleTypes.RAIN) {
            MinecraftClient client = MinecraftClient.getInstance();
            if (client.gameRenderer != null) {
                Camera camera = client.gameRenderer.getCamera();
                if (camera != null) {
                    Vec3d camPos = camera.getPos();
                    double dx = x - camPos.x;
                    double dy = y - camPos.y;
                    double dz = z - camPos.z;
                    // Skip distant rain splash particles (> 8 blocks) while preserving rain audio & nearby splashes
                    if (dx * dx + dy * dy + dz * dz > 64.0) {
                        cir.setReturnValue(null);
                    }
                }
            }
        }
    }
}
