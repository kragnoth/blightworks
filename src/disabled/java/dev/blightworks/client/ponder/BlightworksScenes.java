package dev.blightworks.client.ponder;

import com.simibubi.create.AllBlocks;
import com.simibubi.create.AllItems;
import com.simibubi.create.content.logistics.funnel.FunnelBlock;
import com.simibubi.create.foundation.ponder.CreateSceneBuilder;
import dev.blightworks.block.low.LowBeltBlock;
import dev.blightworks.registry.ModBlocks;
import dev.blightworks.registry.ModItems;
import com.simibubi.create.foundation.lib.math.Pointing;
import net.createmod.ponder.api.PonderPalette;
import net.createmod.ponder.api.element.ElementLink;
import net.createmod.ponder.api.element.EntityElement;
import net.createmod.ponder.api.scene.SceneBuilder;
import net.createmod.ponder.api.scene.SceneBuildingUtil;
import net.createmod.ponder.api.scene.Selection;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * Ponder storyboards. Schematics: assets/blightworks/ponder/*.nbt (built by tools/gen_ponder_schematics.py).
 * English text lives in en_us.json as blightworks.ponder.&lt;scene&gt;.header / .text_N, numbered in the order the
 * {@code .text(...)} calls appear below; keep them in step when editing a scene.
 */
public final class BlightworksScenes {
    private BlightworksScenes() {}

    // ------------------------------------------------------------------ low_belt/connect
    public static void connect(SceneBuilder builder, SceneBuildingUtil util) {
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        scene.title("low_belt_connect", "Building a Low Belt");
        scene.configureBasePlate(0, 0, 5);
        scene.showBasePlate();
        scene.idle(10);

        BlockPos drive = util.grid().at(4, 1, 2);
        BlockPos end = util.grid().at(0, 1, 2);
        Selection belt = util.select().fromTo(1, 1, 2, 3, 1, 2);
        Selection line = util.select().fromTo(0, 1, 2, 4, 1, 2).add(util.select().position(4, 0, 2));

        scene.world().showSection(util.select().position(4, 0, 2), Direction.UP);
        scene.world().showSection(util.select().position(drive), Direction.DOWN);
        scene.idle(15);
        scene.overlay().showText(70)
                .text("The Low Shaft with Gear is the drive end. Feed it from below with a shaft or cogwheel")
                .attachKeyFrame()
                .placeNearTarget()
                .pointAt(util.vector().blockSurface(drive, Direction.WEST));
        scene.idle(80);

        scene.world().showSection(util.select().position(end), Direction.DOWN);
        scene.idle(15);
        scene.overlay().showText(60)
                .text("A Low Shaft makes the other end")
                .placeNearTarget()
                .pointAt(util.vector().topOf(end));
        scene.idle(70);

        ItemStack connector = new ItemStack(ModItems.LOW_BELT_CONNECTOR.get());
        scene.overlay().showControls(util.vector().topOf(drive), Pointing.DOWN, 40).rightClick().withItem(connector);
        scene.idle(25);
        scene.overlay().showControls(util.vector().topOf(end), Pointing.DOWN, 40).rightClick().withItem(connector);
        scene.idle(20);
        scene.world().showSection(belt, Direction.DOWN);
        scene.idle(15);
        scene.overlay().showText(80)
                .text("Right-Click both ends with a Low Belt Connector. They can be 1 to 32 blocks apart")
                .attachKeyFrame()
                .placeNearTarget()
                .pointAt(util.vector().topOf(2, 1, 2));
        scene.idle(90);

        scene.world().setKineticSpeed(line, 32);
        scene.effects().rotationDirectionIndicator(drive);
        scene.idle(10);
        scene.overlay().showText(80)
                .text("The belt carries mobs, items and players along its top. Faster rotation moves them faster")
                .attachKeyFrame()
                .placeNearTarget()
                .pointAt(util.vector().topOf(2, 1, 2));
        scene.idle(90);

        scene.world().setKineticSpeed(line, -32);
        scene.effects().rotationDirectionIndicator(drive);
        scene.idle(10);
        scene.overlay().showText(60)
                .text("Reversing the rotation reverses the belt")
                .placeNearTarget()
                .pointAt(util.vector().topOf(2, 1, 2));
        scene.idle(70);

        scene.world().showSection(util.select().fromTo(1, 1, 0, 2, 1, 0), Direction.DOWN);
        scene.idle(15);
        scene.overlay().showText(80)
                .text("Two ends standing side by side are belted directly, with no segment between them")
                .attachKeyFrame()
                .placeNearTarget()
                .pointAt(util.vector().topOf(util.grid().at(1, 1, 0)));
        scene.idle(90);
        scene.markAsFinished();
    }

