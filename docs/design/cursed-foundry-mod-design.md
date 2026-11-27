# Cursed Foundry: Design Specification

*A steampunk / dieselpunk, Create-powered mob-grinding mod for Minecraft 1.21.1 on NeoForge 21.1.x. Working title and mod id (`cursedfoundry`) are changeable.*

## 0. How to use this document

This is a design brief for a fresh coding context. Load these together:

1. **This document**, the design.
2. **`cursed-evil-behavior-spec.md`**, the clean-room behavioral spec of the legacy mod this one grows out of (Drop of Evil + Cursed Earth). Where this document says "legacy", that file has the exact mechanics, constants and defects (D1–D8).
3. **NeoForge 1.21.1 source** and **decompiled Minecraft 1.21.1** (names under `net.minecraft`).
4. **Create's source for Minecraft 1.21.1 / NeoForge (6.0.x line)**. *It has not been provided or verified in any research for this document.* Every Create API named below is a pointer for lookup, not a confirmed signature.

**Tags**
- **[USER]**: decided by the person commissioning the mod.
- **[DEFAULT]**: my interpretation or filler; confirm or override (collected in §13).
- **[VERIFY]**: must be checked against source before coding.

**Reference-mod note.** Dark Utilities' *Vector Plates* are the inspiration for the belt: flat, rotatable blocks that push entities in an arrow direction, come in speed tiers, rotate via sneak-click, and let mobs spawn on top. I could not retrieve its 1.21.1 source and it is **LGPL-2.1**: reimplement the *mechanism* from vanilla/NeoForge/Create APIs. Do not copy its code.

---

## 1. Pillars

1. **Progression is a chain:** Wither Skeleton → Drop of Evil → Cursed Earth → Create-brass-tier machines → a fully automated mob farm. [USER]
2. **The farm is Create-native.** All machines are rotation consumers on Create's stress system; Create is a hard dependency. [USER]
3. **Mobs are cargo.** Mobs spawn on belts, are immobilized, are carried by belts and chutes, and meet a rotating blade array. [USER]
4. **Easy to build, cheap to run.** Belts are placement-trivial (auto-connect, wrench to rotate) and, like the legacy mod's fixes, everything is architected to cost almost nothing per tick. [USER + DEFAULT]
5. **Look:** brass, copper, riveted iron, soot, steam. A dieselpunk foundry, not a magic circle. [USER]

The farm runs in the **Overworld and other dimensions with normal biome monster pools**, not in the End. "In the end" meant "final product". [USER]

---

## 2. Progression ladder [USER gating; recipes DEFAULT]

| Step | Obtain | Unlocks |
|---|---|---|
| 1 | Kill Wither Skeletons (Nether fortress). 10% chance, configurable, for **Drop of Evil** | Cursed Earth |
| 2 | Use Drop of Evil on dirt-type block | Cursed Earth patch + cascading spread |
| 3 | Create **brass tier** reached (brass ingots/sheets/casing) | Craft all machines below |
| 4 | Build: Cogtread Belts, Belt Drive Unit, Mob Chute | Mob transport |
| 5 | Build: Grinder Head | Kill mechanism |
| 6 | Build: Death Silo | Loot + XP storage |
| 7 | Build: Summoning Engine (needs Drop of Evil as a crafting ingredient) | Boosted spawn rate |

Suggested recipe shapes [DEFAULT]: brass casing as the core of every machine; Drop of Evil is an ingredient for **Summoning Engine** (and optionally Grinder Head). Cheap items (belt, chute) use brass sheets/andesite alloy. Use Create's mechanical-crafting or sequenced-assembly for the Summoning Engine. Final recipes are an open item (§13).

---

## 3. Content specification

### 3.1 Drop of Evil (item): carried over, with fixes
- Legacy behavior: right-click on a block in `#cursedfoundry:cursed_earth_replaceable` converts it to Cursed Earth and schedules a burst tick (see legacy spec §5.1). Stack size 16.
- **Changes** [DEFAULT]:
  1. Check `player.mayUseItemAt(...)`/adventure-mode and fire a placement event so protection mods work.
  2. Do not consume in creative.
  3. Client returns SUCCESS only if the clicked block is a valid target.
  4. Play a sound and spawn a few ember/steam particles.
