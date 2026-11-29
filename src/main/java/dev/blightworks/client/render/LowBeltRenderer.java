package dev.blightworks.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.simibubi.create.AllPartialModels;
import com.simibubi.create.foundation.blockEntity.renderer.SafeBlockEntityRenderer;
import dev.blightworks.block.low.LowBeltBlock;
import dev.blightworks.block.low.LowBeltBlockEntity;
import dev.engine_room.flywheel.api.visualization.VisualizationManager;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;

/** Fallback for {@code LowBeltVisual} when Flywheel visualization is unavailable. */
public class LowBeltRenderer extends SafeBlockEntityRenderer<LowBeltBlockEntity> {
    public LowBeltRenderer(BlockEntityRendererProvider.Context context) {}

    @Override
    protected void renderSafe(LowBeltBlockEntity be, float partialTicks, PoseStack ms, MultiBufferSource buffers,
            int light, int overlay) {
        if (VisualizationManager.supportsVisualization(be.getLevel())) {
            return;
        }
        LowRenderHelper.beltPiece(be, AllPartialModels.BELT_MIDDLE, be.getBlockState().getValue(LowBeltBlock.FACING),
                ms, buffers.getBuffer(RenderType.solid()), light);
    }
}
