package dev.blightworks.client;

import dev.blightworks.client.visual.GrinderHeadVisual;
import dev.blightworks.client.visual.LowBeltVisual;
import dev.blightworks.client.visual.LowGearVisual;
import dev.blightworks.client.visual.LowShaftVisual;
import dev.blightworks.registry.ModBlockEntities;
import dev.blightworks.registry.ModItems;
import net.createmod.catnip.lang.FontHelper;
import net.createmod.ponder.foundation.PonderIndex;
import net.minecraft.world.item.Item;
import dev.engine_room.flywheel.lib.visualization.SimpleBlockEntityVisualizer;
import com.simibubi.create.foundation.item.ItemDescription;
import com.simibubi.create.foundation.item.TooltipModifier;
import dev.blightworks.client.ponder.BlightworksPonderPlugin;
import dev.blightworks.client.render.GrinderHeadRenderer;
import dev.blightworks.client.render.LowBeltRenderer;
import dev.blightworks.client.render.LowGearRenderer;
import dev.blightworks.client.render.LowShaftRenderer;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

/**
 * Client-only registration of Flywheel visualizers, the same way Create's block entity builder does it
 * (SimpleBlockEntityVisualizer in FMLClientSetupEvent). Only referenced from a client-dist branch in
 * Blightworks, so Flywheel classes never load on a dedicated server.
 */
public final class ClientSetup {
    public static void onClientSetup(FMLClientSetupEvent event) {
        // Ponder scenes (like CreateClient) and Create-style hold-Shift descriptions from the .tooltip.* lang keys
        PonderIndex.addPlugin(new BlightworksPonderPlugin());
        event.enqueueWork(() -> {
            for (Item item : new Item[] {ModItems.WITHERBILE.get(), ModItems.GRAVE_LOAM.get(), ModItems.LOW_SHAFT.get(),
                    ModItems.LOW_GEAR.get(), ModItems.LOW_BELT_CONNECTOR.get(), ModItems.GRINDER_HEAD.get(),
                    ModItems.BLACKOUT_GLASS.get(), ModItems.BLACKOUT_GLASS_PANE.get(), ModItems.BLACKOUT_GLASS_DOOR.get(),
                    ModItems.BLACKOUT_GLASS_TRAPDOOR.get(), ModItems.LAPIS_LIGHT.get(), ModItems.LAPIS_LAMP.get(),
                    ModItems.INVERTED_LAPIS_LAMP.get(), ModItems.SLIME_LOAM.get(), ModItems.MAGMA_LOAM.get(),
                    ModItems.ENDER_LOAM.get(), ModItems.FROZEN_LOAM.get(), ModItems.DROWNED_LOAM.get(),
                    ModItems.GLOOM_LANTERN.get(), ModItems.BLIGHT_LENS.get(), ModItems.LENSED_GOGGLES.get()}) {
                TooltipModifier.REGISTRY.register(item, new ItemDescription.Modifier(item, FontHelper.Palette.STANDARD_CREATE));
            }
            if (net.neoforged.fml.ModList.get().isLoaded("curios")) {
                dev.blightworks.compat.curios.LensCurioRenderer.register();
            }
        });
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

    /**
     * Fallback renderers for when Flywheel visualization is unavailable (backend off, unsupported GPU/driver, some
     * shader setups). Like Create's own kinetic renderers they draw nothing while Flywheel is active, and Flywheel
     * also skips them through skipVanillaRender above.
     */
    public static void onRegisterRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(ModBlockEntities.LOW_SHAFT.get(), LowShaftRenderer::new);
        event.registerBlockEntityRenderer(ModBlockEntities.LOW_GEAR.get(), LowGearRenderer::new);
        event.registerBlockEntityRenderer(ModBlockEntities.LOW_BELT.get(), LowBeltRenderer::new);
        event.registerBlockEntityRenderer(ModBlockEntities.GRINDER_HEAD.get(), GrinderHeadRenderer::new);
    }

    private ClientSetup() {}
}
