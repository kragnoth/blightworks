package dev.blightworks.client.visual;

import com.simibubi.create.AllPartialModels;
import com.simibubi.create.AllSpriteShifts;
import com.simibubi.create.content.kinetics.belt.BeltVisual;
import com.simibubi.create.content.processing.burner.ScrollInstance;
import com.simibubi.create.foundation.render.AllInstanceTypes;
import dev.blightworks.block.low.EndLinks;
import dev.engine_room.flywheel.api.visualization.VisualizationContext;
import dev.engine_room.flywheel.lib.model.Models;
import dev.engine_room.flywheel.lib.model.baked.PartialModel;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Vec3i;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.joml.Quaternionf;

/**
 * Create's top belt run drawn on a shaft end block (Low Shaft / Low Shaft with Gear), lowered 5/16 like the belt
 * segments. Each side along the travel axis that has NO belt segment next to it gets the rounded front cap of
 * Create's belt start piece (so mobs resting on the end see a belt wrapping round the roller); a side with a
 * segment is left open. Both open -> two start pieces back to back; both closed -> Create's middle piece.
 * Piece orientation copies Create's BeltVisual: a START piece with facing F has its cap on the side opposite F.
 */
final class BeltTopInstances {
    private static final float DROP = -5.0F / 16.0F;

    private final VisualizationContext context;
    private final List<ScrollInstance> instances = new ArrayList<>();
    /** Facing of each instance (cap is on the opposite side; for the middle piece any facing on the axis). */
    private final List<Direction> facings = new ArrayList<>();
    private int key = -1;

    BeltTopInstances(VisualizationContext context) {
        this.context = context;
    }

    ScrollInstance[] instances() {
        return instances.toArray(new ScrollInstance[0]);
    }

    /**
     * @param force true to also re-apply speed/position (visual update); false for the cheap per-tick check
     * @return true when the pieces were rebuilt (the caller must relight)
     */
    boolean update(boolean force, Level level, BlockPos worldPos, BlockState self, Vec3i visualPos,
            Direction.Axis axis, float speed, int rgb) {
        Direction neg = Direction.fromAxisAndDirection(axis, Direction.AxisDirection.NEGATIVE);
        Direction pos = neg.getOpposite();
        int newKey = (hasBelt(level, worldPos, self, neg) ? 1 : 0)
                | (hasBelt(level, worldPos, self, pos) ? 2 : 0);
        boolean rebuilt = newKey != key;
        if (rebuilt) {
            rebuild(newKey, neg, pos);
            key = newKey;
        }
        if (rebuilt || force) {
            for (int i = 0; i < instances.size(); i++) {
                setup(instances.get(i), facings.get(i), visualPos, speed, rgb);
            }
        }
        return rebuilt;
    }

    /** Belt continues on {@code side}: a segment there, or a directly linked end block (EndLinks). */
    private static boolean hasBelt(Level level, BlockPos worldPos, BlockState self, Direction side) {
        if (level == null) {
            return false;
        }
        return EndLinks.beltOnSide(self, side, level.getBlockState(worldPos.relative(side)));
    }

    private void rebuild(int newKey, Direction neg, Direction pos) {
        delete();
        switch (newKey) {
            case 3 -> add(AllPartialModels.BELT_MIDDLE, pos);
            // belt on the negative side: cap on the positive side -> facing is the opposite of the cap side
            case 1 -> add(AllPartialModels.BELT_START, neg);
            case 2 -> add(AllPartialModels.BELT_START, pos);
            default -> {
                add(AllPartialModels.BELT_START, neg);
                add(AllPartialModels.BELT_START, pos);
            }
        }
    }

    private void add(PartialModel partial, Direction facing) {
        instances.add(context.instancerProvider()
                .instancer(AllInstanceTypes.SCROLLING, Models.partial(partial)).createInstance());
        facings.add(facing);
    }

    private static void setup(ScrollInstance instance, Direction facing, Vec3i visualPos, float speed, int rgb) {
        boolean alongX = facing.getAxis() == Direction.Axis.X;
        if ((facing.getAxisDirection() == Direction.AxisDirection.NEGATIVE) ^ alongX) {
            speed = -speed;
        }
        float rotY = facing.toYRot() + (alongX ? 180.0F : 0.0F);
        Quaternionf q = new Quaternionf().rotationXYZ(0.0F, rotY * Mth.DEG_TO_RAD, 0.0F);
        instance.setSpriteShift(AllSpriteShifts.BELT, 1.0F, BeltVisual.SCROLL_FACTOR_OTHERWISE)
                .position(visualPos)
                .shift(0.0F, DROP, 0.0F)
                .rotation(q)
                .speed(0.0F, speed * BeltVisual.MAGIC_SCROLL_MULTIPLIER)
                .offset(0.0F, BeltVisual.SCROLL_OFFSET_OTHERWISE)
                .colorRgb(rgb)
                .setChanged();
    }

    void delete() {
        instances.forEach(ScrollInstance::delete);
        instances.clear();
        facings.clear();
    }
}
