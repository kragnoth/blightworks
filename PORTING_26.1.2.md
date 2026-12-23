# Blightworks on 26.1.2 (branch `mc26.1.2`)

Ported from `main` (1.21.1, Create 6.0.10) with creating-minamalism's modkit (`modkit convert` + rules, then by hand).
Create here is [creating-minamalism](https://github.com/kragnoth/creating-minamalism), built from source through
`includeBuild` (settings.gradle). Needs creating-minamalism `main` at `456439e` or later (addon API):
`BlockStressValues.IMPACTS`, `TooltipModifier` / `ItemDescription`, `AllPartialModels.Partial.of`, bracket textures.

## Two jars: Create and Slagworks

`./gradlew assemble` builds `blightworks-26.1.2-<version>.jar` (needs creating-minamalism, mod id `create`,
`[6.0.11.1,6.0.12)`) and, when `../slagworks` exists, `blightworks-slagworks-26.1.2-<version>.jar` (needs Slagworks).
Both come from the same sources: the build rewrites Create's package and ids to Slagworks'. Write code against Create
only. Install one of the two, they share the mod id.

Server tests (no window): `./gradlew runGameTestServer runSlagworksGameTestServer --parallel --configuration-cache`.

## Switched off (code kept in `src/disabled/java`, not compiled)

| Feature | Why | Back on when |
|---|---|---|
| Grinder Head on contraptions (bearings, gantries, trains; drops into contraption storage) and Low Belts moving as one piece on contraptions | creating-minamalism has no contraptions yet | contraptions land there: move `src/disabled/java` back, call `LowBeltContraptions.register()` and `GrinderContraptionSupport.registerContraptionSupport()` in common setup (see `Blightworks`) |
| Ponder scenes | creating-minamalism has no Ponder | Ponder is ported |
| Extendo Grip bonus to placement range | no Extendo Grip in creating-minamalism | it is ported (`LowPlacement`, see 1.21.1) |

## Changed

- Rendering: no Flywheel. The four block entity renderers (Low Shaft, Low Shaft with Gear, Low Belt, Grinder Head) use
  26.1's extract -> render state -> submit, with the port's `SuperByteBuffer` / `CachedBuffers`; same pieces, transforms
  and belt scroll as the old fallback renderers. The Flywheel visuals are gone (see `main` for them).
- Grinder Head storage: NeoForge transfer API (`ItemStacksResourceHandler`); funnels / chutes / hoppers get an
  extract-only `ResourceHandler<ItemResource>`. Still grows to the configured slot count on load, never shrinks.
- Blocks: `onRemove` -> `affectNeighborsAfterRemoval` (belt runs still break as one); light blocking via
  `getLightDampening(state)`.
- Blight Lens / Lensed Goggles: `equippable(HEAD)` item property instead of `Equipable`; Curios renderer on Curios 15
  (submit-based). Lens overlay draws its tooltip directly (`GuiGraphicsExtractor.tooltip`).
- Lensed Goggles worn model: vanilla `minecraft:composite` item model (Create goggles + lens) in the item
  definition; the old `neoforge:composite` block model failed to bake on 26.1.2, which turned the whole item
  into the missing texture (head and inventory).
- Spawning: `WeightedList` / `Weighted` spawn pools; the blacklist tag is checked on the entity type's holder.
- Blighted attachment saves through a `MapCodec` (same fields).
- Optional compat compiles against Jade 26.1.12 and Curios 15.0.1+26.1.2. Tarbound drops stay behind `isLoaded`.
- Jar name carries the Minecraft version (`blightworks-26.1.2-<version>.jar`).
