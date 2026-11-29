package dev.blightworks.block.low;

import com.simibubi.create.content.kinetics.base.KineticBlock;
import com.simibubi.create.foundation.block.IBE;
import dev.blightworks.registry.ModBlockEntities;
import dev.blightworks.registry.ModItems;
import net.minecraft.core.BlockPos;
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
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraft.world.entity.player.Player;

/**
 * Half-slab belt segment (Stage 6b). Only placed by {@code LowBeltConnectorItem} between two low shaft ends.
 * 8/16 tall: andesite casing body (0..5/16) hidden under Create's own top belt run (5..8/16, drawn by Flywheel).
 * {@code facing} is the travel direction. Kinetic: speed comes through the neighbouring chain (see
 * {@link LowBeltBlockEntity#link}); no stress impact yet.
 */
public class LowBeltBlock extends KineticBlock implements IBE<LowBeltBlockEntity> {
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;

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
    public ItemStack getCloneItemStack(BlockState state, HitResult target, LevelReader level, BlockPos pos,
            Player player) {
        return new ItemStack(ModItems.LOW_BELT_CONNECTOR.get());
    }

    /** Stage 6d: breaking any segment removes the whole belt, like Create (one connector drops from this block). */
    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean isMoving) {
        super.onRemove(state, level, pos, newState, isMoving);
        BeltRuns.onSegmentRemoved(state, level, pos, newState, isMoving);
    }

    // ---- entity carrying: registration only; the block entity moves passengers on its tick (as Create does) ----

    @Override
    protected void entityInside(BlockState state, Level level, BlockPos pos, Entity entity) {
        BeltCarrier.onEntityInside(level, pos, entity);
    }

    @Override
    public void updateEntityAfterFallOn(BlockGetter level, Entity entity) {
        super.updateEntityAfterFallOn(level, entity);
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
