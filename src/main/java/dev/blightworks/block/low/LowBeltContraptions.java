package dev.blightworks.block.low;

import com.simibubi.create.api.contraption.BlockMovementChecks;
import com.simibubi.create.api.contraption.BlockMovementChecks.CheckResult;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Contraption behaviour of the half-slab belt, mirroring Create's belt.
 *
 * <p>Vanilla pistons never move these blocks (every one has a block entity, and vanilla refuses to push those),
 * the same as Create's belt. Create contraptions (mechanical piston, bearing, gantry, ...) do move Create belts,
 * and grabbing any part of a Create belt pulls in the whole chain ({@code Contraption.moveBelt}). The same is done
 * here with an attached check: a segment is attached to its neighbours along the run, and an end block is attached
 * to the segment it drives, so the whole belt, both end blocks included, always moves as one piece.
 */
public final class LowBeltContraptions {
    private LowBeltContraptions() {}

    public static void register() {
        BlockMovementChecks.registerAttachedCheck((state, world, pos, direction) -> {
            Direction.Axis axis = travelAxis(state);
            if (axis == null || direction.getAxis() != axis) {
                return CheckResult.PASS;
            }
            BlockState neighbour = world.getBlockState(pos.relative(direction));
            boolean selfIsBelt = BeltRuns.isBelt(state, axis);
            boolean neighbourIsBelt = BeltRuns.isBelt(neighbour, axis);
            // segment <-> segment, segment <-> end, end <-> segment; end <-> end only for a direct pair
            if (neighbourIsBelt || selfIsBelt && travelAxis(neighbour) == axis
                    || !selfIsBelt && EndLinks.pair(state, direction, neighbour)) {
                return CheckResult.SUCCESS;
            }
            return CheckResult.PASS;
        });
    }

    /** Travel axis of a segment or an end block, else null. */
    private static Direction.Axis travelAxis(BlockState state) {
        if (state.getBlock() instanceof LowBeltBlock) {
            return state.getValue(LowBeltBlock.FACING).getAxis();
        }
        return LowBeltBlockEntity.endTravelAxis(state);
    }
}
