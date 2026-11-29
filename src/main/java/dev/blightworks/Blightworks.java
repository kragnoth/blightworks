package dev.blightworks;

import dev.blightworks.blight.BlightService;
import com.mojang.logging.LogUtils;
import dev.blightworks.client.ClientSetup;
import dev.blightworks.block.grinder.GrinderService;
import dev.blightworks.block.low.LowBeltContraptions;
import dev.blightworks.compat.CreateProbe;
import dev.blightworks.config.BlightConfig;
import dev.blightworks.event.WitherbileDrops;
import dev.blightworks.registry.ModAttachments;
import dev.blightworks.registry.ModBlockEntities;
import dev.blightworks.registry.ModBlocks;
import dev.blightworks.registry.ModCreativeTabs;
import dev.blightworks.registry.ModEffects;
import dev.blightworks.registry.ModItems;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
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
        ModCreativeTabs.TABS.register(modBus);
        if (FMLEnvironment.dist == Dist.CLIENT) {
            dev.blightworks.client.GrinderPartials.init();
            modBus.addListener(ClientSetup::onClientSetup);
            modBus.addListener(ClientSetup::onRegisterRenderers);
        }
        container.registerConfig(ModConfig.Type.SERVER, BlightConfig.SPEC);
        NeoForge.EVENT_BUS.addListener(WitherbileDrops::onLivingDrops);
        NeoForge.EVENT_BUS.addListener(GrinderService::onExperienceDrop);
        NeoForge.EVENT_BUS.addListener(GrinderService::onChangeTarget);
        NeoForge.EVENT_BUS.addListener(EventPriority.LOW, GrinderService::onDrops);
        // funnels, chutes and hoppers empty the grinder's kill storage (extract only)
        modBus.addListener((RegisterCapabilitiesEvent e) -> e.registerBlockEntity(Capabilities.ItemHandler.BLOCK,
                ModBlockEntities.GRINDER_HEAD.get(), (be, side) -> be.extractOnlyHandler()));
        modBus.addListener((FMLCommonSetupEvent e) -> e.enqueueWork(() -> {
            GrinderService.registerStress();
            LowBeltContraptions.register();
        }));
        NeoForge.EVENT_BUS.addListener(BlightService::onJoin);
        NeoForge.EVENT_BUS.addListener(BlightService::onLeave);
        NeoForge.EVENT_BUS.addListener(BlightService::onLevelTick);
        NeoForge.EVENT_BUS.addListener(BlightService::onServerStopped);
        NeoForge.EVENT_BUS.addListener(BlightService::onSplit);
        NeoForge.EVENT_BUS.addListener(BlightService::onEnderTeleport);
        NeoForge.EVENT_BUS.addListener(BlightService::onGriefing);
        try {
            LogUtils.getLogger().info("Blightworks: Create classes resolved: {}", CreateProbe.describe());
        } catch (Throwable t) {
            LogUtils.getLogger().warn("Blightworks: Create probe failed (wrong Create version?)", t);
        }
    }
}
