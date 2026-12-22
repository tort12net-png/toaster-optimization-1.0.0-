package com.toasteropt.gui;

import com.google.common.collect.ImmutableList;
import com.toasteropt.config.ToasterConfig;
import me.jellysquid.mods.sodium.client.gui.options.OptionGroup;
import me.jellysquid.mods.sodium.client.gui.options.OptionImpact;
import me.jellysquid.mods.sodium.client.gui.options.OptionImpl;
import me.jellysquid.mods.sodium.client.gui.options.OptionPage;
import me.jellysquid.mods.sodium.client.gui.options.control.SliderControl;
import me.jellysquid.mods.sodium.client.gui.options.control.TickBoxControl;
import me.jellysquid.mods.sodium.client.gui.options.storage.OptionStorage;
import net.minecraft.text.Text;

import java.util.ArrayList;
import java.util.List;

/**
 * Adds a localized "Toaster" tab directly inside Sodium's Video Settings GUI (when Sodium is installed).
 */
public final class ToasterOptionPage {
    private static final OptionStorage<ToasterConfig> STORAGE = new OptionStorage<>() {
        @Override
        public ToasterConfig getData() {
            return ToasterConfig.get();
        }

        @Override
        public void save() {
            ToasterConfig.save();
        }
    };

    private ToasterOptionPage() {}