    // ------------------------------------------------------------------ low_belt/modify
    public static void modify(SceneBuilder builder, SceneBuildingUtil util) {
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        scene.title("low_belt_modify", "Lengthening, Shortening and Removing Low Belts");
        scene.configureBasePlate(0, 0, 5);
        scene.showBasePlate();
        scene.idle(10);

        BlockPos end = util.grid().at(3, 1, 2);
        BlockPos beyond = util.grid().at(4, 1, 2);
        Selection all = util.select().fromTo(0, 1, 2, 4, 1, 2).add(util.select().position(0, 0, 2));
        scene.world().showSection(util.select().position(0, 0, 2), Direction.UP);
        scene.world().showSection(util.select().fromTo(0, 1, 2, 4, 1, 2), Direction.DOWN);
        scene.world().setKineticSpeed(all, 32);
        scene.idle(20);

        BlockState lowShaft = ModBlocks.LOW_SHAFT.get().defaultBlockState()
                .setValue(com.simibubi.create.content.kinetics.base.HorizontalAxisKineticBlock.HORIZONTAL_AXIS,
                        Direction.Axis.Z);
        BlockState segment = ModBlocks.LOW_BELT.get().defaultBlockState().setValue(LowBeltBlock.FACING, Direction.EAST);
        Vec3 outerHalf = util.vector().topOf(end).add(0.3D, 0.0D, 0.0D);

        scene.overlay().showControls(outerHalf, Pointing.DOWN, 40).rightClick()
                .withItem(new ItemStack(ModItems.LOW_BELT_CONNECTOR.get()));
        scene.idle(15);
        scene.world().setBlock(end, segment, false);
        scene.world().setBlock(beyond, lowShaft, true);
        scene.world().setKineticSpeed(all, 32);
        scene.idle(10);
        scene.overlay().showText(80)
                .text("Using the connector on the outer half of a Low Shaft end moves that end out by one block")
                .attachKeyFrame()
                .placeNearTarget()
                .pointAt(util.vector().topOf(beyond));
        scene.idle(90);

        scene.overlay().showControls(util.vector().topOf(beyond).add(0.3D, 0.0D, 0.0D), Pointing.DOWN, 40)
                .rightClick().withItem(new ItemStack(AllItems.WRENCH.get()));
        scene.idle(15);
        scene.world().setBlock(beyond, Blocks.AIR.defaultBlockState(), true);
        scene.world().setBlock(end, lowShaft, false);
        scene.world().setKineticSpeed(all, 32);
        scene.idle(10);
        scene.overlay().showText(80)
                .text("A Wrench on the outer half shortens the belt again")
                .attachKeyFrame()
                .placeNearTarget()
                .pointAt(util.vector().topOf(end));
        scene.idle(90);

        scene.overlay().showText(80)
                .colored(PonderPalette.RED)
                .text("The drive end cannot move: lengthen and shorten from the Low Shaft end")
                .placeNearTarget()
                .pointAt(util.vector().topOf(0, 1, 2));
        scene.idle(90);

        scene.world().destroyBlock(util.grid().at(1, 1, 2));
        scene.world().setBlock(util.grid().at(2, 1, 2), Blocks.AIR.defaultBlockState(), true);
        scene.idle(10);
        scene.overlay().showText(80)
                .text("Breaking any segment removes the whole belt and gives back one connector. The ends stay")
                .attachKeyFrame()
                .placeNearTarget()
                .pointAt(util.vector().topOf(1, 1, 2));
        scene.idle(90);
        scene.markAsFinished();
    }

