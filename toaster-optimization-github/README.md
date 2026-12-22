# Toaster Optimization

**Toaster Optimization** is a lightweight, **zero-Fabric-API** performance mod for **Fabric 1.20.1** designed to make Minecraft run smoothly even on low-end "toaster" PCs.

It works **completely standalone** (no Fabric API and no Sodium required!) and **automatically integrates with Sodium** when installed — adding a dedicated **Toaster** tab right inside Sodium's Video Settings and using Sodium's visibility graph for particle culling.

## Features
- **Async Entity & Block Entity Occlusion Culling** — lock-free, double-buffered 3D Amanatides-Woo DDA raycasting on a background thread hides mobs, chests, signs, item frames, and banners behind solid walls with zero main-thread stutter.
- **Occluded Entity Tick Throttling** — halves client-side animation/interpolation ticks for entities hidden behind walls more than 16 blocks away.
- **Smart Heavy-Object Distance Limits** — independent render distances for dropped items, item frames, armor stands, and signs (even in direct line of sight).
- **Sign Text Distance** — hides expensive sign font rendering beyond a configurable distance while keeping the wooden sign visible.
- **Smart Entity Shadow Culling** — disables shadows under dropped items & XP orbs and caps mob shadow distance before Minecraft's block-scan loop runs.
- **Particle Culling & Frame Budget** — caps maximum rendered particles per frame to prevent lag spikes during explosions/farms, plus optional Sodium chunk-section particle culling.
- **Rain Particle Optimization** — skips distant rain splash particles (> 8 blocks) while preserving rain sound.
- **Optional Armor Glint Toggle** — disable the heavy enchantment glint shader on worn armor while keeping inventory glint intact.
- **Fast Math (L1-Cache Sine LUT)** — compact 4096-entry sine/cosine table (automatically defers to Lithium if Lithium is installed).
- **Dynamic Background FPS** — lowers FPS when the Minecraft window is unfocused or minimized.
- **Auto Cleanup on World Exit** — clears caches and hints JVM GC when leaving a world/server.
- **English & Russian Translations** included!

## Compatibility
- **No Fabric API required.**
- **Sodium** (optional): automatically adds a **Toaster** tab to Video Settings and hooks `SodiumWorldRenderer` for particle culling.
- **Lithium** (optional): automatically disables Fast Math LUT to avoid any mixin conflict.
- **FerriteCore & MemoryLeakFix**: 100% compatible.

## License
MIT License — free to use in modpacks and open-source projects.
