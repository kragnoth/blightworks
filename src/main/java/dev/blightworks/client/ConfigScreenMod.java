package dev.blightworks.client;

import dev.blightworks.Blightworks;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.gui.ConfigurationScreen;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;

/** NeoForge's own config screen: unlike Configured's, it edits server settings for every world. */
@Mod(value = Blightworks.MODID, dist = Dist.CLIENT)
public final class ConfigScreenMod {
    public ConfigScreenMod(ModContainer container) {
        container.registerExtensionPoint(IConfigScreenFactory.class, ConfigurationScreen::new);
    }
}
