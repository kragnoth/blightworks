package dev.blightworks.devtest;

import com.simibubi.create.content.contraptions.AbstractContraptionEntity;
import com.simibubi.create.content.contraptions.bearing.MechanicalBearingBlockEntity;
import com.simibubi.create.content.contraptions.glue.SuperGlueEntity;
import dev.blightworks.block.grinder.GrinderHeadBlock;
import dev.blightworks.block.grinder.GrinderHeadBlockEntity;
import dev.blightworks.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.storage.TagValueOutput;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.transaction.Transaction;

import java.util.Map;
import java.util.function.Consumer;

/**
 * The Grinder Head's storage on a contraption, seen only from outside: blocks' item capabilities, hoppers, a chest and
 * a player. Nothing here names Create's storage classes, so it holds whatever they are built on.
 */
final class StoragePlaytests {
    private static final BlockPos BEARING = new BlockPos(6, 3, 6);
    private static final BlockPos HUB = BEARING.above();

    static void add(Map<String, Consumer<GameTestHelper>> tests) {
        tests.put("storage_interface_empties_moving_head", StoragePlaytests::interfaceEmptiesMovingHead);
        tests.put("storage_survives_reload", StoragePlaytests::survivesReload);
        tests.put("storage_overflows_into_chest", StoragePlaytests::overflowsIntoChest);
        tests.put("storage_emptied_by_hand", StoragePlaytests::emptiedByHand);
    }

    private static int count(GameTestHelper h, BlockPos pos, Item item) {
        ResourceHandler<ItemResource> items = h.getLevel().getCapability(Capabilities.Item.BLOCK, h.absolutePos(pos), null);
        h.assertTrue(items != null, "no item storage at " + pos + ": " + h.getBlockState(pos));
        int found = 0;
        for (int i = 0; i < items.size(); i++) {
            found += items.getResource(i).is(item) ? items.getAmountAsInt(i) : 0;
        }
        return found;
    }

    private static int total(GameTestHelper h, BlockPos pos) {
        ResourceHandler<ItemResource> items = h.getLevel().getCapability(Capabilities.Item.BLOCK, h.absolutePos(pos), null);
        int found = 0;
        for (int i = 0; items != null && i < items.size(); i++) {
            found += items.getAmountAsInt(i);
        }
        return found;
    }

    private static AbstractContraptionEntity entity(GameTestHelper h) {
        var found = h.getLevel().getEntitiesOfClass(AbstractContraptionEntity.class, h.getBounds());
        h.assertTrue(found.size() == 1, "contraptions: " + found.size());
        return found.getFirst();
    }

    private static GrinderHeadBlockEntity head(GameTestHelper h, BlockPos pos) {
        return (GrinderHeadBlockEntity) h.getLevel().getBlockEntity(h.absolutePos(pos));
    }

    /** Three bones in a head on the hub's east side, and stone for a chicken on the other. */
    private static GrinderHeadBlockEntity build(GameTestHelper h) {
        h.setBlock(HUB.east(), ModBlocks.GRINDER_HEAD.get().defaultBlockState()
                .setValue(GrinderHeadBlock.AXIS, Direction.Axis.Z).setValue(GrinderHeadBlock.SUPPORT, Direction.WEST));
        h.setBlock(BEARING.west(), Blocks.STONE);
        GrinderHeadBlockEntity head = head(h, HUB.east());
        head.setUpgrades(Playtests.FULL);
        head.store(new ItemStack(Items.BONE, 3));
        return head;
    }

    private static void spawn(GameTestHelper h, int at) {
        h.runAfterDelay(at, () -> h.spawnWithNoFreeWill(EntityType.CHICKEN, HUB.west()));
    }

    private static void assertEaten(GameTestHelper h) {
        h.assertEntityNotPresent(EntityType.CHICKEN);
        h.assertTrue(h.getLevel().getEntitiesOfClass(ItemEntity.class, h.getBounds()).isEmpty(), "loot fell on the ground");
    }

