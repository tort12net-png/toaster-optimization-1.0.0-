package com.toasteropt;

import com.toasteropt.config.ToasterConfig;
import com.toasteropt.culling.OcclusionCullingManager;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.loader.api.FabricLoader;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class ToasterOptMod implements ClientModInitializer {
    public static final String MOD_ID = "toasteropt";
    public static final Logger LOGGER = LoggerFactory.getLogger("ToasterOptimization");

    @Override
    public void onInitializeClient() {
        ToasterConfig.load();
        OcclusionCullingManager.getInstance().start();
        boolean sodium = FabricLoader.getInstance().isModLoaded("sodium");
        LOGGER.info("Toaster Optimization initialized (Sodium integration: {}, zero Fabric API required).", sodium ? "active" : "standalone");
    }
}
