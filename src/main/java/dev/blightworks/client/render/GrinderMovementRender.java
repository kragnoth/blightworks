package dev.blightworks.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.simibubi.create.AllPartialModels;
import com.simibubi.create.content.contraptions.behaviour.MovementContext;
import com.simibubi.create.content.contraptions.render.actor.MovementRenderBehaviour;
import com.simibubi.create.content.contraptions.render.actor.MovementRenderState;
import com.simibubi.create.foundation.lib.animation.AnimationTickHolder;
import com.simibubi.create.foundation.lib.render.CachedBuffers;
import com.simibubi.create.foundation.lib.render.SuperByteBuffer;
import dev.blightworks.block.grinder.GrinderHeadBlock;
import dev.blightworks.block.grinder.GrinderUpgrades;
import dev.blightworks.client.GrinderPartials;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.state.BlockState;
import org.joml.Matrix4f;

/** Spinning shaft and discs of a Grinder Head on a moving contraption, when Flywheel does not draw them. */
public final class GrinderMovementRender implements MovementRenderBehaviour {
    /** Degrees; from the render time, so the renderer and the Flywheel visual match. */
    public static float angle(MovementContext context) {
        return context.disabled ? 0.0F
                : AnimationTickHolder.getRenderTime() / 20.0F * context.getAnimationSpeed() % 360.0F;
    }

    @Override
    public MovementRenderState getRenderState(MovementContext context, PoseStack.Pose transform, Matrix4f worldMatrix,
            int light) {
        return new State(context.state, angle(context) * Mth.DEG_TO_RAD, context.localPos, transform, light,
                GrinderUpgrades.read(context.blockEntityData).blades().colour);
    }

    private record State(BlockState state, float angle, BlockPos pos, PoseStack.Pose transform, int light, int colour)
            implements MovementRenderState {
        @Override
        public void submit(PoseStack ms, SubmitNodeCollector collector) {
            Direction.Axis axle = state.getValue(GrinderHeadBlock.AXIS);
            // Create's shaft partial runs along Y: lay it on the axle, then spin about its own length
            SuperByteBuffer shaft = CachedBuffers.partial(AllPartialModels.SHAFT, state);
            shaft.transform(transform).translate(pos).center();
            if (axle == Direction.Axis.X) {
                shaft.rotateZ(-Mth.HALF_PI);
            } else if (axle == Direction.Axis.Z) {
                shaft.rotateX(Mth.HALF_PI);
            }
            shaft.rotateY(angle).uncenter().light(light).submit(ms, collector);

            // discs: authored along X (Z = turned 90 degrees about Y, as on a placed head) or along Y
            SuperByteBuffer blades = CachedBuffers.partial(
                    axle == Direction.Axis.Y ? GrinderPartials.BLADES_V : GrinderPartials.BLADES, state);
            blades.transform(transform).translate(pos).center();
            if (axle == Direction.Axis.Y) {
                blades.rotateY(angle);
            } else {
                if (axle == Direction.Axis.Z) {
                    blades.rotateY(-Mth.HALF_PI);
                }
                blades.rotateX(angle);
            }
            blades.uncenter().light(light).color(colour).submit(ms, collector);
        }
    }
}
