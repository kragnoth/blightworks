package dev.blightworks.block.low;

import com.simibubi.create.foundation.placement.PoleHelper;
import com.simibubi.create.infrastructure.config.AllConfigs;
import java.util.List;
import java.util.function.Predicate;
import net.createmod.catnip.placement.IPlacementHelper;
import net.createmod.catnip.placement.PlacementHelpers;
import net.createmod.catnip.placement.PlacementOffset;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/**
 * Create-style shaft extension for the low end blocks (Stage 6d). Holding a Low Shaft (or a Low Shaft with Gear) item
 * and looking at a low end block shows Create's placement arrows along its AXLE; right-click places the held block
 * one step further along the axle in the direction of the arrow. Built on Create's {@link PoleHelper} and Catnip's
 * {@link PlacementHelpers}, exactly like {@code ShaftBlock}; the arrows themselves are drawn by Catnip.
 *
 * <p>"Axle axis" = the Low Shaft's own axis, or, for the Low Shaft with Gear (whose {@code axis} is the belt TRAVEL
 * axis), the horizontal axis perpendicular to it. Two helpers are registered, one per held item type, so the new block
 * always gets the right orientation whatever it is placed next to.
 */
public final class LowPlacement {
    private LowPlacement() {}

    static boolean isLowEnd(BlockState state) {
        return state.getBlock() instanceof LowShaftBlock || state.getBlock() instanceof LowGearBlock;
    }

    static Direction.Axis axleAxis(BlockState state) {
        if (state.getBlock() instanceof LowShaftBlock) {
            return state.getValue(LowShaftBlock.HORIZONTAL_AXIS);
        }
        if (state.getBlock() instanceof LowGearBlock) {
            return state.getValue(LowGearBlock.AXIS) == Direction.Axis.X ? Direction.Axis.Z : Direction.Axis.X;
        }
        return Direction.Axis.Y;
    }

    private static Direction.Axis otherHorizontal(Direction.Axis axis) {
        return axis == Direction.Axis.X ? Direction.Axis.Z : Direction.Axis.X;
    }

    /** Registered from the static initialiser of LowShaftBlock (like Create's ShaftBlock) so it exists on both sides. */
    static int registerShaftHelper() {
        return PlacementHelpers.register(new AxleHelper(false));
    }

    static int registerGearHelper() {
        return PlacementHelpers.register(new AxleHelper(true));
    }

    /** Called from useItemOn of both end blocks. */
    static ItemInteractionResult tryExtend(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
            InteractionHand hand, BlockHitResult hit) {
        if (player.isShiftKeyDown() || !player.mayBuild()) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        for (int id : new int[] {LowShaftBlock.SHAFT_HELPER_ID, LowShaftBlock.GEAR_HELPER_ID}) {
            IPlacementHelper helper = PlacementHelpers.get(id);
            if (helper.matchesItem(stack)) {
                return helper.getOffset(player, level, state, pos, hit)
                        .placeInWorld(level, (BlockItem) stack.getItem(), player, hand, hit);
            }
        }
        return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }

    private static final class AxleHelper extends PoleHelper<Direction.Axis> {
        private final boolean placesGear;

        private AxleHelper(boolean placesGear) {
            super(LowPlacement::isLowEnd, LowPlacement::axleAxis, LowShaftBlock.HORIZONTAL_AXIS);
            this.placesGear = placesGear;
        }

        @Override
        public Predicate<ItemStack> getItemPredicate() {
            return stack -> stack.getItem() instanceof BlockItem item
                    && (placesGear ? item.getBlock() instanceof LowGearBlock : item.getBlock() instanceof LowShaftBlock);
        }

        @Override
        public Predicate<BlockState> getStatePredicate() {
            return LowPlacement::isLowEnd;
        }

        @Override
        public PlacementOffset getOffset(Player player, Level world, BlockState state, BlockPos pos,
                BlockHitResult ray) {
            final Direction.Axis axle = axleAxis(state);
            List<Direction> directions =
                    IPlacementHelper.orderedByDistance(pos, ray.getLocation(), dir -> dir.getAxis() == axle);
            int range = AllConfigs.server().equipment.placementAssistRange.get();
            for (Direction dir : directions) {
                int poles = attachedPoles(world, pos, dir);
                if (poles >= range) {
                    continue;
                }
                BlockPos newPos = pos.relative(dir, poles + 1);
                if (world.getBlockState(newPos).canBeReplaced()) {
                    if (placesGear) {
                        // Gear axis = TRAVEL axis, perpendicular to the axle it is being added to.
                        return PlacementOffset.success(newPos, s -> s.setValue(LowGearBlock.AXIS, otherHorizontal(axle)));
                    }
                    return PlacementOffset.success(newPos, s -> s.setValue(LowShaftBlock.HORIZONTAL_AXIS, axle));
                }
            }
            return PlacementOffset.fail();
        }
    }
}
