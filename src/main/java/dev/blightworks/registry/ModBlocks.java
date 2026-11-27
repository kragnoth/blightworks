package dev.blightworks.registry;

import dev.blightworks.Blightworks;
import dev.blightworks.block.GraveLoamBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModBlocks {
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(Blightworks.MODID);

    public static final DeferredBlock<GraveLoamBlock> GRAVE_LOAM = BLOCKS.registerBlock(
            "grave_loam",
            GraveLoamBlock::new,
            BlockBehaviour.Properties.ofFullCopy(Blocks.SOUL_SOIL)
                    .strength(0.5F)
                    .randomTicks());

    private ModBlocks() {}
}
