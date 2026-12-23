<p align="center"><img src="src/main/resources/blightworks_logo.png" width="160" alt="Blightworks"></p>

# Blightworks

Create-powered mob farming for Minecraft 26.1.2 (NeoForge), on [creating-minamalism](https://github.com/kragnoth/creating-minamalism) (this `mc26.1.2` branch; `main` is 1.21.1 on Create 6). Blight the soil, let it breed monsters in the dark, carry
them down a half-slab belt and grind them up, all running on Create rotation.

**Requires:** NeoForge 21.1, [Create](https://www.curseforge.com/minecraft/mc-mods/create) 6.0.10 or later (6.0.x).
**Optional:** [Jade](https://www.curseforge.com/minecraft/mc-mods/jade) (shows how long a blighted mob has left),
[Curios](https://www.curseforge.com/minecraft/mc-mods/curios) (wear the Blight Lens or Lensed Goggles in the head slot).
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

Every block in the mod is blast-proof and wither-proof. Hold **Shift** on any item for its description.

## Blocks and items

| | |
|---|---|
| **Grave Loam** | Spreading soil that spawns blighted monsters in the dark. Not a vanilla spawn surface. |
| **Slime / Magma / Ender / Frozen / Drowned Loam** | Right-click Grave Loam with a slimeball, magma cream, chorus fruit, blue ice or kelp to convert up to 16 connected blocks. Slime Loam adds slimes to the biome's monsters, Magma Loam adds magma cubes (Nether only), Frozen Loam adds strays and Drowned Loam adds drowned (any dimension). Ender Loam spawns only endermen in any dimension, and its endermen cannot teleport or pick up blocks. Witherbile turns them back. |
| **Low Shaft / Low Shaft with Gear** | The ends of a Low Belt. The gear end takes rotation from a shaft or cogwheel below it. |
| **Low Belt Connector** | Click two ends, 1 to 32 blocks apart. Breaking a segment removes the whole belt; the connector on a free end lengthens it, a wrench shortens it, and contraptions move it as one piece, just like Create's belts. |
| **Grinder Head** | Saw drum on a shaft. Sneak + right-click with an empty hand to take its storage out. Hit mobs do not fight back by default, so creepers will not blow up your farm. It also works **on contraptions**: on a bearing, gantry, piston or the front of a train it cuts while moving. Kill drops and XP nuggets go into the head's own storage, which travels along and stays in the block afterwards, then into chests, barrels and vaults on the contraption. Sneak + right-click empties a moving head too. Riders of the same contraption are never hit. It sticks to the block it is mounted on, no glue needed. |
| **Blackout Glass** (+ pane, door, trapdoor) | See-through but blocks all light. The door and trapdoor open by hand or redstone and block light only while closed; zombies cannot break them. |
| **Lapis Light / Lapis Lamp / Inverted Lapis Lamp** | *False light*: you see glowstone-level light, but mob spawning still sees darkness, so you can watch your farm without stopping it. |
| **Gloom Lantern** | The opposite trick: loam within 8 blocks spawns and spreads as if it were dark, even in daylight, so open-air farms work. It gives no light and changes nothing else. Stands or hangs like a lantern. |
| **Blight Lens** | A snooty brass monocle. Use it on any loam block to see what can spawn there and how likely each mob is (structure spawn lists included), plus darkness, headroom and how crowded the area already is. Wear it (helmet slot, or a Curios head slot) and it sits on your right eye; looking at loam then shows a short report next to the crosshair. |
| **Lensed Goggles** | Engineer's Goggles with a Blight Lens riveted over one eye: Create's goggle overlays and the Lens report in one head slot. |

### Choosing what the Grinder Head hits

Right-click the slot at either axle end with a filter; empty means every mob. It works on contraptions too.

| Filter | Hits |
|---|---|
| Spawn egg | that mob |
| Name Tag named after a mob (`Zombie`, `minecraft:wither_skeleton`) | that mob |
| Name Tag named like one mob's own name tag | that one |
| Name Tag named `Blighted` | every blighted mob |
| Create's List Filter with any of these | the ones listed, or all others as a deny list |
| Create's Attribute Filter | mobs whose spawn egg matches |

### Reading it

- **Engineer's Goggles** on a Grinder Head: damage per hit, storage used, what is inside (sneak for more), kills.
- **Display Link** on a Grinder Head: kills, stored loot. On a Grinder Head, any loam or a Gloom Lantern: blighted mobs nearby.
- **JEI**: how each loam is made and what it spawns. **Ponder**: grinding, and grinder heads on contraptions.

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
| Gloom Lantern | shapeless: lantern + Witherbile + Blackout Glass |
| Blight Lens | ` N ` / `NGN` / ` NC`: gold nuggets, glass pane, chain |
| Lensed Goggles | shapeless: Engineer's Goggles + Blight Lens |

## Configuration

Server config (`serverconfig/blightworks-server.toml`): Witherbile and Weakened Soul drop chances, loam spreading, light gate, spawn caps,
blighted mob bonuses and lifetime, belt riders, Grinder Head damage per RPM, hit interval, stress, storage size,
player damage, damage on contraptions (`contraptionDamage`) and which mobs ignore it (`ignoreGrinderAttacks`), and the Gloom Lantern's radius. Entity tags: `blightworks:grave_loam_blacklist`
(mobs plain Grave Loam never spawns) and `blightworks:grinder_no_aggro` (mobs that never target the grinder).

## Building

```
./gradlew build          # jar in build/libs/
```
Needs JDK 25 and a creating-minamalism checkout beside this one (`../creating-minamalism`; set `minamalism_dir` in
`gradle.properties` otherwise). Gradle builds it as an included build, so there is no Create jar to copy. Every build
bumps the build number in `gradle.properties` (`mod_version.mod_build`); add `-PnoBump` to skip it. What differs from
1.21.1 and what is switched off: [PORTING_26.1.2.md](PORTING_26.1.2.md).

## License and credits

MIT, see [LICENSE](LICENSE). Built on [Create](https://github.com/Creators-of-Create/Create); belt, casing and shaft
visuals use Create's own textures and models. The false-light lamps are inspired by the Lapis Lamp from Random Things
and its 1.21 remake in Irregular Implements.
