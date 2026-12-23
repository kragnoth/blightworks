package dev.blightworks.devtest;

import net.minecraft.world.item.Items;
import dev.blightworks.block.grinder.GrinderHeadBlockEntity;
import com.simibubi.create.foundation.blockEntity.behaviour.filtering.FilteringBehaviour;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import com.mojang.logging.LogUtils;
import com.simibubi.create.content.contraptions.bearing.MechanicalBearingBlockEntity;
import com.simibubi.create.content.kinetics.motor.CreativeMotorBlockEntity;
import dev.blightworks.block.grinder.GrinderHeadBlock;
import dev.blightworks.block.low.LowBeltBlock;
import dev.blightworks.block.low.LowGearBlock;
import dev.blightworks.registry.ModBlocks;
import dev.blightworks.registry.ModItems;
import java.io.File;
import java.util.List;
import net.createmod.ponder.api.client.PonderIndex;
import net.createmod.ponder.impl.client.gui.PonderUI;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Difficulty;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.neoforged.neoforge.client.ClientCommandHandler;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.common.NeoForge;
import org.slf4j.Logger;

/**
 * Dev client only ({@code tools/visual_test.sh}, hidden display): photographs the moving parts with Flywheel and with
 * the renderers at the same instant, plays every Ponder scene to its end, and photographs the scenes.
 */
public final class VisualPlaytest {
    private static final Logger LOG = LogUtils.getLogger();
    private static final BlockPos AT = new BlockPos(8, -60, 8);
    /** Camera position, then target, relative to {@link #AT}. */
    private static final double[][] CAMERAS = {{3.5, 4, 7.5, 3.5, 0.8, 2.5}, {12.5, 4.5, 6.5, 12.5, 1.5, 1.5},
            {7.2, 1.2, 5.6, 5.5, 0.4, 4.5}, {3.5, 4, 7.5, 3.5, 0.8, 2.5}};
    private static final String[] NAMES = {"blocks", "contraption", "filter_slot", "overstress"};
    private static final List<String> PONDERS = List.of("low_belt_connector", "grinder_head", "grinder_head#2");

    private static int step, wait = 40, shot;

