# Blightworks

Steampunk/dieselpunk, Create-powered mob-grinding mod for Minecraft 1.21.1 / NeoForge 21.1.x.
Design: `docs/design/blightworks-design.md`. Handoff/status: `docs/PROGRESS.md`.

## Build
```
./gradlew build          # jar in build/libs/
./gradlew runClient      # dev client
```
Needs JDK 21 and network on first run (NeoForge, Parchment 2024.11.17, Gradle 8.14.3 wrapper).
**Stage 4+:** copy `create-1.21.1-6.0.10.jar` from your mods folder into `libs/` first (see `libs/README.txt`); the build stops with a clear message if it is missing.
Versions follow the supplied Create 6.0.10 source: NeoForge 21.1.219 (compile target; the game ran 21.1.264), Create 6.0.10, Flywheel 1.0.6, Ponder 1.0.82, Registrate MC1.21-1.3.0+67. ModDevGradle stays at 2.0.141 (already building).

## Content (v0.6.0, Stages 1-5a)
- **Witherbile**: 10% (config `drop.witherSkeletonWeightPercent`) Wither Skeleton drop, stack 16. Right-click a `#minecraft:dirt` block to make Grave Loam.
- **Grave Loam**: spreading soil with a `decay` 0..15 state. Witherbile triggers a burst cascade; random ticks spread slowly in the dark (config `soil.lightGate`, `soil.spreadEnabled`). Counts as `#minecraft:dirt`. Silk Touch drops itself, otherwise dirt. Shovel-mineable. Not a vanilla spawn platform.
- Creative tab "Blightworks". Tags: `grave_loam_replaceable`, `grave_loam_blacklist` (slime, magma cube, enderman; unused until Stage 3).
- **Create 6.0.10 is a required dependency (v0.5.0, Stage 4).** No gameplay uses it yet; `compat/CreateProbe` only proves the classpath and logs one line at startup.
- **Blighted mobs (3b)**: loam spawns are marked blighted: +150% attack, +20% speed, despawn after 30 s, counted against `soil.maxLooseMobs` / `maxTotalLooseMobs`. Config under `blight.*`.
- **Loam spawning (3a)**: in the dark, loam spawns monsters from the biome pool (SPAWNER type, own pipeline, blacklist tag, `soil.spawningEnabled` / `maxLooseMobs` / `localRadius`).
- **Server-friendly (3c)**: loose mobs are persistent so they do not eat vanilla mob caps (they still expire after 30 s); caps shared across farms are generous; `soil.respectProtection` asks claim mods before spreading; `soil.dimensionBlacklist` (empty) switches loam off per dimension.
- **Cogtread Belt (5a)**: carpet-thin conveyor, faces the way you look; a line of same-facing belts carries mobs, items and players at a fixed test speed (`belt.testSpeed`, `belt.pushPlayers`, `belt.pushItems`, `belt.maxLength`). The first segment shows a brass lip. Not powered yet (Stage 6).