    public static OptionPage create() {
        List<OptionGroup> groups = new ArrayList<>();

        groups.add(OptionGroup.createBuilder()
                .add(OptionImpl.createBuilder(boolean.class, STORAGE)
                        .setName(Text.translatable("toasteropt.option.entity_culling"))
                        .setTooltip(Text.translatable("toasteropt.option.entity_culling.tooltip"))
                        .setControl(TickBoxControl::new)
                        .setImpact(OptionImpact.HIGH)
                        .setBinding((cfg, val) -> cfg.enableEntityCulling = val, cfg -> cfg.enableEntityCulling)
                        .build())
                .add(OptionImpl.createBuilder(boolean.class, STORAGE)
                        .setName(Text.translatable("toasteropt.option.block_entity_culling"))
                        .setTooltip(Text.translatable("toasteropt.option.block_entity_culling.tooltip"))
                        .setControl(TickBoxControl::new)
                        .setImpact(OptionImpact.HIGH)
                        .setBinding((cfg, val) -> cfg.enableBlockEntityCulling = val, cfg -> cfg.enableBlockEntityCulling)
                        .build())
                .add(OptionImpl.createBuilder(boolean.class, STORAGE)
                        .setName(Text.translatable("toasteropt.option.entity_tick_throttle"))
                        .setTooltip(Text.translatable("toasteropt.option.entity_tick_throttle.tooltip"))
                        .setControl(TickBoxControl::new)
                        .setImpact(OptionImpact.MEDIUM)
                        .setBinding((cfg, val) -> cfg.enableEntityTickThrottling = val, cfg -> cfg.enableEntityTickThrottling)
                        .build())
                .add(OptionImpl.createBuilder(boolean.class, STORAGE)
                        .setName(Text.translatable("toasteropt.option.particle_culling"))
                        .setTooltip(Text.translatable("toasteropt.option.particle_culling.tooltip"))
                        .setControl(TickBoxControl::new)
                        .setImpact(OptionImpact.MEDIUM)
                        .setBinding((cfg, val) -> cfg.enableParticleCulling = val, cfg -> cfg.enableParticleCulling)
                        .build())
                .add(OptionImpl.createBuilder(boolean.class, STORAGE)
                        .setName(Text.translatable("toasteropt.option.nametag_culling"))
                        .setTooltip(Text.translatable("toasteropt.option.nametag_culling.tooltip"))
                        .setControl(TickBoxControl::new)
                        .setImpact(OptionImpact.LOW)
                        .setBinding((cfg, val) -> cfg.enableNametagCulling = val, cfg -> cfg.enableNametagCulling)
                        .build())
                .add(OptionImpl.createBuilder(int.class, STORAGE)
                        .setName(Text.translatable("toasteropt.option.tracing_distance"))
                        .setTooltip(Text.translatable("toasteropt.option.tracing_distance.tooltip"))
                        .setControl(opt -> new SliderControl(opt, 32, 256, 16, v -> Text.translatable("toasteropt.unit.blocks", v)))
                        .setImpact(OptionImpact.MEDIUM)
                        .setBinding((cfg, val) -> cfg.tracingDistance = val, cfg -> cfg.tracingDistance)
                        .build())
                .build());

        groups.add(OptionGroup.createBuilder()
                .add(OptionImpl.createBuilder(boolean.class, STORAGE)
                        .setName(Text.translatable("toasteropt.option.smart_distances"))
                        .setTooltip(Text.translatable("toasteropt.option.smart_distances.tooltip"))
                        .setControl(TickBoxControl::new)
                        .setImpact(OptionImpact.HIGH)
                        .setBinding((cfg, val) -> cfg.enableSmartDistances = val, cfg -> cfg.enableSmartDistances)
                        .build())
                .add(OptionImpl.createBuilder(int.class, STORAGE)
                        .setName(Text.translatable("toasteropt.option.item_frame_distance"))
                        .setTooltip(Text.translatable("toasteropt.option.item_frame_distance.tooltip"))
                        .setControl(opt -> new SliderControl(opt, 16, 128, 8, v -> Text.translatable("toasteropt.unit.blocks", v)))
                        .setImpact(OptionImpact.MEDIUM)
                        .setBinding((cfg, val) -> cfg.itemAndFrameDistance = val, cfg -> cfg.itemAndFrameDistance)
                        .build())
                .add(OptionImpl.createBuilder(int.class, STORAGE)
                        .setName(Text.translatable("toasteropt.option.sign_distance"))
                        .setTooltip(Text.translatable("toasteropt.option.sign_distance.tooltip"))
                        .setControl(opt -> new SliderControl(opt, 16, 128, 8, v -> Text.translatable("toasteropt.unit.blocks", v)))
                        .setImpact(OptionImpact.MEDIUM)
                        .setBinding((cfg, val) -> cfg.signDistance = val, cfg -> cfg.signDistance)
                        .build())
                .add(OptionImpl.createBuilder(int.class, STORAGE)
                        .setName(Text.translatable("toasteropt.option.sign_text_distance"))
                        .setTooltip(Text.translatable("toasteropt.option.sign_text_distance.tooltip"))
                        .setControl(opt -> new SliderControl(opt, 8, 64, 4, v -> Text.translatable("toasteropt.unit.blocks", v)))
                        .setImpact(OptionImpact.MEDIUM)
                        .setBinding((cfg, val) -> cfg.signTextDistance = val, cfg -> cfg.signTextDistance)
                        .build())
                .add(OptionImpl.createBuilder(boolean.class, STORAGE)
                        .setName(Text.translatable("toasteropt.option.shadow_culling"))
                        .setTooltip(Text.translatable("toasteropt.option.shadow_culling.tooltip"))
                        .setControl(TickBoxControl::new)
                        .setImpact(OptionImpact.MEDIUM)
                        .setBinding((cfg, val) -> cfg.enableShadowCulling = val, cfg -> cfg.enableShadowCulling)
                        .build())
                .add(OptionImpl.createBuilder(int.class, STORAGE)
                        .setName(Text.translatable("toasteropt.option.shadow_distance"))
                        .setTooltip(Text.translatable("toasteropt.option.shadow_distance.tooltip"))
                        .setControl(opt -> new SliderControl(opt, 8, 64, 4, v -> Text.translatable("toasteropt.unit.blocks", v)))
                        .setImpact(OptionImpact.LOW)
                        .setBinding((cfg, val) -> cfg.shadowRenderDistance = val, cfg -> cfg.shadowRenderDistance)
                        .build())
                .add(OptionImpl.createBuilder(boolean.class, STORAGE)
                        .setName(Text.translatable("toasteropt.option.weather_opt"))
                        .setTooltip(Text.translatable("toasteropt.option.weather_opt.tooltip"))
                        .setControl(TickBoxControl::new)
                        .setImpact(OptionImpact.MEDIUM)
                        .setBinding((cfg, val) -> cfg.enableWeatherOptimization = val, cfg -> cfg.enableWeatherOptimization)
                        .build())
                .add(OptionImpl.createBuilder(boolean.class, STORAGE)
                        .setName(Text.translatable("toasteropt.option.disable_armor_glint"))
                        .setTooltip(Text.translatable("toasteropt.option.disable_armor_glint.tooltip"))
                        .setControl(TickBoxControl::new)
                        .setImpact(OptionImpact.MEDIUM)
                        .setBinding((cfg, val) -> cfg.disableArmorGlint = val, cfg -> cfg.disableArmorGlint)
                        .build())
                .build());

        groups.add(OptionGroup.createBuilder()
                .add(OptionImpl.createBuilder(boolean.class, STORAGE)
                        .setName(Text.translatable("toasteropt.option.particle_limit"))
                        .setTooltip(Text.translatable("toasteropt.option.particle_limit.tooltip"))
                        .setControl(TickBoxControl::new)
                        .setImpact(OptionImpact.MEDIUM)
                        .setBinding((cfg, val) -> cfg.enableParticleLimit = val, cfg -> cfg.enableParticleLimit)
                        .build())
                .add(OptionImpl.createBuilder(int.class, STORAGE)
                        .setName(Text.translatable("toasteropt.option.max_particles"))
                        .setTooltip(Text.translatable("toasteropt.option.max_particles.tooltip"))
                        .setControl(opt -> new SliderControl(opt, 250, 4000, 250, v -> Text.literal(String.valueOf(v))))
                        .setImpact(OptionImpact.MEDIUM)
                        .setBinding((cfg, val) -> cfg.maxParticlesPerFrame = val, cfg -> cfg.maxParticlesPerFrame)
                        .build())
                .add(OptionImpl.createBuilder(boolean.class, STORAGE)
                        .setName(Text.translatable("toasteropt.option.fast_math"))
                        .setTooltip(Text.translatable("toasteropt.option.fast_math.tooltip"))
                        .setControl(TickBoxControl::new)
                        .setImpact(OptionImpact.LOW)
                        .setBinding((cfg, val) -> cfg.enableFastMath = val, cfg -> cfg.enableFastMath)
                        .build())
                .add(OptionImpl.createBuilder(boolean.class, STORAGE)
                        .setName(Text.translatable("toasteropt.option.auto_gc"))
                        .setTooltip(Text.translatable("toasteropt.option.auto_gc.tooltip"))
                        .setControl(TickBoxControl::new)
                        .setImpact(OptionImpact.LOW)
                        .setBinding((cfg, val) -> cfg.enableAutoGcOnUnload = val, cfg -> cfg.enableAutoGcOnUnload)
                        .build())
                .add(OptionImpl.createBuilder(boolean.class, STORAGE)
                        .setName(Text.translatable("toasteropt.option.dynamic_fps"))
                        .setTooltip(Text.translatable("toasteropt.option.dynamic_fps.tooltip"))
                        .setControl(TickBoxControl::new)
                        .setImpact(OptionImpact.HIGH)
                        .setBinding((cfg, val) -> cfg.enableDynamicFps = val, cfg -> cfg.enableDynamicFps)
                        .build())
                .add(OptionImpl.createBuilder(int.class, STORAGE)
                        .setName(Text.translatable("toasteropt.option.unfocused_fps"))
                        .setTooltip(Text.translatable("toasteropt.option.unfocused_fps.tooltip"))
                        .setControl(opt -> new SliderControl(opt, 5, 60, 5, v -> Text.translatable("toasteropt.unit.fps", v)))
                        .setImpact(OptionImpact.LOW)
                        .setBinding((cfg, val) -> cfg.unfocusedFpsLimit = val, cfg -> cfg.unfocusedFpsLimit)
                        .build())
                .add(OptionImpl.createBuilder(boolean.class, STORAGE)
                        .setName(Text.translatable("toasteropt.option.show_debug"))
                        .setTooltip(Text.translatable("toasteropt.option.show_debug.tooltip"))
                        .setControl(TickBoxControl::new)
                        .setImpact(OptionImpact.LOW)
                        .setBinding((cfg, val) -> cfg.showDebugInfo = val, cfg -> cfg.showDebugInfo)
                        .build())
                .build());

        return new OptionPage(Text.translatable("toasteropt.page.title"), ImmutableList.copyOf(groups));
    }
}
