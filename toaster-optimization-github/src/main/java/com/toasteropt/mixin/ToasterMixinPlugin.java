package com.toasteropt.mixin;

import net.fabricmc.loader.api.FabricLoader;
import org.objectweb.asm.tree.ClassNode;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;

import java.util.List;
import java.util.Set;

/**
 * Handles optional mod compatibility:
 * - Disables SodiumOptionsGuiMixin when Sodium is NOT installed (so Toaster Optimization runs standalone!)
 * - Disables FastMathMixin when Lithium IS installed (to avoid conflict with Lithium's CompactSineLUT)
 */
public class ToasterMixinPlugin implements IMixinConfigPlugin {
    private boolean sodiumLoaded;
    private boolean lithiumLoaded;

    @Override
    public void onLoad(String mixinPackage) {
        FabricLoader loader = FabricLoader.getInstance();
        this.sodiumLoaded = loader.isModLoaded("sodium");
        this.lithiumLoaded = loader.isModLoaded("lithium");
    }

    @Override
    public String getRefMapperConfig() {
        return null;
    }

    @Override
    public boolean shouldApplyMixin(String targetClassName, String mixinClassName) {
        if (!sodiumLoaded && mixinClassName.endsWith("SodiumOptionsGuiMixin")) {
            return false;
        }
        if (lithiumLoaded && mixinClassName.endsWith("FastMathMixin")) {
            return false;
        }
        return true;
    }

    @Override
    public void acceptTargets(Set<String> myTargets, Set<String> otherTargets) {}

    @Override
    public List<String> getMixins() {
        return null;
    }

    @Override
    public void preApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {}

    @Override
    public void postApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {}
}
