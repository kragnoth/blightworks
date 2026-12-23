package dev.blightworks.client.visual;

import com.simibubi.create.AllPartialModels;
import com.simibubi.create.AllPartialModels.Partial;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import com.simibubi.create.foundation.render.ScrollInstance;
import dev.blightworks.block.low.EndLinks;
import dev.engine_room.flywheel.api.visualization.VisualizationContext;
import dev.engine_room.flywheel.lib.visual.SimpleTickableVisual;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.core.Direction;
import org.jspecify.annotations.Nullable;

/**
 * Belt top of an end block (Low Shaft, Low Shaft with Gear): a rounded cap on every side along the travel axis without
 * a belt next to it. Rechecked every tick, since a neighbour changing does not rebuild this visual.
 */
abstract class LowEndVisual<T extends KineticBlockEntity> extends LowVisual<T> implements SimpleTickableVisual {
    private final Map<ScrollInstance, Direction> top = new LinkedHashMap<>();
    private final Direction.@Nullable Axis travel;
    private int sides = -1;

    LowEndVisual(VisualizationContext context, T blockEntity, float partialTick, Direction.@Nullable Axis travel) {
        super(context, blockEntity, partialTick);
        this.travel = travel;
        refreshTop();
    }

    private boolean hasBelt(Direction side) {
        return EndLinks.beltOnSide(blockState, side, level.getBlockState(pos.relative(side)));
    }

    private synchronized void refreshTop() {
        if (travel == null) {
            return;
        }
        Direction positive = Direction.get(Direction.AxisDirection.POSITIVE, travel);
        Direction negative = positive.getOpposite();
        int now = (hasBelt(negative) ? 1 : 0) | (hasBelt(positive) ? 2 : 0);
        if (now == sides) {
            return;
        }
        sides = now;
        top.keySet().forEach(this::remove);
        top.clear();
        switch (now) {
            case 3 -> addTop(AllPartialModels.BELT_MIDDLE, positive);
            case 1 -> addTop(AllPartialModels.BELT_START, negative);
            case 2 -> addTop(AllPartialModels.BELT_START, positive);
            default -> {
                addTop(AllPartialModels.BELT_START, negative);
                addTop(AllPartialModels.BELT_START, positive);
            }
        }
    }

    private void addTop(Partial partial, Direction facing) {
        top.put(beltPiece(partial, facing), facing);
    }

    @Override
    public void tick(Context context) {
        super.tick(context); // create-only
        refreshTop();
    }

    @Override
    public synchronized void update(float partialTick) {
        super.update(partialTick);
        top.forEach(this::scroll);
    }
}