    private static void disassemble(GameTestHelper h) {
        ((MechanicalBearingBlockEntity) h.getLevel().getBlockEntity(h.absolutePos(BEARING))).disassemble();
    }

    private static BlockPos placedHead(GameTestHelper h) {
        for (Direction side : Direction.Plane.HORIZONTAL) {
            if (h.getBlockState(HUB.relative(side)).is(ModBlocks.GRINDER_HEAD.get())) {
                return HUB.relative(side);
            }
        }
        throw h.assertionException("the head was not put back");
    }

    /** Hopper under the interface: gets kills and old contents, and nothing can be put in on the way. */
    private static void interfaceEmptiesMovingHead(GameTestHelper h) {
        BlockPos station = HUB.above().north(3);
        BlockPos hopper = station.below();
        BlockPos power = station.above();
        h.setBlock(HUB, Blocks.OAK_PLANKS);
        h.setBlock(HUB.above(), Blocks.OAK_PLANKS);
        build(h);
        var psi = Playtests.create("portable_storage_interface");
        h.setBlock(HUB.above().north(), psi.setValue(BlockStateProperties.FACING, Direction.NORTH));
        h.setBlock(power, Blocks.REDSTONE_BLOCK);
        h.setBlock(station, psi.setValue(BlockStateProperties.FACING, Direction.SOUTH));
        h.setBlock(hopper, Blocks.HOPPER);
        h.getLevel().addFreshEntity(new SuperGlueEntity(h.getLevel(),
                SuperGlueEntity.span(h.absolutePos(HUB), h.absolutePos(HUB.above().north()))));
        Playtests.bearing(h, BEARING, 16);
        spawn(h, 10);
        h.runAfterDelay(160, () -> {
            assertEaten(h);
            h.assertTrue(entity(h).getContraption().getBlocks().size() == 4,
                    "blocks: " + entity(h).getContraption().getBlocks().keySet());
            h.assertTrue(total(h, hopper) == 0, "the powered interface let items through");
            h.setBlock(power, Blocks.AIR);
        });
        boolean[] tried = new boolean[1];
        h.onEachTick(() -> {
            var inside = h.getLevel().getCapability(Capabilities.Item.BLOCK, h.absolutePos(station), null);
            if (inside == null || total(h, station) == 0 || tried[0]) {
                return;
            }
            tried[0] = true;
            try (Transaction transaction = Transaction.openRoot()) {
                h.assertTrue(inside.insert(ItemResource.of(Items.DIRT), 1, transaction) == 0, "the head took dirt");
            }
        });
        h.runAfterDelay(460, () -> {
            h.assertTrue(tried[0], "the interfaces never met");
            h.assertTrue(count(h, hopper, Items.BONE) == 3 && count(h, hopper, Items.CHICKEN) > 0, "hopper got "
                    + count(h, hopper, Items.BONE) + " bones, " + count(h, hopper, Items.CHICKEN) + " chicken");
            disassemble(h);
        });
        h.runAfterDelay(465, () -> {
            BlockPos head = placedHead(h);
            h.assertTrue(head(h, head).kills() == 1, "kills: " + head(h, head).kills());
            h.assertTrue(total(h, head) == 0, "items came back: " + total(h, head));
            h.assertTrue(count(h, hopper, Items.BONE) == 3, "bones: " + count(h, hopper, Items.BONE));
            h.succeed();
        });
    }

