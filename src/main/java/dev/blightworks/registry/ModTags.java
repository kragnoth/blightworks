package dev.blightworks.registry;

import dev.blightworks.Blightworks;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.block.Block;

public final class ModTags {
    /** Blocks Witherbile can convert into Grave Loam. */
    public static final TagKey<Block> GRAVE_LOAM_REPLACEABLE = TagKey.create(
            Registries.BLOCK, ResourceLocation.fromNamespaceAndPath(Blightworks.MODID, "grave_loam_replaceable"));

    /** Mobs that never spawn on Grave Loam (used by the spawn pipeline in a later stage). */
    public static final TagKey<EntityType<?>> GRAVE_LOAM_BLACKLIST = TagKey.create(
            Registries.ENTITY_TYPE, ResourceLocation.fromNamespaceAndPath(Blightworks.MODID, "grave_loam_blacklist"));

    /** Blocks that count as "free space" for a spawn even though they have a collision shape (belts, later). */
    public static final TagKey<Block> SPAWN_SPACE_OK = TagKey.create(
            Registries.BLOCK, ResourceLocation.fromNamespaceAndPath(Blightworks.MODID, "spawn_space_ok"));

    /** Mobs that never target a Grinder Head that hurt them (ignoreGrinderAttacks = EXPLODERS). Creepers are always included. */
    public static final TagKey<EntityType<?>> GRINDER_NO_AGGRO = TagKey.create(
            Registries.ENTITY_TYPE, ResourceLocation.fromNamespaceAndPath(Blightworks.MODID, "grinder_no_aggro"));

    /** Every loam block (Grave, Slime, Magma, Ender): what loam conversion walks through. */
    public static final TagKey<Block> LOAM = TagKey.create(
            Registries.BLOCK, ResourceLocation.fromNamespaceAndPath(Blightworks.MODID, "loam"));

    private ModTags() {}
}
