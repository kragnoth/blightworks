package dev.blightworks.client.visual;

import com.simibubi.create.AllPartialModels;
import com.simibubi.create.content.kinetics.base.KineticBlockEntityVisual;
import com.simibubi.create.content.kinetics.base.RotatingInstance;
import com.simibubi.create.foundation.render.AllInstanceTypes;
import dev.blightworks.block.grinder.GrinderHeadBlockEntity;
import dev.blightworks.client.GrinderPartials;
import dev.engine_room.flywheel.api.instance.Instance;
import dev.engine_room.flywheel.api.visualization.VisualizationContext;
import dev.engine_room.flywheel.lib.model.Models;
import dev.engine_room.flywheel.lib.visual.SimpleTickableVisual;
import java.util.function.Consumer;
import net.minecraft.core.Direction;

/**
 * Flywheel visual of the Grinder Head: Create's own shaft model on the axle plus our saw-disc partial (vanilla
 * stonecutter saw texture), both spinning about the axle. The static casing/frame is the normal block model.
 *
 * <p>The axle axis is fixed for the lifetime of a visual: a block state change (wrench, rotation) makes Flywheel
 * rebuild the visual, so orientation is set once here and {@link #update} only refreshes speed; {@link #tick} applies the overstress tint.
 */
public class GrinderHeadVisual extends KineticBlockEntityVisual<GrinderHeadBlockEntity>
        implements SimpleTickableVisual {
    protected final RotatingInstance shaft;
    protected final RotatingInstance blades;
    private final Direction.Axis axle;

    public GrinderHeadVisual(VisualizationContext context, GrinderHeadBlockEntity blockEntity, float partialTick) {
        super(context, blockEntity, partialTick);
        axle = rotationAxis();

        shaft = instancerProvider().instancer(AllInstanceTypes.ROTATING, Models.partial(AllPartialModels.SHAFT))
                .createInstance();
        // rotateToFace multiplies onto the base rotation, so it must only ever run once per instance
        shaft.rotateToFace(Direction.UP, axle).setPosition(getVisualPosition());

        // Blades partial: authored with the axle along X (Z = X turned 90 degrees about Y) or along Y.
        blades = instancerProvider().instancer(AllInstanceTypes.ROTATING,
                Models.partial(axle == Direction.Axis.Y ? GrinderPartials.BLADES_V : GrinderPartials.BLADES))
                .createInstance();
        if (axle == Direction.Axis.Z) {
            blades.rotation.rotationY((float) -Math.PI / 2.0F);
        }
        blades.setPosition(getVisualPosition());

        refresh();
    }

    /** Speed and offset; orientation never changes here. */
    private void refresh() {
        shaft.setup(blockEntity, axle, blockEntity.getSpeed()).setChanged();
        blades.setup(blockEntity, axle, blockEntity.getSpeed()).setChanged();
    }

    /** Create's red/green overstress flash fades over several ticks, so it is applied per tick (as SingleAxisRotatingVisual does). */
    @Override
    public void tick(Context context) {
        applyOverstressEffect(blockEntity, shaft, blades);
    }

    @Override
    public void update(float pt) {
        refresh();
    }

    @Override
    public void updateLight(float partialTick) {
        relight(shaft, blades);
    }

    @Override
    protected void _delete() {
        shaft.delete();
        blades.delete();
    }

    @Override
    public void collectCrumblingInstances(Consumer<Instance> consumer) {
        consumer.accept(shaft);
        consumer.accept(blades);
    }
}
