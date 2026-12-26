package dev.blightworks.registry;

import dev.blightworks.Blightworks;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.block.Block;

public final class ModTags {
    /** Blocks Witherbile can convert into Grave Loam. */
    public static final TagKey<Block> GRAVE_LOAM_REPLACEABLE = TagKey.create(
            Registries.BLOCK, Identifier.fromNamespaceAndPath(Blightworks.MODID, "grave_loam_replaceable"));

    /** Mobs that never spawn on Grave Loam (used by the spawn pipeline in a later stage). */
    public static final TagKey<EntityType<?>> GRAVE_LOAM_BLACKLIST = TagKey.create(
            Registries.ENTITY_TYPE, Identifier.fromNamespaceAndPath(Blightworks.MODID, "grave_loam_blacklist"));

    /** Blocks that count as "free space" for a spawn even though they have a collision shape (belts, later). */
    public static final TagKey<Block> SPAWN_SPACE_OK = TagKey.create(
            Registries.BLOCK, Identifier.fromNamespaceAndPath(Blightworks.MODID, "spawn_space_ok"));

    /** Mobs that never target a Grinder Head that hurt them (ignoreGrinderAttacks = EXPLODERS). Creepers are always included. */
    public static final TagKey<EntityType<?>> GRINDER_NO_AGGRO = TagKey.create(
            Registries.ENTITY_TYPE, Identifier.fromNamespaceAndPath(Blightworks.MODID, "grinder_no_aggro"));

    /** Every loam block (Grave, Slime, Magma, Ender): what loam conversion walks through. */
    public static final TagKey<Block> LOAM = TagKey.create(
            Registries.BLOCK, Identifier.fromNamespaceAndPath(Blightworks.MODID, "loam"));

    /** Spawners and vaults the Chromatic Pickaxe picks up with their data. */
    public static final TagKey<Block> MOVABLE_SPAWNERS = TagKey.create(
            Registries.BLOCK, Identifier.fromNamespaceAndPath(Blightworks.MODID, "movable_spawners"));

    public static final TagKey<net.minecraft.world.item.Item> CHROMATIC_REPAIR = TagKey.create(
            Registries.ITEM, Identifier.fromNamespaceAndPath(Blightworks.MODID, "chromatic_repair"));

    private ModTags() {}
}