- **Drop chance must actually be configurable** (legacy defect D5). Implement via a custom global loot modifier (or `LivingDropsEvent`) that reads the config weight. Default 10% per Wither Skeleton death, no "killed by player" requirement.

### 3.2 Cursed Earth (block): carried over, modified for belts
Keep the legacy mechanics: `decay` 0..15 blockstate, random ticking, darkness gate (`rawBrightness(above) ≤ 4`), slow spread (4 samples in 5×5×5), burst cascade (45 cells, 2–10 tick rescheduling), decay-limited reach, in `#minecraft:dirt`, loot (silk touch → itself, else dirt). Exact numbers are in the legacy spec §5.2.

**Changes**
1. **`isValidSpawn` must allow spawning on top of it.** [USER intent, mechanism VERIFY] Legacy sets it to false, which makes vanilla's floor check (`Mob.checkMobSpawnRules` tests the block *below* the passed position) reject a belt sitting on Cursed Earth. Options: (a) set it true (also lets vanilla natural spawns use it in the dark; acceptable); or (b) a custom validator for this mod's spawns that bypasses the vanilla floor test. Recommend (a) unless you want to stop natural spawns.
2. **Light and spread must see through belts.** The belt on top must have `lightBlock = 0` and non-occluding shape so (i) the darkness gate and monster light test read true light and (ii) `trySpread`'s "block above opacity ≤ 2" check passes.
3. **Spawn position becomes the block space above the surface**, which is the belt's own block space when a belt is present (see §4.1). Without a belt, behave like legacy (spawn standing on top).
4. **Daylight burning (legacy D1):** the legacy daylight-burn never worked (soul fire on a non-soul-base block is removed in the same call). **Default `burnInDay = false`** to preserve de-facto behavior and make surface farms viable. If true, implement real burning (convert to dirt after exposure, or ignite regular fire). [DEFAULT]
5. **Fix D2/D3:** never overwrite a non-replaceable block above; sample target position correctly when burning neighbors. Fire logic must be cheap (see §8).
6. Add `mineable/shovel` tag entry. [DEFAULT]
7. Remove all server-side smoke particles; client `animateTick` smoke only, as legacy.

### 3.3 Cogtread Belt (block): the "carpet" mob conveyor [USER]
A thin, carpet-like block laid on top of any block. Pushes entities standing on it in its facing direction.

- **Shape/behavior:** thin collision (≈1/16) or none; `noOcclusion`; `lightBlock 0`; not a signal source; not in `#minecraft:prevent_mob_spawning_inside`; not "dangerous". These are exactly the vanilla conditions for a spawn space [V: `NaturalSpawner.isValidEmptySpawnBlock`, `SpawnPlacementTypes.ON_GROUND`], so mobs can spawn in the belt's space with the supporting block as the floor, including Cursed Earth.
- **Blockstate:** `facing` (4 horizontal) plus optional `slope`/corner variants if desired (auto-connect shape; see below). No ticking.
- **Placement:** auto-orient to the player's facing; **auto-connect** to adjacent belts (visual joins/corners only). No manual direction setup needed. [USER: "easier to place"]
- **Rotation:** Create's **wrench** rotates a placed belt (implement Create's `IWrenchable`; sneak-wrench dismantles). [USER] [VERIFY API]
- **Movement:** every tick, entities overlapping the belt's space and standing on it get horizontal velocity along `facing` at the network speed (see §5.3). Prefer driving this from the block's entity-overlap callback (`entityInside`/equivalent) so cost scales with entities on belts, not number of belts. [VERIFY which callback fires for thin non-collidable blocks]
- **Mob immobilization:** a mob first touched by a belt (or chute) gets `setNoAi(true)`; vanilla physics (gravity/friction) still applies [VERIFY `LivingEntity.aiStep`/`travel` under NoAI], and belts supply motion by writing `deltaMovement`. Mobs are "carried like cargo". [USER]
- **Players/items on belts:** players and item entities are pushed too (like a vector plate). Optional config to restrict to mobs only. [DEFAULT]
- **Tiers:** not required. Speed is determined by the driving unit's RPM instead. [DEFAULT]
- **Mob-width rule:** mobs wider than a belt lane (e.g. spiders, ~1.4 wide) are carried by belts but cannot enter a Mob Chute (§3.5). [DEFAULT]

