package com.toasteropt.mixin;

import com.toasteropt.config.ToasterConfig;
import net.minecraft.util.math.MathHelper;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Compact 4096-entry L1-cache-friendly sine/cosine lookup table (Riven LUT).
 * Automatically disabled by SodiumPlusMixinPlugin when Lithium is installed.
 */
@Mixin(MathHelper.class)
public abstract class FastMathMixin {
    @Unique
    private static final int LUT_BITS = 12;
    @Unique
    private static final int LUT_SIZE = 1 << LUT_BITS;
    @Unique
    private static final int LUT_MASK = LUT_SIZE - 1;
    @Unique
    private static final float RAD_TO_INDEX = LUT_SIZE / (float) (Math.PI * 2.0);
    @Unique
    private static final int COS_OFFSET = LUT_SIZE >> 2;
    @Unique
    private static final float[] FAST_SIN = new float[LUT_SIZE];

    static {
        for (int i = 0; i < LUT_SIZE; i++) {
            FAST_SIN[i] = (float) Math.sin((i + 0.5f) / LUT_SIZE * (Math.PI * 2.0));
        }
        FAST_SIN[0] = 0.0f;
        FAST_SIN[COS_OFFSET] = 1.0f;
        FAST_SIN[COS_OFFSET * 2] = 0.0f;
        FAST_SIN[COS_OFFSET * 3] = -1.0f;
    }

    @Inject(method = "sin", at = @At("HEAD"), cancellable = true)
    private static void toasteropt$fastSin(float value, CallbackInfoReturnable<Float> cir) {
        if (ToasterConfig.get().enableFastMath) {
            cir.setReturnValue(FAST_SIN[(int) (value * RAD_TO_INDEX) & LUT_MASK]);
        }
    }

    @Inject(method = "cos", at = @At("HEAD"), cancellable = true)
    private static void toasteropt$fastCos(float value, CallbackInfoReturnable<Float> cir) {
        if (ToasterConfig.get().enableFastMath) {
            cir.setReturnValue(FAST_SIN[((int) (value * RAD_TO_INDEX) + COS_OFFSET) & LUT_MASK]);
        }
    }
}
