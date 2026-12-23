package dev.blightworks.client.visual;

import com.simibubi.create.AllPartialModels;
import dev.blightworks.block.low.LowBeltBlockEntity;
import dev.blightworks.block.low.LowShaftBlockEntity;
import dev.engine_room.flywheel.api.visualization.VisualizationContext;

/** Low Shaft: Create's shaft lowered 4/16, plus the belt top. */
public class LowShaftVisual extends LowEndVisual<LowShaftBlockEntity> {
    public LowShaftVisual(VisualizationContext context, LowShaftBlockEntity blockEntity, float partialTick) {
        super(context, blockEntity, partialTick, LowBeltBlockEntity.endTravelAxis(blockEntity.getBlockState()));
        spinOnAxis(AllPartialModels.SHAFT).nudge(0.0F, AXLE_DROP, 0.0F).setChanged();
    }
}
