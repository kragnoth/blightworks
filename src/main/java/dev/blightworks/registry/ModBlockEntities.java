package dev.blightworks.registry;

import dev.blightworks.block.gloom.GloomLanternBlockEntity;
import dev.blightworks.Blightworks;
import dev.blightworks.block.grinder.GrinderHeadBlockEntity;
import dev.blightworks.block.low.LowBeltBlockEntity;
import dev.blightworks.block.low.LowGearBlockEntity;
import dev.blightworks.block.low.LowShaftBlockEntity;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModBlockEntities {
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, Blightworks.MODID);


    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<LowShaftBlockEntity>> LOW_SHAFT =
            BLOCK_ENTITIES.register("low_shaft",
                    () -> new BlockEntityType<>(LowShaftBlockEntity::new, ModBlocks.LOW_SHAFT.get()));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<LowGearBlockEntity>> LOW_GEAR =
            BLOCK_ENTITIES.register("low_gear",
                    () -> new BlockEntityType<>(LowGearBlockEntity::new, ModBlocks.LOW_GEAR.get()));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<LowBeltBlockEntity>> LOW_BELT =
            BLOCK_ENTITIES.register("low_belt",
                    () -> new BlockEntityType<>(LowBeltBlockEntity::new, ModBlocks.LOW_BELT.get()));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<GrinderHeadBlockEntity>> GRINDER_HEAD =
            BLOCK_ENTITIES.register("grinder_head",
                    () -> new BlockEntityType<>(GrinderHeadBlockEntity::new, ModBlocks.GRINDER_HEAD.get()));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<GloomLanternBlockEntity>> GLOOM_LANTERN =
            BLOCK_ENTITIES.register("gloom_lantern",
                    () -> new BlockEntityType<>(GloomLanternBlockEntity::new, ModBlocks.GLOOM_LANTERN.get()));

    private ModBlockEntities() {}
}
