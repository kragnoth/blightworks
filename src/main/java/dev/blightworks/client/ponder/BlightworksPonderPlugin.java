package dev.blightworks.client.ponder;

import dev.blightworks.Blightworks;
import dev.blightworks.registry.ModItems;
import net.createmod.ponder.api.client.registration.PonderPlugin;
import net.createmod.ponder.api.client.registration.PonderSceneRegistrationHelper;
import net.minecraft.resources.Identifier;

/** Ponder scenes for the items that need a demonstration; the rest only have hold-Shift tooltips. */
public class BlightworksPonderPlugin implements PonderPlugin {
    @Override
    public String getModId() {
        return Blightworks.MODID;
    }

    @Override
    public void registerScenes(PonderSceneRegistrationHelper<Identifier> helper) {
        Identifier connector = ModItems.LOW_BELT_CONNECTOR.getId();
        Identifier lowShaft = ModItems.LOW_SHAFT.getId();
        Identifier lowGear = ModItems.LOW_GEAR.getId();
        Identifier grinder = ModItems.GRINDER_HEAD.getId();

        helper.forComponents(connector, lowShaft, lowGear)
                .addStoryBoard("low_belt/connect", BlightworksScenes::connect)
                .addStoryBoard("low_belt/modify", BlightworksScenes::modify);
        helper.forComponents(grinder)
                .addStoryBoard("grinder_head/grinding", BlightworksScenes::grinding)
                .addStoryBoard("grinder_head/contraption", BlightworksScenes::contraption);
    }
}
