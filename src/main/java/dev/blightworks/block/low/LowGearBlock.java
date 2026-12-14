package dev.blightworks.block.low;

import com.simibubi.create.content.kinetics.base.KineticBlock;
import com.simibubi.create.foundation.block.IBE;
import dev.blightworks.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.InsideBlockEffectApplier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Low Shaft with Gear: the belt's drive end. A drive block with
 * built-in casing, 8/16 tall, whose axle sits at y = 4/16. It behaves as one rigid axle (all shaft faces turn the
 * same way), not like a gearbox.
 *
 * <p>{@code axis} is the belt's TRAVEL axis (the axis the player faces when placing), the same meaning as the axis
 * of Create's gearbox: shafts exist on every face whose axis is not {@code axis}, except UP. For {@code axis=x} the
 * axle stubs stick out of the north and south faces (the pulley axle, perpendicular to the belt) and a regular
 * vertical Create shaft or cogwheel under the block feeds it through the DOWN face. The bevel pair is hidden inside
 * the casing (the "cheat"); the visual shows the two axle stubs and the DOWN input stub.
 */
public class LowGearBlock extends KineticBlock implements IBE<LowGearBlockEntity> {
    public static final Property<Direction.Axis> AXIS = BlockStateProperties.HORIZONTAL_AXIS;

    /** Casing is inset 2px at both ends along the AXLE axis (perpendicular to {@code AXIS}). */
    private static final VoxelShape SHAPE_TRAVEL_X = Block.box(0.0D, 0.0D, 2.0D, 16.0D, 8.0D, 14.0D);
    private static final VoxelShape SHAPE_TRAVEL_Z = Block.box(2.0D, 0.0D, 0.0D, 14.0D, 8.0D, 16.0D);

    public LowGearBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(AXIS, Direction.Axis.X)
                .setValue(EndLinks.LINK_NEG, false).setValue(EndLinks.LINK_POS, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(AXIS, EndLinks.LINK_NEG, EndLinks.LINK_POS);
        super.createBlockStateDefinition(builder);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(AXIS, context.getHorizontalDirection().getAxis());
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return state.getValue(AXIS) == Direction.Axis.X ? SHAPE_TRAVEL_X : SHAPE_TRAVEL_Z;
    }

    // ---- IRotate ----

    // ---- Create-like extension and break rules ----

    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
            Player player, InteractionHand hand, BlockHitResult hitResult) {
        return LowPlacement.tryExtend(stack, state, level, pos, player, hand, hitResult);
    }

    /** Create's wrench must not turn an end that carries a belt (it would break the belt); shortening is in useItemOn. */
    @Override
    public InteractionResult onWrenched(BlockState state, UseOnContext context) {
        if (LowPlacement.hasBelt(context.getLevel(), context.getClickedPos(), state)) {
            return InteractionResult.PASS;
        }
        return super.onWrenched(state, context);
    }

    @Override
    public BlockState playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
        if (player.isCreative()) {
            BeltRuns.noteCreativeBreak(level, pos);
        }
        return super.playerWillDestroy(level, pos, state, player);
    }

    /** 26.1.2: replaces onRemove (server side, after the block is gone; the new state is in the level). */
    @Override
    protected void affectNeighborsAfterRemoval(BlockState state, ServerLevel level, BlockPos pos, boolean movedByPiston) {
        super.affectNeighborsAfterRemoval(state, level, pos, movedByPiston);
        BeltRuns.onEndRemoved(state, level, pos, level.getBlockState(pos), movedByPiston);
    }

    @Override
    public boolean hasShaftTowards(LevelReader world, BlockPos pos, BlockState state, Direction face) {
        return face != Direction.UP && face.getAxis() != state.getValue(AXIS);
    }

    @Override
    public Direction.Axis getRotationAxis(BlockState state) {
        return state.getValue(AXIS);
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        Direction.Axis axis = state.getValue(AXIS);
        return EndLinks.transform(state,
                state.setValue(AXIS, rotation.rotate(Direction.get(Direction.AxisDirection.POSITIVE, axis)).getAxis()),
                rotation::rotate);
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        return EndLinks.transform(state, state, mirror::mirror);
    }

    /** A change of the end-to-end link changes the kinetic connections, so Create must re-propagate. */
    @Override
    protected boolean areStatesKineticallyEquivalent(BlockState oldState, BlockState newState) {
        return super.areStatesKineticallyEquivalent(oldState, newState)
                && oldState.getValue(EndLinks.LINK_NEG) == newState.getValue(EndLinks.LINK_NEG)
                && oldState.getValue(EndLinks.LINK_POS) == newState.getValue(EndLinks.LINK_POS);
    }


    // ---- the top of this end block carries entities like a belt segment ----

    @Override
    protected void entityInside(BlockState state, Level level, BlockPos pos, Entity entity, InsideBlockEffectApplier effectApplier, boolean isPrecise) {
        BeltCarrier.onEntityInside(level, pos, entity);
    }

    @Override
    public void updateEntityMovementAfterFallOn(BlockGetter level, Entity entity) {
        super.updateEntityMovementAfterFallOn(level, entity);
        BeltCarrier.onFallOn(level, entity);
    }

    @Override
    public Class<LowGearBlockEntity> getBlockEntityClass() {
        return LowGearBlockEntity.class;
    }

    @Override
    public BlockEntityType<? extends LowGearBlockEntity> getBlockEntityType() {
        return ModBlockEntities.LOW_GEAR.get();
    }
}
