# Blightworks: Design Specification

*A steampunk / dieselpunk, Create-powered mob-grinding mod for Minecraft 1.21.1 on NeoForge 21.1.x. Mod id `blightworks`. Supersedes `cursed-foundry-mod-design.md`.*

## 0. How to use this document

Load these together in a fresh coding context:

1. **This document**, the design.
2. **`cursed-evil-behavior-spec.md`**, the clean-room behavioral spec of the legacy mod this grows out of (Drop of Evil + Cursed Earth). Where this document says "legacy", that file has exact mechanics, constants and defects (D1-D8). This mod is a **clean break**: new ids, new names, no migration.
3. **NeoForge 1.21.1 source** and **decompiled Minecraft 1.21.1** (names under `net.minecraft`).
4. **Create 6.0.10 source for Minecraft 1.21.1 / NeoForge** (supplied; the target branch). API names below were checked against it and diffed against 6.0.10 for the files used.

**Tags**
- **[USER]**: decided by the person commissioning the mod.
- **[DEFAULT]**: my interpretation or filler; confirm or override (collected in §12).
- **[VERIFY]**: must be checked against source before coding.

**Reference-mod note.** Dark Utilities' *Vector Plates* inspire the belt (flat, rotatable, pushes entities, mobs can spawn on top). It is **LGPL-2.1** and its 1.21.1 source was not retrieved: reimplement the *mechanism* from vanilla/NeoForge/Create APIs. Do not copy its code.

## 1. Naming

| Concept | Name | Legacy equivalent |
|---|---|---|
| Mod | **Blightworks** (`blightworks`) | Cursed Foundry (working title) |
| Soil block | **Grave Loam** | Cursed Earth |
| Wither Skeleton drop | **Witherbile** | Drop of Evil |
| Mob state | **blighted** (attachment `blighted`) | cursed (`is_cursed`) |
| Blacklist tag | `#blightworks:grave_loam_blacklist` | `cursed_earth_blacklist` |
| Creative tab | Blightworks (Witherbile icon) | |

Machines: Low Belt (Low Shaft / Low Shaft with Gear ends + Low Belt Connector), Grinder Head (with built-in kill storage), Summoning Engine. [DEFAULT names; "blighted" is a suggested term]

## 2. Pillars

1. **Progression is a chain:** Wither Skeleton → Witherbile → Grave Loam → Create brass-tier machines → automated mob farm. [USER]
2. **Create-native.** All machines are rotation consumers on Create's stress system; Create is a hard dependency. No generators added. [USER]
3. **Mobs are cargo.** Mobs spawn on belts, are immobilized, and are carried to a kill implement at the belt end. The mobs themselves are never collected or sucked up. [USER]
4. **Loot behaves like normal loot.** Kills at the belt end produce ordinary items that are stored in the killing Grinder Head (overflow drops normally) and leave it through funnels, chutes and hoppers like any inventory. [USER]
5. **Easy to build, cheap to run.** Belts auto-connect and rotate with the wrench; everything is architected to cost almost nothing per tick. [USER + DEFAULT]
6. **Look:** brass, copper, riveted iron, soot, steam. A dieselpunk foundry, not a magic circle. [USER]
7. **Independent identity.** Not an Extra Utilities / Cursed Earth / Touch of Evil replacement; spawning is its own system. [USER]

Works in the Overworld and other dimensions with normal biome monster pools, not specifically the End. [USER]

## 3. Progression ladder [USER gating; recipes DEFAULT]

| Step | Obtain | Unlocks |
|---|---|---|
| 1 | Kill Wither Skeletons (10%, configurable) for **Witherbile** | Grave Loam |
| 2 | Use Witherbile on a dirt-type block | Grave Loam patch + cascading spread |
| 3 | Create **andesite tier** (shafts, andesite casing, cogwheel, belt connector) | Low Shaft, Low Shaft with Gear, Low Belt Connector: mob transport |
| 4 | Create **brass tier** (mechanical saw, brass casing, brass sheets) | Grinder Head: kill mechanism + kill storage |
| 5 | Summoning Engine (Witherbile as ingredient) | Boosted spawn rate |

