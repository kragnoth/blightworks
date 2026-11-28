package dev.blightworks.registry;

import dev.blightworks.Blightworks;
import dev.blightworks.block.belt.CogtreadBeltBlockEntity;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModBlockEntities {
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, Blightworks.MODID);

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<CogtreadBeltBlockEntity>> COGTREAD_BELT =
            BLOCK_ENTITIES.register("cogtread_belt",
                    () -> BlockEntityType.Builder.of(CogtreadBeltBlockEntity::new, ModBlocks.COGTREAD_BELT.get())
                            .build(null));

    private ModBlockEntities() {}
}
