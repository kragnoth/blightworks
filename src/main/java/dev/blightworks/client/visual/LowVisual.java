package dev.blightworks.client.visual;

import com.simibubi.create.AllPartialModels.Partial;
import com.simibubi.create.AllSpriteShifts;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import com.simibubi.create.content.kinetics.base.KineticBlockEntityVisual;
import com.simibubi.create.foundation.lib.math.AngleHelper;
import com.simibubi.create.foundation.render.AllInstanceTypes;
import com.simibubi.create.foundation.render.ScrollInstance;
import dev.engine_room.flywheel.api.visualization.VisualizationContext;
import dev.engine_room.flywheel.lib.model.Models;
import net.minecraft.core.Direction;
import org.joml.Quaternionf;

/** Shared by the low belt blocks: pieces of Create's top belt run, lowered 5/16 so the top sits at 8/16. */
abstract class LowVisual<T extends KineticBlockEntity> extends KineticBlockEntityVisual<T> {
    private static final float BELT_DROP = -5.0F / 16.0F;
    /** Axle centre at 4/16 instead of 8/16. */
    static final float AXLE_DROP = -4.0F / 16.0F;
    /** Belt travel in sprite lengths per tick and RPM, as in Create's BeltVisual. */
    private static final float SCROLL_PER_TICK = 1.0F / (31.5F * 16.0F);

    LowVisual(VisualizationContext context, T blockEntity, float partialTick) {
        super(context, blockEntity, partialTick);
    }

    /** One belt piece facing {@code facing}; a START piece has its rounded cap on the opposite side. */
    ScrollInstance beltPiece(Partial partial, Direction facing) {
        ScrollInstance piece = add(AllInstanceTypes.SCROLLING, Models.partial(partial.flywheel()), pos);
        piece.position(getVisualPosition())
                .shift(0.0F, BELT_DROP, 0.0F)
                .rotation(new Quaternionf().rotationY(AngleHelper.rad(AngleHelper.horizontalAngle(facing))));
        scroll(piece, facing);
        return piece;
    }

    void scroll(ScrollInstance piece, Direction facing) {
        float speed = blockEntity.getSpeed() * facing.getAxisDirection().getStep()
                * (facing.getAxis() == Direction.Axis.X ? -1.0F : 1.0F);
        if (speed == 0.0F) {
            piece.originalSprite();
        } else {
            piece.setSpriteShift(AllSpriteShifts.BELT, 1.0F, 0.5F);
        }
        piece.speed(0.0F, speed * SCROLL_PER_TICK).setChanged();
    }
}
