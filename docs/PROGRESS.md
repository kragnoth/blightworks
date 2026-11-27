# PROGRESS / HANDOFF

**Read first in a new session:** this file, then `docs/design/blightworks-design.md` (§13 build order, §4-5 specs).
Legacy mechanics reference: `docs/design/cursed-evil-behavior-spec.md`. `cursed-foundry-mod-design.md` is superseded.
Working rule: each stage is small, ends with a zip, and stops to ask permission before the next one.
Bump `mod_version` in `gradle.properties` on any major change.

## Current: Stage 3c DONE (v0.4.1), not yet built by the user
Stage 3a (v0.3.0) was confirmed spawning by the user. 3b (v0.4.0) and the 3c patch were checked by hand against the decompiled sources.
**First action next session: ask for the `./gradlew build` result of v0.4.1, fix any error, then Stage 4.**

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
- Create is NOT a dependency yet (commented placeholders in `build.gradle` / `neoforge.mods.toml`).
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
- Create is NOT a dependency yet; `build.gradle` and `neoforge.mods.toml` have commented placeholders.
- Quick in-game test: `/setblock ~ ~ ~ blightworks:grave_loam`, or use Witherbile on dirt in a dark cave; the patch should cascade out roughly 8-15 blocks and stop.

## Roadmap (each = one small zip + permission check)
1. [done] Skeleton, Witherbile, Grave Loam, config, docs.
2. [done] Grave Loam behavior: dirt tag, dark-gated slow spread, burst cascade, decay reach.
3a. [done] Spawn pipeline on bare loam: SPAWNER type, toggle, blacklist, temporary cap.
3b. [done] Blighted attachment, buffs, 600-tick lifetime, loose-mob roster and caps.
4. Add Create dependency (maven.createmod.net, Create 6.0.11, Flywheel 1.0.7, Ponder 1.0.92, Registrate); verify compile only.
5. Cogtread Belt, fixed test speed, entity carrying; then cargo state (NoAI, uncounted, sunburn immunity).
6. Kinetic belt (drive stub, RPM speed, scrolling tread).
7. Grinder Head + fake-player kill credit.
8. Death Silo. 9. Summoning Engine. 10. Art/audio/recipes. 11. Performance pass.
