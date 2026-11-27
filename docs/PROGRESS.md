# PROGRESS / HANDOFF

**Read first in a new session:** this file, then `docs/design/blightworks-design.md` (§13 build order, §4-5 specs).
Legacy mechanics reference: `docs/design/cursed-evil-behavior-spec.md`. `cursed-foundry-mod-design.md` is superseded.
Working rule: each stage is small, ends with a zip, and stops to ask permission before the next one.
Bump `mod_version` in `gradle.properties` on any major change.

## Current: Stage 1 DONE (v0.1.0), UNVERIFIED BY GRADLE
Written in a sandbox with no network, so `./gradlew build` has **not been run**. API calls were checked by hand
against the supplied decompiled MC/NeoForge sources (Block codec, DeferredRegister.Blocks/Items, LivingDropsEvent,
ItemStack.consume, InteractionResult.sidedSuccess, Player.mayUseItemAt, ModConfigSpec).
**First action next session: run `./gradlew build` and fix any compile error before adding anything.**

### Files
- `Blightworks.java` entry; registers blocks/items/tab/config, hooks `WitherbileDrops` on the game bus.
- `registry/` ModBlocks, ModItems, ModCreativeTabs, ModTags.
- `block/GraveLoamBlock` (decay property, codec, no logic yet). `item/WitherbileItem` (convert + consume + mayUseItemAt).
- `event/WitherbileDrops` (live config chance, no kill-by-player requirement). `config/BlightConfig` (SERVER).
- Data: loot table, tags (block + entity_type), shovel tag. Assets: blockstate, models, lang, generated placeholder PNGs.

### Known gaps / notes
- Loam is not yet in `#minecraft:dirt` (design wants it; done in Stage 2).
- Placeholder textures are procedurally generated; replace later.
- No particles on Witherbile use yet (design 4.1 mentions a few).
- Create is NOT a dependency yet; `build.gradle` and `neoforge.mods.toml` have commented placeholders.

## Roadmap (each = one small zip + permission check)
1. [done] Skeleton, Witherbile, Grave Loam, config, docs.
2. Grave Loam behavior: add to `#minecraft:dirt`, darkness-gated slow spread, burst cascade, decay reach (legacy spec 5.2).
3. Spawn pipeline on bare loam (design 5.1): SPAWNER type, toggle config, blacklist tag, loose-mob cap, blighted attachment + 600-tick lifetime.
4. Add Create dependency (maven.createmod.net, Create 6.0.11, Flywheel 1.0.7, Ponder 1.0.92, Registrate); verify compile only.
5. Cogtread Belt, fixed test speed, entity carrying; then cargo state (NoAI, uncounted, sunburn immunity).
6. Kinetic belt (drive stub, RPM speed, scrolling tread).
7. Grinder Head + fake-player kill credit.
8. Death Silo. 9. Summoning Engine. 10. Art/audio/recipes. 11. Performance pass.