Recipes (as built, v0.16.3, `data/blightworks/recipe/`); all ingredients are Create 6.0.10 items:
- **Low Shaft (x2):** shaped `SCS`: shaft, andesite casing, shaft.
- **Low Shaft with Gear:** shapeless: Low Shaft + cogwheel.
- **Low Belt Connector:** shapeless: Create belt connector + andesite casing.
- **Grinder Head:** shaped ` W ` / `PCP`: mechanical saw over brass sheet, brass casing, brass sheet.
- **Summoning Engine (planned):** brass casing + precision mechanism + piston + 1 Witherbile.
- Witherbile is a drop and Grave Loam comes from Witherbile; neither has a recipe. Low Belt segments are placed by the connector only.

## 4. Content specification

### 4.1 Witherbile (item)
- Right-click on a block in `#blightworks:grave_loam_replaceable` converts it to Grave Loam and schedules a burst tick (legacy spec §5.1). Stack size 16.
- Fixes [DEFAULT]: check `player.mayUseItemAt(...)` / adventure mode and fire a placement event for protection mods; do not consume in creative; client returns SUCCESS only for valid targets; sound + a few ember/steam particles.
- **Drop chance is truly configurable** (legacy D5) via a global loot modifier (or `LivingDropsEvent`) reading the config weight. Default 10% per Wither Skeleton death, no "killed by player" requirement.

### 4.2 Grave Loam (block)
Keeps legacy mechanics: `decay` 0..15 blockstate, random ticking, darkness gate (`rawBrightness(above) <= 4`), slow spread (4 samples in 5x5x5), burst cascade (45 cells, 2-10 tick rescheduling), decay-limited reach, in `#minecraft:dirt`, loot (silk touch → itself, else dirt). Numbers in legacy spec §5.2.

**Decisions [USER]**
1. **Not a valid vanilla spawn platform.** `isValidSpawn` stays **false**. Grave Loam never enables vanilla natural spawning; all spawning goes through this mod's own pipeline (§5.1), which can be switched on and off (config, plus redstone on the Summoning Engine). The legacy problem (vanilla's floor check rejecting a belt on top) is avoided because this pipeline does not call the vanilla floor check.
2. **No daylight burning.** Removed entirely for now (legacy D1/D2/D3 disappear with it). Light-sensitive mobs on bare loam still burn per vanilla rules.
3. **Future soil variants:** other soil types will later allow other mob categories/pools; design the spawn pipeline so the allowed pool is a property of the soil block (a tag or data entry), not hard-coded. [USER direction, details DEFAULT]

**Other changes [DEFAULT]**
1. **Light and spread see through belts.** The belt on top has `lightBlock = 0` and a non-occluding shape so the dark gate reads true light and `trySpread`'s "block above opacity <= 2" check passes.
2. Spawn position is the block space above the surface, which is the belt's own space when a belt is present. Without a belt, mobs spawn standing on the loam.
3. Never overwrite a non-replaceable block above.
4. Add to `mineable/shovel`.
5. No server-side particles; client `animateTick` smoke only, as legacy.

### 4.2a Loam variants [USER, v0.20.0]
- Slimeball / magma cream / chorus fruit on loam converts up to 16 connected blocks into Slime / Magma / Ender Loam (one item per use); Witherbile reverts. Variants do not spread.
- Slime Loam: biome monsters + slimes (`soil.variantMobWeight`). Magma Loam: biome monsters + magma cubes, Nether only. Ender Loam: only endermen, any dimension; blighted endermen cannot teleport or pick up blocks. The blacklist tag is lifted only for the variant's own mob. Slime children inherit the parent's blight.

