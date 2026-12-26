package dev.blightworks.client;

import dev.blightworks.registry.ModBlockEntities;
import dev.blightworks.registry.ModBlocks;
import dev.blightworks.registry.ModItems;
import com.simibubi.create.AllVisuals;
import com.simibubi.create.content.contraptions.render.actor.AllActorVisuals; // create-only
import com.simibubi.create.content.contraptions.render.actor.AllMovementRenders;
import dev.blightworks.client.ponder.BlightworksPonderPlugin;
import dev.blightworks.client.render.GrinderMovementRender;
import dev.blightworks.client.visual.GrinderActorVisual; // create-only
import dev.blightworks.client.visual.GrinderHeadVisual;
import dev.blightworks.client.visual.LowBeltVisual;
import dev.blightworks.client.visual.LowGearVisual;
import dev.blightworks.client.visual.LowShaftVisual;
import net.createmod.ponder.api.client.PonderIndex;
import com.simibubi.create.foundation.lib.lang.FontHelper;
import net.minecraft.world.item.Item;
import com.simibubi.create.foundation.item.ItemDescription;
import com.simibubi.create.foundation.item.TooltipModifier;
import dev.blightworks.client.render.GrinderHeadRenderer;
import dev.blightworks.client.render.LowBeltRenderer;
import dev.blightworks.client.render.LowGearRenderer;
import dev.blightworks.client.render.LowShaftRenderer;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

/**
 * Client-only setup: item descriptions, Curios renderer, block entity renderers. Only referenced from a client-dist
 * branch in Blightworks.
 */
public final class ClientSetup {
    public static void onClientSetup(FMLClientSetupEvent event) {
        PonderIndex.addPlugin(new BlightworksPonderPlugin());
        event.enqueueWork(() -> {
            AllVisuals.visual(ModBlockEntities.LOW_SHAFT.get(), LowShaftVisual::new);
            AllVisuals.visual(ModBlockEntities.LOW_GEAR.get(), LowGearVisual::new);
            AllVisuals.visual(ModBlockEntities.LOW_BELT.get(), LowBeltVisual::new);
            AllVisuals.visual(ModBlockEntities.GRINDER_HEAD.get(), GrinderHeadVisual::new, AllVisuals.RENDERER_TOO);
            AllMovementRenders.register(ModBlocks.GRINDER_HEAD.get(), new GrinderMovementRender());
            AllActorVisuals.register(ModBlocks.GRINDER_HEAD.get(), GrinderActorVisual::new); // create-only
            // Create-style hold-Shift descriptions from the .tooltip.* lang keys
            for (Item item : new Item[] {ModItems.WITHERBILE.get(), ModItems.GRAVE_LOAM.get(), ModItems.LOW_SHAFT.get(),
                    ModItems.LOW_GEAR.get(), ModItems.LOW_BELT_CONNECTOR.get(), ModItems.GRINDER_HEAD.get(),
                    ModItems.BLACKOUT_GLASS.get(), ModItems.BLACKOUT_GLASS_PANE.get(), ModItems.BLACKOUT_GLASS_DOOR.get(),
                    ModItems.BLACKOUT_GLASS_TRAPDOOR.get(), ModItems.LAPIS_LIGHT.get(), ModItems.LAPIS_LAMP.get(),
                    ModItems.INVERTED_LAPIS_LAMP.get(), ModItems.SLIME_LOAM.get(), ModItems.MAGMA_LOAM.get(),
                    ModItems.ENDER_LOAM.get(), ModItems.FROZEN_LOAM.get(), ModItems.DROWNED_LOAM.get(),
                    ModItems.GLOOM_LANTERN.get(), ModItems.BLIGHT_LENS.get(), ModItems.LENSED_GOGGLES.get(),
                    ModItems.CHROMATIC_PICKAXE.get(), ModItems.SPAWNER_SIPHON.get(), ModItems.STEEL_BLADES.get(),
                    ModItems.SHADOW_BLADES.get(), ModItems.RADIANT_BLADES.get(), ModItems.EXPERIENCE_CONDENSER.get(),
                    ModItems.WIDE_ARBOR.get()}) {
                TooltipModifier.REGISTRY.register(item, new ItemDescription.Modifier(item, FontHelper.Palette.STANDARD_CREATE));
            }
            if (net.neoforged.fml.ModList.get().isLoaded("curios")) {
                dev.blightworks.compat.curios.LensCurioRenderer.register();
            }
        });
    }

    /** Block entity renderers. They draw the moving parts when Flywheel is off. */
    public static void onRegisterRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(ModBlockEntities.LOW_SHAFT.get(), LowShaftRenderer::new);
        event.registerBlockEntityRenderer(ModBlockEntities.LOW_GEAR.get(), LowGearRenderer::new);
        event.registerBlockEntityRenderer(ModBlockEntities.LOW_BELT.get(), LowBeltRenderer::new);
        event.registerBlockEntityRenderer(ModBlockEntities.GRINDER_HEAD.get(), GrinderHeadRenderer::new);
    }

    private ClientSetup() {}
}
