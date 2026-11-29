package dev.blightworks.client.visual;

import com.simibubi.create.AllPartialModels;
import com.simibubi.create.content.kinetics.base.KineticBlockEntityVisual;
import com.simibubi.create.content.kinetics.base.RotatingInstance;
import com.simibubi.create.foundation.render.AllInstanceTypes;
import dev.blightworks.block.grinder.GrinderHeadBlock;
import dev.blightworks.block.grinder.GrinderHeadBlockEntity;
import dev.blightworks.client.GrinderPartials;
import dev.engine_room.flywheel.api.instance.Instance;
import dev.engine_room.flywheel.api.visualization.VisualizationContext;
import dev.engine_room.flywheel.lib.model.Models;
import java.util.function.Consumer;
import net.minecraft.core.Direction;
import org.joml.Quaternionf;

/**
 * Flywheel visual of the Grinder Head: Create's own shaft model on the axle plus our saw-disc partial (vanilla
 * stonecutter saw texture), both spinning about the axle. The static casing/frame is the normal block model.
 */
public class GrinderHeadVisual extends KineticBlockEntityVisual<GrinderHeadBlockEntity> {
    protected final RotatingInstance shaft;
    protected RotatingInstance blades;
    private int bladeModel;

    public GrinderHeadVisual(VisualizationContext context, GrinderHeadBlockEntity blockEntity, float partialTick) {
        super(context, blockEntity, partialTick);
        shaft = instancerProvider().instancer(AllInstanceTypes.ROTATING, Models.partial(AllPartialModels.SHAFT))
                .createInstance();
        bladeModel = rotation()[2];
        blades = createBlades();
        apply();
    }

    private int[] rotation() {
        return GrinderHeadBlock.modelRotation(blockEntity.getBlockState().getValue(GrinderHeadBlock.FACING),
                rotationAxis());
    }

    private RotatingInstance createBlades() {
        return instancerProvider().instancer(AllInstanceTypes.ROTATING,
                Models.partial(bladeModel == 0 ? GrinderPartials.BLADES : GrinderPartials.BLADES_V)).createInstance();
    }

    private void apply() {
        int[] xy = rotation();
        if (xy[2] != bladeModel) {
            blades.delete();
            bladeModel = xy[2];
            blades = createBlades();
        }
        Direction.Axis axle = rotationAxis();
        Quaternionf q = new Quaternionf()
                .rotateY((float) Math.toRadians(-xy[1]))
                .rotateX((float) Math.toRadians(-xy[0]));
        // The axle is at the block centre again (a regulation shaft position), so no offset is needed.
        shaft.rotateToFace(Direction.UP, axle).setup(blockEntity).setPosition(getVisualPosition()).setChanged();

        blades.setup(blockEntity, axle, blockEntity.getSpeed()).setPosition(getVisualPosition());
        blades.rotation.set(q);
        blades.setChanged();
    }

    @Override
    public void update(float pt) {
        apply();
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
