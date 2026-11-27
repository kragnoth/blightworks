# Cursed Evil Mod: Clean-Room Behavioral Specification

**Purpose.** This document describes what the "cursed-evil-mod" does, derived only from its source code, data files and build files. It is meant to be loaded into a fresh context that also has the NeoForge 1.21.1 and decompiled Minecraft 1.21.1 sources, so a new, more optimized mod can be written to the same behavior.

**Method.** Every Java file, JSON/TOML resource, texture and Gradle file of the mod was read. The mod's README was deliberately not read. Every vanilla/NeoForge call the mod depends on was then checked against the decompiled 1.21.1 and NeoForge 21.1.x sources. Nothing was run in-game.

**Confidence tags used throughout**

| Tag | Meaning |
|---|---|
| **[V]** | Verified by reading the vanilla/NeoForge 1.21.1 source in this session |
| **[S]** | Static inference, not run in-game; verify empirically (see §11) |
| **[C]** | Stated directly by the mod's own code/data with nothing to infer |

**Note on source layout.** In the provided decompiled tree, Minecraft classes live under `net/sourcecode/...` but declare `package net.minecraft...`. Use the `net.minecraft` names.

---

## 1. Identity and build environment [C]

| Item | Value |
|---|---|
| Mod id | `cursedevil` |
| Display name | "Cursed Earth & Drop of Evil" |
| Java package | `dev.extracted.cursedevil` |
| Version | 1.0.0, license MIT |
| Minecraft | 1.21.1 (range `[1.21.1,1.22)`) |
| NeoForge | 21.1.233 (range `[21.1.0,)`), loader `javafml` `[4,)` |
| Java | 21 |
| Gradle plugin | `net.neoforged.moddev` 2.0.78 |
| Mappings | Mojang official + Parchment `2024.11.17` (for 1.21.1) |
| Dependencies | None besides NeoForge and Minecraft |
| Sides | Both required; one mixin is client-only |
| Mixin config | `cursedevil.mixins.json`, `compatibilityLevel JAVA_21`, `defaultRequire: 1` (a failed injection crashes at load) |
| Source comments say | A standalone extraction of the "Drop of Evil" item and "Cursed Earth" block from another mod, with adaptations |

---

## 2. Black-box summary of the feature

1. **Wither Skeletons** have a flat 10% chance on death to add one **Drop of Evil** item to their drops.
2. Right-clicking a Drop of Evil on any block in `#minecraft:dirt` (including Cursed Earth itself) converts that block into **Cursed Earth** and starts a fast cascading spread.
3. **Cursed Earth** is a random-ticking block that:
   - slowly spreads onto adjacent dirt-tagged blocks, with a spread budget carried in a `decay` block property (0–15);
   - only acts in darkness (light above ≤ 4);
   - spawns one biome-appropriate monster at a time, capped locally and per dimension;
   - is meant to burn away in daylight and by fire (see §7: the daylight-burn half does not appear to work).
4. Monsters it spawns are **"cursed"**: they have 2.5× attack damage and 1.2× move speed (at default config), render dark gray on the client, emit smoke particles, and **vanish after 600 level ticks (30 s)**.

---

## 3. File inventory and roles [C]

```
build.gradle / gradle.properties / settings.gradle     build wiring (moddev, versions above)
src/main/java/dev/extracted/cursedevil/
  CursedEvilMod.java                 @Mod entry: registers registries, config, event handler class
  Config.java                        ModConfigSpec (SERVER type)
  registry/ModRegistry.java          block, 2 items, creative tab, attachment type
  block/CursedEarthBlock.java        ALL block logic (ticking, spread, spawn, fire)
  block/ModTags.java                 2 TagKeys
  item/DropOfEvilItem.java           useOn conversion
  handler/CurseHandler.java          cursed-mob state, roster, per-tick upkeep, 2 NeoForge event subscribers
  mixin/LivingEntityRendererMixin.java   client-side dark tint
src/main/resources/
  META-INF/neoforge.mods.toml        mod metadata (templated from gradle.properties)
  cursedevil.mixins.json
  pack.mcmeta                        pack_format 34
  assets/cursedevil/{blockstates,models,lang,textures}
  data/cursedevil/{loot_modifiers,loot_table,tags}
  data/minecraft/tags/block/dirt.json            adds Cursed Earth to #minecraft:dirt
  data/neoforge/loot_modifiers/global_loot_modifiers.json
```

---

## 4. Registered content [C]

All registrations use `DeferredRegister` on the mod event bus.

