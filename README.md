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

## Content (v0.16.3)
- **Witherbile**: Wither Skeleton drop (10%, `drop.witherSkeletonWeightPercent`), stack 16. Right-click a `#minecraft:dirt` block to make Grave Loam.
- **Grave Loam**: spreading soil (`decay` 0..15); Witherbile bursts, slow spread in the dark (`soil.lightGate`, `soil.spreadEnabled`). Spawns blighted monsters in the dark from the biome pool (+150% attack, +20% speed, 30 s lifetime, capped by `soil.maxLooseMobs` / `maxTotalLooseMobs`). Not a vanilla spawn surface. Silk Touch drops itself, otherwise dirt.
- **Low Belt** (half-slab conveyor, built like Create's belt): **Low Shaft** and **Low Shaft with Gear** (drive end, fed from below) ends, segments placed with the **Low Belt Connector** (ends 1..32 apart; adjacent ends belt directly). Speed = RPM / 480, direction from the RPM sign; carries mobs, items and players (`belt.pushPlayers`, `belt.pushItems`). Create-style break, extend (connector), shorten (wrench) and shaft-arrow placement; contraptions move a whole belt.
- **Grinder Head**: Create kinetic saw drum (stress `grinder.stressImpact`), damage steps with RPM (`grinder.damageAt16` .. `damageAt256`, `damagePerStepBeyond`). Kills count as player kills; XP comes as Create experience nuggets. Drops and nuggets go into the head's own storage (`grinder.storageSlots`, 20), overflow drops; empty with funnels, chutes, hoppers or sneak + empty-hand right-click. Hit mobs do not retaliate (`grinder.ignoreGrinderAttacks`).
- All blocks are blast-proof and wither/dragon immune.

## Recipes
| Result | Recipe |
|---|---|
| Low Shaft x2 | shaped `SCS`: Create shaft, andesite casing, Create shaft |
| Low Shaft with Gear | shapeless: Low Shaft + cogwheel |
| Low Belt Connector | shapeless: Create belt connector + andesite casing |
| Grinder Head | shaped ` W ` / `PCP`: mechanical saw over brass sheet, brass casing, brass sheet |

Witherbile is a drop, Grave Loam comes from Witherbile, Low Belt segments come from the connector.
