# PROGRESS / HANDOFF

**Read first in a new session:** this file, then `docs/design/blightworks-design.md` (§13 build order, §4-5 specs).
Legacy mechanics reference: `docs/design/cursed-evil-behavior-spec.md`. `cursed-foundry-mod-design.md` is superseded.
Working rule: each stage is small, ends with a zip, and stops to ask permission before the next one.
Bump `mod_version` in `gradle.properties` on any major change.

## Current: Stage 5a DONE (v0.6.0), not yet built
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
4. [done, unbuilt] Add Create 6.0.10 dependency (local jar + Flywheel 1.0.6 / Ponder 1.0.82 / Registrate); verify compile only.
5a. [done, unbuilt] Cogtread Belt, fixed test speed, entity carrying.
5b. Cargo state (NoAI, uncounted, sunburn immunity), spawn onto belts as cargo, entity blocking.
6. Kinetic belt (drive stub, RPM speed, scrolling tread).
7. Grinder Head + fake-player kill credit.
8. Death Silo. 9. Summoning Engine. 10. Art/audio/recipes. 11. Performance pass.
