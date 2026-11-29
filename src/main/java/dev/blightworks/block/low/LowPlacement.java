package dev.blightworks.block.low;

import com.simibubi.create.content.equipment.extendoGrip.ExtendoGripItem;
import com.simibubi.create.AllItems;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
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
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LevelEvent;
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
        if (AllItems.WRENCH.isIn(stack)) {
            return tryShorten(state, level, pos, player, hit);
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

    /**
     * Create's wrench shortening ({@code BeltSlicer.useWrench}, "Shorten from End"): a wrench on the OUTER half of a
     * belt end moves that end one block inward; the segment next to it becomes the end and the old end block goes.
     * Nothing is returned (a belt costs one connector whatever its length). Refused for a direct
     * pair (Create refuses at length 2, i.e. a direct pair; one segment left shortens to a direct pair). The drive end (Low Shaft with Gear) never moves, like connector extension.
     * Anything else falls through to the wrench's normal behaviour.
     */
    private static ItemInteractionResult tryShorten(BlockState state, Level level, BlockPos pos, Player player,
            BlockHitResult hit) {
        Direction.Axis travel = LowBeltBlockEntity.endTravelAxis(state);
        if (travel == null) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        double along = travel.choose(hit.getLocation().x - pos.getX() - 0.5D, hit.getLocation().y - pos.getY() - 0.5D,
                hit.getLocation().z - pos.getZ() - 0.5D);
        Direction out = Direction.get(along > 0 ? Direction.AxisDirection.POSITIVE : Direction.AxisDirection.NEGATIVE,
                travel);
        BlockPos inner = pos.relative(out.getOpposite());
        BlockState innerState = level.getBlockState(inner);
        // only a true end, clicked on its outer half: segment behind the click, no belt beyond it. A direct pair
        // (no segment) is Create's minimum length-2 belt and cannot be shortened.
        if (!BeltRuns.isBelt(innerState, travel)
                || EndLinks.beltOnSide(state, out, level.getBlockState(pos.relative(out)))) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (!(state.getBlock() instanceof LowShaftBlock)) {
            if (!level.isClientSide) {
                player.displayClientMessage(Component.translatable("message.blightworks.wrench_drive_end"), true);
            }
            return ItemInteractionResult.FAIL;
        }
        int segments = BeltRuns.walk(level, inner, out.getOpposite(), travel).size();
        if (level.isClientSide) {
            return ItemInteractionResult.SUCCESS;
        }
        Direction in = out.getOpposite();
        BlockPos far = inner.relative(in);
        BlockState newEnd = EndLinks.clear(state);
        boolean pairUp = segments == 1; // last segment goes: the two ends become a direct pair (length 2)
        if (pairUp) {
            newEnd = EndLinks.with(newEnd, in, true);
        }
        BlockState placed = newEnd;
        BeltRuns.suppress(() -> {
            level.setBlock(inner, placed, Block.UPDATE_ALL);
            level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
            if (pairUp) {
                BlockState farState = level.getBlockState(far);
                if (LowBeltBlockEntity.endTravelAxis(farState) == travel) {
                    KineticBlockEntity.switchToBlockState(level, far, EndLinks.with(farState, out, true));
                }
            }
        });
        level.levelEvent(LevelEvent.PARTICLES_DESTROY_BLOCK, pos, Block.getId(state));
        return ItemInteractionResult.SUCCESS;
    }

    /** True if a belt segment touches this end block on either side along its travel axis. */
    static boolean hasBelt(Level level, BlockPos pos, BlockState state) {
        Direction.Axis travel = LowBeltBlockEntity.endTravelAxis(state);
        if (travel == null) {
            return false;
        }
        Direction d = Direction.get(Direction.AxisDirection.POSITIVE, travel);
        return EndLinks.beltOnSide(state, d, level.getBlockState(pos.relative(d)))
                || EndLinks.beltOnSide(state, d.getOpposite(), level.getBlockState(pos.relative(d.getOpposite())));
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
            if (player != null) { // Extendo Grip bonus, exactly as Create's PoleHelper
                AttributeInstance reach = player.getAttribute(Attributes.BLOCK_INTERACTION_RANGE);
                if (reach != null && reach.hasModifier(ExtendoGripItem.singleRangeAttributeModifier.id())) {
                    range += 4;
                }
            }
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
