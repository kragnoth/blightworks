# PROGRESS / HANDOFF

**Read first in a new session:** this file, then `docs/design/blightworks-design.md` (§13 build order, §4-5 specs).
Legacy mechanics reference: `docs/design/cursed-evil-behavior-spec.md`. `cursed-foundry-mod-design.md` is superseded.
Working rule: each stage is small, ends with a zip, and stops to ask permission before the next one.
Bump `mod_version` in `gradle.properties` on any major change.

## Current: v0.21.0 (seeing blighted mobs: effect + Jade), not yet built
User verified v0.20.0 (all three variants work).
- `effect/BlightedEffect` (`blightworks:blighted`, harmful, colour 0x5A7A2A): a pure marker, the blight attachment stays the source of truth. Applied by `BlightService.markLoose` with the lifetime as its duration (infinite for cargo), given to slime split children with the parent's remaining time, and re-applied by the 1 s lifetime sweep if something cleared it. Vanilla syncs effect particles, so the green swirl shows on any server/renderer; Jade/WTHIT list the effect. Icon `textures/mob_effect/blighted.png` (placeholder).
- `compat/jade/BlightJadePlugin` (`@WailaPlugin`, found by Jade's annotation scan; nothing else references Jade, so Jade stays optional): server data provider sends the remaining ticks, client line "Blighted, 14 s left" (dark green). Jade toggle `blightworks:blight`. Build: `compileOnly maven.modrinth:jade:15.10.6+neoforge` through Modrinth's Maven (exclusiveContent, group maven.modrinth).
- VERIFY: loam spawns show green effect particles; Jade shows "Blighted, N s left" counting down and the Blighted effect; the mod still loads without Jade; milk-style clears (/effect clear) come back within a second.

## Previous: v0.20.0 (Slime / Magma / Ender Loam), BUILT AND VERIFIED by the user
- Right-click loam with a slimeball / magma cream / chorus fruit: up to 16 connected loam blocks (26-neighbour flood, any loam kind except the target) become Slime / Magma / Ender Loam; one item per use (`block/loam/LoamConversion`). Witherbile on a variant turns up to 16 connected variant blocks back into Grave Loam at edge decay (spawns, does not spread). Tag `#blightworks:loam` lists all four; variants are NOT in `#minecraft:dirt`, so Grave Loam spread never overwrites them.
- `LoamVariantBlock` (+`LoamKind`): same dark gate and pipeline as Grave Loam, no spreading. `SpawnService.pickType` by kind: SLIME = biome pool + slime (`soil.variantMobWeight`, default 100, exempt from the blacklist); MAGMA = biome pool + magma cube in the Nether only (elsewhere plain Grave Loam behaviour); ENDER = endermen only, any dimension. After finalize, slimes/magma cubes are shrunk (4 -> 2 -> 1) until they fit, else the spawn is dropped. Endermen need 3 free blocks (the collision check rejects lower spaces).
- `BlightService`: `MobSplitEvent` copies the parent's blight data (same deadline) to split children before they join; `EntityTeleportEvent.EnderEntity` cancelled for blighted endermen (no teleporting at all, stronger than a radius, and they can only come from Ender Loam); `EntityMobGriefingEvent` denied for blighted endermen (no block pickup).
- Blast-proof, wither/dragon immune, shovel; textures recoloured from grave_loam (`tools/gen_loam_variant_textures.py`); hold-Shift text.
- VERIFY: each conversion caps at 16 and uses one item; slime loam spawns slimes plus normal mobs; magma loam spawns magma cubes only in the Nether; ender loam spawns only endermen anywhere, they never teleport (hit them, splash water) and do not grab blocks; slime children vanish with their parent's timer; big slimes fit a 2-wide farm by shrinking; Witherbile reverts.

## Previous: v0.19.0 (Lapis lights: false light), not yet built
- New blocks (`block/lapis`): Lapis Light (always on), Lapis Lamp (on with redstone, vanilla lamp timing), Inverted Lapis Lamp (on without redstone). "False light", the Random Things / Irregular Implements Lapis Lamp idea written fresh: `getLightEmission(state, level, pos)` returns 15 only when the asking light engine belongs to a client world (`FalseLight.onClient`: Level.isClientSide, or a LevelChunk of a client level; anything else = server = 0), and the block properties have light level 0. The server's light stays dark, so mob spawning, Mob Rules and Grave Loam's light gate see darkness; players see glowstone light. The server's light packets overwrite the client's, so `animateTick` (client, nearby blocks) calls `lightEngine.checkBlock(pos)` to relight. Goes through the client's real light engine, so Sodium/Embeddium/Iris need no compat.
- Blast-proof, wither/dragon immune. Recipes: Lapis Light (2x2 glowstone dust + lapis checker), Lapis Lamp (redstone around a Lapis Light, redstone-lamp shape), Inverted Lapis Lamp (shapeless Lapis Lamp + redstone torch). Placeholder art via `tools/gen_lapis_textures.py` (inverted lamp has brass corners). Hold-Shift descriptions.
- Known limits: a lamp can take a moment to light after joining or chunk load; lamps far outside animateTick range (~32 blocks) may go dark after nearby block changes until you come back. Light is white (vanilla has no coloured light).
- VERIFY: F3 shows block light 15 next to a lit lamp on the client, while monsters still spawn there (e.g. a lamp in a dark room with Grave Loam); lamp/inverted lamp react to redstone; light survives relog after a second or two; works with Sodium/Embeddium/Iris.

## Previous: v0.18.0 (Blackout Glass set), not yet built
- New blocks (`block/glass`): Blackout Glass (vanilla `TintedGlassBlock`: see-through, blocks all light, no spawns), Blackout Glass Pane (pane that blocks light), Blackout Glass Door and Trapdoor (block light while closed, let it through while open). All blast-proof (bedrock resistance) and in `wither_immune` / `dragon_immune`; pickaxe-mineable; glass is `impermeable`.
- Door/trapdoor use `BlackoutGlass.SET`, a `BlockSetType` that reports "cannot open by hand" so zombies cannot break them on Hard, villagers do not path through and wind charges do not open them; the blocks override `useWithoutItem` so players still open them by hand. Redstone works as usual. Iron door/trapdoor sounds, glass break sounds.
- Recipes: Blackout Glass (shapeless tinted glass + Create powdered obsidian), Pane x16 (3x2), Door x3 (2x3), Trapdoor (2x2). Models/blockstates follow vanilla oak door/trapdoor and glass pane layouts (translucent). Placeholder textures generated by `tools/gen_blackout_textures.py` (Excalibur pass later). Hold-Shift descriptions for all four.
- PENDING user decision: lapis lights (Lapis Light, Lapis Lamp, Inverted Lapis Lamp): render-time-only light (option A) vs client light engine; and which renderer the pack uses (Sodium / Embeddium / neither).
- VERIFY: glass blocks light (dark room stays dark at light level 0 behind it), panes connect and block light, door/trapdoor open by hand and by redstone and block light only while closed, zombies on Hard cannot break the door, TNT/creeper/wither leave all four intact, recipes in JEI.

## Previous: v0.17.0 (Ponder scenes + hold-Shift tooltips), not yet built
User verified v0.16.0-v0.16.3 in game (all passed).
- Ponder (`client/ponder`, plugin added in `ClientSetup` like CreateClient): `low_belt/connect` (drive end fed from below, the Low Shaft end, connector clicks, carrying, reversing, side-by-side direct pair) and `low_belt/modify` (connector lengthens, wrench shortens, drive end fixed, breaking a segment) on the Low Belt Connector, Low Shaft and Low Shaft with Gear; `grinder_head/grinding` (placement, damage, kill credit and storage, full = drops, funnel extraction, sneak-empty) on the Grinder Head. Schematics in `assets/blightworks/ponder/`, generated by `tools/gen_ponder_schematics.py` (nbtlib; Create's checkerboard base plate). Text in en_us.json as `blightworks.ponder.<scene>.header/.text_N`, numbered in `.text()` order.
- Hold-Shift descriptions (Create's `ItemDescription.Modifier` in `TooltipModifier.REGISTRY`, lang `<item key>.tooltip.summary/conditionN/behaviourN/controlN/actionN`) for Witherbile, Grave Loam, Low Shaft, Low Shaft with Gear, Low Belt Connector, Grinder Head.
- VERIFY: hover each item: "Hold [Shift]" shows the description; Low Belt Connector / Low Shaft / Low Shaft with Gear / Grinder Head show "Hold [W] to Ponder"; all three scenes play to the end with the right text (no raw lang keys), the belt top and grinder drum spin, the zombie and funnel appear.

## Previous: v0.16.3 (recipes, Cogtread Belt removed, docs), BUILT AND VERIFIED by the user
- Recipes (`data/blightworks/recipe/`): Low Shaft x2 (shaped SCS: shaft, andesite casing, shaft), Low Shaft with Gear (shapeless: Low Shaft + cogwheel), Low Belt Connector (shapeless: belt connector + andesite casing), Grinder Head (shaped " W "/"PCP": mechanical saw, brass sheet, brass casing, brass sheet).
- The 1/16 Cogtread Belt is gone: block, block entity, item, assets, loot table, tags, lang, and its config (`belt.testSpeed`, `belt.maxLength`). `BeltCarrier.canTransport` now holds the ride rules (`belt.pushPlayers`, `belt.pushItems` kept). Worlds with old Cogtread Belts lose them (missing-registry entries become air).
- Removed `event/ExplosionGuard` and config `blocks.mobExplosionProof`: they were committed by mistake in v0.16.2 and are redundant with the bedrock blast resistance (turning the option off would not have made blocks breakable).
- Docs: design doc rewritten for the as-built belt, recipes, grinder storage (§3, §4.3, §4.5, §5.3, config, layout, build order, test plan); README content and recipe table updated.
- VERIFY: all four recipes in JEI/EMI and the crafting table; old worlds load (Cogtread Belts vanish); belts still carry mobs, items and players.

## Previous: v0.16.2 (blast-proof blocks), BUILT AND VERIFIED by the user
- All six blocks (Grave Loam, Cogtread Belt, Low Shaft, Low Shaft with Gear, Low Belt, Grinder Head) have bedrock explosion resistance (3,600,000) and are in `minecraft:wither_immune` and `minecraft:dragon_immune`, so TNT, creepers, withers (body, skulls including blue ones), beds/anchors and the dragon cannot break them. Mining speed unchanged.
- VERIFY: TNT and a charged creeper next to a belt line and a grinder; a wither in the farm.

## Previous: v0.16.1 (user requests on top of Stage 8), BUILT AND VERIFIED by the user
- Direct end-to-end belts (Create's length-2 belt): two Low Shaft / Low Shaft with Gear ends standing next to each other can be joined by the connector (distance now 1..32). New blockstate flags `link_neg`/`link_pos` on both end blocks (`block/low/EndLinks`), always set and cleared in pairs; part of kinetic equivalence so Create re-propagates when they change. A linked pair: passes rotation ratio 1, draws one continuous top run (no caps between), moves together on contraptions, blocks wrench rotation, survives rotate/mirror. Breaking one end unlinks the other and pops one connector (none in creative). Wrench-shortening a belt with one segment left turns it into a direct pair; a direct pair cannot be shortened (Create's minimum length 2). Connector extension works from a direct pair (it becomes a one-segment belt).
- Grinder Head: sneak + right-click with an empty hand moves the whole storage into the player's inventory (overflow drops at the player), like taking a Create millstone's output.
- VERIFY: connect two adjacent ends (both kinds, both orders), rotation passes, belt top is continuous and mobs are carried across; break either end (one connector, partner keeps its block and shows end caps again); extend from a pair; shorten a 1-segment belt to a pair; wrench cannot rotate a paired end; sneak-empty the grinder with a full and a near-full inventory.

## Previous: v0.16.0 (Stage 8: grinder kill storage, replaces the Death Silo), BUILT AND VERIFIED by the user
User decision: drop the Death Silo; the Grinder Head stores its own kills, one vault block's worth, no GUI, emptied by funnels/chutes; when full, drops fall in the world (never voided).
- `GrinderHeadBlockEntity`: `ItemStackHandler` of `grinder.storageSlots` (default 20 = Create vaultCapacity; 0 = off), saved in the BE NBT (server only, never sent to clients). A saved head keeps its size if the config is lowered and grows if it is raised. `destroy()` spills the contents (Create's `ItemHelper.dropContents`, like the vault). Extract-only `IItemHandler` registered on `Capabilities.ItemHandler.BLOCK` for every side. Comparator output = fill level (`ItemHandlerHelper.calcRedstoneFromInventory`).
- `GrinderService`: each successful hit records the head in an identity-keyed weak map (entity -> GlobalPos). `LivingDropsEvent` at LOW priority: if the killing blow came from the grinder fake player, every drop goes into that head (`insertItemStacked`); leftovers stay in the list and drop normally. XP nuggets (existing `LivingExperienceDropEvent` conversion) go into the same head, leftovers drop at the mob. Players killed by a head are not captured (their damage source has no fake-player attacker).
- VERIFY in game: (a) build; (b) grinder kills leave no item entities, contents come out through a funnel, a chute below/above and a hopper; (c) nothing can be inserted into the head; (d) fill it (small `storageSlots`) and confirm the overflow drops on the ground; (e) comparator rises with contents; (f) break the head: contents spill; (g) save/reload keeps the contents; (h) two heads on one line: drops go to the one that landed the kill; (i) Witherbile from wither skeletons ends up in the head.

## Previous: v0.15.0 (Stage 7 hardening + Create parity), BUILT AND VERIFIED by the user
All tests passed in game. Versioning: jars are now `mod_version.mod_build` (build number auto-bumped by build.gradle on every compile, `-PnoBump` skips); zips are named `blightworks-v<ver>-r<rev>-<label>.zip` with a rising revision.
- Grinder: shaft orientation set once (no flip on updates); overstress tint; Create-accurate brackets (from `create:block/bracket/shaft/ground`, 2 px along the axle, Create heights/UVs, `create:block/bracket_metal`/`bracket_plate_metal`); discs spread 4..12; mobs do not retaliate (config `grinder.ignoreGrinderAttacks` ALL/EXPLODERS/NONE like Create's deployer, tag `blightworks:grinder_no_aggro`); players hurt by `blightworks:grinder` damage type (works with PvP off); invalid states get valid shapes/models; mirror flips the support.
- Fallback BERs for all Flywheel visuals (Flywheel off / unsupported / shaders).
- Belts: identity-keyed per-side double-move guard (fixed local-client stutter); creative-break note server-only; contraptions move a whole low belt as one piece (attached check, like Create's moveBelt); vanilla pistons already cannot move them (block entities); connector follows Create's BeltConnectorItem rules (stale first end dropped, failed click keeps first, cooldown, opposite-speed refusal, Extendo Grip range); wrench on the outer half of a Low Shaft end shortens the belt by one (Create's "shorten from end"; drive end refuses; min one segment); wrench never rotates an end that carries a belt; casing uses Create's `andesite_belt_casing` (continuous sides on segments, pulley window + gearbox wall on ends, `low_belt_end` model).
- Grave Loam is no longer a vanilla spawn surface. Mob Rules compatibility checked (spawn denial via setSpawnCancelled is handled before our join listener).

## Previous: v0.14.1: v0.14.0 failed to compile because `RotatedPillarKineticBlock` implements neither `getRotationAxis` nor `hasShaftTowards` (`KineticBlock.hasShaftTowards` returns false); both are now overridden in `GrinderHeadBlock`. LESSON: on bug fixes, verify every base-class method/abstract/visibility against the Create/NeoForge/Minecraft sources before shipping (done this time for IRotate, SimpleKineticBlockEntity, BlockStressValues.IMPACTS, LivingExperienceDropEvent, FakePlayerFactory, DamageSources.playerAttack, ServerLevel.sendParticles). Previous text: v0.14.0 (Stage 7 kinetic base simplified), not yet built
User: cog intermeshing not needed (put cogs on the shaft ends instead); base it on a plainer Create kinetic. Done: `GrinderHeadBlock` now extends Create's `RotatedPillarKineticBlock` (same base as shafts: `AXIS`, shaft on both axle ends, `rotate`) with our extra `support` property; `ICogWheel` removed; `GrinderHeadBlockEntity` extends `SimpleKineticBlockEntity` (Create's shaft block entity). Everything else (models, placement snapping, wrench, damage, nuggets, stress) unchanged from v0.13.0. Re-test the Creative Motor speed-control flipping bug with this; if it still happens, ask for latest.log and whether it happens without the head attached.

## Previous: v0.13.0 (Stage 7 model rebuilt from scratch), not yet built
User tested v0.12.0 (screenshot: one big bracket ring, discs on one side) and asked for a clean restart of the model: TWO small brackets, same architecture as Create's shaft bracket but about half size, one at each end of the shaft, holding it. Blade graphics kept. Block logic from v0.12.0 (axis + support, snap placement, wrench) kept (it was already rewritten from scratch; not changed except the collision shape: slim axle box plus a 6-wide strip along the whole axle down to the support surface).
- Model (all regenerated): per bracket (centres at x=3 and x=13 along the axle, support DOWN in the base model): base plate 6x1.5x6, stem 3x4x3, square collar 4 long x 5x5 round the shaft (the 4x4 shaft cannot be halved), two small prongs, a bolt. Textures `create:block/bracket_metal` and `bracket_plate_metal`. The shaft ends stick out 1px beyond each collar (x 0..1, 15..16). Four saw discs (radius 7) at x 5.5, 7, 8.5, 10 between the brackets. Same `grinder_head`, `grinder_head_v` (axle Y), `grinder_blades(_v)` files and the same 12-variant blockstate as v0.12.0.
- OPEN BUG from the user (unrelated to models): touching the speed control of a Creative Motor wired to the head makes the network flip between working and not working, and sometimes the number does not change. Models/JSON cannot cause that; only Java can. Suspects: the head's kinetic registration (it is also an `ICogWheel`, has `hasShaftTowards` on both axle ends, stress impact registered through `BlockStressValues.IMPACTS`). NEXT: ask for `latest.log` lines (rotation conflict / exceptions) and whether it still happens WITHOUT the head attached; if it is the head, first try removing `ICogWheel` and re-test.
- VERIFY: two brackets symmetric on both ends, shaft joins Create shafts, all 12 states, wall and ceiling placements.

## Previous: v0.12.0 (Stage 7 rework: bracket placement), not yet built
User (v0.11.2 screenshot): shaft sometimes pointed a different way than the discs (a wide grey slab), brackets did not hold the shaft in all rotations, wants Create-bracket look and placement: snapping to the surface it is placed against; rotation possibilities must be locked down in code.
- `GrinderHeadBlock` is now a plain `KineticBlock` (no more DirectionalAxisKineticBlock) with TWO properties: `axis` (x/y/z, the shaft) and `support` (the face it is bolted to, always perpendicular to the axis). Only the 12 valid combos exist in `blockstates/grinder_head.json`. Placement: support = opposite of the clicked face; axis prefers an adjacent shaft/cog line (IRotate.hasShaftTowards, horizontal axes checked first), else the player's horizontal look axis if allowed, sneak picks the other one. Wrench (`getRotatedBlockState`) turns axis and support a quarter about the clicked face, keeping them perpendicular. `rotate`/`mirror` likewise. Still an `ICogWheel` (small cog) and shafts connect on both axle ends.
- Shape = slim box along the axle plus a bracket block toward the support (per axis/support table).
- Models: Create bracket textures (`create:block/bracket_metal`, `bracket_plate_metal`): base plate + post + thin ring round the shaft at the middle (x 6..10), six saw discs (x 1,3,5,10,12,14) of `blightworks:block/grinder_saw`. Base orientation: axle X, support DOWN (`grinder_head`); `grinder_head_v` = rotated about Z for axle Y (support east in that base). Blades partials `grinder_blades(_v)` have no support-dependent parts, so the visual only needs the axis: X as authored, Z = rotate Y -90, Y uses the _v partial; the shaft instance uses the same `rotationAxis()` so they cannot disagree.
- Hit zone: the head's cell inflated 0.45 perpendicular to the axle (no front side any more).
- VERIFY: shaft and discs share the axis in all 12 states; ring clamps the shaft; plate sits on the surface it was placed on (floor, ceiling, walls); wrench rotation; placing next to a Create shaft picks that axis; sneak-place flips axis; item icon.

## Previous: v0.11.2 (Stage 7 look, user: strip it down), not yet built
User screenshots of v0.11.1 (boxy casing frame, discs barely visible) and a mock-up: drop the brass casing and all guard geometry, put the shaft back at the REGULATION position (block centre) so it joins normal Create shafts, bare minimum connecting the back to the blades through the shaft. Now: axle at y=8, z=8 (no visual offsets any more); frame = two small bearings around the shaft (x 1..3 and 13..15) each hung from the back (+Z in the base model) by a spine, `create:block/andesite_casing` only; five saw discs (x 4,6,...,12, radius 7) from `blightworks:block/grinder_saw`. Collision/selection shape is now a slim box around the axle (axle-axis dependent: 1px inset on the other two axes). Hit zone also reaches half a block back into the head. Models `grinder_head(_v)`, `grinder_blades(_v)`, item model regenerated. VERIFY: shaft stubs line up with a Create shaft at both sides, discs spin with the shaft, frame reads as bearings plus spines at the back, vertical-axle (_v) variants, mobs pressed against the discs get hit.

## Previous: v0.11.1 (Stage 7 look rework after user screenshot), not yet built
User compared v0.11.0 (boxy frame with one flat white blade) to Create's saw and harvester and a Gemini mock-up: wants the HARVESTER look with a front drum of spinning circular saw blades; blades circles (squares acceptable). Changes only to graphics: new texture `textures/block/grinder_saw.png` (generated 32x32 transparent circular saw, 16 teeth, brass hub; NOT a Create texture, so packs retexture it separately); models rebuilt (casing back wall, brass top housing, two bearing cheeks, open front cavity); drum = four discs (x 5,7,9,11) on an axle at y=6/16, z=4/16, radius 6, so it sticks 2px out of the front. Partials `grinder_blades(_v)` are authored with the axle at the block CENTRE (render_type cutout) and `GrinderHeadVisual` shifts both instances by the oriented offset d = q*(0,-2,-4)/16 (A model) or q*(2,0,-4)/16 (V model: A rotated 90 about Z about the centre). Shaft instance shifted by the same d. Gameplay unchanged. VERIFY: drum sits at the front, spins about its own axle (not orbiting), shaft stubs visible 2px at both sides and flush with Create shafts, all 12 orientations, V (vertical axle) models, item icon.

## Previous: v0.11.0 (Stage 7, user design): Grinder Head, not yet built
User confirmed 6d works (arrows, break, extension, two-click) and spawning on belts; 5b dropped (Slowness on belts is fine). **First action next session: ask for the build result of v0.11.0 and the test results below.** The user cares most about the GRAPHIC (kitbash of Create's harvester with saw blades), orientation in any direction, shaft AND cog inputs from side or bottom, stress, damage stepping with RPM, kills dropping loot and XP as Create experience nuggets, sparks and sound.
- `block/grinder/GrinderHeadBlock extends DirectionalAxisKineticBlock implements IBE, ICogWheel`: same orientation model as Create's mechanical saw (`facing` = front with the blades, 6 directions; axle perpendicular to facing; `axis_along_first` picks which). Shafts connect on both axle ends (`hasShaftTowards`), and as a small cog (ICogWheel) a cogwheel with a parallel axis next to it (above/below/beside) drives it. Placement uses the base class (looks at adjacent shafts; sneak flips facing). Full-cube collision. Stress impact registered in common setup via `BlockStressValues.IMPACTS.register(block, BlightConfig::grinderStress)` (config `grinder.stressImpact`, default 8 per RPM).
- `GrinderHeadBlockEntity extends KineticBlockEntity`, server tick: every `grinder.hitIntervalTicks` (10) ticks, if not overstressed and |RPM| >= 16, damages living entities (not armor stands, not players unless `grinder.damagesPlayers`) in the cell in front of the head (2 blocks tall for horizontal facings). Damage: step = floor(|RPM|/16); 2.0 at step 1 (16 RPM) linear to 7.0 at step 16 (256 RPM, diamond sword), then +0.5 per further step (config `damageAt16`, `damageAt256`, `damagePerStepBeyond`). Hits use `damageSources().playerAttack(fakePlayer)` so XP and player-only drops occur; knockback is cancelled (velocity restored) and `invulnerableTime` reset so our interval rules. Sparks (CRIT particles) and `GRINDSTONE_USE` sound on each hit round.
- `GrinderService`: fake player (`FakePlayerFactory`, uuid from "blightworks:grinder"), `onExperienceDrop(LivingExperienceDropEvent)`: when the attacker is that fake player, the XP is replaced by `create:experience_nugget` items (`grinder.xpPerNugget` XP each, default 3, remainder rolls as a chance) dropped at the mob. Normal loot drops as usual at the mob position (items ride belts). No Create saw/drill/crusher credit hook yet.
- Graphics: static block models `grinder_head` (axle along X) and `grinder_head_v` (axle along Y; blockstates cannot rotate about Z), built from Create textures (`create:block/andesite_casing` frame, `create:block/brass_casing` back plate); front is north in the base models. Flywheel `GrinderHeadVisual` spins Create's `AllPartialModels.SHAFT` plus our `grinder_blades(_v)` partial (three vertical discs using `minecraft:block/stonecutter_saw`) about the axle through the block centre. Blockstate `grinder_head.json` is generated by brute force; the same search lives in `GrinderHeadBlock.modelRotation` (returns x, y, model) and the visual builds its quaternion from it (blockstate x/y are clockwise-positive). `GrinderPartials.init()` runs from the mod constructor (client) so the partials register before baking. Item model shows frame + discs.
- VERIFY in game (graphics first): (a) build; (b) model looks right in all 12 orientations, no wrong-way or inside-out frame, front = blade side; (c) discs and shaft spin together about the axle, shaft stubs stick out 2px each side and connect to Create shafts; (d) a small cog below/above/beside drives it, shafts at both ends drive it; (e) at 16 RPM a mob in front takes ~2 per hit, damage grows per 16 RPM, ~7 at 256, then +0.5 per step; (f) mobs die dropping loot and Create XP nuggets (no orbs); (g) stress impact shows in goggles and scales with RPM; (h) head on a belt line (beside a half-slab belt or at the end facing it) kills passengers; (i) the hit zone for a head one block above or beside a half-slab belt actually overlaps standing mobs.
- Known gaps: no Create saw/drill/crusher kill credit hook, no looting, no `blightworks:grinder` damage type (uses player attack), nugget drop is an item entity (the Death Silo will vacuum it later), no hover or outline preview, no ponder, recipe not added.

## Previous: v0.10.0 (Stage 6d (verified by user), user request): Create-style break, shaft arrows, belt extension; not yet built
User asked for the half-slab belt to behave like Create 6.0.10: (1) breaking any part removes the whole belt, (2) shaft placement with the arrow helper in either direction, (3) extend a belt by using the connector on its end. **First action next session: ask for the build result of v0.10.0 and the test results below.**
Reference used (Create source supplied by the user): `BeltBlock.onRemove` (cascade, no drops from the cascaded segments), `BeltSlicer.useConnector` (extend on the hovered end half, no item cost), `ShaftBlock` + `foundation/placement/PoleHelper` (arrow helper). Catnip/Ponder SOURCE is NOT in the Create zip (Maven libs); `PlacementHelpers/IPlacementHelper/PlacementOffset` signatures were taken from how Create calls them, so a compile error there is the most likely failure.
- **Break rules** (`block/low/BeltRuns`, new): a "run" = contiguous `LowBeltBlock` segments along one axis. Breaking ANY segment removes the whole run (particles, no drops from the others) and the broken segment drops the one connector via its loot table (Create: a belt costs one connector whatever its length). Breaking an END block (Low Shaft / Low Gear) removes the run(s) touching it and pops one connector per run (none for a creative break, detected in `playerWillDestroy` + same tick/pos). The other end block stays (Create keeps pulley shafts). `LowBeltBlock`, `LowShaftBlock`, `LowGearBlock` override `onRemove` (public, as `KineticBlock` does) to call `BeltRuns`. Deliberate edits wrap in `BeltRuns.suppress` (exposed as `LowBeltBlockEntity.suppressRunRules`).
- **Shaft arrows** (`block/low/LowPlacement`, new): two `PoleHelper<Axis>` helpers registered from the static initialiser of `LowShaftBlock` (like Create's `ShaftBlock`): one for holding a Low Shaft item, one for a Low Shaft with Gear item. Works when looking at EITHER end block; extends along the AXLE axis (Low Shaft: its axis; Low Gear: perpendicular to its travel axis), in the arrow direction, up to Create's `placementAssistRange`. New block orientation is set by the helper (shaft: same axle; gear: travel axis perpendicular to the axle). `useItemOn` on both blocks calls `LowPlacement.tryExtend`. ExtendoGrip extra range is not applied. Sneak or no build permission: normal behaviour.
- **Belt extension** (`LowBeltConnectorItem.tryExtend`): connector on a LOW SHAFT end that already has a belt on one side, hovering the free outer half, with the next block replaceable: the old end becomes a belt segment (facing copied from the neighbour) and a copy of the shaft is placed one block out. Free (Create does not charge for extension); length cap 32 as the two-click. The Low Shaft with Gear (drive end) is refused with a message because its vertical feed cannot move; extend from the other end. Everything else still uses the two-click behaviour (hover the inner half to select a shaft that already has a belt).
- Lang: `message.blightworks.connector_extend_gear`. `mod_version` 0.10.0.
- VERIFY in game: (a) build; (b) arrows appear when holding a Low Shaft item and looking at a Low Shaft or Low Gear, and right-click places along the axle; arrow direction picks the side; (c) break a middle segment: all segments of that belt vanish, one connector drops, both end blocks remain; (d) break an end block: the belt(s) touching it vanish and one connector per belt pops (none in creative); (e) connector on the free outer half of a Low Shaft end extends by one with the end moving out, powered rotation keeps working, and the belt still carries mobs; (f) connector on a Low Gear end shows the message; (g) two-click connect between two new shafts still works; (h) a belt between two ends in a multi-lane block: breaking one lane does not touch neighbouring lanes.
- Known limits: extension moves only Low Shaft ends; lateral axle links of the old end are lost when it becomes a segment (Create does the same); no hover outline/preview feedback for extension (Create's `BeltSlicer.tickHoveringInformation` not copied); belts of different facing sign merged by extension are not re-flipped (facing sign does not affect movement).

## Previous: v0.9.4 (fix on 6c, user report): Low Gear is one rigid axle and shows its bottom input, not yet built
User tested v0.9.3: no z-fighting; two faults on the Low Shaft with Gear. (1) No visible input on the bottom. (2) The two axle stubs turned opposite ways, so lanes could not be chained out of both sides (daylight screenshot: parallel lanes). Cause of (2), confirmed in Create's `RotationPropagator.getAxisModifier`: `LowGearBlockEntity extends GearboxBlockEntity` (done on purpose in 6a), and for a gearbox with the feed from DOWN the modifier is -1 on the north stub and +1 on the south stub. Cause of (1): `LowGearVisual` drew only the two horizontal stubs (the DOWN shaft was deliberately hidden).
- `LowGearBlockEntity` is now a plain `KineticBlockEntity` (still `BeltCarrying`; `propagateRotationTo` still only returns the belt link). Not a `DirectionalShaftHalvesBlockEntity` any more, so `getAxisModifier` is 1 for it: every connected shaft face gets ratio 1, a vertical feed turns both axle stubs the same way, and the belt direction on both sides is the same. Reversing the source reverses everything. Neighbours need no change (Low Shaft and Create shafts already use ratio 1).
- `LowGearVisual` draws a `SHAFT_HALF` on every shaft face (both horizontal stubs plus DOWN), all at the block's own speed (no per-face flips), nudged down 4/16 like the axle. The DOWN stub pokes 4/16 below the block; on top of a Create vertical shaft it overlaps that shaft's own model at the same speed.
- Behaviour change to expect: belts built against the old opposite-sign rule now move the same way on both sides; flip the source if a lane now runs backwards.
- VERIFY in game: both stubs and the DOWN stub spin the same sense; lanes chained out of both sides move the same direction; no flicker where the DOWN stub overlaps the Create shaft below; Low Shaft to Low Shaft sideways still carries rotation; the gear still takes input from a vertical Create shaft or cog below.
- Not done: item icons still show only the casing; no stress impact yet.

## Previous: v0.9.3 (6c follow-up, user request): shaft end blocks are belts too; built and tested (no z-fighting)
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
7. [done, unbuilt] Grinder Head (v0.11.0).
8. Death Silo. 9. Summoning Engine. 10. Art/audio/recipes. 11. Performance pass.
