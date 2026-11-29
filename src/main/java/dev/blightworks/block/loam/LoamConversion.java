package dev.blightworks.block.loam;

import dev.blightworks.block.GraveLoamBlock;
import dev.blightworks.registry.ModBlocks;
import dev.blightworks.registry.ModTags;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/**
 * Right-click loam with a slimeball / magma cream / chorus fruit / blue ice / kelp: up to {@link #MAX_BLOCKS} connected loam blocks
 * (any kind except the target, touching on faces, edges or corners like loam spreads) become that variant. One item
 * per use. Witherbile turns up to the same number of connected variant blocks back into Grave Loam.
 */
public final class LoamConversion {
    public static final int MAX_BLOCKS = 16;

    private LoamConversion() {}

    private static Block targetFor(ItemStack stack) {
        if (stack.is(Items.SLIME_BALL)) {
            return ModBlocks.SLIME_LOAM.get();
        }
        if (stack.is(Items.MAGMA_CREAM)) {
            return ModBlocks.MAGMA_LOAM.get();
        }
        if (stack.is(Items.CHORUS_FRUIT)) {
            return ModBlocks.ENDER_LOAM.get();
        }
        if (stack.is(Items.BLUE_ICE)) {
            return ModBlocks.FROZEN_LOAM.get();
        }
        if (stack.is(Items.KELP)) {
            return ModBlocks.DROWNED_LOAM.get();
        }
        return null;
    }

    /** Called from useItemOn of every loam block. */
    public static ItemInteractionResult tryConvert(ItemStack stack, BlockState state, Level level, BlockPos pos,
            Player player, BlockHitResult hit) {
        Block target = targetFor(stack);
        if (target == null || state.is(target)) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (!player.mayUseItemAt(pos, hit.getDirection(), stack)) {
            return ItemInteractionResult.FAIL;
        }
        if (level instanceof ServerLevel server) {
            int done = convert(server, pos, b -> !b.is(target), target.defaultBlockState());
            if (done > 0) {
                stack.consume(1, player);
                server.playSound(null, pos, SoundEvents.SOUL_SAND_PLACE, SoundSource.BLOCKS, 1.0F, 0.6F);
                server.sendParticles(ParticleTypes.WITCH, pos.getX() + 0.5D, pos.getY() + 1.05D, pos.getZ() + 0.5D,
                        12, 0.4D, 0.05D, 0.4D, 0.02D);
            }
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide);
    }

    /** Witherbile on a variant: back to Grave Loam (edge decay, so it spawns but does not spread on its own). */
    public static int revert(ServerLevel level, BlockPos pos) {
        BlockState grave = ModBlocks.GRAVE_LOAM.get().defaultBlockState()
                .setValue(GraveLoamBlock.DECAY, GraveLoamBlock.MAX_DECAY);
        return convert(level, pos, b -> b.getBlock() instanceof LoamVariantBlock, grave);
    }

    private interface Match {
        boolean test(BlockState state);
    }

    /** Breadth-first from {@code start} through loam blocks that {@code match}, at most MAX_BLOCKS of them. */
    private static int convert(ServerLevel level, BlockPos start, Match match, BlockState into) {
        List<BlockPos> found = new ArrayList<>();
        Set<BlockPos> seen = new HashSet<>();
        ArrayDeque<BlockPos> queue = new ArrayDeque<>();
        queue.add(start.immutable());
        seen.add(start.immutable());
        while (!queue.isEmpty() && found.size() < MAX_BLOCKS) {
            BlockPos at = queue.poll();
            BlockState state = level.getBlockState(at);
            if (!state.is(ModTags.LOAM) || !match.test(state)) {
                continue;
            }
            found.add(at);
            for (BlockPos n : BlockPos.betweenClosed(at.offset(-1, -1, -1), at.offset(1, 1, 1))) {
                BlockPos next = n.immutable();
                if (level.isLoaded(next) && seen.add(next)) {
                    queue.add(next);
                }
            }
        }
        for (BlockPos p : found) {
            level.setBlockAndUpdate(p, into);
        }
        return found.size();
    }
}