### 4.3 Low Belt: the powered mob conveyor [USER, as built]
The thin 1/16 Cogtread Belt of the early stages was removed in v0.16.3. The conveyor is a half-slab belt built like Create's:
- **Ends:** Low Shaft (plain pulley) and Low Shaft with Gear (drive end, fed from a Create shaft or cog below; a rigid axle, both stubs turn the same way). Both are 8/16 tall with Create's belt casing look, axle at 4/16, and carry mobs on top.
- **Segments:** Low Belt blocks between two ends, placed with the Low Belt Connector (two clicks, ends 1..32 apart). Ends standing side by side are belted directly (Create's length-2 belt, `link_neg`/`link_pos` flags). Rotation passes end - segments - end at ratio 1.
- **Movement:** Create's rule: `blocks/tick = RPM / 480`, direction from the RPM sign; every segment and end moves its own passengers (no controller); mobs get Slowness II while riding. Players (not sneaking/flying) and items ride too (`belt.pushPlayers`, `belt.pushItems`).
- **Create parity:** breaking any segment removes the whole belt (one connector back); breaking an end removes the belt(s) on it; connector on a free end extends; wrench on the outer half of a Low Shaft end shortens; shaft arrows extend ends along the axle; contraptions move a whole belt; vanilla pistons cannot move any part. All blocks are blast-proof.
- **Look:** Create's own belt top run (`BELT_MIDDLE`/`BELT_START`, scrolling) over Create's andesite belt casing; Flywheel visuals with renderer fallbacks.

### 4.5 Grinder Head (kinetic consumer): kill implement [USER]
As built: a saw-disc drum on a shaft held by two Create-style brackets; mounts on any face, shaft on both axle ends. Damage steps with RPM (2 at 16 RPM to 7 at 256, +0.5 per further 16 RPM), every 10 ticks, to mobs touching the discs. Kills credited to a fake player (XP as Create nuggets, player-only loot); hit mobs do not retaliate (`ignoreGrinderAttacks`). Drops and nuggets go into the head's own storage (§4.7). The bullets below are the original plan.

- **Damage scales with |RPM|:** `dps = |RPM| x 0.15` (64 RPM ≈ 9.6 hp/s), applied every 5-10 ticks with invulnerability-frame handling; configurable. Stress impact scales with RPM.
- **Hit volume:** default 1 wide x 2 tall x 1 deep in front of the head. Dedicated data-driven damage type `blightworks:grinder`.
- **Kill credit [USER]:** a NeoForge `FakePlayer` (`FakePlayerFactory`) is set as the attacker via `setLastHurtByPlayer`, so "killed by player" loot, XP and player-only drops occur; looting level default 0.
- **Shared credit hook:** a `LivingIncomingDamageEvent` handler gives the same credit to cargo hurt by Create's saw, drill or crushing wheel damage types (`create:mechanical_saw`, `create:mechanical_drill`, `create:crush`; keys in `com.simibubi.create.AllDamageTypes`). Verified in Create 6.0.10: these deal plain damage with no player credit (saw and drill from `entityInside` when powered, crushing wheel via crush damage), so without the hook their kills drop no XP or player-only loot. Config `grinder.creditCreateKillers`, default true. [VERIFY `lastHurtByPlayerTime` semantics so the credit lasts through the kill]
- **Other killers:** Create's Mechanical Saw, Mechanical Drill and Crushing Wheels already work at the belt end with no extra code. More custom killers can come later. [DEFAULT]
- Unpowered or overstressed → no damage. No damage to players unless config enables it. [DEFAULT]

### 4.6 Summoning Engine (kinetic consumer): boosts Grave Loam spawning [USER]
- Effect scales with RPM; below a minimum RPM, no boost.
- **Radius** default 12 horizontal, ±6 vertical. [DEFAULT]
- **Mechanism (recommended):** the engine itself runs spawn attempts on Grave Loam positions in its radius at a rate proportional to RPM, instead of multiplying per-block tick odds (O(attempts), not O(blocks)). Passive random-tick spawning on loam continues at the base rate. [DEFAULT]
- Respects all caps. Needs Witherbile to craft; no fuel. Redstone on/off. Visuals: pumping pistons, steam, glowing slot when active.

### 4.7 Grinder storage (replaces the Death Silo) [USER, v0.16.0]
- The Death Silo is dropped: the Grinder Head already turns kill XP into Create experience nuggets, so the head itself now stores what it kills.
- Each head holds one Create item vault block's worth of slots (`grinder.storageSlots`, default 20, 0 = off). Drops of mobs it kills (items, equipment, our Witherbile, other mods' loot changes) and the XP nuggets go straight in; no item or orb entities are created for them.
- Full: whatever does not fit drops in the world as before, so nothing is ever voided. Players killed by a head are not captured.
- No GUI. Sneak + right-click with an empty hand empties it into the player's inventory (like a Create millstone). Emptied by automation through an extract-only item handler on every face (Create funnels, chutes, hoppers); nothing can be inserted. Comparator output = fill level. Breaking the head spills the contents like a vault.

### 4.8 Wrench
Create's wrench (`IWrenchable`) is the only tool: rotate belts and drive/grinder, dismantle. No custom tool. [USER]

