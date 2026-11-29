package dev.blightworks.client.visual;

import com.simibubi.create.AllPartialModels;
import com.simibubi.create.content.kinetics.base.KineticBlockEntityVisual;
import com.simibubi.create.content.kinetics.base.RotatingInstance;
import com.simibubi.create.foundation.render.AllInstanceTypes;
import dev.blightworks.block.low.LowGearBlock;
import dev.blightworks.block.low.LowGearBlockEntity;
import dev.engine_room.flywheel.api.instance.Instance;
import dev.engine_room.flywheel.api.visualization.VisualizationContext;
import dev.engine_room.flywheel.lib.instance.AbstractInstance;
import dev.engine_room.flywheel.lib.instance.FlatLit;
import dev.engine_room.flywheel.lib.model.Models;
import dev.engine_room.flywheel.lib.visual.SimpleTickableVisual;
import java.util.EnumMap;
import java.util.Map;
import java.util.function.Consumer;
import net.minecraft.core.Direction;

/**
 * Flywheel visual of the Low Shaft with Gear. Draws a half shaft on every shaft face (the two horizontal axle stubs
 * and the DOWN input stub), lowered 4/16 like the axle. All faces show the block's own speed: the block is one rigid
 * axle (see LowGearBlockEntity), not a gearbox, so there are no per-face sign flips. The gear itself stays hidden.
 */
public class LowGearVisual extends KineticBlockEntityVisual<LowGearBlockEntity> implements SimpleTickableVisual {
    protected final EnumMap<Direction, RotatingInstance> keys = new EnumMap<>(Direction.class);
    private final BeltTopInstances top;

    public LowGearVisual(VisualizationContext context, LowGearBlockEntity blockEntity, float partialTick) {
        super(context, blockEntity, partialTick);
        final Direction.Axis travelAxis = blockState.getValue(LowGearBlock.AXIS);
        var instancer = instancerProvider().instancer(AllInstanceTypes.ROTATING,
                Models.partial(AllPartialModels.SHAFT_HALF));
        for (Direction direction : Direction.values()) {
            // Same faces as LowGearBlock.hasShaftTowards: everything off the travel axis except UP.
            if (direction == Direction.UP || direction.getAxis() == travelAxis) {
                continue;
            }
            RotatingInstance instance = instancer.createInstance();
            instance.setup(blockEntity, direction.getAxis(), getSpeed(direction))
                    .setPosition(getVisualPosition())
                    .nudge(0.0F, LowShaftVisual.DROP, 0.0F)
                    .rotateToFace(Direction.SOUTH, direction)
                    .setChanged();
            keys.put(direction, instance);
        }
        top = new BeltTopInstances(context);
        refreshTop(true);
    }

    private void refreshTop(boolean force) {
        if (top.update(force, blockEntity.getLevel(), blockEntity.getBlockPos(), blockEntity.getBlockState(),
                getVisualPosition(),
                blockEntity.getBlockState().getValue(LowGearBlock.AXIS), blockEntity.getSpeed(),
                RotatingInstance.colorFromBE(blockEntity))) {
            relight(top.instances());
        }
    }

    @Override
    public void tick(Context context) {
        refreshTop(false);
    }

    /** Rigid axle: every face turns at the block's own speed (no gearbox sign flips). */
    private float getSpeed(Direction direction) {
        return blockEntity.getSpeed();
    }

    @Override
    public void update(float pt) {
        for (Map.Entry<Direction, RotatingInstance> entry : keys.entrySet()) {
            Direction direction = entry.getKey();
            entry.getValue()
                    .setup(blockEntity, direction.getAxis(), getSpeed(direction))
                    .setChanged();
        }
        refreshTop(true);
    }

    @Override
    public void updateLight(float partialTick) {
        relight(keys.values().toArray(FlatLit[]::new));
        relight(top.instances());
    }

    @Override
    protected void _delete() {
        keys.values().forEach(AbstractInstance::delete);
        keys.clear();
        top.delete();
    }

    @Override
    public void collectCrumblingInstances(Consumer<Instance> consumer) {
        keys.values().forEach(consumer);
        for (Instance instance : top.instances()) {
            consumer.accept(instance);
        }
    }
}
