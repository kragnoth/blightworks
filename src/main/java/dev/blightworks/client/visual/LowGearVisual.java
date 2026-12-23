package dev.blightworks.client.visual;

import com.simibubi.create.AllPartialModels;
import dev.blightworks.block.low.LowGearBlock;
import dev.blightworks.block.low.LowGearBlockEntity;
import dev.engine_room.flywheel.api.visualization.VisualizationContext;
import dev.engine_room.flywheel.lib.model.Models;
import net.minecraft.core.Direction;

/**
 * Low Shaft with Gear: a half shaft on every shaft face (both axle stubs and the DOWN input), all at the block's own
 * speed (a rigid axle, not a gearbox), lowered 4/16, plus the belt top.
 */
public class LowGearVisual extends LowEndVisual<LowGearBlockEntity> {
    public LowGearVisual(VisualizationContext context, LowGearBlockEntity blockEntity, float partialTick) {
        super(context, blockEntity, partialTick, blockEntity.getBlockState().getValue(LowGearBlock.AXIS));
        Direction.Axis travel = blockState.getValue(LowGearBlock.AXIS);
        for (Direction direction : Direction.values()) {
            // same faces as LowGearBlock.hasShaftTowards
            if (direction != Direction.UP && direction.getAxis() != travel) {
                spin(Models.partial(AllPartialModels.SHAFT_HALF.flywheel()), Direction.SOUTH, direction, pos,
                        part -> part.setup(blockEntity, direction.getAxis()))
                        .nudge(0.0F, AXLE_DROP, 0.0F).setChanged();
            }
        }
    }
}
