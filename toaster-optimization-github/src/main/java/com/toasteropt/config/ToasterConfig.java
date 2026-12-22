package com.toasteropt.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.toasteropt.ToasterOptMod;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.block.entity.BlockEntityType;
import net.minecraft.entity.EntityType;
import net.minecraft.registry.Registries;
import net.minecraft.util.Identifier;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Collections;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Set;

public class ToasterConfig {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path CONFIG_PATH = FabricLoader.getInstance().getConfigDir().resolve("toasteropt.json");

    private static ToasterConfig instance = new ToasterConfig();

    // Occlusion Culling
    public boolean enableEntityCulling = true;
    public boolean enableBlockEntityCulling = true;
    public boolean enableParticleCulling = true;
    public boolean enableNametagCulling = true;
    public boolean enableEntityTickThrottling = true;
    public boolean showDebugInfo = true;

    public int tracingDistance = 128;
    public double minCullDistance = 4.0;
    public double hitboxLimit = 50.0;
    public int sleepDelayMs = 10;

    // Smart distance limits for heavy objects (even in line of sight)
    public boolean enableSmartDistances = true;
    public int itemAndFrameDistance = 48;
    public int armorStandDistance = 64;
    public int signDistance = 48;
    public int signTextDistance = 20;

    // Entity shadow optimization
    public boolean enableShadowCulling = true;
    public boolean disableItemShadows = true;
    public int shadowRenderDistance = 24;

    // Per-frame particle budget & weather/glint/math/memory optimizations
    public boolean enableParticleLimit = true;
    public int maxParticlesPerFrame = 1500;
    public boolean enableWeatherOptimization = true;
    public boolean disableArmorGlint = false;
    public boolean enableFastMath = true;
    public boolean enableAutoGcOnUnload = true;

    // Built-in Dynamic FPS when window is unfocused
    public boolean enableDynamicFps = true;
    public int unfocusedFpsLimit = 15;

    public Set<String> entityWhitelist = new HashSet<>(List.of(
            "minecraft:ender_dragon",
            "minecraft:wither",
            "minecraft:player"
    ));

    public Set<String> blockEntityWhitelist = new HashSet<>(List.of(
            "minecraft:beacon",
            "minecraft:end_gateway",
            "minecraft:end_portal",
            "minecraft:structure_block"
    ));

    private transient Set<EntityType<?>> compiledEntityWhitelist;
    private transient Set<BlockEntityType<?>> compiledBlockEntityWhitelist;

    public static ToasterConfig get() {
        return instance;
    }

    public boolean isEntityWhitelisted(EntityType<?> type) {
        Set<EntityType<?>> set = compiledEntityWhitelist;
        if (set == null) {
            set = Collections.newSetFromMap(new IdentityHashMap<>());
            for (String raw : entityWhitelist) {
                Identifier id = Identifier.tryParse(raw);
                if (id != null && Registries.ENTITY_TYPE.containsId(id)) {
                    set.add(Registries.ENTITY_TYPE.get(id));
                }
            }
            compiledEntityWhitelist = set;
        }
        return set.contains(type);
    }

    public boolean isBlockEntityWhitelisted(BlockEntityType<?> type) {
        Set<BlockEntityType<?>> set = compiledBlockEntityWhitelist;
        if (set == null) {
            set = Collections.newSetFromMap(new IdentityHashMap<>());
            for (String raw : blockEntityWhitelist) {
                Identifier id = Identifier.tryParse(raw);
                if (id != null && Registries.BLOCK_ENTITY_TYPE.containsId(id)) {
                    set.add(Registries.BLOCK_ENTITY_TYPE.get(id));
                }
            }
            compiledBlockEntityWhitelist = set;
        }
        return set.contains(type);
    }

    public void invalidateCompiledWhitelists() {
        this.compiledEntityWhitelist = null;
        this.compiledBlockEntityWhitelist = null;
    }

    public static void load() {
        if (Files.exists(CONFIG_PATH)) {
            try {
                String json = Files.readString(CONFIG_PATH);
                ToasterConfig loaded = GSON.fromJson(json, ToasterConfig.class);
                if (loaded != null) {
                    if (loaded.entityWhitelist == null) loaded.entityWhitelist = new HashSet<>();
                    if (loaded.blockEntityWhitelist == null) loaded.blockEntityWhitelist = new HashSet<>();
                    loaded.tracingDistance = Math.max(32, Math.min(256, loaded.tracingDistance));
                    loaded.sleepDelayMs = Math.max(2, Math.min(100, loaded.sleepDelayMs));
                    loaded.minCullDistance = Math.max(1.0, Math.min(32.0, loaded.minCullDistance));
                    loaded.itemAndFrameDistance = Math.max(16, Math.min(128, loaded.itemAndFrameDistance));
                    loaded.armorStandDistance = Math.max(16, Math.min(128, loaded.armorStandDistance));
                    loaded.signDistance = Math.max(16, Math.min(128, loaded.signDistance));
                    loaded.signTextDistance = Math.max(8, Math.min(64, loaded.signTextDistance));
                    loaded.shadowRenderDistance = Math.max(8, Math.min(64, loaded.shadowRenderDistance));
                    loaded.maxParticlesPerFrame = Math.max(250, Math.min(4000, loaded.maxParticlesPerFrame));
                    loaded.unfocusedFpsLimit = Math.max(5, Math.min(60, loaded.unfocusedFpsLimit));
                    loaded.invalidateCompiledWhitelists();
                    instance = loaded;
                }
            } catch (Exception e) {
                ToasterOptMod.LOGGER.warn("Failed to load toasteropt.json, using defaults", e);
                instance = new ToasterConfig();
            }
        }
        save();
    }

    public static void save() {
        instance.invalidateCompiledWhitelists();
        try {
            Files.createDirectories(CONFIG_PATH.getParent());
            Files.writeString(CONFIG_PATH, GSON.toJson(instance));
        } catch (IOException e) {
            ToasterOptMod.LOGGER.warn("Failed to save toasteropt.json", e);
        }
    }
}
