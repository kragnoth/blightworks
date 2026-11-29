package dev.blightworks.block.low;

import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import dev.blightworks.registry.ModItems;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LevelEvent;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Create-style "a belt is one object" rules for the half-slab belt (Stage 6d).
 *
 * <p>A "run" is the contiguous line of {@link LowBeltBlock} segments along one axis. Like Create's belt chain:
 * <ul>
 *   <li>Breaking ANY segment removes the whole run it belongs to. The broken block drops the single connector item
 *       through its loot table; the other segments are removed without drops (a belt costs one connector no matter
 *       how long it is, as in Create).</li>
 *   <li>Breaking an END block (Low Shaft / Low Shaft with Gear) removes the run(s) that touch it and pops one
 *       connector per run (none in creative). The other end block stays, like Create's pulley shafts.</li>
 * </ul>
 * Code that deliberately swaps blocks inside a run (the connector's extension) wraps the change in
 * {@link #suppress(Runnable)} so these rules do not fire.
 */
final class BeltRuns {
    /** Safety cap on how far a run is walked. */
    private static final int MAX_WALK = 128;

    private static final ThreadLocal<Boolean> SUPPRESS = ThreadLocal.withInitial(() -> Boolean.FALSE);

    /**
     * Set by playerWillDestroy and read by the onRemove that follows it in the same server call. Server thread only
     * (playerWillDestroy also runs on the client, which must not touch this) and tied to its level.
     */
    private static ResourceKey<Level> creativeBreakLevel = null; // a key, not the Level, so no world is retained
    private static long creativeBreakTick = Long.MIN_VALUE;
    private static long creativeBreakPos = Long.MIN_VALUE;

    private BeltRuns() {}

    static boolean suppressed() {
        return SUPPRESS.get();
    }

    static void suppress(Runnable action) {
        boolean previous = SUPPRESS.get();
        SUPPRESS.set(Boolean.TRUE);
        try {
            action.run();
        } finally {
            SUPPRESS.set(previous);
        }
    }

    /** Called from playerWillDestroy of the end blocks so the following onRemove knows not to pop a connector. */
    static void noteCreativeBreak(Level level, BlockPos pos) {
        if (level.isClientSide) {
            return;
        }
        creativeBreakLevel = level.dimension();
        creativeBreakTick = level.getGameTime();
        creativeBreakPos = pos.asLong();
    }

    /** Consumes the note, so a later removal of the same block in the same tick (e.g. a re-place) is not mistaken for it. */
    private static boolean isCreativeBreak(Level level, BlockPos pos) {
        boolean match = level.dimension().equals(creativeBreakLevel) && creativeBreakTick == level.getGameTime()
                && creativeBreakPos == pos.asLong();
        if (match) {
            creativeBreakLevel = null;
        }
        return match;
    }

    static boolean isBelt(BlockState state, Direction.Axis axis) {
        return state.getBlock() instanceof LowBeltBlock && state.getValue(LowBeltBlock.FACING).getAxis() == axis;
    }

    /** Contiguous belt segments starting AT {@code start} and walking in {@code dir}. */
    static List<BlockPos> walk(Level level, BlockPos start, Direction dir, Direction.Axis axis) {
        List<BlockPos> run = new ArrayList<>();
        BlockPos pos = start;
        for (int i = 0; i < MAX_WALK; i++) {
            if (!level.isLoaded(pos) || !isBelt(level.getBlockState(pos), axis)) {
                break;
            }
            run.add(pos);
            pos = pos.relative(dir);
        }
        return run;
    }

    private static Direction positive(Direction.Axis axis) {
        return Direction.get(Direction.AxisDirection.POSITIVE, axis);
    }

    /** Removes the given segments silently (particles, no drops). */
    static void removeAll(Level level, List<BlockPos> run) {
        suppress(() -> {
            for (BlockPos pos : run) {
                BlockState old = level.getBlockState(pos);
                level.levelEvent(LevelEvent.PARTICLES_DESTROY_BLOCK, pos, Block.getId(old));
                level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
            }
        });
    }

    /** Hook for LowBeltBlock.onRemove. */
    static void onSegmentRemoved(BlockState state, Level level, BlockPos pos, BlockState newState, boolean isMoving) {
        if (level.isClientSide || isMoving || state.is(newState.getBlock()) || suppressed()) {
            return;
        }
        Direction.Axis axis = state.getValue(LowBeltBlock.FACING).getAxis();
        Direction forward = positive(axis);
        List<BlockPos> run = new ArrayList<>();
        run.addAll(walk(level, pos.relative(forward), forward, axis));
        run.addAll(walk(level, pos.relative(forward.getOpposite()), forward.getOpposite(), axis));
        removeAll(level, run);
    }

    /** Hook for LowShaftBlock / LowGearBlock onRemove. */
    static void onEndRemoved(BlockState state, Level level, BlockPos pos, BlockState newState, boolean isMoving) {
        if (level.isClientSide || isMoving || state.is(newState.getBlock()) || suppressed()) {
            return;
        }
        Direction.Axis travel = LowBeltBlockEntity.endTravelAxis(state);
        if (travel == null) {
            return;
        }
        boolean creative = isCreativeBreak(level, pos);
        Direction forward = positive(travel);
        for (Direction side : new Direction[] {forward, forward.getOpposite()}) {
            BlockPos next = pos.relative(side);
            BlockState partner = level.getBlockState(next);
            if (EndLinks.pair(state, side, partner)) {
                // direct end-to-end belt: the partner stays (like Create keeps the other pulley) but loses its link
                suppress(() -> KineticBlockEntity.switchToBlockState(level, next,
                        EndLinks.with(partner, side.getOpposite(), false)));
                if (!creative) {
                    Block.popResource(level, pos, new ItemStack(ModItems.LOW_BELT_CONNECTOR.get()));
                }
                continue;
            }
            List<BlockPos> run = walk(level, next, side, travel);
            if (run.isEmpty()) {
                continue;
            }
            removeAll(level, run);
            if (!creative) {
                Block.popResource(level, pos, new ItemStack(ModItems.LOW_BELT_CONNECTOR.get()));
            }
        }
    }
}
