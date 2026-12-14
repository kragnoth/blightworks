package dev.blightworks.client.render;

import com.simibubi.create.AllPartialModels;
import com.simibubi.create.content.contraptions.behaviour.MovementContext;
import com.simibubi.create.content.contraptions.render.ContraptionMatrices;
import com.simibubi.create.foundation.virtualWorld.VirtualRenderWorld;
import dev.blightworks.block.grinder.GrinderHeadBlock;
import dev.blightworks.client.GrinderPartials;
import com.simibubi.create.foundation.lib.animation.AnimationTickHolder;
import com.simibubi.create.foundation.lib.render.CachedBuffers;
import com.simibubi.create.foundation.lib.render.SuperByteBuffer;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;

/** Fallback for {@code GrinderActorVisual} when Flywheel is off: spinning shaft and discs on a moving contraption. */
public final class GrinderContraptionRenderer {
    private GrinderContraptionRenderer() {}

    public static void render(MovementContext context, VirtualRenderWorld renderWorld, ContraptionMatrices matrices,
            MultiBufferSource buffer) {
        BlockState state = context.state;
        Direction.Axis axle = state.getValue(GrinderHeadBlock.AXIS);
        float time = AnimationTickHolder.getRenderTime() / 20.0F;
        float angle = (time * context.getAnimationSpeed()) % 360.0F;
        int light = LevelRenderer.getLightColor(renderWorld, context.localPos);  // PORT? 0.00 LevelRenderer.getLightColor(BlockAndTintGetter, BlockPos) -> int: removed, no replacement found

        SuperByteBuffer shaft = CachedBuffers.partial(AllPartialModels.SHAFT, state);
        shaft.transform(matrices.getModel()).center();
        if (axle == Direction.Axis.X) {
            shaft.rotateZDegrees(90.0F);
        } else if (axle == Direction.Axis.Z) {
            shaft.rotateXDegrees(90.0F);
        }
        shaft.rotateYDegrees(angle).uncenter()
                .light(light)
                .useLevelLight(context.world, matrices.getWorld())
                .renderInto(matrices.getViewProjection(), buffer.getBuffer(RenderType.solid()));  // PORT? 0.00 RenderType.solid() -> RenderType: removed, no replacement found

        SuperByteBuffer blades = CachedBuffers.partial(
                axle == Direction.Axis.Y ? GrinderPartials.BLADES_V : GrinderPartials.BLADES, state);
        blades.transform(matrices.getModel()).center();
        if (axle == Direction.Axis.Y) {
            blades.rotateYDegrees(angle);
        } else {
            if (axle == Direction.Axis.Z) {
                blades.rotateYDegrees(-90.0F);
            }
            blades.rotateXDegrees(angle);
        }
        blades.uncenter()
                .light(light)
                .useLevelLight(context.world, matrices.getWorld())
                .renderInto(matrices.getViewProjection(), buffer.getBuffer(RenderType.cutoutMipped()));  // PORT? 0.00 RenderType.cutoutMipped() -> RenderType: removed, no replacement found
    }
}