    // ------------------------------------------------------------------ grinder_head/grinding
    public static void grinding(SceneBuilder builder, SceneBuildingUtil util) {
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        scene.title("grinder_head", "Killing Mobs with the Grinder Head");
        scene.configureBasePlate(0, 0, 5);
        scene.showBasePlate();
        scene.idle(10);

        BlockPos head = util.grid().at(0, 1, 2);
        Selection belt = util.select().fromTo(1, 1, 2, 4, 1, 2).add(util.select().position(4, 0, 2));
        Selection power = util.select().fromTo(0, 1, 2, 0, 1, 4);

        scene.world().showSection(belt, Direction.DOWN);
        scene.idle(10);
        scene.world().showSection(power, Direction.DOWN);
        scene.idle(15);
        scene.overlay().showText(80)
                .text("The Grinder Head is a saw drum on a shaft. Place it at the end of a belt, on any surface")
                .attachKeyFrame()
                .placeNearTarget()
                .pointAt(util.vector().blockSurface(head, Direction.EAST));
        scene.idle(90);

        scene.world().setKineticSpeed(belt, 32);
        scene.world().setKineticSpeed(power, 64);
        scene.effects().rotationDirectionIndicator(util.grid().at(0, 1, 4));
        scene.idle(10);

        ElementLink<EntityElement> zombie = scene.world().createEntity(w -> {
            Zombie z = EntityType.ZOMBIE.create(w);  // PORT? 0.99 EntityType.create(Level) -> Entity -> EntityType.create(Level, EntitySpawnReason) -> Entity [callsite 67/74; body overlap 100%; needs a EntitySpawnReason]
            Vec3 p = util.vector().topOf(util.grid().at(1, 1, 2));
            z.setPos(p.x, p.y - 0.5D, p.z);
            z.xo = p.x;
            z.yo = p.y - 0.5D;
            z.zo = p.z;
            z.setNoAi(true);  // PORT? 0.76 Mob.setNoAi(boolean) -> void still works (callers_moved); vanilla uses Mob.convertTo(EntityType, ConversionParams, ConversionParams.AfterConversion) -> Mob [callsite 3/4]
            z.setYRot(90.0F);
            z.yRotO = 90.0F;
            z.setYHeadRot(90.0F);
            z.yHeadRotO = 90.0F;
            return z;
        });
        scene.idle(15);
        scene.overlay().showText(80)
                .text("While it turns at 16 RPM or more it hurts mobs touching the discs. Damage rises every 16 RPM")
                .attachKeyFrame()
                .placeNearTarget()
                .pointAt(util.vector().topOf(util.grid().at(1, 1, 2)));
        scene.idle(90);

        scene.world().modifyEntity(zombie, Entity::discard);
        scene.idle(10);
        scene.overlay().showText(90)
                .text("Kills count as player kills. Their loot and XP, as Experience Nuggets, are stored inside the head")
                .attachKeyFrame()
                .placeNearTarget()
                .pointAt(util.vector().centerOf(head));
        scene.idle(100);

        scene.overlay().showText(70)
                .colored(PonderPalette.RED)
                .text("It holds one Item Vault's worth. When full, the rest drops on the ground")
                .placeNearTarget()
                .pointAt(util.vector().centerOf(head));
        scene.idle(80);

        scene.world().setBlock(head.above(), AllBlocks.ANDESITE_FUNNEL.get().defaultBlockState()
                .setValue(FunnelBlock.FACING, Direction.UP), false);
        scene.world().showSection(util.select().position(head.above()), Direction.DOWN);
        scene.idle(15);
        scene.overlay().showText(80)
                .text("Empty it with Funnels, Chutes or Hoppers. Nothing can be inserted")
                .attachKeyFrame()
                .placeNearTarget()
                .pointAt(util.vector().topOf(head.above()));
        scene.idle(90);

        scene.world().hideSection(util.select().position(head.above()), Direction.UP);
        scene.idle(15);
        scene.overlay().showControls(util.vector().blockSurface(head, Direction.EAST), Pointing.RIGHT, 40)
                .rightClick().whileSneaking();
        scene.idle(10);
        scene.overlay().showText(80)
                .text("Sneak and Right-Click it with an empty hand to take everything at once")
                .placeNearTarget()
                .pointAt(util.vector().blockSurface(head, Direction.EAST));
        scene.idle(90);
        scene.markAsFinished();
    }
}
