package dev.blightworks.client;

import dev.blightworks.Blightworks;
import dev.engine_room.flywheel.lib.model.baked.PartialModel;
import net.minecraft.resources.ResourceLocation;

/** Partial models drawn by Flywheel. Must be created before models bake, so {@link #init()} runs from the mod constructor. */
public final class GrinderPartials {
    /** Three saw discs on the head's axle (axle along X through the block centre, front toward north). */
    public static final PartialModel BLADES = PartialModel.of(
            ResourceLocation.fromNamespaceAndPath(Blightworks.MODID, "block/grinder_blades"));
    /** Same discs for a head whose axle runs along Y. */
    public static final PartialModel BLADES_V = PartialModel.of(
            ResourceLocation.fromNamespaceAndPath(Blightworks.MODID, "block/grinder_blades_v"));

    public static void init() {}

    private GrinderPartials() {}
}
