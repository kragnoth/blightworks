package dev.blightworks.client.visual;

import com.simibubi.create.AllPartialModels;
import com.simibubi.create.content.kinetics.base.KineticBlockEntityVisual;
import com.simibubi.create.content.kinetics.base.RotatingInstance;
import com.simibubi.create.foundation.render.AllInstanceTypes;
import dev.blightworks.block.low.LowBeltBlockEntity;
import dev.blightworks.block.low.LowShaftBlockEntity;
import dev.engine_room.flywheel.api.instance.Instance;
import dev.engine_room.flywheel.api.visualization.VisualizationContext;
import dev.engine_room.flywheel.lib.model.Models;
import dev.engine_room.flywheel.lib.visual.SimpleTickableVisual;
import java.util.function.Consumer;
import net.minecraft.core.Direction;

/**
 * Flywheel visual of the Low Shaft: Create's own shaft model lowered 4/16, plus Create's top belt run with end caps
 * (see {@link BeltTopInstances}) because the block carries entities like a belt segment.
 */
public class LowShaftVisual extends KineticBlockEntityVisual<LowShaftBlockEntity> implements SimpleTickableVisual {
    /** Axle centre is at y = 4/16, the block centre is 8/16. */
    public static final float DROP = -4.0F / 16.0F;

    protected final RotatingInstance shaft;
    private final BeltTopInstances top;

    public LowShaftVisual(VisualizationContext context, LowShaftBlockEntity blockEntity, float partialTick) {
        super(context, blockEntity, partialTick);
        shaft = instancerProvider().instancer(AllInstanceTypes.ROTATING, Models.partial(AllPartialModels.SHAFT))
                .createInstance()
                .rotateToFace(Direction.UP, rotationAxis())
                .setup(blockEntity)
                .setPosition(getVisualPosition())
                .nudge(0.0F, DROP, 0.0F);
        shaft.setChanged();
        top = new BeltTopInstances(context);
        refreshTop(true);
    }

    private void refreshTop(boolean force) {
        Direction.Axis axis = LowBeltBlockEntity.endTravelAxis(blockEntity.getBlockState());
        if (axis != null && top.update(force, blockEntity.getLevel(), blockEntity.getBlockPos(), blockEntity.getBlockState(),
                getVisualPosition(),
                axis, blockEntity.getSpeed(), RotatingInstance.colorFromBE(blockEntity))) {
            relight(top.instances());
        }
    }

    @Override
    public void tick(Context context) {
        refreshTop(false);
    }

    @Override
    public void update(float pt) {
        shaft.setup(blockEntity).setChanged();
        refreshTop(true);
    }

    @Override
    public void updateLight(float partialTick) {
        relight(shaft);
        relight(top.instances());
    }

    @Override
    protected void _delete() {
        shaft.delete();
        top.delete();
    }

    @Override
    public void collectCrumblingInstances(Consumer<Instance> consumer) {
        consumer.accept(shaft);
        for (Instance instance : top.instances()) {
            consumer.accept(instance);
        }
    }
}
