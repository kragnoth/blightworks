package dev.blightworks.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.simibubi.create.AllPartialModels;
import com.simibubi.create.AllPartialModels.Partial;
import com.simibubi.create.AllSpriteShifts;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import com.simibubi.create.content.kinetics.base.KineticBlockEntityRenderer;
import com.simibubi.create.foundation.lib.math.AngleHelper;
import com.simibubi.create.foundation.lib.render.CachedBuffers;
import com.simibubi.create.foundation.lib.render.SpriteShiftEntry;
import com.simibubi.create.foundation.lib.render.SuperByteBuffer;
import dev.blightworks.block.low.EndLinks;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Drawing of the half-slab belt's top run, the same pieces, orientation and scroll direction as Create's BeltRenderer
 * horizontal case. 26.1.2: values come from {@link LowRenderState} (extract), pieces are submitted (used when Flywheel is off).
 */
final class LowRenderHelper {
    /** The run is lowered 5/16 so its top sits at 8/16. */
    static final float BELT_DROP = -5.0F / 16.0F;
    /** Axle centre at 4/16 instead of 8/16. */
    static final float AXLE_DROP = -4.0F / 16.0F;

    private LowRenderHelper() {}

    /** Common kinetic values (state, speed, render time). */
    static void extractKinetic(KineticBlockEntity be, LowRenderState state, float partialTicks) {
        state.state = be.getBlockState();
        state.speed = be.getSpeed();
        state.tint = be.effects.tint(); // create-only
        state.renderTime = KineticBlockEntityRenderer.getRenderTime(be.getLevel(), partialTicks);
    }

    /** Which sides of an end block (Low Shaft / Low Shaft with Gear) have a belt segment, for {@link #endTop}. */
    static void extractEnd(KineticBlockEntity be, Direction.Axis travel, LowRenderState state) {
        state.travel = travel;
        if (travel == null) {
            return;
        }
        Level level = be.getLevel();
        BlockPos pos = be.getBlockPos();
        Direction neg = Direction.fromAxisAndDirection(travel, Direction.AxisDirection.NEGATIVE);
        BlockState self = be.getBlockState();
        state.beltNeg = level != null && EndLinks.beltOnSide(self, neg, level.getBlockState(pos.relative(neg)));
        state.beltPos = level != null
                && EndLinks.beltOnSide(self, neg.getOpposite(), level.getBlockState(pos.relative(neg.getOpposite())));
    }

    /** One belt piece facing {@code facing}; a START piece has its rounded cap on the side opposite {@code facing}. */
    static void beltPiece(LowRenderState state, Partial partial, Direction facing, PoseStack ms,
            SubmitNodeCollector collector) {
        SuperByteBuffer buffer = CachedBuffers.partial(partial, state.state);
        float speed = state.speed;
        if (speed != 0.0F) {
            float time = state.renderTime * facing.getAxisDirection().getStep();
            if (facing.getAxis() == Direction.Axis.X) {
                speed = -speed;
            }
            SpriteShiftEntry shift = AllSpriteShifts.BELT;
            float spriteSize = shift.getTarget().getV1() - shift.getTarget().getV0();
            double scroll = speed * time / (31.5D * 16.0D);
            scroll = scroll - Math.floor(scroll);
            buffer.shiftUVScrolling(shift, (float) (scroll * spriteSize * 0.5D));
        }
        buffer.translateY(BELT_DROP)
                .rotateCentered(AngleHelper.rad(AngleHelper.horizontalAngle(facing)), Direction.UP)
                .light(state.lightCoords)
                .submit(ms, collector);
    }

    /** Top run on an end block: caps on every side without a segment. */
    static void endTop(LowRenderState state, PoseStack ms, SubmitNodeCollector collector) {
        Direction.Axis travel = state.travel;
        if (travel == null) {
            return;
        }
        Direction neg = Direction.fromAxisAndDirection(travel, Direction.AxisDirection.NEGATIVE);
        Direction posDir = neg.getOpposite();
        if (state.beltNeg && state.beltPos) {
            beltPiece(state, AllPartialModels.BELT_MIDDLE, posDir, ms, collector);
        } else if (state.beltNeg) {
            beltPiece(state, AllPartialModels.BELT_START, neg, ms, collector);
        } else if (state.beltPos) {
            beltPiece(state, AllPartialModels.BELT_START, posDir, ms, collector);
        } else {
            beltPiece(state, AllPartialModels.BELT_START, neg, ms, collector);
            beltPiece(state, AllPartialModels.BELT_START, posDir, ms, collector);
        }
    }
}