## 5. Blighted mobs and the spawn pipeline

### 5.1 Spawn pipeline (replaces legacy `trySpawnMonster`)
Triggered by Grave Loam random ticks (passive) and the Summoning Engine (active). Gated by the spawning on/off toggle.

```
attempt(level, loamPos):
  1. toggle: spawning enabled (config / engine redstone)
  2. dark gate: rawBrightness(loamPos.above()) <= lightGate              // one light read
  3. loose cap: loose blighted mobs near loamPos < maxLooseMobs            // cargo excluded
  4. spawnSpace = loamPos.above(); require it free (belt space counts as free) and the space above that free
  5. type = weighted pick from the soil's allowed pool (default: biome MONSTER pool via
     generator.getMobsAt(...), routed through EventHooks.getPotentialSpawns for mod compat)
     skip #blightworks:grave_loam_blacklist
  6. NO vanilla SpawnPlacements floor check (floor is Grave Loam by definition; isValidSpawn stays false).
     Instead: mob fits (checkSpawnObstruction / collision), dark gate already passed
  7. mob = type.create(level); mob.setPos(centered on spawnSpace); random yaw
  8. EventHooks.finalizeMobSpawn(..., MobSpawnType.SPAWNER, ...) AFTER setPos      // fixes D4
  9. applyBlight(mob) BEFORE addFreshEntity                                        // fixes D6
 10. if a belt is in spawnSpace: mark as cargo (setNoAi(true), persistent, uncounted)
 11. level.addFreshEntity(mob)   // not WithPassengers: skip jockey riders
```

**Compatibility [USER]:**
- Spawns are created with spawn type **`SPAWNER`** (1.21.1 `MobSpawnType`) and go through the standard position-check and finalize-spawn events so mob-cap and spawn-control mods (e.g. TorchMaster) can handle them the way they handle spawner spawns, and efficiently ignore them where configured. [VERIFY exact NeoForge event names and how TorchMaster, and similar mods, treat the SPAWNER type]
- **Correction (found in Stage 3c):** vanilla `NaturalSpawner.createState` counts every non-persistent mob against the monster cap regardless of spawn type, so SPAWNER-type spawns do NOT bypass natural caps. Loose blighted mobs are therefore marked persistent (`setPersistenceRequired`), which makes the cap and far-away despawn skip them; the mod's own deadline still removes them.

**Awkward mobs [USER]:** off by default via `#blightworks:grave_loam_blacklist`. Default contents [DEFAULT, confirm]: slime, magma cube, enderman, and any mob whose behavior depends on AI to function. Future soil variants will opt specific spawn types back in.

### 5.2 Blighted mob state
- Attachment `blighted` (synced to clients) with state **LOOSE** or **CARGO**; attribute modifiers on attack damage/speed (legacy +1.5 / +0.2 `ADD_MULTIPLIED_BASE`); per-level roster for loose mobs; `EntityJoinLevelEvent` re-registration; dark-gray client tint; client smoke particles.
- **LOOSE** (bare-loam spawns): keep AI, keep buffs, 600-tick lifetime (deadline stored, swept in batches), count toward the loose cap.
- **CARGO** (anything touched by a belt): `NoAI`, exempt from natural despawn, **no lifetime**, **not counted in any cap** [USER], immune to sunburn (cancel fire ignition/damage via the appropriate living event) so surface lines do not pre-kill cargo and steal drops. [DEFAULT] [VERIFY event]. Buffs are moot while immobilized.
- **Bounding cargo:** because cargo is uncounted, the pipeline relies on the **free-space check (step 4)** to stop stacking. Spawning on a belt tile stops while that tile is occupied, so an unpowered or blocked line fills up and then stops, rather than growing without limit. [DEFAULT, decided §12]

### 5.3 Kill → loot → storage
```
mob touches the Grinder Head discs → damaged each interval by the grinder fake player
mob dies → drops (LivingDropsEvent, LOW priority) and XP nuggets go into that head's storage
storage full → the rest drops in the world as normal items
storage → funnels / chutes / hoppers (extract only), or sneak + empty-hand right-click
```

## 6. Systems

