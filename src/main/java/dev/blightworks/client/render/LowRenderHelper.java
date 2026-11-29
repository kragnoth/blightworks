package dev.blightworks.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.simibubi.create.AllPartialModels;
import com.simibubi.create.AllSpriteShifts;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import dev.blightworks.block.low.LowBeltBlock;
import dev.engine_room.flywheel.lib.model.baked.PartialModel;
import net.createmod.catnip.animation.AnimationTickHolder;
import net.createmod.catnip.math.AngleHelper;
import net.createmod.catnip.render.CachedBuffers;
import net.createmod.catnip.render.SpriteShiftEntry;
import net.createmod.catnip.render.SuperByteBuffer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Non-Flywheel drawing of the half-slab belt's top run, used by the fallback renderers. Same pieces, orientation and
 * scroll direction as {@code BeltTopInstances}/{@code LowBeltVisual}, computed the way Create's BeltRenderer does
 * its horizontal case (the two Create code paths are equivalent, so ours are too).
 */
final class LowRenderHelper {
    /** The run is lowered 5/16 so its top sits at 8/16 (same as the visuals). */
    static final float BELT_DROP = -5.0F / 16.0F;
    /** Axle centre at 4/16 instead of 8/16. */
    static final float AXLE_DROP = -4.0F / 16.0F;

    private LowRenderHelper() {}

    /** One belt piece facing {@code facing}; a START piece has its rounded cap on the side opposite {@code facing}. */
    static void beltPiece(KineticBlockEntity be, PartialModel partial, Direction facing, PoseStack ms,
            VertexConsumer vb, int light) {
        BlockState state = be.getBlockState();
        SuperByteBuffer buffer = CachedBuffers.partial(partial, state);
        float speed = be.getSpeed();
        if (speed != 0.0F) {
            float time = AnimationTickHolder.getRenderTime(be.getLevel()) * facing.getAxisDirection().getStep();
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
                .light(light)
                .renderInto(ms, vb);
    }

    /** Top run on an end block (Low Shaft / Low Shaft with Gear): caps on every side without a segment. */
    static void endTop(KineticBlockEntity be, Direction.Axis travel, PoseStack ms, MultiBufferSource buffers,
            int light) {
        if (travel == null) {
            return;
        }
        VertexConsumer vb = buffers.getBuffer(RenderType.solid());
        Level level = be.getLevel();
        BlockPos pos = be.getBlockPos();
        Direction neg = Direction.fromAxisAndDirection(travel, Direction.AxisDirection.NEGATIVE);
        Direction posDir = neg.getOpposite();
        boolean beltNeg = hasBelt(level, pos.relative(neg), travel);
        boolean beltPos = hasBelt(level, pos.relative(posDir), travel);
        if (beltNeg && beltPos) {
            beltPiece(be, AllPartialModels.BELT_MIDDLE, posDir, ms, vb, light);
        } else if (beltNeg) {
            beltPiece(be, AllPartialModels.BELT_START, neg, ms, vb, light);
        } else if (beltPos) {
            beltPiece(be, AllPartialModels.BELT_START, posDir, ms, vb, light);
        } else {
            beltPiece(be, AllPartialModels.BELT_START, neg, ms, vb, light);
            beltPiece(be, AllPartialModels.BELT_START, posDir, ms, vb, light);
        }
    }

    private static boolean hasBelt(Level level, BlockPos pos, Direction.Axis axis) {
        if (level == null) {
            return false;
        }
        BlockState state = level.getBlockState(pos);
        return state.getBlock() instanceof LowBeltBlock && state.getValue(LowBeltBlock.FACING).getAxis() == axis;
    }
}
