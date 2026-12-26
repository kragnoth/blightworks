package dev.blightworks;

import dev.blightworks.display.BlightDisplaySources;
import dev.blightworks.blight.BlightService;
import dev.blightworks.client.ClientSetup;
import dev.blightworks.block.grinder.GrinderContraptionSupport;
import dev.blightworks.block.grinder.GrinderService;
import dev.blightworks.block.low.LowBeltContraptions;
import dev.blightworks.config.BlightConfig;
import dev.blightworks.compat.TarboundSoulDrops;
import dev.blightworks.event.WitherbileDrops;
import dev.blightworks.lens.LensNetwork;
import dev.blightworks.lens.LensWear;
import com.simibubi.create.content.equipment.goggles.GogglesItem;
import dev.blightworks.registry.ModAttachments;
import dev.blightworks.registry.ModBlockEntities;
import dev.blightworks.registry.ModBlocks;
import dev.blightworks.registry.ModCreativeTabs;
import dev.blightworks.registry.ModEffects;
import dev.blightworks.registry.ModItems;
import dev.blightworks.spawner.SilkSpawners;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.fml.ModList;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.common.NeoForge;

@Mod(Blightworks.MODID)
public class Blightworks {
    public static final String MODID = "blightworks";

    public Blightworks(IEventBus modBus, ModContainer container) {
        ModAttachments.ATTACHMENTS.register(modBus);
        ModBlocks.BLOCKS.register(modBus);
        ModEffects.EFFECTS.register(modBus);
        ModBlockEntities.BLOCK_ENTITIES.register(modBus);
        ModItems.ITEMS.register(modBus);
        dev.blightworks.registry.ModTriggers.TRIGGERS.register(modBus);
        ModCreativeTabs.TABS.register(modBus);
        GrinderContraptionSupport.init(modBus);
        BlightDisplaySources.SOURCES.register(modBus);
        if (FMLEnvironment.getDist() == Dist.CLIENT) {
            if (Boolean.getBoolean("blightworks.visualtest")) { // dev only, not in the jars
                try {
                    Class.forName("dev.blightworks.devtest.VisualPlaytest").getMethod("start").invoke(null);
                } catch (ReflectiveOperationException e) {
                    throw new IllegalStateException(e);
                }
            }
            dev.blightworks.client.GrinderPartials.init();
            modBus.addListener(ClientSetup::onClientSetup);
            modBus.addListener(ClientSetup::onRegisterRenderers);
            modBus.addListener(dev.blightworks.client.LensOverlay::registerLayer);
            NeoForge.EVENT_BUS.addListener(dev.blightworks.client.LensOverlay::onClientTick);
            NeoForge.EVENT_BUS.addListener(dev.blightworks.client.SpawnerTooltip::onTooltip);
            NeoForge.EVENT_BUS.addListener(EventPriority.HIGHEST, dev.blightworks.client.SpawnerRituals::onRecipes); // before JEI starts
        }
        if (Boolean.getBoolean("blightworks.playtest")) { // dev only, not in the jars
            try {
                Class.forName("dev.blightworks.devtest.Playtests").getMethod("init", IEventBus.class).invoke(null, modBus);
            } catch (ReflectiveOperationException e) {
                throw new IllegalStateException(e);
            }
        }
        container.registerConfig(ModConfig.Type.SERVER, BlightConfig.SPEC);
        modBus.addListener(LensNetwork::register);
        if (ModList.get().isLoaded("curios")) {
            dev.blightworks.compat.curios.BlightCurios.init();
        }
        NeoForge.EVENT_BUS.addListener(WitherbileDrops::onLivingDrops);
        if (ModList.get().isLoaded("summoningrituals")) {
            dev.blightworks.compat.summoning.SpawnerRitualEffects.init();
        }
        if (ModList.get().isLoaded("tarbound")) {
            NeoForge.EVENT_BUS.addListener(TarboundSoulDrops::onLivingDrops);
        }
        NeoForge.EVENT_BUS.addListener(EventPriority.LOW, SilkSpawners::onDrops);
        NeoForge.EVENT_BUS.addListener(dev.blightworks.spawner.SpawnerBoosts::onSpawn);
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, SilkSpawners::onPlace); // skipped when a claim cancels it
        NeoForge.EVENT_BUS.addListener(GrinderService::onExperienceDrop);
        NeoForge.EVENT_BUS.addListener(GrinderService::onChangeTarget);
        NeoForge.EVENT_BUS.addListener(EventPriority.LOW, GrinderService::onDrops);
        // funnels, chutes and hoppers empty the grinder's kill storage (extract only)
        modBus.addListener((RegisterCapabilitiesEvent e) -> e.registerBlockEntity(Capabilities.Item.BLOCK,
                ModBlockEntities.GRINDER_HEAD.get(), (be, side) -> be.extractOnlyHandler()));
        modBus.addListener((FMLCommonSetupEvent e) -> e.enqueueWork(() -> {
            GrinderService.registerStress();
            LowBeltContraptions.register();
            GrinderContraptionSupport.registerContraptionSupport();
            BlightDisplaySources.registerBlocks();
            // the Lensed Goggles count as Create's Engineer's Goggles (stress and info overlays)
            GogglesItem.addIsWearingPredicate(LensWear::isWearingLensedGoggles);
        }));
        NeoForge.EVENT_BUS.addListener(BlightService::onJoin);
        NeoForge.EVENT_BUS.addListener(BlightService::onLeave);
        NeoForge.EVENT_BUS.addListener(BlightService::onLevelTick);
        NeoForge.EVENT_BUS.addListener(BlightService::onServerStopped);
        NeoForge.EVENT_BUS.addListener(BlightService::onSplit);
        NeoForge.EVENT_BUS.addListener(BlightService::onEnderTeleport);
        NeoForge.EVENT_BUS.addListener(BlightService::onGriefing);
    }
}