### 6.1 Power and stress [USER]
- Low Belt ends and segments, Grinder Head and Summoning Engine are Create kinetic blocks (the Grinder Head and Summoning Engine carry stress). **Grave Loam is not kinetic.** [USER] The Summoning Engine is how rotation affects the loam.
- Stress impacts are registered through `BlockStressValues.IMPACTS` (addon-facing; `CStress.setImpact` rejects non-Create blocks). [verified in Create 6.0.10]
- Relative impacts [DEFAULT]: Belt low (controller only, scales with length); Grinder medium-high (scales with RPM); Summoning Engine high. Tune against Create's saw/press/mixer.

## 7. Theme, art and audio [USER direction; details DEFAULT]
- **Palette:** brass, copper, gunmetal, soot-black, oil-green accents, ember glow. Grave Loam stays near-black with rust/ember flecks.
- **Models:** riveted plating, visible gears and pistons (Summoning Engine: animated pistons + flywheel), Grinder Head with a spinning blade drum (Create-style kinetic rendering [VERIFY `KineticBlockEntityRenderer` / partial models]), tread-pattern belt surface with scrolling animation tied to network speed if feasible.
- **Particles:** steam on the engine, sparks on the grinder, soot-smoke on loam (client-side only).
- **Audio:** low engine chug, blade whir scaled with RPM, belt clank; rate-limit sound events.

## 8. Configuration (server config unless noted)

