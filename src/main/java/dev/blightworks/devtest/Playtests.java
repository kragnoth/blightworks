package dev.blightworks.devtest;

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

    private Playtests() {}
}
