# PROGRESS / HANDOFF

**Read first in a new session:** this file, then `docs/design/blightworks-design.md` (§13 build order, §4-5 specs).
Legacy mechanics reference: `docs/design/cursed-evil-behavior-spec.md`. `cursed-foundry-mod-design.md` is superseded.
Working rule: each stage is small, ends with a zip, and stops to ask permission before the next one.
Bump `mod_version` in `gradle.properties` on any major change.

## Current: Stage 2 DONE (v0.2.0), not yet built by the user
Stage 1 (v0.1.x) was confirmed compiling by the user. Stage 2 APIs were checked by hand against the decompiled sources
(BlockPos.randomInCube/betweenClosed, BlockState.getLightBlock, LevelReader.getMaxLocalRawBrightness, LevelAccessor.scheduleTick).
**First action next session: ask the user for `./gradlew build` result of v0.2.0, fix any error, then Stage 3.**

### Stage 2 behavior (block/GraveLoamBlock)
- `randomTick` (slow): skip if decay 15 -> `soil.spreadEnabled` -> dark gate `getMaxLocalRawBrightness(above) <= soil.lightGate` (default 4)
  -> 4 random samples in the 5x5x5 cube -> `trySpread`. Returns after the first conversion (Stage 3 will spawn only when nothing spread).
- `tick` (scheduled burst): skip if decay 15; tries all 45 cells (x+-1, y-2..+2, z+-1), ignores light; each conversion schedules its own burst in 2..10 ticks.
- `trySpread`: target loaded, not already loam, in `#blightworks:grave_loam_replaceable`, block above has `getLightBlock <= 2`
  (so belts must be lightBlock 0), decay = min decay of loam in the 3x3x3 cube + 1 or 2, rejected above 15.
- Witherbile now calls `placeAndBurst` (decay 0 + burst tick at +1). It does not re-use on existing loam (legacy allowed it; deliberately dropped).
- Grave Loam added to `#minecraft:dirt` (data/minecraft/tags/block/dirt.json). No daylight burn (removed by design).
- Deliberate deviation: decay-15 blocks skip ticking (they can only seed targets that also touch a lower-decay loam block, which spreads on its own).
- New config: `soil.spreadEnabled` (true), `soil.lightGate` (4).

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
3. Spawn pipeline on bare loam (design 5.1): SPAWNER type, toggle config, blacklist tag, loose-mob cap, blighted attachment + 600-tick lifetime.
4. Add Create dependency (maven.createmod.net, Create 6.0.11, Flywheel 1.0.7, Ponder 1.0.92, Registrate); verify compile only.
5. Cogtread Belt, fixed test speed, entity carrying; then cargo state (NoAI, uncounted, sunburn immunity).
6. Kinetic belt (drive stub, RPM speed, scrolling tread).
7. Grinder Head + fake-player kill credit.
8. Death Silo. 9. Summoning Engine. 10. Art/audio/recipes. 11. Performance pass.
