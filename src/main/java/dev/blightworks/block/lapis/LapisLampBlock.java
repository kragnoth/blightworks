package dev.blightworks.block.lapis;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;

/**
 * Lapis Lamp / Inverted Lapis Lamp: a redstone lamp (vanilla timing: turns on at once, off after 4 ticks) whose
 * light only players see (see {@link FalseLight}). The inverted lamp is lit while it has NO redstone signal.
 */
public class LapisLampBlock extends Block {
    public static final BooleanProperty LIT = BlockStateProperties.LIT;
    private final boolean inverted;

    public LapisLampBlock(Properties properties, boolean inverted) {
        super(properties);
        this.inverted = inverted;
        registerDefaultState(defaultBlockState().setValue(LIT, inverted));
    }

    private boolean shouldBeLit(Level level, BlockPos pos) {
        return level.hasNeighborSignal(pos) != inverted;
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(LIT, shouldBeLit(context.getLevel(), context.getClickedPos()));
    }

    @Override
    protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, net.minecraft.world.level.redstone.@org.jspecify.annotations.Nullable Orientation orientation,
            boolean isMoving) {
        if (level.isClientSide()) {
            return;
        }
        boolean lit = state.getValue(LIT);
        if (lit != shouldBeLit(level, pos)) {
            if (lit) {
                level.scheduleTick(pos, this, 4);
            } else {
                level.setBlock(pos, state.cycle(LIT), 2);
            }
        }
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (state.getValue(LIT) && !shouldBeLit(level, pos)) {
            level.setBlock(pos, state.cycle(LIT), 2);
        }
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(LIT);
    }

    @Override
    public int getLightEmission(BlockState state, BlockGetter level, BlockPos pos) {
        return state.getValue(LIT) && FalseLight.onClient(level) ? FalseLight.LEVEL : 0;
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (state.getValue(LIT)) {
            level.getLightEngine().checkBlock(pos);
        }
    }
}
