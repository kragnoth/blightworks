package dev.blightworks.registry;

import dev.blightworks.Blightworks;
import dev.blightworks.block.GraveLoamBlock;
import dev.blightworks.block.belt.CogtreadBeltBlock;
import dev.blightworks.block.grinder.GrinderHeadBlock;
import dev.blightworks.block.low.LowBeltBlock;
import dev.blightworks.block.low.LowGearBlock;
import dev.blightworks.block.low.LowShaftBlock;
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
                    .randomTicks()
                    // never a vanilla spawn surface; loam mobs come only from SpawnService (blighted, capped)
                    .isValidSpawn((state, level, pos, type) -> false));

    public static final DeferredBlock<CogtreadBeltBlock> COGTREAD_BELT = BLOCKS.registerBlock(
            "cogtread_belt",
            CogtreadBeltBlock::new,
            BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_GRAY)
                    .strength(0.5F)
                    .sound(SoundType.METAL)
                    .noOcclusion());

    public static final DeferredBlock<LowShaftBlock> LOW_SHAFT = BLOCKS.registerBlock(
            "low_shaft",
            LowShaftBlock::new,
            BlockBehaviour.Properties.of()
                    .mapColor(MapColor.STONE)
                    .strength(0.8F)
                    .sound(SoundType.WOOD)
                    .noOcclusion());

    public static final DeferredBlock<LowGearBlock> LOW_GEAR = BLOCKS.registerBlock(
            "low_gear",
            LowGearBlock::new,
            BlockBehaviour.Properties.of()
                    .mapColor(MapColor.STONE)
                    .strength(0.8F)
                    .sound(SoundType.WOOD)
                    .noOcclusion());

    public static final DeferredBlock<LowBeltBlock> LOW_BELT = BLOCKS.registerBlock(
            "low_belt",
            LowBeltBlock::new,
            BlockBehaviour.Properties.of()
                    .mapColor(MapColor.STONE)
                    .strength(0.8F)
                    .sound(SoundType.WOOL)
                    .noOcclusion());

    public static final DeferredBlock<GrinderHeadBlock> GRINDER_HEAD = BLOCKS.registerBlock(
            "grinder_head",
            GrinderHeadBlock::new,
            BlockBehaviour.Properties.of()
                    .mapColor(MapColor.METAL)
                    .strength(2.0F)
                    .sound(SoundType.METAL)
                    .noOcclusion());

    private ModBlocks() {}
}
