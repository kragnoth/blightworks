package dev.blightworks.block.belt;

import dev.blightworks.config.BlightConfig;
import dev.blightworks.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Cogtread Belt (Stage 5a): a carpet-thin conveyor for mobs. A line of belts with the same {@code facing} is one
 * conveyor; its first segment ({@code drive=true}) is the controller that moves every passenger (the same pattern
 * as Create's belt). Speed is a fixed test value for now; Stage 6 makes the controller a Create kinetic block.
 */
public class CogtreadBeltBlock extends Block implements EntityBlock {
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    /** True on the first segment of a line (nothing behind it); that segment is the controller. */
    public static final BooleanProperty DRIVE = BooleanProperty.create("drive");

    private static final VoxelShape SHAPE = Block.box(0.0D, 0.0D, 0.0D, 16.0D, 1.0D, 16.0D);

    public CogtreadBeltBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(DRIVE, true));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, DRIVE);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        Direction facing = context.getHorizontalDirection();
        BlockState behind = context.getLevel().getBlockState(context.getClickedPos().relative(facing.getOpposite()));
        return defaultBlockState().setValue(FACING, facing).setValue(DRIVE, !continuesLine(behind, facing));
    }

    private boolean continuesLine(BlockState behind, Direction facing) {
        return behind.is(this) && behind.getValue(FACING) == facing;
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction direction, BlockState neighborState,
                                     LevelAccessor level, BlockPos pos, BlockPos neighborPos) {
        if (direction == Direction.DOWN && !state.canSurvive(level, pos)) {
            return Blocks.AIR.defaultBlockState();
        }
        Direction facing = state.getValue(FACING);
        if (direction == facing.getOpposite()) {
            return state.setValue(DRIVE, !continuesLine(neighborState, facing));
        }
        return state;
    }

    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        return !level.isEmptyBlock(pos.below());
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    /** Belts must not block light: the loam under them keeps reading true light, and spread sees through them. */
    @Override
    protected boolean propagatesSkylightDown(BlockState state, BlockGetter level, BlockPos pos) {
        return true;
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        return state.rotate(mirror.getRotation(state.getValue(FACING)));
    }

    // ---- entity carrying (mirrors Create's BeltBlock.entityInside / updateEntityAfterFallOn) ----

    /** Mobs and (configurable) players and items ride the belt. */
    public static boolean canTransport(Entity entity) {
        if (!entity.isAlive()) {
            return false;
        }
        if (entity instanceof Player player) {
            return BlightConfig.beltPushPlayers() && !player.isShiftKeyDown() && !player.getAbilities().flying;
        }
        if (entity instanceof ItemEntity) {
            return BlightConfig.beltPushItems();
        }
        return entity instanceof LivingEntity;
    }

    @Override
    protected void entityInside(BlockState state, Level level, BlockPos pos, Entity entity) {
        if (!canTransport(entity)) {
            return;
        }
        CogtreadBeltBlockEntity controller = findController(level, pos, state);
        if (controller != null) {
            controller.addPassenger(entity, pos, state);
        }
    }

    @Override
    public void updateEntityAfterFallOn(BlockGetter level, Entity entity) {
        super.updateEntityAfterFallOn(level, entity);
        if (!(level instanceof Level world)) {
            return;
        }
        BlockPos at = entity.blockPosition();
        BlockPos beltPos = null;
        if (world.getBlockState(at).getBlock() instanceof CogtreadBeltBlock) {
            beltPos = at;
        } else if (world.getBlockState(at.below()).getBlock() instanceof CogtreadBeltBlock) {
            beltPos = at.below();
        }
        if (beltPos != null) {
            entityInside(world.getBlockState(beltPos), world, beltPos, entity);
        }
    }

    /** Walks back along the line to the segment with {@code drive=true}; null if the line is broken or too long. */
    public static CogtreadBeltBlockEntity findController(BlockGetter level, BlockPos pos, BlockState state) {
        Direction facing = state.getValue(FACING);
        Direction back = facing.getOpposite();
        int max = BlightConfig.beltMaxLength();
        BlockPos.MutableBlockPos cursor = pos.mutable();
        BlockState current = state;
        for (int i = 0; i < max && !current.getValue(DRIVE); i++) {
            cursor.move(back);
            current = level.getBlockState(cursor);
            if (!(current.getBlock() instanceof CogtreadBeltBlock) || current.getValue(FACING) != facing) {
                return null;
            }
        }
        if (!current.getValue(DRIVE)) {
            return null;
        }
        return level.getBlockEntity(cursor) instanceof CogtreadBeltBlockEntity be ? be : null;
    }

    // ---- block entity ----

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return ModBlockEntities.COGTREAD_BELT.get().create(pos, state);
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (type != ModBlockEntities.COGTREAD_BELT.get()) {
            return null;
        }
        // Every segment gets a ticker; non-controller segments return immediately (like Create's belts).
        return (lvl, pos, st, be) -> ((CogtreadBeltBlockEntity) be).tick();
    }
}