### 3.4 Belt Drive Unit (kinetic consumer): gives belts power [DEFAULT interpretation of "belts use stress"]
Belts are carpet layers and cannot take shaft connections, so a **Belt Drive Unit** (a small brass/iron kinetic block) is attached at the start of a belt line (adjacent to the first belt) and drives the connected belt/chute network.

- Is a Create kinetic block with a stress impact that **scales with the number of segments** it drives (cap configurable, default ~64 segments per drive).
- Network speed = f(|RPM|), e.g. blocks/sec = `RPM/32 × 1.0` (64 RPM ≈ 2 blocks/s; tunable in config). Direction follows the sign of RPM only if "reverse on negative RPM" is enabled; default: **belt `facing` always wins**, RPM sign ignored. [DEFAULT]
- Unpowered or overstressed → network speed 0; mobs just stand (still immobilized).
- A network may have several drives; speed is the max (or sum, configurable) of the drives touching it.
- Network = belts + chutes connected end-to-end. Topology/speed should be cached (see §8), recomputed on placement, removal, wrenching and RPM change.

### 3.5 Mob Chute (block): vertical transport, replaces fans [USER]
A 1×1 vertical brass tube. Carries immobilized mobs up or down, connects belt ends to other belt levels.

- **Blockstate:** `direction` UP/DOWN (wrench flips). Auto-connects to chute above/below.
- **Transfer rules:** a belt facing into the chute's side/base inserts mobs; chute top/bottom outputs onto a belt or open space. The chute moves mobs at the network speed.
- **Entry gating:** mobs with width > 1.0 are rejected (they stay on the belt). Optionally a "hostile only" intake via config. [DEFAULT]
- Interior is rendered with a glass/brass look so mobs are visible inside; the chute's collision is the tube wall, the interior is non-solid.
- **No fans exist.** Mob Filters and sorting are out of scope for v1 (possible future: filter belts by mob type/tag). [USER: no fans]

### 3.6 Grinder Head: blade/saw array (kinetic consumer) [USER]
Placed at the end of a belt line, facing the incoming belt. A spinning blade array (Create-saw-like model) in a brass housing.

- Kinetic consumer; **damage scales with |RPM|**. Suggested [DEFAULT]: `dps = |RPM| × 0.15` (64 RPM ≈ 9.6 hp/s) applied in hits every 5–10 ticks with invulnerability-frame handling; configurable. Stress impact scales with RPM like other Create consumers.
- Hit volume: the block space in front of the head (1×2 or 1×1×? tall to catch all mob heights; default 1 wide × 2 tall × 1 deep). Anything inside is damaged by a dedicated damage type (data-driven `damage_type`, e.g. `cursedfoundry:grinder`).
- **Kill credit:** attribute kills to a fake player (NeoForge `FakePlayer`) so that "killed by player" loot, XP orbs and player-only drops occur, with an optional configured looting level (default 0). [DEFAULT] [VERIFY: how Create does the same, e.g. its saw/drill/deployer fake-player handling]
- Unpowered or overstressed → no damage.
- Safe for players: no damage to players unless config enables it. [DEFAULT]

### 3.7 Summoning Engine (kinetic consumer): boosts Cursed Earth spawning [USER]
A steampunk engine block that raises spawn rate for Cursed Earth patches nearby.

