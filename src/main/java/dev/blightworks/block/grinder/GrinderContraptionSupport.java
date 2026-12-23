package dev.blightworks.block.grinder;

import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.bus.api.IEventBus;
import dev.blightworks.Blightworks;
import com.simibubi.create.api.registry.CreateRegistries;
import com.simibubi.create.api.contraption.storage.item.MountedItemStorageType;
import com.simibubi.create.api.behaviour.movement.MovementBehaviour;
import com.simibubi.create.api.contraption.BlockMovementChecks;
import dev.blightworks.registry.ModBlocks;

/** Registers the Grinder Head as a contraption actor; called from common setup. Drawing: client/ClientSetup. */
public final class GrinderContraptionSupport {
    private static final DeferredRegister<MountedItemStorageType<?>> STORAGE_TYPES =
            DeferredRegister.create(CreateRegistries.MOUNTED_ITEM_STORAGE_TYPE, Blightworks.MODID);

    /** The head's own storage while it rides a contraption. */
    public static final DeferredHolder<MountedItemStorageType<?>, GrinderMountedStorage.Type> STORAGE =
            STORAGE_TYPES.register("grinder_head", GrinderMountedStorage.Type::new);

    private GrinderContraptionSupport() {}

    public static void init(IEventBus modBus) {
        STORAGE_TYPES.register(modBus);
    }

    /**
     * Contraption support: the head works as an actor on bearings, gantries, pistons and trains, and is attached
     * to the block it is mounted on (its support side), so it moves with that block without glue.
     */
    public static void registerContraptionSupport() {
        MountedItemStorageType.REGISTRY.register(ModBlocks.GRINDER_HEAD.get(), STORAGE.get());
        MovementBehaviour.REGISTRY.register(ModBlocks.GRINDER_HEAD.get(), new GrinderMovementBehaviour());
        BlockMovementChecks.registerAttachedCheck((state, world, pos, direction) ->
                state.getBlock() instanceof GrinderHeadBlock && state.getValue(GrinderHeadBlock.SUPPORT) == direction
                        ? BlockMovementChecks.CheckResult.SUCCESS : BlockMovementChecks.CheckResult.PASS);
    }
}
