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

## Stage 1 content (v0.1.0)
- **Witherbile**: 10% (config `drop.witherSkeletonWeightPercent`) Wither Skeleton drop, stack 16. Right-click a `#minecraft:dirt` block to make Grave Loam.
- **Grave Loam**: soil block with `decay` 0..15 state (inert for now). Silk Touch drops itself, otherwise dirt. Shovel-mineable.
- Creative tab "Blightworks". Tags: `grave_loam_replaceable`, `grave_loam_blacklist` (slime, magma cube, enderman; unused until Stage 3).
- No Create dependency yet (added in Stage 4).