- Kinetic consumer; effect scales with RPM (below a minimum RPM, no boost).
- **Radius** (default 12 blocks horizontal, ±6 vertical) [DEFAULT]. Affects Cursed Earth inside it.
- **Mechanism (recommended):** the engine itself runs spawn attempts on Cursed Earth positions in its radius at a rate proportional to RPM, instead of multiplying each block's random-tick odds. This costs O(attempts), not O(blocks) (see §8). Cursed Earth keeps its passive random-tick spawning at the legacy rate regardless. [DEFAULT]
- Respects all caps (local, global); the engine can raise the **per-patch cap** modestly (upgrade-free in v1; optional later: upgrade slot).
- Needs a Drop of Evil to craft; no fuel. Visuals: pistons pumping, steam, glowing slot when active.
- Redstone: on/off via signal. [DEFAULT]

### 3.8 Death Silo: vertical vault-style loot and XP store [USER]
- **Fixed multiblock: exactly 3×3 footprint, 9 blocks tall (81 blocks).** [USER] It forms when complete, like Create's vault/fluid-tank connectivity. Likely implementation pointer: Create's `ItemVault` (item inventory) combined with `FluidTank`'s vertical connectivity (`ConnectivityHandler`, `IMultiBlockEntityContainer`). [VERIFY]
- **Stores items and Create's native XP nuggets** (`create:experience_nugget`). [USER] XP orbs are converted into nuggets on intake (Create's nugget XP value, 3 XP per nugget [VERIFY]); a controller keeps a fractional-XP remainder so none is lost.
- **Intake:** it picks up loot and XP orbs "nearby", vault-style. [USER] Recommended implementation (see §5.4): drops are routed straight into the nearest silo by event, with a low-frequency vacuum for strays.
- **Output:** standard item-handler capability on all faces (Create funnels, chutes, hoppers). Players can open its GUI (vault-like grid). Nuggets are ordinary items in it, so existing Create logistics (and players holding them) work.
- **Capacity:** configurable per block (default same slot-per-block as Create vault) × 81 blocks. [DEFAULT]
- Breaking a segment does not drop everything; the multiblock splits and contents redistribute like vaults. [VERIFY approach]

### 3.9 Wrench and tools
Create's wrench (`IWrenchable`) is the only tool: rotate belts, flip chutes, rotate drive/grinder, dismantle. No custom tool. [USER]

---

## 4. Cursed mobs and the spawn pipeline

### 4.1 Spawn pipeline (replaces legacy `trySpawnMonster`)
Triggered by Cursed Earth random ticks (passive) and the Summoning Engine (active).

```
attempt(level, earthPos):
  1. dark gate: rawBrightness(earthPos.above()) <= 4                      // one light read
  2. global cap: counter(level) < maxTotalCursedMobs                      // O(1) counter, not roster iteration
  3. local cap: cursed mobs near earthPos < maxSpawnedMobs                // from spatial roster, not a world entity query
  4. spawnSpace = earthPos.above()                                        // the belt's space when a belt is present
     require spawnSpace is a valid empty spawn block (vanilla rules) and 'above' also free
  5. type = weighted pick from generator.getMobsAt(biome, structures, MONSTER, earthPos)
     skip #cursedfoundry:cursed_earth_blacklist (wide mobs such as spiders are still allowed; belts carry them, only chutes reject them)
  6. SpawnPlacements.checkSpawnRules(type, level, NATURAL, spawnSpace, rand)   // floor = earthPos
  7. mob = type.create(level); mob.setPos(centered on spawnSpace); mob.moveTo with random yaw
  8. obstruction check (cheap, before heavy work)
  9. EventHooks.finalizeMobSpawn(...)  // AFTER setPos (fixes legacy D4)
 10. applyCurse(mob) BEFORE addFreshEntity (fixes D6): attachment + attribute modifiers
 11. if belt under mob: setNoAi(true)
 12. level.addFreshEntity(mob)   // not WithPassengers: skip jockey riders
```

