package dev.blightworks.devtest;

import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.level.GameType;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.InteractionHand;
import net.minecraft.network.chat.Component;
import net.minecraft.core.component.DataComponents;
import dev.blightworks.display.BlightDisplaySources;
import dev.blightworks.block.grinder.MobFilter;
import dev.blightworks.block.grinder.GrinderMountedStorage;
import dev.blightworks.block.grinder.GrinderFilterSlot;
import dev.blightworks.blight.BlightService;
import com.simibubi.create.foundation.blockEntity.behaviour.filtering.FilteringBehaviour;
import com.simibubi.create.content.redstone.nixieTube.NixieTubeBlockEntity;
import com.simibubi.create.content.redstone.displayLink.target.DisplayTargetStats;
import com.simibubi.create.content.redstone.displayLink.DisplayLinkContext;
import com.simibubi.create.content.redstone.displayLink.DisplayLinkBlockEntity;
import com.simibubi.create.content.logistics.filter.FilterItemStack;
import com.simibubi.create.api.contraption.storage.item.MountedItemStorage;
import com.simibubi.create.api.behaviour.display.DisplaySource;
import com.simibubi.create.AllDataComponents;
import com.simibubi.create.content.contraptions.AbstractContraptionEntity;
import com.simibubi.create.content.contraptions.Contraption;
import com.simibubi.create.content.contraptions.bearing.MechanicalBearingBlockEntity;
import com.simibubi.create.content.kinetics.motor.CreativeMotorBlockEntity;
import dev.blightworks.Blightworks;
import dev.blightworks.block.grinder.GrinderHeadBlock;
import dev.blightworks.block.grinder.GrinderHeadBlockEntity;
import dev.blightworks.block.low.LowBeltBlock;
import dev.blightworks.registry.ModBlocks;
import java.io.IOException;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.FunctionGameTestInstance;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.TestData;
import net.minecraft.gametest.framework.TestEnvironmentDefinition;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Dev-only server tests ({@code runGameTestServer}, {@code runSlagworksGameTestServer}); left out of the jars. Wired by
 * reflection from {@link Blightworks} when {@code -Dblightworks.playtest=true}.
 */
public final class Playtests {
    private static final DeferredRegister<Consumer<GameTestHelper>> FUNCTIONS =
            DeferredRegister.create(Registries.TEST_FUNCTION, Blightworks.MODID);
    private static final org.slf4j.Logger LOG = com.mojang.logging.LogUtils.getLogger();
    private static final Map<String, Consumer<GameTestHelper>> TESTS = new LinkedHashMap<>();

    public static void init(IEventBus modBus) {
        TESTS.put("recipes_load", Playtests::recipesLoad);
        TESTS.put("grinder_kills_and_stores", Playtests::grinderKillsAndStores);
        TESTS.put("low_shaft_carries_power", Playtests::lowShaftCarriesPower);
        TESTS.put("grinder_on_contraption", Playtests::grinderOnContraption);
        TESTS.put("low_belt_moves_as_one", Playtests::lowBeltMovesAsOne);
        TESTS.put("mob_filter_reads_items", Playtests::mobFilterReadsItems);
        TESTS.put("grinder_filter_spares_others", Playtests::grinderFilterSparesOthers);
        TESTS.put("grinder_carries_own_storage", Playtests::grinderCarriesOwnStorage);
        TESTS.put("display_link_reads_grinder", Playtests::displayLinkReadsGrinder);
        TESTS.forEach((name, fn) -> FUNCTIONS.register(name, () -> fn));
        FUNCTIONS.register(modBus);
        modBus.addListener(Playtests::register);
    }

