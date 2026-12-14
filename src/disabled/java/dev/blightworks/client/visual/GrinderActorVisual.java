package dev.blightworks.client.visual;

import com.simibubi.create.AllPartialModels;
import com.simibubi.create.content.contraptions.behaviour.MovementContext;
import com.simibubi.create.content.contraptions.render.ActorVisual;
import com.simibubi.create.foundation.virtualWorld.VirtualRenderWorld;
import dev.blightworks.block.grinder.GrinderHeadBlock;
import dev.blightworks.client.GrinderPartials;
import dev.engine_room.flywheel.api.visualization.VisualizationContext;
import dev.engine_room.flywheel.lib.instance.InstanceTypes;
import dev.engine_room.flywheel.lib.instance.TransformedInstance;
import dev.engine_room.flywheel.lib.model.Models;
import com.simibubi.create.foundation.lib.animation.AnimationTickHolder;
import com.simibubi.create.foundation.lib.math.AngleHelper;
import net.minecraft.core.Direction;

/**
 * Grinder Head on a moving contraption (Flywheel): the shaft and saw discs spin with the contraption's motion,
 * the way Create's drill head does ({@code DrillActorVisual}). The frame is the normal block model.
 */
public class GrinderActorVisual extends ActorVisual {
    private final TransformedInstance shaft;
    private final TransformedInstance blades;
    private final Direction.Axis axle;

    private double rotation;
    private double previousRotation;

    public GrinderActorVisual(VisualizationContext visualizationContext, VirtualRenderWorld world, MovementContext context) {
        super(visualizationContext, world, context);
        axle = context.state.getValue(GrinderHeadBlock.AXIS);
        shaft = instancerProvider.instancer(InstanceTypes.TRANSFORMED, Models.partial(AllPartialModels.SHAFT))
                .createInstance();
        blades = instancerProvider.instancer(InstanceTypes.TRANSFORMED,
                Models.partial(axle == Direction.Axis.Y ? GrinderPartials.BLADES_V : GrinderPartials.BLADES))
                .createInstance();
    }

    @Override
    public void tick() {
        previousRotation = rotation;
        if (context.disabled) {
            return;
        }
        rotation = (rotation + context.getAnimationSpeed() / 20.0F) % 360.0D;
    }

    @Override
    public void beginFrame() {
        float angle = (float) AngleHelper.angleLerp(AnimationTickHolder.getPartialTicks(), previousRotation, rotation);

        // Create's shaft partial runs along Y: lay it on the axle, then spin about its own length
        shaft.setIdentityTransform().translate(context.localPos).center();
        if (axle == Direction.Axis.X) {
            shaft.rotateZDegrees(90.0F);
        } else if (axle == Direction.Axis.Z) {
            shaft.rotateXDegrees(90.0F);
        }
        shaft.rotateYDegrees(angle).uncenter().setChanged();

        // discs: authored along X (Z = turned 90 degrees about Y, as on a placed head) or along Y
        blades.setIdentityTransform().translate(context.localPos).center();
        if (axle == Direction.Axis.Y) {
            blades.rotateYDegrees(angle);
        } else {
            if (axle == Direction.Axis.Z) {
                blades.rotateYDegrees(-90.0F);
            }
            blades.rotateXDegrees(angle);
        }
        blades.uncenter().setChanged();
    }

    @Override
    protected void _delete() {
        shaft.delete();
        blades.delete();
    }
}