Notes:
- The legacy check passed the Cursed Earth position as `pos`. Here the rule position is the **space above**, so the floor under test is the Cursed Earth/support block (needs `isValidSpawn` true, §3.2) and the light test happens in real air/belt space. [USER intent: "belt shouldn't affect darkness spawns"]
- NeoForge's `getPotentialSpawns` event (used by vanilla's `NaturalSpawner.mobsAt`) is bypassed by `generator.getMobsAt` (legacy behavior). Decide whether to route through `EventHooks.getPotentialSpawns` for mod compatibility. [DEFAULT: yes, route through it]
- Mobs spawned on bare Cursed Earth (no belt) keep AI and behave like legacy hostiles. Only belt/chute contact immobilizes.

### 4.2 Cursed mob state (carried over, tuned)
- Attachment `is_cursed` (Boolean, serialized, synced to clients), attribute modifiers on attack damage and movement speed (legacy: +1.5 and +0.2 `ADD_MULTIPLIED_BASE`, i.e. 2.5× and 1.2×), per-level roster, `EntityJoinLevelEvent` re-registration, dark-gray client tint, smoke particles.
- **Buffs are mostly moot for belt-bound mobs** (they are immobilized). Keep the buffs for bare-earth spawns; allow config to disable them.
- **Lifetime:** legacy is 600 level ticks then silent `discard()`. For farms, **lifetime is paused while the mob is on a belt/chute** (so long lines do not despawn cargo); caps bound the total. [DEFAULT] Mobs off belts keep the 30 s lifetime. Store a deadline instead of incrementing per tick (see §8).
- **Sunburn:** belt-bound cursed mobs are immune to sun-burning (cancel the fire damage/ignition via the appropriate living-damage event) so daytime surface lines don't pre-kill cargo and steal drops. [DEFAULT] [VERIFY event name]
- Optionally prevent them from dropping loot when discarded by lifetime (legacy: none).

---

## 5. Systems

### 5.1 Power and stress [USER]
- All machines (Belt Drive Unit, Grinder Head, Summoning Engine) are Create **kinetic consumers**. Create supplies rotation (water wheels, steam engines, etc.). This mod adds **no generators**. [USER]
- Stress impacts are config/data-driven following Create's convention for the target version. [VERIFY mechanism for 6.0.x: registrate default stress values vs data/config]
- Suggested relative impacts [DEFAULT]: Belt Drive ~ low, scaling with segments; Grinder Head ~ medium-high, scaling with RPM; Summoning Engine ~ high. Tune against Create's saw/press/mixer.

### 5.2 The "Cursed Earth uses stress" interpretation [DEFAULT]
Cursed Earth blocks themselves are not kinetic. Rotation affects them only through the **Summoning Engine** (and the Drive/Grinder for transport/killing). This was the recorded intent: power flows from Create to the machines, and the engine is how the earth "uses" it.

### 5.3 Mob transport
- Belt network speed from drive units' RPM; direction from belt/chute facing.
- Movement implemented by setting `deltaMovement` on overlapping entities each tick (or by a per-entity "carried" tracker if overlap callbacks prove unreliable). [VERIFY]
- Mobs carried through belt → chute → belt transitions: entry at connected faces; no mob-mob collision push-out should break the line (set `noPhysics`? No: keep collisions, but belts re-assert motion). Test dense lines. [DEFAULT/VERIFY]
- An unconnected belt end simply stops mobs at the edge (they sit there immobilized) unless the end faces an open drop.

### 5.4 Kill → loot → silo pipeline
```
mob enters Grinder Head volume → damaged each interval by fake-player grinder damage
mob dies → NeoForge posts LivingDropsEvent (items) and LivingExperienceDropEvent (XP)
  if a Death Silo is within range R of the mob (spatial lookup):
        insert drops directly into silo inventory (cancel entity creation for inserted stacks)
        convert XP to nuggets (+ remainder bank), insert nuggets
        overflow → spawn as normal entities
  else normal vanilla drops
stray item/orb entities near a silo → low-frequency vacuum (every ~10 ticks) into silo
```
Rationale: avoids spawning hundreds of item entities and XP orbs, the largest lag source of mob farms. [DEFAULT] [VERIFY event ordering and cancelability in NeoForge 21.1.x: `LivingDropsEvent`, `LivingExperienceDropEvent`]

