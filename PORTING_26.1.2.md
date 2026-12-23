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

## Back since 1.3.0.5

Everything the first 26.1.2 build had switched off works again, now that creating-minamalism has the parts:

- Grinder Head on contraptions (`GrinderMovementBehaviour`): kills go into the contraption's storage. Drawn by
  `GrinderActorVisual` (Flywheel) or `GrinderMovementRender`; Slagworks has no actor visuals, its jar uses the renderer
  (lines ending in `// create-only` are left out of the Slagworks sources).
- Low Belts move as one piece on contraptions (`LowBeltContraptions`).
- Ponder scenes (`client/ponder`), Extendo Grip placement range (`LowPlacement`).
- Flywheel visuals (`client/visual`), rewritten on the port's `KineticBlockEntityVisual`; the renderers draw when
  Flywheel is off. No network / overstress tint (the port has none).

Client check without a window: `tools/visual_test.sh` (screenshots with and without Flywheel, plays every Ponder scene).

## Changed

- Rendering: the four block entity renderers use 26.1's extract -> render state -> submit, with the port's
  `SuperByteBuffer` / `CachedBuffers`.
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