| Kind | Id | Details |
|---|---|---|
| Block | `cursedevil:cursed_earth` | `CursedEarthBlock`; props: `mapColor(DIRT)`, `strength(0.5F)`, `sound(GRAVEL)`, `isValidSpawn → false`. One blockstate property: `decay` IntegerProperty 0..15, default 0. Random-ticking: **always true**. |
| Item | `cursedevil:cursed_earth` | plain `BlockItem`, default properties |
| Item | `cursedevil:drop_of_evil` | `DropOfEvilItem`, `stacksTo(16)` |
| Creative tab | `cursedevil:main` | title key `itemGroup.cursedevil`, icon = Drop of Evil, contents: Drop of Evil, then Cursed Earth item |
| Attachment type | `cursedevil:is_cursed` | `Boolean`, default `FALSE`, serialized as `ByteTag` (nonzero = true), **synced to clients** with `ByteBufCodecs.BOOL`. `copyOnDeath` not set. |
| Config | `ModConfig.Type.SERVER` | see §6.5 |
| Event handler | `CurseHandler.class` registered on `NeoForge.EVENT_BUS` (static `@SubscribeEvent` methods) | see §5.4 |

**Save-compat identifiers to preserve if worlds must carry over:** the block id and its `decay` property, both item ids, the attachment id `cursedevil:is_cursed` (ByteTag), the attribute modifier ids `cursedevil:cursed_attack` and `cursedevil:cursed_speed`, and the persistent-data int key `CursedTicks`.

---

## 5. Detailed behavior

### 5.1 Drop of Evil item (`DropOfEvilItem.useOn`) [C][V]

```
useOn(ctx):
  if level is not ServerLevel:            // i.e. client
      return SUCCESS                      // ALWAYS, before any validity check
  pos   = ctx.clickedPos                  // the clicked block itself, not the face-adjacent block
  state = level.getBlockState(pos)
  if state in #cursedevil:cursed_earth_replaceable:
      CursedEarthBlock.placeAndSpread(level, pos)
      ctx.itemInHand.shrink(1)            // unconditional, also consumes in creative
      return SUCCESS
  return PASS
```

`placeAndSpread(level, pos)`:
1. `level.setBlockAndUpdate(pos, CURSED_EARTH.defaultBlockState())`, so decay = 0.
2. `level.scheduleTick(pos, CURSED_EARTH, 1)`, the **burst tick** that runs on the next game tick.

Observations:
- Using it on an existing Cursed Earth block is legal and resets that block's `decay` to 0 and restarts a burst, consuming the item.
- No `mayUseItemAt`/permission check, no placement/break event fired, no sound, no particle, no cooldown, no advancement. Spawn protection, adventure mode and claim mods are bypassed.
- Client always returns SUCCESS even when the server will PASS (arm swing on invalid targets).
- Nothing else in the mod consumes the item.

### 5.2 Cursed Earth block

#### 5.2.1 Ticking model [V]

- `isRandomlyTicking` = true for all states.
- Vanilla random-tick model: for each chunk section that contains randomly-ticking blocks, `randomTickSpeed` (default 3) random positions are sampled per game tick out of 4096. So each Cursed Earth block receives a random tick with probability ≈ 7.3×10⁻⁴ per tick, a mean of ~1365 ticks (~68 s) between ticks.
- Two entry points:
  - `randomTick` → daylight-burn check, then `actuallyTick(..., fastSpreading=false)`
  - `tick` (scheduled tick; only the burst system schedules these) → `actuallyTick(..., fastSpreading=true)`

#### 5.2.2 Tick pipeline (pseudo-code, exact order)

```
randomTick(state, level, pos, rand):
    if CONFIG.burnInDay
       and level.isDay()                          // = !fixedTime && skyDarken < 4        [V]
       and level.canSeeSky(pos.above())
       and level.getBlockState(pos.above()).canBeReplaced():
            level.setBlockAndUpdate(pos.above(), SOUL_FIRE)        // see defect D1
    actuallyTick(level, pos, state, rand, fast=false)

tick(...):  actuallyTick(level, pos, state, rand, fast=true)

actuallyTick(level, pos, state, rand, fast):
    if handleFire(level, pos, rand): return
    if fast:
        doFastSpread(level, pos, rand)
    else:
        if level.getMaxLocalRawBrightness(pos.above()) > 4: return    // dark gate
        if doSlowSpread(level, pos, rand): return                     // spreading suppresses spawning this tick
        trySpawnMonster(level, pos, rand)
```

Notes:
- The darkness gate applies to the slow path only. The burst path ignores light entirely.
- `getMaxLocalRawBrightness(pos)` = `max(blockLight, skyLight − skyDarken)`. At night under open sky, `skyDarken` is ~11, so sky light 15 gives 4, which passes `≤ 4`. [V for formula, S for the exact night value]

#### 5.2.3 Spreading

