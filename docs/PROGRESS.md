# PROGRESS / HANDOFF

**Read first in a new session:** this file, then `docs/design/blightworks-design.md` (§13 build order, §4-5 specs).
Legacy mechanics reference: `docs/design/cursed-evil-behavior-spec.md`. `cursed-foundry-mod-design.md` is superseded.
Working rule: each stage is small, ends with a zip, and stops to ask permission before the next one.
Bump `mod_version` in `gradle.properties` on any major change.

## Current: v0.9.3 (6c follow-up, user request): shaft end blocks are belts too, not yet built
User confirmed v0.9.1 built and the belt works; asked that the kinetic delivery blocks (Low Shaft, Low Shaft with Gear) also carry mobs and show the belt on top plus a front/back cap depending on orientation, because mobs come to rest on them.
- `block/low/BeltCarrier` (+`BeltCarrying` interface) now holds all carrying logic (registration from entityInside/updateEntityAfterFallOn, tick-time movement, Create's movement-facing rule, double-move guard). `LowBeltBlockEntity`, `LowShaftBlockEntity`, `LowGearBlockEntity` implement `BeltCarrying` and call `carrier.tick(level, pos, getSpeed(), travelAxis)` from `tick()`; travel axis of an end block = `LowBeltBlockEntity.endTravelAxis(state)` (Low Shaft: perpendicular to its axle; Low Gear: its `axis`). Speed sign comes from the end block's own `getSpeed()`, which equals the segments' (link ratio 1).
- Models: Low Shaft / Low Gear blockstates now use `low_belt_body` (casing 0..5/16, same as segments) so the belt top at 8/16 does not z-fight with the casing; collision shapes stay 8/16. Item models still show the old 8/16 casing.
- `client/visual/BeltTopInstances`: Create's top run via `ScrollInstance` on the end blocks. Per side along the travel axis with no `LowBeltBlock` neighbour on that axis it uses Create's `BELT_START` (rounded front cap, rotated so the cap faces that side; START with facing F has its cap on the side opposite F, derived from Create's BeltVisual); belts on both sides -> `BELT_MIDDLE`; belts on neither -> two START pieces back to back. The visuals implement `SimpleTickableVisual` and check the two neighbours every tick, rebuilding only when that changes.
- VERIFY in game: cap on the correct (outer) side; no z-fighting where the two START pieces overlap; cap overhang 1px under the block (cap spans y 4..12 minus 5/16 drop); mobs ride the end blocks in the same direction as segments and stop at the last block.

## Previous: Stage 6c DONE (v0.9.1; v0.9.0 failed to compile: SmartBlockEntity.setRemoved() is final, now overrides remove()), not yet built: the half-slab belt carries entities
**First action next session: ask for the build result of v0.9.0, the 6c test results, and the v0.8.1 spawning result.**
- No controller: every `LowBeltBlockEntity` segment moves its own passengers in `tick()` (KineticBlockEntity.tick is public, SmartBlockEntity ticker already runs it; both sides). `LowBeltBlock.entityInside` / `updateEntityAfterFallOn` only register the entity (`addPassenger`), because `move()` re-enters `entityInside`. Passengers lapse after 2 ticks without contact; new ones queue in `pending` while iterating.
- Speed = `getSpeed() / 480` blocks per tick (Create's formula). Direction = Create's `getMovementFacing` rule: axis of `facing`, sign from speed sign XOR (axis == X); the facing's own sign does not matter. Scroll visual (6b) copies Create's BeltVisual so it should match; REPORT if the tread scrolls opposite to how mobs move.
- Segment-border double move guard: static synchronized `WeakHashMap<Entity, Long>` of the last game tick an entity was moved by any segment.
- Same rules as 5a: entity must be above belt top (y >= pos.y + 0.4), within 0.75 of the centre line, nudged to the centre line unless steering, Slowness II (10 ticks) on non-player mobs as the temporary "lock" (Stage 5b replaces it with NoAI cargo), players not when sneaking/flying, items and players per config (`CogtreadBeltBlock.canTransport`).
- The old 1/16 Cogtread Belt is STILL there (fixed test speed) so nothing was deleted; remove it after the user confirms the new belt works.
- Test: power the chain, put a mob/item on a segment (or let loam spawn mobs on it): it should move at ~speed/480 blocks per tick (e.g. 64 RPM is about 0.13 blocks/tick) and reverse when the source reverses; at the end it rests on the shaft casing. Mobs on a segment border should not move twice as fast.
- Gaps: no entity-vs-entity blocking, no grinder at the end, no stress impact, cargo state (5b) still missing; belt only moves entities standing on a segment (the end shaft casings do not move them).

## Previous: v0.8.1 patch on 6b: spawning onto half-slab belts (user: belts over loam did not spawn mobs)
Causes found in code: (1) `#blightworks:spawn_space_ok` listed only the old 1/16 belt, so loam under `low_belt` / `low_shaft` / `low_gear` counted as blocked; now all four are listed (spawn Y = collision top, 8/16 for the half-slab). (2) `GraveLoamBlock.randomTick` returned at decay 15 before reaching the spawn call, so edge loam never spawned; now max-decay loam skips only spreading and still spawns (spreading disabled by config also still spawns). Dark gate unchanged: needs raw light at the block above the loam <= `soil.lightGate` (4), i.e. night or covered; belts report light 0 so they do not block the gate.
Test: stand near loam with belts on it at night (or under a roof); mobs should appear on the belt top, up to `soil.maxLooseMobs` (10) within 8 blocks. If still nothing: tell me the time of day, whether the loam is under open sky, and its decay (F3 look-at). Mobs are still loose (keep AI) until Stage 5b/6c make them cargo.

## Previous: Stage 6b DONE (v0.8.0), not yet built
Half-slab belt segments plus a two-click connector between low shaft ends. Segments are kinetic and show Create's scrolling top belt; they do NOT carry entities yet (6c). **First action next session: ask for the build result of v0.8.0 and the 6b test results; 6a (v0.7.1) built and its blocks render correctly.**

### Stage 6b behavior
- `block/low/LowBeltBlock` (+`LowBeltBlockEntity extends KineticBlockEntity`): `facing` = travel direction, 8/16 tall shape (1..15 wide), model = andesite casing body 0..5/16 (`low_belt_body.json`, reuses `create:block/andesite_casing`). Pulley axis (IRotate) = facing.getClockWise().getAxis(). Drops/clones the connector item. No stress impact yet.
- Rotation chain: end shaft - segments - end shaft. `LowBeltBlockEntity.link(from, to, diff)` returns 1 for horizontal neighbours along the travel axis when at least one is a belt and both accept that axis (belt: its facing axis; Low Shaft: axis perpendicular to its shaft axis; Low Gear: its `axis`). `propagateRotationTo` of belt, Low Shaft and Low Gear BEs all call it (Create's propagator evaluates both directions).
- `client/visual/LowBeltVisual`: Flywheel `ScrollInstance` on `AllPartialModels.BELT_MIDDLE` (top run only) with `AllSpriteShifts.BELT`, lowered 5/16 so the top is at 8/16; orientation/scroll sign copied from Create's `BeltVisual` horizontal case. No bottom run (casing cheat).
- `item/LowBeltConnectorItem` (`low_belt_connector`, texture `create:item/belt_connector`): use on a Low Shaft/Gear, then on a second one on the same horizontal line along the travel axis (2..32 apart, blocks between replaceable). Fills the gap with segments facing first -> second; consumes 1 item (not in creative). Sneak-use clears the first click (stored in CUSTOM_DATA). Messages via lang keys `message.blightworks.connector_*`.

### Stage 6b test checklist
1. Build succeeds (`ScrollInstance` is `content.processing.burner.ScrollInstance`; `AllSpriteShifts`, `BeltVisual` constants).
2. Two Low Shafts (axles parallel) 4-5 blocks apart on a line across the belt direction, powered one; connector item: click one, then the other; segments appear, top belt scrolls when powered. Low Gear (vertical shaft below) as the drive end should power the chain.
3. Report: scroll direction vs expectation, any gap/overlap at the shaft casing (belt top 8/16 vs casing 8/16), whether the chain gets power from only one end.
4. Break a middle segment: both halves should keep spinning from their own end only if powered.

### Stage 6b known gaps / VERIFY
- Direction: the belt's visual direction depends on the source sign (gear flips it); 6c will define travel direction from speed sign.
- No entity movement, no stress impact, no wrench, no non-Flywheel fallback, belt has no start/end roller art (ends are the shaft casings), item uses Create's connector icon.
- VERIFY the rotation-link works when only one end is powered and that the 2 ends with opposite signs report a conflict (Create overstress/rotation block) instead of crashing.

## Previous: Stage 6a (v0.7.1), built; v0.7.0 showed missing-texture cubes because the blockstates used `horizontal_axis=` (the real property name is `axis`); fixed in 0.7.1. Re-test the checklist.
Two casing-clad kinetic blocks on Create 6.0.10, drawn with Create's own models via Flywheel. No belt yet (6b). **First action next session: ask for the `./gradlew build` result of v0.7.0 and the 6a test results (list below); also the v0.6.0 (5a) in-game result is known: it compiled and the belt worked.**

### Stage 6a behavior
- User decisions: half-slab belt, two new shaft types (plain + with gear), build the vertical-feed ("bevel from below") drive end, casing built in so no second belt is visible, keep the 1/16 Cogtread Belt as a test fixture until the new belt works.
- `block/low/LowShaftBlock` (+`LowShaftBlockEntity extends SimpleKineticBlockEntity`): `axis` (blockstate key; Create's HORIZONTAL_AXIS) = shaft axis; extends Create's `HorizontalAxisKineticBlock`; 8/16 tall, inset 2px at both axle ends. Behaves like a Create shaft (connects on its two axis faces).
- `block/low/LowGearBlock` (+`LowGearBlockEntity extends GearboxBlockEntity`): `axis` = belt TRAVEL axis (placer's facing axis), same meaning as the Gearbox axis. Shaft faces = every face whose axis is not the travel axis, EXCEPT UP, so for travel x: N and S axle stubs plus DOWN (a normal vertical Create shaft/cog under it feeds it). Extends Gearbox BE so Create's `RotationPropagator` applies gearbox direction rules.
- `client/visual/LowShaftVisual`, `LowGearVisual`: Flywheel `RotatingInstance` using `AllPartialModels.SHAFT` / `SHAFT_HALF`, nudged down 4/16 (axle at y=4/16). `LowGearVisual` copies `GearboxVisual` per-face speed rules. Registered in `client/ClientSetup` via `SimpleBlockEntityVisualizer` from `Blightworks` only when `FMLEnvironment.dist == CLIENT` (no annotation subscriber, avoids bus-default ambiguity).
- Casing model `models/block/low_casing.json` uses `create:block/andesite_casing` (resource packs retexture it); the blockstates rotate it. Items reuse the block model (so they show the casing without the axle).
- Assets: lang, 2 blockstates, 1 model + 2 item models, 2 loot tables, pickaxe tag. Registered in ModBlocks/ModBlockEntities/ModItems/creative tab.

### Stage 6a test checklist
1. Build succeeds (Flywheel/Create classes: `RotatingInstance`, `AllInstanceTypes.ROTATING`, `KineticBlockEntityVisual`, `GearboxBlockEntity`, `SimpleKineticBlockEntity`).
2. Place a Low Shaft between two Create shafts / on a motor line; it spins, the axle shows 2px out of each end at the lower height, and the line carries stress.
3. Place a Low Gear (face the travel direction), a vertical Create shaft under it, power the shaft: the two side stubs spin; a Low Shaft on a stub continues the rotation. Opposite stubs may turn in opposite visual directions (Gearbox rule); report if the belt direction will matter.
4. Sneak-wrench/break works; checking the Flywheel off (fallback) case: the axle will NOT render (no BlockEntityRenderer yet).

### Stage 6a known gaps / VERIFY
- No non-Flywheel fallback renderer; VERIFY the lowered rotation center (nudge) looks right, and that `SHAFT_HALF` orientation matches the Gearbox.
- Item icons show only the casing. Casing texture is Create's andesite casing everywhere (no visible drive-end gear, by the "cheat").
- Overhang case (drive end with no block below to hold a vertical shaft) not handled; Create cog interface fallback deferred.
- `CreateProbe` can be deleted now (first real Create code is in).
- Stress: neither block has an impact registered (like Create's shaft).

### Next
6b: half-slab belt segments from Create's belt partial models (0.8 vertical squash or the built-in casing cheat) + two-click connector item between two low shafts; 6c: belt takes over carrying at RPM/480, delete the 1/16 belt; 6d: polish, then 5b.

## Previous: Stage 5a (v0.6.0): compiled, belt worked (user), had no power input
(old status:)
Cogtread Belt carries entities at a fixed test speed. **First action next session: ask for the `./gradlew build` result of v0.6.0 and what the in-game test showed (list below), fix any error, then Stage 5b.**

### Stage 5a behavior
- Files: `block/belt/CogtreadBeltBlock`, `block/belt/CogtreadBeltBlockEntity`, `registry/ModBlockEntities`; edits to `ModBlocks`, `ModItems`, `ModCreativeTabs`, `Blightworks`, `BlightConfig`; assets (blockstate, 2 models, 2 placeholder textures, lang), loot table, tags (`spawn_space_ok`, `mineable/pickaxe`).
- Block: 1/16-tall carpet (shape == collision), `facing` (placer's horizontal direction), `drive` (true on the first segment of a same-facing line; recomputed in `getStateForPlacement` and `updateShape` when the block behind changes). `propagatesSkylightDown` true so light and loam spread see through it. Needs a non-empty block below (carpet rule). Drops itself, pickaxe-mineable.
- Controller pattern copied from Create's `BeltBlock` / `BeltBlockEntity` / `BeltMovementHandler`: `entityInside` and `updateEntityAfterFallOn` find the controller (walk back to the `drive=true` segment, limit `belt.maxLength` 64) and register the entity; the controller's `tick()` (every segment ticks, non-controllers return at once) moves each passenger with `entity.move(MoverType.SELF, v)`, sets on-ground, centers it on the belt line (skips entities steering themselves), and gives non-player mobs Slowness II for 10 ticks (Create's "lock in place"). Passengers drop out after 2 ticks without contact. `move()` can re-enter `addPassenger`, so new entities go to a `pending` map while iterating.
- Rides: living entities, items (`belt.pushItems`), players when not sneaking or flying (`belt.pushPlayers`).
- Speed: `belt.testSpeed` blocks per tick (default 0.1 = 2 blocks/s; negative reverses). Stage 6 replaces it with RPM / 480 like Create.
- `#blightworks:spawn_space_ok` now lists the belt, so Grave Loam under a belt spawns loose blighted mobs onto it (they keep their AI until Stage 5b makes them cargo).

### Stage 5a test checklist
1. `/give` belts, place a line (they face where you look); walk onto it: you drift along `facing` at ~2 blocks/s; sneaking stops it. Drop an item and a spawn-egg zombie on it: both move.
2. Break a middle segment: the segment after the gap gets the brass lip (`drive=true`) and becomes its own line. Place a belt behind a line start: the lip moves to the new first segment.
3. Set `belt.testSpeed` to -0.1 (config reload or restart): direction reverses.
4. Grave Loam under belts in the dark: mobs should spawn on the belts and be carried.

### Stage 5a known gaps / VERIFY
- No entity-vs-entity blocking (Create holds entities back behind others at low speed): mobs bunch up at the end. Planned for 5b.
- No wrench rotation (Create `IWrenchable`) and no power: both Stage 6. Rotate by re-placing.
- After editing a line, an entity can be moved by two controllers for up to ~2 ticks (Create avoids this with a belt-below check; not copied yet).
- VERIFY `entityInside` fires reliably for the 1/16 shape (Create's belt is 13/16 tall) and for NoAI mobs; VERIFY client-side movement of non-player mobs does not jitter (Create does the same).
- Textures are generated placeholders (gunmetal tread, brass lip on the drive segment); no scrolling yet (Stage 6).

## Previous: Stage 4 (v0.5.0), built and verified by the user (BUILD SUCCESSFUL, probe line logged)
Create 6.0.10 added as a required dependency; no gameplay change. Verified: `Blightworks: Create classes resolved: KineticBlock, KineticBlockEntity, BeltBlock, stress registry SingleImpl, damage types create:mechanical_saw / create:mechanical_drill / create:crush`.

### Stage 4 details
- Target is the **Create 6.0.10 branch** (user-supplied source). Pins from its `gradle.properties`: Flywheel 1.0.6, Ponder 1.0.82, Registrate `MC1.21-1.3.0+67`, NeoForge 21.1.219, vanillin 1.1.3-41 (not needed).
- `build.gradle`: Create comes from a local jar (`libs/create-1.21.1-6.0.10.jar`, copied from the game's mods folder; ignored by git) so no Maven build-number suffix is guessed. Flywheel API, Registrate and Ponder are `compileOnly` from `maven.createmod.net`, `maven.ithundxr.dev/snapshots` and the Fuzss resources repo, exactly as Create's own build does. The build throws a clear error if the jar is missing.
- `neoforge.mods.toml`: `create` required, `[6.0.10,)`, ordering AFTER, side BOTH.
- `compat/CreateProbe` references `KineticBlock`, `KineticBlockEntity`, `BeltBlock`, `BlockStressValues.IMPACTS` and `AllDamageTypes.SAW/DRILL/CRUSH`; `Blightworks` logs its result in a try/catch. Delete after Stage 6 (first real Create code).
- If the dev Maven repos are unreachable or a coordinate fails, paste the Gradle error; the local-jar approach for Create is the part least likely to fail.
- Create damage type ids (checked in source): `create:mechanical_saw`, `create:mechanical_drill`, `create:crush`; the keys live in `com.simibubi.create.AllDamageTypes` (root package, not `foundation`).
- 6.0.10 vs 6.0.11: diffed the files this mod relies on (belt, kinetic base, stress API, damage types, saw/drill/crusher). Only four files differ: `KineticBlockEntity` (a small return-value fix in a tooltip helper), `SawBlockEntity`, and the belt item handlers `BeltFunnelInteractionHandler` / `ItemHandlerBeltSegment`. Entity movement (`BeltMovementHandler`, `BeltBlock`), the stress API and damage types are identical; nothing this mod uses changed.

### Log review (latest.log from the v0.4.1 test)
- `blightworks-0.4.1.jar` loaded cleanly next to Create 6.0.10, Flywheel 1.0.6, Ponder 1.0.82 on NeoForge 21.1.264; no Blightworks warnings or errors; clean shutdown after about 3 minutes in a New World.
- The log does not show spawn or cap behavior, so 3b/3c gameplay (lifetime, caps, persistence) is still unobserved.

## Previous: Stage 3c (v0.4.1), built and loaded in game
Stage 3a (v0.3.0) was confirmed spawning by the user. 3b (v0.4.0) and the 3c patch were checked by hand against the decompiled sources; v0.4.1 then built and loaded (see log review above).

### Stage 2 behavior (block/GraveLoamBlock)
- `randomTick` (slow): skip if decay 15 -> `soil.spreadEnabled` -> dark gate `getMaxLocalRawBrightness(above) <= soil.lightGate` (default 4)
  -> 4 random samples in the 5x5x5 cube -> `trySpread`; if nothing spread, calls `SpawnService.tryLoamSpawn` (3a).
- `tick` (scheduled burst): skip if decay 15; all 45 cells (x+-1, y-2..+2, z+-1), ignores light; each conversion schedules its own burst in 2..10 ticks.
- `trySpread`: loaded, not loam, in `#blightworks:grave_loam_replaceable`, block above `getLightBlock <= 2` (belts must be lightBlock 0),
  decay = min decay of loam in the 3x3x3 cube + 1..2, rejected above 15. Witherbile calls `placeAndBurst`. Loam is in `#minecraft:dirt`. No daylight burn.
- Deliberate deviations: decay-15 blocks skip ticking; Witherbile does not work on existing loam.

### Stage 3a behavior (spawn/SpawnService)
Order, cheapest first: `soil.spawningEnabled` + not Peaceful -> two free blocks above loam (no collision shape, no fluid)
-> caps (see 3b) -> pick type from the biome MONSTER pool
(`ChunkGenerator.getMobsAt` + `EventHooks.getPotentialSpawns`, up to 3 tries, skipping `#blightworks:grave_loam_blacklist`)
-> `create`, `moveTo` (centered, random yaw) -> fire `MobSpawnEvent.PositionCheck` (SPAWNER; FAIL aborts; vanilla floor rules NOT applied)
-> `noCollision` + `checkSpawnObstruction` -> `EventHooks.finalizeMobSpawn(SPAWNER)` AFTER positioning -> `addFreshEntity`.
- New config: `soil.spawningEnabled` (true), `soil.maxLooseMobs` (10), `soil.localRadius` (8.0), plus Stage 2's `spreadEnabled`, `lightGate`.

### Stage 3b behavior (blight/, registry/ModAttachments)
- Attachment `blightworks:blighted` = `BlightData(cargo, deadline)`, serialized, NOT synced yet. Presence == blighted. Always `hasData` before `getData` (getData would create the default).
- `SpawnService` calls `BlightService.markLoose` after finalize and before `addFreshEntity` (deadline = gameTime + `blight.looseLifetimeTicks`, 600).
- `EntityJoinLevelEvent`: re-applies transient attribute bonuses (attack damage / movement speed, ADD_MULTIPLIED_BASE, `blight.bonusStrength` 1.5 / `bonusSpeed` 0.2,
  `blight.bonusEnabled`) and adds loose mobs to a per-dimension roster. `EntityLeaveLevelEvent` removes them (death, discard, chunk unload).
- `LevelTickEvent.Post`: every 20 ticks, discards expired loose mobs silently (no drops). Roster cleared on `ServerStoppedEvent`.
- Caps (loose only, cargo exempt): `soil.maxTotalLooseMobs` (1000 per dimension, O(1), a safety valve shared by all farms) and `soil.maxLooseMobs` (10 within `soil.localRadius` 8 x +-4 y, linear scan of the roster).
  Deviation from design: flat per-dimension set, not chunk buckets.
- `#blightworks:spawn_space_ok` (empty for now): blocks that count as free spawn space despite a collision shape (belts later). Spawn Y is raised by that block's collision top.
- Cargo state exists in `BlightData` but nothing produces it until the belt stages.

### Stage 3c: server review patch (v0.4.1)
Server goal: many independent farms must be possible. Decisions from the user are in brackets.
- Loose mobs call `setPersistenceRequired()`. REASON: vanilla `NaturalSpawner.createState` counts every non-persistent mob against the monster cap regardless of spawn type,
  so the design note "spawner-type spawns don't affect natural caps" was wrong. Persistent mobs are skipped by the cap and far-away despawn; our 30 s deadline still removes them.
- `soil.maxTotalLooseMobs` default 200 -> 1000 so one big farm cannot starve the others; the per-area cap (`maxLooseMobs` 10 / radius 8) is the real limit.
- [user] Claims: `soil.respectProtection` (true) posts `BlockEvent.EntityPlaceEvent` with a null entity before each spread conversion; a claim mod that cancels it stops the spread.
  UNVERIFIED which claim mods cancel null-entity place events; if one NPEs, set the option false. Cost: one event post per conversion.
- [user] `soil.dimensionBlacklist` (list of dimension ids, EMPTY by default): loam does no spread and no spawning there (Witherbile can still convert blocks).
  Checked in `randomTick`, burst `tick` and `SpawnService`; empty list costs one `isEmpty()`.
- [user] Chunk loaders are fine for keeping farms running: loam works wherever its chunk gets block random ticks, no player needed. (Depends on the loader giving ticking chunks.)
- [user] Jockeys are intentionally left alone.
- Witherbile gate note: any Wither Skeleton death rolls the drop, and Silk Touch loam placed by hand is a fresh decay-0 seed, so one Witherbile bootstraps every farm on a server.

### Known gaps / VERIFY
- FinalizeSpawnEvent cancel is not detected: `EventHooks.finalizeMobSpawn` returns null on cancel but also on some normal paths, and the javadoc claims a coremod blocks it. VERIFY with a spawn-control mod (design 12).
- Jockeys (baby zombie chicken, spider skeleton) are left as vanilla by the user's choice.
- Client tint/smoke for blighted mobs not built (needs the attachment synced); art pass.
- Loose mobs unloaded with a chunk keep their deadline in game time (it ticks while unloaded).
- Grave Loam texture is a generated placeholder; Witherbile is a hand-drawn blackened, oozing heart.
- Test: use Witherbile on dirt in a dark cave; zombies/skeletons/spiders etc. should appear on the loam in the dark, stop around 10 nearby, and never slimes/magma cubes/endermen.

### Files
- `Blightworks.java` entry; registers blocks/items/tab/config, hooks `WitherbileDrops` on the game bus.
- `registry/` ModBlocks, ModItems, ModCreativeTabs, ModTags.
- `block/GraveLoamBlock` (spread logic), `item/WitherbileItem`, `event/WitherbileDrops`, `config/BlightConfig` (SERVER).
- Data: loot table, tags (block + entity_type + minecraft dirt/shovel). Assets: blockstate, models, lang, PNGs.

### Known gaps / notes
- Grave Loam texture is a generated placeholder. Witherbile is a hand-drawn blackened, oozing heart (16x16).
- No particles on Witherbile use yet (design 4.1), no client `animateTick` smoke on loam yet.
- Spawning is NOT implemented (Stage 3). `grave_loam_blacklist` tag exists but is unused.
- Quick in-game test: `/setblock ~ ~ ~ blightworks:grave_loam`, or use Witherbile on dirt in a dark cave; the patch should cascade out roughly 8-15 blocks and stop.

## Roadmap (each = one small zip + permission check)
1. [done] Skeleton, Witherbile, Grave Loam, config, docs.
2. [done] Grave Loam behavior: dirt tag, dark-gated slow spread, burst cascade, decay reach.
3a. [done] Spawn pipeline on bare loam: SPAWNER type, toggle, blacklist, temporary cap.
3b. [done] Blighted attachment, buffs, 600-tick lifetime, loose-mob roster and caps.
4. [done] Add Create 6.0.10 dependency (local jar + Flywheel 1.0.6 / Ponder 1.0.82 / Registrate); verify compile only.
5a. [done, built] Cogtread Belt, fixed test speed, entity carrying.
5b. Cargo state (NoAI, uncounted, sunburn immunity), spawn onto belts as cargo, entity blocking.
6a. [done, unbuilt] Low Shaft + Low Shaft with Gear. 6b [done, unbuilt] half-slab belt + connector. 6c [done, unbuilt] RPM carrying. 6d polish.
7. Grinder Head + fake-player kill credit.
8. Death Silo. 9. Summoning Engine. 10. Art/audio/recipes. 11. Performance pass.
