package dev.blightworks.client;

import com.simibubi.create.AllPartialModels.Partial;
import dev.blightworks.Blightworks;
import net.minecraft.resources.Identifier;

/**
 * Partial models for the Grinder Head renderer (creating-minamalism standalone models). Must be created before models
 * register, so {@link #init()} runs from the mod constructor.
 */
public final class GrinderPartials {
    /** Three saw discs on the head's axle (axle along X through the block centre, front toward north). */
    public static final Partial BLADES = Partial.of(
            Identifier.fromNamespaceAndPath(Blightworks.MODID, "block/grinder_blades"));
    /** Same discs for a head whose axle runs along Y. */
    public static final Partial BLADES_V = Partial.of(
            Identifier.fromNamespaceAndPath(Blightworks.MODID, "block/grinder_blades_v"));

    public static void init() {}

    private GrinderPartials() {}
}