**`trySpread(level, target, rand, fast)`** (returns whether it converted the block):
```
if !level.isLoaded(target): false
s = level.getBlockState(target)
if s.is(this): false                                      // never rewrite existing Cursed Earth
if !s.is(#cursedevil:cursed_earth_replaceable): false
if level.getBlockState(target.above()).getLightBlock(...) > 2: false   // "opacity" of the block above; air/tall grass/water ok, solid blocks not
d = getDecayForPos(level, target, rand)
if d > 15: false
level.setBlockAndUpdate(target, defaultBlockState().setValue(DECAY, d))
if fast: level.scheduleTick(target, this, 2 + rand.nextInt(9))   // 2..10 ticks   [V: ScheduledTick copies the pos immutable]
return true
```

**`getDecayForPos`**: scans the 3×3×3 cube around the target; `lowest = min(decay of every Cursed Earth in it)`, starting from 15; returns `lowest + 1 + rand.nextInt(2)` (that is `+1` or `+2`).
- Consequence: a target with **no** Cursed Earth neighbor yields 16 or 17, which is rejected. Targets must touch (including diagonally) an existing Cursed Earth block.
- A neighbor with decay 14 succeeds 50% of the time; decay 15 never spreads. `decay` is the **only** range limiter; it is not read by rendering, loot or anything else.
- Rough reach: decay increases by an average 1.5 per hop, so a patch reaches ~10 hops from its source, with a possible range of about 8–15. [S, from the arithmetic]

**`doSlowSpread`**: `BlockPos.randomInCube(rand, 4, pos, 2)` gives 4 random samples (with replacement) in the 5×5×5 cube around this block; `trySpread(..., fast=false)` on each; returns true if any converted. [V: the iterable yields a **single shared MutableBlockPos**; any code that retains an element must call `.immutable()`.]

**`doFastSpread`** (burst): `BlockPos.betweenClosed(pos.offset(-1,-2,-1), pos.offset(1,2,1))` is a **3×5×3 = 45-cell** box (x±1, y −2..+2, z±1); `trySpread(..., fast=true)` on every cell. Each converted block schedules its own burst tick 2–10 ticks later, so the burst is a cascade bounded only by dirt availability, the light-block check and the decay ceiling.

Placing the Cursed Earth *item* normally (BlockItem) creates a **decay-0, non-bursting** block, which is a fresh unlimited spread source. Silk Touch + replace therefore resets decay. [S]

#### 5.2.4 Fire handling

```
handleFire(level, pos, rand) -> bool:
    fireAbove = level.getBlockState(pos.above()).is(#minecraft:fire)      // fire + soul_fire
    if fireAbove and rand.nextInt(5) == 0:
        level.setBlockAndUpdate(pos, DIRT); return true
    fireNearby = fireAbove or isFireNearby(level, pos, rand)
    if !fireNearby: return false
    if !fireAbove:
        level.setBlockAndUpdate(pos.above(), SOUL_FIRE)       // NO air/replaceable check: see defect D2
    burnNearbyCursedEarth(level, pos, rand)
    return true                                                // stops the rest of actuallyTick

isFireNearby: 10 random samples in the 9×9×9 cube (randomInCube(rand,10,pos,4)); true if any is #minecraft:fire

burnNearbyCursedEarth: 40 random samples in the 9×9×9 cube:
    for each sample that is Cursed Earth:
        if the block above it is air: set it to SOUL_FIRE
        else:                         level.setBlockAndUpdate(pos, DIRT)   // `pos` = THIS block, not the sample: see defect D3
```

Additionally, `isFireSource(state, level, pos, direction)` returns `direction == UP`. [V] `FireBlock.tick` uses this to skip the rain-extinguish check, so ordinary fire on top of Cursed Earth is not rained out. [V: `BaseFireBlock`/`SoulFireBlock` behavior below]

#### 5.2.5 Monster spawning (`trySpawnMonster`) [V]

Executed only when the dark gate passed and `doSlowSpread` returned false.

```
1. if CurseHandler.countCursedTotal(level) >= MAX_TOTAL_CURSED_MOBS: return     // roster size, per dimension
2. box = new AABB(pos).inflate(CHECK_RADIUS)                                    // default 8 → 17×17×17 around the block
   n = level.getEntitiesOfClass(LivingEntity.class, box)
            .stream().filter(e -> e.getType().getCategory() == MONSTER).count()
   if n >= MAX_SPAWNED_MOBS: return                                             // counts ALL monsters, cursed or not
3. mob = getMob(level, pos, rand); if null return
4. mob.setPos(x+0.5, y+1.1, z+0.5)
5. if mob.checkSpawnObstruction(level):                                         // no liquid in AABB and unobstructed
       level.addFreshEntity(mob)
       CurseHandler.setCursed(mob, true)                                        // AFTER it is already in the world
```

