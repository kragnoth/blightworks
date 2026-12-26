package dev.blightworks.client.visual;

import com.simibubi.create.content.kinetics.base.KineticBlockEntityVisual;
import com.simibubi.create.content.kinetics.base.RotatingInstance;
import dev.blightworks.block.grinder.GrinderHeadBlockEntity;
import dev.blightworks.client.GrinderPartials;
import dev.engine_room.flywheel.api.visual.TickableVisual; // create-only
import dev.engine_room.flywheel.api.visualization.VisualizationContext;
import net.minecraft.core.Direction;

/** Grinder Head: Create's shaft on the axle plus the saw discs. The frame is the normal block model. */
public class GrinderHeadVisual extends KineticBlockEntityVisual<GrinderHeadBlockEntity> {
    private final RotatingInstance blades;
    private int colour = -1;

    public GrinderHeadVisual(VisualizationContext context, GrinderHeadBlockEntity blockEntity, float partialTick) {
        super(context, blockEntity, partialTick);
        shaft();
        // discs: authored along X (turned onto Z for a Z axle) or along Y
        blades = switch (rotationAxis()) {
            case X -> spin(GrinderPartials.BLADES, Direction.EAST, Direction.EAST);
            case Y -> spin(GrinderPartials.BLADES_V, Direction.UP, Direction.UP);
            case Z -> spin(GrinderPartials.BLADES, Direction.EAST, Direction.SOUTH);
        };
        colour(blockEntity.upgrades().blades().colour);
    }

    /** The discs take their upgrade's colour, known after every sync. */
    @Override
    public void update(float partialTick) {
        super.update(partialTick);
        colour(blockEntity.upgrades().blades().colour);
    }

    private void colour(int want) {
        if (want != colour) {
            colour = want;
            blades.colorArgb(want).setChanged();
        }
    }

    // Create's overstress flash wins while it lasts; Slagworks has none
    @Override // create-only
    public void tick(TickableVisual.Context context) { // create-only
        super.tick(context); // create-only
        int flash = blockEntity.effects.tint(); // create-only
        colour(flash == -1 ? blockEntity.upgrades().blades().colour : flash); // create-only
    } // create-only
}
