package dev.blightworks.block.loam;

/**
 * What a loam block spawns. GRAVE: the biome's monsters minus #blightworks:grave_loam_blacklist. SLIME / MAGMA: the
 * same plus slimes / magma cubes (magma cubes only in the Nether; elsewhere Magma Loam acts as Grave Loam). ENDER:
 * only endermen, in any dimension. FROZEN / DROWNED: the biome's monsters plus strays / drowned, in any dimension.
 */
public enum LoamKind {
    GRAVE, SLIME, MAGMA, ENDER, FROZEN, DROWNED
}
