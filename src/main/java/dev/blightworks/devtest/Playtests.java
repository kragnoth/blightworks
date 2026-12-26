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
    static final org.slf4j.Logger LOG = com.mojang.logging.LogUtils.getLogger();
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
        TESTS.put("silk_touch_keeps_spawner", Playtests::silkTouchKeepsSpawner);
        TESTS.put("chromatic_pickaxe_moves_trials", Playtests::pickaxeMovesTrials);
        TESTS.put("siphon_leaves_pig", Playtests::siphonLeavesPig);
        TESTS.put("spawner_boosts", Playtests::spawnerBoosts);
        if (net.neoforged.fml.ModList.get().isLoaded("summoningrituals")) {
            TESTS.put("spawner_rituals", RitualPlaytest::run);
        }
        TESTS.put("grinder_upgrades_work", Playtests::grinderUpgradesWork);
        TESTS.put("grinder_upgrades_fit", Playtests::grinderUpgradesFit);
        TESTS.put("wide_arbor_reaches", Playtests::wideArborReaches);
        TESTS.put("advancements_award", Playtests::advancementsAward);
        TESTS.put("low_belt_carries_mobs", Playtests::lowBeltCarriesMobs);
        StoragePlaytests.add(TESTS);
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
                new TestData<>(env, id("gametest/playground"), 600, 0, true))));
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
        // one of these two, by whether the pack has steel plates
        h.assertTrue(missing.removeIf(m -> m.startsWith("steel_blades")) && !h.getLevel().recipeAccess()
                .byKey(ResourceKey.create(Registries.RECIPE, id("steel_blades"))).isPresent()
                == h.getLevel().recipeAccess().byKey(ResourceKey.create(Registries.RECIPE, id("steel_blades_without_steel"))).isPresent(),
                "steel blades need exactly one recipe");
        if (!net.neoforged.fml.ModList.get().isLoaded("summoningrituals")) { // the boosts' rituals, all of them or none
            h.assertTrue(missing.stream().filter(m -> m.startsWith("spawner/")).count() == dev.blightworks.spawner.SpawnerBoosts.NAMES.size(), "rituals without their mod");
            missing.removeIf(m -> m.startsWith("spawner/"));
        }
        h.assertTrue(missing.isEmpty(), "recipes not loaded: " + missing);
        h.succeed();
    }

    /** Mined with and without Silk Touch by a survival player, and put down again by one who is no operator. */
    private static void silkTouchKeepsSpawner(GameTestHelper h) {
        var level = h.getLevel();
        var p = net.neoforged.neoforge.common.util.FakePlayerFactory.get(level,
                new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(), "silk"));
        p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
        h.assertTrue(!p.canUseGameMasterBlocks(), "the test player must not be an operator");
        BlockPos at = h.absolutePos(new BlockPos(3, 2, 3));
        p.setPos(at.getX() + 0.5, at.getY() + 2, at.getZ() + 0.5);
        var spawner = net.minecraft.world.level.block.Blocks.SPAWNER;
        var item = net.minecraft.world.item.Items.SPAWNER;
        var silk = level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT)
                .getOrThrow(net.minecraft.world.item.enchantment.Enchantments.SILK_TOUCH);
        var custom = new net.minecraft.nbt.CompoundTag();
        custom.putShort("Delay", (short) 777);
        custom.putShort("MinSpawnDelay", (short) 111);
        custom.putShort("MaxSpawnDelay", (short) 999);
        custom.putShort("SpawnCount", (short) 7);
        custom.putShort("MaxNearbyEntities", (short) 9);
        custom.putShort("RequiredPlayerRange", (short) 33);
        custom.putShort("SpawnRange", (short) 5);
        var blaze = new net.minecraft.nbt.CompoundTag();
        blaze.putString("id", "minecraft:blaze");
        var spawnData = new net.minecraft.nbt.CompoundTag();
        spawnData.put("entity", blaze);
        custom.put("SpawnData", spawnData);

        net.minecraft.nbt.CompoundTag before = null;
        for (boolean silky : new boolean[] {false, true}) {
            level.setBlockAndUpdate(at, spawner.defaultBlockState());
            var be = level.getBlockEntity(at);
            net.minecraft.world.item.component.TypedEntityData.of(
                    net.minecraft.world.level.block.entity.BlockEntityType.MOB_SPAWNER, custom).loadInto(be, level.registryAccess());
            before = be.saveCustomOnly(level.registryAccess());
            var pick = new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.NETHERITE_PICKAXE);
            if (silky) {
                pick.enchant(silk, 1);
            }
            p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, pick);
            h.assertTrue(p.gameMode.destroyBlock(at), "not mined");
            var box = new net.minecraft.world.phys.AABB(at).inflate(2);
            var drops = level.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, box);
            int xp = level.getEntitiesOfClass(net.minecraft.world.entity.ExperienceOrb.class, box).size();
            LOG.info("spawner mined, silk {}: drops {}, orbs {}", silky, drops.stream().map(d -> d.getItem().getHoverName().getString()).toList(), xp);
            h.assertTrue(silky ? drops.size() == 1 && xp == 0 : drops.isEmpty() && xp > 0, "silk " + silky + ": " + drops + ", orbs " + xp);
            level.getEntitiesOfClass(net.minecraft.world.entity.ExperienceOrb.class, box).forEach(net.minecraft.world.entity.Entity::discard);
            if (silky) {
                p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, drops.getFirst().getItem().copy());
                drops.getFirst().discard();
            }
        }
        h.assertTrue(p.getMainHandItem().getHoverName().getString().equals("Blaze Spawner"), "name " + p.getMainHandItem().getHoverName());

        h.setBlock(new BlockPos(3, 1, 3), net.minecraft.world.level.block.Blocks.STONE);
        level.setBlockAndUpdate(at, net.minecraft.world.level.block.Blocks.AIR.defaultBlockState());
        var hit = new net.minecraft.world.phys.BlockHitResult(net.minecraft.world.phys.Vec3.atCenterOf(at.below()).add(0, 0.5, 0), Direction.UP, at.below(), false);
        p.setPos(at.getX() + 2.5, at.getY(), at.getZ() + 0.5);
        p.getMainHandItem().useOn(new net.minecraft.world.item.context.UseOnContext(p, net.minecraft.world.InteractionHand.MAIN_HAND, hit));
        h.assertTrue(level.getBlockState(at).is(spawner), "not placed");
        var after = level.getBlockEntity(at).saveCustomOnly(level.registryAccess());
        LOG.info("spawner before {} after {}", before, after);
        h.assertTrue(after.equals(before), "settings changed: " + before + " -> " + after);
        h.assertTrue(p.getMainHandItem().isEmpty(), "the item was not used up");
        level.setBlockAndUpdate(at, net.minecraft.world.level.block.Blocks.AIR.defaultBlockState());
        h.succeed();
    }

    static net.minecraft.server.level.ServerPlayer survivor(GameTestHelper h, BlockPos at) {
        var p = net.neoforged.neoforge.common.util.FakePlayerFactory.get(h.getLevel(),
                new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(), "survivor"));
        p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
        p.setPos(at.getX() + 2.5, at.getY(), at.getZ() + 0.5);
        return p;
    }

    private static net.minecraft.nbt.CompoundTag nbt(String text) {
        try {
            return net.minecraft.nbt.TagParser.parseCompoundFully(text);
        } catch (com.mojang.brigadier.exceptions.CommandSyntaxException e) {
            throw new IllegalArgumentException(text, e);
        }
    }

    static void load(GameTestHelper h, BlockPos at, BlockState state, String data) {
        h.getLevel().setBlockAndUpdate(at, state);
        var be = h.getLevel().getBlockEntity(at);
        be.loadCustomOnly(net.minecraft.world.level.storage.TagValueInput.create(net.minecraft.util.ProblemReporter.DISCARDING,
                h.getLevel().registryAccess(), nbt(data)));
    }

    private static net.minecraft.world.phys.BlockHitResult top(BlockPos pos) {
        return new net.minecraft.world.phys.BlockHitResult(net.minecraft.world.phys.Vec3.atCenterOf(pos).add(0, 0.5, 0), Direction.UP, pos, false);
    }

    /** Trial spawners and both vaults: nothing with a silky netherite pickaxe, everything with ours, and back again. */
    private static void pickaxeMovesTrials(GameTestHelper h) {
        var level = h.getLevel();
        BlockPos at = h.absolutePos(new BlockPos(3, 2, 3));
        h.setBlock(new BlockPos(3, 1, 3), net.minecraft.world.level.block.Blocks.STONE);
        var p = survivor(h, at);
        h.assertTrue(!p.canUseGameMasterBlocks(), "the test player must not be an operator");
        var trial = net.minecraft.world.level.block.Blocks.TRIAL_SPAWNER.defaultBlockState();
        var vault = net.minecraft.world.level.block.Blocks.VAULT.defaultBlockState();
        var ominous = net.minecraft.world.level.block.state.properties.BlockStateProperties.OMINOUS;
        String breeze = "normal_config:'minecraft:trial_chamber/breeze/normal',ominous_config:'minecraft:trial_chamber/breeze/ominous',required_player_range:9,target_cooldown_length:1234";
        long later = level.getGameTime() + 20000;
        Object[][] cases = {
                {"fresh trial", trial, "{" + breeze + "}", "Breeze Trial Spawner"},
                {"beaten ominous trial", trial.setValue(ominous, true).setValue(net.minecraft.world.level.block.TrialSpawnerBlock.STATE,
                        net.minecraft.world.level.block.entity.trialspawner.TrialSpawnerState.COOLDOWN),
                        "{" + breeze + ",cooldown_ends_at:" + later + "L,total_mobs_spawned:4}", "Breeze Trial Spawner"},
                {"vault", vault, "{server_data:{rewarded_players:[[I;1,2,3,4]]}}", "Vault"},
                {"ominous vault", vault.setValue(ominous, true), "{config:{loot_table:'minecraft:chests/trial_chambers/reward_ominous',key_item:{id:'minecraft:ominous_trial_key',count:1}}}", "Vault"}};
        var silk = level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(net.minecraft.world.item.enchantment.Enchantments.SILK_TOUCH);
        var box = new net.minecraft.world.phys.AABB(at).inflate(2);
        for (Object[] c : cases) {
            for (boolean ours : new boolean[] {false, true}) {
                load(h, at, (BlockState) c[1], (String) c[2]);
                var before = level.getBlockEntity(at).saveCustomOnly(level.registryAccess());
                var pick = new net.minecraft.world.item.ItemStack(ours ? dev.blightworks.registry.ModItems.CHROMATIC_PICKAXE.get() : net.minecraft.world.item.Items.NETHERITE_PICKAXE);
                if (!ours) {
                    pick.enchant(silk, 1);
                }
                p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, pick);
                float speed = level.getBlockState(at).getDestroyProgress(p, level, at);
                h.assertTrue(p.gameMode.destroyBlock(at), "not mined");
                var drops = level.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, box);
                LOG.info("{} ours {}: {} ticks, drops {}", c[0], ours, Math.round(1 / speed), drops.stream().map(d -> d.getItem().getHoverName().getString()).toList());
                h.assertTrue(drops.size() == (ours ? 1 : 0), c[0] + ", ours " + ours + ": " + drops);
                if (!ours) {
                    continue;
                }
                var item = drops.getFirst().getItem().copy();
                drops.getFirst().discard();
                h.assertTrue(item.getHoverName().getString().equals(c[3]), c[0] + " is named " + item.getHoverName().getString());
                p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, item);
                item.useOn(new net.minecraft.world.item.context.UseOnContext(p, net.minecraft.world.InteractionHand.MAIN_HAND, top(at.below())));
                var state = level.getBlockState(at);
                h.assertTrue(state.is(((BlockState) c[1]).getBlock()) && state.getValue(ominous).equals(((BlockState) c[1]).getValue(ominous)), c[0] + " came back as " + state);
                var after = level.getBlockEntity(at).saveCustomOnly(level.registryAccess());
                LOG.info("{}: {} -> {} {}", c[0], before, state, after);
                if (state.is(net.minecraft.world.level.block.Blocks.TRIAL_SPAWNER)) {
                    before.remove("total_mobs_spawned");
                    after.remove("total_mobs_spawned");
                    before.remove("spawn_data");
                    after.remove("spawn_data");
                    h.assertTrue(state.getValue(net.minecraft.world.level.block.TrialSpawnerBlock.STATE) == ((BlockState) c[1]).getValue(net.minecraft.world.level.block.TrialSpawnerBlock.STATE), "state " + state);
                }
                h.assertTrue(after.equals(before), c[0] + " changed: " + before + " -> " + after);
            }
        }
        level.setBlockAndUpdate(at, net.minecraft.world.level.block.Blocks.AIR.defaultBlockState());
        h.succeed();
    }

    private static void siphonLeavesPig(GameTestHelper h) {
        var level = h.getLevel();
        BlockPos at = h.absolutePos(new BlockPos(3, 2, 3));
        var p = survivor(h, at);
        Object[][] cases = {
                {net.minecraft.world.level.block.Blocks.SPAWNER, "{SpawnData:{entity:{id:'minecraft:blaze'}},SpawnCount:9s}", net.minecraft.world.item.Items.BLAZE_SPAWN_EGG},
                {net.minecraft.world.level.block.Blocks.TRIAL_SPAWNER, "{normal_config:'minecraft:trial_chamber/breeze/normal',ominous_config:'minecraft:trial_chamber/breeze/ominous'}", net.minecraft.world.item.Items.BREEZE_SPAWN_EGG}};
        for (Object[] c : cases) {
            load(h, at, ((net.minecraft.world.level.block.Block) c[0]).defaultBlockState(), (String) c[1]);
            p.getInventory().clearContent();
            p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, new net.minecraft.world.item.ItemStack(dev.blightworks.registry.ModItems.SPAWNER_SIPHON.get()));
            for (int again = 0; again < 2; again++) { // the second go finds only the pig
                p.getMainHandItem().useOn(new net.minecraft.world.item.context.UseOnContext(p, net.minecraft.world.InteractionHand.MAIN_HAND, top(at)));
                int eggs = p.getInventory().countItem((net.minecraft.world.item.Item) c[2]);
                var left = level.getBlockEntity(at).saveCustomOnly(level.registryAccess());
                LOG.info("siphon {}: {} eggs, left {}", c[0], eggs, left);
                h.assertTrue(eggs == 1 && p.getInventory().countItem(net.minecraft.world.item.Items.PIG_SPAWN_EGG) == 0, "eggs " + eggs);
                h.assertTrue(level.getBlockState(at).is(net.minecraft.world.level.block.Blocks.SPAWNER) && left.toString().contains("minecraft:pig")
                        && left.getIntOr("SpawnCount", 0) == 4, "left " + left);
            }
        }
        level.setBlockAndUpdate(at, net.minecraft.world.level.block.Blocks.AIR.defaultBlockState());
        h.succeed();
    }

    /** Every boost reaches a limit, changes real spawns, survives being moved, and reset undoes all of it. */
    private static void spawnerBoosts(GameTestHelper h) {
        var level = h.getLevel();
        BlockPos at = h.absolutePos(new BlockPos(3, 2, 3));
        String zombie = "{SpawnData:{entity:{id:'minecraft:zombie'}},SpawnPotentials:[{weight:1,data:{entity:{id:'minecraft:zombie'}}}],Delay:20s}";
        load(h, at, net.minecraft.world.level.block.Blocks.SPAWNER.defaultBlockState(), zombie);
        var plain = level.getBlockEntity(at).saveCustomOnly(level.registryAccess());
        h.assertTrue(!dev.blightworks.spawner.SpawnerBoosts.canApply(level, at, "reset"), "a plain spawner has nothing to reset");
        h.assertTrue(!dev.blightworks.spawner.SpawnerBoosts.apply(level, at, "nonsense") && !dev.blightworks.spawner.SpawnerBoosts.apply(level, at.above(), "speed"), "bad calls");
        for (String boost : dev.blightworks.spawner.SpawnerBoosts.NAMES) {
            int times = 0;
            while (times < 50 && dev.blightworks.spawner.SpawnerBoosts.apply(level, at, boost)) {
                times++;
            }
            var now = level.getBlockEntity(at).saveCustomOnly(level.registryAccess());
            LOG.info("boost {} x{}: {}", boost, times, now);
            h.assertTrue(times > 0 && times < 50 && !dev.blightworks.spawner.SpawnerBoosts.canApply(level, at, boost), boost + " applied " + times + " times");
            if (boost.equals("reset")) {
                now.remove("Delay");
                plain.remove("Delay");
                h.assertTrue(now.toString().replace("NeoForgeData:{},", "").replace(",NeoForgeData:{}", "").equals(plain.toString()), "after reset " + now + ", at first " + plain);
            }
        }

        // real spawns, in full light: none without the boost, silent babies without AI with them
        level.setBlockAndUpdate(at.above(3), net.minecraft.world.level.block.Blocks.GLOWSTONE.defaultBlockState());
        var p = survivor(h, at);
        h.assertTrue(level.getMaxLocalRawBrightness(at.above()) > 0, "too dark to test");
        for (String boost : List.of("light", "silent", "young", "still", "always")) {
            dev.blightworks.spawner.SpawnerBoosts.apply(level, at, boost);
        }
        var be = (net.minecraft.world.level.block.entity.SpawnerBlockEntity) level.getBlockEntity(at);
        var item = dev.blightworks.spawner.SilkSpawners.pickUp(be, level);
        level.setBlockAndUpdate(at, net.minecraft.world.level.block.Blocks.AIR.defaultBlockState());
        h.setBlock(new BlockPos(3, 1, 3), net.minecraft.world.level.block.Blocks.STONE);
        p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, item);
        item.useOn(new net.minecraft.world.item.context.UseOnContext(p, net.minecraft.world.InteractionHand.MAIN_HAND, top(at.below())));
        be = (net.minecraft.world.level.block.entity.SpawnerBlockEntity) level.getBlockEntity(at);
        h.assertTrue(dev.blightworks.spawner.SpawnerBoosts.marks(be.saveCustomOnly(level.registryAccess())).containsAll(List.of("silent", "young", "still", "keep")), "boosts lost by moving");
        var box = new net.minecraft.world.phys.AABB(at).inflate(8);
        level.addNewPlayer(p);
        int[] lit = new int[2];
        for (int with = 1; with >= 0; with--) {
            if (with == 0) {
                dev.blightworks.spawner.SpawnerBoosts.apply(level, at, "reset");
            }
            for (int i = 0; i < 4000 && lit[with] == 0; i++) {
                be.getSpawner().serverTick(level, at);
                var made = level.getEntitiesOfClass(net.minecraft.world.entity.monster.zombie.Zombie.class, box);
                lit[with] = made.size();
                for (var z : made) {
                    h.assertTrue(z.isSilent() && z.isBaby() && z.isNoAi() && z.isPersistenceRequired(), "a zombie without its boosts");
                    z.discard();
                }
            }
        }
        LOG.info("zombies in light: {} with the boost, {} without", lit[1], lit[0]);
        dev.blightworks.spawner.SpawnerBoosts.apply(level, at, "light");
        dev.blightworks.spawner.SpawnerBoosts.apply(level, at, "redstone");
        level.setBlockAndUpdate(at.east(), net.minecraft.world.level.block.Blocks.REDSTONE_BLOCK.defaultBlockState());
        int powered = 0, free = 0;
        for (int i = 0; i < 4000; i++) {
            if (i == 2000) {
                level.setBlockAndUpdate(at.east(), net.minecraft.world.level.block.Blocks.AIR.defaultBlockState());
            }
            be.getSpawner().serverTick(level, at);
            var made = level.getEntitiesOfClass(net.minecraft.world.entity.monster.zombie.Zombie.class, box);
            if (i < 2000) powered += made.size(); else free += made.size();
            made.forEach(net.minecraft.world.entity.Entity::discard);
        }
        LOG.info("zombies: {} while powered, {} after", powered, free);
        level.removePlayerImmediately(p, net.minecraft.world.entity.Entity.RemovalReason.DISCARDED);
        level.setBlockAndUpdate(at, net.minecraft.world.level.block.Blocks.AIR.defaultBlockState());
        level.setBlockAndUpdate(at.above(3), net.minecraft.world.level.block.Blocks.AIR.defaultBlockState());
        h.assertTrue(lit[1] > 0 && lit[0] == 0, "in light: " + lit[1] + " with, " + lit[0] + " without");
        h.assertTrue(powered == 0 && free > 0, "powered " + powered + ", free " + free);
        h.succeed();
    }

    static final dev.blightworks.block.grinder.GrinderUpgrades FULL = new dev.blightworks.block.grinder.GrinderUpgrades(
            dev.blightworks.block.grinder.GrinderUpgrades.Blades.RADIANT, dev.blightworks.block.grinder.GrinderUpgrades.Module.WIDE);

    /** 400 zombies per set-up through the real kill path: loot, heads and experience. */
    private static void grinderUpgradesWork(GameTestHelper h) {
        var level = h.getLevel();
        BlockPos at = h.absolutePos(new BlockPos(3, 2, 3));
        var box = new net.minecraft.world.phys.AABB(at).inflate(1);
        Map<String, double[]> results = new java.util.LinkedHashMap<>();
        for (var blades : dev.blightworks.block.grinder.GrinderUpgrades.Blades.values()) {
            for (var module : dev.blightworks.block.grinder.GrinderUpgrades.Module.values()) {
                if (module == dev.blightworks.block.grinder.GrinderUpgrades.Module.WIDE) {
                    continue;
                }
                double[] got = new double[4]; // flesh, heads, nuggets, everything else
                var sink = new dev.blightworks.block.grinder.GrinderService.KillSink() {
                    @Override
                    public ItemStack store(ItemStack stack) {
                        got[stack.is(Items.ROTTEN_FLESH) ? 0 : stack.is(Items.ZOMBIE_HEAD) ? 1 : stack.getItem() == com.simibubi.create.AllItems.EXP_NUGGET.get() ? 2 : 3] += stack.getCount();
                        return ItemStack.EMPTY;
                    }

                    @Override
                    public dev.blightworks.block.grinder.GrinderUpgrades upgrades() {
                        return new dev.blightworks.block.grinder.GrinderUpgrades(blades, module);
                    }
                };
                for (int i = 0; i < 400; i++) {
                    var zombie = EntityType.ZOMBIE.create(level, net.minecraft.world.entity.EntitySpawnReason.COMMAND);
                    zombie.setPos(at.getX() + 0.5, at.getY(), at.getZ() + 0.5);
                    level.addFreshEntity(zombie);
                    int killed = dev.blightworks.block.grinder.GrinderService.grind(level, box, net.minecraft.world.phys.Vec3.atCenterOf(at), 1000, com.simibubi.create.content.logistics.filter.FilterItemStack.empty(), e -> e == zombie, sink);
                    h.assertTrue(killed == 1, "not killed");
                    zombie.discard();
                }
                results.put(blades + "/" + module, got);
                LOG.info("400 zombies, {} {}: flesh {}, heads {}, nuggets {}, other {}", blades, module, got[0], got[1], got[2], got[3]);
            }
        }
        h.assertTrue(dev.blightworks.block.grinder.GrinderService.fakePlayer(level).getMainHandItem().isEmpty(), "the shared player keeps the blades");
        double[] plain = results.get("NONE/NONE"), steel = results.get("STEEL/NONE"), shadow = results.get("SHADOW/NONE"), radiant = results.get("RADIANT/NONE");
        h.assertTrue(steel[0] > plain[0] * 1.2 && radiant[0] > steel[0] * 1.2, "looting");
        h.assertTrue(shadow[1] >= 6 && shadow[1] <= 40 && plain[1] + steel[1] + radiant[1] == 0, "heads");
        double[] condensed = results.get("RADIANT/CONDENSER");
        h.assertTrue(condensed[0] + condensed[1] + condensed[3] == 0 && condensed[2] > radiant[2] * 1.7 && condensed[2] < radiant[2] * 2.3, "condenser");
        h.succeed();
    }

    /** By hand: fitting, swapping, taking out, and what falls when the head is broken. */
    private static void grinderUpgradesFit(GameTestHelper h) {
        var level = h.getLevel();
        BlockPos pos = new BlockPos(3, 2, 3), at = h.absolutePos(pos);
        h.setBlock(pos, ModBlocks.GRINDER_HEAD.get().defaultBlockState().setValue(GrinderHeadBlock.AXIS, Direction.Axis.X));
        var p = survivor(h, at);
        java.util.function.Consumer<net.minecraft.world.item.Item> use = item -> {
            p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, item == null ? ItemStack.EMPTY : new ItemStack(item));
            p.gameMode.useItemOn(p, level, p.getMainHandItem(), net.minecraft.world.InteractionHand.MAIN_HAND, top(at));
        };
        var items = new Object() {
            final net.minecraft.world.item.Item steel = dev.blightworks.registry.ModItems.STEEL_BLADES.get(), shadow = dev.blightworks.registry.ModItems.SHADOW_BLADES.get(),
                    wide = dev.blightworks.registry.ModItems.WIDE_ARBOR.get();
        };
        use.accept(items.steel);
        h.assertTrue(head(h, pos).upgrades().blades().item() == items.steel && p.getInventory().countItem(items.steel) == 0, "steel: " + head(h, pos).upgrades());
        use.accept(items.steel);
        h.assertTrue(p.getInventory().countItem(items.steel) == 1, "the same again must not be used up");
        p.getInventory().clearContent();
        use.accept(items.shadow);
        h.assertTrue(head(h, pos).upgrades().blades().item() == items.shadow && p.getInventory().countItem(items.steel) == 1 && p.getInventory().countItem(items.shadow) == 0, "swap");
        use.accept(items.wide);
        h.assertTrue(head(h, pos).upgrades().complete(), "both: " + head(h, pos).upgrades());
        var saved = head(h, pos).saveWithFullMetadata(level.registryAccess());
        h.assertTrue(dev.blightworks.block.grinder.GrinderUpgrades.read(saved).equals(head(h, pos).upgrades()), "saved " + saved);
        p.getInventory().clearContent();
        p.setShiftKeyDown(true);
        head(h, pos).store(new ItemStack(Items.BONE));
        use.accept(null);
        h.assertTrue(p.getInventory().countItem(Items.BONE) == 1 && head(h, pos).upgrades().complete(), "loot comes first");
        p.getInventory().clearContent();
        use.accept(null);
        h.assertTrue(p.getInventory().countItem(items.wide) == 1 && head(h, pos).upgrades().blades().item() == items.shadow, "module out");
        p.setShiftKeyDown(false);
        h.setBlock(pos, net.minecraft.world.level.block.Blocks.AIR);
        h.runAfterDelay(2, () -> {
            var fell = level.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, new net.minecraft.world.phys.AABB(at).inflate(2));
            h.assertTrue(fell.stream().filter(e -> e.getItem().is(items.shadow)).count() == 1, "broken head dropped " + fell);
            h.succeed();
        });
    }

    /** A mob one block away from the discs: untouched by a plain head, killed with the Wide Arbor. */
    private static void wideArborReaches(GameTestHelper h) {
        BlockPos pos = new BlockPos(3, 2, 2);
        h.setBlock(pos, ModBlocks.GRINDER_HEAD.get().defaultBlockState().setValue(GrinderHeadBlock.AXIS, Direction.Axis.X));
        motor(h, pos.west(), Direction.EAST, 256);
        h.setBlock(pos.south(2).below(), net.minecraft.world.level.block.Blocks.STONE);
        h.runAfterDelay(5, () -> h.spawnWithNoFreeWill(EntityType.CHICKEN, pos.south(2)));
        h.runAfterDelay(60, () -> {
            h.assertTrue(head(h, pos).kills() == 0, "a plain head reached it");
            head(h, pos).setUpgrades(FULL);
        });
        h.runAfterDelay(120, () -> {
            h.assertTrue(head(h, pos).kills() == 1, "the wide one did not: " + head(h, pos).kills());
            h.succeed();
        });
    }

    /** All of them load, and the ones from our own trigger reach a real player. */
    private static void advancementsAward(GameTestHelper h) {
        var level = h.getLevel();
        var manager = level.getServer().getAdvancements();
        var files = level.getServer().getResourceManager().listResources("advancement", f -> f.getNamespace().equals(Blightworks.MODID) && f.getPath().endsWith(".json"));
        List<String> missing = new ArrayList<>();
        for (Identifier file : files.keySet()) {
            String name = file.getPath().substring("advancement/".length(), file.getPath().length() - 5);
            if (manager.get(id(name)) == null) {
                missing.add(name);
            }
        }
        h.assertTrue(files.size() >= 16 && missing.isEmpty(), files.size() + " files, not loaded: " + missing);
        var cookie = net.minecraft.server.network.CommonListenerCookie.createInitial(new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(), "awarded"), false);
        var p = new net.minecraft.server.level.ServerPlayer(level.getServer(), level, cookie.gameProfile(), cookie.clientInformation());
        var connection = new net.minecraft.network.Connection(net.minecraft.network.protocol.PacketFlow.SERVERBOUND);
        new io.netty.channel.embedded.EmbeddedChannel(connection);
        net.neoforged.neoforge.network.registration.NetworkRegistry.configureMockConnection(connection); // or Create's login packets are refused
        level.getServer().getPlayerList().placeNewPlayer(connection, p, cookie);
        BlockPos pos = new BlockPos(3, 2, 3), at = h.absolutePos(pos);
        p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
        p.setPos(at.getX() + 0.5, at.getY() + 1, at.getZ() + 0.5);
        java.util.function.BiConsumer<String, Boolean> has = (name, want) -> h.assertTrue(
                p.getAdvancements().getOrStartProgress(manager.get(id(name))).isDone() == want, name + " should be " + want);
        java.util.function.BiConsumer<net.minecraft.world.item.Item, BlockPos> use = (item, where) -> {
            p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, new ItemStack(item, 2));
            p.gameMode.useItemOn(p, level, p.getMainHandItem(), net.minecraft.world.InteractionHand.MAIN_HAND, top(where));
        };
        for (String name : List.of("blight_the_soil", "special_loam", "grinder_upgraded", "grinder_complete", "first_grind", "thousand_kills", "spawner_moved", "spawner_siphon", "spawner_boosted", "trial_moved")) {
            has.accept(name, false);
        }
        h.setBlock(pos, net.minecraft.world.level.block.Blocks.DIRT);
        use.accept(dev.blightworks.registry.ModItems.WITHERBILE.get(), at);
        has.accept("blight_the_soil", true);
        has.accept("special_loam", false);
        use.accept(Items.SLIME_BALL, at);
        has.accept("special_loam", true);
        h.setBlock(pos, ModBlocks.GRINDER_HEAD.get().defaultBlockState().setValue(GrinderHeadBlock.AXIS, Direction.Axis.X));
        use.accept(dev.blightworks.registry.ModItems.STEEL_BLADES.get(), at);
        has.accept("grinder_upgraded", true);
        has.accept("grinder_complete", false);
        use.accept(dev.blightworks.registry.ModItems.EXPERIENCE_CONDENSER.get(), at);
        has.accept("grinder_complete", true);
        var chicken = h.spawnWithNoFreeWill(EntityType.CHICKEN, pos.above(2));
        dev.blightworks.block.grinder.GrinderService.grind(level, chicken.getBoundingBox(), chicken.position(), 100, com.simibubi.create.content.logistics.filter.FilterItemStack.empty(), e -> e == chicken,
                dev.blightworks.block.grinder.GrinderService.headSink(level, at, FULL));
        has.accept("first_grind", true);
        load(h, at, net.minecraft.world.level.block.Blocks.SPAWNER.defaultBlockState(), "{SpawnData:{entity:{id:'minecraft:blaze'}}}");
        dev.blightworks.spawner.SpawnerBoosts.apply(level, at, "speed");
        has.accept("spawner_boosted", true);
        use.accept(dev.blightworks.registry.ModItems.SPAWNER_SIPHON.get(), at);
        has.accept("spawner_siphon", true);
        p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, new ItemStack(dev.blightworks.registry.ModItems.CHROMATIC_PICKAXE.get()));
        p.gameMode.destroyBlock(at);
        has.accept("spawner_moved", true);
        has.accept("trial_moved", false);
        level.setBlockAndUpdate(at, net.minecraft.world.level.block.Blocks.VAULT.defaultBlockState());
        p.gameMode.destroyBlock(at);
        has.accept("trial_moved", true);
        LOG.info("advancements loaded {}, awards reached the player", files.size());
        level.getServer().getPlayerList().remove(p);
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

    static BlockState create(String path) {
        return BuiltInRegistries.BLOCK.getValue(Identifier.fromNamespaceAndPath("create", path)).defaultBlockState();
    }

    /** A bearing facing up at {@code pos}, driven from below, assembled after 5 ticks. */
    static void bearing(GameTestHelper h, BlockPos pos, int rpm) {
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

    /** A driven belt moves a mob along it, slowed all the way, and the slowness ends after it. */
    private static void lowBeltCarriesMobs(GameTestHelper h) {
        BlockPos start = new BlockPos(3, 3, 4);
        motor(h, start.below(), Direction.UP, 32);
        h.setBlock(start, ModBlocks.LOW_GEAR.get().defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_AXIS, Direction.Axis.X));
        for (int x = 1; x <= 6; x++) {
            h.setBlock(start.east(x), ModBlocks.LOW_BELT.get().defaultBlockState().setValue(LowBeltBlock.FACING, Direction.EAST));
        }
        h.setBlock(start.east(7), ModBlocks.LOW_SHAFT.get().defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_AXIS, Direction.Axis.Z));
        double[] from = new double[1];
        net.minecraft.world.entity.LivingEntity[] rider = new net.minecraft.world.entity.LivingEntity[1];
        h.runAfterDelay(10, () -> {
            rider[0] = h.spawnWithNoFreeWill(EntityType.COW, start.east(3).above());
            rider[0].setPos(rider[0].getX(), h.absolutePos(start).getY() + 0.5, rider[0].getZ());
            from[0] = rider[0].getX();
        });
        for (int t = 15; t < 45; t++) {
            h.runAfterDelay(t, () -> {
                var slow = rider[0].getEffect(net.minecraft.world.effect.MobEffects.SLOWNESS);
                h.assertTrue(slow != null && slow.getAmplifier() == 1, "not slowed at " + rider[0].position());
            });
        }
        h.runAfterDelay(45, () -> {
            double moved = Math.abs(rider[0].getX() - from[0]);
            LOG.info("low belt moved a cow {} blocks", moved);
            h.assertTrue(moved > 1.8 && moved < 2.6, "moved " + moved);
            rider[0].setPos(h.absoluteVec(new Vec3(10.5, 2, 10.5)));
        });
        h.runAfterDelay(58, () -> {
            h.assertTrue(!rider[0].hasEffect(net.minecraft.world.effect.MobEffects.SLOWNESS), "still slowed after the belt");
            h.succeed();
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
        head(h, arm.east()).setUpgrades(FULL);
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
            h.assertTrue(head.upgrades().equals(FULL), "upgrades after: " + head.upgrades());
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
