package dev.blightworks.client.visual;

import com.simibubi.create.AllPartialModels;
import com.simibubi.create.AllSpriteShifts;
import com.simibubi.create.content.kinetics.base.KineticBlockEntityVisual;
import com.simibubi.create.content.kinetics.base.RotatingInstance;
import com.simibubi.create.foundation.render.AllInstanceTypes;
import dev.blightworks.block.low.LowBeltBlock;
import dev.blightworks.block.low.LowBeltBlockEntity;
import dev.engine_room.flywheel.api.instance.Instance;
import dev.engine_room.flywheel.api.visualization.VisualizationContext;
import dev.engine_room.flywheel.lib.model.Models;
import java.util.function.Consumer;
import com.simibubi.create.content.kinetics.belt.BeltVisual;
import com.simibubi.create.content.processing.burner.ScrollInstance;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import org.joml.Quaternionf;

/**
 * Flywheel visual of a belt segment: ONLY Create's top belt run (the casing body hides the return run), using
 * Create's own partial model and sprite shift so resource packs apply. Orientation and scroll direction copy the
 * horizontal case of Create's BeltVisual. The run is lowered 5/16 so its top sits at 8/16.
 */
public class LowBeltVisual extends KineticBlockEntityVisual<LowBeltBlockEntity> {
    private static final float DROP = -5.0F / 16.0F;

    protected final ScrollInstance belt;

    public LowBeltVisual(VisualizationContext context, LowBeltBlockEntity blockEntity, float partialTick) {
        super(context, blockEntity, partialTick);
        belt = instancerProvider().instancer(AllInstanceTypes.SCROLLING,
                Models.partial(AllPartialModels.BELT_MIDDLE)).createInstance();
        setup();
    }

    private void setup() {
        Direction facing = blockState.getValue(LowBeltBlock.FACING);
        boolean alongX = facing.getAxis() == Direction.Axis.X;
        float speed = blockEntity.getSpeed();
        if ((facing.getAxisDirection() == Direction.AxisDirection.NEGATIVE) ^ alongX) {
            speed = -speed;
        }
        float rotY = facing.toYRot() + (alongX ? 180.0F : 0.0F);
        Quaternionf q = new Quaternionf().rotationXYZ(0.0F, rotY * Mth.DEG_TO_RAD, 0.0F);

        belt.setSpriteShift(AllSpriteShifts.BELT, 1.0F, BeltVisual.SCROLL_FACTOR_OTHERWISE)
                .position(getVisualPosition())
                .shift(0.0F, DROP, 0.0F)
                .rotation(q)
                .speed(0.0F, speed * BeltVisual.MAGIC_SCROLL_MULTIPLIER)
                .offset(0.0F, BeltVisual.SCROLL_OFFSET_OTHERWISE)
                .colorRgb(RotatingInstance.colorFromBE(blockEntity))
                .setChanged();
    }

    @Override
    public void update(float pt) {
        setup();
    }

    @Override
    public void updateLight(float partialTick) {
        relight(belt);
    }

    @Override
    protected void _delete() {
        belt.delete();
    }

    @Override
    public void collectCrumblingInstances(Consumer<Instance> consumer) {
        consumer.accept(belt);
    }
}
