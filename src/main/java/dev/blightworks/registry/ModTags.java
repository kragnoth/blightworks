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

    private ModTags() {}
}
