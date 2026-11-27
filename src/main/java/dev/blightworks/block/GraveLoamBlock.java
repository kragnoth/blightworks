package dev.blightworks.block;

import com.mojang.serialization.MapCodec;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;

/**
 * Grave Loam. Stage 1: inert soil block that carries the {@code decay} blockstate
 * (0..15) the later spread/burst logic needs, so worlds stay compatible.
 * Spread, spawning and darkness gating arrive in Stages 2-3. Never a vanilla spawn platform.
 */
public class GraveLoamBlock extends Block {
    public static final MapCodec<GraveLoamBlock> CODEC = simpleCodec(GraveLoamBlock::new);
    public static final IntegerProperty DECAY = IntegerProperty.create("decay", 0, 15);

    public GraveLoamBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(DECAY, 0));
    }

    @Override
    protected MapCodec<? extends Block> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(DECAY);
    }
}
