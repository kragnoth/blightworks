package dev.blightworks.block.low;

import com.simibubi.create.content.kinetics.base.HorizontalAxisKineticBlock;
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
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Low Shaft: a plain pass-through shaft whose axle sits at y = 4/16 inside a built-in casing that is
 * 8/16 tall (the height of the future half-slab belt). The casing is a normal block model; the axle is drawn by
 * Flywheel with Create's own shaft model, so resource packs retexture it.
 *
 * <p>{@code axis} (Create's HORIZONTAL_AXIS) is the SHAFT axis, x or z. Kinetically it behaves like a Create shaft:
 * it connects to any shaft/cog block on its two axis faces and passes rotation straight through.
 */
public class LowShaftBlock extends HorizontalAxisKineticBlock implements IBE<LowShaftBlockEntity> {
    /** Create-style extension arrows. Registered here so the helpers exist on both sides at load. */
    public static final int SHAFT_HELPER_ID = LowPlacement.registerShaftHelper();
    public static final int GEAR_HELPER_ID = LowPlacement.registerGearHelper();

    /** Casing is inset 2px at both ends along the axle so 2px of axle stick out. */
    private static final VoxelShape SHAPE_X = Block.box(2.0D, 0.0D, 0.0D, 14.0D, 8.0D, 16.0D);
    private static final VoxelShape SHAPE_Z = Block.box(0.0D, 0.0D, 2.0D, 16.0D, 8.0D, 14.0D);

    public LowShaftBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(EndLinks.LINK_NEG, false).setValue(EndLinks.LINK_POS, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(EndLinks.LINK_NEG, EndLinks.LINK_POS);
        super.createBlockStateDefinition(builder);
    }

    @Override
    public BlockState rotate(BlockState state, Rotation rotation) {
        return EndLinks.transform(state, super.rotate(state, rotation), rotation::rotate);
    }

    @Override
    public BlockState mirror(BlockState state, Mirror mirror) {
        return EndLinks.transform(state, state, mirror::mirror);
    }

    /** A change of the end-to-end link changes the kinetic connections, so Create must re-propagate. */
    @Override
    protected boolean areStatesKineticallyEquivalent(BlockState oldState, BlockState newState) {
        return super.areStatesKineticallyEquivalent(oldState, newState)
                && oldState.getValue(EndLinks.LINK_NEG) == newState.getValue(EndLinks.LINK_NEG)
                && oldState.getValue(EndLinks.LINK_POS) == newState.getValue(EndLinks.LINK_POS);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return state.getValue(HORIZONTAL_AXIS) == Direction.Axis.X ? SHAPE_X : SHAPE_Z;
    }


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
    public Class<LowShaftBlockEntity> getBlockEntityClass() {
        return LowShaftBlockEntity.class;
    }

    @Override
    public BlockEntityType<? extends LowShaftBlockEntity> getBlockEntityType() {
        return ModBlockEntities.LOW_SHAFT.get();
    }
}
