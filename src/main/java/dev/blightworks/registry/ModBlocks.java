package dev.blightworks.registry;

import dev.blightworks.Blightworks;
import dev.blightworks.block.GraveLoamBlock;
import dev.blightworks.block.belt.CogtreadBeltBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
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

    public static final DeferredBlock<CogtreadBeltBlock> COGTREAD_BELT = BLOCKS.registerBlock(
            "cogtread_belt",
            CogtreadBeltBlock::new,
            BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_GRAY)
                    .strength(0.5F)
                    .sound(SoundType.METAL)
                    .noOcclusion());

    private ModBlocks() {}
}