**`getMob`**:
```
opts = level.getChunkSource().getGenerator().getMobsAt(level.getBiome(pos), level.structureManager(), MONSTER, pos)
data = opts.getRandom(rand)                      // WeightedRandomList → Optional; ONE entry, minCount/maxCount ignored → always 1 mob
if empty: null
type = data.type
if type in #cursedevil:cursed_earth_blacklist: null          // shipped empty
if !SpawnPlacements.checkSpawnRules(type, level, NATURAL, pos, rand): null
e = type.create(level); if !(e instanceof Mob): null
EventHooks.finalizeMobSpawn(mob, level, level.getCurrentDifficultyAt(pos), NATURAL, null)    // BEFORE position is set: see defect D4
return mob
```

Important semantics of the spawn rule check, since `pos` is **the Cursed Earth block itself**, not the air above it:
- `SpawnPlacements.checkSpawnRules` runs the type's predicate and then NeoForge's `EventHooks.checkSpawnPlacements`. It does **not** perform `SpawnPlacementType.isSpawnPositionOk`.
- For ordinary monsters, `Mob.checkMobSpawnRules` tests `isValidSpawn` on **`pos.below()`**, i.e. the block *under* the Cursed Earth, not Cursed Earth itself (whose `isValidSpawn=false` therefore only blocks vanilla's natural spawner, not this mod).
- `Monster.isDarkEnoughToSpawn` evaluates light **at the Cursed Earth block's own position**. An opaque block holds ~0 light, so this check passes almost unconditionally; the real light gate is the explicit `≤ 4` check above. [S]
- Difficulty PEACEFUL fails ordinary monsters.
- `getMobsAt` includes structure spawn overrides (for example fortress/monument mobs) through `StructureManager`. [V] It does **not** go through NeoForge's `EventHooks.getPotentialSpawns` (used by vanilla's `NaturalSpawner.mobsAt`), so `LevelEvent.PotentialSpawns` listeners from other mods are bypassed.
- Mobs created use `MobSpawnType.NATURAL`, are not persistence-flagged (normal despawn rules also apply) and count toward the vanilla monster mob cap. [S]

#### 5.2.6 Client-side visuals (`animateTick`) [C]

If `getMaxLocalRawBrightness(pos.above()) <= 4`: add one `SMOKE` particle at a random x/z within the block, y = `pos.y + 1.01`, zero velocity. Runs on the client for blocks near the player.

#### 5.2.7 Other block facts

- Cursed Earth is in `#minecraft:dirt` (via `data/minecraft/tags/block/dirt.json`, appended, not replaced). Effects: plants/saplings can be planted on it, and it also satisfies `#cursedevil:cursed_earth_replaceable` (defined as `#minecraft:dirt`), which is why `trySpread` explicitly excludes itself.
- No `mineable/*` tag entry, so shovels get **no** mining speed bonus. [S] No `requiresCorrectToolForDrops`.
- Block loot (`loot_table/blocks/cursed_earth.json`; `blocks/` prefix is correct for 1.21 [V]): alternatives of (Cursed Earth item if the tool has Silk Touch ≥1) else (`minecraft:dirt`, with `survives_explosion`).
- Blockstate: single wildcard variant `""` → model `cursedevil:block/cursed_earth`, which is `cube_bottom_top` with a custom top and side and vanilla `block/dirt` as the bottom. All 16 `decay` values look identical.

### 5.3 Curse system (`CurseHandler`) [C][V]

