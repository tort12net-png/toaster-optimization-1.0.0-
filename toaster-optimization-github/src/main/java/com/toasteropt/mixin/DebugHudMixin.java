package com.toasteropt.mixin;

import com.toasteropt.config.ToasterConfig;
import com.toasteropt.culling.OcclusionCullingManager;
import net.minecraft.client.gui.hud.DebugHud;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.List;

@Mixin(DebugHud.class)
public abstract class DebugHudMixin {
    @Inject(method = "getLeftText", at = @At("RETURN"))
    private void toasteropt$appendDebugLine(CallbackInfoReturnable<List<String>> cir) {
        if (ToasterConfig.get().showDebugInfo) {
            List<String> list = cir.getReturnValue();
            if (list != null) {
                list.add(OcclusionCullingManager.getInstance().getDebugString());
            }
        }
    }
}
