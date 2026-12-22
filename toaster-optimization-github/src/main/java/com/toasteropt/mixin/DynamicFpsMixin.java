package com.toasteropt.mixin;

import com.toasteropt.config.ToasterConfig;
import net.minecraft.client.MinecraftClient;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(MinecraftClient.class)
public abstract class DynamicFpsMixin {
    @Shadow
    public abstract boolean isWindowFocused();

    @Inject(method = "getFramerateLimit", at = @At("RETURN"), cancellable = true)
    private void toasteropt$limitUnfocusedFps(CallbackInfoReturnable<Integer> cir) {
        ToasterConfig cfg = ToasterConfig.get();
        if (cfg.enableDynamicFps && !this.isWindowFocused()) {
            int current = cir.getReturnValue();
            if (current > cfg.unfocusedFpsLimit) {
                cir.setReturnValue(cfg.unfocusedFpsLimit);
            }
        }
    }
}