**State** (three parts):
1. `ModRegistry.IS_CURSED` attachment (Boolean). Persisted; synced to tracking clients. NeoForge also performs an initial sync when a player starts tracking the entity. [V]
2. Two **permanent attribute modifiers** (persisted in the entity's attributes NBT):

   | Attribute | Modifier id | Operation | Amount (config read at curse time) |
   |---|---|---|---|
   | `ATTACK_DAMAGE` | `cursedevil:cursed_attack` | `ADD_MULTIPLIED_BASE` | `bonusStrength` = 1.5 |
   | `MOVEMENT_SPEED` | `cursedevil:cursed_speed` | `ADD_MULTIPLIED_BASE` | `bonusSpeed` = 0.2 |

   [V] `ADD_MULTIPLIED_BASE` computes `final = base + base·amount`, so the defaults mean **2.5× damage and 1.2× speed**. The config comment calls the value a "multiplier", which is misleading.
   If the mob lacks the attribute (for example Creepers have no attack damage), that modifier is silently skipped.
3. A per-mob int `CursedTicks` in the entity's NeoForge persistent data (`getPersistentData()`).

**`setCursed(entity, value)`**: no-op if the value is unchanged. On `true`: set attachment, write `CursedTicks=0`, add both modifiers (`addPermanentModifier` throws if a modifier with that id exists, guarded by the early return), then `track(entity)`. On `false`: remove data, remove modifiers, untrack. **Nothing in the mod ever calls `setCursed(..., false)`.**

**Roster**: `Map<ServerLevel, Set<Mob>> CURSED_MOBS`, a `WeakHashMap` of `newSetFromMap(WeakHashMap)`. [V] `Entity.equals/hashCode` use the numeric runtime id, so sets behave as expected.
- `track` adds only `Mob`s in a `ServerLevel`; `untrack` removes.
- `countCursedTotal(level)`: iterate roster, count `isAlive()`. O(roster).
- `countCursedNear(level,pos,radius)`: **defined but never called** (dead code).

**Event: `EntityJoinLevelEvent`** (server only): if the joining entity is a `LivingEntity` with `isCursed`, `track()` it. This restores the roster after chunk reload or dimension change.

**Event: `LevelTickEvent.Post`** (server levels only), once per level per tick:
```
for mob in roster(level):
    if !mob.isAlive() or mob.level() != level: remove from roster; continue
    ticks = persistentData.getInt("CursedTicks") + 1
    if ticks >= 600: mob.discard(); continue            // silent removal: no death, no loot, no drops, no animation
    persistentData.putInt("CursedTicks", ticks)
    if rand.nextInt(4) != 0: continue                   // ~25% of ticks
    pick uniform random point inside mob's AABB
    level.sendParticles(SMOKE, x, y, z, count=1, dx=0, dy=0, dz=0, speed=0)   // server → every nearby player, as a packet
```
- Lifetime counts **level ticks while the mob is in the roster** (so time in unloaded chunks does not count, and a mob far from players but in a loaded chunk still ages). Lifetime is 600 ticks = 30 s, not documented in the config.
- Unused: `CurseHandler.darkenColor`/`darkenChannel`/`CURSED_TINT` (dead code).

### 5.4 Client render tint (`LivingEntityRendererMixin`) [V]

Target: `LivingEntityRenderer.render(T, float, float, PoseStack, MultiBufferSource, int)` (client only).
1. `@Inject HEAD`: store `entity` in a **per-renderer-instance field** (renderers are shared singletons).
2. `@ModifyArg` on the `EntityModel.renderToBuffer(PoseStack, VertexConsumer, int, int, int)` call, `index = 4` (the ARGB `color`): if the stored entity `isCursed`, return `0xFF555555`, else the original value.
3. `@Inject RETURN`: null the field.

Facts:
- 0xFF555555 multiplies the model texture by ≈0.333 per channel (dark gray).
- [V] The original argument in vanilla is `flag1 ? 654311423 : -1`, where `654311423` = `0x26FFFFFF` is the translucent "invisible but visible to this player" tint. The mixin overwrites it, so cursed invisible-to-others mobs lose their translucency. Minor.
- Only the main model body is tinted. Armor/held-item/eyes layers use their own `renderToBuffer` calls and are not affected.
- `CurseHandler.isCursed()` is evaluated per living entity per frame: `entity.getExistingData(type).orElse(FALSE)` (an `Optional` plus a map lookup each time).

---

## 6. Data, resources, config

### 6.1 Tags [C]
- `cursedevil:cursed_earth_replaceable` (block): `["#minecraft:dirt"]`. In 1.21.1, `#minecraft:dirt` = dirt, grass_block, podzol, coarse_dirt, mycelium, rooted_dirt, moss_block, mud, muddy_mangrove_roots [V], plus Cursed Earth via this mod.
- `cursedevil:cursed_earth_blacklist` (entity type): `[]`.
- `minecraft:dirt` (block, appended): `["cursedevil:cursed_earth"]`.

Notably the mod does **not** add Cursed Earth to `#minecraft:soul_fire_base_blocks` (vanilla contains only soul_sand and soul_soil). [V] See D1.

### 6.2 Loot [C][V]
- `data/neoforge/loot_modifiers/global_loot_modifiers.json`: `entries: ["cursedevil:drop_of_evil_from_wither_skeleton"], replace: false`.
- That modifier is `neoforge:add_table` (fields `conditions`, `table`) with condition `minecraft:entity_properties { entity: "this", predicate: { type: "minecraft:wither_skeleton" } }`, table `cursedevil:entity/drop_of_evil`.
- The table: one pool, `rolls 1`, entries `empty (weight 9000)` and `cursedevil:drop_of_evil (weight 1000)`, so a **10%** chance, no looting bonus, no "killed by player" condition (any death that drops loot).
- The added table is rolled separately and not subject to downstream modifiers. [V]

### 6.3 Assets
- Textures: 16×16 PNGs. `top` is near-black speckled noise; `side` is dirt with a dark/black strip at the top; `drop_of_evil` is a gray-black curled droplet or tentacle shape.
- Models: block (see §5.2.7), item `cursed_earth` (parent = block model), item `drop_of_evil` (`item/generated`, layer0).
- Lang (en_us): `itemGroup.cursedevil`, `item.cursedevil.drop_of_evil` = "Drop of Evil", `block.cursedevil.cursed_earth` = "Cursed Earth", `config.cursedevil.server.title`. The last key is unused because no config screen is registered.
- `pack.mcmeta`: `pack_format 34` (the 1.21.1 *resource* pack format; the 1.21.1 *data* pack format is 48 [V]).

### 6.4 Config (`serverconfig`, `ModConfig.Type.SERVER`) [C]

| Path | Type | Default | Range | Used? |
|---|---|---|---|---|
| `cursed_earth.burnInDay` | bool | true | | yes (randomTick) |
| `cursed_earth.maxSpawnedMobs` | int | 10 | 1..MAX | yes (local monster cap) |
| `cursed_earth.maxTotalCursedMobs` | int | 200 | 1..MAX | yes (per-dimension cap) |
| `cursed_earth.checkRadius` | double | 8.0 | 0..MAX | yes (AABB inflate) |
| `cursed_earth.bonusStrength` | double | 1.5 | 0..MAX | yes (read when cursing) |
| `cursed_earth.bonusSpeed` | double | 0.2 | −1..MAX | yes (read when cursing) |
| `drop_of_evil.witherSkeletonDropWeight` | int | 1000 | 0..10000 | **No: dead config, see D5** |

---

## 7. Defects, dead code and discrepancies (intent vs. actual)

Ordered by importance. Each is a decision point for the rewrite: preserve the actual behavior, or implement the intended behavior.

**D1. Soul fire never persists on Cursed Earth, so "burn in daylight" is effectively a no-op. [V][S]**
`SoulFireBlock.canSurvive` requires the block below to be in `#minecraft:soul_fire_base_blocks`. `BaseFireBlock.onPlace` calls `level.removeBlock` immediately if `!canSurvive`, and `LevelChunk.setBlockState` calls `onPlace` synchronously on the server. Cursed Earth is not in that tag, so every `setBlockAndUpdate(..., SOUL_FIRE)` onto it is placed and removed within the same call (plus `PortalShape.findEmptyPortalShape` work, since the Overworld/Nether `onPlace` path checks for portals first). Consequences:
- The `burnInDay` branch does nothing visible. The block simply stays inert in daylight because of the `light > 4` gate.
- `burnNearbyCursedEarth`'s fire placement also vanishes instantly.
- Only ordinary `minecraft:fire` (or soul fire on actual soul soil/sand above a neighbor) can sit above Cursed Earth.
- Intent (from comments and config text): daylight should ignite/consume Cursed Earth. Fix options: add the block to `#minecraft:soul_fire_base_blocks`, place normal fire, or convert directly to dirt.

**D2. `handleFire` overwrites whatever is above with soul fire. [V][S]**
When fire is nearby and not directly above, it calls `setBlockAndUpdate(pos.above(), SOUL_FIRE)` with no air/replaceable check. Combined with D1 (instant removal), a non-air block above the Cursed Earth is **silently deleted without drops** (containers lose their contents). Triggers only when fire is within the 9×9×9 sample region.

**D3. `burnNearbyCursedEarth` converts `pos` (itself) instead of the sampled `targetPos`. [C]**
In the non-air-above branch it does `setBlockAndUpdate(pos, DIRT)`. It likely intended `targetPos`. Net effect today: each of the 40 samples that lands on any Cursed Earth with a non-air block above (including this block, whose above is fire or whatever blocks it) turns *this* block to dirt, repeatedly.

**D4. `finalizeMobSpawn` is called before `setPos`. [V]**
The mob is at the default (0,0,0) when `FinalizeSpawnEvent` and `Mob.finalizeSpawn` run. Position-dependent finalizers misbehave: `Zombie.finalizeSpawn` (baby jockey path, ~0.25% of zombies) spawns a Chicken at the mob's *current* position and calls `level.addFreshEntity` on it, which puts a chicken jockey near world origin; `Spider.finalizeSpawn`'s skeleton rider is created at the origin and, because `addFreshEntity` does not add passengers (`addFreshEntityWithPassengers` does) [V], is never added. Event listeners also receive wrong coordinates. Also, all the heavy finalize work (equipment/enchant rolls) runs before the cheap `checkSpawnObstruction` and is discarded if that fails.

**D5. `witherSkeletonDropWeight` config is dead. [C]**
Loot weights are hard-coded in JSON (9000/1000). Changing the config does nothing.

**D6. Cursed mobs are cursed after joining the level. [C]**
`addFreshEntity` runs first, `setCursed` second, so `EntityJoinLevelEvent` (and other mods' listeners) see an un-cursed, un-buffed mob. The roster entry is added by `setCursed`, not by the join event, in this path.

**D7. Local cap counts all monsters, not just cursed ones. [C]**
The 17³ `getEntitiesOfClass(LivingEntity)` + stream filter counts any `MobCategory.MONSTER`, including naturally spawned and unrelated ones. The roster-based `countCursedNear` that would be cheaper and more precise exists but is unused.

**D8. Cosmetic/robustness issues.**
- Config comment for `bonusStrength` says "multiplier"; actual is an `ADD_MULTIPLIED_BASE` addend.
- `useOn` always shrinks (creative included); client returns SUCCESS for any block.
- Mixin overwrites the invisibility translucency color.
- Drop of Evil has no permission/protection checks.
- Cursed Earth lacks a `mineable/shovel` tag entry. [S]
- `pack.mcmeta` pack_format is 34 for what is also a data pack.
- Unused: `countCursedNear`, `darkenColor`, `darkenChannel`, `CURSED_TINT`, `Config.WITHER_SKELETON_DROP_WEIGHT`, lang key `config.cursedevil.server.title`.
- `level.addFreshEntity`'s boolean result is ignored; `setCursed` is called even if the add failed.
- Cursed mobs get no random yaw (`setPos` only) and spawn exactly 1 per attempt.

---

## 8. Cost profile of the current implementation (what to optimize)

Per **random tick** of each Cursed Earth block (≈ every 68 s per block, but with thousands of blocks this is the bulk of the cost):
1. Up to 11 `getBlockState` reads in `handleFire` (above + 10 random samples) even when no fire is anywhere near.
2. `Config.*.get()` calls on the hot path (cheap individually, many per tick).
3. In the dark: 4 slow-spread attempts, each up to 1 + 1 + 27 block reads; `new AABB` and `inflate`.
4. If nothing spread: `countCursedTotal` (iterates the roster, `isAlive` each); `getEntitiesOfClass` over a 17³ box + Java stream; `ChunkGenerator.getMobsAt` (`StructureManager.getAllStructuresAt` plus weighted pick); `SpawnPlacements.checkSpawnRules`; `type.create(level)` (a full entity allocation) + finalize (equipment, enchantments, event posting) **before** the obstruction test.
5. Daylight: a pointless soul-fire place/remove cycle that triggers `onPlace`, portal-shape search, neighbor updates and client block-update packets (see D1).

Per **burst tick** (Drop of Evil cascade): 45 `trySpread` calls, each with a `getBlockState`, a `getLightBlock` call and a 27-cell decay scan for valid targets, plus one scheduled tick per converted block. The cascade can reach hundreds of blocks quickly.

Per **level tick**: one `WeakHashMap` lookup per level; for every cursed mob (up to 200 per dimension) a persistent-data `getInt`/`putInt`, and a `sendParticles` packet to nearby players about 1 tick in 4 (200 mobs ≈ 50 particle packets per tick per nearby player).

Per **rendered frame**: per living entity, `Optional` allocation plus an attachment map lookup, and a write to a field on the shared renderer.

### Optimization opportunities, grouped by risk

**Behavior-preserving**
- Cache config values in static fields, refreshed on `ModConfigEvent.Loading/Reloading`.
- Reorder `getMob`: do the cheap checks first (type picks and blacklist, spawn rules), set position, check obstruction with the entity's AABB, and only then `finalizeMobSpawn`. This also fixes D4.
- Replace the stream count with an early-exit loop over `getEntitiesOfClass(Mob.class, box, predicate)` (or the roster, see below).
- Avoid `Optional` allocation: use `hasData`/`getExistingDataOrNull` in the render path.
- Move smoke particles client-side: the attachment is already synced, so a client tick or render hook can emit particles locally, eliminating server particle packets entirely.
- Replace per-tick `CursedTicks` read/write with a stored deadline or a check every N ticks (see the semantics note in §5.3 about unloaded time before changing).
- Skip the `handleFire` sampling cost with a cheaper pre-check, or sample fewer cells, if exact randomness is not required.
- Use `MutableBlockPos` reuse for the neighborhood scans.
- Replace the `WeakHashMap` roster with a plain per-level collection keyed by cleanup events, or use the level's attachment/saved data.

**Behavior-changing (decide deliberately)**
- Fix D1 (daylight burn), D2, D3, D5.
- Use a spatially indexed or per-chunk spawn-eligibility cache so dormant patches cost nothing (for example, skip `isRandomlyTicking` for fully decayed blocks by encoding that in blockstate, or switch to scheduled ticks with adaptive intervals).
- Lower the cascade cost by throttling burst work per tick or per player.
- Make `isRandomlyTicking` depend on `decay`/darkness so the whole patch does not tick uniformly.

---

## 9. Vanilla / NeoForge 1.21.1 APIs this mod relies on (for the rewrite context to cross-check)

- `BlockBehaviour.randomTick/tick/isRandomlyTicking` (protected overrides), `Block.animateTick`, NeoForge `IBlockExtension.isFireSource(BlockState, LevelReader, BlockPos, Direction)`.
- `BlockPos.randomInCube`, `BlockPos.betweenClosed` (both reuse a single mutable instance), `ServerLevel.scheduleTick(BlockPos, Block, int)`.
- `ChunkGenerator.getMobsAt(Holder<Biome>, StructureManager, MobCategory, BlockPos)` → `WeightedRandomList<MobSpawnSettings.SpawnerData>`.
- `SpawnPlacements.checkSpawnRules(EntityType, ServerLevelAccessor, MobSpawnType, BlockPos, RandomSource)` (NeoForge-patched to post `checkSpawnPlacements`), `EventHooks.finalizeMobSpawn`, `Mob.checkSpawnObstruction`.
- `ServerLevel.addFreshEntity` vs `addFreshEntityWithPassengers`/`tryAddFreshEntityWithPassengers`.
- NeoForge attachments: `AttachmentType.builder(...).serialize(IAttachmentSerializer<ByteTag,Boolean>).sync(StreamCodec).build()`, `setData/getExistingData/getExistingDataOrNull/hasData`, `IEntityExtension.getPersistentData`.
- Events: `EntityJoinLevelEvent`, `LevelTickEvent.Post`, `FinalizeSpawnEvent` (via `EventHooks`); global loot modifier `neoforge:add_table`.
- Attributes: `AttributeModifier(ResourceLocation, double, Operation)`, `AttributeInstance.addPermanentModifier/removeModifier`.
- Client: `LivingEntityRenderer.render(...)` invoking `EntityModel.renderToBuffer(PoseStack, VertexConsumer, int light, int overlay, int color)` (declared abstract on `Model`). With Mojang names at runtime, no refmap is needed.
- Registry: `DeferredRegister.Blocks`, `DeferredRegister<Item>`, `DeferredRegister<CreativeModeTab>`, `DeferredRegister<AttachmentType<?>>` keyed `NeoForgeRegistries.Keys.ATTACHMENT_TYPES`.
- Config: `ModConfigSpec` with `registerConfig(ModConfig.Type.SERVER, spec)`.

---

## 10. Suggested structure for the rewrite

- One block class with `decay` state, a narrow ticking path (cheap-first early exits), and a separate `SpawnService` that is only invoked when all dormancy conditions pass.
- A `CurseService` (attachment + modifiers + a per-level roster, rebuilt on `EntityJoinLevelEvent`) with an explicit `curse(mob)` that runs **before** `addFreshEntity`.
- A client-only visual module: tint (preferably a MixinExtras `@WrapOperation`/`@Local` approach with no per-renderer mutable state, or an equivalent) and local smoke particles driven by the synced attachment.
- A single config class with cached values, and no dead keys.
- Data files: keep the tags and loot as in §6, optionally add `mineable/shovel`, and (if D1 is fixed by tag) `soul_fire_base_blocks`.
- Keep all ids in §4 stable if existing worlds must load.

---

## 11. Empirical verification checklist (items tagged [S] above)

Run these in a dev client before locking design decisions:
1. Place Cursed Earth under open sky at noon. Confirm no lasting soul fire appears (D1), and watch for any visible flicker or block-update packet.
2. Put a block (for example a chest with items) above Cursed Earth with fire within 4 blocks. Confirm that the block is deleted without drops (D2).
3. Let Cursed Earth spawn many zombies (or force-call the spawn path in a test harness) and look for stray chickens near world origin (D4).
4. Measure the actual spread radius and block count from one Drop of Evil on a flat dirt plain, across ~20 trials, to quantify the decay-limited extent.
5. Confirm that at default `randomTickSpeed`, night spawning on the surface works (light 4 gate) and that thunder or dusk/dawn thresholds behave as expected.
6. Check that vanilla `NaturalSpawner` mob-cap counting includes cursed mobs.
7. Confirm shovel mining speed on Cursed Earth is not accelerated.
8. Observe whether a cursed Skeleton rider or baby-zombie jockey ever appears near spawn points.
