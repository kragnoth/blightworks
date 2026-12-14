package dev.blightworks.block.low;

import com.simibubi.create.content.kinetics.base.KineticBlock;
import com.simibubi.create.foundation.block.IBE;
import dev.blightworks.registry.ModBlockEntities;
import dev.blightworks.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.InsideBlockEffectApplier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraft.world.entity.player.Player;

/**
 * Half-slab belt segment. Only placed by {@code LowBeltConnectorItem} between two low shaft ends.
 * 8/16 tall: andesite casing body (0..5/16) hidden under Create's own top belt run (5..8/16, drawn by Flywheel).
 * {@code facing} is the travel direction. Kinetic: speed comes through the neighbouring chain (see
 * {@link LowBeltBlockEntity#link}); no stress impact yet.
 */
public class LowBeltBlock extends KineticBlock implements IBE<LowBeltBlockEntity> {
    public static final EnumProperty<Direction> FACING = BlockStateProperties.HORIZONTAL_FACING;

    private static final VoxelShape SHAPE_Z = Block.box(1.0D, 0.0D, 0.0D, 15.0D, 8.0D, 16.0D);
    private static final VoxelShape SHAPE_X = Block.box(0.0D, 0.0D, 1.0D, 16.0D, 8.0D, 15.0D);

    public LowBeltBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(FACING, Direction.NORTH));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
        super.createBlockStateDefinition(builder);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return state.getValue(FACING).getAxis() == Direction.Axis.X ? SHAPE_X : SHAPE_Z;
    }

    @Override
    public ItemStack getCloneItemStack(LevelReader level, BlockPos pos, BlockState state, boolean includeData, Player player) {
        return new ItemStack(ModItems.LOW_BELT_CONNECTOR.get());
    }

    /** Breaking any segment removes the whole belt, like Create (one connector drops from this block). */
    /** 26.1.2: replaces onRemove (server side, after the block is gone; the new state is in the level). */
    @Override
    protected void affectNeighborsAfterRemoval(BlockState state, ServerLevel level, BlockPos pos, boolean movedByPiston) {
        super.affectNeighborsAfterRemoval(state, level, pos, movedByPiston);
        BeltRuns.onSegmentRemoved(state, level, pos, level.getBlockState(pos), movedByPiston);
    }

    // ---- entity carrying: registration only; the block entity moves passengers on its tick (as Create does) ----

    @Override
    protected void entityInside(BlockState state, Level level, BlockPos pos, Entity entity, InsideBlockEffectApplier effectApplier, boolean isPrecise) {
        BeltCarrier.onEntityInside(level, pos, entity);
    }

    @Override
    public void updateEntityMovementAfterFallOn(BlockGetter level, Entity entity) {
        super.updateEntityMovementAfterFallOn(level, entity);
        BeltCarrier.onFallOn(level, entity);
    }

    // ---- IRotate: the pulley axis is perpendicular to travel ----

    @Override
    public Direction.Axis getRotationAxis(BlockState state) {
        return state.getValue(FACING).getClockWise().getAxis();
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        return state.rotate(mirror.getRotation(state.getValue(FACING)));
    }

    @Override
    public Class<LowBeltBlockEntity> getBlockEntityClass() {
        return LowBeltBlockEntity.class;
    }

    @Override
    public BlockEntityType<? extends LowBeltBlockEntity> getBlockEntityType() {
        return ModBlockEntities.LOW_BELT.get();
    }
}
