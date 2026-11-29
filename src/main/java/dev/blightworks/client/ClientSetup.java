package dev.blightworks.client;

import dev.blightworks.client.visual.GrinderHeadVisual;
import dev.blightworks.client.visual.LowBeltVisual;
import dev.blightworks.client.visual.LowGearVisual;
import dev.blightworks.client.visual.LowShaftVisual;
import dev.blightworks.registry.ModBlockEntities;
import dev.engine_room.flywheel.lib.visualization.SimpleBlockEntityVisualizer;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;

/**
 * Client-only registration of Flywheel visualizers, the same way Create's block entity builder does it
 * (SimpleBlockEntityVisualizer in FMLClientSetupEvent). Only referenced from a client-dist branch in
 * Blightworks, so Flywheel classes never load on a dedicated server.
 */
public final class ClientSetup {
    public static void onClientSetup(FMLClientSetupEvent event) {
        SimpleBlockEntityVisualizer.builder(ModBlockEntities.LOW_SHAFT.get())
                .factory(LowShaftVisual::new)
                .skipVanillaRender(be -> true)
                .apply();
        SimpleBlockEntityVisualizer.builder(ModBlockEntities.LOW_GEAR.get())
                .factory(LowGearVisual::new)
                .skipVanillaRender(be -> true)
                .apply();
        SimpleBlockEntityVisualizer.builder(ModBlockEntities.LOW_BELT.get())
                .factory(LowBeltVisual::new)
                .skipVanillaRender(be -> true)
                .apply();
        SimpleBlockEntityVisualizer.builder(ModBlockEntities.GRINDER_HEAD.get())
                .factory(GrinderHeadVisual::new)
                .skipVanillaRender(be -> true)
                .apply();
    }

    private ClientSetup() {}
}
