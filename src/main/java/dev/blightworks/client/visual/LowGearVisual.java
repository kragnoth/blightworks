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
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;

/**
 * Flywheel visual of the Low Shaft with Gear. Mirrors Create's GearboxVisual (same per-face speed rules) but only
 * draws the two horizontal axle stubs, lowered 4/16. The vertical (DOWN) shaft and the gear are hidden by the
 * casing, so nothing is drawn for them.
 */
public class LowGearVisual extends KineticBlockEntityVisual<LowGearBlockEntity> implements SimpleTickableVisual {
    protected final EnumMap<Direction, RotatingInstance> keys = new EnumMap<>(Direction.class);
    protected Direction sourceFacing;
    private final BeltTopInstances top;

    public LowGearVisual(VisualizationContext context, LowGearBlockEntity blockEntity, float partialTick) {
        super(context, blockEntity, partialTick);
        final Direction.Axis travelAxis = blockState.getValue(LowGearBlock.AXIS);
        updateSourceFacing();

        var instancer = instancerProvider().instancer(AllInstanceTypes.ROTATING,
                Models.partial(AllPartialModels.SHAFT_HALF));
        for (Direction direction : Direction.Plane.HORIZONTAL) {
            if (direction.getAxis() == travelAxis) {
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
        if (top.update(force, blockEntity.getLevel(), blockEntity.getBlockPos(), getVisualPosition(),
                blockEntity.getBlockState().getValue(LowGearBlock.AXIS), blockEntity.getSpeed(),
                RotatingInstance.colorFromBE(blockEntity))) {
            relight(top.instances());
        }
    }

    @Override
    public void tick(Context context) {
        refreshTop(false);
    }

    private float getSpeed(Direction direction) {
        float speed = blockEntity.getSpeed();
        if (speed != 0 && sourceFacing != null) {
            if (sourceFacing.getAxis() == direction.getAxis()) {
                speed *= sourceFacing == direction ? 1 : -1;
            } else if (sourceFacing.getAxisDirection() == direction.getAxisDirection()) {
                speed *= -1;
            }
        }
        return speed;
    }

    protected void updateSourceFacing() {
        if (blockEntity.hasSource()) {
            BlockPos source = blockEntity.source.subtract(pos);
            sourceFacing = Direction.getNearest(source.getX(), source.getY(), source.getZ());
        } else {
            sourceFacing = null;
        }
    }

    @Override
    public void update(float pt) {
        updateSourceFacing();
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
