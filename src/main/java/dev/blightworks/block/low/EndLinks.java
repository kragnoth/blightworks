package dev.blightworks.block.low;

import java.util.function.UnaryOperator;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BooleanProperty;

/**
 * Direct end-to-end belts: Create lets a belt join two shafts that stand right next to each other (a belt of
 * length 2, no middle). Our ends are separate blocks, so two adjacent end blocks are joined by a flag on each:
 * {@code link_neg} / {@code link_pos} = "this end is belted to the end block on the negative / positive side of its
 * travel axis". Both flags of a pair are always set and cleared together. Everything that treats a segment as
 * "belt on that side" (kinetics, visuals, break rules, wrench, connector, contraptions) also accepts a link.
 */
public final class EndLinks {
    public static final BooleanProperty LINK_NEG = BooleanProperty.create("link_neg");
    public static final BooleanProperty LINK_POS = BooleanProperty.create("link_pos");

    private EndLinks() {}

    public static BooleanProperty toward(Direction side) {
        return side.getAxisDirection() == Direction.AxisDirection.POSITIVE ? LINK_POS : LINK_NEG;
    }

    /** True if {@code state} is an end block belted directly to the end block on {@code side}. */
    public static boolean linked(BlockState state, Direction side) {
        Direction.Axis travel = LowBeltBlockEntity.endTravelAxis(state);
        return travel != null && side.getAxis() == travel && state.getValue(toward(side));
    }

    /** True if the two end blocks (other at state's {@code side}) are belted to each other. */
    public static boolean pair(BlockState state, Direction side, BlockState other) {
        return linked(state, side) && linked(other, side.getOpposite());
    }

    public static BlockState clear(BlockState state) {
        return state.hasProperty(LINK_NEG) ? state.setValue(LINK_NEG, false).setValue(LINK_POS, false) : state;
    }

    public static BlockState with(BlockState state, Direction side, boolean value) {
        return state.setValue(toward(side), value);
    }

    /**
     * Carries the flags through a rotate/mirror: {@code map} is how the transform moves directions. If the positive
     * travel direction ends up negative, the two flags swap. {@code after} is the transformed state (axis updated).
     */
    public static BlockState transform(BlockState before, BlockState after, UnaryOperator<Direction> map) {
        Direction.Axis travel = LowBeltBlockEntity.endTravelAxis(before);
        if (travel == null) {
            return after;
        }
        boolean neg = before.getValue(LINK_NEG);
        boolean pos = before.getValue(LINK_POS);
        boolean swap = map.apply(Direction.get(Direction.AxisDirection.POSITIVE, travel)).getAxisDirection()
                == Direction.AxisDirection.NEGATIVE;
        return after.setValue(LINK_NEG, swap ? pos : neg).setValue(LINK_POS, swap ? neg : pos);
    }

    /** Belt on {@code side} of an end block: a segment along the travel axis, or a linked end block. */
    public static boolean beltOnSide(BlockState end, Direction side, BlockState neighbour) {
        Direction.Axis travel = LowBeltBlockEntity.endTravelAxis(end);
        if (travel == null || side.getAxis() != travel) {
            return false;
        }
        return BeltRuns.isBelt(neighbour, travel) || pair(end, side, neighbour);
    }
}
