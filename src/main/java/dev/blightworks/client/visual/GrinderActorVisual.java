package dev.blightworks.client.visual;

import com.simibubi.create.AllPartialModels;
import com.simibubi.create.content.contraptions.behaviour.MovementContext;
import com.simibubi.create.content.contraptions.render.ActorVisual;
import dev.blightworks.block.grinder.GrinderHeadBlock;
import dev.blightworks.client.GrinderPartials;
import dev.blightworks.client.render.GrinderMovementRender;
import dev.engine_room.flywheel.api.visualization.VisualizationContext;
import dev.engine_room.flywheel.lib.instance.InstanceTypes;
import dev.engine_room.flywheel.lib.instance.TransformedInstance;
import dev.engine_room.flywheel.lib.model.Models;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;

/**
 * Grinder Head on a moving contraption (Flywheel): same pose and angle as {@link GrinderMovementRender}. The frame is
 * the normal block model. Not in the Slagworks jar: Slagworks has no actor visuals, its contraptions use the renderer.
 */
public class GrinderActorVisual extends ActorVisual {
    private final TransformedInstance shaft;
    private final TransformedInstance blades;
    private final Direction.Axis axle;

    public GrinderActorVisual(VisualizationContext visualizationContext, BlockGetter world, MovementContext context) {
        super(visualizationContext, world, context);
        axle = context.state.getValue(GrinderHeadBlock.AXIS);
        shaft = instancerProvider.instancer(InstanceTypes.TRANSFORMED,
                Models.partial(AllPartialModels.SHAFT.flywheel())).createInstance();
        blades = instancerProvider.instancer(InstanceTypes.TRANSFORMED, Models.partial(
                (axle == Direction.Axis.Y ? GrinderPartials.BLADES_V : GrinderPartials.BLADES).flywheel()))
                .createInstance();
        blades.colorArgb(dev.blightworks.block.grinder.GrinderUpgrades.read(context.blockEntityData).blades().colour);
    }

    @Override
    public void beginFrame() {
        float angle = GrinderMovementRender.angle(context);
        shaft.setIdentityTransform().translate(context.localPos).center();
        if (axle == Direction.Axis.X) {
            shaft.rotateZDegrees(-90.0F);
        } else if (axle == Direction.Axis.Z) {
            shaft.rotateXDegrees(90.0F);
        }
        shaft.rotateYDegrees(angle).uncenter().setChanged();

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
