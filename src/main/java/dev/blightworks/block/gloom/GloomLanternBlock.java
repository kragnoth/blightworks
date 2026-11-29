package dev.blightworks.block.gloom;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

/**
 * Gloom Lantern: a snuffed lantern that drinks the light around it, as far as Grave Loam is concerned. Loam within
 * {@code gloom.radius} blocks spawns and spreads as if it were dark, even in daylight. It gives no light, does not
 * change real light levels, and does nothing for vanilla spawning. Stands or hangs like a vanilla lantern.
 */
public class GloomLanternBlock extends LanternBlock implements EntityBlock {
    public static final MapCodec<GloomLanternBlock> CODEC = simpleCodec(GloomLanternBlock::new);

    public GloomLanternBlock(Properties properties) {
        super(properties);
    }

    @Override
    public MapCodec<LanternBlock> codec() {
        @SuppressWarnings("unchecked")
        MapCodec<LanternBlock> codec = (MapCodec<LanternBlock>) (MapCodec<?>) CODEC;
        return codec;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new GloomLanternBlockEntity(pos, state);
    }

    /** A thin thread of dark smoke, and now and then ash drifting in toward the lantern. */
    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        double x = pos.getX() + 0.5D;
        double y = pos.getY() + (state.getValue(HANGING) ? 0.5D : 0.45D);
        double z = pos.getZ() + 0.5D;
        if (random.nextInt(3) == 0) {
            level.addParticle(ParticleTypes.SMOKE, x + (random.nextDouble() - 0.5D) * 0.12D, y + 0.2D,
                    z + (random.nextDouble() - 0.5D) * 0.12D, 0.0D, 0.015D, 0.0D);
        }
        if (random.nextInt(4) == 0) {
            double dx = (random.nextDouble() - 0.5D) * 3.0D;
            double dy = (random.nextDouble() - 0.5D) * 2.0D;
            double dz = (random.nextDouble() - 0.5D) * 3.0D;
            level.addParticle(ParticleTypes.ASH, x + dx, y + dy, z + dz, -dx * 0.05D, -dy * 0.05D, -dz * 0.05D);
        }
    }
}
