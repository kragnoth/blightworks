<p align="center"><img src="src/main/resources/blightworks_logo.png" width="160" alt="Blightworks"></p>

# Blightworks

Create-powered mob farming for Minecraft 1.21.1 (NeoForge). Blight the soil, let it breed monsters in the dark, carry
them down a half-slab belt and grind them up, all running on Create rotation.

**Requires:** NeoForge 21.1, [Create](https://www.curseforge.com/minecraft/mc-mods/create) 6.0.10 or later (6.0.x).
**Optional:** [Jade](https://www.curseforge.com/minecraft/mc-mods/jade) (shows how long a blighted mob has left).
**Tarbound:** with Tarbound installed, blighted mobs have a small chance (2%) to drop a Weakened Soul.

## How it works

1. **Witherbile** drops from Wither Skeletons (10% by default). Use it on any dirt-type block to make **Grave Loam**,
   which bursts outward over nearby dirt and keeps creeping slowly in the dark.
2. In darkness, Grave Loam spawns **blighted** monsters from the local biome. They hit harder and move faster, fade
   after 30 seconds, and are capped per area so a farm never floods the world. They do not count against vanilla
   mob caps. Blighted mobs glow with a green *Blighted* effect and carry the scoreboard tag `blightworks.blighted`,
   so other mods, datapacks and commands can pick them out.
3. **Low Belts** carry them: half-slab conveyors that work like Create's belts, run by a **Low Shaft with Gear** fed
   from below. Mobs spawn right on top of belts laid over loam.
4. The **Grinder Head** kills them. Its damage rises with RPM, kills count as player kills (full loot and XP, as
   Create Experience Nuggets), and the loot goes into the head's own storage, one Item Vault's worth, for funnels,
   chutes and hoppers to empty.

Every block in the mod is blast-proof and wither-proof. Hold **Shift** on any item for its description, and **W** on
the belt parts and the Grinder Head for Ponder scenes.

## Blocks and items

| | |
|---|---|
| **Grave Loam** | Spreading soil that spawns blighted monsters in the dark. Not a vanilla spawn surface. |
| **Slime / Magma / Ender Loam** | Right-click Grave Loam with a slimeball, magma cream or chorus fruit to convert up to 16 connected blocks. Slime Loam adds slimes to the biome's monsters, Magma Loam adds magma cubes (Nether only), Ender Loam spawns only endermen in any dimension, and its endermen cannot teleport or pick up blocks. Witherbile turns them back. |
| **Low Shaft / Low Shaft with Gear** | The ends of a Low Belt. The gear end takes rotation from a shaft or cogwheel below it. |
| **Low Belt Connector** | Click two ends, 1 to 32 blocks apart. Breaking a segment removes the whole belt; the connector on a free end lengthens it, a wrench shortens it, and contraptions move it as one piece, just like Create's belts. |
| **Grinder Head** | Saw drum on a shaft. Sneak + right-click with an empty hand to take its storage out. Hit mobs do not fight back by default, so creepers will not blow up your farm. |
| **Blackout Glass** (+ pane, door, trapdoor) | See-through but blocks all light. The door and trapdoor open by hand or redstone and block light only while closed; zombies cannot break them. |
| **Lapis Light / Lapis Lamp / Inverted Lapis Lamp** | *False light*: you see glowstone-level light, but mob spawning still sees darkness, so you can watch your farm without stopping it. |

## Recipes

| Result | Recipe |
|---|---|
| Low Shaft ×2 | shaped `SCS`: shaft, andesite casing, shaft |
| Low Shaft with Gear | shapeless: Low Shaft + cogwheel |
| Low Belt Connector | shapeless: belt connector + andesite casing |
| Grinder Head | mechanical saw on top of brass sheet, brass casing, brass sheet |
| Blackout Glass | shapeless: tinted glass + powdered obsidian |
| Blackout Glass Pane ×16 / Door ×3 / Trapdoor | 3×2 / 2×3 / 2×2 Blackout Glass |
| Lapis Light | 2×2 checker of glowstone dust and lapis lazuli |
| Lapis Lamp | redstone around a Lapis Light |
| Inverted Lapis Lamp | shapeless: Lapis Lamp + redstone torch |

## Configuration

Server config (`serverconfig/blightworks-server.toml`): Witherbile and Weakened Soul drop chances, loam spreading, light gate, spawn caps,
blighted mob bonuses and lifetime, belt riders, Grinder Head damage per RPM, hit interval, stress, storage size,
player damage and which mobs ignore it (`ignoreGrinderAttacks`). Entity tags: `blightworks:grave_loam_blacklist`
(mobs plain Grave Loam never spawns) and `blightworks:grinder_no_aggro` (mobs that never target the grinder).

## Building

```
./gradlew build          # jar in build/libs/
```
Needs JDK 21. Copy `create-1.21.1-6.0.10.jar` into `libs/` first (see `libs/README.txt`). Every build bumps the
build number in `gradle.properties` (`mod_version.mod_build`); add `-PnoBump` to skip it. Scripts in `tools/`
regenerate the Ponder schematics, placeholder textures and the icon.

## License and credits

MIT, see [LICENSE](LICENSE). Built on [Create](https://github.com/Creators-of-Create/Create); belt, casing and shaft
visuals use Create's own textures and models. The false-light lamps are inspired by the Lapis Lamp from Random Things
and its 1.21 remake in Irregular Implements.
