package dev.blightworks.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.simibubi.create.AllPartialModels;
import com.simibubi.create.content.kinetics.base.KineticBlockEntityRenderer;
import com.simibubi.create.foundation.blockEntity.renderer.SafeBlockEntityRenderer;
import dev.blightworks.block.low.LowGearBlock;
import dev.blightworks.block.low.LowGearBlockEntity;
import dev.engine_room.flywheel.api.visualization.VisualizationManager;
import net.createmod.catnip.render.CachedBuffers;
import net.createmod.catnip.render.SuperByteBuffer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.Direction;

/**
 * Fallback for {@code LowGearVisual}: a half shaft on every shaft face (both axle stubs and the DOWN input), all at
 * the block's own speed (rigid axle, no gearbox sign flips), lowered 4/16, plus the belt top run.
 */
public class LowGearRenderer extends SafeBlockEntityRenderer<LowGearBlockEntity> {
    public LowGearRenderer(BlockEntityRendererProvider.Context context) {}

    @Override
    protected void renderSafe(LowGearBlockEntity be, float partialTicks, PoseStack ms, MultiBufferSource buffers,
            int light, int overlay) {
        if (VisualizationManager.supportsVisualization(be.getLevel())) {
            return;
        }
        Direction.Axis travel = be.getBlockState().getValue(LowGearBlock.AXIS);
        VertexConsumer vb = buffers.getBuffer(RenderType.solid());
        for (Direction direction : Direction.values()) {
            if (direction == Direction.UP || direction.getAxis() == travel) {
                continue; // same faces as LowGearBlock.hasShaftTowards
            }
            Direction.Axis axis = direction.getAxis();
            SuperByteBuffer half = CachedBuffers.partialFacing(AllPartialModels.SHAFT_HALF, be.getBlockState(),
                    direction);
            half.translateY(LowRenderHelper.AXLE_DROP);
            KineticBlockEntityRenderer.kineticRotationTransform(half, be, axis,
                            KineticBlockEntityRenderer.getAngleForBe(be, be.getBlockPos(), axis), light)
                    .renderInto(ms, vb);
        }
        LowRenderHelper.endTop(be, travel, ms, buffers, light);
    }
}
