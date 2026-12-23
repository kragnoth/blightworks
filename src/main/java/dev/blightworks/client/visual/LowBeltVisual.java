package dev.blightworks.client.visual;

import com.simibubi.create.AllPartialModels;
import com.simibubi.create.foundation.render.ScrollInstance;
import dev.blightworks.block.low.LowBeltBlock;
import dev.blightworks.block.low.LowBeltBlockEntity;
import dev.engine_room.flywheel.api.visualization.VisualizationContext;
import net.minecraft.core.Direction;

/** A belt segment: only the top run, the casing body hides the return run. */
public class LowBeltVisual extends LowVisual<LowBeltBlockEntity> {
    private final Direction facing = blockState.getValue(LowBeltBlock.FACING);
    private final ScrollInstance belt;

    public LowBeltVisual(VisualizationContext context, LowBeltBlockEntity blockEntity, float partialTick) {
        super(context, blockEntity, partialTick);
        belt = beltPiece(AllPartialModels.BELT_MIDDLE, facing);
    }

    @Override
    public void update(float partialTick) {
        super.update(partialTick);
        scroll(belt, facing);
    }
}