---

## 6. Theme, art and audio [USER direction; details DEFAULT]

- **Palette:** brass, copper, gunmetal, soot-black, oil-green accents, ember orange glow. Cursed Earth stays near-black with rust/ember flecks.
- **Models:** riveted plating, visible gears and pistons (Summoning Engine: animated pistons + flywheel), Grinder Head with a spinning blade drum (animated via Create-style kinetic rendering [VERIFY: Create's `KineticBlockEntityRenderer` / partial models]), glass-and-brass Mob Chute, tread-pattern belt surface with scrolling animation tied to network speed if feasible.
- **Particles:** steam puffs on the engine, sparks on the grinder, soot-smoke on Cursed Earth (client-side only).
- **Audio:** low engine chug, blade whir scaled with RPM, belt clank; keep volume sane for many machines (rate-limit sound events).
- **Naming/UI style:** "Cogtread Belt", "Grinder Head", "Summoning Engine", "Death Silo", "Drop of Evil", "Cursed Earth", "Belt Drive Unit", "Mob Chute". Creative tab "Cursed Foundry" with Drop of Evil icon.

---

## 7. Configuration (server config unless noted)

| Key | Default | Notes |
|---|---|---|
| `drop.witherSkeletonWeightPercent` | 10 | now actually wired (legacy D5) |
| `earth.burnInDay` | false | see §3.2 |
| `earth.maxLocalCursedMobs` | 10 | counts cursed mobs near patch (legacy counted all monsters; D7) |
| `earth.localRadius` | 8.0 | |
| `earth.maxTotalCursedMobs` | 200 | per dimension, O(1) counter |
| `earth.lightGate` | 4 | |
| `curse.bonusStrength` / `bonusSpeed` | 1.5 / 0.2 | `ADD_MULTIPLIED_BASE`; enable flag |
| `curse.lifetimeTicks` | 600 | paused on belts |
| `belt.maxSegmentsPerDrive` | 64 | |
| `belt.blocksPerSecondAt64RPM` | 2.0 | |
| `belt.pushPlayers`/`pushItems` | true/true | |
| `grinder.dpsPerRPM` | 0.15 | |
| `grinder.lootingLevel` | 0 | |
| `grinder.damagesPlayers` | false | |
| `engine.radius` | 12 | |
| `engine.minRPM` | 16 | |
| `engine.attemptsPerSecondAt64RPM` | 2.0 | respects caps |
| `silo.slotsPerBlock` | 20 | verify Create vault default |
| `silo.routeRadius` | 6 | direct-route range |
| `blacklist` tag | empty | `#cursedfoundry:cursed_earth_blacklist` |

Cache values in static fields and refresh on `ModConfigEvent.Loading/Reloading`.

---

## 8. Performance architecture (the "optimized" part)

Derived from the legacy cost profile (legacy spec §8). Targets: dormant farms ≈ zero cost; active farms scale with *work done*, not with block count.

1. **Cursed Earth random tick: cheapest-first.** Order: dark gate (1 light read) → quick `above` check (fire/replaceable) → only then spread/spawn work. Do fire-neighborhood sampling rarely (e.g. 1 in 4 ticks, 3 samples), not 10 reads every tick.
2. **O(1) caps and spatial roster.** Per-level counters; roster bucketed by chunk (or section) for "cursed mobs near" counts instead of a 17³ `getEntitiesOfClass` plus streams. Counts only cursed mobs (behavior change from legacy D7).
3. **Spawn work ordering.** Pick type, blacklist, spawn rules, set position, obstruction check **before** `finalizeMobSpawn` and entity-heavy work; reuse `MutableBlockPos`; avoid allocating `AABB` repeatedly.
4. **Engine-driven spawning.** The Summoning Engine samples from a per-chunk registry of Cursed Earth positions (maintained in `onPlace`/`onRemove`), so boosted spawning does not multiply per-block ticks.
5. **No ticking belts.** Belt blocks have no `BlockEntity` (or a non-ticking one). Motion is applied via entity-overlap callbacks. Network topology and speed are cached in a per-level structure and invalidated by placement/removal/wrench/RPM changes.
6. **NoAI cargo.** Immobilized mobs skip goal/pathfinding work, a major TPS win versus free-roaming farm mobs.
7. **Lifetime via deadlines.** Store a despawn deadline (game time) per mob and sweep in batches (every 20 ticks) instead of read-modify-write NBT every tick per mob. Paused/extended while on belts.
8. **Zero server particle packets.** Smoke/steam/sparks are client-side, driven by the synced `is_cursed` attachment and block state.
9. **Direct loot/XP routing** into silos (§5.4) instead of spawning item entities and orbs; low-frequency stray vacuum only.
10. **Render path.** Mixin/tint with no per-renderer mutable state (MixinExtras `@WrapOperation`/`@Local` or equivalent), `hasData`/null-returning lookups instead of `Optional` allocation each frame. The legacy mixin also clobbered the invisible-entity translucency color; preserve the original alpha. [VERIFY `LivingEntityRenderer.render` call and `color` argument in 1.21.1]
11. **Kinetic cost.** Follow Create's own pattern for consumers (update on speed change, not per tick); the Grinder only ticks hit logic while powered and while a mob is in its volume.

---

## 9. Legacy defect disposition

| Legacy | Disposition |
|---|---|
| D1 daylight burn never works | Default off; optional real implementation |
| D2 overwrites block above with fire | Removed; never replace non-replaceable blocks |
| D3 burn converts `pos` not target | Fixed in any retained burn logic |
| D4 finalize before setPos | Fixed (finalize after positioning) |
| D5 dead drop-weight config | Wired through a configurable GLM/event |
| D6 cursed after join | Curse applied before `addFreshEntity` |
| D7 local cap counts all monsters | Counts cursed mobs only (configurable) |
| D8 misc (creative consume, shovel tag, mixin alpha, protection checks, dead code) | Fixed as in §3.1–3.2 and §8.10 |

---

## 10. Edge cases to design for

- **Sunburn / fire:** zombies/skeletons ignite in daylight on surface lines (§4.2).
- **Drowned / water:** Cursed Earth spawn requires dry space; chutes/belts under water are unsupported v1.
- **Creepers/Endermen/Witches:** NoAI prevents explosions, teleports and potion throwing, but check that damage-triggered AI wake-ups don't re-enable behavior. Use `setNoAi` and re-assert.
- **Slimes/magma cubes:** size splitting on death spawns smaller slimes at the Grinder; their drops go through the same routing. Consider blacklisting by default.
- **Wide mobs on chutes:** rejected by width rule.
- **Skeleton/spider jockeys, chicken jockeys:** skipped by using plain `addFreshEntity` and positioning before finalize.
- **Chunk unload:** mobs unload with the chunk; roster rebuilds on `EntityJoinLevelEvent`; belt-network caches rebuild on chunk load.
- **Overstress/unpower:** everything degrades safely: belts stop, grinder stops, engine stops; mobs remain immobilized and bounded by caps.
- **Dimensions:** spawns use that dimension's biome pools. Nether/End specifics (fortress mobs via structure overrides, Endermen) work through `getMobsAt`.
- **Multiplayer protection:** placement events for Drop of Evil; belts/machines should respect standard claim checks.
- **Entity cramming:** dense lines hit vanilla entity cramming; either set `maxEntityCramming` expectations in docs or exempt cursed belt cargo from cramming damage via damage event. [DEFAULT: exempt]

---

## 11. Suggested module layout

```
cursedfoundry/
  CursedFoundryMod.java
  registry/ (blocks, items, block entities, attachments, creative tab, damage types)
  block/earth/CursedEarthBlock.java          // thin block, delegates to services
  block/belt/CogtreadBeltBlock.java          // no BE or non-ticking BE
  block/belt/BeltNetworkManager.java         // per-level topology + speed cache
  block/chute/MobChuteBlock.java
  block/drive/BeltDriveUnitBlock(+Entity).java       // Create kinetic consumer
  block/grinder/GrinderHeadBlock(+Entity).java       // Create kinetic consumer
  block/engine/SummoningEngineBlock(+Entity).java    // Create kinetic consumer
  block/silo/DeathSilo*.java                 // multiblock + inventory
  item/DropOfEvilItem.java
  curse/CurseService.java                    // attachment, modifiers, roster, lifetime
  spawn/SpawnService.java                    // §4.1 pipeline
  loot/DropRouting.java                      // §5.4
  client/ (tint mixin, particles, renderers)
  config/Config.java
data/: tags, loot tables, recipes, damage_type, GLM
```

**Suggested build order**
1. Project skeleton with Create dependency (`neoforge.mods.toml`: `create` as required) and a dev run.
2. Port Drop of Evil + Cursed Earth with fixes; unit-test the spawn pipeline on bare earth.
3. Cogtread Belt (static push, no power) → verify mobs spawn on belts above Cursed Earth and are carried.
4. NoAI cargo + Mob Chute.
5. Belt Drive Unit and network speed from RPM.
6. Grinder Head + fake-player damage + drops.
7. Death Silo multiblock + routing.
8. Summoning Engine.
9. Art/audio pass, config, recipes/progression.
10. Performance pass against §8 (use a profiler with a 200-mob loaded line).

---

## 12. Test plan

1. Belt on Cursed Earth in darkness: mobs spawn on the belt; same rate as without the belt (±noise); lighting does not change with the belt present.
2. Mob stays immobile; carried to the end at the expected speed; direction changes with wrench.
3. Belt → chute (up/down) → belt transfers for a zombie, skeleton, creeper; spider rejected by chute.
4. Grinder at 16/64/256 RPM: dps scales; unpowered does nothing; overstress stops.
5. Kill credit: XP orbs and player-only drops occur; loot lands in the silo without entities; overflow behaves.
6. Silo: forms only as 3×3×9; XP orbs → nuggets with remainder banking; funnel/hopper extraction works.
7. Engine: boost scales with RPM; stays within caps; no TPS regression with 50 patches.
8. Persistence: save/load with mobs on belts, partial silo contents, partially charged XP remainder.
9. Compatibility: Create wrench actions, protection mod placement events.
10. Performance: 200 cursed mobs on a belt, 5 engines, 2000 Cursed Earth blocks; server MSPT comparable to or better than legacy at the same mob count.

---

## 13. Open items and assumptions to confirm [DEFAULT]

1. **Belt power model:** a "Belt Drive Unit" powers a belt/chute network (since carpet belts can't take shafts). If you instead want fixed-speed unpowered belts, drop §3.4.
2. **"Cursed Earth uses stress"** is implemented via the Summoning Engine. Confirm that Cursed Earth itself should not be kinetic.
3. **Daylight burning default off** (de-facto legacy behavior) vs. a real working burn.
4. **Cursed lifetime paused on belts** and sun-immunity for belt cargo.
5. **Kill credit via fake player** with looting 0, and whether non-player drops (e.g. no XP) are acceptable instead.
6. **Death Silo capacity** (slots per block) and the direct-route radius (6) and whether stray vacuum is needed.
7. **Mob Chute width rule** (reject wide mobs) and whether Mob Filters should ship in v1.
8. **Recipes:** exact ingredients per machine; where Drop of Evil is required (suggested: Summoning Engine, optionally Grinder Head).
9. **Mod name/id** (`cursedfoundry` is a placeholder); whether old `cursedevil` ids should migrate.
10. **Create version** and exact API names: need Create source for 1.21.1 NeoForge supplied to the coding context.
11. **Spawn validity approach** for Cursed Earth (`isValidSpawn` true vs custom validator).
12. **Slime/magma cube and other awkward mobs:** default blacklist or allow.
