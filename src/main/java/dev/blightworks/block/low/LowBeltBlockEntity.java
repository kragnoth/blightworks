package dev.blightworks.block.low;

import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import dev.blightworks.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Kinetic block entity of a belt segment. Rotation is passed along the belt line (end shaft - segments - end shaft)
 * with ratio 1 through {@link #link}; the shaft entities call the same helper. Create's propagator evaluates both
 * directions, so BOTH sides must answer non-zero. Carries entities via {@link BeltCarrier}.
 */
public class LowBeltBlockEntity extends KineticBlockEntity implements BeltCarrying {
    private final BeltCarrier carrier = new BeltCarrier();

    public LowBeltBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.LOW_BELT.get(), pos, state);
    }

    @Override
    public BeltCarrier beltCarrier() {
        return carrier;
    }

    @Override
    public void tick() {
        super.tick();
        carrier.tick(level, worldPosition, getSpeed(), getBlockState().getValue(LowBeltBlock.FACING).getAxis());
    }

    /** SmartBlockEntity.setRemoved() is final; its hook is remove(). */
    @Override
    public void remove() {
        super.remove();
        carrier.clear();
    }

    @Override
    public float propagateRotationTo(KineticBlockEntity target, BlockState stateFrom, BlockState stateTo,
            BlockPos diff, boolean connectedViaAxes, boolean connectedViaCogs) {
        return link(stateFrom, stateTo, diff);
    }

    @Override
    protected boolean isNoisy() {
        return false;
    }

    /** Travel axis an end block (low shaft or low gear) accepts a belt on, or null for other blocks. */
    private static Direction.Axis travelAxisOfEnd(BlockState state) {
        if (state.getBlock() instanceof LowShaftBlock) {
            Direction.Axis shaft = state.getValue(LowShaftBlock.HORIZONTAL_AXIS);
            return shaft == Direction.Axis.X ? Direction.Axis.Z : Direction.Axis.X;
        }
        if (state.getBlock() instanceof LowGearBlock) {
            return state.getValue(LowGearBlock.AXIS);
        }
        return null;
    }

    /** Ratio 1 between two blocks that are neighbours along a belt line, else 0 (at least one must be a belt). */
    public static float link(BlockState from, BlockState to, BlockPos diff) {
        if (diff.getY() != 0 || diff.distManhattan(BlockPos.ZERO) != 1) {
            return 0.0F;
        }
        Direction.Axis step = Direction.getNearest(diff.getX(), diff.getY(), diff.getZ()).getAxis();
        boolean fromBelt = from.getBlock() instanceof LowBeltBlock;
        boolean toBelt = to.getBlock() instanceof LowBeltBlock;
        if (!fromBelt && !toBelt) {
            // two end blocks belted directly to each other (Create's length-2 belt)
            Direction side = Direction.getNearest(diff.getX(), diff.getY(), diff.getZ());
            return EndLinks.pair(from, side, to) ? 1.0F : 0.0F;
        }
        Direction.Axis a = fromBelt ? from.getValue(LowBeltBlock.FACING).getAxis() : travelAxisOfEnd(from);
        Direction.Axis b = toBelt ? to.getValue(LowBeltBlock.FACING).getAxis() : travelAxisOfEnd(to);
        return a == step && b == step ? 1.0F : 0.0F;
    }

    /** Travel axis accepted by an end block, exposed for the connector item and visuals. */
    public static Direction.Axis endTravelAxis(BlockState state) {
        return travelAxisOfEnd(state);
    }

    /** Stage 6d: true if {@code state} is a half-slab belt segment travelling along {@code axis}. */
    public static boolean isBeltAlong(BlockState state, Direction.Axis axis) {
        return BeltRuns.isBelt(state, axis);
    }

    /** Stage 6d: run an edit inside a belt without triggering the "break one end removes the belt" rules. */
    public static void suppressRunRules(Runnable edit) {
        BeltRuns.suppress(edit);
    }
}
