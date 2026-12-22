package com.toasteropt.mixin;

import com.toasteropt.config.ToasterConfig;
import net.minecraft.client.render.item.ItemRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(ItemRenderer.class)
public abstract class ArmorGlintCullingMixin {
    @ModifyVariable(method = "getArmorGlintConsumer", at = @At("HEAD"), argsOnly = true, ordinal = 1)
    private static boolean toasteropt$disableArmorGlint(boolean glint) {
        return glint && !ToasterConfig.get().disableArmorGlint;
    }
}
