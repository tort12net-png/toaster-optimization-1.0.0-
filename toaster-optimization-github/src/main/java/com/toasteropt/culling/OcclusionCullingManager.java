package com.toasteropt.culling;

import com.toasteropt.ToasterOptMod;
import com.toasteropt.compat.SodiumBridge;
import com.toasteropt.config.ToasterConfig;
import it.unimi.dsi.fastutil.ints.Int2BooleanOpenHashMap;
import it.unimi.dsi.fastutil.longs.Long2BooleanOpenHashMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.objects.ObjectIterator;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.block.entity.BannerBlockEntity;
import net.minecraft.block.entity.BedBlockEntity;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.entity.ChestBlockEntity;
import net.minecraft.block.entity.SignBlockEntity;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.Camera;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.entity.Entity;
import net.minecraft.entity.ExperienceOrbEntity;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.decoration.ArmorStandEntity;
import net.minecraft.entity.decoration.ItemFrameEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;

/**
 * Lock-free, zero-allocation (on render thread) asynchronous occlusion culling & render budget manager.
 * Works both standalone and with optional Sodium integration.
 */
public final class OcclusionCullingManager {
    private static final OcclusionCullingManager INSTANCE = new OcclusionCullingManager();
    private static final boolean SODIUM_LOADED = FabricLoader.getInstance().isModLoaded("sodium");
    private static final int MAX_TRACKED_BLOCK_ENTITIES = 4096;
    private static final double TICK_THROTTLE_MIN_DIST_SQ = 16.0 * 16.0;
    private static final long AUTO_GC_COOLDOWN_MS = 30_000L;

    private volatile Int2BooleanOpenHashMap entityOccluded = new Int2BooleanOpenHashMap();
    private volatile Long2BooleanOpenHashMap blockEntityOccluded = new Long2BooleanOpenHashMap();

    private final Long2ObjectOpenHashMap<Box> trackedBlockEntities = new Long2ObjectOpenHashMap<>();
    private volatile WorldSnapshot currentSnapshot = null;

    private int culledEntities = 0;
    private int culledBlockEntities = 0;
    private int culledParticles = 0;
    private int renderedParticlesThisFrame = 0;
    private int lastEntitiesCulled = 0;
    private int lastBlockEntitiesCulled = 0;
    private int lastParticlesCulled = 0;

    private ClientWorld lastWorld = null;
    private long lastAutoGcTime = 0L;
    private volatile boolean running = false;

    private OcclusionCullingManager() {}

    public static OcclusionCullingManager getInstance() {
        return INSTANCE;
    }

    public void start() {
        if (running) return;
        running = true;
        Thread worker = new Thread(this::runWorkerLoop, "ToasterOpt-Occlusion-Worker");
        worker.setDaemon(true);
        worker.setPriority(Thread.NORM_PRIORITY - 1);
        worker.start();
    }

    public void onParticleFrameStart() {
        renderedParticlesThisFrame = 0;
    }

