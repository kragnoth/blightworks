package dev.blightworks.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.simibubi.create.content.kinetics.base.KineticBlockEntityRenderer;
import com.simibubi.create.foundation.blockEntity.renderer.SafeBlockEntityRenderer;
import dev.blightworks.block.low.LowBeltBlockEntity;
import dev.blightworks.block.low.LowShaftBlock;
import dev.blightworks.block.low.LowShaftBlockEntity;
import dev.engine_room.flywheel.api.visualization.VisualizationManager;
import net.createmod.catnip.render.CachedBuffers;
import net.createmod.catnip.render.SuperByteBuffer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.Direction;

/** Fallback for {@code LowShaftVisual}: Create's shaft lowered 4/16 plus the belt top run. */
public class LowShaftRenderer extends SafeBlockEntityRenderer<LowShaftBlockEntity> {
    public LowShaftRenderer(BlockEntityRendererProvider.Context context) {}

    @Override
    protected void renderSafe(LowShaftBlockEntity be, float partialTicks, PoseStack ms, MultiBufferSource buffers,
            int light, int overlay) {
        if (VisualizationManager.supportsVisualization(be.getLevel())) {
            return;
        }
        Direction.Axis axis = be.getBlockState().getValue(LowShaftBlock.HORIZONTAL_AXIS);
        SuperByteBuffer shaft = CachedBuffers.block(KineticBlockEntityRenderer.KINETIC_BLOCK,
                KineticBlockEntityRenderer.shaft(axis));
        shaft.translateY(LowRenderHelper.AXLE_DROP);
        KineticBlockEntityRenderer.kineticRotationTransform(shaft, be, axis,
                        KineticBlockEntityRenderer.getAngleForBe(be, be.getBlockPos(), axis), light)
                .renderInto(ms, buffers.getBuffer(RenderType.cutoutMipped()));
        LowRenderHelper.endTop(be, LowBeltBlockEntity.endTravelAxis(be.getBlockState()), ms, buffers, light);
    }
}
