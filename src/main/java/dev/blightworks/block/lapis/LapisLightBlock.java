package dev.blightworks.block.lapis;

import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/** Lapis Light: an always-on blue glowstone whose light only players see (see {@link FalseLight}). */
public class LapisLightBlock extends Block {
    public LapisLightBlock(Properties properties) {
        super(properties);
    }

    @Override
    public int getLightEmission(BlockState state, BlockGetter level, BlockPos pos) {
        return FalseLight.onClient(level) ? FalseLight.LEVEL : 0;
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        level.getLightEngine().checkBlock(pos); // re-light after the server's dark light data overwrote it
    }
}