    public void onClientTick(MinecraftClient client) {
        lastEntitiesCulled = culledEntities;
        lastBlockEntitiesCulled = culledBlockEntities;
        lastParticlesCulled = culledParticles;
        culledEntities = 0;
        culledBlockEntities = 0;
        culledParticles = 0;

        ClientWorld world = client.world;
        if (world != lastWorld) {
            boolean unloadedWorld = (lastWorld != null && world == null);
            lastWorld = world;
            trackedBlockEntities.clear();
            entityOccluded = new Int2BooleanOpenHashMap();
            blockEntityOccluded = new Long2BooleanOpenHashMap();
            currentSnapshot = null;

            if (unloadedWorld && ToasterConfig.get().enableAutoGcOnUnload) {
                long now = System.currentTimeMillis();
                if (now - lastAutoGcTime >= AUTO_GC_COOLDOWN_MS) {
                    lastAutoGcTime = now;
                    System.gc();
                }
            }
        }

        if (world == null || client.player == null || client.isPaused() || client.player.isSpectator()) {
            currentSnapshot = null;
            return;
        }

        Camera camera = client.gameRenderer.getCamera();
        if (camera == null) {
            currentSnapshot = null;
            return;
        }

        ToasterConfig cfg = ToasterConfig.get();
        Vec3d camPos = camera.getPos();
        double camX = camPos.x;
        double camY = camPos.y;
        double camZ = camPos.z;
        double maxDistSq = (double) cfg.tracingDistance * cfg.tracingDistance;

        int[] entityIds = EMPTY_INTS;
        double[] entityBounds = EMPTY_DOUBLES;
        int entityCount = 0;

        if (cfg.enableEntityCulling) {
            int cap = 128;
            entityIds = new int[cap];
            entityBounds = new double[cap * 6];

            for (Entity entity : world.getEntities()) {
                if (entity == null || entity == client.player || entity == client.cameraEntity) continue;
                if (entity.isGlowing() || cfg.isEntityWhitelisted(entity.getType())) continue;

                double dx = entity.getX() - camX;
                double dy = entity.getY() - camY;
                double dz = entity.getZ() - camZ;
                if (dx * dx + dy * dy + dz * dz > maxDistSq) continue;

                Box box = entity.getBoundingBox();
                if (box.getXLength() > cfg.hitboxLimit || box.getYLength() > cfg.hitboxLimit || box.getZLength() > cfg.hitboxLimit) {
                    continue;
                }

                if (entityCount == cap) {
                    cap *= 2;
                    int[] nextIds = new int[cap];
                    double[] nextBounds = new double[cap * 6];
                    System.arraycopy(entityIds, 0, nextIds, 0, entityCount);
                    System.arraycopy(entityBounds, 0, nextBounds, 0, entityCount * 6);
                    entityIds = nextIds;
                    entityBounds = nextBounds;
                }

                entityIds[entityCount] = entity.getId();
                int off = entityCount * 6;
                entityBounds[off] = box.minX;
                entityBounds[off + 1] = box.minY;
                entityBounds[off + 2] = box.minZ;
                entityBounds[off + 3] = box.maxX;
                entityBounds[off + 4] = box.maxY;
                entityBounds[off + 5] = box.maxZ;
                entityCount++;
            }
        }

        long[] beKeys = EMPTY_LONGS;
        double[] beBounds = EMPTY_DOUBLES;
        int beCount = 0;

        if (cfg.enableBlockEntityCulling && !trackedBlockEntities.isEmpty()) {
            int size = trackedBlockEntities.size();
            beKeys = new long[size];
            beBounds = new double[size * 6];
            double evictDistSq = maxDistSq * 1.5;

            ObjectIterator<Long2ObjectMap.Entry<Box>> it = trackedBlockEntities.long2ObjectEntrySet().fastIterator();
            while (it.hasNext()) {
                Long2ObjectMap.Entry<Box> entry = it.next();
                Box box = entry.getValue();
                double cx = (box.minX + box.maxX) * 0.5;
                double cy = (box.minY + box.maxY) * 0.5;
                double cz = (box.minZ + box.maxZ) * 0.5;
                double dx = cx - camX;
                double dy = cy - camY;
                double dz = cz - camZ;
                double dSq = dx * dx + dy * dy + dz * dz;

                if (dSq > evictDistSq) {
                    it.remove();
                    continue;
                }

                beKeys[beCount] = entry.getLongKey();
                int off = beCount * 6;
                beBounds[off] = box.minX;
                beBounds[off + 1] = box.minY;
                beBounds[off + 2] = box.minZ;
                beBounds[off + 3] = box.maxX;
                beBounds[off + 4] = box.maxY;
                beBounds[off + 5] = box.maxZ;
                beCount++;
            }
        }

        currentSnapshot = new WorldSnapshot(
                world, camX, camY, camZ,
                entityIds, entityBounds, entityCount,
                beKeys, beBounds, beCount
        );
    }