    /** One kill before the entity is saved and loaded, one after; the placed head keeps it all and a hopper drains it. */
    private static void survivesReload(GameTestHelper h) {
        h.setBlock(HUB, Blocks.OAK_PLANKS);
        build(h);
        Playtests.bearing(h, BEARING, 16);
        spawn(h, 10);
        h.runAfterDelay(120, () -> {
            assertEaten(h);
            var level = h.getLevel();
            var old = entity(h);
            var out = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, level.registryAccess());
            h.assertTrue(old.save(out), "not saved");
            old.remove(Entity.RemovalReason.UNLOADED_TO_CHUNK);
            Entity loaded = EntityType.loadEntityRecursive(out.buildResult(), level, EntitySpawnReason.LOAD, e -> e);
            h.assertTrue(loaded != null && level.addFreshEntity(loaded), "not loaded");
        });
        spawn(h, 130);
        h.runAfterDelay(250, () -> {
            assertEaten(h);
            disassemble(h);
        });
        int[] stored = new int[1];
        h.runAfterDelay(255, () -> {
            BlockPos head = placedHead(h);
            stored[0] = total(h, head);
            h.assertTrue(head(h, head).kills() == 2, "kills: " + head(h, head).kills());
            h.assertTrue(head(h, head).upgrades().equals(Playtests.FULL), "upgrades: " + head(h, head).upgrades());
            h.assertTrue(count(h, head, Items.BONE) == 3 && count(h, head, Items.CHICKEN) >= 2, "stored "
                    + count(h, head, Items.BONE) + " bones, " + count(h, head, Items.CHICKEN) + " chicken");
            h.setBlock(head.below(), Blocks.HOPPER);
        });
        h.runAfterDelay(260, () -> h.succeedWhen(() -> {
            BlockPos head = placedHead(h);
            h.assertTrue(total(h, head) == 0 && total(h, head.below()) == stored[0],
                    "hopper has " + total(h, head.below()) + " of " + stored[0]);
        }));
    }

    /** A full head: the loot goes on into the chest it is mounted on. */
    private static void overflowsIntoChest(GameTestHelper h) {
        h.setBlock(HUB, Blocks.CHEST);
        GrinderHeadBlockEntity head = build(h);
        while (head.store(new ItemStack(Items.COBBLESTONE, 64)).isEmpty()) {
        }
        int full = total(h, HUB.east());
        Playtests.bearing(h, BEARING, 16);
        spawn(h, 10);
        h.runAfterDelay(120, () -> {
            assertEaten(h);
            disassemble(h);
        });
        h.runAfterDelay(125, () -> {
            BlockPos at = placedHead(h);
            h.assertTrue(total(h, at) == full && count(h, at, Items.CHICKEN) == 0, "head holds " + total(h, at) + " of " + full);
            h.assertTrue(count(h, HUB, Items.CHICKEN) > 0, "no loot in the chest");
            h.assertTrue(head(h, at).kills() == 1, "kills: " + head(h, at).kills());
            h.succeed();
        });
    }

    /** Sneaking with an empty hand takes everything out of a moving head. */
    private static void emptiedByHand(GameTestHelper h) {
        h.setBlock(HUB, Blocks.OAK_PLANKS);
        build(h);
        Playtests.bearing(h, BEARING, 16);
        spawn(h, 10);
        h.runAfterDelay(120, () -> {
            assertEaten(h);
            var contraption = entity(h);
            BlockPos local = contraption.getContraption().getBlocks().entrySet().stream()
                    .filter(e -> e.getValue().state().is(ModBlocks.GRINDER_HEAD.get())).findFirst().orElseThrow().getKey();
            var player = Playtests.survivor(h, h.absolutePos(HUB));
            player.setShiftKeyDown(true);
            h.assertTrue(contraption.handlePlayerInteraction(player, local, Direction.UP, InteractionHand.MAIN_HAND), "no reaction");
            h.assertTrue(player.getInventory().countItem(Items.BONE) == 3 && player.getInventory().countItem(Items.CHICKEN) > 0,
                    "got " + player.getInventory().countItem(Items.BONE) + " bones, " + player.getInventory().countItem(Items.CHICKEN) + " chicken");
            disassemble(h);
        });
        h.runAfterDelay(125, () -> {
            BlockPos at = placedHead(h);
            h.assertTrue(total(h, at) == 0 && head(h, at).kills() == 1, "left " + total(h, at) + ", kills " + head(h, at).kills());
            h.succeed();
        });
    }

    private StoragePlaytests() {}
}