    public static void start() {
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post e) -> tick(Minecraft.getInstance()));
    }

    /** Pauses without drawing over the game. */
    private static final class Pause extends Screen {
        Pause() {
            super(Component.empty());
        }

        @Override
        public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float a) {}
    }

    private static void go(int to, int ticks) {
        step = to;
        wait = ticks;
    }

    private static void tick(Minecraft mc) {
        if (step > 1 && step < 6) {
            aim(mc);
        }
        if (wait-- > 0) {
            return;
        }
        switch (step) {
            case 0 -> {
                if (mc.getOverlay() != null || mc.screen == null) {
                    return;
                }
                mc.options.hideGui = true;
                mc.options.pauseOnLostFocus = false;
                mc.createWorldOpenFlows().createFreshLevel("visualtest-" + System.currentTimeMillis(),
                        new LevelSettings("visualtest", GameType.CREATIVE,
                                new LevelSettings.DifficultySettings(Difficulty.PEACEFUL, false, false), true,
                                WorldDataConfiguration.DEFAULT),
                        new WorldOptions(1, false, false), WorldPresets::createFlatWorldDimensions, mc.screen);
                go(1, 0);
            }
            case 1 -> {
                if (mc.player == null || mc.level == null || mc.screen != null) {
                    return;
                }
                var server = mc.getSingleplayerServer();
                var uuid = mc.player.getUUID();
                server.execute(() -> {
                    for (String c : List.of("time set noon", "gamerule advance_time false")) {
                        server.getCommands().performPrefixedCommand(
                                server.createCommandSourceStack().withSuppressedOutput(), c);
                    }
                    server.getPlayerList().getPlayer(uuid).setGameMode(GameType.SPECTATOR);
                    build(server.overworld());
                });
                server.execute(() -> LOG.info("VISUALTEST built"));
                go(2, 140);
            }
            case 2 -> {
                if (NAMES[shot].equals("overstress") && !flashed) {
                    flashed = true;
                    flash(mc);
                    go(2, 4); // photographed while it fades
                    return;
                }
                if (NAMES[shot].equals("filter_slot")) {
                    goggles(mc);
                }
                mc.setScreen(new Pause());
                go(3, 15);
            }
            case 3 -> {
                shoot(mc, NAMES[shot] + ".with");
                ClientCommandHandler.runCommand("flywheel backend off");
                go(4, 15);
            }
            case 4 -> {
                shoot(mc, NAMES[shot] + ".without");
                ClientCommandHandler.runCommand("flywheel backend flywheel:instancing");
                mc.setScreen(null);
                go(++shot < CAMERAS.length ? 2 : 5, 25);
            }
            case 5 -> {
                playScenes();
                shot = 0;
                go(6, 5);
            }
            case 6 -> {
                if (shot >= PONDERS.size() + 2) {
                    LOG.info("VISUALTEST finished");
                    mc.stop();
                    return;
                }
                if (shot >= PONDERS.size()) {
                    mc.setScreen(null);
                    DevTestJei.show(shot == PONDERS.size());
                    go(7, 20);
                    return;
                }
                String[] ponder = PONDERS.get(shot).split("#"); // item, and #2 for its second scene
                PonderUI ui = PonderUI.of(new ItemStack(BuiltInRegistries.ITEM.getValue(
                        Identifier.fromNamespaceAndPath("blightworks", ponder[0]))));
                mc.setScreen(ui);
                if (ponder.length > 1) {
                    secondScene(ui);
                }
                go(7, 260);
            }
            case 7 -> {
                shoot(mc, shot < PONDERS.size() ? "ponder_" + PONDERS.get(shot).replace('#', '_')
                        : shot == PONDERS.size() ? "jei_making" : "jei_spawns");
                shot++;
                go(6, 3);
            }
            default -> {
            }
        }
    }

    private static void secondScene(PonderUI ui) {
        try {
            var scroll = PonderUI.class.getDeclaredMethod("scroll", boolean.class);
            scroll.setAccessible(true);
            if (!(boolean) scroll.invoke(ui, true)) {
                LOG.error("VISUALTEST ponder has no second scene");
            }
        } catch (ReflectiveOperationException e) {
            LOG.error("VISUALTEST ponder", e);
        }
    }

    private static boolean flashed;

    /** Client side only: every kinetic block here believes its network was just overstressed. */
    private static void flash(Minecraft mc) {
        try {
            var field = KineticBlockEntity.class.getDeclaredField("overStressed");
            field.setAccessible(true);
            for (BlockPos p : BlockPos.betweenClosed(AT, AT.offset(8, 3, 5))) {
                if (mc.level.getBlockEntity(p) instanceof KineticBlockEntity be) {
                    field.setBoolean(be, true);
                    be.effects.triggerOverStressedEffect(); // create-only
                }
            }
        } catch (ReflectiveOperationException e) {
            LOG.error("VISUALTEST flash", e);
        }
    }

    /** What the goggles say about the head with the filter. */
    private static void goggles(Minecraft mc) {
        if (mc.level.getBlockEntity(AT.offset(5, 0, 4)) instanceof GrinderHeadBlockEntity head) {
            for (boolean sneaking : new boolean[] {false, true}) {
                List<Component> lines = new java.util.ArrayList<>();
                head.addToGoggleTooltip(lines, sneaking);
                LOG.info("VISUALTEST goggles: {}", lines.stream().map(Component::getString).toList());
            }
        }
    }

    private static BlockState create(String path) {
        return BuiltInRegistries.BLOCK.getValue(Identifier.fromNamespaceAndPath("create", path)).defaultBlockState();
    }

    private static void motor(ServerLevel level, BlockPos pos, Direction facing) {
        level.setBlockAndUpdate(pos, create("creative_motor").setValue(BlockStateProperties.FACING, facing));
        ((CreativeMotorBlockEntity) level.getBlockEntity(pos)).generatedSpeed.setValue(32);
    }

    private static void build(ServerLevel level) {
        BlockState shaftZ = ModBlocks.LOW_SHAFT.get().defaultBlockState()
                .setValue(BlockStateProperties.HORIZONTAL_AXIS, Direction.Axis.Z);
        BlockState grinder = ModBlocks.GRINDER_HEAD.get().defaultBlockState();
        // a driven belt: gear end, two segments, shaft end
        motor(level, AT.offset(0, 0, 2), Direction.UP);
        level.setBlockAndUpdate(AT.offset(0, 1, 2),
                ModBlocks.LOW_GEAR.get().defaultBlockState().setValue(LowGearBlock.AXIS, Direction.Axis.X));
        for (int x = 1; x <= 2; x++) {
            level.setBlockAndUpdate(AT.offset(x, 1, 2),
                    ModBlocks.LOW_BELT.get().defaultBlockState().setValue(LowBeltBlock.FACING, Direction.EAST));
        }
        level.setBlockAndUpdate(AT.offset(3, 1, 2), shaftZ);
        // a lone end, and a Grinder Head on each axis
        level.setBlockAndUpdate(AT.offset(2, 0, 4), shaftZ);
        motor(level, AT.offset(4, 0, 4), Direction.EAST);
        level.setBlockAndUpdate(AT.offset(5, 0, 4), grinder.setValue(GrinderHeadBlock.AXIS, Direction.Axis.X));
        GrinderHeadBlockEntity head = (GrinderHeadBlockEntity) level.getBlockEntity(AT.offset(5, 0, 4));
        head.getBehaviour(FilteringBehaviour.TYPE).setFilter(new ItemStack(Items.ZOMBIE_SPAWN_EGG));
        for (var loot : List.of(Items.ROTTEN_FLESH, Items.BONE, Items.ARROW, Items.STRING, Items.GUNPOWDER)) {
            head.store(new ItemStack(loot, 40));
        }
        motor(level, AT.offset(5, 0, 1), Direction.SOUTH);
        level.setBlockAndUpdate(AT.offset(5, 0, 2), grinder.setValue(GrinderHeadBlock.AXIS, Direction.Axis.Z));
        motor(level, AT.offset(7, 0, 2), Direction.UP);
        level.setBlockAndUpdate(AT.offset(7, 1, 2), grinder.setValue(GrinderHeadBlock.AXIS, Direction.Axis.Y));
        // bearing > chest with two heads, and a low belt riding along on top
        BlockPos bearing = AT.offset(12, 1, 1);
        BlockPos chest = bearing.above();
        motor(level, bearing.below(), Direction.UP);
        level.setBlockAndUpdate(bearing, create("mechanical_bearing").setValue(BlockStateProperties.FACING, Direction.UP));
        level.setBlockAndUpdate(chest, Blocks.BARREL.defaultBlockState());
        level.setBlockAndUpdate(chest.east(), grinder.setValue(GrinderHeadBlock.AXIS, Direction.Axis.Z)
                .setValue(GrinderHeadBlock.SUPPORT, Direction.WEST));
        level.setBlockAndUpdate(chest.west(), grinder.setValue(GrinderHeadBlock.AXIS, Direction.Axis.X)
                .setValue(GrinderHeadBlock.SUPPORT, Direction.EAST));
        ((MechanicalBearingBlockEntity) level.getBlockEntity(bearing)).assemble();
    }

    /** Every scene, compiled and ticked to its end. */
    private static void playScenes() {
        int scenes = 0;
        int bad = 0;
        for (var item : List.of(ModItems.LOW_BELT_CONNECTOR, ModItems.LOW_SHAFT, ModItems.LOW_GEAR, ModItems.GRINDER_HEAD)) {
            try {
                for (var scene : PonderIndex.getSceneAccess().compile(item.getId())) {
                    scenes++;
                    scene.begin();
                    for (int t = 0; t < 6000 && !scene.isFinished(); t++) {
                        scene.tick();
                    }
                    if (!scene.isFinished()) {
                        bad++;
                        LOG.error("VISUALTEST ponder {} never ends", scene.getIdentifier());
                    }
                }
            } catch (Throwable e) {
                bad++;
                LOG.error("VISUALTEST ponder {} failed", item.getId(), e);
            }
        }
        LOG.info("VISUALTEST ponder: {} scenes, {} failed", scenes, bad);
    }

    private static void aim(Minecraft mc) {
        double[] c = CAMERAS[Math.min(shot, CAMERAS.length - 1)];
        double x = c[3] - c[0];
        double y = c[4] - c[1];
        double z = c[5] - c[2];
        mc.player.getAbilities().flying = true;
        mc.player.setDeltaMovement(0, 0, 0);
        mc.player.snapTo(AT.getX() + c[0], AT.getY() + c[1] - mc.player.getEyeHeight(), AT.getZ() + c[2],
                (float) Math.toDegrees(Math.atan2(-x, z)), (float) Math.toDegrees(-Math.atan2(y, Math.hypot(x, z))));
    }

    private static void shoot(Minecraft mc, String name) {
        File dir = new File(mc.gameDirectory, "shots");
        dir.mkdirs();
        Screenshot.takeScreenshot(mc.getMainRenderTarget(), image -> {
            try (image) {
                image.writeToFile(new File(dir, name + ".png"));
            } catch (Exception e) {
                LOG.error("VISUALTEST screenshot", e);
            }
        });
    }

    private VisualPlaytest() {}
}
