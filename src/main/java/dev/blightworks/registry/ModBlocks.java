package dev.blightworks.registry;

import dev.blightworks.block.gloom.GloomLanternBlock;
import dev.blightworks.Blightworks;
import dev.blightworks.block.GraveLoamBlock;
import dev.blightworks.block.glass.BlackoutDoorBlock;
import dev.blightworks.block.glass.BlackoutPaneBlock;
import dev.blightworks.block.glass.BlackoutTrapDoorBlock;
import dev.blightworks.block.grinder.GrinderHeadBlock;
import dev.blightworks.block.lapis.LapisLampBlock;
import dev.blightworks.block.loam.LoamKind;
import dev.blightworks.block.loam.LoamVariantBlock;
import dev.blightworks.block.lapis.LapisLightBlock;
import dev.blightworks.block.low.LowBeltBlock;
import dev.blightworks.block.low.LowGearBlock;
import dev.blightworks.block.low.LowShaftBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.TintedGlassBlock;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModBlocks {
    /**
     * Every Blightworks block is blast-proof (bedrock value): TNT, creepers, withers, beds/anchors and modded
     * explosions cannot break them. Wither/dragon block-breaking is covered by the minecraft:wither_immune and
     * minecraft:dragon_immune tags (a blue wither skull ignores resistance for anything not wither_immune).
     */
    private static final float BLAST_PROOF = 3_600_000.0F;

    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(Blightworks.MODID);

    public static final DeferredBlock<GraveLoamBlock> GRAVE_LOAM = BLOCKS.registerBlock(
            "grave_loam",
            GraveLoamBlock::new,
            () -> BlockBehaviour.Properties.ofFullCopy(Blocks.SOUL_SOIL)
                    .strength(0.5F)
                    .explosionResistance(BLAST_PROOF)
                    .randomTicks()
                    // never a vanilla spawn surface; loam mobs come only from SpawnService (blighted, capped)
                    .isValidSpawn((state, level, pos, type) -> false));


    public static final DeferredBlock<LowShaftBlock> LOW_SHAFT = BLOCKS.registerBlock(
            "low_shaft",
            LowShaftBlock::new,
            () -> BlockBehaviour.Properties.of()
                    .mapColor(MapColor.STONE)
                    .strength(0.8F)
                    .explosionResistance(BLAST_PROOF)
                    .sound(SoundType.WOOD)
                    .noOcclusion());

    public static final DeferredBlock<LowGearBlock> LOW_GEAR = BLOCKS.registerBlock(
            "low_gear",
            LowGearBlock::new,
            () -> BlockBehaviour.Properties.of()
                    .mapColor(MapColor.STONE)
                    .strength(0.8F)
                    .explosionResistance(BLAST_PROOF)
                    .sound(SoundType.WOOD)
                    .noOcclusion());

    public static final DeferredBlock<LowBeltBlock> LOW_BELT = BLOCKS.registerBlock(
            "low_belt",
            LowBeltBlock::new,
            () -> BlockBehaviour.Properties.of()
                    .mapColor(MapColor.STONE)
                    .strength(0.8F)
                    .explosionResistance(BLAST_PROOF)
                    .sound(SoundType.WOOL)
                    .noOcclusion());

    public static final DeferredBlock<GrinderHeadBlock> GRINDER_HEAD = BLOCKS.registerBlock(
            "grinder_head",
            GrinderHeadBlock::new,
            () -> BlockBehaviour.Properties.of()
                    .mapColor(MapColor.METAL)
                    .strength(2.0F)
                    .explosionResistance(BLAST_PROOF)
                    .sound(SoundType.METAL)
                    .noOcclusion());

    // ---- Blackout Glass set: see-through, blocks light, blast-proof ----

    public static final DeferredBlock<TintedGlassBlock> BLACKOUT_GLASS = BLOCKS.registerBlock(
            "blackout_glass",
            TintedGlassBlock::new,
            () -> BlockBehaviour.Properties.ofFullCopy(Blocks.TINTED_GLASS)
                    .mapColor(MapColor.COLOR_BLACK)
                    .strength(1.0F)
                    .explosionResistance(BLAST_PROOF));

    public static final DeferredBlock<BlackoutPaneBlock> BLACKOUT_GLASS_PANE = BLOCKS.registerBlock(
            "blackout_glass_pane",
            BlackoutPaneBlock::new,
            () -> BlockBehaviour.Properties.ofFullCopy(Blocks.GLASS_PANE)
                    .mapColor(MapColor.COLOR_BLACK)
                    .strength(1.0F)
                    .explosionResistance(BLAST_PROOF));

    public static final DeferredBlock<BlackoutDoorBlock> BLACKOUT_GLASS_DOOR = BLOCKS.registerBlock(
            "blackout_glass_door",
            BlackoutDoorBlock::new,
            () -> BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_BLACK)
                    .strength(1.5F)
                    .explosionResistance(BLAST_PROOF)
                    .noOcclusion()
                    .pushReaction(PushReaction.DESTROY));

    public static final DeferredBlock<BlackoutTrapDoorBlock> BLACKOUT_GLASS_TRAPDOOR = BLOCKS.registerBlock(
            "blackout_glass_trapdoor",
            BlackoutTrapDoorBlock::new,
            () -> BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_BLACK)
                    .strength(1.5F)
                    .explosionResistance(BLAST_PROOF)
                    .noOcclusion()
                    .isValidSpawn((state, level, pos, type) -> false));

    // ---- Lapis lights: light only players see (spawning still sees darkness) ----

    public static final DeferredBlock<LapisLightBlock> LAPIS_LIGHT = BLOCKS.registerBlock(
            "lapis_light",
            LapisLightBlock::new,
            () -> BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_BLUE)
                    .strength(0.3F)
                    .explosionResistance(BLAST_PROOF)
                    .sound(SoundType.GLASS));

    public static final DeferredBlock<LapisLampBlock> LAPIS_LAMP = BLOCKS.registerBlock(
            "lapis_lamp",
            p -> new LapisLampBlock(p, false),
            () -> BlockBehaviour.Properties.ofFullCopy(Blocks.REDSTONE_LAMP)
                    .mapColor(MapColor.COLOR_BLUE)
                    .lightLevel(state -> 0) // the light comes from LapisLampBlock.getLightEmission, client only
                    .explosionResistance(BLAST_PROOF));

    public static final DeferredBlock<LapisLampBlock> INVERTED_LAPIS_LAMP = BLOCKS.registerBlock(
            "inverted_lapis_lamp",
            p -> new LapisLampBlock(p, true),
            () -> BlockBehaviour.Properties.ofFullCopy(Blocks.REDSTONE_LAMP)
                    .mapColor(MapColor.COLOR_BLUE)
                    .lightLevel(state -> 0)
                    .explosionResistance(BLAST_PROOF));

    public static final DeferredBlock<GloomLanternBlock> GLOOM_LANTERN = BLOCKS.registerBlock(
            "gloom_lantern",
            GloomLanternBlock::new,
            () -> BlockBehaviour.Properties.ofFullCopy(Blocks.LANTERN)
                    .mapColor(MapColor.COLOR_BLACK)
                    .lightLevel(state -> 0)
                    .explosionResistance(BLAST_PROOF));

    // ---- Loam variants (converted Grave Loam, see LoamConversion) ----

    private static BlockBehaviour.Properties loam(MapColor color) {
        return BlockBehaviour.Properties.ofFullCopy(Blocks.SOUL_SOIL)
                .mapColor(color)
                .strength(0.5F)
                .explosionResistance(BLAST_PROOF)
                .randomTicks()
                .isValidSpawn((state, level, pos, type) -> false);
    }

    public static final DeferredBlock<LoamVariantBlock> SLIME_LOAM = BLOCKS.registerBlock(
            "slime_loam", p -> new LoamVariantBlock(p, LoamKind.SLIME), () -> loam(MapColor.COLOR_GREEN));
    public static final DeferredBlock<LoamVariantBlock> MAGMA_LOAM = BLOCKS.registerBlock(
            "magma_loam", p -> new LoamVariantBlock(p, LoamKind.MAGMA), () -> loam(MapColor.NETHER));
    public static final DeferredBlock<LoamVariantBlock> ENDER_LOAM = BLOCKS.registerBlock(
            "ender_loam", p -> new LoamVariantBlock(p, LoamKind.ENDER), () -> loam(MapColor.COLOR_PURPLE));
    public static final DeferredBlock<LoamVariantBlock> FROZEN_LOAM = BLOCKS.registerBlock(
            "frozen_loam", p -> new LoamVariantBlock(p, LoamKind.FROZEN), () -> loam(MapColor.ICE));
    public static final DeferredBlock<LoamVariantBlock> DROWNED_LOAM = BLOCKS.registerBlock(
            "drowned_loam", p -> new LoamVariantBlock(p, LoamKind.DROWNED), () -> loam(MapColor.COLOR_CYAN));

    private ModBlocks() {}
}
