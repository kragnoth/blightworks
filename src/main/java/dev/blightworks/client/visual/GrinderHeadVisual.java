package dev.blightworks.client.visual;

import com.simibubi.create.content.kinetics.base.KineticBlockEntityVisual;
import dev.blightworks.block.grinder.GrinderHeadBlockEntity;
import dev.blightworks.client.GrinderPartials;
import dev.engine_room.flywheel.api.visualization.VisualizationContext;
import net.minecraft.core.Direction;

/** Grinder Head: Create's shaft on the axle plus the saw discs. The frame is the normal block model. */
public class GrinderHeadVisual extends KineticBlockEntityVisual<GrinderHeadBlockEntity> {
    public GrinderHeadVisual(VisualizationContext context, GrinderHeadBlockEntity blockEntity, float partialTick) {
        super(context, blockEntity, partialTick);
        shaft();
        // discs: authored along X (turned onto Z for a Z axle) or along Y
        switch (rotationAxis()) {
            case X -> spin(GrinderPartials.BLADES, Direction.EAST, Direction.EAST);
            case Y -> spin(GrinderPartials.BLADES_V, Direction.UP, Direction.UP);
            case Z -> spin(GrinderPartials.BLADES, Direction.EAST, Direction.SOUTH);
        }
    }
}