    private static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(Blightworks.MODID, path);
    }

    private static void register(RegisterGameTestsEvent e) {
        var env = e.registerEnvironment(id("default"), new TestEnvironmentDefinition.AllOf(List.of()));
        TESTS.forEach((name, fn) -> e.registerTest(id(name), new FunctionGameTestInstance(
                ResourceKey.create(Registries.TEST_FUNCTION, id(name)),
                new TestData<>(env, id("gametest/playground"), 300, 0, true))));
    }

    /** Every recipe file parsed, i.e. all its ingredient ids exist in the Create this jar runs on. */
    private static void recipesLoad(GameTestHelper h) {
        List<String> missing = new ArrayList<>();
        var manager = h.getLevel().getServer().getResourceManager();
        var files = manager.listResources("recipe", f -> f.getNamespace().equals(Blightworks.MODID)
                && f.getPath().endsWith(".json"));
        h.assertTrue(!files.isEmpty(), "no recipe files found");
        for (Identifier file : files.keySet()) {
            String name = file.getPath().substring("recipe/".length(), file.getPath().length() - ".json".length());
            if (h.getLevel().recipeAccess().byKey(ResourceKey.create(Registries.RECIPE, id(name))).isEmpty()) {
                missing.add(name);
            }
        }
        h.assertTrue(missing.isEmpty(), "recipes not loaded: " + missing);
        h.succeed();
    }

    private static void motor(GameTestHelper h, BlockPos pos, Direction facing, int rpm) {
        BlockState motor = BuiltInRegistries.BLOCK.getValue(
                Identifier.fromNamespaceAndPath("create", "creative_motor")).defaultBlockState();
        h.setBlock(pos, motor.setValue(BlockStateProperties.FACING, facing));
        h.runAfterDelay(2, () -> ((CreativeMotorBlockEntity) h.getLevel().getBlockEntity(h.absolutePos(pos)))
                .generatedSpeed.setValue(rpm));
    }

    private static void grinderKillsAndStores(GameTestHelper h) {
        BlockPos head = new BlockPos(3, 2, 3);
        h.setBlock(head, ModBlocks.GRINDER_HEAD.get().defaultBlockState()
                .setValue(GrinderHeadBlock.AXIS, Direction.Axis.X));
        motor(h, head.west(), Direction.EAST, 256);
        h.setBlock(head.north().below(), net.minecraft.world.level.block.Blocks.STONE);
        h.runAfterDelay(10, () -> h.spawnWithNoFreeWill(EntityType.CHICKEN, head.north()));
        h.succeedWhen(() -> {
            GrinderHeadBlockEntity be = (GrinderHeadBlockEntity) h.getLevel().getBlockEntity(h.absolutePos(head));
            h.assertTrue(Math.abs(be.getSpeed()) == 256, "head not turning: " + be.getSpeed());
            var stored = be.extractOnlyHandler();
            int meat = 0;
            for (int i = 0; i < stored.size(); i++) {
                meat += stored.getResource(i).is(net.minecraft.world.item.Items.CHICKEN) ? stored.getAmountAsInt(i) : 0;
            }
            LOG.info("stored chicken {}", meat);
            h.assertTrue(meat > 0, "no loot stored; mobs " + h.getLevel().getEntitiesOfClass(
                    net.minecraft.world.entity.LivingEntity.class, h.getBounds()) + ", dropped " + h.getLevel()
                    .getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, h.getBounds()));
        });
    }

    private static void lowShaftCarriesPower(GameTestHelper h) {
        BlockPos shaft = new BlockPos(3, 2, 3);
        h.setBlock(shaft, ModBlocks.LOW_SHAFT.get().defaultBlockState()
                .setValue(BlockStateProperties.HORIZONTAL_AXIS, Direction.Axis.X));
        motor(h, shaft.west(), Direction.EAST, 64);
        h.setBlock(shaft.east(), ModBlocks.GRINDER_HEAD.get().defaultBlockState()
                .setValue(GrinderHeadBlock.AXIS, Direction.Axis.X));
        h.succeedWhen(() -> {
            var be = (GrinderHeadBlockEntity) h.getLevel().getBlockEntity(h.absolutePos(shaft.east()));
            h.assertTrue(Math.abs(be.getSpeed()) == 64, "no power through the low shaft: " + be.getSpeed());
        });
    }

    private static BlockState create(String path) {
        return BuiltInRegistries.BLOCK.getValue(Identifier.fromNamespaceAndPath("create", path)).defaultBlockState();
    }

    /** A bearing facing up at {@code pos}, driven from below, assembled after 5 ticks. */
    private static void bearing(GameTestHelper h, BlockPos pos, int rpm) {
        h.setBlock(pos, create("mechanical_bearing").setValue(BlockStateProperties.FACING, Direction.UP));
        motor(h, pos.below(), Direction.UP, rpm);
        h.runAfterDelay(5, () -> ((MechanicalBearingBlockEntity) h.getLevel().getBlockEntity(h.absolutePos(pos)))
                .assemble());
    }

    private static Contraption contraption(GameTestHelper h) {
        var found = h.getLevel().getEntitiesOfClass(AbstractContraptionEntity.class, h.getBounds().inflate(2));
        h.assertTrue(found.size() == 1, "contraptions: " + found.size());
        return found.get(0).getContraption();
    }

    /** Bearing > chest > Grinder Head on the chest's side: the head comes along unglued, kills, and fills the chest. */
    private static void grinderOnContraption(GameTestHelper h) {
        BlockPos bearing = new BlockPos(3, 3, 3);
        BlockPos chest = bearing.above();
        h.setBlock(chest, net.minecraft.world.level.block.Blocks.CHEST);
        h.setBlock(chest.east(), ModBlocks.GRINDER_HEAD.get().defaultBlockState()
                .setValue(GrinderHeadBlock.AXIS, Direction.Axis.Z).setValue(GrinderHeadBlock.SUPPORT, Direction.WEST));
        h.setBlock(bearing.west(), net.minecraft.world.level.block.Blocks.STONE);
        bearing(h, bearing, 16);
        h.runAfterDelay(10, () -> h.spawnWithNoFreeWill(EntityType.CHICKEN, chest.west()));
        h.succeedWhen(() -> {
            Contraption c = contraption(h);
            h.assertTrue(c.getBlocks().size() == 2, "blocks on the contraption: " + c.getBlocks().keySet());
            var items = c.getStorage().getAllItems();
            int meat = 0;
            for (int i = 0; i < items.getSlots(); i++) {
                meat += items.getStackInSlot(i).is(net.minecraft.world.item.Items.CHICKEN)
                        ? items.getStackInSlot(i).getCount() : 0;
            }
            h.assertTrue(meat > 0, "no loot in the contraption's chest; mobs " + h.getLevel().getEntitiesOfClass(
                    net.minecraft.world.entity.animal.chicken.Chicken.class, h.getBounds()));
        });
    }

    /** A bearing under one end of a Low Belt takes the segment and the far end along. */
    private static void lowBeltMovesAsOne(GameTestHelper h) {
        BlockPos bearing = new BlockPos(2, 3, 3);
        BlockState end = ModBlocks.LOW_SHAFT.get().defaultBlockState()
                .setValue(BlockStateProperties.HORIZONTAL_AXIS, Direction.Axis.Z);
        h.setBlock(bearing.above(), end);
        h.setBlock(bearing.above().east(), ModBlocks.LOW_BELT.get().defaultBlockState()
                .setValue(LowBeltBlock.FACING, Direction.EAST));
        h.setBlock(bearing.above().east(2), end);
        bearing(h, bearing, 16);
        h.succeedWhen(() -> {
            int blocks = contraption(h).getBlocks().size();
            h.assertTrue(blocks == 3, "belt blocks moved: " + blocks);
        });
    }

    private static ItemStack tag(String name) {
        ItemStack stack = new ItemStack(Items.NAME_TAG);
        stack.set(DataComponents.CUSTOM_NAME, Component.literal(name));
        return stack;
    }

    private static ItemStack list(boolean deny, ItemStack... entries) {
        ItemStack stack = new ItemStack(BuiltInRegistries.ITEM.getValue(
                Identifier.fromNamespaceAndPath("create", "filter")));
        stack.set(AllDataComponents.FILTER_ITEMS, ItemContainerContents.fromItems(List.of(entries)));
        stack.set(AllDataComponents.FILTER_ITEMS_BLACKLIST, deny);
        return stack;
    }

    private static void mobFilterReadsItems(GameTestHelper h) {
        var chicken = h.spawnWithNoFreeWill(EntityType.CHICKEN, new BlockPos(2, 2, 2));
        var pig = h.spawnWithNoFreeWill(EntityType.PIG, new BlockPos(5, 2, 5));
        pig.setCustomName(Component.literal("Bessie"));
        record Case(String what, ItemStack filter, boolean chicken, boolean pig) {}
        for (Case c : List.of(
                new Case("nothing", ItemStack.EMPTY, true, true),
                new Case("chicken egg", new ItemStack(Items.CHICKEN_SPAWN_EGG), true, false),
                new Case("tag Chicken", tag("Chicken"), true, false),
                new Case("tag minecraft:pig", tag("minecraft:pig"), false, true),
                new Case("tag bessie", tag("bessie"), false, true),
                new Case("tag Blighted", tag("Blighted"), false, false),
                new Case("allow egg and tag", list(false, new ItemStack(Items.CHICKEN_SPAWN_EGG), tag("Pig")), true, true),
                new Case("allow one", list(false, tag("Pig")), false, true),
                new Case("deny one", list(true, tag("Pig")), true, false))) {
            FilterItemStack filter = FilterItemStack.of(c.filter);
            h.assertTrue(MobFilter.allows(filter, chicken) == c.chicken, c.what + ": chicken");
            h.assertTrue(MobFilter.allows(filter, pig) == c.pig, c.what + ": pig");
            h.assertTrue(c.filter.isEmpty() || MobFilter.accepts(c.filter), c.what + ": refused");
        }
        h.assertTrue(!MobFilter.accepts(new ItemStack(Items.DIRT)), "takes dirt");
        h.assertTrue(!MobFilter.accepts(new ItemStack(Items.NAME_TAG)), "takes a blank name tag");
        h.succeed();
    }

    private static GrinderHeadBlockEntity head(GameTestHelper h, BlockPos pos) {
        return (GrinderHeadBlockEntity) h.getLevel().getBlockEntity(h.absolutePos(pos));
    }

    private static int storedChicken(GrinderHeadBlockEntity head) {
        return head.loot().stream().filter(l -> l.item() == Items.CHICKEN)
                .mapToInt(GrinderHeadBlockEntity.LootCount::count).sum();
    }

    /** A survival player sets the filter by clicking the slot; then only the chicken dies. */
    private static void grinderFilterSparesOthers(GameTestHelper h) {
        BlockPos pos = new BlockPos(3, 2, 3);
        h.setBlock(pos, ModBlocks.GRINDER_HEAD.get().defaultBlockState()
                .setValue(GrinderHeadBlock.AXIS, Direction.Axis.X));
        motor(h, pos.west(), Direction.EAST, 256);
        for (BlockPos floor : List.of(pos.north(), pos.south())) {
            h.setBlock(floor.below(), net.minecraft.world.level.block.Blocks.STONE);
        }
        BlockPos at = h.absolutePos(pos);
        var player = h.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, tag("Chicken"));
        Vec3 slot = new GrinderFilterSlot().fromSide(Direction.EAST)
                .getLocalOffset(h.getLevel(), at, h.getBlockState(pos)).add(Vec3.atLowerCornerOf(at));
        var click = new PlayerInteractEvent.RightClickBlock(player, InteractionHand.MAIN_HAND, at,
                new BlockHitResult(slot, Direction.EAST, at, false));
        NeoForge.EVENT_BUS.post(click);
        // the client answers a server-side click with a packet; without a client, apply the click itself
        FilteringBehaviour filtering = head(h, pos).getBehaviour(FilteringBehaviour.TYPE);
        h.assertTrue(click.isCanceled(), "the slot did not take the click at " + slot);
        filtering.onShortInteract(player, InteractionHand.MAIN_HAND, Direction.EAST, click.getHitVec());
        h.assertTrue(filtering.getFilter().is(Items.NAME_TAG), "filter: " + filtering.getFilter());
        h.runAfterDelay(10, () -> {
            h.spawnWithNoFreeWill(EntityType.CHICKEN, pos.north());
            h.spawnWithNoFreeWill(EntityType.PIG, pos.south());
        });
        h.runAfterDelay(70, () -> {
            h.assertTrue(head(h, pos).kills() == 1, "kills: " + head(h, pos).kills());
            h.assertEntityPresent(EntityType.PIG);
            h.assertEntityNotPresent(EntityType.CHICKEN);
            h.succeed();
        });
    }

    /** No chest on the contraption: a full turn kills the chicken, spares the pig, and the block keeps the loot after. */
    private static void grinderCarriesOwnStorage(GameTestHelper h) {
        BlockPos bearing = new BlockPos(3, 3, 3);
        BlockPos arm = bearing.above();
        h.setBlock(arm, net.minecraft.world.level.block.Blocks.OAK_PLANKS);
        h.setBlock(arm.east(), ModBlocks.GRINDER_HEAD.get().defaultBlockState()
                .setValue(GrinderHeadBlock.AXIS, Direction.Axis.Z).setValue(GrinderHeadBlock.SUPPORT, Direction.WEST));
        head(h, arm.east()).getBehaviour(FilteringBehaviour.TYPE).setFilter(tag("chicken"));
        head(h, arm.east()).store(new ItemStack(Items.BONE, 3));
        h.setBlock(bearing.west(), net.minecraft.world.level.block.Blocks.STONE);
        h.setBlock(bearing.north(), net.minecraft.world.level.block.Blocks.STONE);
        bearing(h, bearing, 16);
        h.runAfterDelay(10, () -> {
            h.spawnWithNoFreeWill(EntityType.CHICKEN, arm.west());
            h.spawnWithNoFreeWill(EntityType.PIG, arm.north());
        });
        h.runAfterDelay(150, () -> {
            var storages = contraption(h).getStorage().getAllItemStorages().values();
            h.assertTrue(storages.size() == 1 && storages.iterator().next() instanceof GrinderMountedStorage,
                    "storages: " + storages);
            GrinderMountedStorage own = (GrinderMountedStorage) storages.iterator().next();
            h.assertTrue(own.kills() == 1, "kills on the move: " + own.kills());
            h.assertTrue(own.insertItem(0, new ItemStack(Items.DIRT), true).getCount() == 1, "takes foreign items");
            h.assertEntityPresent(EntityType.PIG);
            var ops = h.getLevel().registryAccess().createSerializationContext(net.minecraft.nbt.NbtOps.INSTANCE);
            var saved = MountedItemStorage.CODEC.encodeStart(ops, own).getOrThrow();
            var loaded = (GrinderMountedStorage) MountedItemStorage.CODEC.parse(ops, saved).getOrThrow();
            h.assertTrue(loaded.kills() == 1 && loaded.getSlots() == own.getSlots()
                    && loaded.getStackInSlot(0).getCount() == 3, "not saved with the contraption: " + saved);
            ((MechanicalBearingBlockEntity) h.getLevel().getBlockEntity(h.absolutePos(bearing))).disassemble();
        });
        h.runAfterDelay(155, () -> {
            List<GrinderHeadBlockEntity> heads = new ArrayList<>();
            for (BlockPos p : BlockPos.betweenClosed(arm.offset(-1, 0, -1), arm.offset(1, 0, 1))) {
                if (h.getLevel().getBlockEntity(h.absolutePos(p)) instanceof GrinderHeadBlockEntity head) {
                    heads.add(head);
                }
            }
            h.assertTrue(heads.size() == 1, "heads put back: " + heads.size());
            GrinderHeadBlockEntity head = heads.get(0);
            h.assertTrue(head.kills() == 1, "kills after: " + head.kills());
            h.assertTrue(storedChicken(head) > 0, "loot after: " + head.loot());
            h.assertTrue(head.loot().stream().anyMatch(l -> l.item() == Items.BONE && l.count() == 3),
                    "what was in it before: " + head.loot());
            h.succeed();
        });
    }

    /** Display Link on a head: kills to a nixie tube; the loot list and the blighted count as text. */
    private static void displayLinkReadsGrinder(GameTestHelper h) {
        BlockPos pos = new BlockPos(3, 2, 3);
        BlockPos link = pos.above();
        BlockPos nixie = pos.west(3);
        h.setBlock(pos, ModBlocks.GRINDER_HEAD.get().defaultBlockState()
                .setValue(GrinderHeadBlock.AXIS, Direction.Axis.X));
        motor(h, pos.west(), Direction.EAST, 256);
        h.setBlock(link, create("display_link").setValue(BlockStateProperties.FACING, Direction.UP));
        h.setBlock(nixie, create("nixie_tube"));
        h.setBlock(pos.north().below(), net.minecraft.world.level.block.Blocks.STONE);
        List<DisplaySource> sources = DisplaySource.getAll(h.getLevel(), h.absolutePos(pos));
        h.assertTrue(sources.size() == 3, "sources: " + sources.stream().map(s -> s.getName().getString()).toList());
        h.runAfterDelay(10, () -> {
            h.spawnWithNoFreeWill(EntityType.CHICKEN, pos.north());
            var zombie = EntityType.ZOMBIE.create(h.getLevel(), net.minecraft.world.entity.EntitySpawnReason.COMMAND);
            zombie.setNoAi(true);
            zombie.setPos(h.absoluteVec(new Vec3(6.5, 2, 6.5)));
            BlightService.markLoose(zombie, h.getLevel());
            h.getLevel().addFreshEntity(zombie);
        });
        h.runAfterDelay(50, () -> {
            var be = (DisplayLinkBlockEntity) h.getLevel().getBlockEntity(h.absolutePos(link));
            be.activeSource = BlightDisplaySources.KILLS.get();
            be.target(h.absolutePos(nixie));
            be.updateGatheredData();
            var context = new DisplayLinkContext(h.getLevel(), be);
            var stats = new DisplayTargetStats(4, 20, null);
            String loot = BlightDisplaySources.LOOT.get().provideText(context, stats).stream()
                    .map(Component::getString).toList().toString();
            h.assertTrue(loot.contains("Raw Chicken"), "loot: " + loot);
            String blighted = BlightDisplaySources.BLIGHTED.get().provideText(context, stats).get(0).getString();
            h.assertTrue(Integer.parseInt(blighted) >= 1, "blighted: " + blighted);
        });
        h.runAfterDelay(60, () -> {
            var tube = (NixieTubeBlockEntity) h.getLevel().getBlockEntity(h.absolutePos(nixie));
            h.assertTrue(tube.getFullText().getString().contains("1"), "tube: " + tube.getFullText().getString());
            h.succeed();
        });
    }

    private Playtests() {}
}
