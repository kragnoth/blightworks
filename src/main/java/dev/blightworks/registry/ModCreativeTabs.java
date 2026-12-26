package dev.blightworks.registry;

import dev.blightworks.Blightworks;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModCreativeTabs {
    public static final DeferredRegister<CreativeModeTab> TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, Blightworks.MODID);

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> MAIN = TABS.register("main",
            () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup." + Blightworks.MODID))
                    .icon(() -> new ItemStack(ModItems.WITHERBILE.get()))
                    .displayItems((params, output) -> {
                        output.accept(ModItems.WITHERBILE.get());
                        output.accept(ModItems.GRAVE_LOAM.get());
                        output.accept(ModItems.SLIME_LOAM.get());
                        output.accept(ModItems.MAGMA_LOAM.get());
                        output.accept(ModItems.ENDER_LOAM.get());
                        output.accept(ModItems.FROZEN_LOAM.get());
                        output.accept(ModItems.DROWNED_LOAM.get());
                        output.accept(ModItems.BLIGHT_LENS.get());
                        output.accept(ModItems.LENSED_GOGGLES.get());
                        output.accept(ModItems.LOW_SHAFT.get());
                        output.accept(ModItems.LOW_GEAR.get());
                        output.accept(ModItems.LOW_BELT_CONNECTOR.get());
                        output.accept(ModItems.GRINDER_HEAD.get());
                        output.accept(ModItems.STEEL_BLADES.get());
                        output.accept(ModItems.SHADOW_BLADES.get());
                        output.accept(ModItems.RADIANT_BLADES.get());
                        output.accept(ModItems.EXPERIENCE_CONDENSER.get());
                        output.accept(ModItems.WIDE_ARBOR.get());
                        output.accept(ModItems.BLACKOUT_GLASS.get());
                        output.accept(ModItems.BLACKOUT_GLASS_PANE.get());
                        output.accept(ModItems.BLACKOUT_GLASS_DOOR.get());
                        output.accept(ModItems.BLACKOUT_GLASS_TRAPDOOR.get());
                        output.accept(ModItems.LAPIS_LIGHT.get());
                        output.accept(ModItems.LAPIS_LAMP.get());
                        output.accept(ModItems.INVERTED_LAPIS_LAMP.get());
                        output.accept(ModItems.GLOOM_LANTERN.get());
                        output.accept(ModItems.CHROMATIC_PICKAXE.get());
                        output.accept(ModItems.SPAWNER_SIPHON.get());
                    })
                    .build());

    private ModCreativeTabs() {}
}