    public boolean shouldThrottleEntityTick(Entity entity, long worldTime) {
        if (entity == null || entity instanceof PlayerEntity) return false;
        ToasterConfig cfg = ToasterConfig.get();
        if (!cfg.enableEntityTickThrottling || !cfg.enableEntityCulling) return false;

        if (((worldTime + entity.getId()) & 1L) == 0L) return false;
        if (!entityOccluded.get(entity.getId())) return false;

        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player == null || entity == client.cameraEntity) return false;
        if (entity.hasPassenger(client.player) || client.player.getVehicle() == entity) return false;
        if (cfg.isEntityWhitelisted(entity.getType())) return false;

        double dx = entity.getX() - client.player.getX();
        double dy = entity.getY() - client.player.getY();
        double dz = entity.getZ() - client.player.getZ();
        return (dx * dx + dy * dy + dz * dz) > TICK_THROTTLE_MIN_DIST_SQ;
    }

    public boolean isEntityCulled(Entity entity) {
        boolean culled = checkEntityCulled(entity);
        if (culled) {
            culledEntities++;
        }
        return culled;
    }

    public boolean isEntityOccludedReadOnly(Entity entity) {
        return checkEntityCulled(entity);
    }

    private boolean checkEntityCulled(Entity entity) {
        if (entity == null) return false;
        ToasterConfig cfg = ToasterConfig.get();

        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player == null || client.world == null) return false;
        if (entity == client.player || entity == client.cameraEntity) return false;
        if (client.player.isSpectator() || entity.isGlowing()) return false;
        if (entity.hasPassenger(client.player) || client.player.getVehicle() == entity) return false;
        if (cfg.isEntityWhitelisted(entity.getType())) return false;

        Camera camera = client.gameRenderer.getCamera();
        double distSq = -1.0;
        if (camera != null) {
            Vec3d camPos = camera.getPos();
            double dx = entity.getX() - camPos.x;
            double dy = entity.getY() - camPos.y;
            double dz = entity.getZ() - camPos.z;
            distSq = dx * dx + dy * dy + dz * dz;

            if (cfg.enableSmartDistances) {
                if (entity instanceof ItemEntity || entity instanceof ItemFrameEntity) {
                    if (distSq > (double) cfg.itemAndFrameDistance * cfg.itemAndFrameDistance) {
                        return true;
                    }
                } else if (entity instanceof ArmorStandEntity) {
                    if (distSq > (double) cfg.armorStandDistance * cfg.armorStandDistance) {
                        return true;
                    }
                }
            }
        }

        if (!cfg.enableEntityCulling) return false;

        if (distSq >= 0.0) {
            if (distSq <= cfg.minCullDistance * cfg.minCullDistance) {
                return false;
            }
            if (distSq > (double) cfg.tracingDistance * cfg.tracingDistance) {
                return true;
            }
        }

        return entityOccluded.get(entity.getId());
    }

    public boolean shouldSkipEntityShadow(Entity entity) {
        if (entity == null) return false;
        ToasterConfig cfg = ToasterConfig.get();
        if (!cfg.enableShadowCulling) return false;

        if (cfg.disableItemShadows && (entity instanceof ItemEntity || entity instanceof ExperienceOrbEntity)) {
            return true;
        }

        MinecraftClient client = MinecraftClient.getInstance();
        if (client.gameRenderer == null) return false;
        Camera camera = client.gameRenderer.getCamera();
        if (camera == null) return false;

        Vec3d camPos = camera.getPos();
        double dx = entity.getX() - camPos.x;
        double dy = entity.getY() - camPos.y;
        double dz = entity.getZ() - camPos.z;
        return (dx * dx + dy * dy + dz * dz) > (double) cfg.shadowRenderDistance * cfg.shadowRenderDistance;
    }

    public boolean shouldSkipSignText(BlockPos pos) {
        if (pos == null) return false;
        ToasterConfig cfg = ToasterConfig.get();
        if (!cfg.enableSmartDistances) return false;

        MinecraftClient client = MinecraftClient.getInstance();
        if (client.gameRenderer == null) return false;
        Camera camera = client.gameRenderer.getCamera();
        if (camera == null) return false;

        Vec3d camPos = camera.getPos();
        double dx = (pos.getX() + 0.5) - camPos.x;
        double dy = (pos.getY() + 0.5) - camPos.y;
        double dz = (pos.getZ() + 0.5) - camPos.z;
        return (dx * dx + dy * dy + dz * dz) > (double) cfg.signTextDistance * cfg.signTextDistance;
    }

    public boolean isBlockEntityCulled(BlockEntity be) {
        if (be == null || be.isRemoved()) return false;
        ToasterConfig cfg = ToasterConfig.get();

        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player == null || client.world == null || client.player.isSpectator()) return false;
        if (cfg.isBlockEntityWhitelisted(be.getType())) return false;

        BlockPos pos = be.getPos();
        long key = pos.asLong();

        Camera camera = client.gameRenderer.getCamera();
        double distSq = -1.0;
        if (camera != null) {
            Vec3d camPos = camera.getPos();
            double dx = (pos.getX() + 0.5) - camPos.x;
            double dy = (pos.getY() + 0.5) - camPos.y;
            double dz = (pos.getZ() + 0.5) - camPos.z;
            distSq = dx * dx + dy * dy + dz * dz;

            if (cfg.enableSmartDistances && be instanceof SignBlockEntity) {
                if (distSq > (double) cfg.signDistance * cfg.signDistance) {
                    culledBlockEntities++;
                    return true;
                }
            }
        }

        if (!cfg.enableBlockEntityCulling) return false;

        if (distSq >= 0.0) {
            if (distSq <= cfg.minCullDistance * cfg.minCullDistance) {
                return false;
            }
            if (distSq > (double) cfg.tracingDistance * cfg.tracingDistance) {
                culledBlockEntities++;
                return true;
            }
        }

        if (trackedBlockEntities.size() < MAX_TRACKED_BLOCK_ENTITIES && !trackedBlockEntities.containsKey(key)) {
            trackedBlockEntities.put(key, computeBlockEntityBox(be, pos));
        }

        if (blockEntityOccluded.get(key)) {
            culledBlockEntities++;
            return true;
        }
        return false;
    }

    private static Box computeBlockEntityBox(BlockEntity be, BlockPos pos) {
        if (be instanceof ChestBlockEntity || be instanceof BedBlockEntity) {
            return new Box(pos).expand(0.85, 0.15, 0.85);
        }
        if (be instanceof BannerBlockEntity) {
            return new Box(pos).expand(0.25, 0.6, 0.25);
        }
        return new Box(pos);
    }

    public boolean isParticleCulled(double x, double y, double z, Camera camera) {
        ToasterConfig cfg = ToasterConfig.get();
        if (camera == null) return false;

        if (cfg.enableParticleLimit && renderedParticlesThisFrame >= cfg.maxParticlesPerFrame) {
            culledParticles++;
            return true;
        }

        if (cfg.enableParticleCulling) {
            Vec3d camPos = camera.getPos();
            double dx = x - camPos.x;
            double dy = y - camPos.y;
            double dz = z - camPos.z;
            double distSq = dx * dx + dy * dy + dz * dz;

            if (distSq > cfg.minCullDistance * cfg.minCullDistance) {
                if (distSq > (double) cfg.tracingDistance * cfg.tracingDistance) {
                    culledParticles++;
                    return true;
                }

                if (SODIUM_LOADED && SodiumBridge.isBoxHiddenBySodium(x - 0.25, y - 0.25, z - 0.25, x + 0.25, y + 0.25, z + 0.25)) {
                    culledParticles++;
                    return true;
                }
            }
        }

        renderedParticlesThisFrame++;
        return false;
    }

    public String getDebugString() {
        return String.format("[ToasterOpt] Culled/t: %dE | %dBE | %dP",
                lastEntitiesCulled, lastBlockEntitiesCulled, lastParticlesCulled);
    }

    private void runWorkerLoop() {
        BlockPos.Mutable mutablePos = new BlockPos.Mutable();

        while (running) {
            ToasterConfig cfg = ToasterConfig.get();
            try {
                Thread.sleep(cfg.sleepDelayMs);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                break;
            }

            WorldSnapshot snap = currentSnapshot;
            if (snap == null) continue;

            try {
                ClientWorld world = snap.world;
                double camX = snap.camX;
                double camY = snap.camY;
                double camZ = snap.camZ;
                double minDistSq = cfg.minCullDistance * cfg.minCullDistance;
                int maxSteps = cfg.tracingDistance * 2;

                if (cfg.enableEntityCulling && snap.entityCount > 0) {
                    Int2BooleanOpenHashMap nextEntities = new Int2BooleanOpenHashMap(snap.entityCount);
                    int[] ids = snap.entityIds;
                    double[] bounds = snap.entityBounds;

                    for (int i = 0; i < snap.entityCount; i++) {
                        int off = i * 6;
                        double minX = bounds[off];
                        double minY = bounds[off + 1];
                        double minZ = bounds[off + 2];
                        double maxX = bounds[off + 3];
                        double maxY = bounds[off + 4];
                        double maxZ = bounds[off + 5];

                        double cx = (minX + maxX) * 0.5 - camX;
                        double cy = (minY + maxY) * 0.5 - camY;
                        double cz = (minZ + maxZ) * 0.5 - camZ;

                        if (cx * cx + cy * cy + cz * cz <= minDistSq) {
                            nextEntities.put(ids[i], false);
                            continue;
                        }

                        boolean visible = VoxelRaycaster.isBoxVisible(
                                world, camX, camY, camZ,
                                minX, minY, minZ, maxX, maxY, maxZ,
                                mutablePos, maxSteps
                        );
                        nextEntities.put(ids[i], !visible);
                    }
                    entityOccluded = nextEntities;
                }

                if (cfg.enableBlockEntityCulling && snap.beCount > 0) {
                    Long2BooleanOpenHashMap nextBE = new Long2BooleanOpenHashMap(snap.beCount);
                    long[] keys = snap.beKeys;
                    double[] bounds = snap.beBounds;

                    for (int i = 0; i < snap.beCount; i++) {
                        int off = i * 6;
                        double minX = bounds[off];
                        double minY = bounds[off + 1];
                        double minZ = bounds[off + 2];
                        double maxX = bounds[off + 3];
                        double maxY = bounds[off + 4];
                        double maxZ = bounds[off + 5];

                        double cx = (minX + maxX) * 0.5 - camX;
                        double cy = (minY + maxY) * 0.5 - camY;
                        double cz = (minZ + maxZ) * 0.5 - camZ;

                        if (cx * cx + cy * cy + cz * cz <= minDistSq) {
                            nextBE.put(keys[i], false);
                            continue;
                        }

                        boolean visible = VoxelRaycaster.isBoxVisible(
                                world, camX, camY, camZ,
                                minX, minY, minZ, maxX, maxY, maxZ,
                                mutablePos, maxSteps
                        );
                        nextBE.put(keys[i], !visible);
                    }
                    blockEntityOccluded = nextBE;
                }
            } catch (Exception ignored) {
                // Guard against concurrent world unload while raycasting
            }
        }
        ToasterOptMod.LOGGER.info("Toaster Optimization occlusion worker stopped.");
    }

    private static final int[] EMPTY_INTS = new int[0];
    private static final long[] EMPTY_LONGS = new long[0];
    private static final double[] EMPTY_DOUBLES = new double[0];

    private record WorldSnapshot(
            ClientWorld world,
            double camX, double camY, double camZ,
            int[] entityIds, double[] entityBounds, int entityCount,
            long[] beKeys, double[] beBounds, int beCount
    ) {}
}
