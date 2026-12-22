package com.toasteropt.compat;

import me.jellysquid.mods.sodium.client.render.SodiumWorldRenderer;

/**
 * Isolated optional bridge to Sodium. Only loaded by JVM when Sodium is installed.
 */
public final class SodiumBridge {
    private SodiumBridge() {}

    public static boolean isBoxHiddenBySodium(double minX, double minY, double minZ, double maxX, double maxY, double maxZ) {
        SodiumWorldRenderer renderer = SodiumWorldRenderer.instanceNullable();
        return renderer != null && !renderer.isBoxVisible(minX, minY, minZ, maxX, maxY, maxZ);
    }
}
