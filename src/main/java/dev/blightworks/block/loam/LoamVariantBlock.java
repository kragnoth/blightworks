package dev.blightworks.block.loam;

import dev.blightworks.config.BlightConfig;
import dev.blightworks.spawn.SpawnService;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/**
 * Slime / Magma / Ender Loam: converted Grave Loam (see {@link LoamConversion}). Same dark gate and spawn pipeline
 * as Grave Loam but with its own mob list ({@link LoamKind}); it does not spread. Witherbile turns it back.
 */
public class LoamVariantBlock extends Block {
    private final LoamKind kind;

    public LoamVariantBlock(Properties properties, LoamKind kind) {
        super(properties);
        this.kind = kind;
    }

    public LoamKind kind() {
        return kind;
    }

    @Override
    protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (BlightConfig.isDimensionBlacklisted(level)) {
            return;
        }
        if (level.getMaxLocalRawBrightness(pos.above()) > BlightConfig.LIGHT_GATE.get()) {
            return;
        }
        SpawnService.tryLoamSpawn(level, pos, random, kind);
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
            Player player, InteractionHand hand, BlockHitResult hitResult) {
        return LoamConversion.tryConvert(stack, state, level, pos, player, hitResult);
    }
}
