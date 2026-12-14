package dev.blightworks.block.grinder;

import com.simibubi.create.api.behaviour.movement.MovementBehaviour;
import com.simibubi.create.api.contraption.BlockMovementChecks;
import dev.blightworks.registry.ModBlocks;

/** Was GrinderService.registerContraptionSupport() on 1.21.1; call from common setup once contraptions are ported. */
public final class GrinderContraptionSupport {
    private GrinderContraptionSupport() {}

    /**
     * Contraption support: the head works as an actor on bearings, gantries, pistons and trains, and is attached
     * to the block it is mounted on (its support side), so it moves with that block without glue.
     */
    public static void registerContraptionSupport() {
        MovementBehaviour.REGISTRY.register(ModBlocks.GRINDER_HEAD.get(), new GrinderMovementBehaviour());
        BlockMovementChecks.registerAttachedCheck((state, world, pos, direction) ->
                state.getBlock() instanceof GrinderHeadBlock && state.getValue(GrinderHeadBlock.SUPPORT) == direction
                        ? BlockMovementChecks.CheckResult.SUCCESS : BlockMovementChecks.CheckResult.PASS);
    }
}
