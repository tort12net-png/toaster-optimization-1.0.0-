package com.toasteropt.culling;

import net.minecraft.block.BlockState;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.chunk.WorldChunk;

/**
 * Fast allocation-free 3D Amanatides-Woo voxel DDA raycaster for occlusion culling.
 * Uses adaptive ray count (2 rays for small objects like items/XP, 9 rays for full mobs/chests).
 */
public final class VoxelRaycaster {
    private static final double EPSILON = 1.0E-7;
    private static final double SMALL_BOX_THRESHOLD = 0.65;

    private VoxelRaycaster() {}

    public static boolean isBoxVisible(
            ClientWorld world,
            double camX, double camY, double camZ,
            double rawMinX, double rawMinY, double rawMinZ,
            double rawMaxX, double rawMaxY, double rawMaxZ,
            BlockPos.Mutable mutablePos,
            int maxSteps
    ) {
        double minX = rawMinX - 0.1;
        double minY = rawMinY - 0.1;
        double minZ = rawMinZ - 0.1;
        double maxX = rawMaxX + 0.1;
        double maxY = rawMaxY + 0.1;
        double maxZ = rawMaxZ + 0.1;

        if (camX >= minX && camX <= maxX && camY >= minY && camY <= maxY && camZ >= minZ && camZ <= maxZ) {
            return true;
        }

        double midX = (minX + maxX) * 0.5;
        double midY = (minY + maxY) * 0.5;
        double midZ = (minZ + maxZ) * 0.5;

        if (hasLineOfSight(world, camX, camY, camZ, midX, midY, midZ, mutablePos, maxSteps)) {
            return true;
        }

        if ((rawMaxX - rawMinX) <= SMALL_BOX_THRESHOLD
                && (rawMaxY - rawMinY) <= SMALL_BOX_THRESHOLD
                && (rawMaxZ - rawMinZ) <= SMALL_BOX_THRESHOLD) {
            return hasLineOfSight(world, camX, camY, camZ, midX, maxY, midZ, mutablePos, maxSteps);
        }

        if (hasLineOfSight(world, camX, camY, camZ, minX, maxY, minZ, mutablePos, maxSteps)) return true;
        if (hasLineOfSight(world, camX, camY, camZ, maxX, maxY, minZ, mutablePos, maxSteps)) return true;
        if (hasLineOfSight(world, camX, camY, camZ, minX, maxY, maxZ, mutablePos, maxSteps)) return true;
        if (hasLineOfSight(world, camX, camY, camZ, maxX, maxY, maxZ, mutablePos, maxSteps)) return true;

        if (hasLineOfSight(world, camX, camY, camZ, minX, minY, minZ, mutablePos, maxSteps)) return true;
        if (hasLineOfSight(world, camX, camY, camZ, maxX, minY, minZ, mutablePos, maxSteps)) return true;
        if (hasLineOfSight(world, camX, camY, camZ, minX, minY, maxZ, mutablePos, maxSteps)) return true;
        if (hasLineOfSight(world, camX, camY, camZ, maxX, minY, maxZ, mutablePos, maxSteps)) return true;

        return false;
    }

    public static boolean hasLineOfSight(
            ClientWorld world,
            double startX, double startY, double startZ,
            double endX, double endY, double endZ,
            BlockPos.Mutable mutablePos,
            int maxSteps
    ) {
        int x = MathHelper.floor(startX);
        int y = MathHelper.floor(startY);
        int z = MathHelper.floor(startZ);

        int endBlockX = MathHelper.floor(endX);
        int endBlockY = MathHelper.floor(endY);
        int endBlockZ = MathHelper.floor(endZ);

        if (x == endBlockX && y == endBlockY && z == endBlockZ) {
            return true;
        }

        double dx = endX - startX;
        double dy = endY - startY;
        double dz = endZ - startZ;

        int stepX = dx > 0 ? 1 : (dx < 0 ? -1 : 0);
        int stepY = dy > 0 ? 1 : (dy < 0 ? -1 : 0);
        int stepZ = dz > 0 ? 1 : (dz < 0 ? -1 : 0);

        double tDeltaX = Math.abs(dx) > EPSILON ? Math.abs(1.0 / dx) : Double.MAX_VALUE;
        double tDeltaY = Math.abs(dy) > EPSILON ? Math.abs(1.0 / dy) : Double.MAX_VALUE;
        double tDeltaZ = Math.abs(dz) > EPSILON ? Math.abs(1.0 / dz) : Double.MAX_VALUE;

        double tMaxX = stepX > 0 ? (x + 1.0 - startX) * tDeltaX : (stepX < 0 ? (startX - x) * tDeltaX : Double.MAX_VALUE);
        double tMaxY = stepY > 0 ? (y + 1.0 - startY) * tDeltaY : (stepY < 0 ? (startY - y) * tDeltaY : Double.MAX_VALUE);
        double tMaxZ = stepZ > 0 ? (z + 1.0 - startZ) * tDeltaZ : (stepZ < 0 ? (startZ - z) * tDeltaZ : Double.MAX_VALUE);

        int cachedChunkX = Integer.MIN_VALUE;
        int cachedChunkZ = Integer.MIN_VALUE;
        WorldChunk cachedChunk = null;

        int bottomY = world.getBottomY();
        int topY = world.getTopY();

        for (int step = 0; step < maxSteps; step++) {
            if (tMaxX < tMaxY) {
                if (tMaxX < tMaxZ) {
                    x += stepX;
                    tMaxX += tDeltaX;
                } else {
                    z += stepZ;
                    tMaxZ += tDeltaZ;
                }
            } else {
                if (tMaxY < tMaxZ) {
                    y += stepY;
                    tMaxY += tDeltaY;
                } else {
                    z += stepZ;
                    tMaxZ += tDeltaZ;
                }
            }

            if (x == endBlockX && y == endBlockY && z == endBlockZ) {
                return true;
            }

            if (y < bottomY || y >= topY) {
                continue;
            }

            int cx = x >> 4;
            int cz = z >> 4;
            if (cx != cachedChunkX || cz != cachedChunkZ) {
                cachedChunkX = cx;
                cachedChunkZ = cz;
                cachedChunk = world.getChunkManager().getWorldChunk(cx, cz);
            }

            if (cachedChunk == null) {
                return true;
            }

            mutablePos.set(x, y, z);
            BlockState state = cachedChunk.getBlockState(mutablePos);
            if (state.isAir()) {
                continue;
            }
            try {
                if (state.isOpaqueFullCube(world, mutablePos)) {
                    return false;
                }
            } catch (Exception ignored) {
                // Treat non-thread-safe modded blocks as non-occluding
            }
        }

        return true;
    }
}