| Key | Default | Notes |
|---|---|---|
| `drop.witherSkeletonWeightPercent` | 10 | wired (legacy D5) |
| `soil.spawningEnabled` | true | master on/off for loam spawning |
| `soil.maxLooseMobs` | 10 | loose blighted mobs near a patch; cargo excluded |
| `soil.localRadius` | 8.0 | |
| `soil.maxTotalLooseMobs` | 200 | per dimension, O(1) counter |
| `soil.lightGate` | 4 | |
| `blight.bonusStrength` / `bonusSpeed` | 1.5 / 0.2 | enable flag |
| `blight.looseLifetimeTicks` | 600 | loose mobs only |
| `belt.maxLength` | 64 | segments per line |
| `belt.rpmDivisor` | 480 | blocks/tick = RPM / divisor (Create's formula) |
| `belt.pushPlayers` / `pushItems` | true / true | |
| `grinder.dpsPerRPM` | 0.15 | |
| `grinder.lootingLevel` | 0 | |
| `grinder.creditCreateKillers` | true | fake-player credit for Create saw/drill/crush kills on cargo |
| `grinder.damagesPlayers` | false | |
| `engine.radius` | 12 | |
| `engine.minRPM` | 16 | |
| `engine.attemptsPerSecondAt64RPM` | 2.0 | respects caps |
| `grinder.storageSlots` | 20 | kill storage per head, = Create's `vaultCapacity` default; 0 = off |
| `blacklist` tag | slime, magma cube, enderman | `#blightworks:grave_loam_blacklist` |

Cache values in static fields and refresh on `ModConfigEvent.Loading/Reloading`.

## 9. Performance architecture

Targets: dormant farms ≈ zero cost; active farms scale with *work done*, not block count.

1. **Loam random tick: cheapest-first.** Toggle → dark gate (one light read) → quick `above` check → only then spread/spawn work.
2. **O(1) caps and spatial roster.** Per-level counters; roster bucketed by chunk/section for "loose mobs near" counts instead of a large `getEntitiesOfClass`. Cargo is never in the roster.
3. **Spawn work ordering.** Pick type, blacklist, fit check, `setPos`, obstruction check **before** `finalizeMobSpawn`; reuse `MutableBlockPos`; avoid repeated `AABB` allocation.
4. **Engine-driven spawning** samples from a per-chunk registry of Grave Loam positions (maintained in `onPlace`/`onRemove`).
5. **Controller-only belts.** As in Create, every segment is a kinetic block entity but non-controller segments return early; only the controller moves passengers, so cost scales with lines and cargo, not segment count. Topology is cached with the controller and recomputed on placement/removal/wrench.
6. **NoAI cargo** skips goal/pathfinding work, a major TPS win.
7. **Lifetime via deadlines** for loose mobs only, swept in batches every 20 ticks.
8. **Zero server particle packets.** Smoke/steam/sparks are client-side, driven by the synced attachment and block state.
9. **Kill drops go straight into the Grinder Head**, so kills create no item/orb entities until storage is full.
10. **Render path.** Tint mixin with no per-renderer mutable state; preserve the original alpha for invisible-entity translucency. [VERIFY `LivingEntityRenderer.render` in 1.21.1]
11. **Kinetic cost.** Follow Create's consumer pattern (update on speed change, not per tick); Grinder only ticks hit logic while powered and a mob is in its volume.

## 10. Legacy defect disposition

| Legacy | Disposition |
|---|---|
| D1 daylight burn never works | Removed entirely |
| D2 overwrites block above with fire | Gone with burn logic; never replace non-replaceable blocks |
| D3 burn converts `pos` not target | Gone with burn logic |
| D4 finalize before setPos | Fixed (finalize after positioning) |
| D5 dead drop-weight config | Wired through a configurable GLM/event |
| D6 cursed after join | Blight applied before `addFreshEntity` |
| D7 local cap counts all monsters | Counts loose blighted mobs only |
| D8 misc (creative consume, shovel tag, mixin alpha, protection checks, dead code) | Fixed as in §4.1-4.2 and §9.10 |

## 11. Edge cases

- **Sunburn:** loose zombies/skeletons burn per vanilla; cargo is immune (§5.2).
- **Water:** loam spawn needs a dry space; belts under water unsupported in v1.
- **Creepers/Witches/etc. as cargo:** NoAI prevents explosions and potion throwing; verify damage-triggered AI wake-ups do not re-enable behavior, and re-assert `setNoAi`.
- **Slimes/magma cubes:** blacklisted by default (size-splitting spawns extra mobs).
- **Jockeys:** skipped by plain `addFreshEntity` and positioning before finalize.
- **Chunk unload:** cargo mobs unload with the chunk; roster rebuilds on `EntityJoinLevelEvent`; belt-network caches rebuild on chunk load.
- **Overstress/unpower:** everything degrades safely: belts stop, grinder stops, engine stops; mobs stay immobilized and spawning stops once belt tiles are occupied (§5.2).
- **Entity cramming:** dense lines hit cramming damage; exempt cargo via damage event. [DEFAULT]
- **Multiplayer protection:** placement events for Witherbile; machines respect standard claim checks.
- **Dimensions:** spawns use that dimension's biome pools; structure-specific pools work through `getMobsAt`.

## 12. Decisions and remaining checks

**Settled by you:** soil non-kinetic; vanilla spawn validity off; no daylight burn; cargo has no lifetime and is uncounted; awkward mobs off by default; SPAWNER-type compat approach; fake-player kill credit; no chutes; kill storage in the Grinder Head (Death Silo dropped); names; Create-powered half-slab Low Belts with the Grinder Head as killer.

**Settled on suggestion (working answers; revisit any time):**
1. **Belts:** half-slab Low Belt with Low Shaft ends (§4.3); direction follows RPM sign.
2. **Killers:** Grinder Head for v1, plus the shared kill-credit hook so Create's saw, drill and crushing wheel also work at the belt end. More custom killers later.
3. **Cargo bounding:** the free-space check on each belt tile is the only limit; no extra cap. Revisit after profiling.
4. **Spawn toggle:** global `soil.spawningEnabled` plus Summoning Engine redstone; no per-patch control in v1.
5. **Blacklist default:** slime, magma cube, enderman (future soil variants will opt mobs back in).
6. **Loot:** stored in the killing Grinder Head; overflow drops normally.
7. **Storage:** 20 slots per head (Create's `vaultCapacity` default), no GUI, extract-only.
8. **Recipes:** the §3 list as working defaults, tuned in playtest.
9. **Term:** "blighted" stays.

**Still to verify while coding:**
- `entityInside` firing for the thin belt shape and NoAI cargo.
- `lastHurtByPlayerTime` semantics for the credit hook.
- How TorchMaster-style mods treat `SPAWNER`-type spawns in 1.21.1.
- Whether Grave Loam spreading sees through a belt cell.
- Flywheel `ScrollInstance` use from an addon, and the renderer fallback.

## 13. Suggested module layout

```
blightworks/
  BlightworksMod.java
  registry/ (blocks, items, block entities, attachments, creative tab, damage types)
  block/loam/GraveLoamBlock.java             // thin block, delegates to services
  block/low/                                 // Low Shaft, Low Shaft with Gear, Low Belt, BeltCarrier, BeltRuns, EndLinks
  client/visual/ + client/render/            // Flywheel visuals + renderer fallbacks
  event/KillCreditHandler.java               // fake-player credit hook
  block/grinder/GrinderHeadBlock(+Entity).java       // Create kinetic consumer
  block/engine/SummoningEngineBlock(+Entity).java    // Create kinetic consumer
  item/WitherbileItem.java
  blight/BlightService.java                  // attachment, modifiers, roster, lifetime, cargo state
  spawn/SpawnService.java                    // §5.1 pipeline
  loot/DropRouting.java                      // §5.3 (optional direct routing, vacuum)
  client/ (tint mixin, particles, renderers)
  config/Config.java
data/: tags, loot tables, recipes, damage_type, GLM
```

**Suggested build order (easiest first)**
1. Project skeleton with Create as a required dependency; dev run.
2. Witherbile + Grave Loam with fixes; spawn pipeline on bare loam (SPAWNER type, toggle, blacklist).
3. Belt carrying entities (done first on a 1/16 test belt, later replaced by the Low Belt).
4. Cargo state: NoAI, uncounted, sunburn immunity.
5. Power the belts: Low Shaft ends, kinetic network, RPM-driven speed and scrolling top run.
6. Grinder Head + fake-player credit hook + normal drops off the belt end.
7. Grinder storage (kill drops and nuggets stored in the head, extract-only; replaces the Death Silo).
8. Summoning Engine.
9. Art/audio, config, recipes/progression.
10. Performance pass against §9 (profile a 200-mob loaded line).

## 14. Test plan

1. Belt on Grave Loam in darkness: mobs spawn on the belt; light and spread unaffected by the belt; vanilla natural spawns never occur on loam.
2. Spawning toggle off → no loam spawns; on → resumes.
3. Cargo stays immobile, is carried to the end at the expected speed, direction changes with the wrench and with negative RPM; tread scroll matches RPM and freezes when unpowered; immune to sunburn; unaffected by caps/lifetime.
4. Blacklisted mobs never spawn; awkward-mob default list holds.
5. Grinder at 16/64/256 RPM: dps scales; unpowered does nothing; overstress stops.
6. Kill credit (Grinder and Create saw/drill/crushing wheel): XP orbs and player-only drops occur; items flow off the belt end into funnels/hoppers like normal drops.
7. Grinder storage: kill drops and nuggets stored; overflow drops; funnel/chute/hopper extraction; sneak-empty; contents spill on break.
8. Compat: TorchMaster-style spawn-control mod treats spawns as spawner-type; Create wrench actions; protection-mod placement events.
9. Persistence: save/load with cargo on belts, partial grinder storage contents.
10. Performance: 200 loose + cargo mobs on a line, 5 engines, 2000 loam blocks; server MSPT comparable to or better than legacy at the same mob count.

## 15. As-built notes (through v0.5.0)

- Package is `dev.blightworks`. Entry class `Blightworks`; services `BlightService`, `SpawnService`; attachment `blightworks:blighted` holds `BlightData(cargo, deadline)` (not yet synced to clients).
- Extra config beyond §8: `soil.spreadEnabled`, `soil.respectProtection` (posts a null-entity `BlockEvent.EntityPlaceEvent` before each spread), `soil.dimensionBlacklist` (empty by default), `blight.bonusEnabled`, and `soil.maxTotalLooseMobs` default 1000.
- Loose-mob roster is a flat per-dimension set (not chunk buckets); the per-area cap scans it linearly.
- Tag `#blightworks:spawn_space_ok` lists blocks that count as free spawn space despite a collision shape (belts later); spawn Y is raised by that block's collision top.
- Jockeys are intentionally left as vanilla; Witherbile does not work on existing loam; decay-15 blocks skip ticking.
- Stage 4 adds Create 6.0.10 as a required dependency (local jar in `libs/`; verified building and loading).
- (Historical, removed in v0.16.3) Stage 5a: the Cogtread Belt is a plain `Block` + `BlockEntity` (not kinetic yet). `facing` + `drive` blockstate; the segment with `drive=true` is the controller; a fixed `belt.testSpeed` replaces RPM until Stage 6. No separate belt network manager: the controller is found by walking back along the line. The belt is listed in `#blightworks:spawn_space_ok`.
