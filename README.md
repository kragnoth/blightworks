# Blightworks

Steampunk/dieselpunk, Create-powered mob-grinding mod for Minecraft 1.21.1 / NeoForge 21.1.x.
Design: `docs/design/blightworks-design.md`. Handoff/status: `docs/PROGRESS.md`.

## Build
```
./gradlew build          # jar in build/libs/
./gradlew runClient      # dev client
```
Needs JDK 21 and network on first run (NeoForge, Parchment 2024.11.17, Gradle 8.14.3 wrapper).
Versions are pinned to match the supplied Create 6.0.11 source (NeoForge 21.1.219, ModDevGradle 2.0.141).

## Content (v0.4.1, Stages 1-3)
- **Witherbile**: 10% (config `drop.witherSkeletonWeightPercent`) Wither Skeleton drop, stack 16. Right-click a `#minecraft:dirt` block to make Grave Loam.
- **Grave Loam**: spreading soil with a `decay` 0..15 state. Witherbile triggers a burst cascade; random ticks spread slowly in the dark (config `soil.lightGate`, `soil.spreadEnabled`). Counts as `#minecraft:dirt`. Silk Touch drops itself, otherwise dirt. Shovel-mineable. Not a vanilla spawn platform.
- Creative tab "Blightworks". Tags: `grave_loam_replaceable`, `grave_loam_blacklist` (slime, magma cube, enderman; unused until Stage 3).
- No Create dependency yet (added in Stage 4).
- **Blighted mobs (3b)**: loam spawns are marked blighted: +150% attack, +20% speed, despawn after 30 s, counted against `soil.maxLooseMobs` / `maxTotalLooseMobs`. Config under `blight.*`.
- **Loam spawning (3a)**: in the dark, loam spawns monsters from the biome pool (SPAWNER type, own pipeline, blacklist tag, `soil.spawningEnabled` / `maxLooseMobs` / `localRadius`).
- **Server-friendly (3c)**: loose mobs are persistent so they do not eat vanilla mob caps (they still expire after 30 s); caps shared across farms are generous; `soil.respectProtection` asks claim mods before spreading; `soil.dimensionBlacklist` (empty) switches loam off per dimension.
