package dev.blightworks.registry;

import dev.blightworks.Blightworks;
import dev.blightworks.effect.BlightedEffect;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.effect.MobEffect;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModEffects {
    public static final DeferredRegister<MobEffect> EFFECTS = DeferredRegister.create(Registries.MOB_EFFECT, Blightworks.MODID);

    public static final DeferredHolder<MobEffect, BlightedEffect> BLIGHTED = EFFECTS.register("blighted", BlightedEffect::new);

    private ModEffects() {}
}
